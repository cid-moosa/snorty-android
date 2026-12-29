# Snorty Android App

Android companion app for Wi-Fi network scanning, wardriving on a free OpenStreetMap view, managing SSID-based rule patterns, and saving credentials in an encrypted local vault.

Requires Android 12+ (`minSdk = 31`, `targetSdk = 35`, `compileSdk = 36`).

## What's included (v3.1.0)

- **Animated startup screen**: Radar-sweep loading screen on launch that waits for the local database and respects the Reduced Motion setting.
- **Scanner**: Lists nearby Wi-Fi networks with search and band filters (`All Bands`, `2.4 GHz`, `5 GHz`, `Known Smells`), a toggleable 2.4 / 5 GHz channel spectrum canvas, MAC copy helpers (with and without colons), and a passphrase prompt sheet for matched rules.
- **Wardrive Map & Audit Log**: Live **OpenStreetMap** map powered by `osmdroid` (**no API key or billing account required**) with Street, Dark, Topo, and HOT tile styles, AP pins, and Fit All zoom. Repeating scans deduplicate by BSSID instead of stacking duplicate rows — each entry shows a `xN` hit counter and tracks peak RSSI. Exports to CSV or `.snorty` format.
- **Encrypted Offline Vault**: Room database (`snorty_vault.db`) with fail-closed AES-256-GCM passphrase encryption through `AndroidKeyStore`, `allowBackup="false"`, and `WifiNetworkSuggestion` pre-staging for out-of-range profiles. Virtualized per-row list rendering prevents crashes with large vaults.
- **Workshop**: Rule CRUD (`EXACT` or `STARTS_WITH`, `STATIC`, `MAC_SSID_HYBRID`, `SEQUENCE_123`) and a test sandbox.
- **Profile & Optional Google Sign-In**: Set a local offline Operator Alias (stored in DataStore) and back up via `.snorty` files with zero cloud setup. Google Sign-In is optional and never uses any bundled private API keys — it only works if you supply your own public `GOOGLE_WEB_CLIENT_ID` and register your signing key's SHA-1 in Google Cloud Console.
- **Settings**: DataStore-backed toggles for theme (System, Light, Dark), accent colors, Haze blur intensity, corner style, density, reduced motion, panel visibility, default map style, auto location lifecycle, and wardrive interval.

## Tech stack

- Kotlin `2.2.10`, AGP `9.0.1`, KSP `2.3.5`
- Jetpack Compose Material 3 (`2025.02.00`), Room `2.7.2`, DataStore `1.1.3`, Kotlinx Serialization `1.8.0`
- `osmdroid` `6.1.20` (free OpenStreetMap tiles, zero API keys), Play Services Location `21.3.0`, Play Services Auth `21.3.0`, Haze `1.5.4`

## Building from source

1. Open `android_app/` in Android Studio (or use JDK 21 with Android SDK Platform 36).
2. No API keys are needed to build or view maps. *(Optional)* If you want Google Sign-In with your own OAuth client, add your public `GOOGLE_WEB_CLIENT_ID=<id>` to `local.properties`.
3. Run tests and build:

```bash
./gradlew testDebugUnitTest assembleDebug
```

## Releases

- [`v1.0.0`](https://github.com/cid-moosa/snorty-android/releases/tag/v1.0.0) (`snorty-v1.0.0.apk`)
- [`v2.0.0`](https://github.com/cid-moosa/snorty-android/releases/tag/v2.0.0) (`snorty-wardrive-20260811.apk`)
- [`v3.0.0`](https://github.com/cid-moosa/snorty-android/releases/tag/v3.0.0) (`snorty-v3.0.0-debug.apk`)
- [`v3.1.0`](https://github.com/cid-moosa/snorty-android/releases/tag/v3.1.0) — Free OpenStreetMap (no API key), deduplicated wardrive logs, Vault crash fix, animated loading screen, and offline Operator Alias + clearer Google Sign-In handling.

## Companion firmware

- [cid-moosa/snorty-esp32](https://github.com/cid-moosa/snorty-esp32)

## License

MIT License. See [LICENSE](LICENSE). Copyright (c) 2026 Arun.P.S (cid-moosa).
