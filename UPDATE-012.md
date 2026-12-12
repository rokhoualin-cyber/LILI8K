# LILI8K — Update 0.11.1

- Check the latest published GitHub Release automatically on every launch after the intro, on phone and Android TV.
- If a newer version has an HTTPS APK asset, show the French update dialog.
- Download with Android DownloadManager and show its completion notification.
- After download, hand the APK to Android Package Installer through a scoped FileProvider URI.
- If Android requires install-from-this-source authorization, open the system setting and explain that the user must allow it.
- Version: 0.11.1; versionCode: 26.

Important: this checker reads the latest **published GitHub Release**. A successful build on this branch alone does not make the update visible. The signed APK must be published as a GitHub Release after CI and phone/TV QA. The workflow currently publishes releases from main only.
