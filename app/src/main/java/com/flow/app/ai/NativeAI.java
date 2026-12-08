package com.flow.app.ai;

/** In-process llama.cpp bridge. Native inference runs on a worker thread, never the UI thread. */
public final class NativeAI {
    static {
        System.loadLibrary("flowllama");
    }

    private NativeAI() { }

    public static native boolean nativeLoadModel(String absolutePath, int threads, int contextSize);
    public static native String nativeGenerate(String prompt, int maxTokens);
    public static native void nativeUnload();
}
