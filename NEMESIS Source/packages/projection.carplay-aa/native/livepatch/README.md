# bin/livepatch (source)

The tool `bin/lp-lib` calls to patch the native libraries of projection.carplay-aa (`libCarPlayCore`,
`libCarPlayAudio`, `libCarPlayUtils`) and projection.turn-by-turn (`libautoreceiver_infobank`, the receiver).
NEMESIS LivePatch runs it with `engine=exec`; it is separate from NEMESIS's own `livepatch.c`.

```text
livepatch check <so> <kind>          0 stock, 10 already patched, 1 not a build it can patch
livepatch apply <in> <out> <kind>    kind: core | audio | utils | recv
livepatch locate <so> recv           where the receiver patch sites were found
livepatch dexsig <odex>              0 if the file is an odex
```

## Files

| File | Purpose |
|------|---------|
| `livepatch.c` | The tool. Finds the patch sites by byte windows and symbols, checks the stock opcodes, writes the patched copy. |
| `nav_bridge.c`, `nav_bridge.S` | The turn-by-turn translator spliced into the receiver (a position independent cave), and its host tests (`-DHOST_TEST`). |
| `navtest.c` | Runs the same test vectors on the cave bytes of a patched library on the unit, before the output is accepted. |
| `nav_gen.h` | Generated: the linked cave and the reference byte windows. Rebuild with `gen_nav.py`. |
| `gen_nav.py`, `patch_nav_bridge.py`, `patch_any.py`, `locate.py` | Generator and the reference patcher used to check the C implementation byte for byte. |
| `strip_gnu_dynamic.py` | Post-link step for the ARM build. |
| `test_recv.py`, `test_locate.py` | Regression checks. They need the stock firmware libraries, which are not in this repository. |

## Build

ARM binary for the unit (NDK r21e), then strip the GNU dynamic section:

```sh
armv7a-linux-androideabi19-clang -O2 -fPIE -pie -Wall -Wextra -o livepatch livepatch.c navtest.c -ldl
python3 strip_gnu_dynamic.py livepatch
```

Host build, for the tests:

```sh
cc -O2 -Wall -Wextra -o livepatch.host livepatch.c navtest.c -ldl
cc -DHOST_TEST -O2 -Wall -o navhost nav_bridge.c && ./navhost
UNIVERSAL=<dir with tgt/<build>/system/lib/...> python3 -I test_recv.py ./livepatch.host
```

After changing `nav_bridge.c`, regenerate `nav_gen.h` from the 260507 EV6 receiver:

```sh
python3 -I gen_nav.py <ev6 libautoreceiver_infobank.so> nav_gen.h
```

Without that library (it is not in this repository), `gen_nav.py --cave-only nav_gen.h` relinks the cave into the existing header and keeps the
reference windows. The cave is built with GNU `arm-linux-gnueabihf-gcc` by default; an NDK does as well:
`NAV_CC="<ndk>/bin/armv7a-linux-androideabi21-clang -fuse-ld=lld" NAV_BINUTILS=<ndk>/bin/llvm- python3 -I gen_nav.py --cave-only nav_gen.h`
(the current `nav_gen.h` cave is NDK r27d's). `test_recv.py` and `patch_any.py` compare the C patcher with `patch_nav_bridge.py` byte for byte, and
need the firmware corpus.

## Charger next stop

The cave keeps one word between calls: the patcher adds a zero page after the receiver's writable LOAD (its memsz grows to cover it, so the
loader maps it as bss), puts the cave segment after it, and writes the word's address (relative to the cave's table, at table + 32) for the cave
to pass to `nav_bridge` as its ninth argument. From each NavigationState (0x8006) the cave stores whether `destinations[0]` has Google Maps'
charger field 2 with power above 50 000 W (field 2 of that message: 1 departure Wh, 2 power W, 3 planned charge s; -1 = none); a state with
no destinations or without it clears it. Every trip call to `onNextTurnDistance` (units bit 0x100) then also has `CHARGER_BIT` 0x10000 while
it is set. Not 0x4000: GpmNaviTBTManager reads `(units >> 12) & 0xf` as the finish/via flag, so bits 12..15 are taken (`nav_bridge.c` checks at
compile time that the bit is clear of the unit in the low 8, 0x100, 0x200, the preview slot at bit 10, 0x800 and bits 12..15). The host tests
(`navtest.c` runs the same vectors on the shipped cave bytes on an ARM unit) cover 180 kW, 7 kW, exactly 50 kW, a plain address and the order
of state and position.
The ARM build is reproducible: the same sources give the same bytes as `bin/livepatch`.
projection.turn-by-turn's `bin/livepatch` (the only one that applies `recv`) was built with NDK r27d: `armv7a-linux-androideabi21-clang -O2 -fPIE -pie
-Wl,-z,max-page-size=4096 ... livepatch.c navtest.c -ldl`, then `strip_gnu_dynamic.py`. `bin/livepatch` of this package is the earlier r21e build.
