#!/bin/bash
# Tests the EPP add-ons on the Mac (run addons/build.sh first). Exits 1 on any failure.
#   dex:     each add-on ports on CEEV CAN 250818 alone and with the base (projection.carplay-aa) in both install orders
#            (identical results); ART's verifier accepts EPP + the add-on (emulator-5570, when it's up)
#   native:  LpRecipe on the car's libraries gives the reference files (tools/recipe2file.py); on copies
#            with the code moved (tools/recipemove_test.py) every address is found and the result matches;
#            the gates run right on both (tools/gatetest.py, Unicorn)
#   package: the LivePatch package check, and every shell script parses in mksh (emulator)
set -uo pipefail
A=$(cd "$(dirname "$0")" && pwd)
D=$(cd "$A/.." && pwd)
N="$D/hmg_nemesis/NEMESIS Source"
MAIN="$D/hmg_main/NEMESIS Source"   # main: NEMESIS 1.17.3 and the projection.* packages
CS=$D/cs
PY=$D/.venv/bin/python
JD=$D/lib/javalibs-deb
PCP="$D/tools/porter-ext/cls-main:$JD/smali.jar:$JD/baksmali.jar:$JD/dexlib2.jar:$JD/smali-util.jar:$N/porter/lib/guava-27.1-android.jar:$N/porter/lib/failureaccess-1.0.1.jar:$JD/antlr3-runtime.jar:$JD/stringtemplate.jar"
JL=$D/lib/javalibs
SMALI="$(ls "$JL"/*.jar | tr '\n' :)$N/porter/lib/guava-27.1-android.jar:$N/porter/lib/failureaccess-1.0.1.jar"
U=$D/inputs/offline-unit/system
LIBS=$D/inputs/unit-pull-2026-11-10/lib
EPP_PK="$MAIN/packages/projection.carplay-aa/files/porter"   # the base package
EPP_OUT=$CS/main/aa       # the base ported on CAN 250818 (main's porter)
BASE_PKGS="carplay-aa=$MAIN/packages/projection.carplay-aa/files/porter turn-by-turn=$MAIN/packages/projection.turn-by-turn/files/porter wifi-recovery=$MAIN/packages/projection.wifi-recovery/files/porter"
EMU=emulator-5570
fails=0
ok() { echo "ok   $*"; }
bad() { echo "FAIL $*"; fails=$((fails + 1)); }
emu() { adb -s $EMU get-state >/dev/null 2>&1; }

echo "== dex"
for k in ev ultra; do
    case $k in ev) app=Iap2ServerApp; pkg=projection.ev-routing ;; ultra) app=HKMC_DiPO; pkg=projection.carplay-ultra ;; esac
    PK=$A/$pkg/files/porter
    T=$CS/addons/$k/test
    rm -rf "$T" && mkdir -p "$T/files"
    if PORTER_FILES=$T/files java -Xmx4g -cp "$PCP" porter.Main device "$PK" $app $U/app/app/$app.odex $U/app/app/$app.apk \
        "$T/$app.dz" "$T/$app.json" $U/framework >"$T/alone.log" 2>&1; then ok "$app alone"; else bad "$app alone: $(tail -1 "$T/alone.log")"; fi
    S=$CS/stock/${app}_smali
    if java -Xmx4g -cp "$PCP" porter.ChainPort "$PK" $app $U/app/app/$app.apk "$T/a2" "$S" "$EPP_OUT/$app" >"$T/a.log" 2>&1
    then ok "$app after the base"; else bad "$app after the base: $(tail -1 "$T/a.log")"; fi
    # the base alone on this build first: what it reports there (CAN 250818: the called members that differ) is
    # the base's own, and must be all it reports on top of the add-on
    java -Xmx4g -cp "$PCP" porter.ChainPort "$EPP_PK" $app $U/app/app/$app.apk "$T/b0" "$S" >"$T/b0.log" 2>&1
    want=$(tail -1 "$T/b0.log" | sed 's/.*conflicts/conflicts/; s/ changed.*//')
    java -Xmx4g -cp "$PCP" porter.ChainPort "$EPP_PK" $app $U/app/app/$app.apk "$T/b2" "$S" "$T/files/$app" >"$T/b.log" 2>&1
    got=$(tail -1 "$T/b.log" | sed 's/.*conflicts/conflicts/; s/ changed.*//')
    if [ "$got" = "$want" ]; then ok "base after $app (as the base alone: $got)"; else bad "base after $app: $got, alone: $want"; fi
    mkdir -p "$T/finA" "$T/finB"
    cp -R "$EPP_OUT/$app/." "$T/finA/"; cp -R "$T/a2/." "$T/finA/"
    cp -R "$T/files/$app/." "$T/finB/"; cp -R "$T/b2/." "$T/finB/"
    if diff -rq "$T/finA" "$T/finB" >/dev/null; then ok "$app: both orders identical"; else bad "$app: the orders differ"; fi
    if emu; then
        mkdir -p "$T/full"; cp -R "$S/." "$T/full/"; cp -R "$T/finA/." "$T/full/"
        java -cp "$SMALI" org.jf.smali.Main assemble -a 19 -o "$T/$k.dex" "$T/full"
        adb -s $EMU shell mkdir -p /data/local/tmp/v >/dev/null
        adb -s $EMU push "$T/$k.dex" /data/local/tmp/v/ >/dev/null 2>&1
        adb -s $EMU logcat -c
        adb -s $EMU shell "cd /data/local/tmp/v && dex2oat64 --dex-file=$k.dex --oat-file=$k.odex --compiler-filter=verify --instruction-set=arm64 -j4 --runtime-arg -verbose:verifier >/dev/null 2>&1"
        h=$(adb -s $EMU logcat -d | grep -c 'hard failure\|VerifyError\|rejecting')
        if [ "$h" = 0 ]; then ok "$app: ART verifies the base + the add-on"; else bad "$app: $h verifier rejections"; fi
    else
        echo "skip ART (no $EMU)"
    fi
done

echo "== native"
NR=$A/native-recipe
W=$(mktemp -d)
trap 'rm -rf "$W"' EXIT
ref() { # recipe, lib, want md5 (the reference converter on the same recipe without anchors)
    java -cp "$NR/out/cls" LpRecipe apply "$1" "$2" "$W/lp.so" >/dev/null
    "$PY" "$D/tools/recipe2file.py" "$1" "$2" "$W/ref.so" >/dev/null
    if cmp -s "$W/lp.so" "$W/ref.so"; then ok "$(basename "$1"): LpRecipe = recipe2file on the car's library"
    else bad "$(basename "$1"): LpRecipe differs from recipe2file"; fi
}
ref "$NR/recipes/carplay-ultra-core.recipe" "$D/builds/native/libCarPlayCore.epp-only.so"
ref "$NR/recipes/ev-session.recipe" "$LIBS/libiap2session.so"
ref "$NR/recipes/ev-client.recipe" "$LIBS/libiap2client.so"
java -cp "$NR/out/cls" LpRecipe apply "$NR/recipes/carplay-ultra-core.recipe" "$D/builds/native/libCarPlayCore.epp-only.so" "$W/core.so" >/dev/null
java -cp "$NR/out/cls" LpRecipe apply "$NR/recipes/ev-client.recipe" "$LIBS/libiap2client.so" "$W/cli.so" >/dev/null
if "$PY" "$D/tools/gatetest.py" "$W/core.so" "$W/cli.so" >"$W/g.log"; then ok "gates (Unicorn)"; else bad "gates: $(grep FAIL "$W/g.log" | head -3)"; fi
java -cp "$NR/out/cls" LpRecipe apply "$NR/recipes/carplay-ultra-core.recipe" "$W/core.so" "$W/x.so" >/dev/null
[ $? = 10 ] && ok "already patched: exit 10" || bad "already patched: not 10"
java -cp "$NR/out/cls" LpRecipe apply "$NR/recipes/ev-session.recipe" "$LIBS/libiap2client.so" "$W/x.so" >/dev/null
[ $? = 2 ] && ok "another library: exit 2, nothing written" || bad "another library: not 2"
for s in 0x40 0x1000 0x2468; do
    M=$W/m$s
    r=0
    "$PY" "$D/tools/recipemove_test.py" "$NR/out/cls" "$NR/recipes/carplay-ultra-core.recipe" "$D/builds/native/libCarPlayCore.epp-only.so" "$M" $s >"$M.log" 2>&1 || r=1
    "$PY" "$D/tools/recipemove_test.py" "$NR/out/cls" "$NR/recipes/ev-session.recipe" "$LIBS/libiap2session.so" "$M" $s >>"$M.log" 2>&1 || r=1
    "$PY" "$D/tools/recipemove_test.py" "$NR/out/cls" "$NR/recipes/ev-client.recipe" "$LIBS/libiap2client.so" "$M" $s >>"$M.log" 2>&1 || r=1
    if [ $r = 0 ]; then ok "code moved by $s: every address found, results match"; else bad "moved $s: $(grep -m2 'FAIL\|DIFF' "$M.log")"; fi
    if SHIFT=$s "$PY" "$D/tools/gatetest.py" "$M/carplay-ultra-core.lp.so" "$M/ev-client.lp.so" >"$M.g.log"; then ok "code moved by $s: gates run right"
    else bad "moved $s gates: $(grep -m3 FAIL "$M.g.log")"; fi
done

echo "== clashes with the base packages"
# shellcheck disable=SC2086
if python3 "$D/tools/addoncheck.py" $BASE_PKGS "EV Routing=$A/projection.ev-routing/files/porter" "CarPlay Ultra=$A/projection.carplay-ultra/files/porter" >"$W/clash.log"; then
    ok "no method or class clashes with the base packages"; else bad "clashes: $(grep FAIL "$W/clash.log" | head -3)"; fi

echo "== package"
"$PY" - "$A" "$N" <<'EOF' && ok "LivePatch package check" || bad "LivePatch package check"
import importlib.util, os, sys, tempfile
a, n = sys.argv[1], sys.argv[2]
src = os.path.join(n, "tests/pkg_livepatch_check.py")
code = open(src).read()
cut = code.find("\nif __name__")
m = {"__file__": src, "__name__": "chk"}
exec(compile(code[:cut] if cut > 0 else code, src, "exec"), m)
root = tempfile.mkdtemp()
os.makedirs(os.path.join(root, "packages"))
bad = 0
for p in ("projection.ev-routing", "projection.carplay-ultra"):
    os.symlink(os.path.join(a, p), os.path.join(root, "packages", p))
m["ROOT"] = root
m["private"] = lambda p: False
for p in ("projection.ev-routing", "projection.carplay-ultra"):
    r = m["check"](p)
    if r:
        print(p, r)
        bad = 1
sys.exit(bad)
EOF
if emu; then
    R=/data/local/tmp/addsh
    adb -s $EMU shell "rm -rf $R; mkdir -p $R" >/dev/null
    for f in "$A"/carplay.*/bin/status.sh "$A"/carplay.*/bin/lp-recipe "$A"/carplay.*/scripts/*.sh "$A"/carplay.*/svc/*.sh; do
        [ -f "$f" ] || continue
        n=$(echo "${f#$A/}" | tr / _)
        adb -s $EMU push "$f" $R/$n >/dev/null 2>&1
        if adb -s $EMU shell "sh -n $R/$n" >/dev/null 2>&1; then :; else bad "mksh: ${f#$A/}"; fi
    done
    ok "shell scripts parse in mksh"
fi
echo
[ $fails = 0 ] && echo "all add-on tests passed" || echo "$fails failed"
[ $fails = 0 ]
