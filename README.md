# AI Assistant Pro

An Android-first, responsive AI assistant web app / installable PWA with a premium dark interface. It includes chat, voice input, Urdu/English/Roman Urdu translation, image generation, study assistance, PDF summarization, content drafting, local chat history, profile preferences, and plan setup screens.

## Run the app

Serve the repository as a static site over HTTPS (or localhost during development), then open `index.html`. On supported Android browsers, use **Install app / Add to Home screen** to install the PWA. `manifest.webmanifest` and `sw.js` provide install metadata and an offline app shell. Offline mode does not provide AI responses.

## Important: connect a real AI backend

The frontend intentionally does **not** contain an AI API key or generate pretend AI answers. When no backend is configured, AI features explain that setup is required. The browser code expects a same-origin backend by default. To use a different backend, add this tag in the document `<head>` and set an HTTPS base URL:

```html
<meta name="ai-api-base" content="https://api.example.com">
```

Implement these server routes (the server must hold provider credentials in environment secrets and enforce authentication, rate limits, file-size limits, usage quotas, and provider error handling):

| Method | Route | Request | Expected response |
| --- | --- | --- | --- |
| GET | `/api/health` | — | `{ "status": "ok" }` |
| POST | `/api/assistant/chat` | `{ "message": "...", "language": "English", "history": [{"role":"user|assistant","content":"..."}] }` | `{ "reply": "..." }` |
| POST | `/api/assistant/translate` | `{ "source": "...", "target": "...", "text": "..." }` | `{ "translation": "..." }` |
| POST | `/api/assistant/image` | `{ "prompt": "..." }` | `{ "imageUrl": "https://...", "revisedPrompt": "..." }` |
| POST | `/api/assistant/study` | `{ "prompt": "...", "language": "..." }` | `{ "result": "..." }` |
| POST | `/api/assistant/content` | `{ "prompt": "...", "format": "...", "language": "..." }` | `{ "result": "..." }` |
| POST | `/api/assistant/pdf` | `multipart/form-data`: `file` (PDF), `instructions`, `language` | `{ "summary": "..." }` |

Return non-2xx errors as JSON, e.g. `{ "error": "A clear, safe message for the user" }`. The client sends cookies for session-based auth; configure appropriate secure cookie and CSRF protections. If using a separate API origin, configure CORS narrowly for your app origin. Do not use wildcard origins with credentials.

## Integrations that require setup

- **AI:** Connect a provider from your backend. Choose providers/models appropriate to your privacy, safety, and regional requirements.
- **Voice:** Uses browser/device `SpeechRecognition` where supported. Availability, permission prompts, and Urdu recognition quality vary by Android browser/device. Voice recognition is not an AI answer service.
- **Authentication and Google sign-in:** UI identifies setup requirements; connect a real auth provider and verify ID tokens server-side before enabling account features.
- **Subscriptions and usage limits:** UI does not take payments. Add Google Play Billing for a native Android distribution (or a compliant billing service), validate purchases on the server, and enforce quotas server-side.
- **Persistence:** Chat history and display/language preferences are stored in this browser only. For account sync, add authenticated server storage, authorization checks, retention controls, and deletion/export flows.

## Android / Play Store path

This repository is a web app/PWA, not a compiled native Android project. For a Play Store app, wrap the hosted, HTTPS app with a maintained Android WebView/Trusted Web Activity solution or build a native Android client. Before release, implement and test the backend, authentication, privacy policy and data disclosures, consent, billing, accessibility, Android permissions, Play integrity/security requirements, and store assets. Do not claim account security, AI functionality, or subscriptions until the corresponding services are deployed and tested.

## Privacy and offline behavior

The service worker caches the app shell only; AI requests require internet. Avoid entering sensitive or confidential information unless you have reviewed the configured AI provider and backend privacy policies. This project is a starter and is not security-audited. Deploy only over HTTPS and have the backend validate all inputs and uploaded PDFs.
