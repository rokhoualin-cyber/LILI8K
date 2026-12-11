# LILI8K — Release 003 (0.3.7 / Build 10)

## Included in this build
1. QR receiver startup now performs a local socket readiness check before displaying the QR code.
2. QR phone page clarifies that it only sends a new subscription and uses the local Wi-Fi flow.
3. QR page visual styling aligned with the premium gold identity.
4. Settings subscription cards explicitly show that expiry is unknown until the provider supplies a verifiable expiry date.
5. Diagnostics report the selected subscription state without inventing provider expiry information.
6. App intro palette changed to a premium black-and-gold cinema treatment.
7. Launcher logo mark changed to the gold identity.
8. Launcher foreground mark changed to the gold identity.
9. Streaming shortcut row removes the framed tiles; failed remote logo loads get a visual wordmark fallback.
10. Player auto-hide controls and clipboard paste/select editing remain enabled from the existing implementation.

## Verification notes
- Version: 0.3.7, versionCode 10.
- QR transfer is still a same-Wi-Fi feature; this release does not claim internet relay support.
- Provider expiry is not guessed. It is shown as unknown unless a provider-specific expiry check is implemented and returns a date.
- CI build and unit tests must pass before this release is marked ready for installation.
- Real-device QR scanning and actual streaming-provider behavior require device testing.
