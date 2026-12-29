# Snorty Android App

Android companion app for Wi-Fi network scanning, wardriving on a free OpenStreetMap view, managing SSID-based rule patterns, and syncing saved Wi-Fi networks across devices via Firebase.

Requires Android 12+ (`minSdk = 31`, `targetSdk = 35`, `compileSdk = 36`). Package ID: `io.github.cidmoosa.snorty`.

## What's included (v3.2.0)

- **Animated startup screen**: Radar-sweep loading screen on launch that waits for the local database and respects the Reduced Motion setting.
- **Scanner**: Lists nearby Wi-Fi networks (virtualized per row) with search and band filters (`All Bands`, `2.4 GHz`, `5 GHz`, `Known Smells`), a toggleable 2.4 / 5 GHz channel spectrum canvas, MAC copy helpers (with and without colons), and a passphrase prompt sheet for matched rules.
- **Wardrive Map & Audit Log**: Live **OpenStreetMap** map powered by `osmdroid` (**no API key or billing account required**) with Street, Dark, Topo, and HOT tile styles, AP pins, and Fit All zoom. Repeating scans deduplicate by BSSID instead of stacking duplicate rows — each entry shows a `×N` hit counter and tracks peak RSSI. Exports to CSV or `.snorty` format.
- **Encrypted Offline Vault**: Room database (`snorty_vault.db`) with fail-closed AES-256-GCM passphrase encryption through `AndroidKeyStore`, `allowBackup="false"`, and `WifiNetworkSuggestion` pre-staging for out-of-range profiles. Virtualized per-row rendering prevents crashes with large vaults.
- **Google Cloud Vault Sync (Firebase)**: Sign in with Google to pull and merge saved Wi-Fi networks and rules across phones via **Firebase Auth + Cloud Firestore** (`users/{uid}/networks` and `users/{uid}/rules`, protected by owner-only `firestore.rules`). Includes auto-push on save/delete, a **Sync Now** button, offline-first Room storage, and local `.snorty` export/import fallback.
- **Workshop**: Rule CRUD (`EXACT` or `STARTS_WITH`, `STATIC`, `MAC_SSID_HYBRID`, `SEQUENCE_123`) and a test sandbox.
- **Settings**: DataStore-backed toggles for theme, accent colors, Haze blur intensity, corner style, density, reduced motion, panel visibility, default map style, auto location lifecycle, wardrive interval, and a local **Operator Alias**.

## Tech stack

- Kotlin `2.2.10`, AGP `9.0.1`, KSP `2.3.5`
- Jetpack Compose Material 3 (`2025.02.00`), Room `2.7.2`, DataStore `1.1.3`, Kotlinx Serialization `1.8.0`
- `osmdroid` `6.1.20` (free OpenStreetMap tiles), Haze `1.5.4`
- Firebase BoM `33.16.0` (`firebase-auth`, `firebase-firestore`), Google Services plugin `4.6.0`, Play Services Location `21.3.0`, Play Services Auth `21.3.0`

## Building from source

1. Open `android_app/` in Android Studio (or use JDK 21 with Android SDK Platform 36).
2. Maps work out of the box with no API keys.
3. *(Optional, for cross-device Google sync)* Place your own Firebase `google-services.json` at `app/google-services.json` (gitignored). Without it, the app still builds cleanly and runs fully offline with `.snorty` file backups.
4. Run tests and build:

```bash
./gradlew testDebugUnitTest assembleDebug
```

## Releases

- [`v1.0.0`](https://github.com/cid-moosa/snorty-android/releases/tag/v1.0.0) (`snorty-v1.0.0.apk`)
- [`v2.0.0`](https://github.com/cid-moosa/snorty-android/releases/tag/v2.0.0) (`snorty-wardrive-20260811.apk`)
- [`v3.0.0`](https://github.com/cid-moosa/snorty-android/releases/tag/v3.0.0) (`snorty-v3.0.0-debug.apk`)
- [`v3.1.0`](https://github.com/cid-moosa/snorty-android/releases/tag/v3.1.0) (`snorty-v3.1.0-debug.apk`)
- [`v3.2.0`](https://github.com/cid-moosa/snorty-android/releases/tag/v3.2.0) — App ID renamed to `io.github.cidmoosa.snorty` and real cross-device sync via Firebase Auth + Cloud Firestore.

## Companion firmware

- [cid-moosa/snorty-esp32](https://github.com/cid-moosa/snorty-esp32)

## License

MIT License. See [LICENSE](LICENSE). Copyright (c) 2026 Arun.P.S (cid-moosa).
