<div align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" alt="Muzix" width="140" />
  <h1>Muzix</h1>
  <p><strong>Free, ad-free YouTube Music client &amp; local audio player for Android</strong></p>
  <p>
    <a href="https://github.com/jpcmpc123/Muzix/releases/latest">
      <img src="https://img.shields.io/github/v/release/jpcmpc123/Muzix?style=for-the-badge&logo=github&label=Latest%20Release" alt="Latest Release" />
    </a>
    <a href="https://github.com/jpcmpc123/Muzix/releases">
      <img src="https://img.shields.io/github/downloads/jpcmpc123/Muzix/total?style=for-the-badge&logo=android&label=Downloads" alt="Total Downloads" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/github/license/jpcmpc123/Muzix?style=for-the-badge" alt="License: GPLv3" />
    </a>
  </p>
  <p>
    <a href="https://github.com/jpcmpc123/Muzix/releases/latest"><strong>⬇️ Download Latest APK</strong></a>
    &nbsp;·&nbsp;
    <a href="#whats-new-compared-to-simpmusic">What's New</a>
    &nbsp;·&nbsp;
    <a href="#screenshots">Screenshots</a>
    &nbsp;·&nbsp;
    <a href="#features">Features</a>
    &nbsp;·&nbsp;
    <a href="#installation">Installation</a>
    &nbsp;·&nbsp;
    <a href="#credits">Credits</a>
  </p>
</div>

---

**Muzix** is an open-source Android music player (GPLv3, based on SimpMusic) that combines **ad-free YouTube Music / YouTube streaming** with a built-in **On-Device local music player**, an **audiophile Float32 audio pipeline**, **synced & translated lyrics**, and **four customizable Now Playing styles**.

## What's new compared to SimpMusic?

Muzix builds upon upstream SimpMusic with an independent audio engine, local playback, UI customization, and clean FOSS packaging:

| Area | What Muzix adds / improves |
|---|---|
| **Audiophile Float32 DSP & Parametric EQ** | Dedicated Float32 pipeline with **10-band Vicanek parametric EQ** + custom saved profiles, **AutoEq** headphone presets (live preview & save), **cut-only linear ReplayGain**, **−1.0 dBTP lookahead limiter** with live **Gain Reduction (GR) meter**, **3-mode Bass Mono** (`Off` / `On` / `Auto`), Delay, Reverb, and Cast DSP bypass banner |
| **On-Device Local Music Player** | Dedicated **On Device** tab for local files (**MP3, M4A/MP4, FLAC, OGG/Opus, WAV, AAC, WebM, AMR, AC3/AC4**) browsable by Songs, Folders, Artists, and Albums |
| **4 Now Playing Styles & OLED UI** | Choose between **Spotify**, **Material 3 Expressive**, **Apple Music**, and **SoundCloud** layouts, **Pure Black OLED** theme, collapsing YouTube Music Library chip bar, optimized native **Daily Discover** hero carousel, and persistent `SmoothMarqueeText` |
| **Offline Resilience & Smart Downloads** | `CollectionDownloadCoordinator` with safe cancel/remove UX, automatic offline mode surfacing cached songs in Downloads, network switch & `MediaCodec 4006` error recovery, and 4-tier **Quick picks** fallback filtering OMV/UGC clips |
| **Song Recognition & Synced Lyrics** | Built-in microphone **Song Recognition** (+ Quick Settings tile) and multi-engine synced lyrics (**LRCLIB, SimpMusic Lyrics, BetterLyrics, Spotify, Paxsenix, YouTube Transcript**) with native **TTML & DeepL** translation |
| **Clean FOSS Build & Windows Desktop** | Dedicated **`foss`** Android build (no Sentry, no Google Play Services Cast, no `DEPENDENCY_INFO_BLOCK`, no `REQUEST_INSTALL_PACKAGES`, opt-in updater) alongside **`full`**, native **Windows x64** installers (`.msi` + `.zip`), and independent package ID (`com.jpcmpc123.muzix`) that installs side-by-side with SimpMusic |

## Screenshots

<p align="center">
  <img src="docs/screenshots/now-playing-apple.jpg" alt="Now Playing — Apple Music style" width="240" />
  &nbsp;
  <img src="docs/screenshots/now-playing-spotify.jpg" alt="Now Playing — Spotify style" width="240" />
  &nbsp;
  <img src="docs/screenshots/synced-lyrics.jpg" alt="Synced Lyrics" width="240" />
</p>
<p align="center">
  <img src="docs/screenshots/artist-oled.jpg" alt="Artist Page — Pure Black OLED" width="240" />
  &nbsp;
  <img src="docs/screenshots/album-oled.jpg" alt="Album Page — Pure Black OLED" width="240" />
  &nbsp;
  <img src="docs/screenshots/equalizer-dsp.jpg" alt="10-Band Parametric Equalizer & DSP" width="240" />
</p>

## Features

### 🎵 Streaming & Audiophile Playback
- **Ad-free YouTube & YouTube Music playback** with background play, smart caching, offline downloads, and automatic network recovery
- **Fast stream startup** with high-bitrate Opus/AAC selection (`drc=false`) and resilient mobile-network reconnection
- **Audiophile Float32 DSP pipeline** with linear **ReplayGain** loudness normalization, **10-band Vicanek parametric equalizer** with saved custom profiles, **AutoEq** headphone presets, Delay, Reverb, and system EQ support
- **Output device switcher** (speaker, headphones, Bluetooth, or Cast) without changing audio routing for other apps
- **Crossfade**, gapless transitions, preferred audio language for multi-track videos, and optional 1080p video playback with captions

### 📂 On-Device Local Music Player
- Dedicated **On Device** library tab for playing audio files stored on your phone (**MP3, M4A/MP4, FLAC, OGG/Opus, WAV, AAC, WebM, AMR, AC3/AC4**)
- Browse local audio by **Songs, Folders, Artists, and Albums** with fast search and instant offline playback

### 🎨 Customizable Player & UI
- **Four Now Playing styles**: **Spotify**, **Material 3 Expressive**, **Apple Music**, and **SoundCloud**
- **Pure Black OLED dark theme**, dynamic Material You colors, Liquid Glass effects, Spotify Canvas, and animated covers
- **Home screen widgets** (turntable, playlists, and listening stats) and **Android Auto** support

### 📝 Synced Lyrics & Translation
- **Line-by-line & word-by-word synced lyrics** from multiple sources (LRCLIB, SimpMusic Lyrics, BetterLyrics, Spotify, and YouTube Transcript)
- Built-in **lyrics translation**, romanization, lyrics editor, timing offset adjustment, full-screen landscape mode, and shareable lyric cards

### 📚 Library, Discovery & Integrations
- **YouTube Music sync**: playlists, liked music, subscribed artists, personalized Home, Charts, Podcasts, Moods & Genres, and live radios
- **Song recognition** (identify music playing around you directly inside Muzix)
- **Muzix Wrapped** annual recap, monthly summary playlists, and local listening statistics
- **Power-user integrations**: multi-account YouTube support, Last.fm scrobbling, SponsorBlock, Return YouTube Dislike, YouTube comments, Sleep Timer, Discord Rich Presence, Listen Together, and **in-app GitHub Releases updater**

> **Note:** Because streaming relies on YouTube Music, occasional playback disruptions can occur when external service endpoints change.

## Installation

Muzix builds are published through **[GitHub Releases](https://github.com/jpcmpc123/Muzix/releases/latest)** (Android APKs + Windows x64 `.msi` / portable `.zip`).

### Full vs. FOSS Variants

| Variant | What's included | Best for |
|---|---|---|
| **`Muzix-full-*`** | Includes Google Cast support, Last.fm integration, Sentry crash reporting, and automatic in-app GitHub Releases updater | General Android users downloading directly from GitHub Releases |
| **`Muzix-foss-*`** | **100% FOSS:** strips Google Play Services Cast, Sentry, `DEPENDENCY_INFO_BLOCK`, and `REQUEST_INSTALL_PACKAGES`; auto-update checks are **opt-in (off by default)** | **IzzyOnDroid / F-Droid / Obtainium** and users who want zero proprietary dependencies |

### Which architecture APK should I download?

| APK File | Best For |
|---|---|
| `Muzix-<variant>-arm64-v8a-release.apk` | **Most modern Android phones (Recommended — smallest download)** |
| `Muzix-<variant>-armeabi-v7a-release.apk` | Older 32-bit ARM Android devices |
| `Muzix-<variant>-x86_64-release.apk` | x86_64 emulators / tablets / Chromebooks |
| `Muzix-<variant>-universal-release.apk` | Works on all Android architectures |

*(Replace `<variant>` with `full` or `foss`.)*

- Muzix uses package ID `com.jpcmpc123.muzix`, so it installs cleanly alongside other music apps (including official SimpMusic).
- **Updates:** `full` checks GitHub Releases automatically and supports in-app installation; `foss` defaults auto-checks to **off** (opt-in) and opens GitHub Releases in your browser when enabled, or can be tracked with **[Obtainium](https://github.com/ImranR98/Obtainium)** using `https://github.com/jpcmpc123/Muzix`:

<p>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.jpcmpc123.muzix%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fjpcmpc123%2FMuzix%22%2C%22author%22%3A%22jpcmpc123%22%2C%22name%22%3A%22Muzix%20%28FOSS%29%22%2C%22additionalSettings%22%3A%22%7B%5C%22apkFilterRegEx%5C%22%3A%5C%22Muzix-foss-.%2A%5C%5C%5C%5C.apk%24%5C%22%2C%5C%22autoApkFilterByArch%5C%22%3Atrue%7D%22%7D">
    <img src="https://img.shields.io/badge/Get_it_on-Obtainium_(FOSS)-8a2be2?style=for-the-badge&logo=android&logoColor=white" alt="Get it on Obtainium (FOSS)" />
  </a>
  &nbsp;
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.jpcmpc123.muzix%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fjpcmpc123%2FMuzix%22%2C%22author%22%3A%22jpcmpc123%22%2C%22name%22%3A%22Muzix%20%28Full%29%22%2C%22additionalSettings%22%3A%22%7B%5C%22apkFilterRegEx%5C%22%3A%5C%22Muzix-full-.%2A%5C%5C%5C%5C.apk%24%5C%22%2C%5C%22autoApkFilterByArch%5C%22%3Atrue%7D%22%7D">
    <img src="https://img.shields.io/badge/Get_it_on-Obtainium_(Full)-4f46e5?style=for-the-badge&logo=android&logoColor=white" alt="Get it on Obtainium (Full)" />
  </a>
</p>

## Privacy

Muzix contains **no ads, no trackers, and no telemetry servers**. If you sign in with a YouTube account and enable watch history reporting, the app communicates directly with YouTube Music APIs only to sync your library and improve recommendations.

## Disclaimer

Muzix is free and open-source software (GPLv3) created for personal and educational use, with no commercial purpose and no ads. The application does not host, distribute, or store copyrighted media files — all streamed content is accessed directly from public YouTube / YouTube Music platforms.

## Credits

**Based on [SimpMusic](https://github.com/maxrave-dev/SimpMusic) by `maxrave-dev`, licensed under the GNU General Public License v3.0.**

- Upstream repository: [maxrave-dev/SimpMusic](https://github.com/maxrave-dev/SimpMusic)
- License: [GNU GPLv3](LICENSE)
- Maintainer: [jpcmpc123](https://github.com/jpcmpc123)

Other open-source projects & services used or inspiring this app:
- [InnerTune](https://github.com/z-huang/InnerTune/)
- [SmartTube](https://github.com/yuliskov/SmartTube)
- [SponsorBlock](https://sponsor.ajay.app/)
- [LRCLIB](https://lrclib.net/)
- [Metrolist](https://github.com/MetrolistGroup/Metrolist)
