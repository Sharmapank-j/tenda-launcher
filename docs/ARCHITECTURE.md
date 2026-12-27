# Architecture

Android uses native Views and public APIs. `AndroidPlatform` owns Android-specific app identity, discovery and launching; `WorkspaceStore` owns private persistence. `HomeActivity` is a thin UI/controller for the current feature set. Kotlin `Workspace` contains immutable state. `NativeSearch` is a batched JNI facade with fallback. `tenda-core` is independent of Android and provides deterministic ranking and geometry. `tenda-android` contains the narrow JNI boundary. The geometry primitive is not yet connected to Android layout. The Rust core is not a renderer, an OS security boundary, or a complete launcher.

## Upgrade contracts

- Identity: component + platform user identifier; current store is single-profile only. Never merge profile data without explicit migration.
- State: introduce versioned serialization and migration tests before adding widgets/pages; atomic writes, safe-mode and last-known-good recovery.
- Capabilities: define platform traits for discovery, launch, storage, permissions and widgets; privileged implementations live in separate OS adapters. No root dependency in standard builds.
- Rendering: native Android UI now; portable layout models and design tokens next; future native Rust compositor/shell adapter, not a rewrite of Android view APIs.
- Modules: lifecycle, required capabilities, resource budget and explicit opt-in; no runtime code loading or unrestricted plugins in first release.
- JNI: bounded input, release references, no per-frame native crossing, prevent panic unwinding, benchmark before expanding native scope.
- Build: Kotlin/Java Android layer; Rust portable crates; JDK 17; SDK 36; NDK r28c; Gradle 8.13. Upgrade through CI, not automatic version changes.

Future OS decision: Rust-enhanced AOSP preserves app compatibility; an independent Rust OS needs compositor, services, hardware support and app compatibility separately. Keep both paths possible. No OS implementation in this repository yet.
