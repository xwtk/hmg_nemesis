#!/bin/bash
# Host only (the 260507 lab kernel has no netfilter): native/modem.c against tests/fake_iptables.py.
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/.." && pwd)
W=$(mktemp -d)
trap 'rm -rf "$W"' EXIT
for v in 4 6; do
    n=iptables; [ $v = 6 ] && n=ip6tables
    printf '#!/bin/sh\nFAKE_IPT=%s exec python3 -I "%s" %s "$@"\n' "$W" "$ROOT/tests/fake_iptables.py" $v > "$W/$n"
    chmod +x "$W/$n"
done
cc -Wall -Wextra -o "$W/modem_test" "$ROOT/tests/modem_host_test.c" \
    -DMODEM_SEC=0 -DMODEM_RETRY_SEC=0 \
    -DMODEM_PREFS="\"$W/network.xml\"" -DPACKAGES_LIST="\"$W/packages.list\"" \
    -DIPT4="\"$W/iptables\"" -DIPT6="\"$W/ip6tables\""
W=$W "$W/modem_test"
