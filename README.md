# Tenda Launcher

Developer preview — **not a verified production build**. A lightweight offline Android home experience with a portable Rust core. Inspired by Launcher3, Lawnchair, KISS, Nothing, OxygenOS, ColorOS, One UI and Apple UX; original implementation, no upstream code/assets copied.

## Implemented in source

- Default HOME role request and return to Android's default-app settings.
- Personal-profile application discovery, launch and package-change refresh.
- Persistent ordered pin grid, long-press pin/unpin/reorder, application library.
- Classic and search-first Lite modes; configurable columns, theme and labels.
- Rust ranking engine through JNI with Kotlin fallback, portable rectangle primitives.
- No INTERNET, overlay, accessibility, blanket package visibility or tracking permissions.
- Automated build workflow, source-level tests, build/publish scripts and development specification.

Not yet implemented: native widgets, folders, free-position workspace, true gesture engine, profile isolation, backup/restore UI, advanced modules and OS integration. See [feature matrix](docs/FEATURE_MATRIX.md).

## Windows setup

1. Install Android Studio, Git, Rustup and GitHub CLI. In Android Studio SDK Manager install Android SDK 36, Build Tools 35.0.0, NDK (side-by-side) 28.2.13676358, platform-tools. Accept SDK licences. Use JDK 17 (or compatible Android Studio JBR). Install MSVC build tools if Rustup requests them. Reopen PowerShell after installation.
2. Open PowerShell in this directory and run `powershell -ExecutionPolicy Bypass -File scripts/build.ps1`. The script downloads Gradle 8.13 from the official distribution endpoint and verifies its published SHA256. Native Android ABIs are built first. This requires Internet access to fetch tools/dependencies, not at runtime.
3. Install the debug APK on an authorized device: `adb install -r android/app/build/outputs/apk/debug/app-debug.apk`. Open Tenda and select it as default. To revert, Android Settings > Apps > Default apps > Home app.
4. Publish to a **new public GitHub repository**: `powershell -ExecutionPolicy Bypass -File scripts/publish.ps1`. This initializes Git, commits the source, creates the repo under the authenticated account and pushes main. It refuses an existing local Git repo. Check name/trademark availability before a public product launch. No release signing keys are included. If the script stops after git init, inspect `git status` and `git remote -v` before retrying manually.

## Linux / CI

Install JDK 17, SDK packages as above, Rust stable and Gradle 8.13. Set ANDROID_HOME, then run `bash scripts/build-native.sh`, `gradle testDebugUnitTest lintDebug assembleDebug`. For portable tests: `cargo test --manifest-path rust/Cargo.toml --workspace`.

No Gradle wrapper JAR or Cargo.lock is bundled because tooling/network access was unavailable when preparing this preview. Generate and commit both after first successful build: `gradle wrapper --gradle-version 8.13` and `cargo generate-lockfile --manifest-path rust/Cargo.toml`; review changes and use locked builds thereafter.

## Documentation

[Architecture](docs/ARCHITECTURE.md) · [Feature matrix](docs/FEATURE_MATRIX.md) · [Roadmap](docs/ROADMAP.md) · [Security](SECURITY.md) · [Testing and release](docs/TEST_RELEASE.md)

Proposed licence: Apache-2.0. Product name and package `org.tenda.launcher` are provisional. No affiliation with the reference products.
