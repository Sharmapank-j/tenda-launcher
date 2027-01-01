# Validation record

## `0.1.0-dev` (verified in CI run `52108448941` at `7074edb`)

- **PASS (`rust`):** `cargo +stable test --workspace --locked` and `cargo +stable clippy --workspace --all-targets --locked -- -D warnings`.
- **PASS (`android`):** NDK `28.2.13676358` cross-compile (`arm64-v8a`, `armeabi-v7a`, `x86_64`), `./gradlew testDebugUnitTest lintDebug assembleDebug`, and `zipalign -c -P 16 -v 4`.
- **PASS (`android-device`):** Disposable Android 15 (`api-level: 35`, `x86_64`) emulator smoke test via `scripts/smoke-test-android.sh` (HOME role, workspace render, app drawer, search, pin to Home, process restart persistence, launch Settings, return Home, no fatal crash).

## `0.2.0-dev` (core stabilization — local verification)

- **PASS (local Rust):** `tenda-core` v0.2.0 unit tests (`8/8` passing: search ranking, fuzzy, Unicode, `SearchIndex` parity, `AppKey` & profile isolation, `Rect` geometry, `first_free`, overflow), `cargo clippy --workspace --all-targets -- -D warnings`, and `cargo fmt -p tenda-core -- --check`.
- **CI verification:** Pending push of `0.2.0-dev` (versioned schema v2 codec, atomic temp+fsync+rename persistence, LKG backup, future-schema read-only guard, startup crash safe mode, platform contracts, bounded `IconCache`, expanded Kotlin unit tests).
- **NOT RUN yet:** Physical-device tests (Realme P1 5G, Xiaomi `2201116PI`), 16 KB runtime emulator test, Macrobenchmark/Perfetto, battery profiling, security audit, and release signing.
- **Release status:** Developer preview (`0.2.0-dev`), not a production APK.
