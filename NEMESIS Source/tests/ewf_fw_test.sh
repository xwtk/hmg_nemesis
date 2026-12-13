#!/bin/bash
# Host only (bash stands in for mksh unless EWF_SH=mksh; no guest run): wireless.projection's svc/fw.sh against a fake
# iptables. The chain goes in first with every rule, survives a stock reload, and comes out on down.
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/.." && pwd)
FW=$ROOT/packages/wireless-projection/svc/fw.sh
SH=${EWF_SH:-bash} # EWF_SH=mksh runs fw.sh in the unit's shell
W=$(mktemp -d)
trap 'rm -rf "$W"' EXIT
mkdir -p "$W/bin"
export FAKE_IPT=$W
for v in 4 6; do
    n=iptables; [ $v = 6 ] && n=ip6tables
    printf '#!/bin/sh\nexec python3 -I "%s" %s "$@"\n' "$ROOT/tests/fake_iptables.py" $v > "$W/bin/$n"
done
# Wireless ADB's props from $W/adb_en and $W/adb_port, sys.boot_completed from $W/boot (absent: empty); everything else
# "stopped". Every prop asked for is a line in $W/props
printf '#!/bin/sh\ncd %s\necho "$1" >> props\ncase "$1" in persist.service.adb.tcp.enable) cat adb_en 2>/dev/null ;; service.adb.tcp.port) cat adb_port 2>/dev/null ;; sys.boot_completed) cat boot 2>/dev/null ;; *) echo stopped ;; esac\n' "$W" > "$W/bin/getprop"
# settings get|put global wifi_ap_on [v], in $W/ap; FAKE_SETTINGS_DOWN=1 fails like it does before zygote
printf '#!/bin/sh\n[ -n "$FAKE_SETTINGS_DOWN" ] && exit 1\nf=%s/ap\nif [ "$1" = put ]; then echo "$4" > "$f"; elif [ -s "$f" ]; then cat "$f"; else echo null; fi\n' "$W" > "$W/bin/settings"
# bin/nemap.jar through app_process: each command (sync|up) and its class path go to $W/nemap.log
printf '#!/bin/sh\necho "$3 $CLASSPATH" >> %s/nemap.log\n[ "$3" = up ] && echo "projection AP started"\nexit 0\n' "$W" > "$W/bin/app_process"
printf '#!/bin/sh\nmd5sum "$@"\n' > "$W/bin/md5"
chmod +x "$W/bin/"*
# the unit's files under EWF_ROOT: a Hyundai/Kia main image (services.odex without ConnectivitySSID)
export EWF_ROOT=$W/root
mkdir -p "$EWF_ROOT/system/framework" "$EWF_ROOT/data/misc/wifi"
echo "dex NetworkManagementService" > "$EWF_ROOT/system/framework/services.odex"
echo "conf 1" > "$EWF_ROOT/data/misc/wifi/softap.conf"
export PATH=$W/bin:$PATH
print() { shift 2; echo "$*"; } # mksh's print -r --
export -f print
fail=0
check() { if eval "$2"; then echo "ok: $1"; else echo "FAIL: $1"; fail=1; fi; }
first() { iptables -S INPUT | grep -m1 '^-A ' || true; }
count() { "$1" -S NEM_WPP 2>/dev/null | grep -c '^-A ' || true; }

out=$(FAKE_SETTINGS_DOWN=1 $SH "$FW" once)
check "Android not up yet: wifi_ap_on untouched, no error" '[ ! -e "$W/ap" ] && ! echo "$out" | grep -q wifi_ap_on'
check "Android not up yet: the helper is not run" '[ ! -e "$W/nemap.log" ]'
rm -f "$W"/*.json
out=$($SH "$FW" once)
check "wifi_ap_on unset: set to 1 (Hyundai US image restores the AP at boot)" '[ "$(cat "$W/ap")" = 1 ] && echo "$out" | grep -q "wifi_ap_on 1"'
check "wifi_ap_on was off at boot: the AP is started now (#143)" 'grep -q "^up " "$W/nemap.log" && echo "$out" | grep -q "projection AP started"'
check "the helper runs from the package's bin/nemap.jar" 'grep -q "^up .*/svc/\.\./bin/nemap\.jar$" "$W/nemap.log"'
check "Hyundai/Kia main image: the projection network is synced (#143)" 'grep -q "^sync " "$W/nemap.log"'
rm -f "$W/nemap.log"
$SH "$FW" once > /dev/null
check "wifi_ap_on already 1: the AP is left to WifiService" '! grep -q "^up " "$W/nemap.log"'
echo "dex ConnectivitySSID" > "$EWF_ROOT/system/framework/services.odex"
rm -f "$W/nemap.log"
$SH "$FW" once > /dev/null
check "EV6/Ioniq 5 image (broadcasts the projection network): no sync" '[ ! -e "$W/nemap.log" ]'
check "first run puts both chains in" '[ "$(first)" = "-A INPUT -j NEM_WPP" ] && [ "$(count iptables)" = 35 ] && [ "$(count ip6tables)" = 38 ]'
check "first run says so" 'echo "$out" | grep -q "IPv4: 35 hotspot rules in"'
check "replies to the car's connections come first (#129)" '[ "$(ip6tables -S NEM_WPP | grep -m1 "^-A ")" = "-A NEM_WPP -i wlan0 -s fe80::/10 -m state --state ESTABLISHED,RELATED -j ACCEPT" ]'
check "a second run changes nothing" '[ -z "$($SH "$FW" once)" ]'

iptables -D INPUT -j NEM_WPP
iptables -I INPUT 1 -j fw_INPUT
$SH "$FW" once > /dev/null
check "stock reload: ours first again, once" '[ "$(first)" = "-A INPUT -j NEM_WPP" ] && [ "$(iptables -S INPUT | grep -c NEM_WPP)" = 1 ]'

iptables -I INPUT 1 -j fw_INPUT2
$SH "$FW" once > /dev/null
check "a stock jump ahead of ours: moved back first" '[ "$(first)" = "-A INPUT -j NEM_WPP" ] && [ "$(iptables -S INPUT | grep -c NEM_WPP)" = 1 ]'

iptables -D NEM_WPP -i wlan0 -s 192.168.0.0/24 -p tcp --dport 7000 -j ACCEPT
$SH "$FW" once > /dev/null
check "a lost rule is put back" '[ "$(count iptables)" = 35 ]'

$SH "$FW" down
check "down takes everything out" '! iptables -S NEM_WPP > /dev/null 2>&1 && ! ip6tables -S NEM_WPP > /dev/null 2>&1 && ! iptables -S INPUT | grep -q NEM_WPP'
check "down keeps the stock rules" '[ "$(iptables -S INPUT | grep -c "^-A ")" = 2 ]'

rm -f "$W"/*.json
FAKE_IPT_NO6=1 $SH "$FW" once > /dev/null
check "no IPv6 firewall: IPv4 only" '[ "$(count iptables)" = 35 ]'

# another iptables (netd, the stock firewall) writing at the same moment: exit 4, "Try again", the rule not in (#190)
rm -f "$W"/*.json
printf '%s\n' '1 iptables -N NEM_WPP' '1 iptables -A NEM_WPP -i wlan0 -s 192.168.0.0/24 -m state' '2 iptables -A NEM_WPP -i wlan0 -s 192.168.0.0/24 -p tcp --dport 7000' \
    '1 iptables -I INPUT' '1 ip6tables -A NEM_WPP -i wlan0 -s fe80::/10 -p icmpv6' > "$W/busy"
out=$($SH "$FW" once 2>/dev/null)
check "iptables busy for a moment: every rule is in" '[ "$(count iptables)" = 35 ] && [ "$(count ip6tables)" = 38 ] && [ "$(first)" = "-A INPUT -j NEM_WPP" ]'
check "iptables busy for a moment: no rule is in twice" '[ -z "$(iptables -S NEM_WPP | sort | uniq -d)" ]'
rm -f "$W/busy"; $SH "$FW" once > /dev/null
printf '%s\n' '1 iptables -D INPUT' '1 iptables -F NEM_WPP' '1 iptables -X NEM_WPP' > "$W/busy"
$SH "$FW" down 2>/dev/null
check "iptables busy on down: everything still comes out" '! iptables -S NEM_WPP > /dev/null 2>&1 && ! iptables -S INPUT | grep -q NEM_WPP'

# the service itself, until it has asked for a prop three times (2 minutes at most). Each check starts with
# init.svc.iptrules, so that one means two whole checks, however slow the host. The chains are only looked at
# afterwards. A short sleep where the shell takes ours
printf '#!/bin/sh\nexec /bin/sleep 0.2\n' > "$W/bin/sleep"; chmod +x "$W/bin/sleep"
asked() { grep -cx "$1" "$W/props" || true; }
serve() { # prop
    : > "$W/props"
    $SH "$FW" > "$W/serve.log" 2>/dev/null &
    local pid=$! i=0
    while [ $i -lt 600 ] && [ "$(asked "$1")" -lt 3 ]; do /bin/sleep 0.2; i=$((i + 1)); done
    kill $pid 2>/dev/null; wait $pid 2>/dev/null || true
}
rm -f "$W"/*.json
serve sys.boot_completed
check "Android still booting: nothing is written to the firewall" '[ "$(asked sys.boot_completed)" -ge 3 ] && [ ! -e "$W/4.json" ] && [ ! -e "$W/6.json" ]'
rm -f "$W"/*.json
echo 1 > "$W/boot"
echo '8 iptables -A NEM_WPP -i wlan0 -s 192.168.0.0/24 -p tcp --dport 7000' > "$W/busy"
echo '8 ip6tables -A NEM_WPP -i wlan0 -s fe80::/10 -p icmpv6' >> "$W/busy"
serve init.svc.iptrules
check "Android up: asked once, so an install clearing it stops nothing" '[ "$(asked sys.boot_completed)" = 1 ] && [ "$(asked init.svc.iptrules)" -ge 3 ]'
check "iptables busy for longer: the missing rules go in on a later check" '[ "$(count iptables)" = 35 ] && [ "$(count ip6tables)" = 38 ]'
rm -f "$W/busy" "$W"/*.json
FAKE_IPT_REFUSE="-m state" serve init.svc.iptrules
check "a rule this unit never takes: the others are in, and stay" '[ "$(asked init.svc.iptrules)" -ge 3 ] && [ "$(count iptables)" = 34 ] && [ "$(grep -c "IPv4: 34 hotspot rules in" "$W/serve.log")" = 1 ]'
rm -f "$W/bin/sleep"

# Wireless ADB (#137): TCP 5555 on wlan0, from anywhere, only while it is on
rm -f "$W"/*.json
$SH "$FW" once > /dev/null
adb() { iptables -S NEM_WPP | grep -c -- "-i wlan0 -p tcp --dport 5555 -j ACCEPT" || true; }
check "Wireless ADB off: 5555 stays closed" '[ "$(adb)" = 0 ]'
echo 1 > "$W/adb_en"
out=$($SH "$FW" once)
check "Wireless ADB on: 5555 opened, the hotspot rules kept" '[ "$(adb)" = 1 ] && [ "$(count iptables)" = 36 ] && [ "$(first)" = "-A INPUT -j NEM_WPP" ] && echo "$out" | grep -q "Wireless ADB open"'
check "Wireless ADB on: no IPv6 rule for it" '! ip6tables -S NEM_WPP | grep -q 5555'
check "Wireless ADB on: a second run changes nothing" '[ -z "$($SH "$FW" once)" ]'
iptables -D INPUT -j NEM_WPP
iptables -I INPUT 1 -j fw_INPUT
$SH "$FW" once > /dev/null
check "Wireless ADB on, stock reload: 5555 back, once" '[ "$(adb)" = 1 ] && [ "$(first)" = "-A INPUT -j NEM_WPP" ]'
echo 0 > "$W/adb_en"; echo 5555 > "$W/adb_port"
$SH "$FW" once > /dev/null
check "Wireless ADB turned off in the Manager: 5555 closed, hotspot rules kept" '[ "$(adb)" = 0 ] && [ "$(count iptables)" = 35 ]'
rm -f "$W/adb_en"
$SH "$FW" once > /dev/null
check "no Manager setting, adb port set: on (as host.c tcp_adb_is_on)" '[ "$(adb)" = 1 ]'
echo 0 > "$W/adb_port"
$SH "$FW" once > /dev/null
check "no Manager setting, port 0: off" '[ "$(adb)" = 0 ]'
rm -f "$W/adb_port"

# bin/lp-edit featurexml: DN822 260507 excludes wifihotspot (no AP); EV6 already has it commented
LP=$ROOT/packages/wireless-projection/bin/lp-edit
printf '%s\n' '-/system/etc/permissions/com.hkmc.software.wifihotspot.xml' '-/system/etc/permissions/com.mobis.welcome.xml' \
    '#-/system/etc/permissions/com.hkmc.software.connectivity.carplay_wireless.xml' > "$W/dn8.cfg"
bash "$LP" featurexml "$W/dn8.cfg" "$W/dn8.out" > /dev/null
check "lp-edit: wifihotspot exclusion commented, others kept" '[ "$(cat "$W/dn8.out")" = "$(printf "%s\n" "#-/system/etc/permissions/com.hkmc.software.wifihotspot.xml" "-/system/etc/permissions/com.mobis.welcome.xml" "#-/system/etc/permissions/com.hkmc.software.connectivity.carplay_wireless.xml")" ]'
printf '%s\n' '#-/system/etc/permissions/com.hkmc.software.wifihotspot.xml' '-/system/etc/permissions/com.mobis.welcome.xml' > "$W/ev6.cfg"
check "lp-edit: nothing to change exits 10" 'bash "$LP" featurexml "$W/ev6.cfg" "$W/ev6.out" > /dev/null; [ $? = 10 ] && [ ! -e "$W/ev6.out" ]'
[ $fail = 0 ] && echo "ewf_fw_test: PASS" || { echo "ewf_fw_test: FAIL"; exit 1; }
