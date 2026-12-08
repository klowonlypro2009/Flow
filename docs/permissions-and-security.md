# Permissions and security

- Request Android permissions only when a user invokes the corresponding feature.
- Explain why a permission is needed before requesting it.
- Never treat permission grant as blanket consent for all future actions.
- Require confirmation for sensitive or consequential actions (sending, purchasing, deleting, sharing personal data, financial activity).
- Keep an auditable record of assistant-initiated actions and their approval state.
- Do not embed cloud AI credentials or private API keys in the APK.
- Use authenticated HTTPS backend requests and minimize retained personal data.
- Memory must be opt-in and offer inspection, correction, deletion, export, and disable controls when implemented.
- Background microphone/wake-word behavior is out of scope for this milestone and must be transparent and user-controlled.
