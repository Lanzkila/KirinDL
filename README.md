<div align="center">

<img src="app/src/main/res/drawable/splash_logo.png" width="142" alt="KirinDL Logo">

# KirinDL

### Media • Gallery • Batch

Android downloader powered by **yt-dlp** and **gallery-dl**, with batch workflows, updateable engines, Gallery DL support, and signed multi-architecture releases.

| Stable | Pre-release |
|----------|---------|
| <div align="center"> [![Stable version](https://img.shields.io/github/v/release/Lanzkila/KirinDL?label=Latest&labelColor=06599d&color=043b69)](https://github.com/Lanzkila/KirinDL/releases/latest) [![Stable downloads](https://img.shields.io/github/downloads/Lanzkila/KirinDL/latest/total?label=Latest%20Downloads&labelColor=27303D&color=0D1117&logo=github&logoColor=FFFFFF)](https://github.com/Lanzkila/KirinDL/releases/latest) [![Stable build](https://img.shields.io/github/actions/workflow/status/Lanzkila/KirinDL/android.yml?label=Stable&labelColor=06599d&color=043b69)](https://github.com/Lanzkila/KirinDL/actions/workflows/android.yml) | <div align="center"> [![Pre-release version](https://img.shields.io/github/v/release/Lanzkila/KirinDL-Dev?include_prereleases&sort=date&filter=*dev-*&label=Latest&labelColor=2c2c47&color=1c1c39)](https://github.com/Lanzkila/KirinDL-Dev/releases/latest) [![Pre-release downloads](https://img.shields.io/github/downloads/Lanzkila/KirinDL-Dev/latest/total?label=Latest%20Downloads&labelColor=27303D&color=0D1117&logo=github&logoColor=FFFFFF)](https://github.com/Lanzkila/KirinDL-Dev/releases) [![Pre-release build](https://img.shields.io/github/actions/workflow/status/Lanzkila/KirinDL-Dev/kirindl-dev-release.yml?label=Pre-release&labelColor=2c2c47&color=1c1c39)](https://github.com/Lanzkila/KirinDL-Dev/actions/workflows/kirindl-dev-release.yml) |

[![Stars](https://img.shields.io/github/stars/Lanzkila/KirinDL?style=flat-square&logo=github)](https://github.com/Lanzkila/KirinDL/stargazers)
[![Forks](https://img.shields.io/github/forks/Lanzkila/KirinDL?style=flat-square&logo=github)](https://github.com/Lanzkila/KirinDL/forks)
[![Downloads](https://img.shields.io/github/downloads/Lanzkila/KirinDL/total?style=flat-square&logo=github&label=Downloads)](https://github.com/Lanzkila/KirinDL/releases)
[![Release](https://img.shields.io/github/v/release/Lanzkila/KirinDL?style=flat-square&label=KirinDL&cacheSeconds=60)](https://github.com/Lanzkila/KirinDL/releases)

[![License](https://img.shields.io/github/license/Lanzkila/KirinDL?style=flat-square)](LICENSE)

[![yt-dlp stable](https://img.shields.io/github/v/release/yt-dlp/yt-dlp?style=flat-square&label=yt-dlp%20stable)](https://github.com/yt-dlp/yt-dlp/releases/latest)
[![gallery-dl stable](https://img.shields.io/github/v/release/mikf/gallery-dl?style=flat-square&label=gallery-dl%20stable)](https://codeberg.org/mikf/gallery-dl/releases)

[![Repository views](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FLanzkila%2FKirinDL%2Fmain%2F.github%2Fdata%2Frepo-views.json%3Fv%3D20261116-2&style=flat-square&cacheSeconds=300)](https://github.com/Lanzkila/KirinDL/graphs/traffic)
[![Last visited](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FLanzkila%2FKirinDL%2Fmain%2F.github%2Fdata%2Flast-visited.json%3Fv%3D20261116-2&style=flat-square&cacheSeconds=300)](https://github.com/Lanzkila/KirinDL/graphs/traffic)

**Fork lineage:** Seal → SealPlus → KirinDL

</div>

<details>
<summary><strong>✦ Features</strong></summary>

### Media Downloader
Powered by **yt-dlp**.

- Video and audio downloads
- Quality / format selection
- Playlists and batch workflows
- Subtitles, metadata and thumbnails
- SponsorBlock
- FFmpeg processing
- aria2 integration
- Custom yt-dlp commands
- Download queue, history and background downloading
- Phase-aware progress for Video, Audio, Fragments, Merge and Processing

### Gallery DL
Powered by **gallery-dl**.

- Single and batch Gallery URLs
- Persistent queue and history
- Extractor preflight and preview
- Cookies support
- Config import / export
- Expert JSON configuration
- Gallery DL engine updates from Codeberg
- Global Feed and Kirin Search integration

</details>

<details>
<summary><strong>✦ Engine Updates</strong></summary>

KirinDL keeps its engines separate from the APK release cycle.

**yt-dlp**
- Stable
- Nightly

**gallery-dl**
- Updateable from the active Codeberg source

This allows extractor and compatibility fixes to arrive without waiting for a new KirinDL APK.

</details>

<details>
<summary><strong>✦ Releases</strong></summary>

Official releases:

https://github.com/Lanzkila/KirinDL/releases

Stable releases support:

- Universal
- arm64-v8a
- armeabi-v7a
- x86
- x86_64
- SHA-256 checksums

**Package:** `com.kirin.downloader`

Release APKs are signed and verified in GitHub Actions before publishing.

</details>

<details>
<summary><strong>✦ Build</strong></summary>

### Debug

```bash
./gradlew assembleGenericDebug --stacktrace --no-daemon --no-configuration-cache
```

### Release

```bash
./gradlew assembleGenericRelease --stacktrace --no-daemon --no-configuration-cache
```

Native targets:

```text
arm64-v8a
armeabi-v7a
x86
x86_64
```

</details>

<details>
<summary><strong>✦ Stack</strong></summary>

Kotlin • Jetpack Compose • Material 3 • yt-dlp • gallery-dl • Chaquopy • FFmpeg • aria2 • Room • Koin • Coil • OkHttp

</details>

<details>
<summary><strong>✦ Notes</strong></summary>

Site support follows the upstream extraction engines and can change over time. Some sites may require authentication, cookies, newer engine versions, or additional runtime helpers.

Only download content that you have permission or the rights to save.

</details>

<details>
<summary><strong>✦ Open Source Credits</strong></summary>

KirinDL builds on:

- **Seal** — https://github.com/JunkFood02/Seal
- **SealPlus** — https://github.com/MaheshTechnicals/Sealplus
- **YTDLnis — Denis Çerri** (reference for the update inbox, in-app APK download progress, cancellation and installer handoff) — https://github.com/deniscerri/ytdlnis
- **yt-dlp** — https://github.com/yt-dlp/yt-dlp
- **youtubedl-android** — https://github.com/yausername/youtubedl-android
- **gallery-dl** — https://codeberg.org/mikf/gallery-dl
- **aria2** — https://github.com/aria2/aria2
- **FFmpeg** — https://ffmpeg.org/

Upstream copyright, license notices and attribution remain with their respective projects and contributors.

</details>

<details>
<summary><strong>✦ License</strong></summary>

KirinDL is distributed under the **GNU General Public License v3.0 (GPL-3.0)**.

See [LICENSE](LICENSE).

</details>

---

<div align="center">

### KirinDL

**Media • Gallery • Batch**

Powered by yt-dlp + gallery-dl.

</div>
