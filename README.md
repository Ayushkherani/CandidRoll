# Candid Roll (`filmcam24`)

**An offline, open-source retro disposable-camera app for Android.**  
Zero ads. Zero tracking. Zero analytics. Zero in-app purchases.

Candid Roll brings back intentional, delayed-gratification analog photography: shoot 24-exposure rolls without instant previews or post-shot retakes, manage finite weekly film rolls, and wait until **9:00 AM the next morning** for your darkroom prints to develop.

---

## Core Philosophy & Mechanics

- **24-Exposure Film Rolls:** Shoot blind through an optical-style viewfinder with a rolling mechanical counter (`REMAINING` / `SHOT`). Partial rolls can also be sealed early or deleted safely.
- **9:00 AM Next-Morning Darkroom Reveal:** Completed or sealed rolls stay locked in private internal storage until **9:00 AM the next morning** (minimum 6-hour development window), backed by offline `WorkManager` notifications.
- **Weekly Roll Quota & Carryover:** Receive **3 rolls per week** plus 50% rounded-down carryover of unused rolls (`3 + floor(unused / 2)`).
- **Camera Bag (3 Families, 16 Stocks):**
  - **35mm Film:** Warm Daylight 400, Cool Night 800, Gold 200, Superia 400, HP5 400 B&W, 90s NYC Street, Portra 400 LUT, Faded Kodak 200, CinePrint 2383, Golden Hour 400
  - **Polaroid / Instant:** Instant 600, SX-70 Classic, SLR 680 Warm
  - **Early-2000s CCD Digital:** Cyber CCD 2003, CoolPix Digicam, 2005 PowerCCD
- **Print Frames:** Borderless, Polaroid Classic, Polaroid Warm, 35mm Sprocket, and Clean Border.

---

## Key Technical Features

- **Zero-Shutter-Lag (ZSL) Multi-Frame Pipeline:** Backed by CameraX `ImageAnalysis` (`STRATEGY_KEEP_ONLY_LATEST`, `RGBA_8888`) with a 3-frame circular ring buffer and a single-worker `Dispatchers.Default` darkroom queue.
- **Pure-Kotlin Computational Stack:** Coarse-to-fine center-crop translation alignment, bit-shifted `IntArray` pixel averaging with local ghost rejection, `33×33×33` `.cube` 3D LUT trilinear interpolation, highlight bloom, CCD edge chromatic aberration, procedural grain, and vignette.
- **Viewfinder & Hardware Controls:**
  - Portrait & landscape shooting with orientation-aware HUD rotation and EXIF normalization
  - Toggleable composition guides (center crosshair, edge framing pluses, rule-of-thirds) and bright-line focal frames (`28mm`, `35mm`, `50mm`)
  - `3s` / `10s` self-timer, manual EV exposure slider, tap-to-focus/meter, pinch-to-zoom
  - Optional swipeable thumb-wheel film advance with notched haptics
  - App-regulated `Density` font scaling for compact screens
- **Customizable Darkroom & Capture Settings (DataStore):**
  - Multi-frame merge mode (`Auto Low-Light`, `Always 3-Frame`, `Off`)
  - Output resolution tier (`Classic 2MP`, `Standard 4MP`, `Crisp 8MP`)
  - Quartz date stamp toggle, color (`Amber LED`, `Classic White`, `Off-Frame Print`), and format (`DD.MM.YY`, `YY MM DD`)
  - Aspect ratio masks (`4:3`, `3:2`, `1:1`, `16:9`) and flash modes (`Off`, `Auto`, `Forced Fill-Flash`)
  - Shutter sound profiles (`Mechanical Leaf`, `Plastic Disposable`, `CCD Beep`, `Silent`)
  - Privacy controls: opt-in offline GPS EXIF (off by default), 9:00 AM auto-save to `Pictures/CandidRoll`, and reveal chime toggle
- **25 Tiered Milestones:** Organized across *Roll Discipline*, *Light & Timing*, *Stock Explorer*, *Framing & Craft*, and *Hidden & Streaks*.

---

## Tech Stack

- **Language:** 100% Kotlin (`jvmTarget = 17`)
- **UI:** Jetpack Compose + Material 3
- **Camera & Imaging:** CameraX (`1.4.2`), ExifInterface (`1.3.7`), Coil (`2.7.0`), Pure-Kotlin `.cube` 3D LUT & `IntArray` pipeline
- **Persistence & Background:** Room (`2.6.1`), Preferences DataStore (`1.1.2`), WorkManager (`2.10.0`)
- **Min / Target SDK:** Android 12 (`minSdk = 31`) – Android 17 (`compileSdk` / `targetSdk = 37`)

---

## Building the APK

Builds automatically via GitHub Actions (`.github/workflows/build-apk.yml`) on every push.

To build locally with JDK 17 and Android SDK configured:
```bash
./gradlew assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

---

## Developer Mode

For testing darkroom workflows without waiting until 9:00 AM:
1. Open **Settings** and tap the **version card** at the bottom **7 times**.
2. Enter the lab passcode (`0772`).
3. Toggle instant developing, unlock all stocks, inspect live ZSL/Laplacian HUD telemetry, force-develop rolls, or reset weekly quota.

---

## License

Licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see [LICENSE](LICENSE).
