#!/usr/bin/env python3
"""Splice the 0x8006/0x8007 translator into libautoreceiver_infobank.so.

routeMessage returns -253 for every id other than 0x8003/0x8004/0x8005, and
MessageRouter turns that into an unexpected-message. The default arm of
routeMessage (the mvn.w at 0xb6818) becomes a branch into a new executable
LOAD segment. That segment parses NavigationState and NavigationCurrentPosition
and calls the existing next-turn and distance trampolines.

The new program headers sit at the same file offset and virtual address so
e_phoff still locates them from the ELF header.
"""

import os
import shlex
import struct
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
SRC_C = HERE / "nav_bridge.c"
SRC_S = HERE / "nav_bridge.S"
# NAV_CC="<clang> --target=armv7a-linux-androideabi21 -fuse-ld=lld" NAV_BINUTILS=<dir>/llvm- builds the
# cave with an NDK instead of GNU binutils (the unit's livepatch ships the bytes either way).
GCC = shlex.split(os.environ.get("NAV_CC", "arm-linux-gnueabihf-gcc"))
_BU = os.environ.get("NAV_BINUTILS", "arm-linux-gnueabihf-")
OBJDUMP = _BU + "objdump"
NM = _BU + "nm"
READELF = _BU + "readelf"

BRANCH_VMA = 0xB6818
BRANCH_OLD = bytes.fromhex("6ff0fc04")
# Android Auto sends NavigationState/NavigationCurrentPosition only to head
# units that request GAL 1.6 or newer; older requests get 0x8004/0x8005.
# Controller::sendVersionRequest: movs r6, #4 (the minor) -> #6.
# NavigationStatus_NavigationStatusEnum_IsValid: cmp r0, #2 -> #3, so the
# 1.6 REROUTING status reaches Java (which ignores it) instead of parsing as
# UNAVAILABLE.
# FN_TURN and FN_DIST in nav_bridge.S.
THUNKS = (0xA71C8, 0xA7112)
THUNK_SUB16 = bytes.fromhex("a0f11000")
BYTE_EDITS = (
    (0xB1A2E, bytes.fromhex("0426"), bytes.fromhex("0626")),
    (0x144EFA, bytes.fromhex("0228"), bytes.fromhex("0328")),
)
FINGERPRINT = (
    b"packages/apps/HKMC_GPM/jni/1.4.1/receiver-lib/src/NavigationStatusEndpoint.cpp"
)
PAGE = 0x1000
PHDR_SIZE = 32
PT_LOAD = 1
PT_PHDR = 6
PF_X = 1
PF_W = 2
PF_R = 4


def die(msg):
    raise SystemExit(f"patch_nav_bridge: {msg}")


def page_up(n):
    return (n + PAGE - 1) & ~(PAGE - 1)


def run(cmd):
    proc = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    if proc.returncode != 0:
        die(f"{' '.join(cmd)}\n{proc.stdout}")
    return proc.stdout


def encode_b_w(src, dst):
    off = dst - (src + 4)
    if off & 1 or off < -0x1000000 or off > 0xFFFFFF:
        die(f"branch {src:#x} -> {dst:#x} out of range")
    sign = (off >> 24) & 1
    i1 = (off >> 23) & 1
    i2 = (off >> 22) & 1
    imm10 = (off >> 12) & 0x3FF
    imm11 = (off >> 1) & 0x7FF
    j1 = (~(i1 ^ sign)) & 1
    j2 = (~(i2 ^ sign)) & 1
    hw1 = 0xF000 | (sign << 10) | imm10
    # Thumb-2 B.W: 11110 S imm10 | 10 J1 1 J2 imm11
    hw2 = 0x9000 | (j1 << 13) | (j2 << 11) | imm11
    return struct.pack("<HH", hw1, hw2)


def check_encoder():
    src, dst = BRANCH_VMA, 0x1C4120
    with tempfile.TemporaryDirectory() as td:
        td = Path(td)
        (td / "b.s").write_text(
            ".syntax unified\n.thumb\n.global _start\n_start:\nb.w 0x%x\n" % dst
        )
        (td / "b.ld").write_text(
            "SECTIONS {\n"
            "  . = 0x%x;\n"
            "  .text : { *(.text) }\n"
            "  /DISCARD/ : { *(.note*) *(.ARM.attributes) *(.comment) }\n"
            "}\n" % src
        )
        elf = td / "b.elf"
        run([
            *GCC, "-nostdlib", "-nostartfiles", "-Wl,--build-id=none",
            "-Wl,-T," + str(td / "b.ld"),
            "-o", str(elf), str(td / "b.s"),
        ])
        text, _addr, _size = elf_section(elf.read_bytes(), b".text")
        got = text[:4]
    want = encode_b_w(src, dst)
    if got != want:
        die(f"branch encoder {want.hex()} != gas {got.hex()}")


def elf_u16(buf, off):
    return struct.unpack_from("<H", buf, off)[0]


def elf_u32(buf, off):
    return struct.unpack_from("<I", buf, off)[0]


def parse_phdrs(buf):
    if buf[:4] != b"\x7fELF" or buf[4] != 1 or buf[5] != 1:
        die("not a little-endian ELF32")
    phoff = elf_u32(buf, 28)
    phentsize = elf_u16(buf, 42)
    phnum = elf_u16(buf, 44)
    if phentsize != PHDR_SIZE:
        die(f"phdr size {phentsize}")
    phdrs = []
    for i in range(phnum):
        off = phoff + i * PHDR_SIZE
        phdrs.append(struct.unpack_from("<IIIIIIII", buf, off))
    return phoff, phdrs


def elf_section(buf, name):
    shoff = elf_u32(buf, 32)
    shentsize = elf_u16(buf, 46)
    shnum = elf_u16(buf, 48)
    shstrndx = elf_u16(buf, 50)
    if shentsize < 40:
        die("bad section header size")
    str_off = shoff + shstrndx * shentsize
    strtab = elf_u32(buf, str_off + 16)
    for i in range(shnum):
        off = shoff + i * shentsize
        name_off = elf_u32(buf, off)
        end = buf.index(b"\0", strtab + name_off)
        if buf[strtab + name_off:end] == name:
            sh_addr = elf_u32(buf, off + 12)
            sh_offset = elf_u32(buf, off + 16)
            sh_size = elf_u32(buf, off + 20)
            return buf[sh_offset:sh_offset + sh_size], sh_addr, sh_size
    die(f"section {name!r} missing")


def nm_symbols(path):
    out = run([NM, "-n", str(path)])
    syms = {}
    for line in out.splitlines():
        parts = line.split()
        if len(parts) < 3:
            continue
        syms[parts[-1]] = int(parts[0], 16)
    return syms


def link_cave(code_vma):
    with tempfile.TemporaryDirectory() as td:
        td = Path(td)
        ld = td / "cave.ld"
        ld.write_text(
            "ENTRY(cave_entry)\n"
            "SECTIONS {\n"
            "  . = 0x%x;\n"
            "  .text : {\n"
            "    *(.text.cave)\n"
            "    *(.text*)\n"
            "    *(.rodata*)\n"
            "    *(.rodata.*)\n"
            "  }\n"
            "  /DISCARD/ : {\n"
            "    *(.ARM.exidx*)\n"
            "    *(.ARM.extab*)\n"
            "    *(.comment)\n"
            "    *(.note*)\n"
            "    *(.ARM.attributes)\n"
            "  }\n"
            "}\n" % code_vma
        )
        elf = td / "cave.elf"
        run([
            *GCC, "-Os", "-mthumb", "-march=armv7-a", "-mfloat-abi=soft", "-fPIC",
            "-ffreestanding", "-fno-stack-protector", "-fno-unwind-tables",
            "-fno-asynchronous-unwind-tables", "-fno-builtin",
            "-Wall", "-Wextra", "-Werror",
            "-nostdlib", "-nostartfiles",
            "-Wl,--no-undefined", "-Wl,--build-id=none",
            "-Wl,-z,max-page-size=0x1000", "-Wl,-T," + str(ld),
            "-o", str(elf), str(SRC_S), str(SRC_C),
        ])
        relocs = run([READELF, "-r", str(elf)])
        if "Relocation section" in relocs:
            die("cave has relocations; it would not survive being slid")
        blob, sh_addr, sh_size = elf_section(elf.read_bytes(), b".text")
        syms = nm_symbols(elf)
        return blob, sh_addr, sh_size, syms


def fill_table(blob, sh_addr, syms):
    blob = bytearray(blob)
    table = syms["table"]
    names = ("FN_TURN", "FN_DIST", "FN_INIT", "FN_FINI", "FN_BACK")
    off = table - sh_addr
    if off < 0 or off + 20 > len(blob):
        die("table is outside .text")
    for i, name in enumerate(names):
        target = syms[name]
        if target & 1 == 0:
            die(f"{name} is not a thumb address")
        struct.pack_into("<I", blob, off + 4 * i, (target - table) & 0xFFFFFFFF)
        got = (table + struct.unpack_from("<I", blob, off + 4 * i)[0]) & 0xFFFFFFFF
        if got != target:
            die(f"{name} table math")
    if blob[off + 20:off + 31] != b"navbridge1\0":
        die("navbridge1 marker missing")
    return bytearray(blob)


def host_test():
    with tempfile.TemporaryDirectory() as td:
        exe = Path(td) / "nav_test"
        run([
            "gcc", "-DHOST_TEST", "-std=c11", "-Wall", "-Wextra", "-Werror", "-O2",
            "-o", str(exe), str(SRC_C),
        ])
        print(run([str(exe)]).strip())


def patch(src, dst):
    stock = Path(src).read_bytes()
    if FINGERPRINT not in stock:
        die("library is not the 1.4.1 NavigationStatusEndpoint build")
    if stock[BRANCH_VMA:BRANCH_VMA + 4] != BRANCH_OLD:
        die("routeMessage default arm is not mvn.w r4, #252")
    for off, old, _new in BYTE_EDITS:
        if stock[off:off + len(old)] != old:
            die(f"unexpected bytes at {off:#x}")
    for off in THUNKS:
        if stock[off:off + 4] != THUNK_SUB16:
            die(f"callback thunk at {off:#x} is not sub.w r0, r0, #16")
    _phoff, phdrs = parse_phdrs(stock)
    if len(phdrs) != 8 or phdrs[0][0] != PT_PHDR:
        die("unexpected program headers")
    loads = [p for p in phdrs if p[0] == PT_LOAD]
    if len(loads) != 2 or loads[0][2] != 0 or loads[0][1] != 0:
        die("RX load is not identity-mapped at 0")
    # The state word lives in a new zero page appended to the end of the writable LOAD's memsz
    # (the loader maps it as bss); the cave segment then follows it.
    rw = loads[1]
    if not rw[6] & PF_W:
        die("second LOAD is not writable")
    cell_vma = page_up(rw[2] + rw[5])
    rw_memsz = cell_vma + 4 - rw[2]
    max_end = max(max(p[2] + p[5] for p in loads), cell_vma + 4)
    shoff = elf_u32(stock, 32)
    shend = shoff + elf_u16(stock, 46) * elf_u16(stock, 48)
    base = page_up(max(len(stock), max_end, shend))
    if base <= max_end:
        die("no virtual gap for the translator")
    code_vma = base + 9 * PHDR_SIZE
    blob, sh_addr, _sh_size, syms = link_cave(code_vma)
    if sh_addr != code_vma or syms.get("cave_entry") != code_vma:
        die(f"cave linked at {sh_addr:#x}, wanted {code_vma:#x}")
    blob = fill_table(blob, sh_addr, syms)
    struct.pack_into("<I", blob, syms["table"] - sh_addr + 32, (cell_vma - syms["table"]) & 0xFFFFFFFF)
    filesz = 9 * PHDR_SIZE + len(blob)
    if filesz > 2 * PAGE:
        die(f"translator segment is {filesz} bytes")
    branch = encode_b_w(BRANCH_VMA, code_vma)
    # Copy the eight headers, point PT_PHDR at the new table, and append a
    # load that contains both the headers and the translator.
    new_phdrs = [(p[:5] + (rw_memsz,) + p[6:]) if p == rw else p for p in phdrs]
    new_phdrs[0] = (PT_PHDR, base, base, base, 9 * PHDR_SIZE, 9 * PHDR_SIZE, PF_R, 4)
    new_phdrs.append((PT_LOAD, base, base, base, filesz, filesz, PF_R | PF_X, PAGE))
    table = b"".join(struct.pack("<IIIIIIII", *p) for p in new_phdrs)
    if len(table) != 9 * PHDR_SIZE:
        die("program header table size")
    out = bytearray(stock)
    out[28:32] = struct.pack("<I", base)
    out[44:46] = struct.pack("<H", 9)
    out[BRANCH_VMA:BRANCH_VMA + 4] = branch
    for off, _old, new in BYTE_EDITS:
        out[off:off + len(new)] = new
    if len(out) > base:
        die("segment overlaps the original file")
    out.extend(b"\0" * (base - len(out)))
    out.extend(table)
    out.extend(blob)
    # The original bytes stay put except the header fields and the branch.
    changed = [i for i, (a, b) in enumerate(zip(stock, out)) if a != b]
    allowed = set(range(28, 32)) | set(range(44, 46)) | set(range(BRANCH_VMA, BRANCH_VMA + 4))
    for off, _old, new in BYTE_EDITS:
        allowed |= set(range(off, off + len(new)))
    extra = [i for i in changed if i not in allowed]
    if extra:
        die(f"unexpected edits at {[hex(i) for i in extra[:8]]}")
    Path(dst).write_bytes(out)
    listing = run([READELF, "-l", "-W", str(dst)])
    if f"{base:x}" not in listing.lower():
        die("readelf did not show the new segment")
    dis = run([
        OBJDUMP, "-d", "--start-address=0xb6818", "--stop-address=0xb681c", str(dst),
    ])
    if f"{code_vma:x}" not in dis:
        die(f"branch did not land on the cave:\n{dis}")
    print(f"patched {dst} cave={code_vma:#x} bytes={len(blob)} segment={base:#x}")


def main():
    if len(sys.argv) != 3:
        die("usage: patch_nav_bridge.py STOCK.so OUT.so")
    check_encoder()
    host_test()
    patch(sys.argv[1], sys.argv[2])


if __name__ == "__main__":
    main()
