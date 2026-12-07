#!/system/bin/sh
# CarPlay Ultra's vehicle state streams (cp-climate: TCP 7130-7132, 7134-7135), from the hotspot only,
# while DiPO has the mod loaded (state/cp-climate). NEM_CPU sits in INPUT next to wireless.projection's
# NEM_WPP (which keeps itself first: this jump only has to be there). Checked every 10 s, as the stock firewall and Wi-Fi
# restarts take rules out.
#   fw.sh        keep (the service); with carplay_ultra off (read once, at start) it stops itself
#   fw.sh down   take everything out (preuninstall)
C=NEM_CPU
PORTS="7130:7132 7134:7135"
S=/data/nemesis/epp/state/cp-climate
nl='
'
ipt() { if [ "$1" = 6 ]; then shift; ip6tables "$@"; else shift; iptables "$@"; fi; }
want() { grep -q '^loaded' "$S" 2>/dev/null; }

down() { # v
    ipt $1 -S $C >/dev/null 2>&1 || return 0
    for _ in 1 2 3 4 5 6 7 8; do ipt $1 -D INPUT -j $C 2>/dev/null || break; done
    ipt $1 -F $C
    ipt $1 -X $C
}

up() { # v
    local v=$1 net=192.168.0.0/24 p
    [ $v = 6 ] && net=fe80::/10
    ipt $v -N $C 2>/dev/null
    ipt $v -F $C
    for p in $PORTS; do ipt $v -A $C -i wlan0 -s $net -p tcp --dport $p -j ACCEPT; done
    ipt $v -I INPUT 1 -j $C
}

ok() { # v: our jump is in INPUT and the chain holds both rules
    local out l jump= have=0 o=$IFS
    out=$(ipt $1 -S INPUT 2>/dev/null) || return 1
    IFS=$nl
    for l in $out; do [ "$l" = "-A INPUT -j $C" ] && jump=1; done
    out=$(ipt $1 -S $C 2>/dev/null) || { IFS=$o; return 1; }
    for l in $out; do case $l in "-A "*) have=$((have + 1)) ;; esac; done
    IFS=$o
    [ -n "$jump" ] && [ $have = 2 ]
}

keep() {
    local v
    case $(getprop init.svc.iptrules) in running|restarting) return ;; esac
    for v in 4 6; do
        ipt $v -S INPUT >/dev/null 2>&1 || continue
        if want; then
            ok $v && continue
            down $v
            up $v
        else
            down $v
        fi
    done
}

if [ "$1" = down ]; then down 4; down 6; exit 0; fi
if ! grep -q '^carplay_ultra=1' /data/nemesis/epp/settings 2>/dev/null; then
    down 4; down 6
    /system/xbin/nemesis service stop projection.carplay-ultra/fw >/dev/null 2>&1 # stays stopped until the next boot
    exit 0
fi
while :; do
    keep
    sleep 10
done
