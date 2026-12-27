# Product feature matrix

Status: SOURCE = implemented in source, unverified on Android. PLANNED = not implemented. OS = privileged/future platform only. References indicate conceptual inspiration, not copied code.

| Module | Features | Status | Inspiration |
|---|---|---|---|
| Shell/Library | HOME role, launch, app list, personal profile | SOURCE | AOSP |
| Workspace | Pins, ordering, 3–6 columns, labels | SOURCE | Lawnchair |
| Search | Exact/prefix/word-prefix/fuzzy, local rank | SOURCE | KISS |
| Modes | Classic and Lite, light/dark workspace | SOURCE | KISS/Nothing |
| FlexLayout | Pages, drag/drop, free position, collision, scalable icons | PLANNED | ColorOS/One UI |
| Folders/Dock | Large direct-launch folders, configurable dock | PLANNED | Nothing/OxygenOS |
| Widgets | AppWidgetHost, resizing, stacked and interactive widgets | PLANNED | AOSP/Apple/Samsung |
| Studio/Theme | Design editor, import/export, icon packs, typography, undo | PLANNED | Lawnchair/Good Lock |
| Motion/Glass | Interruptible spring, blur, adaptive materials, reduced motion | PLANNED | OnePlus/ColorOS/Apple |
| Shelf/Edge | Dashboard, shortcuts, one-handed reach | PLANNED | OnePlus/Samsung |
| Library Plus | Categories, aliases, work/private profiles | PLANNED | Apple/Samsung |
| Focus/Automation | Workspace presets, permission-aware triggers/actions | PLANNED | Apple/Samsung |
| Shield/Backup | Keystore, migrations, export, safe mode | PLANNED | Android |
| Live | Local timers/media and authorized notifications | PLANNED | Apple/ColorOS/Samsung |
| Connect | Authenticated pairing, share, sync, clipboard | PLANNED | Apple/Samsung |
| Intelligence | Optional local contextual recommendations | PLANNED | OEM UX |
| Desktop | Tablet/foldable and external display adaptation | PLANNED | DeX/iPadOS |
| Native shell | Recents, system navigation, lockscreen/AOD, system-wide themes, multiwindow, app isolation | OS | AOSP/One UI/Apple |

No app hiding is presented as security. Privileged features must not be simulated with deceptive permission requests. Standalone launcher respects Android platform limits.
