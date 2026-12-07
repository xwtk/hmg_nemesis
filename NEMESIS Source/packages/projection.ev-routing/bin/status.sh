#!/system/bin/sh
# EV Routing's rows in the EPP app's Status tab: "<ok|warn|bad|off> <Label>|<value>"
# native <library> <kind> <label>: whether the library in place has the patch (bin/livepatch check)
native() {
    /data/nemesis/apps/projection.ev-routing/bin/livepatch check /system/lib/$1 $2 >/dev/null 2>&1
    case $? in
    10) case $(cat /data/nemesis/epp/state/egmp-carplay-ev-routing 2>/dev/null) in
        loaded*) echo "ok $3|In and active." ;;
        *) echo "off $3|In, inactive while the feature is off." ;;
        esac ;;
    0) echo "warn $3|Not in yet. Restart the head unit." ;;
    *) echo "warn $3|The library changed since. Reinstall the add-on." ;;
    esac
}
native libiap2session.so session "Serializer Patch"
native libiap2client.so client "File Transfer Patch"
native libautoreceiver_infobank.so aa "Android Auto Patch"
[ -f /system/lib/libcarplayev.so ] && echo "ok EV Library|In." || echo "warn EV Library|Not in yet. Restart the head unit."
exit 0
