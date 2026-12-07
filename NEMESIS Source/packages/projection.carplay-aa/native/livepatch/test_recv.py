"""Regression for `livepatch ... recv`: the C receiver patch must reproduce patch_any.py byte
for byte on every local variant, re-check as already-patched, and refuse a build it cannot pin.
usage: UNIVERSAL=<dir with tgt/<build>/system/lib/...> python3 -I test_recv.py <livepatch-host-binary>
The firmware corpus is not in this repository; the test is skipped when it is missing.
"""
import os, subprocess, sys, tempfile
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import locate

BIN = sys.argv[1]
TGT = os.path.join(os.environ.get("UNIVERSAL", os.path.expanduser("~/universal")), "tgt")
if not os.path.isdir(TGT):
    sys.exit("SKIP: no firmware corpus at " + TGT + " (set UNIVERSAL)")
REF = os.path.join(TGT, "ev6_usa/system/lib/libautoreceiver_infobank.so")
VARIANTS = ["ev6_usa", "aepeev_usa", "depehev_can", "neev_can_v11", "neev_can_v14"]
REL = "system/lib/libautoreceiver_infobank.so"


def run(*a):
    return subprocess.run(a, capture_output=True, text=True)


with tempfile.TemporaryDirectory() as td:
    for v in VARIANTS:
        stock = os.path.join(TGT, v, REL)
        c, p = os.path.join(td, "c.so"), os.path.join(td, "p.so")
        assert run(BIN, "check", stock, "recv").returncode == 0, (v, "stock not stock")
        assert run(BIN, "apply", stock, c, "recv").returncode == 0, (v, "apply failed")
        r = run(sys.executable, "-I", os.path.join(HERE, "patch_any.py"), REF, stock, p)
        assert r.returncode == 0, (v, "patch_any failed", r.stdout + r.stderr)
        assert open(c, "rb").read() == open(p, "rb").read(), (v, "bytes differ from patch_any")
        assert run(BIN, "check", c, "recv").returncode == 10, (v, "patched not already")
        # locate agrees with locate.py
        want, errs = locate.locate(REF, stock)
        assert not errs, (v, errs)
        got = {}
        for line in run(BIN, "locate", stock, "recv").stdout.splitlines():
            _, name, addr = line.split()
            got[name] = int(addr, 16)
        assert got == want, (v, got, want)

    # negatives on the v11 stock: a removed window and broken stock bytes must refuse, not mispatch
    v11 = os.path.join(TGT, "neev_can_v11", REL)
    sites, _ = locate.locate(REF, v11)
    bad = bytearray(open(v11, "rb").read())
    bad[sites["BRANCH"]:sites["BRANCH"] + 4] = b"\x00\x00\x00\x00"  # not the mvn.w, and window gone
    f = os.path.join(td, "bad.so")
    open(f, "wb").write(bad)
    assert run(BIN, "apply", f, os.path.join(td, "o.so"), "recv").returncode == 1, "mutated build accepted"
    assert not os.path.exists(os.path.join(td, "o.so")), "refused apply still wrote output"

    # #119: a build without the reference FINI leaf (Ioniq 6 dbfe7bd2) pins FINI by the
    # ~_String_base shape. neev_can 260206 has both, at 0xa809c (leaf) and 0xa6294 (shape).
    can = os.path.join(TGT, "neev_can", REL)
    sites, _ = locate.locate(REF, can)
    nl = bytearray(open(can, "rb").read())
    nl[sites["FINI"]:sites["FINI"] + 6] = b"\x00\xbf\x00\xbf\x00\xbf"  # nop out the leaf's window
    f = os.path.join(td, "noleaf.so")
    open(f, "wb").write(nl)
    got = dict(l.split()[1:] for l in run(BIN, "locate", f, "recv").stdout.splitlines())
    assert got.get("FINI") == "0xa6294", ("FINI not pinned by shape", got)
    o = os.path.join(td, "noleaf.p.so")
    assert run(BIN, "apply", f, o, "recv").returncode == 0, "shape FINI build refused"
    assert run(BIN, "check", o, "recv").returncode == 10, "shape FINI patch not already"
    # two copies of the shape is ambiguous: refuse
    dup = bytearray(nl)
    dup[0x1000:0x103c] = nl[0xa6270:0xa62ac]  # helper + function, so the relative bl still resolves
    open(f, "wb").write(dup)
    assert run(BIN, "check", f, "recv").returncode == 1, "ambiguous FINI shape accepted"

    # EV6 India (cvev_in) has neither: its string free puts the two calls first. The 260507 EV6 has a copy
    # of that layout at 0xa9e70 besides its leaf, so without the leaf FINI pins there.
    ev = bytearray(open(REF, "rb").read())
    ev[0xa6bd8:0xa6bde] = b"\x00\xbf\x00\xbf\x00\xbf"
    open(f, "wb").write(ev)
    got = dict(l.split()[1:] for l in run(BIN, "locate", f, "recv").stdout.splitlines())
    assert got.get("FINI") == "0xa9e70", ("FINI not pinned by the calls-first layout", got)
    assert run(BIN, "apply", f, o, "recv").returncode == 0, "calls-first FINI build refused"
    # a copy whose calls miss operator delete / _M_deallocate is not a string free: still one hit
    ev[0x1000:0x1028] = ev[0xa9e70:0xa9e98]
    open(f, "wb").write(ev)
    got = dict(l.split()[1:] for l in run(BIN, "locate", f, "recv").stdout.splitlines())
    assert got.get("FINI") == "0xa9e70", ("calls-first copy with other targets counted", got)

print("recv regression ok")
