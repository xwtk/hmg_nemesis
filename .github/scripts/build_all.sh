#!/usr/bin/env bash
# Builds every NEMESIS release file into $OUT (default dist/), the same way in CI and in a release.
#
# Toolchain (from .github/actions/setup-nemesis): NDK, ANDROID_JAR_MANAGER, ANDROID_JAR_PORTER,
# JAVA_LIBS, and aapt/d8/zipalign on PATH.
#
# Signing: MANAGER_KEYSTORE / MANAGER_ALIAS / MANAGER_PASS and INSTALLER_KEYSTORE / INSTALLER_ALIAS /
# INSTALLER_PASS (store and key password are the same, as in the Makefiles). Without them a throwaway
# key is made and the APKs are only good for tests. REQUIRE_SIGNING=1 refuses to fall back.
#
# USB update package: USB_TEMPLATE, a stock new_system_package_*.tar (or a slim one from
# .github/scripts/slim_usb_template.py). Without it nemesis-usb-update-package.7z is not built.
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
S="$ROOT/NEMESIS Source"
USBP="$ROOT/USB package path"
OTAP="$ROOT/USB OTA troubleShooter path"
OUT=${OUT:-$ROOT/dist}
: "${NDK:?run .github/actions/setup-nemesis first}"
VER=$(python3 "$ROOT/.github/scripts/release_meta.py" version)
mkdir -p "$OUT"

step() { echo "::group::$*"; }
end() { echo "::endgroup::"; }

# keystore <dest> <keystore file or empty> <alias> <pass>
keystore() {
    if [ -n "$2" ]; then
        cp -f "$2" "$1"
    elif [ "${REQUIRE_SIGNING:-0}" = 1 ]; then
        echo "::error::no release keystore for $1 (REQUIRE_SIGNING=1)"
        exit 1
    else
        rm -f "$1"
        keytool -genkeypair -keystore "$1" -alias "$3" -keyalg RSA -keysize 2048 -validity 10000 \
            -storepass "$4" -keypass "$4" -dname 'CN=NEMESIS CI test key,O=NEMESIS,C=US' > /dev/null 2>&1
    fi
}

M_ALIAS=${MANAGER_ALIAS:-nemesis}
M_PASS=${MANAGER_PASS:-nemesis}
I_ALIAS=${INSTALLER_ALIAS:-$M_ALIAS}
I_PASS=${INSTALLER_PASS:-$M_PASS}
I_KS=${INSTALLER_KEYSTORE:-${MANAGER_KEYSTORE:-}}

step "native $VER"
make -C "$S" native NDK="$NDK"
bash "$ROOT/.github/scripts/check_elf.sh" "$S/native/nemesis"
end

step porter
ANDROID_JAR="$ANDROID_JAR_PORTER" make -C "$S" porter
test -s "$S/out/porter.jar"
end

step "Manager APK"
keystore "$S/manager/nemesis.keystore" "${MANAGER_KEYSTORE:-}" "$M_ALIAS" "$M_PASS"
make -C "$S/manager" ANDROID_JAR="$ANDROID_JAR_MANAGER" ALIAS="$M_ALIAS" PASS="$M_PASS"
end

step "Installer APK"
keystore "$USBP/installer/nemesis.keystore" "$I_KS" "$I_ALIAS" "$I_PASS"
make -C "$USBP/installer" ANDROID_JAR="$ANDROID_JAR_MANAGER" ALIAS="$I_ALIAS" PASS="$I_PASS"
end

step "core packages (usb-handler, adb-tcp, examples)"
make -C "$S" packages examples NDK="$NDK"
end

step "core update zip"
# --no-qb-hook as in 04-Install-and-Uninstall.md: 1.16 and 1.16.1 fail an update that rewrites the hook.
python3 "$S/tools/make_update_zip.py" -o "$OUT/nemesis-update-$VER.zip" --no-qb-hook
end

step "DSP OTA troubleshooter"
mkdir -p "$OTAP/out"
(cd "$OTAP" && python3 make_troubleshooter_tar.py)
sh "$OTAP/verify_tars.sh"
cp -f "$OTAP/out/ota_package.tar" "$OUT/ota_package.tar"
end

if [ -n "${USB_TEMPLATE:-}" ]; then
    step "USB update package"
    STICK=$(mktemp -d)
    python3 "$USBP/make_nemesis_installer.py" --template "$USB_TEMPLATE" --out "$STICK"
    n=$(find "$STICK" -name 'new_system_package_*.tar' | wc -l)
    [ "$n" -gt 0 ] || { echo "::error::no tars written"; exit 1; }
    rm -f "$OUT/nemesis-usb-update-package.7z"
    (cd "$STICK" && 7z a -t7z -mx=9 "$OUT/nemesis-usb-update-package.7z" . > /dev/null)
    rm -rf "$STICK"
    end
else
    echo "::notice::USB_TEMPLATE not set: nemesis-usb-update-package.7z not built"
fi

step checksums
(cd "$OUT" && rm -f sha256sums.txt && sha256sum -- * > sha256sums.txt && cat sha256sums.txt)
end
