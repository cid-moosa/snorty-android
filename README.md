# Snorty Android App

![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)
![Platform](https://img.shields.io/badge/Platform-Android%2012%2B%20(API%2031)-green.svg)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-blueviolet.svg)
![Version](https://img.shields.io/badge/Version-3.0.0-emerald.svg)

Native Android companion app for Wi-Fi network auditing, RF spectrum visualization, offline credential vaulting, and continuous Wardrive logging.

## Features (v3.0.0 — Optical Liquid Glass Edition)
- **Optical Liquid Glass UI**: Real-time `Haze` refraction over dark/light studio backdrops, `1.dp` hairline borders, specular highlights, bundled `Plus Jakarta Sans` / `DM Sans` / `JetBrains Mono` typography, and 5 contrast-safe accent palettes.
- **5-Tab Floating Glass Shell**: Contextual top bar + floating bottom dock (`Scanner`, `Wardrive`, `Vault`, `Workshop`, `Settings`) with spring motion transitions.
- **RF Channel Spectrum & Scanner**: Interactive 2.4 / 5 GHz spectrum canvas, collapsible AP rows, Dual MAC copier (exact & clean), and `Snorty Agent` instant connect sheet.
- **Google Maps Wardrive & Logger**: Continuous background sweep with `FusedLocationProviderClient` GPS pinning, interactive `MarkerComposable` pins, map style switcher, telemetry HUD, and 200-entry rolling CSV-exportable log.
- **Encrypted Offline Vault & `.snorty` Exchange**: Room database with fail-closed AES-256-GCM `AndroidKeyStore` passphrase encryption (cloud backup disabled), `WifiNetworkSuggestion` offline pre-staging, and FNV-1a checksum-verified `.snorty` SAF import/export.
- **Workshop & Live UI Customization**: Known Smell rule CRUD, live rule/key sandbox, and DataStore-backed Glass Material, Corner Geometry, Density, Reduced Motion, and Radio settings.

## Tech Stack
- Kotlin `2.2.10` · AGP `9.0.1` · KSP `2.3.5` · `compileSdk = 36` · `minSdk = 31` · `targetSdk = 35`
- Jetpack Compose Material 3 (`2025.02.00`), Room `2.7.2`, DataStore `1.1.3`, Kotlinx Serialization `1.8.0`
- Google Maps Compose `6.12.1`, Play Services Location `21.3.0`, Haze `1.5.4`

## Building from Source
1. Open this directory in **Android Studio** (or use JDK 21 with `./gradlew`).
2. *(Optional)* Add `MAPS_API_KEY=<your-google-maps-key>` to `local.properties` for live Google Maps tiles. When omitted, the app builds with `"UNCONFIGURED"` and displays a non-blocking banner while markers remain interactive.
3. Run tests and build:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

## Icon Utility
Replace launcher mipmaps cleanly from any square image:
```bash
python resize_icon.py path/to/icon.png
```

## Releases & APK Binaries
- **[`v1.0.0`](https://github.com/cid-moosa/snorty-android/releases/tag/v1.0.0)**: Original baseline release (`snorty-v1.0.0.apk`).
- **[`v2.0.0`](https://github.com/cid-moosa/snorty-android/releases/tag/v2.0.0)**: Jetpack Compose spring animations & Wardrive release (`snorty-wardrive-20260811.apk`).
- **[`v3.0.0`](https://github.com/cid-moosa/snorty-android/releases/tag/v3.0.0)**: Optical Liquid Glass edition — encrypted Vault, Maps Wardrive, `.snorty` exchange, CI build & test workflow, and dependency cleanup.

## Companion Firmware
- **[`snorty-esp32`](https://github.com/cid-moosa/snorty-esp32)**: Autonomous ESP32 Wi-Fi auditing & Telegram telemetry firmware.

## License
Distributed under the [MIT License](LICENSE). Copyright (c) 2026 Arun.P.S (cid-moosa).
