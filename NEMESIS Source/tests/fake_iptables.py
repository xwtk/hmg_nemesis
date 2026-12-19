"""Fake iptables/ip6tables for tests/ewf_fw_test.sh: the filter table's chains in $FAKE_IPT/<v>.json.
usage: fake_iptables.py <4|6> <iptables args>; exit 1 like iptables on a missing chain or rule.
FAKE_IPT_NO6=1 makes every ip6tables call fail (a unit without an IPv6 firewall)."""
import json, os, sys

v, args = sys.argv[1], sys.argv[2:]
if v == "6" and os.environ.get("FAKE_IPT_NO6"):
    sys.exit(1)
path = os.path.join(os.environ["FAKE_IPT"], v + ".json")
t = json.load(open(path)) if os.path.exists(path) else {"INPUT": [], "FORWARD": [], "OUTPUT": []}
op, chain, rest = args[0], (args[1:2] or [None])[0], args[2:]
BUILTIN = ("INPUT", "FORWARD", "OUTPUT")


def save():
    json.dump(t, open(path, "w"))


if op == "-S" and chain is None:
    # The whole table as iptables prints it: policies, user chains, then each chain's rules.
    users = sorted(c for c in t if c not in BUILTIN)
    for c in BUILTIN:
        print("-P %s ACCEPT" % c)
    for c in users:
        print("-N " + c)
    for c in BUILTIN + tuple(users):
        for r in t.get(c, []):
            print("-A %s %s" % (c, r))
elif op == "-S":
    if chain not in t:
        sys.exit(1)
    print("-N " + chain if chain not in ("INPUT", "FORWARD", "OUTPUT") else "-P %s ACCEPT" % chain)
    for r in t[chain]:
        print("-A %s %s" % (chain, r))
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
