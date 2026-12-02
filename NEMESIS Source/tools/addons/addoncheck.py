"""addoncheck.py <base pack dir> <add-on pack dir>...

Checks that add-on packages and the base package (EPP) can be installed together, before anything reaches a
car. A pack dir is a package's files/porter (delta/<app>.delta). Per app, from each delta:
  - methods a package edits (K) or adds (A), and fields it adds or changes (F, G), per class;
  - classes it adds whole (N).
Fails (exit 1) when two packages touch the same method or field of the same class (LivePatch chains them, and
the second finds a body it doesn't know), or add the same class to the same app (one replaces the other).
Pass a name with a pack as name=dir to label the report; the first pack is the base.
"""
import os
import sys


def parse(path):
    """{('M'|'F', class, key)} touched, {class} added whole"""
    touched, added = set(), set()
    cur = None
    lines = open(path).read().split("\n")
    i = 0
    while i < len(lines):
        s = lines[i]
        if not s:
            i += 1
            continue
        t, rest = s[0], s[2:]
        if t == "N":
            name, _, n = rest.split(" ")
            added.add(name)
            i += int(n) + 1
        elif t == "C":
            cur = rest
            i += 1
        elif t == "K":
            touched.add(("M", cur, rest))
            nh = int(lines[i + 1].split(" ")[3])
            j = i + 2
            for _ in range(nh):
                j += int(lines[j].split(" ")[6]) + 1
            i = j
        elif t in "AFG":
            key, n = rest.rsplit(" ", 1)
            touched.add(("M" if t == "A" else "F", cur, key))
            i += int(n) + 1
        elif t == "E":
            cur = None
            i += 1
        elif t in "RD":
            i += 1
        else:
            raise SystemExit("%s: bad line %r" % (path, s))
    return touched, added


def main():
    packs = []
    for a in sys.argv[1:]:
        name, _, d = a.rpartition("=")
        packs.append((name or os.path.basename(os.path.dirname(os.path.dirname(os.path.abspath(d)))) or d, d))
    if len(packs) < 2:
        raise SystemExit(__doc__)
    apps = sorted({f[:-6] for _, d in packs if os.path.isdir(os.path.join(d, "delta"))
                   for f in os.listdir(os.path.join(d, "delta")) if f.endswith(".delta")})
    bad = 0
    for app in apps:
        seen_m, seen_c = {}, {}
        for name, d in packs:
            p = os.path.join(d, "delta", app + ".delta")
            if not os.path.isfile(p):
                continue
            touched, added = parse(p)
            for k in sorted(touched):
                if k in seen_m:
                    print("FAIL %s: %s and %s both %s %s->%s" % (app, seen_m[k], name,
                          "change" if k[0] == "M" else "change field", k[1], k[2]))
                    bad += 1
                else:
                    seen_m[k] = name
            for c in sorted(added):
                if c in seen_c:
                    print("FAIL %s: %s and %s both add class %s" % (app, seen_c[c], name, c))
                    bad += 1
                else:
                    seen_c[c] = name
            # a package adding members to a class another adds whole
            for k in touched:
                if k[1] in seen_c and seen_c[k[1]] != name:
                    print("FAIL %s: %s changes %s, which %s adds" % (app, name, k[1], seen_c[k[1]]))
                    bad += 1
        users = sorted({n for n in seen_m.values()} | {n for n in seen_c.values()})
        print("ok   %s: %d methods/fields, %d classes, packages %s" % (app, len(seen_m), len(seen_c), ", ".join(users))
              if not bad else "     %s checked" % app)
    print("no clashes" if bad == 0 else "%d clashes" % bad)
    sys.exit(1 if bad else 0)


if __name__ == "__main__":
    main()
