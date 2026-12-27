# Release & Publication Plan

Status: **Draft Phase 0 procedure.** Currently at `0.1.0-dev` developer preview — no signed production release or store listing exists yet. See [TEST_RELEASE.md](TEST_RELEASE.md) for the summary view and [TEST_PLAN.md](TEST_PLAN.md) for verification details.

## 1. Release stages

| Stage | Version band | Audience & gate |
|---|---|---|
| Developer preview | `v0.1`–`v0.3` | Personal device testing and CI debug builds (clearly labeled unsigned-for-production) |
| Private alpha | `v0.4`–`v0.6` | 5–15 trusted testers; core workspace, customization, backup/restore |
| Closed beta | `v0.7`–`v0.9` | 20–50 testers across multiple OEMs; security hardening, no data loss |
| Public beta | `v1.0 Beta` | Broader compatibility and UX feedback |
| Release candidate | `v1.0 RC` | Feature freeze, security audit, blocker bug fixes only |
| Stable release | `v1.0` | Signed AAB on Google Play and verified GitHub/official channels |
| Maintenance | `v1.x` | Security patches, optimization, optional modules |

## 2. Google Play publication requirements

Check the latest Google Play Console policies immediately prior to submission:

- **Target API:** API 36 (Android 16) or higher for new apps and updates (mandated since August 31, 2026).
- **16 KB memory-page alignment:** Mandatory for native `.so` libraries in apps targeting API 35+. Keep NDK `28.2.13676358` (or newer) and verify both APK `zipalign -P 16` and runtime behavior on a 16 KB emulator/device.
- **Closed testing gate:** New personal developer accounts created after November 13, 2023 must run closed testing with at least **12 testers continuously enrolled for 14 days** before applying for production access.
- **Staged rollouts:** Percentage-based staged rollouts are not available for the first production release; enable them on subsequent `v1.x` updates.
- **Signing:** Generate an upload keystore offline (never commit keys), enable Play App Signing, and keep encrypted offline backups.
- **Declarations & listing:** Finalize product name (after trademark review — see [PRODUCT_SPEC.md](PRODUCT_SPEC.md)), package ID, original icon/screenshots, store description, privacy policy URL, Data safety form, content rating, and any applicable permission declarations.

## 3. Distribution channels

| Channel | Purpose |
|---|---|
| Google Play | Primary consumer distribution |
| GitHub | Source code, CI status, development builds, issue tracker |
| F-Droid | Open-source distribution (if build reproducibility and dependency policy pass) |
| Official website | Documentation, privacy policy, verified downloads, benchmark reports |
| Community (Telegram / Reddit / XDA) | Beta recruitment, OEM quirk reports, enthusiast feedback |

## 4. Pre-release gate checklist (0 / 33 completed)

### Architecture (0/4)
- [ ] Portable Rust interfaces (`tenda-core`) stabilized and decoupled from Android APIs
- [ ] Versioned workspace schema, atomic writes, and migration tests verified
- [ ] Module capability/resource declaration contract defined
- [ ] Final package ID and trademark/name availability cleared

### Functionality (0/5)
- [ ] Default HOME role, discovery, launch, and return-to-stock verified
- [ ] Persistent pages, drag-drop, folders, dock, and `AppWidgetHost` working
- [ ] Customization engine reversible with full undo/redo and backup/restore
- [ ] Optional modules stay dormant (no background services) when disabled
- [ ] Safe mode and last-known-good configuration recovery verified

### Performance (0/5)
- [ ] Release download size within target budget (`≤ 10 MB` standard)
- [ ] Idle PSS measured `≤ 50 MB` on default configuration
- [ ] Cold startup measured `≤ 300 ms` on named reference hardware
- [ ] Search P95 measured `≤ 20 ms` (with Kotlin-vs-Rust parity data published)
- [ ] Zero idle polling services and acceptable battery/frame-pacing profiles

### Security (0/5)
- [ ] Merged manifest verified free of unnecessary restricted permissions and tracking SDKs
- [ ] JNI boundary audited and bounded; minimal `unsafe` code reviewed
- [ ] Config/backup validation, size limits, and Keystore encryption for sensitive data verified
- [ ] Dependency vulnerability and license audit completed; `THIRD_PARTY_NOTICES` updated
- [ ] Private security reporting channel published and signing keys secured offline

### Testing (0/6)
- [ ] CI green (Rust tests/Clippy `--locked`, Android unit tests/lint/release build)
- [ ] Reboot, process death, low-memory, and upgrade recovery matrix passed
- [ ] Multi-OEM compatibility verified (Pixel/AOSP, Samsung, OnePlus, OPPO/Realme, Xiaomi)
- [ ] 16 KB page-size runtime compatibility verified on Android 15/16+ image
- [ ] Accessibility verified (TalkBack, font scaling, RTL, keyboard, reduced motion)
- [ ] Profile isolation verified (personal vs. work profile / Private Space)

### Publication (0/8)
- [ ] Google Play developer account verified and production access approved
- [ ] Brand identity, original screenshots, and store descriptions finalized
- [ ] Signed release `.aab` generated and Play App Signing configured
- [ ] Privacy policy published and Play Data safety declaration completed
- [ ] Applicable permission declarations and content rating approved
- [ ] Closed beta requirements satisfied (including 12 testers × 14 days if applicable)
- [ ] Release notes, changelog, and honest benchmark report published
- [ ] Rollback and hotfix release runbook ready

## 5. Rollback & hotfix policy

Never push an untested fix to 100% of users on subsequent updates. Halt rollout immediately on any increase above `0.1%` crash rate, `0.05%` ANR rate, layout loss, or launch failure. Tag every release from a clean CI-passing commit and document how users can revert safely to their stock launcher if needed.
