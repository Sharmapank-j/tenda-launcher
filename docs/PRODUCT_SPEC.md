# Product Specification

Status: **Draft Phase 0 specification** for `0.1.0-dev` preview. Package identifier `org.tenda.launcher`, Apache-2.0 licensing, schedule, and free-core distribution model are provisional decisions pending review before public release.

## 1. Objective & priority order

Build a fast, lightweight, offline-first, extensively customizable Android launcher with a portable Rust core (`tenda-core`) reusable in future OS shell experiments. Trade-offs follow a strict priority order:

1. **Reliability** — HOME must never trap the user, lose layouts, or fail to launch apps.
2. **Performance** — minimal memory, instant cold launch, zero idle polling services.
3. **Customization** — modular, reversible, inheritable settings with backup/restore.
4. **Innovation** — contextual tools without mandatory accounts, ads, or cloud AI.
5. **Ecosystem integration** — optional desktop/tablet and future OS shell adapters.

## 2. Product components

One upgradeable modular product rather than separate forks:

| Component | Purpose | Current state |
|---|---|---|
| Tenda Core | Portable Rust logic (search, layout geometry, future state/policy models) | `rust/crates/tenda-core` (search ranking + `Rect` primitives) |
| Tenda Launcher | Standalone Android home app (public APIs only) | `android/app` (`0.1.0-dev` preview) |
| Tenda Studio | Visual editing, live preview, undo/redo, theme inheritance | Planned (`0.4`) |
| Tenda Modules | Opt-in feature management with capability/resource declarations | Planned (`0.6+`) |
| Tenda Desktop | Adaptive tablet, foldable, and external-display layout | Planned (`1.x`) |
| Tenda OS Shell | Native shell adapter for future Rust-based OS work | Future OS research (not in repo) |

## 3. Core principles

- Offline-first and privacy-first; zero `INTERNET` permission in the launcher core.
- No mandatory account, advertisements, analytics, or tracking SDKs.
- No mandatory AI model; any future recommendations remain optional and local.
- Least-privilege permissions: avoid `QUERY_ALL_PACKAGES`, `AccessibilityService`, and system overlays.
- Adaptive performance across low-end (2–4 GB) through flagship hardware with no hardcoded device specs.
- Original design language, icons, and code; no upstream launcher code or proprietary assets copied.
- Independently testable, replaceable modules; disabled optional modules run no background services.

## 4. Reference study scope (Phase 0)

Study each reference across four perspectives — **architecture** (where open), **UX**, **resource footprint**, and **platform limitations**:

| Reference | Research focus |
|---|---|
| AOSP Launcher3 | Workspace model, `AppWidgetHost`, lifecycle, Quickstep boundaries |
| Lawnchair | Preference architecture, customization ergonomics, icon packs |
| KISS | Prefix/fuzzy ranking, offline indexing, minimal memory footprint |
| Nothing | Typography, monochrome hierarchy, calm widget density |
| OxygenOS | One-handed gesture ergonomics, interruptible animation feel |
| ColorOS | Adaptive layouts, depth/material rendering, thermal restraint |
| Samsung One UI | Modular customization (Good Lock model), routines, Edge Panels, DeX |
| Apple platforms | Focus modes, Spotlight ranking, Smart Stack, continuity concepts |

## 5. Current preview vs. target scope

- **Implemented in source (`0.1.0-dev`):** HOME role request and return to `ACTION_HOME_SETTINGS`, personal-profile discovery via `LauncherApps`, launch & package-change refresh, persistent pin grid (`MAX_PINS = 96`, 3–6 columns), long-press pin/unpin/reorder, Classic and search-first Lite modes, light/dark toggle, label toggle, Rust ranking via JNI (`tenda-android`) with automatic Kotlin fallback (`Search`). See [FEATURE_MATRIX.md](FEATURE_MATRIX.md).
- **Next milestones (`0.2`–`0.9`):** versioned workspace schema + atomic writes + safe mode, icon cache, pages/drag-drop/folders/dock/`AppWidgetHost`, FlexLayout, theme inheritance, Motion/Glass/Adaptive tiers, Shelf/Edge/SmartStack/Focus/Automation, encrypted sensitive storage, profile isolation, backup/restore. See [ROADMAP.md](ROADMAP.md).
- **OS-only (out of scope for standalone Play builds):** recents provider, system navigation gestures, lockscreen/AOD, system-wide theming, privileged multi-window, true OS app isolation.

## 6. Platform restrictions & open decisions

- Standalone builds target Android 10 (`minSdk = 29`) through Android 16 (`compileSdk = 36`, `targetSdk = 36`) using only documented public APIs.
- Package visibility uses a narrow `<queries>` intent filter for `ACTION_MAIN` / `CATEGORY_LAUNCHER` rather than `QUERY_ALL_PACKAGES`.
- **Provisional identity & trademark risk:** `org.tenda.launcher` is provisional. While Shenzhen Tenda Technology Co., Ltd. does not publish a Google Play launcher under `com.tenda.launcher` (its networking apps use identifiers such as `com.tenda.router.app`), **"Tenda"** is a globally registered trademark covering networking hardware and related software. Complete a legal/trademark availability review before public branding or Play Store launch.
- **Distribution & monetization (proposed):** Core launcher remains free and unrestricted. Optional future revenue (theme packs, advanced modules, donations, ecosystem tools) must not gate core reliability, privacy, or performance.
- **Licensing (proposed):** Apache-2.0 for Tenda-authored code; see [THIRD_PARTY_NOTICES](../THIRD_PARTY_NOTICES).
