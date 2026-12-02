# Drop the DT_ tags the 4.4 linker warns about or cannot read.
import struct, sys
DROP = {0x6FFFFFF0, 0x6FFFFFFC, 0x6FFFFFFD, 0x6FFFFFFE, 0x6FFFFFFF, 0x6FFFFEF5}
def u32(b, o):
    return struct.unpack_from("<I", b, o)[0]
def strip(path):
    b = bytearray(open(path, "rb").read())
    if b[:4] != b"\x7fELF":
        raise SystemExit(path)
    phoff, phentsize, phnum = u32(b, 28), struct.unpack_from("<H", b, 42)[0], struct.unpack_from("<H", b, 44)[0]
    dyn = None
    for i in range(phnum):
        p = phoff + i * phentsize
        if u32(b, p) == 2:
            dyn = u32(b, p + 4)
            break
    if dyn is None:
        raise SystemExit("no dynamic " + path)
    kept = []
    o = dyn
    while True:
        tag, val = u32(b, o), u32(b, o + 4)
        if tag == 0:
            break
        if tag not in DROP:
            kept.append((tag, val))
        o += 8
    end = o
    w = dyn
    for tag, val in kept:
        struct.pack_into("<II", b, w, tag, val)
        w += 8
    while w <= end:
        struct.pack_into("<II", b, w, 0, 0)
        w += 8
    open(path, "wb").write(b)
for p in sys.argv[1:]:
    strip(p)
