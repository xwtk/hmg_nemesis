# projection.ev-routing: sources and changes

EV Routing for Apple Maps: E-GMP CarPlay EV Routing 0.4.3 (`egmp-carplay-ev-routing`, GPL-3.0-or-later,
`mod/LICENSE`, attributions in `mod/NOTICE.md`) on the projection packages. This folder is not installed.

## What the package carries

| Path | What it is |
|------|------------|
| `mod/` | The mod as released (0.4.3-ioniq6.15.1), with one change (below). Copied to `/data/local/epp/mods/egmp-carplay-ev-routing` by `scripts/post.sh`. |
| `files/porter/` | The Iap2ServerApp dex step: the mod runtime (`hmgapi.hook`, source in `tools/addons/runtime`) and its hook calls, made by `tools/addons/addonhooks.py ev`. |
| `files/ev-session.recipe`, `files/ev-client.recipe` | The mod's native recipes (`native-fc7`, `link-ft-v2`), located by `tools/addons/recipelocate.py`. `link-ft-v2` runs through a gate (`tools/addons/addongate.py client`) that follows `/data/local/epp/state/egmp-carplay-ev-routing`. |
| `bin/lp-recipe`, `bin/lp-recipe.jar` | The LivePatch exec tool that applies them on the unit's own build of the library (`tools/addons/native-recipe`). |
| `files/libcarplayev.so` | The mod's native library, as released. |

## Changes to the mod

- `mod/egmp-carplay-ev-routing.jar`: the profile path string `/system/etc/carplay.ev-routing/profile.json` is
  `/data/local/epp/mods/egmp-carplay-ev-routing/profile.json` (LivePatch can't add a folder to `/system/etc`).
  Nothing else changed.
- `link-ft-v2.recipe`: the patch site branches through the gate; the patched instruction is the mod's.

Build and tests: `tools/addons/README.md`.
