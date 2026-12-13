"""Fake iptables/ip6tables for tests/ewf_fw_test.sh: the filter table's chains in $FAKE_IPT/<v>.json.
usage: fake_iptables.py <4|6> <iptables args>; exit 1 like iptables on a missing chain or rule.
FAKE_IPT_NO6=1 makes every ip6tables call fail (a unit without an IPv6 firewall).
$FAKE_IPT/busy, lines of "<times> <text>": a call with that text fails that many times, as when another
iptables changed the table meanwhile ("Try again": iptables exits 4, 4.4's ip6tables 1).
FAKE_IPT_REFUSE=<text>: a call with it always fails (no such match)."""
import json, os, sys

v, args = sys.argv[1], sys.argv[2:]
if v == "6" and os.environ.get("FAKE_IPT_NO6"):
    sys.exit(1)
path = os.path.join(os.environ["FAKE_IPT"], v + ".json")
t = json.load(open(path)) if os.path.exists(path) else {"INPUT": [], "FORWARD": [], "OUTPUT": []}
op, chain, rest = args[0], args[1], args[2:]
call = " ".join(["iptables" if v == "4" else "ip6tables"] + args)

busy = os.path.join(os.environ["FAKE_IPT"], "busy")
if os.path.exists(busy):
    left = [l.rstrip("\n").split(" ", 1) for l in open(busy)]
    for l in left:
        if int(l[0]) > 0 and l[1] in call:
            l[0] = str(int(l[0]) - 1)
            open(busy, "w").write("".join("%s %s\n" % tuple(x) for x in left))
            print("Try again.", file=sys.stderr)
            sys.exit(4 if v == "4" else 1)
if os.environ.get("FAKE_IPT_REFUSE") and os.environ["FAKE_IPT_REFUSE"] in call:
    print("iptables: No chain/target/match by that name.", file=sys.stderr)
    sys.exit(1)


def save():
    json.dump(t, open(path, "w"))


if op == "-S":
    if chain not in t:
        sys.exit(1)
    print("-N " + chain if chain not in ("INPUT", "FORWARD", "OUTPUT") else "-P %s ACCEPT" % chain)
    for r in t[chain]:
        print("-A %s %s" % (chain, r))
    sys.exit() # a read leaves the file alone
elif op == "-N":
    if chain in t:
        sys.exit(1)
    t[chain] = []
elif op == "-F":
    if chain not in t:
        sys.exit(1)
    t[chain] = []
elif op == "-X":
    if chain not in t or t[chain] or any(r.endswith("-j " + chain) for c in t.values() for r in c):
        sys.exit(1)
    del t[chain]
elif op == "-A":
    if chain not in t:
        sys.exit(1)
    t[chain].append(" ".join(rest))
elif op == "-I":
    if chain not in t:
        sys.exit(1)
    t[chain].insert(int(rest[0]) - 1, " ".join(rest[1:]))
elif op == "-D":
    r = " ".join(rest)
    if chain not in t or r not in t[chain]:
        sys.exit(1)
    t[chain].remove(r)
else:
    sys.exit("fake_iptables: " + op)
save()
