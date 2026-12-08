# FLOW Cloud AI Worker

This Worker securely proxies FLOW chat requests to Cloudflare Workers AI. The model runs in Cloudflare's hosted infrastructure; no model weights or AI provider key are stored in the Android APK.

## Free allowance

Cloudflare Workers AI currently includes 10,000 Neurons per day on the Free plan. The allowance is shared across the account and resets daily. If it is exhausted, chat requests will pause until the allowance resets. Model availability and quotas can change; check Cloudflare's current pricing and model catalog before deployment.

## Account and secrets

A parent/guardian or other eligible adult account owner should create and manage the Cloudflare account and deployment.

Set one Worker secret:
- `FLOW_ACCESS_TOKEN`: a long, random private token shared only with your FLOW app configuration.

Do not commit the token to GitHub or paste it into source code. The Worker uses a Cloudflare AI binding, so no separate model-provider API key is needed.

## Deploy

1. From this folder, install/use Wrangler on a computer with Node.js.
2. Run `npx wrangler secret put FLOW_ACCESS_TOKEN` and enter a long random token when prompted.
3. Run `npx wrangler deploy`.
4. Copy the deployed Worker URL (for example, `https://flow-cloud-ai.<your-subdomain>.workers.dev`) into FLOW Cloud AI settings. The app accepts the base URL and adds `/chat`.

## API

POST `/chat`
Headers: `Authorization: Bearer <FLOW_ACCESS_TOKEN>`, `Content-Type: application/json`
Body: `{"prompt":"..."}`
Response: `{"text":"..."}`

The Worker uses `@cf/meta/llama-3.1-8b-instruct`. It requires a valid bearer token and limits prompt length. Do not send private or sensitive conversations to a hosted AI service.
