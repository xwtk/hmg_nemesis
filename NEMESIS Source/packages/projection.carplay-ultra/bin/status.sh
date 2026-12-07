#!/system/bin/sh
# CarPlay Ultra's rows in the EPP app's Status tab: "<ok|warn|bad|off> <Label>|<value>"
# native <library> <kind> <label>: whether the library in place has the patch (bin/livepatch check)
native() {
    /data/nemesis/apps/projection.carplay-ultra/bin/livepatch check /system/lib/$1 $2 >/dev/null 2>&1
    case $? in
    10) case $(cat /data/nemesis/epp/state/cp-climate 2>/dev/null) in
        loaded*) echo "ok $3|In and active." ;;
        *) echo "off $3|In, inactive while the feature is off." ;;
        esac ;;
    0) echo "warn $3|Not in yet. Restart the head unit." ;;
    *) echo "warn $3|The library changed since. Reinstall the add-on." ;;
    esac
}
native libCarPlayCore.so ultra "Native Patch"
s=$(cat /data/nemesis/epp/state/cp-climate 2>/dev/null)
r=$(iptables -S NEM_CPU 2>/dev/null | grep -c ACCEPT)
j=$(iptables -S INPUT 2>/dev/null | grep -c NEM_CPU)
if [ "${r:-0}" -ge 2 ] && [ "${j:-0}" -gt 0 ]; then
    echo "ok Hotspot Ports|Open (7130-7132, 7134-7135)."
else
    case $s in loaded*) echo "warn Hotspot Ports|Closed. They open within 10 seconds." ;; *) echo "off Hotspot Ports|Closed." ;; esac
fi
exit 0
