# Ronny Browser

*by Ronny Apps*

A production-grade, **offline-first, ad-free, private** native Android web browser built in **Kotlin + Jetpack Compose (Material 3)** with **Media3 `1.11.2`**, Room DB, and Jetpack DataStore — inspired by Chrome and Aloha Browser's polish, media downloading, and video player experience (**no VPN, no cloud sync, no telemetry, no ads**).

## Direct APK Download

[![Download Latest APK](https://img.shields.io/badge/Download-RonnyBrowser--latest.apk-E2E8F0?style=for-the-badge&logo=android&logoColor=050507)](https://github.com/Rchavda1036/Ronny-Browser/releases/latest/download/RonnyBrowser-latest.apk)

- **Latest signed APK:** [`releases/latest/download/RonnyBrowser-latest.apk`](https://github.com/Rchavda1036/Ronny-Browser/releases/latest/download/RonnyBrowser-latest.apk)
- **Package ID:** `com.ronnyapps.ronnybrowser`
- **Target:** Android 8.0+ (`minSdk = 26`, `targetSdk = 35`, `compileSdk = 36`) — adaptive phone & tablet layouts.
- Consistent signing keystore (`signing/ronny-browser-release.jks`, overridable via GitHub Secrets) so every release upgrades cleanly in place.

## Key Features

- **Production Vector Identity:** Obsidian squircle emblem with metallic wireframe globe, forward-slanted white italic **`r`**, and diagonal tapering orbital swoosh (adaptive icon + monochrome + splash + Home + center **`r`** button).
- **10 Curated Themes + 8 Accent Colors:** *AMOLED Obsidian (Default)*, *Midnight Slate*, *Pure Light*, *Nord Frost*, *Dracula Violet*, *Forest Canopy*, *Deep Ocean*, *Warm Sepia*, *Sunset Ember*, and *Rose Quartz* — plus 8 dynamic accent presets and toggleable Force Dark Mode on webpages, built with semantic Material 3 contrast tokens.
- **Minimal Home & 5-Button Navigation Bar:** Centered logo, elevated Search Pill, 4-column Speed Dial with real high-resolution favicons (Coil + offline letter fallback), auto-hiding top/bottom bars on scroll, horizontal swipe tab switching, and a clean 5-slot bottom bar (**Back**, **Forward**, **Center Ronny `r` Button** with download progress ring & media dot, **Home**, **Tabs**).
- **Ronny (`r`) Control Center:** Quick toggles (Theme switcher, Private Mode, Web Dark, AdBlock, Desktop Site) plus Downloads/Vault, Bookmarks (+ one-tap Save), History, Page Media, Find in Page, Share/Copy URL, and Settings.
- **Google Default Search + Always-Off SafeSearch:** Automatically appends/rewrites `safe=off` on Google Search URLs (loop-safe, toggleable ON by default in *Settings → General*).
- **Inline Video Controller & Unified Gesture Player (No Floating Pill):**
  - Scoped on-page HTML5 `<video>` controller with play/pause, seekbar, double-tap `-10s`/`+10s` ripple, fullscreen, and top-right non-DRM **Download** button.
  - Fullscreen `onShowCustomView` gesture overlay + native **Media3 `1.11.2`** player with brightness/volume swipes, double-tap seek, horizontal scrubbing preview, in-player download status, PiP, background audio toggle, manual orientation rotate (even with system Auto-Rotate OFF), speed (`0.5x–2.0x`), aspect ratio (`Fit`/`Fill`/`Zoom`), subtitles, and screen lock.
- **Bulletproof Background Download Engine & Private Vault:**
  - `DownloadForegroundService` (`START_STICKY`, `dataSync`, partial `WakeLock` + `WifiLock`) snapshots `url`, `Cookie`, `Referer`, `User-Agent`, and `Origin` into Room DB and keeps multi-threaded HTTP Range & concurrent HLS (`.m3u8` + `AES-128`) downloads running uninterrupted when leaving the tab or locking the screen.
  - 100% hidden internal storage (`context.filesDir/vault/` + `.nomedia`), unlimited custom folders, multi-select actions, prominent **"Currently Playing on Page"** prompt inside Downloads/Vault, and mandatory **"Show Public Phone Downloads in Folder/Move Menu"** safety toggle (**OFF by default**).
- **4-Digit Passcode Lock & Biometrics:** Salted iterated SHA-256 PIN stored in DataStore (never plaintext) protecting either **Private Vault Only (Default)** or **Entire Ronny Browser App**, with optional fingerprint/biometric quick-unlock.

## Building Locally

```bash
chmod +x gradlew
./gradlew clean assembleRelease
```
