# Design System

Status: **Draft Phase 0 standard.** Documents the existing `0.1.0-dev` preview tokens alongside the target visual system for `0.4`–`0.5` (`Tenda Theme`, `Tenda Studio`, `Tenda Motion`, `Tenda Glass`, `Tenda Adaptive`).

## 1. Visual direction

Tenda's original visual identity balances Nothing's typographic clarity, OnePlus/OxygenOS motion responsiveness, ColorOS surface layering, and Apple-style visual consistency — while preserving KISS-class legibility and speed. Visual effects never compromise touch responsiveness, readability, or HOME stability.

## 2. Preview baseline tokens (`0.1.0-dev`)

Extracted from `android/app/src/main/res/values/styles.xml` and `res/drawable/ic_tenda.xml`:

| Token | Value | Usage |
|---|---|---|
| `surface.bg.dark` | `#11151B` | Window, status bar, and navigation bar background; launcher icon backdrop |
| `accent.primary` | `#8ADCCB` | Material accent and primary geometric mark in `ic_tenda.xml` |
| `ink.inverse` | `#FFFFFF` | Contrast glyph detail in `ic_tenda.xml` |
| `font.family.base` | `sans` | System sans-serif fallback (zero bundled font bloat in `0.1.0-dev`) |
| `grid.columns` | `3`–`6` (default `4`) | Configurable home pin grid density |
| `workspace.pins.max` | `96` | Bounded pin count enforced by `Workspace.MAX_PINS` |

`TendaTheme` inherits from `android:style/Theme.Material.NoActionBar`. `SettingsActivity` already applies API 30+ `systemBars()` and `displayCutout()` window insets to support edge-to-edge rendering required on API 35/36.

## 3. Target token architecture (`0.4`+)

- **Color roles:** semantic tokens (`surface`, `surfaceElevated`, `inkPrimary`, `inkSecondary`, `accent`, `outline`, `scrim`, `danger`) supporting Dark, Light, true-black AMOLED, and Android dynamic wallpaper colors (API 31+) with WCAG AA minimum contrast (`4.5:1` body text, `3:1` large text and UI controls).
- **Inheritance:** Global theme → Profile/Focus override → Component override (dock, folder, widget, drawer). Users can edit a single surface or icon setting without cloning an entire theme.
- **Typography:** Prefer system font stacks by default for APK size and rendering speed; allow optional user-selected fonts via declarative theme configs. Scale cleanly with system font-size settings without clipping labels.
- **Iconography:** Original vector assets (`ic_tenda.xml` and future monochrome/adaptive icons). Support third-party icon packs (`0.4`) via standard intent/resource lookup without executing untrusted code.
- **Spacing & grid:** 4 dp base spacing grid, minimum `48 dp × 48 dp` touch targets on all interactive items, consistent safe-area insets for notches, gesture bars, tablets, and foldables.

## 4. Experience modes

- **Classic mode:** Pinned home grid + app library access, optional labels, future dock/pages/folders/widgets.
- **Lite mode:** Search-first launcher inspired by minimal efficiency workflows, prioritizing immediate keyboard/query filtering and minimal visual chrome.

## 5. Motion, glass & adaptive performance tiers (`0.5`)

Every visual effect must expose a graceful fallback and respect the system **Remove animations / Animator duration scale** settings:

| Tier | Intent | Blur & depth | Transitions |
|---|---|---|---|
| **Eco** | Low-end (2–4 GB RAM), low battery, or thermal throttling | Solid/opaque tinted surfaces; no live blur | Short linear/fast-out transitions or reduced motion |
| **Balanced** (default) | Mid-range daily usability | Lightweight scrims and selective static/cached blur | Interruptible spring curves |
| **Enhanced** | Flagship hardware with headroom | Real-time supported API 31+ blur/translucency | Full gesture-driven spring physics |

Device tier defaults derive from runtime capability/memory/thermal APIs (`ActivityManager.isLowRamDevice`, API level, thermal status), never hardcoded OEM model names.

## 6. UI stack & accessibility

- **Rendering split:** Native Android Views for the home screen, drawer, and widget host; Jetpack Compose planned for `SettingsActivity` / `Tenda Studio` once UI complexity justifies the binary-size cost.
- **Accessibility requirements:** meaningful `contentDescription` on all controls and icon actions, full TalkBack traversal order, RTL layout support (`android:supportsRtl="true"`), hardware keyboard/D-pad focus states, large-font resilience, and no color-only status indicators.
