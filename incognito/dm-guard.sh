#!/system/bin/sh
# dm-guard.sh - stop the head unit's OMA-DM/OTA client without touching
# the telematics service (SOS, Kia Connect, remote start stay up).
#
# The DM client is com.hkmc.system.app.OTAClient. It owns the Red Bend VDM
# engine, the DM tree, FUMO and SCOMO. Disabling the package prevents:
#   - the server's DevInfo/DevDetail/SCOMO query from being answered
#   - a pushed FUMO/SCM package from being installed
# while com.hkmc.telematics.service keeps running.
#
# Run as root on the unit. Re-enable before dealer service so OTA works.
#
# Usage:
#   dm-guard.sh on        disable the DM/OTA client (default)
#   dm-guard.sh off       re-enable it
#   dm-guard.sh status    show whether it is disabled
#   dm-guard.sh props     print the properties a DM query would report
#   dm-guard.sh purge     clear OTA history prefs and VCRM log spools
#
# `purge` is destructive to OTA history and VCRM logs, not to telematics
# settings. Run `on` first so the app cannot rewrite its prefs.
#
# Residual risk: VCRM log/diagnostic requests are handled by the telematics
# service, not by this package. This guard stops the DM inventory and the
# FUMO/SCM package path; it does not stop a VCRM log upload. Keep NEMESIS
# services from crashing and clear /data/system/dropbox/vcrm_log and
# /storage/log/vcrm_log if you need that channel covered too.
#
# NEMESIS can call `dm-guard.sh on` after install and from ota-finish.sh so a
# signed stock update does not silently re-enable the client.

PKG=com.hkmc.system.app.OTAClient
PREFS=/data/data/com.hkmc.system.app.OTAClient/shared_prefs/otapreference_name.xml
VCRM_DROPBOX=/data/system/dropbox/vcrm_log
VCRM_LOG=/storage/log/vcrm_log

usage() {
    echo "usage: $0 {on|off|status|props|purge}"
    exit 2
}

is_disabled() {
    case "$(pm list packages -d 2>/dev/null)" in
        *"$PKG"*) return 0 ;;
        *) return 1 ;;
    esac
}

case "$1" in
    on)
        pm disable "$PKG" >/dev/null 2>&1
        am force-stop "$PKG" >/dev/null 2>&1
        if is_disabled; then
            echo "dm-guard: $PKG disabled; telematics untouched"
        else
            echo "dm-guard: could not disable $PKG" >&2
            exit 1
        fi
        ;;
    off)
        pm enable "$PKG" >/dev/null 2>&1
        if is_disabled; then
            echo "dm-guard: could not enable $PKG" >&2
            exit 1
        fi
        echo "dm-guard: $PKG enabled"
        ;;
    status)
        if is_disabled; then
            echo "dm-guard: $PKG disabled"
        else
            echo "dm-guard: $PKG enabled"
        fi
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
        if ! is_disabled; then
            echo "dm-guard: disable the client first: $0 on" >&2
            exit 1
        fi
        rm -f "$PREFS"
        rm -rf "$VCRM_DROPBOX" "$VCRM_LOG"
        echo "dm-guard: cleared OTA prefs and VCRM spools"
        ;;
    *)
        usage
        ;;
esac
