# Attribution

- CarPlay Ultra is cp-climate 1.2.2 (CarPlay Ultra-Lite), modified for NEMESIS LivePatch by the NEMESIS project between
  2026-12-02 and 2026-12-05 (`native/README.md` in the source lists the changes). GPL-3.0-or-later; see `LICENSE`.
- Credit for the CarPlay Ultra feature flags and handshake work goes to SafariForest.
- The climate controls were developed to work with the IONIQ 6 initially.
- Based on LIVI by Lasse Heitgres (https://github.com/f-io/LIVI). Copyright (C) 2025-2026 Lasse Heitgres,
  GPL-3.0-or-later, with an additional term under GPLv3 §7(b); see `NOTICE`.
- OpenJDK, Clang/LLD, R8/D8, Android API classes and the GNU ARM toolchain: external build tools, not bundled.

The manufacturer's applications, libraries and firmware are not part of this package.

# Corresponding Source

The complete source of this package, with its build scripts, is in the NEMESIS repository
(https://github.com/xwtk/hmg_nemesis) at the commit a release is built from. 1.0.0 was built from commit
`7197708` (all but this NOTICE.md):
https://github.com/xwtk/hmg_nemesis/tree/7197708/NEMESIS%20Source

| Package file | Source | Built by |
|--------------|--------|----------|
| `files/porter/*` | `packages/projection.carplay-ultra/native/{ultra,mod}` (Java), `tools/addons/stubs`, the porter (`porter/`), and the stock app | `tools/addons/build.py ultra`, checked by `tools/addons/srccheck.py ultra` |
| `bin/livepatch` | `tools/addons/livepatch` (with `ultra/`), `packages/projection.carplay-aa/native/livepatch` | `native.py ultra`, `gen_caves.py`, then NDK r21e, as in `tools/addons/README.md` |
| everything else | itself (shell, text) | not built |

`ultra.bin` in `bin/livepatch` is cp-climate 1.2.2's build of `tools/addons/livepatch/ultra/` with its log lines reworded
in place, so `native.py ultra` gives the same code with different bytes (`tools/addons/README.md`).

`build.py ultra` reads the stock DiPO app, which belongs to the manufacturer and is not published. Recipients supply it
from their own head unit: `UNIVERSAL/ref/stock/HKMC_DiPO_smali` (from `/system/app/HKMC_DiPO.odex` and
`/system/framework`, with `tools/porter.sh deodex`) and `UNIVERSAL/tgt/ev6_usa/system/app/HKMC_DiPO.apk`. With
projection.carplay-aa installed, `/system/app/HKMC_DiPO.odex` is patched: copy the stock one with
`nemesis livepatch stock /system/app/HKMC_DiPO.odex /data/local/tmp/HKMC_DiPO.odex`. The build tools are the ones
`projection.ev-routing/NOTICE.md` lists, plus build-tools 36.0.0 (D8 for the mod).
