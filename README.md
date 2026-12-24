# CineJoy Apps

Native app wrappers for [CineJoy](https://cinejoy.benilin40.workers.dev/) across **Android**, **Android TV / Google TV**, **Desktop (Windows, macOS, Linux)**, and **iOS** — all featuring **fullscreen landscape video** and **Picture-in-Picture (PiP)** support.

## Download & Install

**[Download Page (Auto-detects your device)](https://benilin40-netizen.github.io/cinejoy-app/)** · **[All GitHub Releases](https://github.com/benilin40-netizen/cinejoy-app/releases/latest)**

### Direct Downloads

| Platform | File |
|---|---|
| **Android & Android TV / Google TV** | [CineJoy-Android-and-TV.apk](https://github.com/benilin40-netizen/cinejoy-app/releases/latest/download/CineJoy-Android-and-TV.apk) |
| **Windows (Installer)** | [CineJoy-Windows-Setup.exe](https://github.com/benilin40-netizen/cinejoy-app/releases/latest/download/CineJoy-Windows-Setup.exe) |
| **Windows (Portable)** | [CineJoy-Windows-Portable.exe](https://github.com/benilin40-netizen/cinejoy-app/releases/latest/download/CineJoy-Windows-Portable.exe) |
| **macOS** | [CineJoy-macOS.dmg](https://github.com/benilin40-netizen/cinejoy-app/releases/latest/download/CineJoy-macOS.dmg) · [CineJoy-macOS.zip](https://github.com/benilin40-netizen/cinejoy-app/releases/latest/download/CineJoy-macOS.zip) |
| **Linux (AppImage)** | [CineJoy-Linux.AppImage](https://github.com/benilin40-netizen/cinejoy-app/releases/latest/download/CineJoy-Linux.AppImage) |
| **Linux (Debian / Ubuntu)** | [CineJoy-Linux.deb](https://github.com/benilin40-netizen/cinejoy-app/releases/latest/download/CineJoy-Linux.deb) |
| **iOS (unsigned IPA)** | [CineJoy-iOS-unsigned.ipa](https://github.com/benilin40-netizen/cinejoy-app/releases/latest/download/CineJoy-iOS-unsigned.ipa) |

### One-Line Desktop Install

**Linux & macOS (Terminal):**
```bash
curl -fsSL https://raw.githubusercontent.com/benilin40-netizen/cinejoy-app/main/install.sh | bash
```

**Windows (PowerShell):**
```powershell
irm https://raw.githubusercontent.com/benilin40-netizen/cinejoy-app/main/install.ps1 | iex
```

### Android, Android TV & iOS Install Notes
- **Android phones/tablets:** Open `CineJoy-Android-and-TV.apk` and allow *Install unknown apps* if prompted.
- **Android TV / Google TV / Fire TV:** Enter the APK link in the **Downloader** app, or run `adb install CineJoy-Android-and-TV.apk`. Use your remote D-pad to move the built-in cursor and **OK** to click.
- **iOS:** Sideload `CineJoy-iOS-unsigned.ipa` using AltStore or Sideloadly, or generate/open `ios/CineJoy.xcodeproj` in Xcode on a Mac with your Apple ID.
- **macOS:** Since the build is unsigned, right-click `CineJoy.app` in Applications and choose **Open** on first launch.

## Project Structure

- `android/` — Universal Kotlin Android + Android TV app (`dev.cinejoy.app`)
- `desktop/` — Electron desktop app for Linux, Windows, and macOS (includes `Ctrl+Shift+P` / `Cmd+Shift+P` Always-on-Top Mini PiP Mode)
- `ios/` — Native SwiftUI + `WKWebView` iOS project (`project.yml` for XcodeGen)
- `docs/` — One-click GitHub Pages download site
- `install.sh` / `install.ps1` — Automated one-line desktop installers
- `assets/` & `scripts/generate_icons.py` — Official CineJoy icon assets and generator
- `.github/workflows/build.yml` — Automated multi-platform build & GitHub Release workflow

## Building Locally

### Android & Android TV (APK)
```bash
cd android
gradle assembleRelease
```
Output: `android/app/build/outputs/apk/release/app-release.apk` (signed with the debug keystore for sideloading; replace `signingConfig` before store publishing).

### Desktop (Linux / Windows / macOS)
```bash
cd desktop
npm install
npm start          # Run directly
npm run build:linux
npm run build:win
npm run build:mac
```

### iOS (macOS + Xcode)
```bash
cd ios
brew install xcodegen
xcodegen generate
open CineJoy.xcodeproj
```

## Regenerating Icons
```bash
python3 scripts/generate_icons.py
```
