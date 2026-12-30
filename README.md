# Ronny Browser

*by Ronny Apps*

A production-grade, **offline-first, ad-free** native Android web browser built in **Kotlin + Jetpack Compose (Material 3)**, inspired by Aloha Browser's media-downloading and video-player experience — with **no VPN, no cloud sync, no telemetry, and no ads**.

## Direct APK Download

[![Download Latest APK](https://img.shields.io/badge/Download-RonnyBrowser--latest.apk-38BDF8?style=for-the-badge&logo=android)](https://github.com/Rchavda1036/Ronny-Browser/releases/latest/download/RonnyBrowser-latest.apk)

- **Always-latest signed APK:** [`releases/latest/download/RonnyBrowser-latest.apk`](https://github.com/Rchavda1036/Ronny-Browser/releases/latest/download/RonnyBrowser-latest.apk)
- **Package ID:** `com.ronnyapps.ronnybrowser`
- **Supported Android:** Android 8.0+ (`minSdk = 26`, `targetSdk = 35`) — adaptive layouts for both phones and tablets.
- Every push to `main` increments `versionCode` (`BUILD_NUMBER`) and signs consistently so new APKs upgrade cleanly in place.

## Features

### Core Browser Engine
- Default search engine: **Google** with smart URL/query omnibox and live Bookmark + History autocomplete.
- Multi-tab manager with smooth grid **Tab Switcher** (tab previews, count badge, Normal & **Private/Incognito** tabs that never save history and wipe visited cookies/cache/storage on close).
- Clean New Tab / **Speed Dial** Home page with pinned bookmarks and quick-access pills.
- Auto-hiding bottom navigation bar on scroll (phone) & unified top toolbar (tablet).
- Pull-to-refresh, Desktop Site toggle, Find in Page, Share/Copy URL, History manager with clear-data options.
- Lightweight offline **Ad & Tracker Blocker** inside `shouldInterceptRequest` (global + per-site toggle, blocks popups/redirect traps while keeping same-origin media intact).

### Aloha-Style Dual-Layer Media Sniffing & Floating Media Toolbar
1. **Network Interception:** Detects `.mp4`, `.webm`, `.mkv`, `.m4v`, `.mp3`, `.m4a`, `.m3u8` (HLS), and `.mpd` (DASH) plus `video/*` & `audio/*` MIME types, capturing active `Cookie`, `Referer`, `Origin`, and `User-Agent` headers to avoid `403 Forbidden`.
2. **DOM / JS Injection:** Lightweight observer catches `<video>`, `<audio>`, `<source>`, poster thumbnails, duration, playback events, and Widevine/EME DRM signals gracefully.
3. **Floating Media Toolbar Pill:** Animated collapsible pill with **Play in Built-in Player** and **Download** (with count badge). Opens a Material 3 sheet with parsed HLS quality options (`1080p`, `720p`, `480p`, etc.) + estimated size, editable filename, and Vault folder picker.

### Universal Video Player & Web Fullscreen Gesture Overlay
- **Native Media3 ExoPlayer** (Vault files + remote direct/HLS/DASH streams with captured headers, subtitles, background audio `MediaSession`, and Picture-in-Picture).
- **Touch Gestures:** Left vertical swipe = Brightness HUD • Right vertical swipe = Volume HUD • Double-tap Left/Right = Seek (`-10s`/`+10s`, configurable 5s/10s/15s, consecutive tap accumulation) • Horizontal drag = Timeline scrubbing preview HUD.
- **Controls:** Auto-fading bar, In-Player Download, PiP, **Manual Orientation Toggle** (works even when Android Auto-Rotate is OFF), Speed (`0.5x`–`2.0x`), Aspect Ratio (`Fit`/`Fill`/`Zoom`), and Screen Lock.
- **Web Fullscreen Gesture Overlay:** Wraps `WebChromeClient.onShowCustomView` with the same Brightness/Volume swipes, JS-injected double-tap seek, rotate, lock, and download controls while letting normal single taps reach the site's native HTML5 player.

### Private In-App Vault & Background Download Manager
- All downloaded files are stored strictly inside app-private internal storage (`context.filesDir/vault/`) guarded by `.nomedia` — never indexed by Gallery, Google Photos, or external file managers.
- Foreground service download engine (`dataSync`) with Android 15 timeout safety, **4-thread parallel HTTP range downloading** with pause/resume/cancel/retry, live speed & ETA, and **concurrent HLS (`.m3u8`) segment downloader** with standard `AES-128` decryption & offline assembly.
- Unlimited custom Vault folders, rename/delete/move, multi-select batch actions, local video thumbnails, duration badges, sorting, search, and discreet notification mode.
- **Mandatory Safety Toggle:** *Settings → Downloads & Vault → "Show Public Phone Downloads in Folder/Move Menu"* is **OFF by default** to prevent accidental moves from private Vault storage to public device storage.

### Themes & Customization
- Material 3 with **System Default**, **Light**, **Dark**, and **AMOLED Pure Black** modes.
- 5 selectable accent presets (`Ocean Cyan`, `Electric Indigo`, `Emerald Pulse`, `Sunset Coral`, `Royal Violet`).
- Toggleable **Force Dark Mode on Webpages** via `WebSettingsCompat` algorithmic darkening + CSS fallback.

## Building Locally

```bash
chmod +x gradlew
./gradlew assembleRelease
```

### Signing Configuration
`app/build.gradle.kts` reads signing credentials from environment variables when present:
- `KEYSTORE_FILE`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`
- `BUILD_NUMBER`

In GitHub Actions, set optional repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`. If omitted, builds automatically fall back to the committed consistent keystore (`signing/ronny-browser-release.jks`).
