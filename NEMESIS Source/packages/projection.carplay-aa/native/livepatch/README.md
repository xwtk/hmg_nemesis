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

The ARM build is reproducible: the same sources give the same bytes as `bin/livepatch`.
