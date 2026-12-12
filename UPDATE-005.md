# LILI8K — Update 005 (0.5.1)

## Consolidated scope

### IPTV subscriptions and playback
- Keep M3U, M3U8, Xtream and Stalker subscription types distinct and available in the subscription manager.
- Accept subscriptions with no expiry date or an unreadable/unknown expiry date; only reject an expiry date that the provider explicitly reports and that is confirmed to be in the past.
- Xtream expiry is checked conservatively from `player_api.php` when metadata is available. Missing, malformed, unreachable, or redirected expiry metadata is treated as unknown, not expired.
- M3U/M3U8 and Stalker expiry is not assumed when the source does not provide a reliable expiry field.
- Existing adult-content parental controls, PIN protection, saved subscriptions, encrypted credentials, player, channel browser, and Internet QR transfer remain part of this update.

### LILI ISLAM
- Quran reader with the 114-surah index and Uthmani Arabic text.
- Quran listening with selectable reciters.
- Prayer times default to Skikda, Algeria, using Aladhan calculation method 19 (Algeria); users can change the city.
- Dedicated dua and ruqyah tab with Quranic/Prophetic supplications, home remembrances, protection adhkar, and audio ruqyah recordings from their source hosts.
- Added daily prayer alarms for Fajr, Dhuhr, Asr, Maghrib, and Isha, with an individual on/off switch for each prayer.
- Fajr uses a separate Fajr adhan recording; the other four prayers use their corresponding adhan recordings.
- Alarm schedules are restored after reboot/time/time-zone changes and prayer times are refreshed periodically through WorkManager.
- Adhan playback runs through a media-playback foreground service. Audio is streamed from the original Internet Archive collection; it is not bundled offline.
- Added a test-adhan button and links to Android exact-alarm and notification settings.

### Version
- 0.5.1 / versionCode 24.
- The GitHub Actions release workflow publishes tag `v0.5.1` from `main` after the final update is merged.

## Verification and known limitations
- GitHub Actions must run the complete unit-test suite and assemble the debug APK for this exact commit before the update is considered build-verified.
- Real Android phone/Android TV tests are still required for adhan playback while the app is closed, exact-alarm permission, notification permission, battery restrictions, boot restore, and daily refresh.
- Adhan audio is streamed; no internet at prayer time means the full adhan cannot be fetched. An offline audio package can be considered after confirming redistribution rights and app size.
- Exact alarms may fall back to inexact alarms until the user grants Android's exact-alarm access.
- The Cloudflare Internet QR relay is deployed at `https://lili8k-subscription-relay.rokhoualin.workers.dev`. The TV generates one QR, the phone scans it and submits one subscription, and the TV receives and saves it automatically. The app uses the fixed relay address; users do not configure a relay URL. GitHub Actions runs a phone-to-TV relay round-trip smoke test after deployment. A real phone/TV scan remains the final device check.
- The signed Release APK remains conditional on the four stable signing secrets being configured in GitHub Actions. Without them, only the debug APK is produced and update-over-update installation with a production signature cannot be guaranteed.
- In-app update discovery reads the latest GitHub Release. The new release is published only after merge to `main`; it is not published from this feature branch.
- Books and external audio catalogs open/stream from their original publishers; they are not all bundled for offline use.
- TV remote, channel switching, all provider-specific playlists, and real subscription playback require device/provider testing; unit tests cannot prove those real-world integrations.

## Update 005 acceptance checklist
- [ ] CI unit tests pass on the final Update 005 commit.
- [ ] Debug APK artifact exists for the final commit.
- [ ] Signed Release APK is built after stable signing secrets are configured.
- [ ] Release `v0.4.3` is published from `main`.
- [ ] Test M3U/M3U8, Xtream and Stalker with permitted provider accounts.
- [ ] Verify no-expiry and unknown-expiry subscriptions remain accepted; only confirmed past expiry is rejected.
- [ ] Test Internet QR transfer with the phone and TV on different networks; verify the TV saves the received subscription.
- [ ] Test parental PIN/adult blocking and IPTV playback on phone and Android TV.
- [ ] Test each prayer alarm, Fajr adhan, notification settings, exact alarm, reboot restore and daily refresh on real hardware.
