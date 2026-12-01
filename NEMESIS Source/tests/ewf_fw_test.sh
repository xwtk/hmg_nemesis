#!/bin/bash
# Host only (bash stands in for mksh; no guest run): wireless.projection's svc/fw.sh against a fake
# iptables. The chain goes in first with every rule, survives a stock reload, and comes out on down.
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/.." && pwd)
FW=$ROOT/packages/wireless-projection/svc/fw.sh
W=$(mktemp -d)
trap 'rm -rf "$W"' EXIT
mkdir -p "$W/bin"
export FAKE_IPT=$W
for v in 4 6; do
    n=iptables; [ $v = 6 ] && n=ip6tables
    printf '#!/bin/sh\nexec python3 -I "%s" %s "$@"\n' "$ROOT/tests/fake_iptables.py" $v > "$W/bin/$n"
done
printf '#!/bin/sh\necho stopped\n' > "$W/bin/getprop"
# settings get|put global wifi_ap_on [v], in $W/ap; FAKE_SETTINGS_DOWN=1 fails like it does before zygote
printf '#!/bin/sh\n[ -n "$FAKE_SETTINGS_DOWN" ] && exit 1\nf=%s/ap\nif [ "$1" = put ]; then echo "$4" > "$f"; elif [ -s "$f" ]; then cat "$f"; else echo null; fi\n' "$W" > "$W/bin/settings"
chmod +x "$W/bin/"*
export PATH=$W/bin:$PATH
print() { shift 2; echo "$*"; } # mksh's print -r --
export -f print
fail=0
check() { if eval "$2"; then echo "ok: $1"; else echo "FAIL: $1"; fail=1; fi; }
first() { iptables -S INPUT | grep -m1 '^-A ' || true; }
count() { "$1" -S NEM_WPP 2>/dev/null | grep -c '^-A ' || true; }

out=$(FAKE_SETTINGS_DOWN=1 bash "$FW" once)
check "Android not up yet: wifi_ap_on untouched, no error" '[ ! -e "$W/ap" ] && ! echo "$out" | grep -q wifi_ap_on'
rm -f "$W"/*.json
out=$(bash "$FW" once)
check "wifi_ap_on unset: set to 1 (Hyundai US image restores the AP at boot)" '[ "$(cat "$W/ap")" = 1 ] && echo "$out" | grep -q "wifi_ap_on 1"'
check "first run puts both chains in" '[ "$(first)" = "-A INPUT -j NEM_WPP" ] && [ "$(count iptables)" = 35 ] && [ "$(count ip6tables)" = 38 ]'
check "first run says so" 'echo "$out" | grep -q "IPv4: 35 hotspot rules in"'
check "replies to the car's connections come first (#129)" '[ "$(ip6tables -S NEM_WPP | grep -m1 "^-A ")" = "-A NEM_WPP -i wlan0 -s fe80::/10 -m state --state ESTABLISHED,RELATED -j ACCEPT" ]'
check "a second run changes nothing" '[ -z "$(bash "$FW" once)" ]'

iptables -D INPUT -j NEM_WPP
iptables -I INPUT 1 -j fw_INPUT
bash "$FW" once > /dev/null
check "stock reload: ours first again, once" '[ "$(first)" = "-A INPUT -j NEM_WPP" ] && [ "$(iptables -S INPUT | grep -c NEM_WPP)" = 1 ]'

iptables -I INPUT 1 -j fw_INPUT2
bash "$FW" once > /dev/null
check "a stock jump ahead of ours: moved back first" '[ "$(first)" = "-A INPUT -j NEM_WPP" ] && [ "$(iptables -S INPUT | grep -c NEM_WPP)" = 1 ]'

iptables -D NEM_WPP -i wlan0 -s 192.168.0.0/24 -p tcp --dport 7000 -j ACCEPT
bash "$FW" once > /dev/null
check "a lost rule is put back" '[ "$(count iptables)" = 35 ]'

bash "$FW" down
check "down takes everything out" '! iptables -S NEM_WPP > /dev/null 2>&1 && ! ip6tables -S NEM_WPP > /dev/null 2>&1 && ! iptables -S INPUT | grep -q NEM_WPP'
check "down keeps the stock rules" '[ "$(iptables -S INPUT | grep -c "^-A ")" = 2 ]'

rm -f "$W"/*.json
FAKE_IPT_NO6=1 bash "$FW" once > /dev/null
check "no IPv6 firewall: IPv4 only" '[ "$(count iptables)" = 35 ]'

# bin/lp-edit featurexml: DN822 260507 excludes wifihotspot (no AP); EV6 already has it commented
LP=$ROOT/packages/wireless-projection/bin/lp-edit
printf '%s\n' '-/system/etc/permissions/com.hkmc.software.wifihotspot.xml' '-/system/etc/permissions/com.mobis.welcome.xml' \
    '#-/system/etc/permissions/com.hkmc.software.connectivity.carplay_wireless.xml' > "$W/dn8.cfg"
bash "$LP" featurexml "$W/dn8.cfg" "$W/dn8.out" > /dev/null
check "lp-edit: wifihotspot exclusion commented, others kept" '[ "$(cat "$W/dn8.out")" = "$(printf "%s\n" "#-/system/etc/permissions/com.hkmc.software.wifihotspot.xml" "-/system/etc/permissions/com.mobis.welcome.xml" "#-/system/etc/permissions/com.hkmc.software.connectivity.carplay_wireless.xml")" ]'
printf '%s\n' '#-/system/etc/permissions/com.hkmc.software.wifihotspot.xml' '-/system/etc/permissions/com.mobis.welcome.xml' > "$W/ev6.cfg"
check "lp-edit: nothing to change exits 10" 'bash "$LP" featurexml "$W/ev6.cfg" "$W/ev6.out" > /dev/null; [ $? = 10 ] && [ ! -e "$W/ev6.out" ]'
[ $fail = 0 ] && echo "ewf_fw_test: PASS" || { echo "ewf_fw_test: FAIL"; exit 1; }
