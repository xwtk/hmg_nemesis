#!/system/bin/sh
# EV Routing's rows in the EPP app's Status tab: "<ok|warn|bad|off> <Label>|<value>"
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
native libiap2session.so "Serializer Patch" egmp-carplay-ev-routing
native libiap2client.so "File Transfer Patch" egmp-carplay-ev-routing
[ -f /system/lib/libcarplayev.so ] && echo "ok EV Library|In." || echo "warn EV Library|Not in yet. Restart the head unit."
exit 0
