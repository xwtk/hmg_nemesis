"""recipemove_test.py <lp-recipe classes dir> <recipe> <lib> <work dir> [shift]

Tests LpRecipe on a build where the code has moved, without a second build: <lib> with `shift` bytes
(default 0x40) inserted just before .text, and everything after it moved to match (program and section
headers, .dynsym values, relocation offsets), so the copy is consistent the way another build is.

1. LpRecipe resolve must put each address of the recipe where it is in the copy: + shift past the
   insertion, unchanged before it (the PLT).
2. LpRecipe apply on the copy must give exactly what tools/recipe2file.py gives with the recipe's
   addresses moved by hand.
"""
import hashlib
import os
import re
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
    for o in range(plt[4], plt[4] + plt[5] - 11, 4):
        i1, i2, i3 = struct.unpack_from("<3I", b, o)
        if i1 & 0xFFFFF000 == 0xE28FC000 and i2 & 0xFFFFF000 == 0xE28CC000 and i3 & 0xFFFFF000 == 0xE5BCF000:
            slot = o + 8 + arm_imm(i1) + arm_imm(i2) + (i3 & 0xFFF)
            t = mv(slot) - (o + 8)
            struct.pack_into("<3I", b, o, 0xE28FC600 | ((t >> 20) & 0xFF), 0xE28CCA00 | ((t >> 12) & 0xFF),
                             0xE5BCF000 | (t & 0xFFF))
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
    cls, recipe, lib, work = sys.argv[1:5]
    shift = int(sys.argv[5], 0) if len(sys.argv) > 5 else 0x40
    os.makedirs(work, exist_ok=True)
    name = os.path.basename(recipe).replace(".recipe", "")
    mlib = os.path.join(work, name + ".moved.so")
    at = moved(lib, mlib, shift)
    fails = 0
    res = subprocess.run(["java", "-cp", cls, "LpRecipe", "resolve", recipe, mlib], capture_output=True, text=True)
    if res.returncode != 0:
        print("FAIL resolve: " + res.stdout + res.stderr)
        return 1
    got = {int(a, 16): int(v, 16) for a, v in re.findall(r"(0x[0-9a-f]+) -> (0x[0-9a-f]+)", res.stdout)}
    for a, v in sorted(got.items()):
        want = a + shift if a >= at else a
        if v != want:
            print("FAIL %#x -> %#x, want %#x" % (a, v, want))
            fails += 1
    print("%s: %d addresses, %d moved by %#x, %d wrong" % (name, len(got), sum(1 for a in got if a >= at), shift, fails))
    # the same recipe with its addresses moved by hand, through the reference converter
    text = open(recipe).read()
    mv = lambda a: a + shift if (a & ~1) >= at else a
    lines = []
    for l in text.split("\n"):
        w = l.split("#", 1)[0].split()
        if not w or w[0] == "anchor":
            lines.append("" if w and w[0] == "anchor" else l)
            continue
        if w[0] in ("verify", "patch", "branch"):
            w[1] = "%#x" % mv(int(w[1], 0))
        elif w[0] == "rel32":
            w[3] = "%#x" % mv(int(w[3], 0))
        elif w[0] == "segment":
            pass
        lines.append(" ".join(w))
    hand = os.path.join(work, name + ".hand.recipe")
    open(hand, "w").write("\n".join(lines))
    a_out, h_out = os.path.join(work, name + ".lp.so"), os.path.join(work, name + ".hand.so")
    r1 = subprocess.run(["java", "-cp", cls, "LpRecipe", "apply", recipe, mlib, a_out], capture_output=True, text=True)
    here = os.path.dirname(os.path.abspath(__file__))
    r2 = subprocess.run([sys.executable, os.path.join(here, "recipe2file.py"), hand, mlib, h_out], capture_output=True, text=True)
    if r1.returncode != 0 or r2.returncode != 0:
        print("FAIL apply: " + r1.stdout + r1.stderr + r2.stdout + r2.stderr)
        return 1
    m1 = hashlib.md5(open(a_out, "rb").read()).hexdigest()
    m2 = hashlib.md5(open(h_out, "rb").read()).hexdigest()
    print("%s: LpRecipe %s, by hand %s: %s" % (name, m1, m2, "same" if m1 == m2 else "DIFFERENT"))
    return 0 if fails == 0 and m1 == m2 else 1


if __name__ == "__main__":
    sys.exit(main())
