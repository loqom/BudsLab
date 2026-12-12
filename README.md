# Buds Lab — The Ultimate Sound Laboratory

**Buds Lab** is a modular, offline-first Android audio customisation and DSP laboratory built with **Kotlin**, **Jetpack Compose**, **Media3**, and a custom **32-bit floating-point DSP engine**, styled in a Nothing OS-inspired monochrome & sharp-red design system.

- **Primary Earbuds:** Samsung Galaxy Buds Core (SM-R410)
- **Primary Phone:** Nothing Phone 3a
- **Default Signature:** *Bass + Crystal Vocals* (Maximum Quality mode)
- **Distribution:** Cloud-built APK via GitHub Actions (`BudsLab-debug.apk`) — zero local Android SDK required.

---

## Feature Status Matrix

| Feature | Status | Notes |
|---|---|---|
| 32-bit Float DSP Pipeline | Implemented & Unit Tested | Preamp, 8-node Parametric EQ, 20-band Graphic EQ, Bass Lab, Vocal Lab, Dynamics, Spatial, Limiter |
| Media3 Local Music Player | Implemented | Plays local FLAC/WAV/MP3/AAC through `BudsDspAudioProcessor` |
| 14 Built-In Presets + Custom + JSON | Implemented | Room persistence + versioned JSON schema v1 import/export |
| Audio Lab (FFT + Safe Test Signals) | Implemented | 1024-pt FFT spectrum, Peak/RMS meters, Sine/Sweep/White/Pink/Channel/Polarity |
| Personal Sound Calibration | Implemented & Unit Tested | Subjective preference profiler generating a 20-band EQ curve |
| System-Wide Audio Integration | Honest Partial Support | Uses `DynamicsProcessing` / `Equalizer` on attached sessions; reports Android session 0 restrictions transparently |
| Galaxy Buds Core (SM-R410) | Capability-Based | A2DP, Android BT battery, SDP UUID discovery, safe SPP socket probe; proprietary ANC/L-R battery marked `Requires Hardware Verification` |
| Physical Hardware Verification | Pending User Test | Requires sideloading `BudsLab-debug.apk` on Nothing Phone 3a + SM-R410 |

---

## Repository Structure

```
BudsLab/
├── app/                   # Application entry, Hilt setup, NavHost (18 screens), PlaybackService
├── audio-engine/          # Pure Kotlin/JVM 32-bit float DSP engine + JUnit tests
├── domain/                # Pure Kotlin/JVM domain models, repository interfaces, use cases + tests
├── data/                  # Room + DataStore repositories, 14 presets, Media3 ExoPlayer engine
├── core/
│   ├── common/            # Dispatchers, AppResult, audio math formatters
│   ├── design/            # Nothing OS theme, Canvas graphs, FFT visualiser, sliders
│   ├── database/          # Room database, DAOs, entities
│   ├── bluetooth/         # Clean-room capability-based Bluetooth & SM-R410 manager
│   ├── audio/             # Media3 AudioProcessor bridge, SystemAudioController, AudioTrack tones
│   └── permissions/       # Android 8–15 runtime permission helpers
├── feature/               # 9 Compose feature modules covering all 18 screens
├── .github/workflows/     # Android CI (debug APK + tests + lint) & Release workflow
└── docs/                  # Architecture, DSP, Bluetooth, Compatibility, Build, Testing, Roadmap
```

---

## Cloud Build Workflow (No Local Android SDK Needed)

1. Push this repository to GitHub (`main` branch).
2. GitHub Actions automatically runs `.github/workflows/android-ci.yml`:
   - Installs JDK 17 & Android SDK 35 in the cloud
   - Runs `:audio-engine:test`, `:domain:test`, `:core:common:test`, and `testDebugUnitTest`
   - Runs `:app:lintDebug`
   - Builds and uploads **`BudsLab-debug.apk`** as a downloadable artifact
3. Download `BudsLab-debug.apk` from the **Actions** tab and install it on your Nothing Phone 3a.

See [docs/BUILD_AND_RELEASE.md](docs/BUILD_AND_RELEASE.md) and [docs/TESTING.md](docs/TESTING.md) for full instructions.
