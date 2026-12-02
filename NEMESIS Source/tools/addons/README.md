# Projection add-ons: build and test tools

Sources and tools behind `packages/projection.ev-routing` and `packages/projection.carplay-ultra`. They stack on
`projection.carplay-aa` and edit none of the methods the projection packages edit (`addoncheck.py`).

| Path | Does |
|------|------|
| `livepatch/` | `bin/livepatch` of both packages (below). |
| `build.py` | Each package's smali and fingerprint packs. It needs the stock reference smali, the porter's classes and the Android SDK, which are not in this repository. |
| `addoncheck.py` | Fails when two packages edit the same method or add the same class to an app. |
| `gatetest.py` | The caves in a Thumb-2 emulator (Unicorn). |
| `movetest.py` | `livepatch` on a copy of a library with its code moved; `gatetest.py` then checks the result. |

## livepatch

`livepatch_addons.c` is projection.carplay-aa's `livepatch.c` with the kinds `ultra` (libCarPlayCore), `session` (libiap2session)
and `client` (libiap2client), patched as its `recv` kind is: each site by a byte window that matches once (and its exported
function where it has one), the stock instructions checked, the code in a cave in a new LOAD, its table filled on the unit.

| File | Purpose |
|------|---------|
| `ultra.S`, `client.S`, `session.S`, `common.S`, `gate.c` | The caves. |
| `ultra.bin` | CarPlay Ultra's compiled native code (cp-climate 1.2.2). Its source is not here. |
| `gen_caves.py`, `caves_gen.h` | Links the caves and writes the generated header. |

It is the same file in both packages, and not projection.carplay-aa's own binary, because the caves are GPL-3.0-or-later.
NDK r21e, `A=packages/projection.carplay-aa/native/livepatch` (`enhanced.projection/native/livepatch` until EPP 4 is
committed; `bin/livepatch` was built from EPP 4's, which has one more receiver fix):

```sh
python3 gen_caves.py caves_gen.h
armv7a-linux-androideabi19-clang -O2 -fPIE -pie -Wall -Wextra -I$A -o livepatch livepatch_addons.c $A/navtest.c -ldl
python3 $A/strip_gnu_dynamic.py livepatch
```
