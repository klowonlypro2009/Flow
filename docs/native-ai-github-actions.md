# FLOW embedded local AI (ARM64)

This branch replaces the Termux HTTP-server dependency with llama.cpp linked into the Android app through JNI.

## Build using GitHub Actions

1. Create a private or public GitHub repository and upload the complete `Flow` project folder contents (not the parent folder itself).
2. Ensure the default branch is named `main` or `master`.
3. Open the repository's **Actions** tab and enable workflows if GitHub asks.
4. Run **Build FLOW with embedded llama.cpp** using **Run workflow**, or push a commit to `main`/`master`.
5. Wait for the green successful run. Download `FLOW-native-arm64-debug-apk` from the run's Artifacts section and install `app-debug.apk` on the Infinix phone.
6. The `FLOW-native-arm64-libraries` artifact contains the `.so` files for CodeOnGo source builds. Extract them into `app/src/main/jniLibs/arm64-v8a/` before building locally.

The workflow builds llama.cpp from its current upstream default branch. The native CMake settings follow the upstream Android NDK instructions: `arm64-v8a`, Android API 28, `GGML_NATIVE=OFF`, no OpenMP, and KleidiAI enabled for supported ARM64 CPU kernels.

## Model setup on the phone

1. Download the **Qwen3-1.7B-GGUF Q4_K_M** model file from the official ggml-org Hugging Face collection: https://huggingface.co/ggml-org/Qwen3-1.7B-GGUF
2. The Q4_K_M file is about 1.28 GB. Keep at least 2–3 GB of free storage for the model and temporary copy.
3. Open FLOW → Chat → **SELECT LOCAL MODEL** and choose the `.gguf` file using Android's file picker.
4. FLOW copies the model into its private app storage and loads it with a 2048-token context and four CPU threads.
5. After loading, chat runs locally. The app does not need Termux or an internet connection for inference.

## Device and compatibility notes

- This first native build targets `arm64-v8a` only. The configured Android minimum is API 28.
- The model is not bundled into the APK; it is selected separately so the APK stays small.
- The model is loaded in-process. It uses RAM while loaded; native integration removes the separate Termux server process but does not make inference memory-free.
- The current Java bridge runs generation on a background executor, but does not yet stream partial tokens or support cancellation. Those are later improvements.
- Performance and thermal behavior must be measured on the actual phone. The 1.7B model is expected to use less memory than the previous 4B model, but speed and answer quality are not guaranteed until tested.
- This is a development/debug APK. Do not use the old exposed release signing credentials; create a new private keystore before producing a signed release.
