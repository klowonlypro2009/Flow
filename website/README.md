# FLOW Website / PWA

Static, mobile-first Progressive Web App.

## Secure cloud chat setup (Cloudflare account owner)

Never put `FLOW_ACCESS_TOKEN` or `TURNSTILE_SECRET_KEY` in browser JavaScript or GitHub.

1. Deploy the Worker from `cloud-worker/` with the Cloudflare AI binding.
2. Create a Cloudflare Turnstile widget for hostname `flow-web-e87.pages.dev` (Managed mode).
3. Set Worker secret `TURNSTILE_SECRET_KEY` to the Turnstile secret key.
4. Keep `FLOW_ACCESS_TOKEN` as a Worker secret only if the Android client still needs its bearer-token route.
5. Set the public values in `website/config.js`: deployed Worker URL and Turnstile site key.
6. Commit the config and wait for Pages to redeploy.

The Worker verifies Turnstile server-side, including success, hostname, and action. Browser requests are restricted to the production Pages origin.

## Pages settings
- Framework preset: None
- Build command: blank
- Build output directory: `website`
- Root directory: `/`
- Production branch: `feature/chat-model-manager-phase1`

Current chat sends one user prompt and displays one answer. Streaming, conversation context, and chat history are future work. The service worker does not cache chat content.
