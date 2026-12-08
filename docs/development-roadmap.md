# FLOW development roadmap

1. **Foundation** — project structure, visual system, navigation, security conventions (current milestone).
2. **Assistant interface** — conversation UI, orb states, input behavior, motion.
3. **Cloud AI** — authenticated backend, provider adapter, streaming, errors, context.
4. **Voice** — English speech input, cinematic speech output, interruption and conversation mode.
5. **Local intelligence** — offline command handling, local retrieval, provider routing and fallback.
6. **Memory** — opt-in persistent memory, retrieval, review and deletion.
7. **Android actions** — permission-gated intents, reminders, navigation and action logs.
8. **Real-time intelligence** — web search and authorized external integrations with source-aware responses.
9. **Advanced intelligence** — image analysis, optional wake word, proactive assistance, optional on-device model.
10. **Production** — security review, compatibility, battery/performance testing and release.

## Milestone 1 acceptance
- App launches to FLOW's dark holographic home screen.
- Bottom navigation switches between five foundation sections.
- Voice/chat entry points clearly indicate that their services are not connected yet.
- No runtime permissions are requested in this milestone.
- Architecture and security decisions are documented.

## Milestone 2 — Assistant interface (implemented in this project snapshot)
- Animated holographic orb view with lifecycle-aware animation.
- Dedicated conversation screen with message composer and user/assistant message styling.
- Home-to-chat navigation and responsive system-bar inset handling.
- The conversation screen explicitly identifies itself as an interface preview; AI responses are not simulated as real model output.
- Voice activation remains a clearly labeled upcoming integration; speech capture is not enabled in this milestone.

Validation in the build workspace: all Android XML resources parse successfully. A full Gradle/Android build still needs to be run in Android Studio or an environment with the Android SDK installed.
