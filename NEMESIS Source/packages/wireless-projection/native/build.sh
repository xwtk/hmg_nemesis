#!/bin/bash
# Host only: builds bin/nemap.jar (classes.dex for Dalvik, API 19) from native/NemAp.java. Needs a JDK and d8.
set -euo pipefail
D=$(cd "$(dirname "$0")/.." && pwd)
W=$(mktemp -d)
trap 'rm -rf "$W"' EXIT
javac --release 8 -nowarn -Xlint:-options -d "$W" "$D/native/NemAp.java"
d8 --release --min-api 19 --output "$W/nemap.jar" "$W"/*.class
cp "$W/nemap.jar" "$D/bin/nemap.jar"
echo "wrote $D/bin/nemap.jar"
