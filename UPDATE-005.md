# LILI8K — Update 005 (0.3.9)

- QR transfer remains local to the LILI8K app and the TV's Wi-Fi/Ethernet LAN.
- The QR page clearly identifies LILI8K as the only destination; it does not forward subscriptions to any other app.
- Existing subscriptions are retained. A received subscription replaces only an entry with the same subscription key; otherwise it is appended.
- The QR status now displays the actual dynamically assigned listening port instead of a hard-coded port.
- App version: 0.3.9 (versionCode 12).

## Verification scope
GitHub Actions runs unit tests and assembles the debug APK. A successful CI build does not replace a real phone-to-TV QR scan test on the same local network.
