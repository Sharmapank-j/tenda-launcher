# Testing and release gates

Current state: source preview, no Android APK produced by the authoring environment. CI configured but not run. No production readiness claims.

## Verification
- Run Rust workspace tests and Clippy, Kotlin unit tests, Android lint and debug build.
- Test first install, HOME role, app launch/uninstall, pin/reorder, mode/theme, reboot, process death and switching back to original home.
- Test Android 10 through current supported versions, 2–4 GB devices, Realme/OPPO, OnePlus, Samsung, Pixel/AOSP, foldables and tablet later. Test TalkBack, large fonts, RTL, keyboard, gesture navigation.
- Test JNI against Kotlin fallback (Unicode edge cases), 16 KB page devices, ABI packaging, corrupt data and untrusted app labels. Add instrumented tests before release.
- Benchmark release build with Macrobenchmark, Perfetto, PSS and battery testing. Proposed budgets: standard download ≤10 MB, Lite ≤5 MB only if separate artifact, idle PSS ≤50 MB, cold startup ≤300 ms on named reference hardware, search P95 ≤20 ms. Never claim measured results until verified.

## Publication
1. Public GitHub source preview; CI build status visible. Do not tag stable until tested.
2. Developer preview APK from successful CI only, labeled debug/unsigned-for-production.
3. Private alpha, closed beta, public beta, release candidate with feature freeze.
4. Prepare signed AAB, signing key backup, privacy policy, Play Data safety, target SDK, native page size compliance, permission declarations, screenshots, accessibility and support. Check current Play rules at submission. No unresolved release blockers.
5. Production release and staged update rollout when supported. Publish benchmark methodology and changelog. Maintain security fixes and a rollback plan.
