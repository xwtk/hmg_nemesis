# projection.ev-routing: sources and changes

E-GMP CarPlay EV Routing 0.4.3 (`egmp-carplay-ev-routing`, GPL-3.0-or-later; `LICENSE`, attributions in `NOTICE.md`).
This folder is not installed.

| Path | What it is |
|------|------------|
| `ev/` | `Ev` (the calls from the patched methods), `Mod` (log, fixed settings, the state file), `Profile` (the mod's `profile.json`), `Precondition` (automatic battery preconditioning, shared by both phones) |
| `mod/` | The mod's classes (Java) |
| `lib/` | The source of `files/libcarplayev.so` (C; `bridge_jni.c` includes the others) |
| `porter/` | The smali pack `files/porter` is made from (not published: it holds the stock app) |

Changes to the mod: `ev/Ev.java` replaces its entry class (the patched methods call it directly) and `ev/Mod.java` its
context (`AppProvider` and `StartSession` take an `epp.ev.Mod`); the iAP bridge (`IapBridge`, `SynSessions`) is left out;
the CarPlay theme is only named while `carplay_ultra=1`.
`bin/livepatch` patches libiap2session (kind `session`) and libiap2client (kind `client`); its source is
`tools/addons/livepatch`. Besides the cave it adds two zeroed data words to libiap2session (the slots) and makes the dead
second 0x5202 entry of `iAP2CtlHandleMsgFuncList` the 0x4300 (CarPlayAvailability) entry, which calls slot 1.
`files/libcarplayev.so` finds the cave by the patched function's branch and its header (24 bytes before it, version 4), and
sets the slots: 0 its packet builder (`configure`), 1 its 0x4300 handler (`startSession`), 2 its handler of the RouteGuidanceUpdate
parameters the stock parser skips (`precondition`, `lib/rg.c`); `shutdown` clears all three. It
changes nothing else in libiap2session (no `mprotect`). The header also gives what livepatch read from the stock code: the
control session's mutex (`iAP2ControlVehicleStatusUpdatesAfterStart`) and the session handle in a session
(`iAP2SessCtrlSendPowerSourceUpdate`); kind `client` refuses a libiap2client that doesn't keep a client's session at +0x14.
No library version is required: a library without these is refused at install. `lib/` is its source: `tools/addons/native.py ev` with NDK r21e's
clang and LLD built the first `files/libcarplayev.so` byte for byte; the current one is NDK r27d's (the same code, a different layout).

## Automatic battery preconditioning (`ev/Precondition.java`, `lib/rg.c`)

Setting `ev_precondition` (default on) in `/data/nemesis/epp/settings`, read once at start like `ev_routing`; off, the app adds no
parameter and the library's slot 2 stays 0. Apple Maps sends the next stop's type, connectors and arrival charge only when the
StartRouteGuidanceUpdate says it supports preconditioning (void parameter 5, with 4): `Ev.rgCount` and `Ev.rgParams` add them for
each component, and bin/livepatch lets libiap2session take them (a 6-entry copy of its parameter table). The parser skips
parameters 22-26; the cave hands them to `rg.c` (`rgEv()` = change count, stop type, DC, power W, arrival Wh). `Ev.noti` takes
the guidance state, time and distance from the RouteGuidanceUpdate and calls `Precondition.update(stop type 2 or 3 and DC, ...)`.
`Precondition` is HMG-API's conditioning: route km and minutes, then the station event once, the route values every 5 s, the
stop as `2047, 1023, 0 0`; it is not started when the car isn't READY, the owner's setting is off or the car is already
conditioning, and gives up when the indicator isn't on in 2 minutes. Test: `tools/addons/evtest` (README there).

## Android Auto (`aa/`)

`Aa` (in HKMC_GPM) uses the same `VehicleSource`, `Profile` and `Calibration` as CarPlay; what is learned is one file for both
(`/data/nemesis/epp/state/ev-calibration.json`), from drives with either phone. CarPlay uses one overall scale. Android Auto uses
its own (`road_*`): only windows averaging 70 km/h or more, each against `RoadModel` at that speed, so easy
city driving can't make the highway look cheap. Neither scale goes more than 10 % below the profile. `AaModel` writes it as Google's energy model: `0x8003`, then a sensor batch
with field 23. Fields used: 1 battery (2 reserve, 3 current, 4 full, Wh; 6 air density), 2 road load (1 A, 2 B, 3 C), 3.7 drive
losses, 4.1 charge power by energy, 5.4 pack losses, 7 climate power by temperature, 8.1 charging times by charger power.
Google doesn't publish the format: the numbers come from aa-proxy-rs's `ev.proto` and willemcvu/egmp-aa-ev-feat's research notes
(no code or tables from either). `bin/livepatch` kind `aa` lets the receiver library pass the sensor on.

### Automatic battery preconditioning (Android Auto)

The same `Precondition`, fed from Google Maps. `Aa.Watcher` (a thread started in `Aa.started`, ended in `Aa.stopped`) reads
projection.turn-by-turn's `epp.Nav` by reflection every 3 s: with no `epp.Nav` in the app (Turn-by-Turn not installed) it logs once that
preconditioning isn't available and does nothing. A soft link only: `projection.turn-by-turn` is not in `depends`. It needs `ev_routing`
and `ev_precondition` on (read when the session starts), not the energy model's library patch.
Each step: status 2 (inactive), or no trip for 60 s, or none yet: `Precondition.stop`; otherwise `update(charger, meters, seconds, "aa")` and
`tick()`. Session end stops it.

Where the values come from: Google Maps' NavigationState (0x8006) `destinations[0]` has an undocumented field 2 on a charger,
`{1 departure Wh, 2 charger power W, 3 planned charging seconds}` (-1 = none); a plain destination has none. nav_bridge (projection.carplay-aa's
`native/livepatch`, applied by turn-by-turn's recv kind) remembers whether it is there with a power above 50 000 W (exactly 50 kW is not
a fast charger) and sets units bit `0x10000` on each trip call (0x8007 `destination_distances[0]`: meters and seconds to the next stop).
Not bit 0x4000: `GpmNaviTBTManager.onTrip` reads `(units >> 12) & 0xf` as the stop's finish/via flag. turn-by-turn's
`GalConnectionSession$4.onNextTurnDistance` override calls `epp.Nav.trip(meters, seconds, units)` for each trip call and `onStatus` calls
`epp.Nav.status(1 active, 2 inactive, 3 rerouting)`. Test: `tools/addons/aatest` (`AaWatchTest`).

Build: `tools/addons/build.py ev aa` (the Android Auto pack: `epp.ev.Precondition` is in it too). `tools/addons/srccheck.py ev aa` checks
`files/porter` against the Java. `files/porter/ref/HKMC_GPM.res` is empty: the pack was built with a resource-less apk, as the classes
use no resource ids (srccheck rejects a `0x7f` literal).
