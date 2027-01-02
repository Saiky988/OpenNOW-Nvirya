<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/banner-dark.svg" />
  <source media="(prefers-color-scheme: light)" srcset="assets/banner-light.svg" />
  <img alt="NvisNOW — Native Cloud Gaming for iOS, Android & Android TV" src="assets/banner-dark.svg" width="100%" />
</picture>

<br />
<br />

<p>
  <a href="https://github.com/Saiky988/OpenNOW-Nvirya/releases/latest">
    <img src="https://img.shields.io/github/v/release/Saiky988/OpenNOW-Nvirya?style=for-the-badge&color=22D37D&labelColor=13161C&label=Release" alt="Latest Release" />
  </a>
  <a href="https://github.com/Saiky988/OpenNOW-Nvirya/actions/workflows/build-android-nvisnow.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/Saiky988/OpenNOW-Nvirya/build-android-nvisnow.yml?style=for-the-badge&labelColor=13161C&label=Android%20APK" alt="Android Build" />
  </a>
  <a href="https://github.com/Saiky988/OpenNOW-Nvirya/actions/workflows/build-ios-nvirya.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/Saiky988/OpenNOW-Nvirya/build-ios-nvirya.yml?style=for-the-badge&labelColor=13161C&label=iOS%20IPA" alt="iOS Build" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-9AA3AE?style=for-the-badge&labelColor=13161C" alt="MIT License" />
  </a>
</p>

<p>
  <a href="#downloads--installation"><strong>Download</strong></a> ·
  <a href="#highlights"><strong>Features</strong></a> ·
  <a href="#ecosystem-architecture"><strong>Architecture</strong></a> ·
  <a href="#controller-shortcuts"><strong>Shortcuts</strong></a> ·
  <a href="#build-from-source"><strong>Build</strong></a>
</p>

<br />

<img src="assets/hero-showcase.jpg" alt="NvisNOW running across smartphone, tablet, and living-room TV with a wireless controller" width="100%" />

</div>

---

## Overview

**NvisNOW** is a cross-platform, native **GeForce NOW** client ecosystem for **iOS**, **Android**, and **Android TV** (`com.nvirya.opennow`), built on top of OpenNOW with a unified design language, an integrated **Nvirya Toolkit (v4.7 parity)** engine, **clean off-by-default behavior**, and **centralized pop-up suppression**.

Every optional overlay, HUD, macro, filter, audio enhancer, and prompt stays **disabled by default** on fresh installs so the app launches quietly and fast — enable only the tools you actually need.

---

## Highlights

<p align="center">
  <img src="assets/feature-grid.svg" alt="NvisNOW core engine capabilities" width="100%" />
</p>

### Unified Frontend & Console UX
- **Shared Obsidian & Light Duality:** Consistent surface hierarchy (`#0A0B0E` dark / `#F5F7FA` light / `#080A0D` always-dark queue & stream) with WCAG-tuned emerald accents (`#22D37D` dark, `#0B7A4A` light) across **Home**, **Browse**, **Library**, **Settings**, and **Queue**.
- **Adaptive Layouts:** Compact `44 pt/dp` headers, `16:9` hero showcase, quick filter pill strip + **Surprise Me**, segmented `All | Favorites` Library switcher with animated `Grid / List` toggle, and a **2-column Xbox / PlayStation–style console Settings layout** (`30% / 70%`) on iPad, landscape tablets, and Android TV.
- **Zero-Blur Queue & Startup:** Heavy backdrop blurs and idle ambient loops are eliminated on Android TV and during stream setup so hardware decoders (`VideoToolbox` / `MediaCodec`) spin up without contention.
- **Motion Respect:** Smooth spring press/focus states and crossfade transitions that automatically collapse to zero motion when `Reduce Motion` or `Battery Saver` is active.

### Quiet Mode & Clean Off-by-Default Policy
- **Master `Suppress All Pop-ups` toggle** plus **8 granular switches** in **Settings → Notifications & Pop-ups** covering assist toasts, session timer alerts, controller touch prompts, input mode dialogs, stream notices, update/changelog pop-ups, first-launch guides, and post-session reports.
- **Critical safety dialogs are never suppressed** (e.g. fatal disconnect errors and manual exit confirmations).
- Fresh installs keep optional features off (`quickBall`, `hudOn`, `sessionTimer`, `lyreFloatingBar`, `macroEnabled`, `fxPreset = off`, `sharpen = 0`, `shotBtn`, `audioBoost = 1.0×`, `audioEq = flat`, `batterySaver`, `afkGuard`, `freezeGuard`, `showStatsOnLaunch`, `showSessionReportAfterStream`, `autoCheckForUpdates`).

### Full Game Assist Suite (9 Sub-Tabs)
| Sub-Tab | Capabilities |
| :--- | :--- |
| **General** | 4 Quick Modes (`Balanced`, `Cinema`, `Co-op Lyre`, `AFK Eco`), `EN / VI / 简体中文` language switcher, UI scale (`80–250%`), button scale (`70–220%`), session countdown (`30/60/120/360 min` + gated 10/5/1m alerts), Quick Ball (tap / double-tap unstick / long-press Quick Macros drawer), 1.2s Touch Lock, AFK OLED Blackout, input watchdog, full JSON backup/restore. |
| **HUD & Aim** | Isolated 1 Hz **3-Graph Telemetry HUD** (`FPS`, `Ping`, `Input Lag` sparklines, spike warning border, `graphs / detailed / mini` modes, free drag + 4-corner snap), **Gyro Motion Aim** (sensitivity, smoothing, deadzone, invert Y), customizable **Crosshair** (5 styles, size, color, `X%/Y%` offset). |
| **Picture** | **24 Studio Color Presets**, **14 named Tints**, Hue (`-180..180°`), Sepia, Grayscale, Vignette, Brightness/Contrast/Saturation, **Custom User Presets** (Save/Delete), Live Sharpening (`CAS` + Eco cap), **Hold-to-Compare Original** — fully bypassed at zero GPU cost when neutral. |
| **Screen** | Stream zoom (`1.0–2.0×`) & `X / Y` offset reset, **Battery Saver (Eco)**, **3-Level Thermal/FPS Auto-Guard**, **OLED Night Dimmer**, Wake Lock, Anti-AFK, **Audio DSP** (`Silent Mode` for background audio, `100–250%` Volume Boost, Anti-Clip Compressor, 4-band EQ `Flat / Voice / Bass / Crisp`), **WebRTC Latency Mode** (`Auto / Low / Smooth`), Freeze Auto-Recover (`>3s`), and manual **Recover Stream**. |
| **Screenshot** | **2K Screenshot Studio** (`1.0× / 1.5× / 2.0×` up to `2560 px`), unsharp clarifier, active filter/tint baking, `PNG / JPEG`, Clean UI auto-hide, optional floating camera button, preview & native Share Sheet / MediaStore save. |
| **Macro** | **Macro Studio v3** (`Toggle / Hold / Once`), `Tap`, `Burst`, `Multi-Touch (2-Finger)`, `Swipe`, `Elastic Dash`, `Grid Zone`, `Dialog Boxes`, `Circle 360°`, `Hold`, `Wait`, `Repeat`, `chainId`, `speed` (`0.5–2.5×`), `delay`, `gameProfile`, human cadence + micro-breaks, pause-while-playing (`never / near / any`), tap ripples, `macroMaxMin`, pixel fade auto-stop, `freeDragBtns`, `autoArrange`, edge-snap, auto-fade, Undo/Redo, and 6 built-in presets. |
| **Recorder** | **1:1 Active-Hold Recorder** (`3s` cancellable countdown, `30 Hz` hold keepalive, raw frame timeline) + **Template Library** persisted off the main thread in a dedicated file (`nvis_templates.json` / `nvirya_templates.json`). |
| **Lyre** | **21-Key Cloud Lyre Studio** (`lyre.nvirya.com`) with live 21-key mini visualizer, 6 humanizer styles, rubato, chord roll, slip simulation, hand drift, `Auto-Key` transpose fit, A-B loop, `-10s / +10s` seek, 34pt stealth dot, 3s countdown, gapless 80% prefetch, stall-recovery sync, built-in 21-key test song, Favorites sort, and local `UTF-8 / UTF-16` `.json` import & paste. |
| **Tips (`?`)** | Contextual **`?`** button next to every option opening a filterable **EN / VI / 简体中文** feature guide. |

---

## Ecosystem Architecture

<p align="center">
  <img src="assets/ecosystem-architecture.svg" alt="NvisNOW unified ecosystem architecture" width="100%" />
</p>

| Platform | Tech Stack | Highlight Optimizations |
| :--- | :--- | :--- |
| **iOS** | SwiftUI, Metal, VideoToolbox, WebRTC, CoreMotion, CoreImage | `AVAudioEngine` EQ + `AudioUnit` dynamics limiter, neutral shader bypass, off-main JSON persistence, `UIScreen.isCaptured` auto-hide |
| **Android** | Kotlin, Jetpack Compose, Material 3, MediaCodec, WebRTC | Direct SDR surface with safe EGL texture fallback (even on slow `release()` timeout), single-loop Lyre scheduler, `Dispatchers.IO` debounced storage |
| **Android TV** | Compose Leanback / D-pad / Gamepad | `30 Mbps` H.264 safe fresh-install profile, extended TV stall watchdog (`7s / 20s`), zero-blur Queue, `L2/R2` category switch, `L3 + R3` backup menu combo |

---

## Downloads & Installation

Get the latest binaries from [**GitHub Releases**](https://github.com/Saiky988/OpenNOW-Nvirya/releases/latest):

| Platform | File | Notes |
| :--- | :--- | :--- |
| **Android & Android TV** | `NvisNOW-1.0.151.apk` | Signed release APK (`com.nvirya.opennow`), supports `arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`. |
| **iOS (Sideload)** | `NvisNOW-1.0.151-unsigned.ipa` | Unsigned release build — sign with AltStore, SideStore, Sideloadly, ESign, or Feather. |
| **Integrity Check** | `SHA256SUMS.txt` | Verify download hashes with `sha256sum -c SHA256SUMS.txt` (or `shasum -a 256`). |

### Quick Install Notes
- **Android / Android TV:** Enable *Install unknown apps* for your file manager or downloader and install `NvisNOW-1.0.151.apk`. On older Android TV installs upgraded from previous versions, lower bitrate to `25–30 Mbps` (`H.264`) under **Settings → Stream** if you previously saved `75 Mbps`.
- **iOS:** Import `NvisNOW-1.0.151-unsigned.ipa` into your sideloading tool and sign with your Apple ID / certificate.
- **Upgrade Behavior:** Existing saved configurations are preserved via backward-compatible migrations. Use **Reset Defaults** inside **Settings** or **Game Assist** if you want the clean v1.0.151 off-by-default profile.

---

## Controller Shortcuts

| Context | PlayStation | Xbox | Nintendo | Action |
| :--- | :--- | :--- | :--- | :--- |
| **Top-level Tabs / Stream Drawer** | `L1 / R1` | `LB / RB` | `L / R` | Switch main tabs (`Home / Library / Settings` or `Stream / Assist`) |
| **Settings Sections / Assist Sub-Tabs** | `L2 / R2` | `LT / RT` | `ZL / ZR` | Cycle categories / sub-tabs |
| **Open In-Stream Menu (Android TV / iOS)** | Hold `Options` or `L3 + R3` | Hold `Menu` or `L3 + R3` | Hold `+` or `L3 + R3` | Open Stream Controls (yields automatically if a macro binds `L3+R3`) |
| **Mouse Mode (Android TV)** | `Create + Options` | `View + Menu` | `-` + `+` | Toggle controller mouse emulation |
| **Mobile Touch Gesture** | 3-finger double-tap | — | — | Show/hide Menu while optionally keeping Macro buttons visible |

---

## Build From Source

This repository builds automatically via **GitHub Actions** — no local SDK setup required.

1. Fork or push this repository to GitHub (`main` branch).
2. **Android Signed APK:**
   - Optional signing secrets: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` (falls back to an ad-hoc keystore if unset).
   - Open **Actions → Build NvisNOW Android (.apk) → Run workflow**.
3. **iOS Unsigned `.ipa`:**
   - Open **Actions → Build NvisNOW iOS (.ipa) → Run workflow** (runs on `macos-15-intel` with Xcode 26+).
4. Download the resulting APK / IPA from the workflow run's **Artifacts** panel.

> **Localization:** Interface and Game Assist strings ship in **English**, **Vietnamese (`Tiếng Việt`)**, and **Simplified Chinese (`简体中文`)**.

---

## Troubleshooting

- **TV stream lags or drops on Wi-Fi:** Set **Settings → Stream** to `1080p · 60 FPS · H.264 · 25–30 Mbps` (or `720p` on low-memory TV boxes) and try `Smooth` latency mode.
- **iOS Latency Mode change has no effect:** WebRTC field trials initialize once per process — force-close and relaunch NvisNOW after changing `Stream Latency Mode`.
- **Audio boost behaves differently across Android OEMs:** Some OEM firmware restricts `LoudnessEnhancer` / `DynamicsProcessing` on audio session `0`; failures are safely caught without crashing playback.
- **iOS Screen Recording / Screenshots:** Enable `Hide UI When Capturing` (or tap `Clean Capture Mode`) to automatically conceal overlays, toasts, and macro buttons during capture.

---

## Credits & License

- Built on [OpenNOW](https://github.com/OpenCloudGaming) — licensed under the [**MIT License**](LICENSE).
- NvisNOW ecosystem, Game Assist engine, redesign, and maintenance by [**Saiky988**](https://github.com/Saiky988) / **Nvirya**.
- Cloud Lyre library powered by [`lyre.nvirya.com`](https://lyre.nvirya.com).

> *Disclaimer: NvisNOW is an independent, unofficial open-source client and is not affiliated with, endorsed by, or sponsored by NVIDIA, GeForce NOW, Sony, Microsoft, or Nintendo.*
