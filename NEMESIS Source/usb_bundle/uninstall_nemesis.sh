#!/system/bin/sh
# Remove NEMESIS. Prefer the CLI wipe path.
export PATH=/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin
export LD_LIBRARY_PATH=/vendor/lib:/system/lib

# wipe reboots by itself once everything is removed. Any other exit code
# means a package uninstall failed (3) or core files stayed (1): no reboot.
if [ -x /system/xbin/nemesis ]; then
    /system/xbin/nemesis wipe --confirm
    exit $?
fi

QB_RUNTIME=/system/etc/qb_runtime.sh
NEMESIS_QB_MARKER="NEMESIS_QB_HOOK"
INSTALL_RECOVERY=/system/etc/install-recovery.sh

mount -o remount,rw /system 2>/dev/null || mount -o rw,remount / 2>/dev/null || true
# LivePatch wrapper: put the real zygote binary back, or the framework would not start.
# toolbox mv takes no options: a -f flag fails and moves nothing
if [ -f /system/bin/app_process.real ]; then
    mv /system/bin/app_process.real /system/bin/app_process
fi
rm -f "$INSTALL_RECOVERY" /system/xbin/nemesis /system/app/NEMESIS.apk
if [ -f "$QB_RUNTIME" ] && grep -q "$NEMESIS_QB_MARKER" "$QB_RUNTIME" 2>/dev/null; then
    _tmp="${QB_RUNTIME}.nemesis_rm"
    _skip=0
    _depth=0
    _bad=0
    : >"$_tmp"
    # IFS= and print -r: the factory lines keep their spaces and backslashes
    while IFS= read -r _line || [ -n "$_line" ]; do
        case "$_line" in
            *"$NEMESIS_QB_MARKER"*) _skip=1; _depth=0; continue ;;
        esac
        if [ "$_skip" -eq 1 ]; then
            _t="$_line"
            while [ "$_t" != "${_t# }" ] || [ "$_t" != "${_t#	}" ]; do
                _t="${_t# }"
                _t="${_t#	}"
            done
            case "$_t" in
                if|if[\ \	]*) _depth=$((_depth + 1)) ;;
            esac
            case "$_t" in
                fi|fi[\ \	\;\#]*)
                    _depth=$((_depth - 1))
                    if [ "$_depth" -le 0 ]; then _skip=0; fi
                    ;;
            esac
            continue
        fi
        print -r -- "$_line" >>"$_tmp" || _bad=1
    done <"$QB_RUNTIME"
    # A copy cut short (full disk) stays out: the hook alone does nothing once nemesis is gone.
    if [ "$_bad" -eq 0 ] && chmod 644 "$_tmp"; then
        sync
        mv "$_tmp" "$QB_RUNTIME"
    fi
    rm -f "$_tmp"
fi
# Package files, logs and LivePatch outputs live on oem_data (1.17.4+), mounted under /data/nemesis.
umount /data/nemesis/storage 2>/dev/null
rm -rf /data/nemesis /data/local/tmp/nemesis /oem_data/nemesis /oem_data/nemesis.bad-*
reboot
