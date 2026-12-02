#!/system/bin/sh
# EPP's Logging (formerly the HU Logger package). Reads logging= in /data/nemesis/epp/settings once, when it
# starts: off, it stops its own service and exits; the EPP app starts and stops it when the switch changes.
# On: the whole logcat with known-noisy tags cut to warnings, to /data/nemesis/epp/logs/seg-NNNNNN.log
# (8 MiB each, older ones gzipped, 250 MiB kept). Markers (tag NMSMARK) go into that same stream, so they
# sort with the lines around them.
#   logger.sh        the service
#   logger.sh stop   kill the pipes a stopped logger left behind (svcmgr kills only the shell)
export PATH=/data/nemesis/bin:/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin
export LD_LIBRARY_PATH=/vendor/lib:/system/lib
E=/data/nemesis/epp
D=$E/logs

MAXSEG=8388608      # plain segment size before it is gzipped
BUDGET=262144000    # gzipped segments kept; oldest are deleted beyond this

# Unrelated chatter (radio, Micom, themes, split-screen widgets, BT player/PBAP, SPP byte dumps).
DENY="MicomD:W CoNA:W RadioService:W ThemeScheduleService:W RDO_MICOM_CMD_EVENT:W
UserProfileService:W AdvancedLauncher:W SplitScreen:W SplitScreenViewBTAudio:W
SplitScreenViewCompass:W SplitScreenViewEvGTMode:W SplitScreenClimateView:W
SplitScreenViewNatureSound:W SplitScreenManager:W TAppEV3:W SettingsCommon:W
CompassLogRightSideScreen:W BTA_BT_PLAYER_MANAGER:W AvrcpControllerService:W
MobisAvrcpControllerService:W HEVService:W TimePolicyManager:W BCMCanManager:W
PhoneNumberUtils:W SXM65HD:W HKMC_RadioNA:W VoiceMemo:W SearchFilterProvider:W HDBandScan:W
natureSound:W DriveModeDataEV:W BluetoothContactsProvider:W BluetoothPbapManager:W
CallLogProvider:W HDSaturnMain:W HDSaturnMain-JNI:W DATCService:W libMzSds:W BluelightService:W
bt-sdp:W bt-hci:W HfDeviceBTCMSppApi:I BroadcastQueue:W audio_a2dp_hw:W MicomAudioService:W
VehicleSettings:W BCMService:W PgsService:W hostapd:W EPPLOGGER:S"

EVT_TAGS="BTCMStateMachine:I ExSL:I CarPlay_:I TccCarPlay:I AAProjection:D
BlackScreenService:V WifiService:D SystemService:V ClusterService:D PhoneProjection:I
EPPLOGGER:S"
EVT='broadcastConnectionEvent|Enter BTCMConnected|Exit BTCMConnected|onPhoneProjectionStateChanged|startCarPlaySession|onSessionStarted\(\)|nemDisconnect|Dipo disconnected|IAPNListener.disconnected\(\)|setCurrentIapDeviceName|setCarPlayConnected|CarPlaySessionStarted|setGpmStatus|initConnectSession|setGpmBtConnected|RFCOMM Disconnect|setDisconnectReason|ACTION_ACC_STATUS_CHANGED|AccOff Request|screenOff\(\)|screenOn\(\)|requestChangePowerStatus'
PROPS='sys\.hkmc\.navi|sys\.usb\.(state|connected|mode|config)|sys\.boot_completed|sys\.launcher3\.pp|persist\.sys\.iap2|persist\.sys\.hkmc|sys\.micom_ready|EPPLOGGER'
KERN='usb|ipheth|ncm|rndis|mtp|otg|vbus|EPPLOGGER'

# Each pipe has EPPLOGGER in its argv; the grep doing the scan matches itself too, harmlessly.
kill_children() {
    local c p
    for c in /proc/[0-9]*/cmdline; do
        grep -q EPPLOGGER "$c" 2>/dev/null || continue
        p=${c#/proc/}
        kill "${p%/cmdline}" 2>/dev/null
    done
}

if [ "$1" = stop ]; then kill_children; exit 0; fi
if ! grep -q '^logging=1' $E/settings 2>/dev/null; then
    /system/xbin/nemesis service stop enhanced.projection/logger >/dev/null 2>&1 # stays stopped until the next boot
    exit 0
fi

mark() { log -t NMSMARK "$1"; }

# mksh arithmetic on a non-number kills the script, so anything odd becomes 0.
num() {
    case "$1" in ''|*[!0-9]*) print -r -- 0 ;; *) print -r -- "$1" ;; esac
}

fsize() {
    set -- $(ls -l "$1" 2>/dev/null)
    num "$4"
}

alive() { [ -n "$1" ] && [ -d "/proc/$1" ]; }

next_seg() {
    local n
    read n < "$D/seq" 2>/dev/null
    n=$(( $(num "$n") + 1 ))
    print -r -- "$n" > "$D/seq"
    typeset -Z6 n
    SEG="$D/seg-$n.log"
}

start_main() {
    logcat -v threadtime -b main -b system -b events '*:V' $DENY >> "$SEG" 2>/dev/null < /dev/null &
    MAIN=$!
}

start_evt() {
    logcat -v time -s $EVT_TAGS < /dev/null 2>/dev/null |
        grep --line-buffered -E "$EVT|EPPLOGGER" |
        while read -r l; do mark "evt $l"; done &
    EVTP=$!
}

start_prop() {
    watchprops < /dev/null 2>&1 |
        grep --line-buffered -E "$PROPS" |
        while read -r l; do mark "prop $l"; done &
    PROPP=$!
}

start_kern() {
    cat /proc/kmsg 2>/dev/null |
        grep --line-buffered -i -E "$KERN" |
        while read -r l; do log -t NMSKERN "$l"; done &
    KERNP=$!
}

gzip_old() {
    local f
    for f in "$D"/seg-*.log; do
        [ -f "$f" ] || continue
        [ "$f" = "$SEG" ] && continue
        gzip "$f"
    done
}

prune() {
    local f s total=0
    for f in "$D"/seg-*.log.gz; do
        [ -f "$f" ] || continue
        total=$(( total + $(fsize "$f") ))
    done
    for f in "$D"/seg-*.log.gz; do
        [ "$total" -gt "$BUDGET" ] || break
        s=$(fsize "$f")
        rm -f "$f"
        total=$(( total - s ))
    done
}

umask 022 # the EPP app reads the segments as its own uid
mkdir -p "$D"
chmod 0755 /data/nemesis $E "$D" 2>/dev/null
kill_children
next_seg
start_main
start_evt
start_prop
start_kern
mark "logger start seg=${SEG##*/} reason=$(getprop ro.boot.reboot.reason) up=$(cat /proc/uptime)"
(gzip_old; prune) &

last=$(num "$(date +%s)")
i=0
while :; do
    sleep 30
    now=$(num "$(date +%s)")
    if [ "$last" -gt 0 ] && [ "$now" -gt 0 ] && [ $(( now - last )) -gt 120 ]; then
        mark "wake: $(( now - last ))s since last heartbeat (suspend, ACC off or clock change)"
    fi
    last=$now
    alive "$MAIN" || { mark "main logcat died, restarting"; start_main; }
    alive "$EVTP" || { mark "event pipe died, restarting"; start_evt; }
    alive "$PROPP" || { mark "prop pipe died, restarting"; start_prop; }
    alive "$KERNP" || start_kern
    if [ "$(fsize "$SEG")" -gt "$MAXSEG" ]; then
        old=$MAIN
        oldseg=$SEG
        next_seg
        start_main
        sleep 1
        kill "$old" 2>/dev/null
        mark "rotate ${oldseg##*/} -> ${SEG##*/}"
        (gzip "$oldseg"; prune) &
    fi
    i=$(( i + 1 ))
    [ $(( i % 10 )) -eq 0 ] && mark "hb up=$(cat /proc/uptime) seg=${SEG##*/} size=$(fsize "$SEG")"
    sync
done
