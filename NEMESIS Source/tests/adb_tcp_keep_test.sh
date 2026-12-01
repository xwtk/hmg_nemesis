#!/bin/bash
# Host only (bash stands in for mksh; no guest run): adb.tcp's svc/keep.sh against a fake iptables and
# fake props. NEM_ADB follows the Wireless ADB toggle, goes ahead of the stock rules (wireless.projection's
# NEM_WPP may stay in front of it), survives a stock reload, and comes out on down.
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/.." && pwd)
KEEP=$ROOT/packages/adb-tcp/svc/keep.sh
W=$(mktemp -d)
trap 'rm -rf "$W"' EXIT
mkdir -p "$W/bin" "$W/props"
export FAKE_IPT=$W FAKE_PROPS=$W/props
printf '#!/bin/sh\nexec python3 -I "%s" 4 "$@"\n' "$ROOT/tests/fake_iptables.py" > "$W/bin/iptables"
# getprop KEY / setprop KEY VALUE, one file per key
printf '#!/bin/sh\n[ -f "$FAKE_PROPS/$1" ] && cat "$FAKE_PROPS/$1"\nexit 0\n' > "$W/bin/getprop"
printf '#!/bin/sh\necho "$2" > "$FAKE_PROPS/$1"\n' > "$W/bin/setprop"
chmod +x "$W/bin/"*
export PATH=$W/bin:$PATH
print() { shift 2; echo "$*"; } # mksh's print -r --
export -f print
fail=0
check() { if eval "$2"; then echo "ok: $1"; else echo "FAIL: $1"; fail=1; fi; }
first() { iptables -S INPUT | grep -m1 '^-A ' || true; }
jumps() { iptables -S INPUT | grep '^-A ' | tr '\n' '|'; }
count() { iptables -S NEM_ADB 2>/dev/null | grep -c '^-A ' || true; }
in_input() { iptables -S INPUT | grep -q 'NEM_ADB'; }
setprop init.svc.iptrules stopped
iptables -A INPUT -j fw_INPUT # the stock firewall's jump

setprop persist.service.adb.tcp.enable 0
setprop service.adb.tcp.port -1
out=$(bash "$KEEP" once)
check "Wireless ADB off: nothing opened, nothing said" '! in_input && [ -z "$out" ]'

setprop persist.service.adb.tcp.enable 1
setprop service.adb.tcp.port 5555
out=$(bash "$KEEP" once)
check "Wireless ADB on: chain ahead of the stock rules" '[ "$(first)" = "-A INPUT -j NEM_ADB" ] && [ "$(count)" = 1 ]'
check "the rule is TCP 5555 on wlan0 only" '[ "$(iptables -S NEM_ADB | grep "^-A ")" = "-A NEM_ADB -i wlan0 -p tcp --dport 5555 -j ACCEPT" ]'
check "says so" 'echo "$out" | grep -q "Wireless ADB on: TCP 5555 open on wlan0"'
check "a second run changes nothing" '[ -z "$(bash "$KEEP" once)" ]'
check "props are left alone (the Manager owns the toggle)" '[ "$(getprop persist.service.adb.tcp.enable)" = 1 ] && [ "$(getprop service.adb.tcp.port)" = 5555 ]'

iptables -D INPUT -j NEM_ADB
iptables -I INPUT 1 -j fw_INPUT
bash "$KEEP" once > /dev/null
check "stock reload: ours ahead again, once" '[ "$(first)" = "-A INPUT -j NEM_ADB" ] && [ "$(iptables -S INPUT | grep -c NEM_ADB)" = 1 ]'

iptables -N NEM_WPP
iptables -I INPUT 1 -j NEM_WPP
check "NEM_WPP in front of ours: left alone (no fight with wireless.projection)" '[ -z "$(bash "$KEEP" once)" ] && [ "$(first)" = "-A INPUT -j NEM_WPP" ]'

iptables -D INPUT -j NEM_ADB
bash "$KEEP" once > /dev/null
check "NEM_WPP first: ours goes in right after it, so fw.sh still finds itself first" '[ "$(jumps)" = "-A INPUT -j NEM_WPP|-A INPUT -j NEM_ADB|-A INPUT -j fw_INPUT|-A INPUT -j fw_INPUT|" ]'

iptables -I INPUT 1 -j fw_INPUT2
bash "$KEEP" once > /dev/null
check "a stock jump ahead of ours: ours moved back to the top" '[ "$(first)" = "-A INPUT -j NEM_ADB" ] && [ "$(iptables -S INPUT | grep -c NEM_ADB)" = 1 ]'

iptables -D NEM_ADB -i wlan0 -p tcp --dport 5555 -j ACCEPT
bash "$KEEP" once > /dev/null
check "a lost rule is put back" '[ "$(count)" = 1 ]'

iptables -D INPUT -j NEM_ADB
setprop init.svc.iptrules running
bash "$KEEP" once > /dev/null
check "stock firewall loading: waits" '! in_input'
setprop init.svc.iptrules stopped
bash "$KEEP" once > /dev/null

# nemesis adb tcp-off: port back to -1, enable 1 -> 0
setprop persist.service.adb.tcp.enable 0
setprop service.adb.tcp.port -1
out=$(bash "$KEEP" once)
check "Manager turns Wireless ADB off: chain out, once" '! in_input && ! iptables -S NEM_ADB > /dev/null 2>&1 && echo "$out" | grep -q "Wireless ADB off" && [ -z "$(bash "$KEEP" once)" ]'
check "the stock rules and NEM_WPP stay, in order" '[ "$(jumps)" = "-A INPUT -j fw_INPUT2|-A INPUT -j NEM_WPP|-A INPUT -j fw_INPUT|-A INPUT -j fw_INPUT|" ]'

rm -f "$W/props/persist.service.adb.tcp.enable"
setprop service.adb.tcp.port 5555
bash "$KEEP" once > /dev/null
check "no toggle prop, port 5555 (set some other way): counts as on" 'in_input'
setprop service.adb.tcp.port junk
bash "$KEEP" once > /dev/null
check "no toggle prop, port not a number: off" '! in_input'

setprop persist.service.adb.tcp.enable 1
bash "$KEEP" once > /dev/null
bash "$KEEP" down
check "down takes the chain out" '! iptables -S NEM_ADB > /dev/null 2>&1 && ! in_input'
check "down twice is fine" 'bash "$KEEP" down'
[ $fail = 0 ] && echo "adb_tcp_keep_test: PASS" || { echo "adb_tcp_keep_test: FAIL"; exit 1; }
