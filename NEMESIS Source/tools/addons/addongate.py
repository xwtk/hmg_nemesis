"""addongate.py core|client <recipe> <lib> <out.recipe> <work dir>

EPP add-ons (CarPlay Ultra, EV Routing): adds the gates (addons/native-recipe/gate) to an HMG-API memory
recipe, so a patch that's always in the library only acts while its mod is loaded (its state file).
Unlike tools/gatebuild.py (EPP 3.2.x), every library address the gate code uses is a rel32 line, so
tools/recipelocate.py can anchor it and the recipe applies to other builds of the library.

core:   cp-climate's libCarPlayCore recipe. The gate code goes after cp-climate's segment; its four
        branches go to the gates instead, which go on to cp-climate's code (carplay_ultra=1) or run the
        site's stock instructions.
client: EV Routing's libiap2client recipe (one instruction). A segment with the gate is added past
        the library, and the site branches to it (ev_routing=1: version 2, else stock).

The result is a recipe for recipe2file.py. Needs clang and ld.lld (NDK's or the host's).
"""
import os
import re
import struct
import subprocess
import sys
from pathlib import Path

from elftools.elf.elffile import ELFFile

GATE = Path(__file__).resolve().parents[1] / "addons/native-recipe/gate"
ARM = ["--target=armv7a-linux-androideabi", "-mthumb", "-march=armv7-a", "-mfloat-abi=soft", "-Os", "-fPIC",
       "-ffreestanding", "-fno-builtin", "-fno-stack-protector", "-fno-unwind-tables",
       "-fno-asynchronous-unwind-tables", "-fomit-frame-pointer"]

# core: hook site -> (cp-climate stub offset in its segment, gate symbol)
CORE_SITES = {0x9c20: "gate_info", 0x12430: "gate_setup", 0x11718: "gate_stream", 0xaf10: "gate_command"}
CORE_STOCK = {0x9c20: "fff7ecfa", 0x12430: "dff8f007", 0x11718: "fb487844", 0xaf10: "81460028"}
FT_SITE, FT_STOCK = 0xa14e, "8df86560"


def run(*a):
    subprocess.run([str(x) for x in a], check=True)


def bl_target(b, at):
    hw1, hw2 = struct.unpack_from("<HH", b, at)
    if hw1 & 0xF800 != 0xF000 or hw2 & 0xD000 != 0xD000:
        raise SystemExit("%#x: not a Thumb BL" % at)
    s = (hw1 >> 10) & 1
    j1, j2 = (hw2 >> 13) & 1, (hw2 >> 11) & 1
    i1, i2 = 1 - (j1 ^ s), 1 - (j2 ^ s)
    off = (s << 24) | (i1 << 23) | (i2 << 22) | ((hw1 & 0x3FF) << 12) | ((hw2 & 0x7FF) << 1)
    if s:
        off -= 1 << 25
    return at + 4 + off


def load_top(b):
    e_phoff, = struct.unpack_from("<I", b, 0x1C)
    e_phentsize, e_phnum = struct.unpack_from("<HH", b, 0x2A)
    top = 0
    for i in range(e_phnum):
        p = struct.unpack_from("<8I", b, e_phoff + i * e_phentsize)
        if p[0] == 1:
            top = max(top, p[2] + p[5])
    return top


def link(kind, va, syms, work):
    work.mkdir(parents=True, exist_ok=True)
    clang = os.environ.get("CLANG", "clang")
    lld = os.environ.get("LLD", "ld.lld")
    run(clang, *ARM, "-I", GATE, "-c", GATE / "gate.c", "-o", work / "gate.o")
    run(clang, *ARM, "-I", GATE, "-c", GATE / (kind + ".S"), "-o", work / (kind + ".o"))
    (work / "gate.ld").write_text("""SECTIONS {
  . = %#x;
  .text : { *(.text*) *(.rodata*) }
  /DISCARD/ : { *(.ARM.exidx*) *(.ARM.attributes) *(.comment) *(.note*) }
}
""" % va)
    defs = []
    for k, v in syms.items():
        defs += ["--defsym", "%s=%#x" % (k, v)]
    run(lld, "-static", "--no-dynamic-linker", "-T", work / "gate.ld", *defs, "-o", work / "gate.elf",
        work / (kind + ".o"), work / "gate.o")
    e = ELFFile(open(work / "gate.elf", "rb"))
    for s in e.iter_sections():
        if s.name in (".data", ".bss", ".got", ".rel.dyn") and s["sh_size"]:
            raise SystemExit("gate has %s: it must be code only" % s.name)
    text = e.get_section_by_name(".text")
    if text["sh_addr"] != va:
        raise SystemExit("gate not at %#x" % va)
    sym = {s.name: s["st_value"] & ~1 for s in e.get_section_by_name(".symtab").iter_symbols() if s.name}
    return text.data(), sym


def rel32s(sym, syms, segva):
    """rel32 lines for the gate's library words (JUMP / LADR in common.S)"""
    out = []
    for name, v in sorted(sym.items(), key=lambda x: x[1]):
        m = re.match(r"rw_(\d+)_(\w+)$", name)
        if not m:
            continue
        base = sym["ra_%s_%s" % (m.group(1), m.group(2))] + 4
        out.append("rel32 %#x %#x %#x" % (v - segva, base - segva, syms[m.group(2)]))
    if not out:
        raise SystemExit("the gate code has no library words: not the add-on gate")
    return out


def main():
    kind, recipe, lib, out, work = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4], Path(sys.argv[5])
    lines = open(recipe).read().split("\n")
    b = open(lib, "rb").read()
    new = []
    if kind == "core":
        seg_i = [i for i, l in enumerate(lines) if l.startswith("segment ")][0]
        _, segva, seghex = lines[seg_i].split()
        segva, seg = int(segva, 0), bytes.fromhex(seghex)
        stubs = {}
        for l in lines:
            m = re.match(r"branch (\S+) (\S+)$", l)
            if m:
                stubs[int(m.group(1), 0)] = int(m.group(2), 0)
        if set(stubs) != set(CORE_SITES):
            raise SystemExit("cp-climate's branches aren't the four sites this gate knows: %s" % sorted(map(hex, stubs)))
        for site, stock in CORE_STOCK.items():
            if b[site:site + 4].hex() != stock:
                raise SystemExit("%#x: not the stock instruction" % site)
        info_call = bl_target(b, 0x9c20)
        syms = {
            "ON_INFO": segva + stubs[0x9c20] + 1, "ON_SETUP": segva + stubs[0x12430] + 1,
            "ON_STREAM": segva + stubs[0x11718] + 1, "ON_COMMAND": segva + stubs[0xaf10] + 1,
            "INFO_CALL": info_call | 1, "INFO_RET": 0x9c24 + 1,
            "SETUP_LIT": 0x12434 + 0x7F0, "SETUP_RET": 0x12434 + 1,
            "STREAM_LIT": 0x1171C + 0x3EC, "STREAM_PC": 0x1171E, "STREAM_RET": 0x1171C + 1,
            "COMMAND_RET": 0xAF14 + 1,
        }
        gva = segva + ((len(seg) + 3) & ~3)
        code, sym = link("core", gva, syms, work)
        full = seg + bytes(gva - segva - len(seg)) + code
        for i, l in enumerate(lines):
            if i == seg_i:
                new += rel32s(sym, syms, segva)
                l = "segment %#x %s" % (segva, full.hex())
            m = re.match(r"branch (\S+) (\S+)$", l)
            if m:
                site = int(m.group(1), 0)
                l = "branch %#x %#x" % (site, sym[CORE_SITES[site]] - segva)
            if l.startswith("id "):
                l = l + "-gated"
            new.append(l)
        new.insert(0, "# CarPlay Ultra (EPP add-on): cp-climate's recipe with its four branches through the"
                      " gate on state/cp-climate (tools/addongate.py core); info call %#x" % info_call)
    elif kind == "client":
        if b[FT_SITE:FT_SITE + 4].hex() != FT_STOCK:
            raise SystemExit("%#x: not the stock instruction" % FT_SITE)
        top = load_top(b)
        segva = (top + 0xFFFF) & ~0xFFFF
        syms = {"FT_RET": FT_SITE + 4 + 1}
        code, sym = link("client", segva, syms, work)
        for l in lines:
            if l.startswith("patch %#x " % FT_SITE) or l.startswith("patch 0x%x " % FT_SITE):
                continue
            m = re.match(r"verify (\S+) (\S+) (\S+) (\S+)$", l)
            if m and int(m.group(1), 0) == FT_SITE:
                l = "verify %s %s %s -" % (m.group(1), m.group(2), m.group(3))
            if l.startswith("id "):
                l = l + "-gated"
            new.append(l)
        new += rel32s(sym, syms, segva)
        new += ["segment %#x %s" % (segva, code.hex()), "branch %#x %#x" % (FT_SITE, sym["gate_ft"] - segva)]
        new.insert(0, "# EV Routing (EPP add-on): link-ft-v2 through the gate on state/egmp-carplay-ev-routing"
                      " (tools/addongate.py client)")
    else:
        raise SystemExit(__doc__)
    open(out, "w").write("\n".join(new).rstrip("\n") + "\n")
    print("%s: gate at %#x, %d bytes" % (out, sym.get("gate_info", sym.get("gate_ft")), len(code)))


if __name__ == "__main__":
    main()
