# CineJoy Apps

Native app wrappers for [CineJoy](https://cinejoy.benilin40.workers.dev/) across **Android**, **Android TV / Google TV**, **Desktop (Linux, Windows, macOS)**, and **iOS** — all featuring **fullscreen landscape video** and **Picture-in-Picture (PiP)** support.

## Project Structure

- `android/` — Universal Kotlin Android + Android TV app (`dev.cinejoy.app`)
  - Single APK works on phones, tablets, and Android TV / Fire TV / Google TV
  - Fullscreen landscape video (`onShowCustomView`, auto-landscape, hidden system bars, keep screen awake)
  - Native Picture-in-Picture (`onUserLeaveHint`, Android 12+ seamless auto-enter, translucent floating PiP pill in fullscreen)
  - Android TV Leanback launcher, 320×180 TV banner, and built-in **D-pad virtual cursor** with edge scrolling and auto-hide
  - Safe-area edge-to-edge layout, third-party cookies for embedded players, dark offline retry screen, double-back exit guard
- `desktop/` — Electron desktop app for Linux, Windows, and macOS
  - Native fullscreen (`F11` / HTML5 fullscreen) and HTML5 Picture-in-Picture permissions
  - Floating **Always-on-Top 16:9 Mini PiP Mode** (`Ctrl+Shift+P` / `Cmd+Shift+P` or `View → Picture-in-Picture Mini Mode`)
  - Persistent window bounds, dark `#0b0b0f` theme, external link handling, and offline retry screen
- `ios/` — Native SwiftUI + `WKWebView` iOS project (generated via XcodeGen `project.yml`)
  - `allowsPictureInPictureMediaPlayback`, `isElementFullscreenEnabled`, and `AVAudioSession` movie playback category (works even with the silent switch on)
  - Portrait & landscape orientations, swipe back/forward gestures, dark `#0b0b0f` safe area, and offline retry view
- `assets/` & `scripts/generate_icons.py` — Official CineJoy icon assets and generator for all platforms
- `.github/workflows/build.yml` — Automated GitHub Actions workflow building all 5 targets

## Building Locally

### Android & Android TV (APK)
Requires Java 17+ and Android SDK (API 35) with `ANDROID_HOME` set:
```bash
cd android
gradle assembleRelease
```
Output: `android/app/build/outputs/apk/release/app-release.apk`

> Note: The release build is signed with the Android debug keystore so it can be installed directly via sideloading (`adb install` or file manager). Replace `signingConfig` with your own release keystore before publishing to a store.

### Desktop (Linux / Windows / macOS)
Requires Node.js 20+:
```bash
cd desktop
npm install
npm start          # Run directly
npm run build:linux
npm run build:win
npm run build:mac
```
Outputs are written to `desktop/dist/`.

### iOS (Requires macOS + Xcode)
iOS `.ipa` files cannot be compiled on Linux. On a Mac with Xcode 16+ and [XcodeGen](https://github.com/yonaskolb/XcodeGen):
```bash
cd ios
brew install xcodegen
xcodegen generate
open CineJoy.xcodeproj
```
Select your Apple Developer team in **Signing & Capabilities** and run on your iPhone/iPad — or push this repository to GitHub to generate an unsigned `.ipa` via the included Actions workflow (for sideloading with AltStore / Sideloadly).

## Regenerating Icons

If CineJoy updates its web icons:
```bash
python3 scripts/generate_icons.py
```
