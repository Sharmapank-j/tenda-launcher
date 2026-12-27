# Local validation record

- PASS: six actual pure Kotlin smoke checks using kotlinc/JVM: exact/prefix ranking, fuzzy matching, no-match, Unicode accent matching, unique pins/reordering, unpin.
- PASS: XML, TOML and YAML syntax parsing; Bash native-build script syntax.
- NOT RUN: Android Gradle build/lint, Rust tests/Clippy, JNI compilation, emulator/device tests and 16 KB alignment. SDK, NDK, Cargo/Gradle and network access unavailable in authoring runtime.
- NOT PUBLISHED: GitHub connection authenticated but repository creation is unavailable and target repository returned 404. The local publish script is provided; no credentials included.
- Release status: developer preview, not a production APK.
