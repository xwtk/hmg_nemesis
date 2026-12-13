#!/system/bin/sh
# dm-stealth.sh - keep the OMA-DM/OTA client answering with stock data while
# making FUMO/SCOMO download+install a no-op.  The telematics service is not
# touched.
#
# Generate the artifacts first on a PC:
#   python incognito/make_stealth.py --tree /path/to/unit/tree
# then push the whole incognito/ folder (including artifacts/) to the unit.
#
# Run as root.  `off` restores the .orig backups.  A signed full update will
# replace the odex/libs; run `on` again from ota-finish.sh.
#
# Usage:
#   dm-stealth.sh on       apply the stealth patch
#   dm-stealth.sh off      restore the original files
#   dm-stealth.sh status   report patched/original per target
#   dm-stealth.sh props    print the properties a DM query reports
#   dm-stealth.sh purge    clear OTA history prefs and VCRM spools

PKG=com.hkmc.system.app.OTAClient
ODEX=/system/app/HKMC_DMClient_OTA.odex
PREFS=/data/data/com.hkmc.system.app.OTAClient/shared_prefs/otapreference_name.xml
VCRM_DROPBOX=/data/system/dropbox/vcrm_log
VCRM_LOG=/storage/log/vcrm_log
BASE=${0%/*}
[ "$BASE" = "$0" ] && BASE=.
ART="$BASE/artifacts"

ODEX_ORIG=840fcd1202fa0c85ace11ddecc799098
ODEX_PATCH=345b547730bdf6bb68beaa839bf1ba65
COMO_ORIG=09074bde6c79d4b789b5cbb4a9ea2890
COMO_PATCH=e76a00b436e2d3ffee4bc991138e3a58
FUMO_ORIG=1229bbe8d5dc6e18e9e292d10e28b6b2
FUMO_PATCH=a4cf77e2405980b9130048a6d3f4730f

usage() {
    echo "usage: $0 {on|off|status|props|purge}"
    exit 2
}

md5_has() {
    case "$(md5 "$1" 2>/dev/null)" in
        *"$2"*) return 0 ;;
        *) return 1 ;;
    esac
}

install_one() {
    src=$1; dst=$2; orig=$3; patch=$4
    [ -f "$dst" ] || return 0
    if md5_has "$dst" "$patch"; then
        echo "already patched: $dst"
        return 0
    fi
    if ! md5_has "$dst" "$orig"; then
        echo "skip (unknown version): $dst"
        return 1
    fi
    [ -f "$dst.orig" ] || cp "$dst" "$dst.orig" || {
        echo "backup failed: $dst" >&2
        return 1
    }
    cp "$src" "$dst" || {
        echo "write failed: $dst" >&2
        return 1
    }
    chmod 644 "$dst" 2>/dev/null
    echo "patched: $dst"
}

restore_one() {
    dst=$1
    if [ -f "$dst.orig" ]; then
        cp "$dst.orig" "$dst" && rm -f "$dst.orig" && chmod 644 "$dst" 2>/dev/null
        echo "restored: $dst"
    fi
}

check_one() {
    dst=$1; orig=$2; patch=$3
    if [ ! -f "$dst" ]; then
        echo "missing:  $dst"
    elif md5_has "$dst" "$patch"; then
        echo "patched:  $dst"
    elif md5_has "$dst" "$orig"; then
        echo "original: $dst"
    else
        echo "unknown:  $dst"
    fi
}

patch_all() {
    [ -d "$ART" ] || {
        echo "missing $ART; run make_stealth.py --tree ... and push artifacts/" >&2
        exit 1
    }
    mount -o rw,remount /system 2>/dev/null || mount -o remount,rw /system 2>/dev/null
    install_one "$ART/HKMC_DMClient_OTA.odex" "$ODEX" "$ODEX_ORIG" "$ODEX_PATCH"

    for d in /system/lib \
             /data/data/com.hkmc.system.app.OTAClient/lib \
             /data/app-lib/com.hkmc.system.app.OTAClient-* \
             /data/app/com.hkmc.system.app.OTAClient-*/lib/arm; do
        [ -d "$d" ] || continue
        install_one "$ART/libvdmscomo.so" "$d/libvdmscomo.so" "$COMO_ORIG" "$COMO_PATCH"
        install_one "$ART/libvdmfumo.so" "$d/libvdmfumo.so" "$FUMO_ORIG" "$FUMO_PATCH"
    done
}

restore_all() {
    mount -o rw,remount /system 2>/dev/null || mount -o remount,rw /system 2>/dev/null
    restore_one "$ODEX"
    for d in /system/lib \
             /data/data/com.hkmc.system.app.OTAClient/lib \
             /data/app-lib/com.hkmc.system.app.OTAClient-* \
             /data/app/com.hkmc.system.app.OTAClient-*/lib/arm; do
        [ -d "$d" ] || continue
        restore_one "$d/libvdmscomo.so"
        restore_one "$d/libvdmfumo.so"
    done
}

case "$1" in
    on)
        # Stop first: copying over a live odex/.so lets the process map a
        # half-written file (SIGBUS).
        am force-stop "$PKG" >/dev/null 2>&1
        patch_all
        sync
        echo "stealth on: DM query stays; FUMO/SCOMO download/install is a no-op"
        ;;
    off)
        am force-stop "$PKG" >/dev/null 2>&1
        restore_all
        sync
        echo "stealth off: original files restored"
        ;;
    status)
        check_one "$ODEX" "$ODEX_ORIG" "$ODEX_PATCH"
        for d in /system/lib \
                 /data/data/com.hkmc.system.app.OTAClient/lib \
                 /data/app-lib/com.hkmc.system.app.OTAClient-* \
                 /data/app/com.hkmc.system.app.OTAClient-*/lib/arm; do
            [ -d "$d" ] || continue
            check_one "$d/libvdmscomo.so" "$COMO_ORIG" "$COMO_PATCH"
            check_one "$d/libvdmfumo.so" "$FUMO_ORIG" "$FUMO_PATCH"
        done
        ;;
    props)
        echo "SwV sources:"
        getprop ro.build.product
        getprop ro.build.product2
        getprop ro.build.date.releaze
        getprop ro.product.locale.region
        getprop ro.product.sop_year
        echo "part number:"
        getprop sys.product.partnumber
        echo "update history prefs:"
        if [ -e "$PREFS" ]; then
            echo "  present: $PREFS"
        else
            echo "  absent: $PREFS"
        fi
        ;;
    purge)
        rm -f "$PREFS"
        rm -rf "$VCRM_DROPBOX" "$VCRM_LOG"
        sync
        echo "cleared OTA prefs and VCRM spools"
        ;;
    *)
        usage
        ;;
esac
