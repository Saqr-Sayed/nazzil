# نَزِّل · Nazzil

**English** · [العربية (Default)](README.md)

![Nazzil — a calm, Arabic-first Android front-end for yt-dlp](docs/brand/banner.png)

**Paste a link. Pick a quality. Nazzil downloads it — video, audio, or a whole playlist — right on your phone.**
No accounts, no ads, no telemetry. Just a quiet, warm interface on top of the full power of [yt-dlp](https://github.com/yt-dlp/yt-dlp).

---

## What it does

- **Video & audio from 1000+ sites** through yt-dlp — up to 4K, with vertical Shorts labelled and selected by their shorter side (1080×1920 counts as 1080p).
- **Playlists** — the whole list, just the current video, or selected entries (first 100 shown for picking); optional one-folder-per-playlist.
- **Audio extraction** — MP3, M4A, Opus, FLAC, WAV or best audio, with a 0–10 quality scale.
- **Extras when you want them** — subtitles (manual or auto, embedded or separate), thumbnails, metadata, chapters, SponsorBlock, download sections, speed limit, proxy and `cookies.txt`.
- **A real download queue** — 1–3 parallel downloads, pause & resume, retry, a live log per task, share/open finished files, and a foreground-service notification that keeps going while you use other apps.
- **Format picker & options** — presets (Best, 1080p, 720p, 480p, MP3, M4A), a manual format sheet, custom format expressions, container/recode choice, and a block-based filename template editor.
- **Arabic first** — full RTL Arabic interface, English as an option, light/dark "paper & ink" themes, and Alexandria + IBM Plex Sans Arabic typography.
- **Self-updating engine** — yt-dlp **2026.12.12** is bundled for offline first run. Auto-update (on by default) fetches the latest stable release once a day when the app opens; manual Stable/Nightly/Master updates roll back automatically if a new build fails to start.

## Screenshots

Captured on a TECNO KM6 (Android 15, 1080×2400) with real short Quran recitations downloaded by **عثمان مشعل الحداد**.

| Home (Arabic) | Analyze | Formats |
|:---:|:---:|:---:|
| ![Home](docs/screenshots/home-ar.png) | ![Analyze](docs/screenshots/analyze-ar.png) | ![Formats](docs/screenshots/formats-ar.png) |

| Options | Downloads | Engine & auto-update |
|:---:|:---:|:---:|
| ![Options](docs/screenshots/options-ar.png) | ![Downloads](docs/screenshots/downloads-ar.png) | ![Engine](docs/screenshots/engine-ar.png) |

| Settings (Arabic) | Home (Dark) |
|:---:|:---:|
| ![Settings](docs/screenshots/settings-ar.png) | ![Home dark](docs/screenshots/home-ar-dark.png) |

| Home (English) | Settings (English) |
|:---:|:---:|
| ![Home English](docs/screenshots/home-en.png) | ![Settings English](docs/screenshots/settings-en.png) |

---

## Download

Grab the APK for your phone from the **[Releases page](https://github.com/Saqr-Sayed/nazzil/releases)**.

| Your phone | APK |
|---|---|
| Most modern Android phones | `Nazzil-<version>-arm64-v8a.apk` |
| Older 32-bit phones (e.g. Galaxy A13 4G) | `Nazzil-<version>-armeabi-v7a.apk` |
| Emulators / x86 devices | `Nazzil-<version>-x86_64.apk` or `Nazzil-<version>-x86.apk` |

- **Android 8.0+ (API 26)** and roughly 300 MB of free storage for the app plus its extracted engine.
- The APKs and the Android App Bundle (`Nazzil-<version>-release.aab`) on the Releases page are **signed with the project's release (upload) key** and are ready to install; the `.aab` is ready to upload to Google Play. (Earlier 1.2.0 testing APKs signed with the debug key are being replaced — if you installed one, uninstall it once before installing the release-signed APK, since the signatures differ.)

### Build from source

You need JDK 17 and Android SDK 36.

```bash
git clone https://github.com/Saqr-Sayed/nazzil.git
cd nazzil
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
./gradlew :app:testDebugUnitTest      # 168 unit tests
./gradlew :app:assembleDebug          # debug APKs, split per ABI
./gradlew :app:assembleRelease        # per-ABI release APKs (R8 + resource shrinking)
./gradlew :app:bundleRelease -PbundleBuild   # Play-ready AAB (all ABIs)
```

Release builds are signed automatically when `keystore.properties` exists in the repository root (kept out of Git). Without it, release outputs stay unsigned for you to sign with your own key.

Outputs land in `app/build/outputs/apk/debug/` and `app/build/outputs/apk/release/`.

---

## How it is built

- **Kotlin**, **Jetpack Compose** (Material 3), Coroutines, kotlinx.serialization, Coil.
- **[youtubedl-android 0.18.1](https://github.com/yausername/youtubedl-android)** supplies the engine: Python 3.12, FFmpeg and QuickJS, with FFmpeg doing merging, audio extraction, subtitles and embedding.
- **No backend.** SQLite stores the task list, SharedPreferences store settings, cookies live in the app-private `noBackupFilesDir`, and finished files go to `Download/<your folder>`.
- The app icon is a tilted cream card holding a terracotta «ن» and a saffron dot on a warm terracotta tile — drawn as adaptive vector layers with a monochrome layer for Android 13+ themed icons.

## Privacy & permissions

- Works entirely on your device. No analytics, no accounts, no tracking.
- Network access is only used for the site you ask yt-dlp to download from and for optional yt-dlp engine updates from GitHub.
- `allowBackup="false"`, cleartext HTTP is blocked, and the FileProvider is limited to the public `Download/` folder.
- Notifications (Android 13+) and storage on Android 8–9 are optional permissions; downloads work without notifications.

## Credits & license

Nazzil is **free software under GPL-3.0** (see [LICENSE](LICENSE)). Built by **Sayed Saqr & Mohammed Elbringy** (السيد صقر ومحمد البرنجي). Privacy policy: [PRIVACY.md](PRIVACY.md).

Powered by [yt-dlp](https://github.com/yt-dlp/yt-dlp) (Unlicense), [youtubedl-android](https://github.com/yausername/youtubedl-android) and FFmpeg (GPL-3.0), Python (PSF-2.0), plus the Alexandria and IBM Plex Sans Arabic fonts (SIL OFL 1.1). Full third-party notices live in [NOTICE](NOTICE) and inside the app under `assets/licenses/`.

Nazzil is an independent project — not affiliated with, endorsed by, or sponsored by YouTube, Google, or any other platform. Please download only content you have the right to download and respect each platform's terms.
