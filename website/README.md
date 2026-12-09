# FLOW Website / PWA

Static, mobile-first Progressive Web App foundation.

## Deploy with Cloudflare Pages

- Framework preset: None
- Build command: leave empty
- Build output directory: `website`
- Root directory: `/`
- Production branch: `feature/chat-model-manager-phase1`

## Current status

The UI and installable app shell are implemented. Chat replies are intentionally not connected yet: the existing Worker requires a private bearer token, and putting that token in browser JavaScript would expose it to every visitor. Before enabling AI chat, add an appropriate browser-safe access layer (for example, Cloudflare Turnstile plus server-side verification and abuse controls, or authenticated user sessions).

The service worker caches only the app shell; it does not cache chat requests or conversation content.
