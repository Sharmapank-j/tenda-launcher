# Roadmap — one upgradeable product

| Milestone | Deliverable | Gate |
|---|---|---|
| 0.1 developer preview | This repository; app catalog, pin workspace, modes, native search | CI green; install and role test |
| 0.2 core stabilization | Workspace schema, native parity, deterministic indexing, safe recovery, icon cache | Reboot/process death, migration, profile leak tests |
| 0.3 workspace | Pages, folders, dock, drag/drop, AppWidgetHost | Widget lifecycle and persistence tests |
| 0.4 customization | FlexLayout, themes, icon packs, gestures, profiles | Undo/restore, accessibility |
| 0.5 design | Motion, adaptive materials, original design system | Frame pacing, battery and low-end device gates |
| 0.6 productivity | Shelf, Edge, SmartStack, library categories | Disabled modules use no persistent services |
| 0.7 security | Backup, safe mode, profile isolation, permission review | Threat-model signoff and migration tests |
| 0.8–0.9 beta | Focus, automation, polish, compatibility | Closed beta and release blocker closure |
| 1.0 stable | Tested, signed public app | Release checklist; no placeholder features |
| 1.x | Optional modules, intelligence, continuity, desktop | Separate resource/permission budget |
| Future OS | Portable core reuse and native platform adapter | Separate OS research and compatibility plan |

Prefer small feature PRs with tests and performance evidence. No invented benchmark values. Core remains offline, no mandatory accounts or AI. Add dependencies only with documented benefit. Version milestones are proposed and may be adjusted to quality gates.
