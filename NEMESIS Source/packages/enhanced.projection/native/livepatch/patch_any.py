"""Run patch_nav_bridge.py on any build of the 1.4.1 libautoreceiver, at the sites
locate.py finds in it. The patcher is imported unchanged; only its addresses are swapped.
usage: python3 -I patch_any.py <ref.so> <stock.so> <out.so>
"""
import os, re, sys, tempfile
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import locate
import patch_nav_bridge as P

REF_BRANCH = P.BRANCH_VMA


def configure(sites, td):
    b = sites["BRANCH"]
    P.BRANCH_VMA = b
    P.THUNKS = (sites["TURN"], sites["DIST"])
    (_, v_old, v_new), (_, i_old, i_new) = P.BYTE_EDITS
    P.BYTE_EDITS = ((sites["VERREQ"], v_old, v_new), (sites["ISVALID"], i_old, i_new))
    fn = {"FN_TURN": sites["TURN"], "FN_DIST": sites["DIST"], "FN_INIT": sites["INIT"],
          "FN_FINI": sites["FINI"], "FN_BACK": b + 4}
    src = open(P.SRC_S).read()
    for k, v in fn.items():
        src, n = re.subn(rf"^\.equ {k}, 0x[0-9a-f]+$", f".equ {k}, {v | 1:#010x}", src, flags=re.M)
        assert n == 1, k
    s = os.path.join(td, "nav_bridge.S")
    open(s, "w").write(src)
    P.SRC_S = s
    run = P.run
    # patch() checks the branch with a hardcoded objdump range at the ref address
    P.run = lambda cmd: run([c.replace(f"={REF_BRANCH:#x}", f"={b:#x}").replace(f"={REF_BRANCH + 4:#x}", f"={b + 4:#x}")
                             for c in cmd])


if __name__ == "__main__":
    ref, stock, out = sys.argv[1:4]
    sites, errs = locate.locate(ref, stock)
    if errs:
        sys.exit("patch_any: " + "; ".join(errs))
    with tempfile.TemporaryDirectory() as td:
        configure(sites, td)
        P.check_encoder()
        P.host_test()
        P.patch(stock, out)
