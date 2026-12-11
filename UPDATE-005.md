# LILI8K — Update 005 (0.3.9)

- QR transfer remains local to the LILI8K app and the TV's Wi-Fi/Ethernet LAN.
- The QR page clearly identifies LILI8K as the only destination; it does not forward subscriptions to any other app.
- Existing subscriptions are retained. A received subscription replaces only an entry with the same subscription key; otherwise it is appended.
- The QR status now displays the actual dynamically assigned listening port instead of a hard-coded port.
- App version: 0.3.9 (versionCode 12).

## Verification scope
GitHub Actions runs unit tests and assembles the debug APK. A successful CI build does not replace a real phone-to-TV QR scan test on the same local network.

- Added the independent **LILI ISLAM** section inside LILI8K (no external app files or data imported).
- Quran reader loads the 114-surah index and Uthmani Arabic surah text from AlQuran Cloud.
- Quran listening supports full-surah streaming and a selectable set of reciters through the Islamic Network CDN.
- Prayer times can be requested by entering a city; the screen warns that calculation methods can differ from local mosque schedules.
- Added an initial adhkar collection and links to Islamic book resources, including Hisn al-Muslim.
- App version: 0.4.0 (versionCode 13).

## Additional verification still required
- Run Android unit tests and assemble the debug APK after these changes.
- Test Quran text loading, all reciter audio URLs, prayer-time responses, Arabic layout and remote-control navigation on an Android TV and a phone.
- The prayer-time city is currently entered manually; automatic device location and prayer notifications are not included in this first implementation.
- Book resources open from their source websites; they are not bundled for offline reading.

- Added a dedicated **الدعاء والرقية** tab inside LILI ISLAM.
- Added selected Quranic and Prophetic supplication texts for healing and general dua.
- Added six Arabic ruqyah recitations attributed by IslamHouse to Nasser Al-Qatami, Faris Abbad, Ahmed Al-Ajmi, Mishary Al-Afasy, Saad Al-Ghamdi, and Yasser Al-Dosari.
- Added four audio parts of the reading **الدعاء ويليه العلاج بالرقى من الكتاب والسنة**.
- Each recording has an in-app ExoPlayer stream action and a link to its source page for attribution.
- App version: 0.4.1 (versionCode 14).

## Dua and ruqyah audio validation
- Recording metadata and direct audio URLs were obtained from the corresponding IslamHouse Arabic audio pages.
- Direct playback from the app has not yet been verified on a real Android device; network playback and remote-control behavior remain part of the next CI/device test.
- Recordings are streamed from their original hosts and are not copied into the LILI8K repository.
- The phrase «دعاء المارد» needs clarification before adding a matching item; it has not been guessed or inserted.

- Expanded the dua and ruqyah screen with home-entry/exit remembrances and protection supplications.
- Added links to a categorized Arabic audio library containing ruqyah, adhkar, qiyam supplications, Quran completion duas, and well-known duas by multiple reciters.
- Added a source reference for documented home remembrances.
- App version: 0.4.2 (versionCode 15).
- Audio library links open the original publisher page; they are not falsely represented as individually embedded audio tracks until direct stream URLs are confirmed.
