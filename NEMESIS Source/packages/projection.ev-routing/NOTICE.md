# Attribution

- EV Routing is E-GMP CarPlay EV Routing 0.4.3, modified for NEMESIS LivePatch by the NEMESIS project between
  2026-12-02 and 2026-12-06 (`native/README.md` in the source lists the changes).
  Original project code is GPL-3.0-or-later; see `LICENSE`.
- `bin/livepatch` contains CarPlay Ultra's native code. Based on LIVI by Lasse Heitgres (https://github.com/f-io/LIVI),
  GPL-3.0-or-later, Copyright (C) 2025-2026 Lasse Heitgres. LIVI's additional term (GPLv3 §7(b)) applies: a work
  containing it must keep that sentence in its legal notices; full text in `tools/addons/livepatch/ultra/NOTICE`.
- `Precondition` (automatic battery preconditioning, in `files/porter` for Iap2ServerApp and HKMC_GPM) is adapted
  from HMG-API's `Commands.conditioning` ([HMG-API](https://github.com/Open-HMG/HMG-API)). `Precondition` is
  AGPL-3.0 (`LICENSE.AGPL`); it is combined with the GPL-3.0 code under GPLv3 §13 and AGPLv3 §13, so AGPL §13 applies
  to the combination.
- [augard/evmaps](https://github.com/augard/evmaps): charging and consumption parameter dictionaries and reference material.
- [egmp-aa-ev-feat](https://github.com/willemcvu/egmp-aa-ev-feat): vehicle-data research reference.
- OpenJDK, Clang/LLD, R8/D8, Android API classes, JSON-java and pyelftools: external build and test tools, not bundled.

The manufacturer's applications, libraries and firmware are not part of this package.

# Corresponding Source

The complete source of this package, with its build scripts, is in the NEMESIS repository at the commit the release was
built from. 1.2.0 was built from commit `8333718fa3b21c47aa3d8c3bc4963c498f183650` (all but this NOTICE and
`bin/livepatch`, which is from commit `7197708`):
https://github.com/xwtk/hmg_nemesis/tree/8333718fa3b21c47aa3d8c3bc4963c498f183650/NEMESIS%20Source

| Package file | Source | Built by |
|--------------|--------|----------|
| `files/porter/*` | `packages/projection.ev-routing/native/{ev,aa,mod}` (Java), `tools/addons/stubs`, the porter (`porter/`), and the stock apps below | `tools/addons/build.py ev aa`, checked by `tools/addons/srccheck.py ev aa` |
| `files/libcarplayev.so` | `packages/projection.ev-routing/native/lib` (C) | `tools/addons/native.py ev <out>` with NDK r27d's clang and LLD (`-z max-page-size=4096`) |
| `bin/livepatch` | `tools/addons/livepatch` (with `ultra/`), `packages/projection.carplay-aa/native/livepatch` | `native.py ultra`, `gen_caves.py`, then NDK r21e, as in `tools/addons/README.md` |
| `bin/lp-lib`, `bin/status.sh`, `scripts/*`, `NEMESIS.data` | themselves (shell, text) | not built |

`tools/addons/README.md` explains where a rebuild's bytes differ from the shipped files (the code is the same).

## Inputs not in the repository

`build.py` reads two things from the head unit's stock software, which belong to the manufacturer and are not published.
Recipients supply them from their own head unit (Android 4.4):

- `UNIVERSAL/ref/stock/Iap2ServerApp_smali` and `UNIVERSAL/ref/stock/HKMC_GPM_smali`: the stock apps as smali. Copy
  `Iap2ServerApp.odex` and `HKMC_GPM.odex` from `/system/app` and the whole `/system/framework` off the unit (adb or a
  USB script). On a unit with LivePatch packages installed, `/system/app` shows the patched apps: copy the stock ones
  with `nemesis livepatch stock /system/app/<file> /data/local/tmp/<file>` (an absolute destination; root or
  the NEMESIS daemon). Then, for each app:
  `tools/porter.sh deodex <app>.odex UNIVERSAL/ref/stock/<app>_smali <framework dir>` (the porter's own deodex at API 17;
  build the porter first with `tools/build_porter.sh`).
- `UNIVERSAL/tgt/ev6_usa/system/app/Iap2ServerApp.apk` and `HKMC_GPM.apk`: only their resource ids are read, into
  `files/porter/ref/*.res`. Use the unit's stock APKs (from the same places as the odex files).

Packs built from another firmware's apps differ from the shipped ones but install the same way: LivePatch ports them onto
each unit's own apps at install.

Build tools (free software, not bundled): JDK 11 to 19 (D8 needs 11, `javac --release 7` ends at 19); the Android SDK (`platforms/android-34`,
build-tools 34.0.0 for D8); smali, baksmali, dexlib2 and smali-util 2.5.2, antlr3-runtime, stringtemplate and jcommander
1.78 (`JAVA_LIBS`, named `smali.jar`, `baksmali.jar`, `dexlib2.jar`, `smali-util.jar`, `antlr3-runtime.jar`,
`stringtemplate.jar`, and `/usr/share/java/jcommander.jar` for `build.py`); `PORTER_CP` is `out/porter-host.jar` from
`tools/build_porter.sh` (D8 on `PATH`, `ANDROID_JAR`) followed by those jars and `porter/lib`, also needed by
`srccheck.py`; `ANDROID_SDK` for `build.py`; the GNU ARM toolchain (`arm-linux-gnueabihf-gcc`,
binutils) for `gen_caves.py`; LLVM clang, `ld.lld`, `llvm-objcopy`, `llvm-nm` and `llvm-readelf` for `native.py`; Android NDK r27d and
r21e; Python 3.
