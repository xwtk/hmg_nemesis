#!/usr/bin/env bash
# The native daemon must be what the unit can load: 32-bit ARM, PIE, stripped, no RPATH/RUNPATH,
# and linked only against libraries every Gen5W image has.
set -euo pipefail
BIN=${1:?usage: check_elf.sh path/to/nemesis}
ALLOWED="libc.so libz.so libdl.so libm.so liblog.so"
fail=0
h=$(readelf -h "$BIN")
grep -q 'Class:.*ELF32' <<< "$h" || { echo "FAIL: not ELF32"; fail=1; }
grep -q 'Machine:.*ARM' <<< "$h" || { echo "FAIL: not ARM"; fail=1; }
grep -q 'Type:.*DYN' <<< "$h" || { echo "FAIL: not PIE (Type is not DYN)"; fail=1; }
d=$(readelf -d "$BIN")
if grep -qE 'RPATH|RUNPATH' <<< "$d"; then echo "FAIL: has RPATH/RUNPATH"; fail=1; fi
for lib in $(sed -n 's/.*Shared library: \[\(.*\)\]/\1/p' <<< "$d"); do
    case " $ALLOWED " in *" $lib "*) ;; *) echo "FAIL: needs $lib (allowed: $ALLOWED)"; fail=1 ;; esac
done
if readelf -S "$BIN" | grep -q '\.symtab'; then echo "FAIL: not stripped (.symtab present)"; fail=1; fi
[ $fail = 0 ] && echo "ok $BIN: ELF32 ARM PIE, needs $(sed -n 's/.*Shared library: \[\(.*\)\]/\1/p' <<< "$d" | tr '\n' ' ')"
exit $fail
