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

## Android Auto (`aa/`)

`Aa` (in HKMC_GPM) uses the same `VehicleSource`, `Profile` and `Calibration` as CarPlay; what is learned is one file for both
(`/data/nemesis/epp/state/ev-calibration.json`), from drives with either phone. CarPlay uses one overall scale. Android Auto uses
its own (`road_*`): only windows averaging 70 km/h or more, each against `RoadModel` at that speed, so easy
city driving can't make the highway look cheap. Neither scale goes more than 10 % below the profile. `AaModel` writes it as Google's energy model: `0x8003`, then a sensor batch
with field 23. Fields used: 1 battery (2 reserve, 3 current, 4 full, Wh; 6 air density), 2 road load (1 A, 2 B, 3 C), 3.7 drive
losses, 4.1 charge power by energy, 5.4 pack losses, 7 climate power by temperature, 8.1 charging times by charger power.
Google doesn't publish the format: the numbers come from aa-proxy-rs's `ev.proto` and willemcvu/egmp-aa-ev-feat's research notes
(no code or tables from either). `bin/livepatch` kind `aa` lets the receiver library pass the sensor on.

Build: `tools/addons/build.py ev aa`. `tools/addons/srccheck.py ev` checks `files/porter` against the Java.
