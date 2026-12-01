#!/system/bin/sh
# Wireless ADB through the stock firewall. With Wireless ADB on, adbd listens on 5555, but the stock
# firewall (init service iptrules) drops everything inbound on wlan0, so `adb connect` times out
# (Ioniq 6 USA 260903). NEM_ADB, ahead of the stock rules in INPUT, accepts TCP 5555 on wlan0 while
# Wireless ADB is on, and comes out when it is turned off; checked every 10 s, because the stock
# firewall and Wi-Fi restarts take it out again. "On" is what `nemesis adb status` reports: the
# Manager's toggle (persist.service.adb.tcp.enable), else service.adb.tcp.port > 0.
# Other NEMESIS chains (NEM_WPP from wireless.projection) may sit in front of NEM_ADB; only stock rules
# count as being ahead of it, so the two services do not keep moving each other.
#   keep.sh        keep (the service)
#   keep.sh down   take the chain out (preuninstall)
#   keep.sh once   one check, then exit
C=NEM_ADB
PORT=5555
nl='
'
say() { print -r -- "$(date '+%m-%d %H:%M:%S') $*"; }

down() {
    iptables -S $C >/dev/null 2>&1 || return 1
    for _ in 1 2 3 4 5 6 7 8; do iptables -D INPUT -j $C 2>/dev/null || break; done
    iptables -F $C
    iptables -X $C
}

up() { # the jump goes in after any NEM_* jumps already at the top, so fw.sh still finds itself first
    local out l pos=1 o=$IFS
    iptables -N $C 2>/dev/null
    iptables -F $C
    iptables -A $C -i wlan0 -p tcp --dport $PORT -j ACCEPT || return 1
    out=$(iptables -S INPUT 2>/dev/null)
    IFS=$nl
    for l in $out; do
        case $l in
            "-A INPUT -j NEM_"*) pos=$((pos + 1)) ;;
            "-A "*) break ;;
        esac
    done
    IFS=$o
    iptables -I INPUT $pos -j $C
}

ok() { # our jump comes before every stock rule, exactly once, and the chain holds its one rule
    local out l seen=0 have=0 o=$IFS
    out=$(iptables -S INPUT 2>/dev/null) || return 1
    IFS=$nl
    for l in $out; do
        case $l in
            "-A INPUT -j $C") seen=$((seen + 1)) ;;
            "-A INPUT -j NEM_"*) ;;
            "-A "*) [ $seen = 0 ] && { IFS=$o; return 1; } ;;
        esac
    done
    out=$(iptables -S $C 2>/dev/null) || { IFS=$o; return 1; }
    for l in $out; do case $l in "-A "*) have=$((have + 1)) ;; esac; done
    IFS=$o
    [ $seen = 1 ] && [ $have = 1 ]
}

tcp_on() { # same rule as host.c tcp_adb_is_on()
    local p
    case $(getprop persist.service.adb.tcp.enable) in
        1) return 0 ;;
        0) return 1 ;;
    esac
    p=$(getprop service.adb.tcp.port)
    case $p in ''|*[!0-9]*) return 1 ;; esac
    [ "$p" -gt 0 ]
}

keep() {
    case $(getprop init.svc.iptrules) in running|restarting) return ;; esac # the stock firewall is loading
    if tcp_on; then
        ok && return
        down
        up && say "Wireless ADB on: TCP $PORT open on wlan0"
    else
        down && say "Wireless ADB off: TCP $PORT closed"
    fi
}

if [ "$1" = down ]; then down; exit 0; fi
if [ "$1" = once ]; then keep; exit 0; fi
while :; do
    keep
    sleep 10
done
