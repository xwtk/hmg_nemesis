"""srccheck.py [ev] [ultra]   (default both)
Checks that the classes an add-on's files/porter adds to its app are the package's Java (native/<k>, native/mod), as
build.py compiles it: each method's instructions, strings and references, without debug lines, register numbers or
label names. Needs what build.py needs except UNIVERSAL (PORTER_CP, ANDROID_SDK, BUILD_TOOLS). Exit 1 on a difference
that isn't listed in KNOWN.
"""
import os
import re
import sys
import tempfile

import build

# differences between files/porter, built before its Java was in this repository, and that Java; none of them changes
# what runs. They go when build.py makes files/porter again.
KNOWN = {
    "ev": {
        ("org/egmp/carplay/ev/app/AppProvider", "start(Lepp/ev/Mod;Lepp/ev/Mod;Ljava/lang/Object;Ljava/lang/String;)V"):
            "its try block in two parts, around where the iAP bridge call was taken out",
    },
    "ultra": {
        ("ioniq6/cpclimate/CarClimate$Temperatures", "<init>()V"): "NaN as a constant instead of Float.NaN",
        ("ioniq6/cpclimate/ClimateMap$Reading", "<init>()V"): "NaN as a constant instead of Float.NaN",
        ("ioniq6/cpclimate/CpClimate", "appLoaded(Lepp/ultra/Mod;Lepp/ultra/Mod;)V"): "an unused string left in a register",
        ("ioniq6/cpclimate/CpClimate", "copyLater(JZ)V"): "the copy thread is CpClimate$6 there, $4 here",
        ("ioniq6/cpclimate/CpClimate$6", "*"): "the copy thread is CpClimate$6 there, $4 here",
        ("ioniq6/cpclimate/CpClimate$4", "*"): "the copy thread is CpClimate$6 there, $4 here",
    },
}
SKIP = (".line", ".local", ".end local", ".restart", ".param", ".end param", ".prologue", ".registers", ".locals",
        ".source", "#")


def methods(cls_text):
    """{method key: normalized body}"""
    out, key, body = {}, None, None
    for line in cls_text.split("\n"):
        s = line.split(" #")[0].strip() if not line.strip().startswith("const-string") else line.strip()
        if s.startswith(".method"):
            key, body, labels = s.split()[-1], [], {}
        elif s.startswith(".end method"):
            out[key] = body
            key = None
        elif key is not None and s and not s.startswith(SKIP):
            s = re.sub(r"\b[vp]\d+\b", "r", s)
            s = re.sub(r":([a-z_]+?)_[0-9a-f]+\b", lambda m: ":" + m.group(1) + "_" + str(labels.setdefault(m.group(0), len(labels))), s)
            body.append(s)
    return out


def pack(delta):
    """{class: text} for the classes a delta adds whole (N <class> <file> <lines>)"""
    out, lines, i = {}, open(delta).read().split("\n"), 0
    while i < len(lines):
        s = lines[i]
        if s.startswith("N "):
            _, name, _, n = s.split(" ")
            out[name[1:-1]] = "\n".join(lines[i + 1:i + 1 + int(n)])
            i += int(n) + 1
        else:
            i += 1
    return out


def check(k):
    pkg, app, _ = build.PACKS[k]
    d = os.path.join(build.PK, pkg)
    have = pack(os.path.join(d, "files/porter/delta", app + ".delta"))
    with tempfile.TemporaryDirectory() as w:
        build.compile_(k, d, w)
        made = {}
        for tree in (w + "/own", w + "/mod"):
            for dp, _, fn in os.walk(tree):
                for f in fn:
                    made[os.path.relpath(os.path.join(dp, f), tree)[:-6]] = open(os.path.join(dp, f)).read()
    known, bad, same, notes = KNOWN.get(k, {}), 0, 0, set()
    for c in sorted(set(have) | set(made)):
        a, b = methods(have.get(c, "")), methods(made.get(c, ""))
        for m in sorted(set(a) | set(b)):
            if a.get(m) == b.get(m):
                same += 1
                continue
            why = known.get((c, m)) or known.get((c, "*"))
            if why:
                notes.add("%s->%s: %s" % (c, m, why))
            else:
                bad += 1
                print("FAIL %s %s->%s: %s" % (pkg, c, m, "only in files/porter" if m not in b else
                                                  "only in the Java" if m not in a else "differs"))
    for n in sorted(notes):
        print("note %s %s" % (pkg, n))
    print("%s %s: %d methods as the Java, %d known, %d different" % ("ok  " if not bad else "FAIL", pkg, same, len(notes), bad))
    return bad


if __name__ == "__main__":
    sys.exit(1 if sum(check(k) for k in sys.argv[1:] or ["ev", "ultra"]) else 0)
