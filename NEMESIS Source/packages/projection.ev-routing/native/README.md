# projection.ev-routing: sources and changes

E-GMP CarPlay EV Routing 0.4.3 (`egmp-carplay-ev-routing`, GPL-3.0-or-later; `LICENSE`, attributions in `NOTICE.md`).
This folder is not installed.

| Path | What it is |
|------|------------|
| `ev/` | `Ev` (the calls from the patched methods), `Mod` (log, fixed settings, the state file), `Profile` (the mod's `profile.json`) |
| `mod/` | The mod's classes (Java) |
| `lib/` | The source of `files/libcarplayev.so` (C; `bridge_jni.c` includes the others) |
| `porter/` | The smali pack `files/porter` is made from (not published: it holds the stock app) |

Changes to the mod: `ev/Ev.java` replaces its entry class (the patched methods call it directly) and `ev/Mod.java` its
context (`AppProvider` and `StartSession` take an `epp.ev.Mod`); the iAP bridge (`IapBridge`, `SynSessions`) is left out;
the CarPlay theme is only named while `carplay_ultra=1`.
`bin/livepatch` patches libiap2session (kind `session`) and libiap2client (kind `client`); its source is
`tools/addons/livepatch`. Besides the cave it adds two zeroed data words to libiap2session (the slots) and makes the dead
second 0x5202 entry of `iAP2CtlHandleMsgFuncList` the 0x4300 (CarPlayAvailability) entry, which calls slot 1.
`files/libcarplayev.so` finds the cave by the patched function's branch and its header (24 bytes before it, version 3), and
sets the slots: 0 its packet builder (`configure`), 1 its 0x4300 handler (`startSession`); `shutdown` clears both. It
changes nothing else in libiap2session (no `mprotect`). The header also gives what livepatch read from the stock code: the
control session's mutex (`iAP2ControlVehicleStatusUpdatesAfterStart`) and the session handle in a session
(`iAP2SessCtrlSendPowerSourceUpdate`); kind `client` refuses a libiap2client that doesn't keep a client's session at +0x14.
No library version is required: a library without these is refused at install. `lib/` is its source: `tools/addons/native.py ev` with NDK r21e's
clang and LLD rebuilds `files/libcarplayev.so` byte for byte.

Build: `tools/addons/build.py ev`. `tools/addons/srccheck.py ev` checks `files/porter` against the Java.
