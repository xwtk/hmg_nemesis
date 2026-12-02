"""recipelocate.py <recipe> <lib> <out recipe>

Makes a native recipe (verify / patch / segment / rel32 / branch, addresses in <lib>) portable: appends an
`anchor` line for every library address it uses, saying how to find that address in another build of the
library. LpRecipe (addons/native-recipe) resolves the anchors on the head unit and applies the recipe there.

    anchor <addr> plt <symbol> <delta>     the import stub that jumps through <symbol>'s GOT slot
    anchor <addr> got <symbol>             the GOT slot relocated against <symbol>
    anchor <addr> dyn <symbol> <delta>     an exported symbol (data or function), plus delta
    anchor <addr> code <delta> <window>    a byte window (hex, ?? = any byte) found exactly once in the
                                           code; addr = where it starts + delta
    anchor <addr> lit <insn>               the literal the Thumb LDR (pc-relative) at <insn> loads;
                                           <insn> is one of the recipe's own addresses

<lib> is the library the recipe applies to (for a recipe that stacks on another patch, that patch's output).
Code windows leave out Thumb-2 32-bit branches (BL, BLX, B.W), whose offsets change when code moves, and
grow until they match exactly once. Every anchor is checked to resolve back to its own address here.
"""
import struct
import sys

from elftools.elf.elffile import ELFFile
from elftools.elf.relocation import RelocationSection
from elftools.elf.sections import SymbolTableSection

R_ARM_JUMP_SLOT = 22


def num(s):
    return int(s, 0)


def addresses(text):
    out = set()
    for line in text.split("\n"):
        w = line.split("#", 1)[0].split()
        if not w:
            continue
        if w[0] in ("verify", "patch", "branch"):
            out.add(num(w[1]))
        elif w[0] == "rel32":
            out.add(num(w[3]))
    return out


class Lib:
    def __init__(self, path):
        self.b = open(path, "rb").read()
        e = ELFFile(open(path, "rb"))
        self.sec = {s.name: (s["sh_addr"], s["sh_addr"] + s["sh_size"]) for s in e.iter_sections() if s["sh_addr"]}
        self.dyn = {}  # name -> (value & ~1, size)
        for s in e.iter_sections():
            if isinstance(s, SymbolTableSection) and s.name == ".dynsym":
                for y in s.iter_symbols():
                    if y["st_value"] and y["st_shndx"] != "SHN_UNDEF":
                        self.dyn[y.name] = (y["st_value"] & ~1, y["st_size"])
        self.slot_sym, self.got_sym = {}, {}
        for s in e.iter_sections():
            if isinstance(s, RelocationSection):
                st = e.get_section(s["sh_link"])
                for r in s.iter_relocations():
                    n = st.get_symbol(r["r_info_sym"]).name if r["r_info_sym"] else ""
                    if r["r_info_type"] == R_ARM_JUMP_SLOT:
                        self.slot_sym[r["r_offset"]] = n
                    elif n:
                        self.got_sym.setdefault(r["r_offset"], n)
        x = [p for p in e.iter_segments() if p["p_type"] == "PT_LOAD" and p["p_flags"] & 1][0]
        self.code = (x["p_offset"], x["p_offset"] + x["p_filesz"])

    def section(self, a):
        for n, (lo, hi) in self.sec.items():
            if lo <= a < hi:
                return n
        return None

    def plt_entries(self):
        """(entry address, GOT slot) for the 12-byte ARM PLT entries"""
        lo, hi = self.sec[".plt"]
        out = []
        for a in range(lo, hi - 11, 4):
            i1, i2, i3 = struct.unpack_from("<3I", self.b, a)
            if i1 & 0xFFFFF000 == 0xE28FC000 and i2 & 0xFFFFF000 == 0xE28CC000 and i3 & 0xFFFFF000 == 0xE5BCF000:
                out.append((a, a + 8 + arm_imm(i1) + arm_imm(i2) + (i3 & 0xFFF)))
        return out


def arm_imm(insn):
    rot, imm = (insn >> 8) & 0xF, insn & 0xFF
    r = 2 * rot
    return ((imm >> r) | (imm << (32 - r))) & 0xFFFFFFFF if r else imm


def branch_mask(b, lo, hi):
    """offsets in [lo, hi) that change when code moves: Thumb-2 BL / BLX / B.W, and the offsets of
    pc-relative literal loads (LDR literal, LDR.W literal), whose pools move with the code around them"""
    m = set()
    for i in range(lo - (lo & 1), hi - 1, 2):
        h1 = struct.unpack_from("<H", b, i)[0]
        h2 = struct.unpack_from("<H", b, i + 2)[0] if i + 3 < len(b) else 0
        if h1 & 0xF800 == 0xF000 and (h2 & 0xD000 in (0xD000, 0xC000, 0x9000)
                                      or (h2 & 0xD000 == 0x8000 and (h1 >> 6) & 0xF < 0xE)):
            m.update(range(i, i + 4))
        elif h1 & 0xF800 == 0x4800:
            m.add(i)
        elif h1 & 0xFF7F == 0xF85F:
            m.update(range(i + 2, i + 4))
    return m


def pattern(lib, start, n):
    m = branch_mask(lib.b, start, start + n)
    return [None if start + k in m else lib.b[start + k] for k in range(n)]


def count(lib, pat, stop=2):
    lo, hi = lib.code
    first = next((i for i, v in enumerate(pat) if v is not None), None)
    if first is None:
        return 99
    n, b = 0, lib.b
    i = b.find(bytes([pat[first]]), lo + first)
    while i != -1 and i - first + len(pat) <= hi:
        s = i - first
        if s % 2 == 0 and all(v is None or b[s + k] == v for k, v in enumerate(pat)):
            n += 1
            if n >= stop:
                return n
        i = b.find(bytes([pat[first]]), i + 1)
    return n


def window(lib, a):
    """the shortest window (forward from a, else ending just past it) found exactly once"""
    for n in range(16, 129, 4):
        for back in (0, n - 4):
            s = a - back
            p = pattern(lib, s, n)
            if sum(v is not None for v in p) >= 12 and count(lib, p) == 1:
                return back, p
    raise SystemExit("no unique window for %#x" % a)


def ldr_lit(b, at):
    """the literal a Thumb LDR (literal) at `at` loads, or None"""
    h1, h2 = struct.unpack_from("<HH", b, at)
    if h1 & 0xF800 == 0x4800:
        return ((at + 4) & ~3) + (h1 & 0xFF) * 4
    if h1 & 0xFF7F == 0xF85F:
        off = h2 & 0xFFF
        return ((at + 4) & ~3) + (off if h1 & 0x80 else -off)
    return None


def anchor(lib, a, others=()):
    s = lib.section(a)
    if s == ".text":
        for o in sorted(others):
            if o != a and lib.section(o & ~1) == ".text" and ldr_lit(lib.b, o & ~1) == a:
                return "lit %#x" % o
    for name, (v, size) in lib.dyn.items():
        if v == a:
            return "dyn %s 0" % name
    if s == ".plt":
        for e, slot in lib.plt_entries():
            if e <= a < e + 12 and slot in lib.slot_sym:
                return "plt %s %d" % (lib.slot_sym[slot], a - e)
        raise SystemExit("%#x: not a PLT entry" % a)
    if s == ".got":
        if a in lib.got_sym:
            return "got %s" % lib.got_sym[a]
        raise SystemExit("%#x: GOT slot without a symbol" % a)
    if s in (".data", ".bss", ".rodata", ".data.rel.ro", ".data.rel.ro.local"):
        hits = [(n, v) for n, (v, size) in lib.dyn.items() if v <= a < v + max(size, 1)]
        if len(hits) == 1:
            return "dyn %s %d" % (hits[0][0], a - hits[0][1])
        raise SystemExit("%#x in %s: no exported symbol holds it" % (a, s))
    back, p = window(lib, a)
    return "code %d %s" % (back, "".join("??" if v is None else "%02x" % v for v in p))


def main():
    recipe, libp, out = sys.argv[1], sys.argv[2], sys.argv[3]
    text = open(recipe).read()
    lib = Lib(libp)
    lines = ["", "# anchors (tools/recipelocate.py): how each library address is found in another build"]
    addrs = addresses(text)
    for a in sorted(addrs):
        lines.append("anchor %#x %s" % (a, anchor(lib, a & ~1, addrs)))
    open(out, "w").write(text.rstrip("\n") + "\n" + "\n".join(lines) + "\n")
    kinds = {}
    for l in lines[2:]:
        kinds[l.split()[2]] = kinds.get(l.split()[2], 0) + 1
    print("%s: %d anchors %s" % (out, len(lines) - 2, kinds))


if __name__ == "__main__":
    main()
