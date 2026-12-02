#!/system/bin/sh
# CarPlay Ultra's rows in the EPP app's Status tab: "<ok|warn|bad|off> <Label>|<value>"
# native <library> <label> <state file>: one row for a library bin/lp-recipe patched at install
native() {
    local kind a b cur s
    read -r kind a b < /data/local/epp/native/$1 2>/dev/null
    set -- "$1" "$2" "$3" $(md5 /system/lib/$1 2>/dev/null)
    cur=$4
    s=$(cat /data/local/epp/state/$3 2>/dev/null)
    case $kind in
    patched)
        if [ "$cur" = "$a" ]; then
            case $s in loaded*) echo "ok $2|In and active." ;; *) echo "off $2|In, inactive while the mod is off." ;; esac
        elif [ "$cur" = "$b" ]; then
            echo "warn $2|Not in yet. Restart the head unit."
        else
            echo "warn $2|The library changed since. Reinstall the add-on."
        fi ;;
    skipped)
        echo "off $2|Not made for this firmware." ;;
    *)
        echo "warn $2|Unknown. Reinstall the add-on." ;;
    esac
}
native libCarPlayCore.so "Native Patch" cp-climate
s=$(cat /data/local/epp/state/cp-climate 2>/dev/null)
r=$(iptables -S NEM_CPU 2>/dev/null | grep -c ACCEPT)
j=$(iptables -S INPUT 2>/dev/null | grep -c NEM_CPU)
if [ "${r:-0}" -ge 2 ] && [ "${j:-0}" -gt 0 ]; then
    echo "ok Hotspot Ports|Open (7130-7132, 7134-7135)."
else
    case $s in loaded*) echo "warn Hotspot Ports|Closed. They open within 10 seconds." ;; *) echo "off Hotspot Ports|Closed." ;; esac
fi
exit 0
