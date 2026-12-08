#include <jni.h>
#include <string>
#include <vector>
#include <mutex>
#include <algorithm>
#include "llama.h"

namespace {
std::mutex g_mutex;
llama_model * g_model = nullptr;
llama_context * g_ctx = nullptr;

void release_model() {
    if (g_ctx) { llama_free(g_ctx); g_ctx = nullptr; }
    if (g_model) { llama_model_free(g_model); g_model = nullptr; }
}
std::string from_java(JNIEnv * env, jstring value) {
    if (!value) return {};
    const char * chars = env->GetStringUTFChars(value, nullptr);
    if (!chars) return {};
    std::string result(chars);
    env->ReleaseStringUTFChars(value, chars);
    return result;
}
jstring to_java(JNIEnv * env, const std::string & value) {
    return env->NewStringUTF(value.c_str());
}
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_flow_app_ai_NativeAI_nativeLoadModel(JNIEnv * env, jclass, jstring path, jint threads, jint contextSize) {
    std::lock_guard<std::mutex> lock(g_mutex);
    release_model();
    const std::string modelPath = from_java(env, path);
    if (modelPath.empty()) return JNI_FALSE;
    llama_backend_init();
    llama_model_params modelParams = llama_model_default_params();
    modelParams.n_gpu_layers = 0;
    g_model = llama_model_load_from_file(modelPath.c_str(), modelParams);
    if (!g_model) return JNI_FALSE;
    llama_context_params ctxParams = llama_context_default_params();
    ctxParams.n_ctx = static_cast<uint32_t>(std::max(512, std::min(4096, contextSize)));
    // The initial prompt can contain more than 128 tokens. n_batch must be large
    // enough for the whole prompt; n_ubatch keeps memory use bounded while llama.cpp
    // internally processes that logical batch in smaller chunks.
    ctxParams.n_batch = ctxParams.n_ctx;
    ctxParams.n_ubatch = 128;
    ctxParams.n_threads = std::max(2, std::min(6, static_cast<int>(threads)));
    ctxParams.n_threads_batch = ctxParams.n_threads;
    g_ctx = llama_init_from_model(g_model, ctxParams);
    if (!g_ctx) { release_model(); return JNI_FALSE; }
    return JNI_TRUE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_flow_app_ai_NativeAI_nativeGenerate(JNIEnv * env, jclass, jstring prompt, jint maxTokens) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (!g_model || !g_ctx) return to_java(env, "FLOW's local model is not loaded. Select a GGUF model first.");
    const std::string input = from_java(env, prompt);
    const llama_vocab * vocab = llama_model_get_vocab(g_model);
    const int32_t required = llama_tokenize(vocab, input.c_str(), static_cast<int32_t>(input.size()), nullptr, 0, true, true);
    const int32_t needed = -required;
    if (needed <= 0) return to_java(env, "I couldn't tokenize that message. Please try a shorter prompt.");
    std::vector<llama_token> tokens(static_cast<size_t>(needed));
    const int32_t tokenCount = llama_tokenize(vocab, input.c_str(), static_cast<int32_t>(input.size()), tokens.data(), needed, true, true);
    if (tokenCount <= 0) return to_java(env, "I couldn't tokenize that message. Please try again.");

    const uint32_t contextSize = llama_n_ctx(g_ctx);
    const int generationLimit = std::max(16, std::min(160, static_cast<int>(maxTokens)));
    if (static_cast<uint32_t>(tokenCount) + static_cast<uint32_t>(generationLimit) > contextSize)
        return to_java(env, "This conversation is too long for the available context. Start a new chat or send a shorter message.");

    llama_memory_clear(llama_get_memory(g_ctx), true);
    llama_batch batch = llama_batch_get_one(tokens.data(), tokenCount);
    if (llama_decode(g_ctx, batch) != 0)
        return to_java(env, "The model could not process the prompt. Try a new chat or a shorter message.");

    llama_sampler_chain_params samplerParams = llama_sampler_chain_default_params();
    llama_sampler * sampler = llama_sampler_chain_init(samplerParams);
    if (!sampler) return to_java(env, "The model could not initialize text generation. Please try again.");
    llama_sampler_chain_add(sampler, llama_sampler_init_top_k(40));
    llama_sampler_chain_add(sampler, llama_sampler_init_top_p(0.9f, 1));
    llama_sampler_chain_add(sampler, llama_sampler_init_temp(0.65f));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    std::string output;
    for (int i = 0; i < generationLimit; ++i) {
        const llama_token token = llama_sampler_sample(sampler, g_ctx, -1);
        if (llama_vocab_is_eog(vocab, token)) break;
        char piece[256];
        const int32_t pieceLen = llama_token_to_piece(vocab, token, piece, sizeof(piece), 0, true);
        if (pieceLen > 0) output.append(piece, static_cast<size_t>(pieceLen));
        llama_sampler_accept(sampler, token);
        llama_token next = token;
        llama_batch nextBatch = llama_batch_get_one(&next, 1);
        if (llama_decode(g_ctx, nextBatch) != 0) break;
    }
    llama_sampler_free(sampler);
    if (output.empty()) output = "The model returned an empty response. Please try again.";
    return to_java(env, output);
}

extern "C" JNIEXPORT void JNICALL
Java_com_flow_app_ai_NativeAI_nativeUnload(JNIEnv *, jclass) {
    std::lock_guard<std::mutex> lock(g_mutex);
    release_model();
}
