#!/bin/bash
# Builds the EPP app into ../../app/EPP.apk (Android 4.4, no Gradle): aapt, javac 8, d8, apksigner
# (v1 signature for KitKat). Signed with the NEMESIS key, like the Manager and Engine Sound
# (manager/nemesis.keystore, alias and password from manager/Makefile; not published).
#   ANDROID_SDK (default ~/Library/Android/sdk), BUILD_TOOLS (default the newest), PLATFORM (android-34)
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_SDK:-$HOME/Library/Android/sdk}
BT=${BUILD_TOOLS:-$(ls -d "$SDK"/build-tools/* | sort -V | tail -1)}
JAR=$SDK/platforms/${PLATFORM:-android-34}/android.jar
M=../../../../manager
KS=$M/nemesis.keystore
[ -f "$KS" ] || { echo "no NEMESIS signing key at $KS" >&2; exit 1; }
ALIAS=$(sed -n 's/^ALIAS *:= *//p' $M/Makefile)
export PASS=$(sed -n 's/^PASS *:= *//p' $M/Makefile)
rm -rf out && mkdir -p out/gen out/classes out/dex ../../app
"$BT/aapt" package ${EPP_DEBUG:+--debug-mode} -f -M AndroidManifest.xml -S res -I "$JAR" -F out/res.apk -J out/gen --custom-package com.nemesis.epp
javac --release 8 -nowarn -Xlint:-options -cp "$JAR" -d out/classes $(find out/gen -name R.java) $(find src -name '*.java')
"$BT/d8" --min-api 19 --lib "$JAR" --release --output out/dex $(find out/classes -name '*.class')
cp out/res.apk out/unsigned.apk
(cd out/dex && zip -q -X ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 out/unsigned.apk out/aligned.apk
"$BT/apksigner" sign --ks "$KS" --ks-key-alias "$ALIAS" --ks-pass env:PASS --key-pass env:PASS --min-sdk-version 19 --out ../../app/EPP.apk out/aligned.apk
rm -f ../../app/EPP.apk.idsig
echo "wrote $(cd ../../app && pwd)/EPP.apk ($(wc -c < ../../app/EPP.apk) bytes)"
