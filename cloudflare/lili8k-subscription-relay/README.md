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

After deployment, check https://YOUR-WORKER.workers.dev/health. It should return JSON with status ready.

## Android TV API contract

1. TV sends POST /api/sessions with no body. The response includes phoneToken, tvSecret, expiresIn, and url. Encode url as the QR. Keep tvSecret only in TV memory.
2. Phone opens the QR URL and submits the form. The page can submit only one subscription.
3. TV polls POST /api/take every few seconds with JSON containing phoneToken and tvSecret. HTTP 202 means pending; HTTP 200 returns the subscription exactly once. Stop polling on success, expiry, or cancellation.

The Android app is not yet wired to this API in this commit. Do not mark Internet QR complete until Android integration and a real phone-to-TV test succeed.
