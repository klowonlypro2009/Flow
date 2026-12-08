# FLOW Android app

FLOW is an Android Java/XML assistant project. Milestone 1 establishes the visual identity, navigation shell, package boundaries, and security conventions. AI, speech, memory persistence, and device actions are intentionally not active yet.

## Open the project
Open this folder in Android Studio or a compatible Android IDE and allow Gradle sync. The project uses the Gradle wrapper and existing version catalog.

## Build
Run `./gradlew :app:assembleDebug` on a machine with a compatible JDK and Android SDK installed.

## Notes
- Package: `com.flow.app`
- UI: Java + XML + View Binding
- Minimum SDK: 21; target SDK: 36
- Signing credentials are deliberately excluded from this archive. Configure a new private release keystore locally before signing a production build.
- See `docs/` for architecture, design, security, and roadmap.

### Milestone 2 interface
This snapshot includes the animated holographic orb and a dedicated chat interface preview. The chat composer demonstrates the UI flow and explicitly tells users that AI connectivity is not active yet. Speech recognition and real AI responses are not included until their integration milestones.


### Milestone 3 — local AI integration
The Chat screen now calls a `llama.cpp` server at `127.0.0.1:8080` using the OpenAI-compatible chat-completions endpoint. Start the Qwen3 server in Termux before opening Chat. See `docs/local-ai-setup.md` for setup and security details. This integration is for the debug build; release networking remains cleartext-disabled.

### Embedded local AI (GitHub Actions)
The current native-AI upgrade is built for ARM64 with the workflow in `.github/workflows/build-flow-native.yml`. Follow `docs/native-ai-github-actions.md` to build the APK and load a separate Qwen3 GGUF model. The first native build uses Android API 28+ and does not require the Termux server.

## First GitHub build
1. Create a GitHub repository (public or private).
2. Upload the contents of this `Flow` folder to the repository root, including the hidden `.github` folder.
3. Open **Actions** → **Build FLOW with embedded llama.cpp** → **Run workflow**.
4. When the run completes successfully, download the `FLOW-native-arm64-debug-apk` artifact and install its APK on your Android phone.
5. Download the Qwen3 GGUF model separately and select it in FLOW Chat.

See `docs/native-ai-github-actions.md` for the full process and troubleshooting notes.
