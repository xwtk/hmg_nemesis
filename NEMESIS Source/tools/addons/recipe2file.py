"""recipe2file.py <recipe> <in.so> <out.so> [--force-md5]

Turns an HMG-API memory recipe (hmgapi.engine.MemRecipe: verify / patch / segment / rel32 / branch)
into a patched library file, the way cp-climate's tools/build.py builds its file form: the segment is
appended as a PT_LOAD at its preferred address (file offset congruent to it), in place of the unused
PT_GNU_STACK program header, rel32 words are resolved against that address, and each branch is a
Thumb-2 b.w into the segment. Every verify region must hold its "before" bytes first, and its "after"
bytes (when the recipe gives them) once patched; nothing is written otherwise.
"""
import hashlib
import struct
import sys

PT_LOAD, PT_GNU_STACK = 1, 0x6474E551


def num(s):
    return int(s, 0)


def parse(text):
    r = {"verify": [], "patch": [], "rel32": [], "branch": [], "seg": None, "segva": None}
    for line in text.split("\n"):
        line = line.split("#", 1)[0].strip()
        if not line:
            continue
        w = line.split()
        if w[0] == "verify":
            r["verify"].append((num(w[1]), num(w[2]), w[3], w[4]))
        elif w[0] == "patch":
            r["patch"].append((num(w[1]), bytes.fromhex(w[2])))
        elif w[0] == "segment":
            r["segva"], r["seg"] = num(w[1]), bytearray(bytes.fromhex(w[2]))
        elif w[0] == "rel32":
            r["rel32"].append((num(w[1]), num(w[2]), num(w[3])))
        elif w[0] == "branch":
            r["branch"].append((num(w[1]), num(w[2])))
    return r


def bw(site, target):
    """Thumb-2 B.W (T4) at site to target (both addresses, site is the instruction)."""
    off = target - (site + 4)
    if off & 1 or not -(1 << 24) <= off < (1 << 24):
        raise SystemExit("branch %#x -> %#x out of range" % (site, target))
    s = 1 if off < 0 else 0
    imm = off & 0x1FFFFFF
    i1, i2 = (imm >> 23) & 1, (imm >> 22) & 1
    imm10, imm11 = (imm >> 12) & 0x3FF, (imm >> 1) & 0x7FF
    j1, j2 = (1 - i1) ^ s, (1 - i2) ^ s
    hw1 = 0xF000 | (s << 10) | imm10
    hw2 = 0x9000 | (j1 << 13) | (j2 << 11) | imm11
    return struct.pack("<HH", hw1, hw2)


def main():
    recipe, src, dst = sys.argv[1], sys.argv[2], sys.argv[3]
    r = parse(open(recipe).read())
    b = bytearray(open(src, "rb").read())
    if b[:4] != b"\x7fELF" or b[4] != 1:
        raise SystemExit("not a 32-bit ELF")
    for off, ln, before, _ in r["verify"]:
        if hashlib.md5(b[off:off + ln]).hexdigest() != before:
            raise SystemExit("verify %#x: not the bytes this recipe was made for" % off)
    e_phoff, = struct.unpack_from("<I", b, 0x1C)
    e_phentsize, e_phnum = struct.unpack_from("<HH", b, 0x2A)
    phdrs = [list(struct.unpack_from("<8I", b, e_phoff + i * e_phentsize)) for i in range(e_phnum)]
    # code segment at file offset 0 = vaddr 0: recipe offsets are addresses there
    first = [p for p in phdrs if p[0] == PT_LOAD][0]
    if first[1] != 0 or first[2] != 0:
        raise SystemExit("first PT_LOAD isn't at offset 0 / vaddr 0")
    for off, data in r["patch"]:
        b[off:off + len(data)] = data
    if r["seg"] is not None:
        segva, seg = r["segva"], r["seg"]
        top = max(p[2] + p[5] for p in phdrs if p[0] == PT_LOAD)
        if segva < top:
            raise SystemExit("segment %#x overlaps the library (ends at %#x)" % (segva, top))
        for so, anchor, lib in r["rel32"]:
            struct.pack_into("<i", seg, so, (lib - (segva + anchor) + (1 << 31)) % (1 << 32) - (1 << 31))
        stack = [i for i, p in enumerate(phdrs) if p[0] == PT_GNU_STACK]
        if not stack:
            raise SystemExit("no PT_GNU_STACK to stand in for the segment's PT_LOAD")
        align = 0x1000
        if "--file-at-vaddr" in sys.argv:  # build.py's layout: file offset = vaddr
            if len(b) > segva:
                raise SystemExit("library longer than the segment address")
            foff = segva
        else:
            foff = len(b)
            foff += (segva - foff) % align  # offset congruent to vaddr modulo the page size
        b += bytes(foff - len(b)) + bytes(seg)
        phdrs[stack[0]] = [PT_LOAD, foff, segva, segva, len(seg), len(seg), 5, align]  # R+X
        for i, p in enumerate(phdrs):
            struct.pack_into("<8I", b, e_phoff + i * e_phentsize, *p)
        for site, so in r["branch"]:
            b[site:site + 4] = bw(site, segva + so)
    for off, ln, _, after in r["verify"]:
        if after != "-" and hashlib.md5(b[off:off + ln]).hexdigest() != after:
            raise SystemExit("verify %#x: patched bytes aren't what the recipe expects" % off)
    open(dst, "wb").write(b)
    print("%s: md5 %s (%d bytes)" % (dst, hashlib.md5(b).hexdigest(), len(b)))


if __name__ == "__main__":
    main()
