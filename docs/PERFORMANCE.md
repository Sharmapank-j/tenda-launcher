# Performance & Benchmarking Methodology

Status: **Draft Phase 0 specification.** All numeric thresholds below are **proposed internal targets**, not measured Tenda results. Never publish target numbers as measured performance.

## 1. Proposed quality budgets

| Metric | Target | Notes |
|---|---|---|
| Lite download size | `≤ 5 MB` | Only applicable if a separate Lite artifact is published |
| Standard download size | `≤ 10 MB` | Release AAB/APK download size on Google Play / analyzer |
| Idle process memory | `≤ 50 MB` PSS | Default configuration after settling with no active animations |
| Cold startup time | `≤ 300 ms` | Measured on named reference mid-range hardware via Macrobenchmark |
| Search latency (P95) | `≤ 20 ms` | Ranking realistic installed app counts (100–500 entries, plus stress test at 2,000+) |
| Idle polling services | `0` | No persistent polling daemons or background wakeups in core |
| User-perceived crash rate | `≤ 0.1%` | Android Vitals threshold |
| User-perceived ANR rate | `≤ 0.05%` | Android Vitals threshold |

## 2. Measurement tooling

| Area | Tool | Output |
|---|---|---|
| App startup | Jetpack Macrobenchmark | TTID / TTFD (cold, warm, hot) |
| Frame pacing & animations | Perfetto | Frame duration P50/P95/P99, jank frames, binder/GC stalls |
| Memory footprint | `adb shell dumpsys meminfo org.tenda.launcher` | Total PSS, native heap, Java/Kotlin heap, graphics |
| CPU utilization | Perfetto | Idle and interaction CPU time |
| Rust function latency | Criterion (planned in `0.2`) | Microbenchmarks for `tenda-core` ranking and layout |
| Battery impact | `adb shell dumpsys batterystats` + controlled device run | Wakeups, screen-off drain, idle jobs |
| Package size | Android Studio APK Analyzer | Download size, DEX, resources, per-ABI `.so` size |
| 16 KB page alignment | `zipalign -c -P 16 -v 4` + ELF `LOAD` segment inspection | Verified in CI and on 16 KB emulator/device |
| Field stability | Android Vitals | Crash rate, ANR rate, slow rendering (post-release) |

## 3. Kotlin-vs-Rust gate

Rust is selected primarily for memory safety and portability to future OS work — **not** assumed speed. Before moving any latency-sensitive hot path across JNI:

1. Benchmark the pure Kotlin baseline on the target workload.
2. Benchmark the Rust `tenda-core` + JNI call including marshaling/copy overhead (`JObjectArray` / `JString` conversion in `tenda-android`).
3. Keep the JNI crossing batched (no per-frame or per-item calls).
4. Document input sizes, break-even threshold, and memory delta.

The current preview keeps `NativeSearch` with an automatic Kotlin `Search` fallback so HOME stays functional if native loading or validation fails.

## 4. Competitive comparison protocol

When benchmarking against AOSP Launcher3, Lawnchair, KISS, Nothing Launcher, or stock OEM launchers:

- Use the **same physical device**, Android build, display refresh rate, app inventory, wallpaper, and thermal state.
- Measure release (non-debuggable, R8-minified) builds; note when an OEM launcher is precompiled/privileged.
- Record warm-up iterations separately from cold launch; repeat runs to report median and P95.
- Disable unrelated background sync and document battery level, charging state, and screen brightness.

## 5. Reference hardware profiles

- **Low-end tier:** 2–4 GB RAM Android device (resource-efficiency and `Eco` tier gate).
- **Mid-range production reference:** Realme P1 5G (rootless daily-driver target, once tested).
- **Secondary / experimental device:** Xiaomi `2201116PI` (Poco X4 Pro 5G, Android 13 / API 33, `arm64-v8a`).
- **Flagship / high-refresh tier:** 90–120+ Hz modern device for `Balanced`/`Enhanced` animation and blur gates.
- **16 KB page-size environment:** Android 15/16+ emulator/device where `adb shell getconf PAGE_SIZE` returns `16384`.

## 6. Reporting rules

Every published benchmark report must include: commit SHA, build variant, APK/AAB hash, device model, Android API level, ABI, app count, workload description, tool versions, sample count, and raw percentiles. Until executed, report status as **Not measured**.
