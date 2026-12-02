#!/bin/bash
# Builds the EPP add-ons (CarPlay Ultra, EV Routing) from the car's stock smali and libraries:
#   1. runtime/: the mod runtime (hmgapi.hook), compiled to smali
#   2. tools/addonhooks.py: its hook calls, only in methods EPP leaves stock
#   3. porter-ext PackFp: the fingerprint pack (files/porter) against CEEV CAN 250818
#   4. native: the mods' recipes with their gates (tools/addongate.py, ultranames.py), located
#      (tools/recipelocate.py) so bin/lp-recipe applies them to the unit's own build, and LpRecipe's jar
#   5. the package zips, in addons/out
# Needs the case-sensitive image mounted at ../cs (stock trees in cs/stock), the Android SDK and NDK.
#   addons/build.sh [ev] [ultra]   (default both)
set -euo pipefail
A=$(cd "$(dirname "$0")" && pwd)
D=$(cd "$A/.." && pwd)
N="$D/hmg_nemesis/NEMESIS Source"
CS=$D/cs
[ -d "$CS/stock" ] || { echo "mount the image first: hdiutil attach -mountpoint $CS $D/cs.sparseimage" >&2; exit 1; }
SDK=${ANDROID_SDK:-$HOME/Library/Android/sdk}
BT=$(ls -d "$SDK"/build-tools/* | sort -V | tail -1)
JAR=$SDK/platforms/android-34/android.jar
JL=$D/lib/javalibs
SMALI="$(ls "$JL"/*.jar | tr '\n' :)$N/porter/lib/guava-27.1-android.jar:$N/porter/lib/failureaccess-1.0.1.jar"
JD=$D/lib/javalibs-deb
PCP="$D/tools/porter-ext/cls:$JD/smali.jar:$JD/baksmali.jar:$JD/dexlib2.jar:$JD/smali-util.jar:$N/porter/lib/guava-27.1-android.jar:$N/porter/lib/failureaccess-1.0.1.jar:$JD/antlr3-runtime.jar:$JD/stringtemplate.jar"
APKS=$D/inputs/offline-unit/system/app/app

# 1. runtime
R=$A/runtime
rm -rf "$R/out" && mkdir -p "$R/out/cls" "$R/out/dex"
javac --release 8 -nowarn -Xlint:-options -cp "$JAR" -d "$R/out/cls" $(find "$R/src" -name '*.java')
"$BT/d8" --min-api 19 --lib "$JAR" --release --output "$R/out/dex" $(find "$R/out/cls" -name '*.class')
java -cp "$SMALI" org.jf.baksmali.Main d -a 19 -o "$R/out/smali" "$R/out/dex/classes.dex"

# porter helpers (PackFp) on the tree's porter
javac --release 8 -nowarn -Xlint:-options -d "$D/tools/porter-ext/cls" -cp "$PCP" "$N"/porter/src/porter/*.java "$D"/tools/porter-ext/porter/PackFp.java

# 4. native recipes and LpRecipe
NR=$A/native-recipe
NDKBIN=$(ls -d "$SDK"/ndk/*/toolchains/llvm/prebuilt/*/bin | sort -V | tail -1)
export CLANG=$NDKBIN/clang LLD=$NDKBIN/ld.lld
LIBS=$D/inputs/unit-pull-2026-11-10/lib
CORE_IN=$D/builds/native/libCarPlayCore.epp-only.so   # EPP's core patch on stock (3903989d): Ultra's input
W=$(mktemp -d)
trap 'rm -rf "$W"' EXIT
PY=$D/.venv/bin/python
"$PY" "$D/tools/addongate.py" core "$D/reference/hmgapi-src/mods/cp-climate/recipes/carplay-climate-m1.recipe" "$CORE_IN" "$W/core-g.recipe" "$W/wc"
"$PY" "$D/tools/ultranames.py" "$W/core-g.recipe" "$W/core-gu.recipe"
"$PY" "$D/tools/addongate.py" client "$D/reference/ev-routing-0.4.3-extracted/recipes/link-ft-v2.recipe" "$LIBS/libiap2client.so" "$W/cli-g.recipe" "$W/wcl"
mkdir -p "$NR/recipes"
"$PY" "$D/tools/recipelocate.py" "$W/core-gu.recipe" "$CORE_IN" "$NR/recipes/carplay-ultra-core.recipe"
"$PY" "$D/tools/recipelocate.py" "$D/reference/ev-routing-0.4.3-extracted/recipes/native-fc7.recipe" "$LIBS/libiap2session.so" "$NR/recipes/ev-session.recipe"
"$PY" "$D/tools/recipelocate.py" "$W/cli-g.recipe" "$LIBS/libiap2client.so" "$NR/recipes/ev-client.recipe"
mkdir -p "$NR/out/cls" "$NR/out/dex"
javac --release 8 -nowarn -Xlint:-options -d "$NR/out/cls" "$NR/src/LpRecipe.java"
"$BT/d8" --min-api 19 --lib "$JAR" --release --output "$NR/out/dex" "$NR"/out/cls/*.class
(cd "$NR/out/dex" && rm -f ../lp-recipe.jar && zip -q -X ../lp-recipe.jar classes.dex)
for pkg in projection.carplay-ultra projection.ev-routing; do cp "$NR/lp-recipe" "$NR/out/lp-recipe.jar" "$A/$pkg/bin/"; done
cp "$NR/recipes/carplay-ultra-core.recipe" "$A/projection.carplay-ultra/files/"
cp "$NR/recipes/ev-session.recipe" "$NR/recipes/ev-client.recipe" "$A/projection.ev-routing/files/"

mkdir -p "$A/out"
for k in ${@:-ev ultra}; do
    case $k in
    ev) app=Iap2ServerApp; pkg=projection.ev-routing ;;
    ultra) app=HKMC_DiPO; pkg=projection.carplay-ultra ;;
    *) echo "ev or ultra" >&2; exit 1 ;;
    esac
    B=$CS/addons/$k
    rm -rf "$B/hooks" "$B/u" "$B/pack"
    mkdir -p "$B/hooks" "$B/u/ref/stock" "$B/u/ref/patched" "$B/u/overrides/$app"
    # 2. hooks
    "$D/.venv/bin/python" "$D/tools/addonhooks.py" "$CS/stock" "$B/hooks" "$R/out/smali" $k
    cp -R "$CS/stock/${app}_smali" "$B/u/ref/stock/"
    cp -R "$CS/stock/${app}_smali" "$B/u/ref/patched/"
    cp -R "$B/hooks/$app/." "$B/u/ref/patched/${app}_smali/"
    # 3. pack
    java -Xmx4g -cp "$PCP" porter.PackFp "$B/u" "$B/pack" "$APKS" $app
    rm -rf "$A/$pkg/files/porter"
    mkdir -p "$A/$pkg/files/porter"
    cp -R "$B/pack/." "$A/$pkg/files/porter/"
    # 5. zip
    python3 "$N/tools/make_nemesis_package.py" "$A/$pkg" -o "$A/out/$pkg.zip"
done
