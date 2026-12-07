"""movetest.py <host livepatch> <kind> <lib> <out.so> [shift]

A build where the code has moved, without a second build: <lib> with `shift` bytes (default 0x40) inserted just before .text,
and everything after it moved to match (program and section headers, .dynsym values, relocation offsets, GOT offsets in
the PLT). livepatch locate must find every site `shift` further on, and apply must patch the copy into <out.so>, which
gatetest.py (SHIFT=<shift>) then checks.
"""
import struct
import subprocess
import sys

SHT_DYNSYM, SHT_REL = 11, 9


def arm_imm(insn):
    rot, imm = (insn >> 8) & 0xF, insn & 0xFF
    r = 2 * rot
    return ((imm >> r) | (imm << (32 - r))) & 0xFFFFFFFF if r else imm


def moved(src, dst, shift):
    b = bytearray(open(src, "rb").read())
    e_phoff, e_shoff = struct.unpack_from("<II", b, 0x1C)[0], struct.unpack_from("<I", b, 0x20)[0]
    e_phentsize, e_phnum, e_shentsize, e_shnum, e_shstrndx = struct.unpack_from("<HHHHH", b, 0x2A)
    secs = [list(struct.unpack_from("<10I", b, e_shoff + i * e_shentsize)) for i in range(e_shnum)]
    strtab = secs[e_shstrndx][4]

    def sname(s):
        o = strtab + s[0]
        return b[o:b.index(0, o)].decode()

    text = [s for s in secs if sname(s) == ".text"][0]
    at = text[4]  # file offset = address of .text (first PT_LOAD at 0)
    # values to move: addresses / offsets >= at
    mv = lambda v: v + shift if v >= at else v
    for s in secs:
        if s[1] == SHT_DYNSYM:
            for o in range(s[4], s[4] + s[5], 16):
                v, = struct.unpack_from("<I", b, o + 4)
                if v:
                    struct.pack_into("<I", b, o + 4, mv(v & ~1) | (v & 1))
        elif s[1] == SHT_REL:
            for o in range(s[4], s[4] + s[5], 8):
                v, = struct.unpack_from("<I", b, o)
                struct.pack_into("<I", b, o, mv(v))
    # the PLT stays (it's before .text) but its GOT slots move: re-encode each entry's offset, as a linker would
    plt = [s for s in secs if sname(s) == ".plt"][0]
    entries = set()
    for o in range(plt[4], plt[4] + plt[5] - 11, 4):
        i1, i2, i3 = struct.unpack_from("<3I", b, o)
        if i1 & 0xFFFFF000 == 0xE28FC000 and i2 & 0xFFFFF000 == 0xE28CC000 and i3 & 0xFFFFF000 == 0xE5BCF000:
            entries.add(o)
            slot = o + 8 + arm_imm(i1) + arm_imm(i2) + (i3 & 0xFFF)
            t = mv(slot) - (o + 8)
            struct.pack_into("<3I", b, o, 0xE28FC600 | ((t >> 20) & 0xFF), 0xE28CCA00 | ((t >> 12) & 0xFF),
                             0xE5BCF000 | (t & 0xFFF))
    # and the code's Thumb bl / blx to a PLT entry: the code moves, the PLT doesn't
    for o in range(text[4], text[4] + text[5] - 3, 2):
        h1, h2 = struct.unpack_from("<HH", b, o)
        if h1 & 0xF800 != 0xF000 or h2 & 0xC000 != 0xC000:
            continue
        x = h2 & 0x1000  # 0: blx (to ARM), else bl
        s_, j1, j2 = h1 >> 10 & 1, h2 >> 13 & 1, h2 >> 11 & 1
        off = s_ << 24 | (1 - (j1 ^ s_)) << 23 | (1 - (j2 ^ s_)) << 22 | (h1 & 0x3FF) << 12 | (h2 & 0x7FF) << 1
        off -= s_ << 25
        pc = o + 4 if x else (o + 4) & ~3
        if pc + off not in entries:
            continue
        off = pc + off - ((o + shift + 4) if x else ((o + shift + 4) & ~3))
        s_ = off < 0 and 1 or 0
        j1, j2 = (1 - (off >> 23 & 1)) ^ s_, (1 - (off >> 22 & 1)) ^ s_
        low = (off >> 1 & 0x7FF) if x else (off >> 2 & 0x3FF) << 1
        struct.pack_into("<HH", b, o, 0xF000 | s_ << 10 | (off >> 12 & 0x3FF), 0xC000 | x | j1 << 13 | j2 << 11 | low)
    for i in range(e_phnum):
        o = e_phoff + i * e_phentsize
        p = list(struct.unpack_from("<8I", b, o))
        if p[0] == 0:
            continue
        if p[1] >= at:  # starts after: moves
            p[1], p[2], p[3] = p[1] + shift, p[2] + shift, p[3] + shift
        elif p[1] + p[4] > at:  # contains the insertion: grows
            p[4] += shift
            p[5] += shift
        struct.pack_into("<8I", b, o, *p)
    for i, s in enumerate(secs):
        if s[4] >= at and s[1] != 8:  # not NOBITS
            s[4] += shift
        if s[3] >= at:
            s[3] += shift
    if e_shoff >= at:
        e_shoff += shift
        struct.pack_into("<I", b, 0x20, e_shoff)
    out = b[:at] + bytes(shift) + b[at:]
    for i, s in enumerate(secs):
        struct.pack_into("<10I", out, e_shoff + i * e_shentsize, *s)
    open(dst, "wb").write(out)
    return at


def main():
    lp, kind, lib, out = sys.argv[1:5]
    shift = int(sys.argv[5], 0) if len(sys.argv) > 5 else 0x40
    moved(lib, out + ".moved", shift)
    loc = [subprocess.run([lp, "locate", f, kind], capture_output=True, text=True) for f in (lib, out + ".moved")]
    if loc[0].returncode or loc[1].returncode:
        sys.exit("FAIL locate: " + loc[0].stderr + loc[1].stderr)
    a, b = ([int(l.split()[2], 16) for l in x.stdout.splitlines()] for x in loc)
    bad = [hex(x) for x, y in zip(a, b) if y != x + shift]
    r = subprocess.run([lp, "apply", out + ".moved", out, kind], capture_output=True, text=True)
    print("%s: %d sites, wrong %s, apply %d %s" % (kind, len(a), bad or "none", r.returncode, r.stderr.strip()))
    return 1 if bad or r.returncode else 0


if __name__ == "__main__":
    sys.exit(main())
