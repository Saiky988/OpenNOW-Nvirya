# NvisNOW (iOS)

Native Swift / Metal GeForce NOW client for iOS (`com.nvirya.opennow`), stripped to iOS-only source and integrated with the **Nvirya Toolkit v4.7** engine.

## Included Nvirya Mods & Fixes
- **Native Multi-Touch & Nvirya Toolkit v4.7:** Built-in Macros (Auto-Skip, Auto-Loot, Auto-Walk, custom layout editor), CoreMotion Gyro Aim, Custom Crosshair, 15 Studio Color Filters + Vignette + OLED Night Dimmer, Touch Lock, AFK Blackout Shield, and Genshin Impact 21-Key Auto Lyre with Cloud Library (`lyre.nvirya.com`).
- **Settings Integration:** Dedicated **Nvirya Toolkit** menu inside the native **Settings** tab (synced live with active streams).
- **Hidden-Menu Touch Fix:** Replaced the full-width top header blocker with a compact top-center pill grabber so top-left and top-right game buttons remain 100% responsive.
- **Native Full-Screen Fix:** Added `LaunchScreen.storyboard` + `UIRequiresFullScreen` to eliminate 16:9 black-bar letterboxing on sideloaded builds.
- **Xcode 26.3 (`macos-15-intel`) Compatibility:** Removed iOS 27-only `isDynamicIslandLimitedInWidth` call and simplified 3 Swift type-checker expressions.

## Build Unsigned `.ipa` (GitHub Actions)
1. Push this repository to GitHub (`main` or `ios` branch).
2. Open **Actions → Build NvisNOW Nvirya iOS (.ipa) → Run workflow**.
3. Download `NvisNOW-iOS-v4.7-unsigned-ipa` and sign with ESign / SideStore.
