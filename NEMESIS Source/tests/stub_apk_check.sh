#!/bin/bash
# Host check for manager/.../StubApk.java: builds a package stub from the template the way the
# Manager does on the unit, then checks that apksigner (min SDK 19) accepts it and aapt reads the
# new package name, label and icon. usage: bash tests/stub_apk_check.sh
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/.." && pwd)
W=$(mktemp -d)
trap 'rm -rf "$W"' EXIT
bash "$ROOT/stubs/market/build.sh" "$W" >/dev/null
mkdir -p "$W/c"
cat >"$W/Check.java" <<'EOF'
package com.nemesis.manager;
public class Check {
    public static void main(String[] a) throws Exception {
        java.nio.file.Path w = java.nio.file.Paths.get(a[0]);
        byte[] png = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(a[1]));
        StubApk.make(new java.io.FileInputStream(w.resolve("stub_apk").toFile()),
                java.nio.file.Files.readAllBytes(w.resolve("stub_key")), a[2], a[3], png,
                new java.io.FileOutputStream(w.resolve("out.apk").toFile()));
    }
}
EOF
javac -nowarn -d "$W/c" "$ROOT/manager/src/com/nemesis/manager/StubApk.java" "$W/Check.java"
PNG="$ROOT/manager/res/drawable/ic_app_default.png"
[ -f "$PNG" ] || PNG=$(ls "$ROOT"/manager/res/drawable*/ic_app_default.png | head -1)
PKG=com.nemesis.tile.x6164622e746370
LABEL='ADB über TCP ✓ a much longer label than the template had'
java -cp "$W/c" com.nemesis.manager.Check "$W" "$PNG" "$PKG" "$LABEL"
apksigner verify --min-sdk-version 19 "$W/out.apk"
B=$(aapt dump badging "$W/out.apk")
grep -q "package: name='$PKG' versionCode='1' versionName='nemesis-stub'" <<<"$B" || { echo "FAIL package: $B"; exit 1; }
grep -qF "application-label:'$LABEL'" <<<"$B" || { echo "FAIL label: $B"; exit 1; }
grep -q "launchable-activity: name='com.mobis.market.MarketMainActivity'" <<<"$B" || { echo "FAIL activity: $B"; exit 1; }
unzip -p "$W/out.apk" res/drawable/ic_launcher.png | cmp -s - "$PNG" || { echo "FAIL icon not replaced"; exit 1; }
# The template itself, installed as the market stub.
apksigner verify --min-sdk-version 19 "$W/stub_apk"
aapt dump badging "$W/stub_apk" | grep -q "package: name='com.mobis.market'" || { echo "FAIL template"; exit 1; }
echo "OK: stub apk signs and renames ($PKG)"
