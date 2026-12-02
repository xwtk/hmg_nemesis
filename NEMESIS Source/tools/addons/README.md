# Projection add-ons: build and test tools

Sources and tools behind `packages/projection.ev-routing` and `packages/projection.carplay-ultra`. They stack on
`projection.carplay-aa` and edit none of the methods the projection packages edit (`addoncheck.py`).

| Path | Does |
|------|------|
| `runtime/` | The mod runtime each add-on adds to its app: `Runtime.start(context, "<mod id>:<switch key>")` loads the mod from `/data/local/epp/mods/<id>` while its switch is on and reports in `/data/local/epp/state/<id>`; `Points` runs the mod's hooks. |
| `addonhooks.py` | Writes the hook calls into a copy of the stock smali (`ev`: Iap2ServerApp, `ultra`: HKMC_DiPO). |
| `porter-ext/` | `PackFp` (fingerprint pack from stock and patched trees) and `ChainPort` (the unit's port step, on smali: a package on top of another's output). Compile with the porter's sources. |
| `addongate.py`, `native-recipe/gate/` | Gates the mods' native patches on their state file. Every library address the gate uses is a rel32 line. |
| `ultranames.py` | CarPlay Ultra's native log messages renamed in place. |
| `recipelocate.py` | Adds an anchor to a recipe for every library address (import stub, GOT slot, exported symbol, byte window, literal), so it applies to other builds. |
| `native-recipe/` | `LpRecipe` (finds the anchors in the unit's library and applies the recipe; dalvikvm or a PC JVM) and `lp-recipe` (the LivePatch exec tool around it: a library it can't place the patch in is left as it is, and `/data/local/epp/native/<library>` says why). |
| `recipe2file.py` | The reference: a recipe applied to a file at its own addresses. |
| `addoncheck.py` | Fails when two packages edit the same method or add the same class to an app. |
| `gatetest.py`, `recipemove_test.py` | The gates in a Thumb-2 emulator (Unicorn); LpRecipe on copies of a library with its code moved. |
| `build.sh`, `test.sh` | The full build and the test matrix. |

`build.sh` and `test.sh` need inputs that are not in this repository: a unit's stock smali and libraries
(CEEV CAN 250818 for the shipped packs), the mods' original recipes, the Android SDK and NDK, and an emulator
for ART verification. They show the steps and paths as used.
