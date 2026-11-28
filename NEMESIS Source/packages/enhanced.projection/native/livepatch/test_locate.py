"""Self-check: the ref locates onto itself, and a changed instruction past the byte window is rejected.
usage: python3 -I test_locate.py <ref.so>
"""
import os, sys, tempfile
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import locate as L

ref = sys.argv[1]
out, errs = L.locate(ref, ref)
assert not errs and out == {k: a for k, (a, _) in L.SITES.items()}, (out, errs)
b = bytearray(open(ref, "rb").read())
assert b[0xA6C00:0xA6C02] == bytes.fromhex("0e46")  # INIT: mov r6, r1
b[0xA6C00:0xA6C02] = bytes.fromhex("0f46")  # mov r7, r1
with tempfile.NamedTemporaryFile(suffix=".so") as f:
    f.write(b)
    f.flush()
    out, errs = L.locate(ref, f.name)
assert [e.split(":")[0] for e in errs] == ["INIT"] and len(out) == 6, errs
print("locate self-check ok")
