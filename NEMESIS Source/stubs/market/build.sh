#!/bin/bash
# Builds the launcher stub template into <outdir> (the Manager's res/raw):
#   stub_apk   the template, signed; installed as is it is the com.mobis.market stub
#   stub_key   the stub signing key (PKCS#8 DER), so the Manager can sign per-package copies
# The stub key is its own (stubs/stub.keystore, made on first build): never the Manager's,
# since it ships inside the Manager.
set -euo pipefail
HERE=$(cd "$(dirname "$0")" && pwd)
OUT=$(cd "${1:?usage: build.sh <outdir>}" && pwd)
M=$HERE/../../manager
KS=$HERE/../stub.keystore
AJ=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-30/android.jar}
W=$(mktemp -d)
trap 'rm -rf "$W"' EXIT
test -f "$KS" || keytool -genkeypair -keystore "$KS" -storetype PKCS12 -alias stub -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass nemesis -keypass nemesis -dname 'CN=NEMESIS stub,O=NEMESIS,C=US'
mkdir -p "$W/gen" "$W/c"
aapt package -f -M "$HERE/AndroidManifest.xml" -S "$HERE/res" -I "$AJ" -F "$W/res.apk" -J "$W/gen"
javac -nowarn -source 1.7 -target 1.7 -bootclasspath "$AJ" -cp "$AJ" -d "$W/c" \
    "$HERE/src/com/mobis/market/MarketMainActivity.java"
d8 --min-api 19 --lib "$AJ" --release --output "$W" $(find "$W/c" -name '*.class')
cp "$W/res.apk" "$W/unsigned.apk"
(cd "$W" && zip -q -u unsigned.apk classes.dex)
jarsigner "-J-Djava.security.properties=$M/allow-sha1.security" -sigalg SHA1withRSA -digestalg SHA1 \
    -keystore "$KS" -storepass nemesis -keypass nemesis "$W/unsigned.apk" stub >/dev/null
zipalign -f 4 "$W/unsigned.apk" "$OUT/stub_apk"
openssl pkcs12 -in "$KS" -passin pass:nemesis -nocerts -nodes 2>/dev/null \
    | openssl pkcs8 -topk8 -nocrypt -outform DER -out "$OUT/stub_key"
echo "wrote $OUT/stub_apk $OUT/stub_key"
