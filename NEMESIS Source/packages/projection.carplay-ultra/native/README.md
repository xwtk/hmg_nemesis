# projection.carplay-ultra: sources and changes

cp-climate 1.2.2 (CarPlay Ultra-Lite, GPL-3.0-or-later; `LICENSE`, `NOTICE`), based on LIVI by Lasse Heitgres
(https://github.com/f-io/LIVI). This folder is not installed.

| Path | What it is |
|------|------------|
| `ultra/` | `Ultra` (the calls from the patched methods), `Mod` (log, fixed settings, the state file) |
| `mod/` | The mod's classes (Java) |
| `porter/` | The smali pack `files/porter` is made from (not published: it holds the stock app) |

Changes to the mod: its session code is `CpClimate.sessionStarted` / `sessionFinalized`, called directly by the patched
methods; its context is `ultra/Mod.java`; log lines say `CarPlay Ultra`, in the native code too.
`bin/livepatch` patches libCarPlayCore (kind `ultra`), on top of projection.carplay-aa's core patch; its source is
`tools/addons/livepatch`. CarPlay Ultra's own native code is `tools/addons/livepatch/ultra/` (C and Thumb-2 assembly), built
into `ultra.bin` by `tools/addons/native.py ultra`.

Build: `tools/addons/build.py ultra`. `tools/addons/srccheck.py ultra` checks `files/porter` against the Java.
