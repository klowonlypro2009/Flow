# FLOW Cloud AI Worker

This Worker securely proxies FLOW chat requests to the Gemini Developer API. The Gemini key is stored as a Cloudflare Worker secret and is never shipped in the Android APK.

## Required secrets

Set these secrets in the Cloudflare Worker:
- `GEMINI_API_KEY`: API key from the provider account owner.
- `FLOW_ACCESS_TOKEN`: a long, random private token shared with the FLOW app configuration.

Never commit either secret to GitHub. Do not paste them into source code or screenshots.

## Deploy

1. Install Wrangler on a computer with Node.js.
2. From this folder run `npx wrangler secret put GEMINI_API_KEY` and enter the key when prompted.
3. Run `npx wrangler secret put FLOW_ACCESS_TOKEN` and enter a separate long random token.
4. Run `npx wrangler deploy`.
5. Copy the deployed Worker URL (for example, `https://flow-cloud-ai.<your-subdomain>.workers.dev`) into FLOW Cloud AI settings. The app endpoint must end in `/chat`.

The free plan has request and CPU limits. Gemini free-tier quotas and model availability can change. Do not send private or sensitive chat content to the provider.

## API

POST `/chat`
Headers: `Authorization: Bearer <FLOW_ACCESS_TOKEN>`, `Content-Type: application/json`
Body: `{"prompt":"..."}`
Response: `{"text":"..."}`

The Worker intentionally has no public health endpoint that reveals configuration.
