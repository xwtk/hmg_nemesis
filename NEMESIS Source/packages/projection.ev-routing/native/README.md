# projection.ev-routing: sources and changes

E-GMP CarPlay EV Routing 0.4.3 (`egmp-carplay-ev-routing`, GPL-3.0-or-later; `LICENSE`, attributions in `NOTICE.md`).
This folder is not installed.

| Path | What it is |
|------|------------|
| `ev/` | `Ev` (the calls from the patched methods), `Mod` (log, fixed settings, the state file), `Profile` (the mod's `profile.json`) |
| `mod/` | The mod's classes, as smali |
| `porter/` | The smali pack `files/porter` is made from (not published: it holds the stock app) |

Changes to the mod: `ev/Ev.java` replaces its entry classes (the patched methods call it directly) and `ev/Mod.java` its
context; the iAP bridge (`IapBridge`, `SynSessions`) is left out; the CarPlay theme is only named while `carplay_ultra=1`.
`bin/livepatch` patches libiap2session (kind `session`) and libiap2client (kind `client`); its source is
`tools/addons/livepatch`. `files/libcarplayev.so` is as released: it finds the cave in libiap2session by the patched function's
branch and puts its packet builder in the cave's slot when it loads.

Build: `tools/addons/build.py ev`.
