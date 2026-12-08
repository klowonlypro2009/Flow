# FLOW local AI setup

FLOW's embedded local-AI implementation is now documented in [`native-ai-github-actions.md`](native-ai-github-actions.md).

The current implementation uses llama.cpp inside the Android process through JNI. It no longer calls `127.0.0.1:8080` and does not require a Termux server. Build the ARM64 native libraries and debug APK with `.github/workflows/build-flow-native.yml`, then select a GGUF model from the Chat screen.

The older Termux server workflow is retained only in the conversation history; it is not used by this source snapshot.
