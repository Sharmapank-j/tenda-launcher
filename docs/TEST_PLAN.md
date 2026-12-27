# Test Plan

Status: **Draft Phase 0 test strategy.** Superseded by executable CI and instrumented suites as milestones land. For release gates and Google Play publication steps, see [RELEASE.md](RELEASE.md). For historical local checks, see [VALIDATION.md](VALIDATION.md).

## 1. Automated CI verification (active)

Defined in `.github/workflows/ci.yml`:

- **Rust job:** `cargo +stable test --manifest-path rust/Cargo.toml --workspace --locked` and `cargo +stable clippy --manifest-path rust/Cargo.toml --workspace --all-targets --locked -- -D warnings`.
- **Android job:** NDK `28.2.13676358` cross-compile for `arm64-v8a`, `armeabi-v7a`, and `x86_64` via `scripts/build-native.sh` (`--platform 29 --locked`), followed by `./gradlew testDebugUnitTest lintDebug assembleDebug` and `zipalign -c -P 16 -v 4` on the debug APK.

Current automated coverage: `tenda-core` unit tests (`ranks`, `fuzzy`, `unicode`, `geometry`, `overflow`) and Kotlin `CoreTest`. Instrumented UI, fuzzing, and Macrobenchmark tests are planned for `0.2+`.

## 2. Device compatibility matrix

| Category | Testing focus |
|---|---|
| Low-end Android (2–4 GB RAM) | Memory PSS, cold launch, `Eco` tier fallback |
| Mid-range Android (6–8 GB RAM) | Daily usability, pin grid, search responsiveness |
| Flagship Android (90–120+ Hz) | Frame pacing, motion, `Enhanced` effects |
| Samsung One UI | Default home switching, gesture conflicts, widget sizing |
| OnePlus / OxygenOS | Gesture navigation ergonomics, animation handoff |
| OPPO / ColorOS / Realme UI | Background lifecycle, process kill recovery |
| Xiaomi / HyperOS / MIUI | Autostart/battery restrictions, recents behavior |
| Pixel / AOSP | Reference API behavior, predictive back, edge-to-edge |
| Tablets | Adaptive grid spacing, orientation changes (`1.x`) |
| Foldables | Fold/unfold state transitions and layout preservation (`1.x`) |
| Rooted devices | Experimental optional integrations only (never required) |

## 3. Mandatory functional & resilience scenarios

Run before any beta or stable promotion:

1. **HOME lifecycle:** fresh install, default HOME role selection, reboot, force-stop/process death, return to stock launcher via `ACTION_HOME_SETTINGS`.
2. **App catalog:** install, update, disable, uninstall, dynamic label/icon updates, zero-result search, malicious/extremely long/RTL/Unicode labels.
3. **Workspace persistence:** pin/unpin/reorder persistence across reboot, `MAX_PINS` boundary (`96`), corrupt or truncated preferences recovery, safe mode & last-known-good rollback (`0.2+`).
4. **Widgets (`0.3+`):** bind, configure, resize, update, provider uninstall, permission revocation, reboot persistence.
5. **Customization (`0.4+`):** theme/column/mode switches, undo/redo, backup export/import, malformed backup rejection, upgrades from previous Tenda schema versions.
6. **Memory & OS pressure:** low-memory kill recovery, battery saver / thermal throttling degradation, Android OS major-version upgrade.
7. **Profiles (`0.2+`):** work profiles and Android Private Space remain strictly isolated with zero cross-profile data leakage.
8. **Navigation & display:** 3-button and gesture navigation, predictive back, orientation rotation, multi-window/split-screen, display cutouts, edge-to-edge insets (API 35/36).
9. **Accessibility:** TalkBack navigation and announcements, large font scaling (`1.3x`–`2.0x`), RTL locales, hardware keyboard/D-pad focus, reduced-motion mode.

## 4. Native boundary & security test cases

- **Parity:** `NativeSearch` output matches Kotlin `Search` across exact, prefix, word-prefix, substring, subsequence, empty query, duplicates, ties, and Unicode edge cases.
- **Bounds & fault safety:** >20,000 labels cap returns fallback cleanly; invalid/null/non-unique indices returned by JNI fall back to `Search.rank`; Rust panics never unwind across FFI; pending Java exceptions are cleared before fallback.
- **Packaging & alignment:** verify `libtenda_android.so` exists for all declared ABIs (`arm64-v8a`, `x86_64`, `armeabi-v7a`) and passes 16 KB ELF/ZIP alignment checks on 16 KB system images.
- **Permissions audit:** inspect merged `AndroidManifest.xml` to confirm no unexpected `INTERNET`, `QUERY_ALL_PACKAGES`, `SYSTEM_ALERT_WINDOW`, or `AccessibilityService` declarations sneak in via dependencies.
- **Planned fuzzing (`0.7`):** fuzz `tenda-core` search scoring, geometry, and future serialized workspace schemas.

## 5. Exit rule

A launcher is critical daily-use software: any reproducible crash on HOME resume, data loss on upgrade/reboot, broken app launch, or failure to revert to the stock launcher is an automatic release blocker.
