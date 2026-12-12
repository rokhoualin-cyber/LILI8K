# LILI8K Internet QR Relay

This Worker provides one-way subscription pairing. The TV creates a short-lived session; the phone can submit one subscription; only the TV-held receiver secret can retrieve it.

## Security properties

- Separate 256-bit phone and TV secrets. The QR contains only the phone secret; the TV secret stays on the TV.
- Ten-minute expiry with Durable Object alarm cleanup.
- One phone submission and one TV retrieval per session.
- Per-IP session creation limit: five per ten minutes.
- Type and field validation, bounded fields, and request-size limits.
- No wildcard CORS, third-party scripts, external form destinations, or credential logging.
- The subscription is stored only until the TV retrieves it or the session expires.

## Deploy

The Worker name matches the existing Cloudflare Worker. Deploy this directory with Wrangler from a trusted workstation or a Cloudflare Git integration:

    cd cloudflare/lili8k-subscription-relay
    npx wrangler deploy

The first deployment provisions the SQLite-backed PairingStore namespace from wrangler.jsonc. Do not bind this class to an unrelated Worker or select another Worker's existing Durable Object namespace.

The configured production endpoint is https://lili8k-subscription-relay.rokhoualin.workers.dev/health. It should return JSON with status ready. GitHub Actions deploys this Worker and runs an automated create-session, phone-page, submit, and TV-receive round-trip check.

## Enable automatic deployment from GitHub

The repository workflow already contains an optional deployment job. To authorize it without sharing credentials in chat:

1. In Cloudflare, create an account API token using the Edit Cloudflare Workers template, scoped only to the account that owns the existing Worker.
2. In GitHub, open repository Settings → Secrets and variables → Actions → New repository secret. Add:
   - CLOUDFLARE_API_TOKEN — the token value.
   - CLOUDFLARE_ACCOUNT_ID — the account ID shown in the Cloudflare dashboard.
3. Do not paste either value into chat, source files, or commit history. Once both secrets exist, the next push to this branch will run the deployment job.

Cloudflare's official GitHub Actions guide requires the API token and account ID as CI secrets. The workflow uses Wrangler v4 and the checked-in SQLite Durable Object configuration.

## Android TV API contract

1. TV sends POST /api/sessions with no body. The response includes phoneToken, tvSecret, expiresIn, and url. Encode url as the QR. Keep tvSecret only in TV memory.
2. Phone opens the QR URL and submits the form. The page can submit only one subscription.
3. TV polls POST /api/take every few seconds with JSON containing phoneToken and tvSecret. HTTP 202 means pending; HTTP 200 returns the subscription exactly once. Stop polling on success, expiry, or cancellation.

The Android app is wired to this API: the TV creates and displays one QR, the phone opens the subscription form and sends one supported subscription, and the TV receives and saves it automatically. The relay is deployed by GitHub Actions. Automated relay round-trip verification runs after deployment; a physical phone/TV scan is still required for device confirmation.
