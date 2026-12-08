# FLOW architecture (Milestone 1)

## Product principles
- Personality: highly intelligent strategist — analytical, proactive, composed, and outcome-oriented.
- Language: English.
- Runtime model: cloud AI plus local/offline capabilities, selected through provider interfaces.
- Activation: explicit in-app button and voice, introduced in later milestones.
- Autonomy: configurable permissions; consequential actions require confirmation.

## Android application layers
- `ui/`: Android screens, reusable views, and navigation.
- `core/`: request routing, session/context coordination, and assistant orchestration.
- `ai/`: provider-neutral AI contract; cloud and local adapters are future implementations.
- `voice/`: speech input/output abstractions.
- `memory/`: opt-in memory and repository abstractions.
- `actions/`: action requests, policy checks, confirmation, and audit logging.
- `data/`: local, remote, and repository implementations.
- `integrations/`: external service adapters.

`MainActivity` currently owns only the first navigation shell. It does not call AI, record audio, access the camera, or perform device actions.

## Request routing target
Input -> intent/context routing -> local or cloud provider -> permission/action policy -> response.
No private provider credentials belong in the APK; provider credentials are held by an authenticated backend.
