#!/system/bin/sh
# Wireless CarPlay and Android Auto through the hotspot. Some builds' stock firewall (init service
# iptrules) takes their ports only on the wired link: Ioniq 6 USA, Elantra N 260903 (#126). NEM_WPP,
# first in INPUT, accepts them on wlan0 from the hotspot's own addresses; checked every 10 s, because
# the stock firewall and Wi-Fi restarts take it out again. On cars that never blocked them it changes nothing.
# The first check waits until Android is up: see booted().
# It also keeps Settings.Global wifi_ap_on at 1: the Hyundai US image's WifiService (Sonata, Elantra,
# Ioniq 6...) brings the projection AP up at boot only when that is 1 and the car's own Wi-Fi client is off,
# and a car without stock wireless never sets it. EV6 and Ioniq 5 start the AP regardless (it only logs it).
# A shutdown through Android saves it as 0 again, so when it was 0 at boot the AP is started now, through
# bin/nemap.jar (native/NemAp.java), not only from the next boot (#143).
# On images whose framework broadcasts the hotspot's network for the projection AP (no ConnectivitySSID in
# services.odex: Sonata, Elantra, K5...), the projection network the phone is told is kept equal to the
# hotspot's, checked whenever the AP configuration file changes (#143).
# While Wireless ADB is on, the chain also accepts TCP 5555 on wlan0 from anywhere (a car on a home network
# as a Wi-Fi client); the stock firewall drops it otherwise (#137).
#   fw.sh        keep (the service)
#   fw.sh down   take everything out (preuninstall)
#   fw.sh once   one check, then exit
C=NEM_WPP
ADB_PORT=5555
D=${0%/*}/..
# EWF_ROOT is only set by tests/ewf_fw_test.sh
SVC=$EWF_ROOT/system/framework/services.odex
CONF=$EWF_ROOT/data/misc/wifi/softap.conf
SPLIT=0
[ -f "$SVC" ] && ! grep -q ConnectivitySSID "$SVC" 2>/dev/null && SPLIT=1
TCP4="5000:5001 5020 5353 6000:6003 6011 6020 6030 7000 40515"
UDP4="5000:5001 5020 5353 6000:6003 6011 6020 6030 7000"
ALL6="5000:5001 5020 5353 6000:6003 6011 6020 6030 6031 7000"
# rules each chain should hold (replies, one per port each way, and ICMPv6); up() leaves out any the unit refuses
N4=1
N6=2
for _p in $TCP4 $UDP4; do N4=$((N4 + 2)); done
for _p in $ALL6 $ALL6; do N6=$((N6 + 2)); done
nl='
'
# v args. "Try again": another iptables wrote the table at the same moment (netd, at boot), and this change isn't in.
# Done again, up to 6 times; 4 when it stays busy (iptables exits 4 for it, the unit's ip6tables 1)
ipt() {
    local cmd=iptables try=1 err rc
    [ "$1" = 6 ] && cmd=ip6tables
    shift
    [ "$1" = -S ] && { $cmd "$@"; return; }
    while :; do
        err=$($cmd "$@" 2>&1)
        rc=$?
        case $err in *"Try again"*) rc=4 ;; esac
        [ $rc = 4 ] && [ $try -lt 6 ] || break
        try=$((try + 1))
    done
    [ -z "$err" ] || print -r -- "$err" >&2
    return $rc
}
say() { print -r -- "$(date '+%m-%d %H:%M:%S') $*"; }
nemap() { CLASSPATH=$D/bin/nemap.jar app_process /system/bin NemAp "$@"; }

tcp_on() { # Wireless ADB is on: the same rule as NEMESIS host.c tcp_adb_is_on()
    local p
    case $(getprop persist.service.adb.tcp.enable) in
        1) return 0 ;;
        0) return 1 ;;
    esac
    p=$(getprop service.adb.tcp.port)
    case $p in ''|*[!0-9]*) return 1 ;; esac
    [ "$p" -gt 0 ]
}

down() { # v
    ipt $1 -S $C >/dev/null 2>&1 || return 0
    for _ in 1 2 3 4 5 6 7 8; do ipt $1 -D INPUT -j $C 2>/dev/null || break; done
    ipt $1 -F $C
    ipt $1 -X $C
}

add() { # one rule for up(): n counts those in, late those iptables was too busy for
    ipt $v -A $C -i wlan0 -s $net "$@" -j ACCEPT
    case $? in
        0) n=$((n + 1)) ;;
        4) late=$((late + 1)) ;;
    esac
}

up() { # v: fill the chain, then jump to it first; N<v> = the rules in, and the LATE ones the next check is to put in
    local v=$1 net=192.168.0.0/24 n=0 late=0 pr p ports
    [ $v = 6 ] && net=fe80::/10
    ipt $v -N $C 2>/dev/null
    ipt $v -F $C
    # replies to the car's own connections: the iPhone's RST from 60542 to an ephemeral port, dropped,
    # stalls CarPlay 20-40 s (#129); the stock firewall has the same rule on the wired link
    add -m state --state ESTABLISHED,RELATED
    for pr in tcp udp; do
        ports=$ALL6
        [ $v = 4 ] && { ports=$UDP4; [ $pr = tcp ] && ports=$TCP4; }
        for p in $ports; do
            # either way: the phone's end of a session can be the listening one
            add -p $pr --dport $p
            add -p $pr --sport $p
        done
    done
    [ $v = 6 ] && add -p icmpv6
    [ $v = 4 ] && [ $ADB = 1 ] && ipt 4 -A $C -i wlan0 -p tcp --dport $ADB_PORT -j ACCEPT # not in N4: ok() counts it apart
    ipt $v -I INPUT 1 -j $C
    LATE=$late
    eval N$v=$((n + late))
}

ok() { # v: our jump is INPUT's first rule, the chain holds every rule, and the ADB rule only while ADB is on
    local out l first= have=0 adb=0 want=0 n o=$IFS
    eval n=\$N$1
    [ $1 = 4 ] && want=$ADB
    out=$(ipt $1 -S INPUT 2>/dev/null) || return 1
    IFS=$nl
    for l in $out; do case $l in "-A "*) first=$l; break ;; esac; done
    out=$(ipt $1 -S $C 2>/dev/null) || { IFS=$o; return 1; }
    for l in $out; do
        case $l in
            "-A $C -i wlan0 -p tcp"*"--dport $ADB_PORT -j ACCEPT") adb=$((adb + 1)) ;;
            "-A "*) have=$((have + 1)) ;;
        esac
    done
    IFS=$o
    [ "$first" = "-A INPUT -j $C" ] && [ $have -gt 0 ] && [ $have = $n ] && [ $adb = $want ]
}

apon() { # once per boot, once Android answers; takes effect at the next boot
    local v
    [ -n "$APON" ] && return
    v=$(settings get global wifi_ap_on 2>/dev/null) || return
    case $v in
        1) APON=1 ;;
        0|null)
            settings put global wifi_ap_on 1 >/dev/null 2>&1 && APON=1 && say "wifi_ap_on 1: the projection AP comes up at boot"
            # 0 at boot: WifiService has already read it and left the AP off this time
            [ -n "$APON" ] && apsync && v=$(nemap up) && [ -n "$v" ] && say "$v"
            ;;
    esac
}

apsync() { # the projection network the phone is told = the hotspot's, where that is what goes on the air
    local m r
    [ $SPLIT = 1 ] || return 0
    m=$(md5 "$CONF" 2>/dev/null) || return 0
    [ "$m" = "$SYNCED" ] && return 0
    r=$(nemap sync) || return 1
    [ -n "$r" ] && say "$r"
    SYNCED=$(md5 "$CONF" 2>/dev/null) # a write still on its way gives one more (empty) sync next time
    return 0
}

# 4.4's iptables takes no lock: while netd sets up its chains at boot, a write of ours can cost it a rule, which it never
# puts back. So nothing is written until Android is up, plus 5 s for NEMESIS's modem rules, which go in right then.
# Asked until it is, not after: NEMESIS clears the property for a moment around every pm install
booted() {
    [ -n "$BOOTED" ] && return
    [ "$(getprop sys.boot_completed)" = 1 ] || return
    sleep 5
    BOOTED=1
}

keep() {
    local v
    case $(getprop init.svc.iptrules) in running|restarting) return ;; esac # the stock firewall is loading
    ADB=0
    tcp_on && ADB=1
    for v in 4 6; do
        ipt $v -S INPUT >/dev/null 2>&1 || continue # no IPv6 firewall on this unit
        ok $v && continue
        down $v
        up $v
        [ $LATE = 0 ] || { say "IPv$v: iptables busy, $LATE hotspot rules left for the next check"; continue; }
        if [ $v = 4 ] && [ $ADB = 1 ]; then say "IPv4: $N4 hotspot rules in, Wireless ADB open on wlan0"; else eval say "IPv$v: \$N$v hotspot rules in"; fi
    done
}

if [ "$1" = down ]; then down 4; down 6; exit 0; fi
if [ "$1" = once ]; then apon; [ -n "$APON" ] && apsync; keep; exit 0; fi
while :; do
    apon
    [ -n "$APON" ] && apsync
    booted && keep
    sleep 10
done
