# M1 AI Backend — Claude

This service connects the M1OS Android client to Anthropic Claude. It uses only
Node.js built-in modules and the built-in fetch API (Node 20+).

## Required server environment variables

- ANTHROPIC_API_KEY — Anthropic Developer API key. Server-side secret only.
- M1_CLIENT_TOKEN — long random bearer token shared with the test client.
- CLAUDE_MODEL — exact Claude model identifier enabled for your Anthropic account.
- PORT — optional; defaults to 8080.
- ANTHROPIC_VERSION — optional; defaults to 2026-10-21.

Do not put real secrets in GitHub, the APK, screenshots, issue reports, or chat.

## Run locally

1. Install Node.js 20 or newer.
2. Set the environment variables in your hosting environment or local shell.
3. Run `npm start`.
4. Check `GET /health`.
5. Configure the Android M1 AI screen with the HTTPS public base URL and the
   matching M1 client token.

The chat endpoint is `POST /v1/chat/completions`. It accepts the lightweight
OpenAI-compatible payload already sent by M1AiActivity and translates it to
Anthropic's `POST /v1/messages` API. The provider model is selected only by
the server's CLAUDE_MODEL setting.

## Deployment and security

Deploy behind a platform-provided HTTPS endpoint. Set secrets using the host's
secret manager, not a committed .env file. Use a unique, high-entropy
M1_CLIENT_TOKEN for private testing and configure platform-level request limits.
The built-in per-IP limiter is a basic extra guard, not a substitute for a
production gateway, persistent rate limiting, per-device identity, monitoring,
or spend limits.

The shared client token can be extracted from a modified APK or rooted device;
it is not equivalent to user authentication. Do not expose a public production
service with one shared token. Before public release, add per-install/user
authentication and provider-side spend monitoring. Do not log prompts or API
keys. Restrict access to the hosting dashboard and rotate exposed credentials.

The backend intentionally does not enable browser CORS because the Android
client uses native HTTP. It accepts HTTPS at the deployment layer; never expose
the service over plain public HTTP.
