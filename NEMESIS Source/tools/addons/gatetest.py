"""gatetest.py <patched libCarPlayCore.so> [<patched libiap2client.so> <patched libiap2session.so>]

SHIFT=<n>: the libraries are movetest.py copies with their code moved by n: every library address below is expected n
further on. The caves are in the last LOAD, after its program headers.

Runs the caves (livepatch/) in a Thumb-2 CPU emulator (Unicorn), from each patched site of the library, with fake
/data/nemesis/epp/state/<name> files behind the open/read/close syscalls. For each setting state it checks where the cave
goes on, and that every register, the stack pointer and the flags are as at the site, except what the site's own (stock or
feature) instructions define. The library is mapped at an odd base, so position independence is tested.
"""
import os
import struct
import sys

from elftools.elf.elffile import ELFFile
from unicorn import Uc, UcError, UC_ARCH_ARM, UC_MODE_THUMB, UC_HOOK_CODE, UC_HOOK_INTR, UC_PROT_ALL
from unicorn.arm_const import *

BASE = 0x40123000          # load bias (page aligned, not 0)
STACK = 0x7F000000
SP0 = STACK + 0x80000
STATE = "/data/nemesis/epp/state/"
REGS = [UC_ARM_REG_R0 + i for i in range(13)] + [UC_ARM_REG_LR]
NAMES = ["r%d" % i for i in range(13)] + ["lr"]
FLAGS = 0xA0000000          # N=1 Z=0 C=1 V=0
failures = 0
S = int(os.environ.get("SHIFT", "0"), 0)


def m(a):
    return a + S


def load(path):
    e = ELFFile(open(path, "rb"))
    data = open(path, "rb").read()
    uc = Uc(UC_ARCH_ARM, UC_MODE_THUMB)
    top = max(s["p_vaddr"] + s["p_memsz"] for s in e.iter_segments() if s["p_type"] == "PT_LOAD")
    size = (top + 0xFFFF) & ~0xFFF
    uc.mem_map(BASE, size, UC_PROT_ALL)
    for s in e.iter_segments():
        if s["p_type"] == "PT_LOAD":
            uc.mem_write(BASE + s["p_vaddr"], data[s["p_offset"]:s["p_offset"] + s["p_filesz"]])
    uc.mem_map(STACK, 0x100000, UC_PROT_ALL)
    return uc


def cave(path):
    e = ELFFile(open(path, "rb"))
    s = [s for s in e.iter_segments() if s["p_type"] == "PT_LOAD"][-1]
    return s["p_vaddr"] + e.num_segments() * 32


def run(uc, site, stops, files, stack=None):
    """enter at the site with known registers (and the words {offset from sp: value} on the stack);
    returns (stop address, registers, cpsr, syscalls)"""
    calls = []
    state = {"fd": None}

    def intr(uc, intno, _):
        nr = uc.reg_read(UC_ARM_REG_R7)
        a0, a1, a2 = (uc.reg_read(UC_ARM_REG_R0), uc.reg_read(UC_ARM_REG_R1), uc.reg_read(UC_ARM_REG_R2))
        if nr == 5:  # open
            p = bytes(uc.mem_read(a0, 64)).split(b"\0")[0].decode()
            calls.append(("open", p, a1))
            state["text"] = files.get(p) if a1 == 0 else None
            r = 7 if state["text"] is not None else -2
            state["pos"] = 0
        elif nr == 3:  # read
            d = (state.get("text") or "").encode()[state.get("pos", 0):][:a2]
            uc.mem_write(a1, d)
            state["pos"] = state.get("pos", 0) + len(d)
            calls.append(("read", a0, a2))
            r = len(d)
        elif nr == 6:  # close
            calls.append(("close", a0))
            r = 0
        else:
            calls.append(("syscall?", nr))
            r = -38
        uc.reg_write(UC_ARM_REG_R0, r & 0xFFFFFFFF)

    hit = {}

    def code(uc, addr, size, _):
        if addr in stops:
            hit["at"] = addr
            uc.emu_stop()

    h1 = uc.hook_add(UC_HOOK_INTR, intr)
    h2 = uc.hook_add(UC_HOOK_CODE, code)
    init = [0x1000 + 0x111 * i for i in range(13)] + [0xDEAD0001]
    uc.reg_write(UC_ARM_REG_CPSR, FLAGS | 0x30)  # user mode, Thumb, first: SP and LR are banked per mode
    for r, v in zip(REGS, init):
        uc.reg_write(r, v)
    uc.reg_write(UC_ARM_REG_SP, SP0)
    uc.mem_write(SP0, bytes(0x100))
    for off, v in (stack or {}).items():
        uc.mem_write(SP0 + off, struct.pack("<I", v))
    try:
        uc.emu_start((BASE + site) | 1, 0, count=20000)
    except UcError as e:
        hit["error"] = str(e)
    uc.hook_del(h1)
    uc.hook_del(h2)
    regs = [uc.reg_read(r) for r in REGS]
    return hit, init, regs, uc.reg_read(UC_ARM_REG_SP), uc.reg_read(UC_ARM_REG_CPSR), calls


def check(name, cond, msg):
    global failures
    if not cond:
        failures += 1
        print("  FAIL %s: %s" % (name, msg))
    return cond


def same(name, init, regs, sp, cpsr, allow):
    ok = True
    for n, a, b in zip(NAMES, init, regs):
        if n in allow:
            continue
        ok &= check(name, a == b, "%s changed %#x -> %#x" % (n, a, b))
    ok &= check(name, sp == SP0, "sp %#x -> %#x" % (SP0, sp))
    return ok


def u32(uc, a):
    return struct.unpack("<I", bytes(uc.mem_read(a, 4)))[0]


def core(path):
    print("libCarPlayCore gates:", path)
    uc = load(path)
    seg = cave(path)
    on = {0x9c20: seg + 0x0, 0x12430: seg + 0x26, 0x11718: seg + 0x46, 0xaf10: seg + 0x74}
    off = {0x9c20: m(0x91FC), 0x12430: m(0x12434), 0x11718: m(0x1171C), 0xaf10: m(0xAF14)}
    f = STATE + "cp-climate"
    cases = [("loaded", {f: "loaded 1.2.2\n"}, True),
             ("off", {f: "off\n"}, False),
             ("missing", {}, False),
             ("failed", {f: "failed boom\n"}, False),
             ("short", {f: "load"}, False),
             ("other mod", {STATE + "egmp-carplay-ev-routing": "loaded 0.4.3\n"}, False)]
    for site in sorted(on):
        for label, text, want_on in cases:
            name = "%#x %s" % (site, label)
            stops = {BASE + on[site], BASE + off[site]}
            hit, init, regs, sp, cpsr, calls = run(uc, m(site), stops, text)
            if not check(name, "at" in hit, "never left the gate (%s)" % hit.get("error", "")):
                continue
            went_on = hit["at"] == BASE + on[site]
            check(name, went_on == want_on, "went %s" % ("on" if went_on else "off"))
            check(name, any(c[0] == "open" and c[1] == f for c in calls), "state not read: %s" % calls)
            if f in text:
                check(name, any(c[0] == "close" for c in calls), "fd not closed")
            if went_on:
                # CarPlay Ultra's stub is entered exactly as from the site's old b.w
                same(name, init, regs, sp, cpsr, ())
                check(name, cpsr >> 28 == FLAGS >> 28, "flags %#x" % (cpsr >> 28))
                print("  ok   %-16s -> CarPlay Ultra" % name)
                continue
            if site == 0x9c20:  # bl AirPlayCopyServerInfo: lr = return after the site
                same(name, init, regs, sp, cpsr, ("lr", "r12"))
                check(name, regs[13] == BASE + m(0x9c25), "lr %#x" % regs[13])
            elif site == 0x12430:  # ldr.w r0, [pc, #0x7f0]
                same(name, init, regs, sp, cpsr, ("r0",))
                check(name, regs[0] == u32(uc, BASE + m(0x12c24)), "r0 %#x" % regs[0])
                check(name, cpsr >> 28 == FLAGS >> 28, "flags %#x" % (cpsr >> 28))
            elif site == 0x11718:  # ldr r0, [pc, #0x3ec]; add r0, pc
                same(name, init, regs, sp, cpsr, ("r0",))
                want = (u32(uc, BASE + m(0x11b08)) + BASE + m(0x1171E)) & 0xFFFFFFFF
                check(name, regs[0] == want, "r0 %#x, want %#x" % (regs[0], want))
                check(name, cpsr >> 28 == FLAGS >> 28, "flags %#x" % (cpsr >> 28))
            elif site == 0xaf10:  # mov r9, r0; cmp r0, #0
                same(name, init, regs, sp, cpsr, ("r9",))
                check(name, regs[9] == init[0], "r9 %#x" % regs[9])
                z = (cpsr >> 30) & 1
                check(name, z == (1 if init[0] == 0 else 0), "Z after cmp r0, #0")
            print("  ok   %-16s -> %s" % (name, "CarPlay Ultra" if went_on else "stock"))
        if not failures:
            print("  ok   %#x (all cases)" % site)


def session(path):
    """libcarplayev.so's slots: empty, the stock prologue and on / 0x4300 ignored; filled, straight to what they say"""
    print("libiap2session cave:", path)
    uc, c = load(path), cave(path)
    f = ELFFile(open(path, "rb")).get_section_by_name(".dynsym")
    sym = {s.name: s for s in f.iter_symbols()}
    site = sym["iAP2SessionPacketMakePacketUsingParamListNew"]["st_value"] & ~1
    # as libcarplayev.so's NativeBridge.open does: follow the branch, read the header 24 bytes before
    hw1, hw2 = struct.unpack("<HH", bytes(uc.mem_read(BASE + site, 4)))
    s, j1, j2 = (hw1 >> 10) & 1, (hw2 >> 13) & 1, (hw2 >> 11) & 1
    off = (s << 24) | ((1 - (j1 ^ s)) << 23) | ((1 - (j2 ^ s)) << 22) | ((hw1 & 0x3FF) << 12) | ((hw2 & 0x7FF) << 1)
    entry = site + 4 + off - (s << 25)
    magic, version, stock, at, mutex, handle = struct.unpack("<3Ii2I", bytes(uc.mem_read(BASE + entry - 24, 24)))
    slots = entry - 24 + at
    rw = [g for g in ELFFile(open(path, "rb")).iter_segments() if g["p_type"] == "PT_LOAD" and g["p_flags"] & 2][0]
    check("session", (entry - 24, magic, version) == (c, 0x45564731, 4) and 16 <= stock - 1 <= 128 and stock & 1,
          "header %#x: %#x %d %#x" % (entry - 24, magic, version, stock))
    # what livepatch found in the stock code (MUTEX, HANDLE: the expected values, default 260507's)
    want = (int(os.environ.get("MUTEX", "0x45580"), 0), int(os.environ.get("HANDLE", "0xc"), 0))
    check("offsets", (mutex, handle) == want, "mutex %#x handle %#x, want %#x %#x" % (mutex, handle, *want))
    check("slots", rw["p_vaddr"] + rw["p_filesz"] <= slots and slots + 12 + 144 <= rw["p_vaddr"] + rw["p_memsz"] and slots % 4 == 0,
          "slots %#x and the table copy after them not in the writable LOAD's zeroed data" % slots)
    # the spare handler: id 0x4300, notify = the cave's availability (+ the load base, R_ARM_RELATIVE)
    h = sym["iAP2CtlHandleMsgFuncList"]["st_value"] + 33 * 24
    hid, notify = u32(uc, BASE + h + 4), u32(uc, BASE + h + 16)
    check("0x4300 entry", hid == 0x4300 and notify & 1 and c < notify < c + 0x200 and u32(uc, BASE + h - 24 + 4) == 0x5202,
          "id %#x notify %#x" % (hid, notify))
    uc.mem_map(0xDEAD0000, 0x1000, UC_PROT_ALL)
    hit, init, regs, sp, cpsr, _ = run(uc, notify & ~1, {0xDEAD0000}, {})
    check("0x4300 empty slot", hit.get("at") == 0xDEAD0000 and regs[0] == 0, "%s r0 %#x" % (hit, regs[0]))
    same("0x4300 empty slot", init, regs, sp, cpsr, ("r0", "r12"))
    uc.mem_write(BASE + slots + 4, struct.pack("<I", (BASE + 0x200) | 1))
    hit, init, regs, sp, cpsr, _ = run(uc, notify & ~1, {BASE + 0x200}, {})
    check("0x4300 filled slot", hit.get("at") == BASE + 0x200, "%s" % hit)
    same("0x4300 filled slot", init, regs, sp, cpsr, ("r12",))
    hit, init, regs, sp, cpsr, _ = run(uc, site, {BASE + site + 4}, {})
    check("empty slot", hit.get("at") == BASE + site + 4 and sp == SP0 - 36, "%s sp %#x" % (hit, sp))
    pushed = struct.unpack("<9I", bytes(uc.mem_read(SP0 - 36, 36)))
    check("empty slot", list(pushed) == init[4:12] + [init[13]], "pushed %s" % (pushed,))
    check("empty slot", [r for i, r in enumerate(regs) if i not in (4, 12)] == [r for i, r in enumerate(init) if i not in (4, 12)], "registers")
    hit, init, regs, sp, cpsr, _ = run(uc, entry + stock - 1, {BASE + site + 4}, {})
    check("stock entry", hit.get("at") == BASE + site + 4 and sp == SP0 - 36, "libcarplayev.so's way to the stock code: %s" % hit)
    target = BASE + 0x100
    uc.mem_write(BASE + slots, struct.pack("<I", target | 1))
    hit, init, regs, sp, cpsr, _ = run(uc, site, {target}, {})
    check("filled slot", hit.get("at") == target, "%s" % hit)
    same("filled slot", init, regs, sp, cpsr, ("r12",))
    group13(uc, sym, c)
    rg_table(path, sym, slots)
    skip(path, sym, slots)
    print("  ok   header, offsets, slots, empty slot, filled slot, 0x4300 entry, group 0x13, table copy, skipped parameters"
          if not failures else "  (failures)")


def rg_table(path, sym, slots):
    """iAP2StartSetRouteGuidanceControl's copy: the three functions use it (literal and count), it is made at the first packet
    or identification (whichever comes first) as the stock entries and parameters 4 and 5, and only once"""
    stock = sym["iAP2StartSetRouteGuidanceControl"]["st_value"]
    copy = slots + 12
    f = lambda n: sym[n]["st_value"] & ~1
    # (function, ldr, add rN, pc, count): offsets in the stock functions
    uses = [("iAP2ControlRouteSetStartGuidanceUpdateParam", 2, 6, 0x1a), ("iAP2ControlRouteSetComponentListParam", 0x4e, 0x5a, 0x54),
            ("iAP2ControlRouteStartGuidanceUpdate", 0x46, 0x50, 0x4e)]
    uc = load(path)
    for fn, ldr, add, cnt in uses:
        h = struct.unpack("<H", bytes(uc.mem_read(BASE + f(fn) + ldr, 2)))[0]
        a = struct.unpack("<H", bytes(uc.mem_read(BASE + f(fn) + add, 2)))[0]
        lit = ((f(fn) + ldr + 4) & ~3) + (h & 0xff) * 4
        target = (u32(uc, BASE + lit) + f(fn) + add + 4) & 0xFFFFFFFF
        check(fn, h & 0xF800 == 0x4800 and a & 0xFF78 == 0x4478 and (h >> 8 & 7) == (a & 7), "not ldr rN, [pc]; add rN, pc")
        check(fn, target == copy, "the literal gives %#x, the copy is at %#x (stock %#x)" % (target, copy, stock))
        check(fn, bytes(uc.mem_read(BASE + f(fn) + cnt, 1))[0] == 6, "count")
    want = bytes(uc.mem_read(BASE + stock, 96))
    for entry, where in (("group 0x13", None), ("packet", None)):
        uc = load(path)
        assert bytes(uc.mem_read(BASE + copy, 156 - 12)) == bytes(144)
        if entry == "group 0x13":
            fn = f("_Z38iAP2ControlIden_InitBeforeCreatePacketP20iAP2ControlSession_t") + 0x1E
            support = f("iAP2ControlIden_SetSupportFlagCtrlSessMsg")
            uc.hook_add(UC_HOOK_CODE, lambda uc, a, s, _: uc.reg_write(UC_ARM_REG_PC, uc.reg_read(UC_ARM_REG_LR)),
                        begin=BASE + support, end=BASE + support)
            uc.mem_map(0x1000, 0x1000, UC_PROT_ALL)
            site, stop = fn, BASE + fn + 4
        else:
            site = f("iAP2SessionPacketMakePacketUsingParamListNew")
            stop = BASE + site + 4
        hit, init, regs, sp, cpsr, _ = run(uc, site, {stop}, {})
        check(entry, hit.get("at") == stop, "didn't come back (%s)" % hit)
        got = bytes(uc.mem_read(BASE + copy, 144))
        check(entry, got[:96] == want, "the stock entries differ in the copy")
        e4, e5 = struct.unpack("<HHHHIIII", got[96:120]), struct.unpack("<HHHHIIII", got[120:144])
        check(entry, e4 == (0, 4, 12, 0, 0, 0, 0, 0) and e5 == (0, 5, 12, 0, 0, 0, 0, 0), "entries 4 and 5: %s %s" % (e4, e5))
        check(entry, bytes(uc.mem_read(BASE + stock, 96)) == want, "the stock table changed")
        same(entry, init, regs, sp + (36 if entry == "packet" else 0), cpsr, ("r12", "r0", "lr", "r4") if entry == "group 0x13" else ("r4", "r12"))
        # once: what the stock code does to the copy afterwards (used flags) stays
        uc.mem_write(BASE + copy, struct.pack("<H", 0))
        uc.mem_write(BASE + copy + 24, struct.pack("<H", 7))
        run(uc, site, {stop}, {})
        check(entry, struct.unpack("<HH", bytes(uc.mem_read(BASE + copy, 4)))[0] == 0 and
              struct.unpack("<H", bytes(uc.mem_read(BASE + copy + 24, 2)))[0] == 7, "made again")
    serializer(path, sym, f, copy)
    print("  ok   table copy: literals, counts, the entries, once")


def serializer(path, sym, f, copy):
    """the stock serializer (iAP2SessionPacketSetParamListArrayNew) over the copy, count 6, entries 1, 2, 4 and 5 used (the
    parcel from Java sets them): a bare 4-byte header each, in table order; with 4 and 5 not used (stock Java) only 1 and 2"""
    uc = load(path)
    site = f("iAP2SessionPacketMakePacketUsingParamListNew")
    run(uc, site, {BASE + site + 4}, {})            # makes the copy
    for n in ("iAP2InterfaceLogDebug", "iAP2InterfaceLogData", "iAP2InterfaceLogError", "iAP2InterfaceLogDump"):
        uc.hook_add(UC_HOOK_CODE, lambda uc, a, s, _: uc.reg_write(UC_ARM_REG_PC, uc.reg_read(UC_ARM_REG_LR)),
                    begin=BASE + f(n), end=BASE + f(n))
    buf, lookup, done = 0x7E000000, 0x7E001000, 0xDEAD0000
    uc.mem_map(buf, 0x2000, UC_PROT_ALL)
    uc.mem_map(done, 0x1000, UC_PROT_ALL)
    uc.mem_write(lookup, b"\x00\x99\x00\x22\x0a\x60\x00\x20\x70\x47")   # ldr r1, [sp]; movs r2, #0; str r2, [r1]; movs r0, #0; bx lr
    for used45 in (1, 0):
        for i, u in enumerate((0, 0, 1, 1, used45, used45)):          # entries in order: ids 0, 3, 1, 2, 4, 5
            uc.mem_write(BASE + copy + 24 * i, struct.pack("<H", u))
        sp = STACK + 0x80000
        uc.mem_write(sp, bytes(0x100))
        for off, v in enumerate((0x1234, 0, lookup | 1)):    # the context, 0 = write, the lookup
            uc.mem_write(sp + 4 * off, struct.pack("<I", v))
        uc.reg_write(UC_ARM_REG_CPSR, FLAGS | 0x30)
        uc.reg_write(UC_ARM_REG_SP, sp)
        uc.reg_write(UC_ARM_REG_LR, done | 1)
        for r, v in ((UC_ARM_REG_R0, BASE + copy), (UC_ARM_REG_R1, 6), (UC_ARM_REG_R2, buf), (UC_ARM_REG_R3, 0x100)):
            uc.reg_write(r, v)
        try:
            uc.emu_start((BASE + f("iAP2SessionPacketSetParamListArrayNew")) | 1, done, count=200000)
        except UcError as e:
            check("serializer", False, "emulation stopped: %s at pc %#x" % (e, uc.reg_read(UC_ARM_REG_PC)))
            return
        n = uc.reg_read(UC_ARM_REG_R0)
        want = b"".join(struct.pack(">HH", 4, i) for i in ((1, 2, 4, 5) if used45 else (1, 2)))
        check("serializer", bytes(uc.mem_read(buf, len(want))) == want and n == len(want),
              "wrote %d bytes %s, want %s" % (n, bytes(uc.mem_read(buf, max(n, 0))).hex(), want.hex()))


def skip(path, sym, slots):
    """the skip of an unknown parameter in iAP2SessionPacketParseParamListNew: slot 2 empty, the stock two instructions and on;
    filled, slot 2 called with (name, id, data, length) first, and every register the stock code reads kept"""
    fn = sym["iAP2SessionPacketParseParamListNew"]["st_value"] & ~1
    site = fn + 0x24A
    uc = load(path)
    stack = {0x2c: 0xA1A2A3A4, 0x4c: 77}
    hit, init, regs, sp, cpsr, _ = run(uc, site, {BASE + site + 4}, {}, stack)
    check("skip empty", hit.get("at") == BASE + site + 4, "didn't go on (%s)" % hit)
    check("skip empty", u32(uc, SP0) == init[0] and regs[1] == 0xA1A2A3A4, "str r0, [sp]; ldr r1, [sp, #0x2c] not done")
    same("skip empty", init, regs, sp, cpsr, ("r1", "r12"))
    seen = []
    handler = BASE + 0x200

    def entered(uc, a, s, _):
        seen.append([uc.reg_read(UC_ARM_REG_R0 + i) for i in range(4)] + [uc.reg_read(UC_ARM_REG_SP)])

    uc.mem_write(handler, b"\x70\x47")                  # bx lr
    uc.mem_write(BASE + slots + 8, struct.pack("<I", handler | 1))
    h = uc.hook_add(UC_HOOK_CODE, entered, begin=handler, end=handler)
    hit, init, regs, sp, cpsr, _ = run(uc, site, {BASE + site + 4}, {}, stack)
    uc.hook_del(h)
    check("skip filled", hit.get("at") == BASE + site + 4, "didn't come back (%s)" % hit)
    check("skip filled", len(seen) == 1 and seen[0][:4] == [init[7], init[0], init[10], 77],
          "slot 2 called with %s, want name r7 %#x, id %#x, data r10 %#x, length 77" % (seen, init[7], init[0], init[10]))
    check("skip filled", seen and seen[0][4] % 8 == 0, "sp %#x not 8-aligned at the call" % seen[0][4])
    check("skip filled", u32(uc, SP0) == init[0] and regs[1] == 0xA1A2A3A4, "stock instructions not done")
    same("skip filled", init, regs, sp, cpsr, ("r1", "r2", "r3", "r12"))   # the stock code sets them next
    check("skip filled", regs[13] == init[13], "lr %#x" % regs[13])
    parse(path, sym, slots)


def parse(path, sym, slots):
    """the stock iAP2SessionPacketParseParamListNew on a RouteGuidanceUpdate's parameters 22 to 26 (not in its 21-entry table),
    log calls stubbed: slot 2 is called once per parameter, in order, with the message's name and each one's data and length
    (the 4-byte header not included), and the function returns as the stock code does"""
    f = lambda n: sym[n]["st_value"] & ~1
    uc = load(path)
    for n in ("iAP2InterfaceLogDebug", "iAP2InterfaceLogData", "iAP2InterfaceLogError", "iAP2InterfaceLogDump"):
        uc.hook_add(UC_HOOK_CODE, lambda uc, a, s, _: uc.reg_write(UC_ARM_REG_PC, uc.reg_read(UC_ARM_REG_LR)),
                    begin=BASE + f(n), end=BASE + f(n))
    be16 = lambda v: struct.pack(">H", v)
    group = be16(5) + be16(0) + b"\x01" + be16(8) + be16(2) + struct.pack(">I", 350000)
    params = [(22, b"\x03"), (23, group), (24, struct.pack(">I", 40000)), (25, struct.pack(">I", 1)), (26, struct.pack(">I", 2))]
    data = b"".join(be16(4 + len(v)) + be16(i) + v for i, v in params)
    buf, namep, ctx, done = 0x7E000000, 0x7E001000, 0x7E002000, 0xDEAD0000
    uc.mem_map(buf, 0x4000, UC_PROT_ALL)
    uc.mem_map(done, 0x1000, UC_PROT_ALL)
    uc.mem_write(buf, data)
    uc.mem_write(namep, b"RouteGuidanceUpdate\0")
    got = []
    handler = BASE + 0x200
    uc.mem_write(handler, b"\x70\x47")

    def entered(uc, a, s, _):
        r = [uc.reg_read(UC_ARM_REG_R0 + i) for i in range(4)]
        got.append((bytes(uc.mem_read(r[0], 20)), r[1], bytes(uc.mem_read(r[2], r[3])), r[3]))

    uc.hook_add(UC_HOOK_CODE, entered, begin=handler, end=handler)
    uc.mem_write(BASE + slots + 8, struct.pack("<I", handler | 1))
    sp = STACK + 0x80000
    uc.mem_write(sp, bytes(0x100))
    # the caller's arguments: the table, its 21 entries, the packet and its length; on the stack the context, the name, the struct
    # callback (none), the notify flag (0: no notify packet) and a second one
    for off, v in enumerate((ctx, namep, 0, 0, 0)):
        uc.mem_write(sp + 4 * off, struct.pack("<I", v))
    uc.reg_write(UC_ARM_REG_CPSR, FLAGS | 0x30)
    uc.reg_write(UC_ARM_REG_SP, sp)
    uc.reg_write(UC_ARM_REG_LR, done | 1)
    for r, v in ((UC_ARM_REG_R0, BASE + sym["iAP2RouteGuidanceUpdatesList"]["st_value"]), (UC_ARM_REG_R1, 21),
                 (UC_ARM_REG_R2, buf), (UC_ARM_REG_R3, len(data))):
        uc.reg_write(r, v)
    try:
        uc.emu_start((BASE + f("iAP2SessionPacketParseParamListNew")) | 1, done, count=200000)
    except UcError as e:
        check("parse", False, "emulation stopped: %s at pc %#x" % (e, uc.reg_read(UC_ARM_REG_PC)))
        return
    check("parse", uc.reg_read(UC_ARM_REG_PC) == done and uc.reg_read(UC_ARM_REG_SP) == sp, "didn't return")
    want = [(b"RouteGuidanceUpdate\0", i, v, len(v)) for i, v in params]
    check("parse", got == want, "slot 2 calls:\n    %s\n  want\n    %s" % (got, want))
    if got == want:
        print("  ok   the stock parser calls slot 2 for parameters 22-26 with the name, data and length")


def group13(uc, sym, c):
    """InitBeforeCreatePacket: its two stock instructions, iAP2ControlIden_SetSupportFlagCtrlSessMsg(r4, 0x13, 1, 1), back"""
    fn = sym["_Z38iAP2ControlIden_InitBeforeCreatePacketP20iAP2ControlSession_t"]["st_value"] & ~1
    site = fn + 0x1E
    support = sym["iAP2ControlIden_SetSupportFlagCtrlSessMsg"]["st_value"] & ~1
    calls = []

    def setter(uc, a, s, _):  # stands in for the setter: records its arguments and returns
        calls.append([uc.reg_read(UC_ARM_REG_R0 + i) for i in range(5)])
        uc.reg_write(UC_ARM_REG_PC, uc.reg_read(UC_ARM_REG_LR))  # odd: stays Thumb

    h = uc.hook_add(UC_HOOK_CODE, setter, begin=BASE + support, end=BASE + support)
    uc.mem_map(0x1000, 0x1000, UC_PROT_ALL)  # r2 (0x1222 in run()): where str r5, [r2, #12] goes
    uc.mem_write(0x1222 + 12, b"\xff" * 4)
    hit, init, regs, sp, cpsr, _ = run(uc, site, {BASE + site + 4}, {})
    uc.hook_del(h)
    check("group 0x13", hit.get("at") == BASE + site + 4, "didn't come back to %#x (%s)" % (site + 4, hit))
    check("group 0x13", calls == [[init[4], 0x13, 1, 1, init[4]]], "calls %s" % calls)
    check("group 0x13", u32(uc, init[2] + 12) == init[5], "str r5, [r2, #12] not done")
    check("group 0x13", regs[0] == init[4], "r0 %#x, want r4" % regs[0])
    same("group 0x13", init, regs, sp, cpsr, ("r0", "r12", "lr"))


def client(path):
    print("libiap2client gate:", path)
    uc = load(path)
    site = int(os.environ.get("FT_SITE", "0xA14E"), 0)
    ret = site + 4
    site, ret = m(site), m(ret)
    f = STATE + "egmp-carplay-ev-routing"
    for label, text, version_reg in [("loaded", {f: "loaded 0.4.3-ioniq6.15.1\n"}, 9), ("off", {f: "off\n"}, 6),
                                     ("missing", {}, 6), ("failed", {f: "failed x\n"}, 6),
                                     ("other mod", {STATE + "cp-climate": "loaded 1.2.2\n"}, 6)]:
        name = "%#x %s" % (site, label)
        hit, init, regs, sp, cpsr, calls = run(uc, site, {BASE + ret}, text)
        if not check(name, hit.get("at") == BASE + ret, "didn't come back to %#x (%s)" % (ret, hit)):
            continue
        same(name, init, regs, sp, cpsr, ())
        check(name, cpsr >> 28 == FLAGS >> 28, "flags %#x" % (cpsr >> 28))
        stored = bytes(uc.mem_read(SP0 + 0x65, 1))[0]
        check(name, stored == init[version_reg] & 0xFF, "stored %#x, want r%d" % (stored, version_reg))
        print("  ok   %-16s -> strb r%d" % (name, version_reg))


core(sys.argv[1])
if len(sys.argv) > 2:
    client(sys.argv[2])
    session(sys.argv[3])
print("FAILED: %d" % failures if failures else "all gate tests passed")
sys.exit(1 if failures else 0)
