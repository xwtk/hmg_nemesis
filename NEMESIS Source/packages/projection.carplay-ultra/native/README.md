# projection.carplay-ultra: sources and changes

CarPlay Ultra: cp-climate 1.2.2 (CarPlay Ultra-Lite, GPL-3.0-or-later, `mod/LICENSE`) on the projection packages.

Based on LIVI by Lasse Heitgres (https://github.com/f-io/LIVI). See `mod/NOTICE`.

This folder is not installed.

## What the package carries

| Path | What it is |
|------|------------|
| `mod/` | The mod as released (1.2.2), with one change (below). Copied to `/data/local/epp/mods/cp-climate` by `scripts/post.sh`. |
| `files/porter/` | The HKMC_DiPO dex step: the mod runtime (`hmgapi.hook`, source in `tools/addons/runtime`) and its hook calls, made by `tools/addons/addonhooks.py ultra`. |
| `files/carplay-ultra-core.recipe` | The mod's libCarPlayCore recipe (`carplay-climate-m1`), with its four branches through a gate (`tools/addons/addongate.py core`) that follows `/data/local/epp/state/cp-climate`, located by `tools/addons/recipelocate.py`. It applies on top of projection.carplay-aa's core patch. |
| `bin/lp-recipe`, `bin/lp-recipe.jar` | The LivePatch exec tool that applies it on the unit's own build of the library (`tools/addons/native-recipe`). |
| `svc/fw.sh` | Opens the vehicle state ports (TCP 7130-7132, 7134-7135) on the hotspot while the mod is loaded. |

## Changes to the mod

- Log lines say `CarPlay Ultra` instead of `cp-climate`: in `mod/hooks.jar` (its log prefix strings) and in the
  native recipe's messages (`tools/addons/ultranames.py`, which keeps every message's length and printf
  conversions). The mod's id, folder and state file stay `cp-climate`.
- The recipe's four branches go through the gate; the code they reach is the mod's.

Build and tests: `tools/addons/README.md`.
