"""gatetest.py <patched libCarPlayCore.so> <patched libiap2client.so>

SHIFT=<n>: the libraries are tools/recipemove_test.py copies with their code moved by n (the add-on gates,
applied by LpRecipe): every library address below is expected n further on; the segment stays.

Runs EPP's native gates (epp/native/gate, put in by tools/gatebuild.py) in a Thumb-2 CPU emulator
(Unicorn), from each hook site of the patched library, with fake /data/local/epp/state/<mod> files behind
the open/read/close syscalls. For each setting state it checks where the gate goes on, and that every
register, the stack pointer and the flags are as at the site, except what the site's own (stock or
mod) instructions define. The library is mapped at an odd base, so position independence is tested.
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
STATE = "/data/local/epp/state/"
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


def run(uc, site, stops, files):
    """enter at the site with known registers; returns (stop address, registers, cpsr, syscalls)"""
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
    seg = 0x30000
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
                # cp-climate's stub is entered exactly as from the site's old b.w
                same(name, init, regs, sp, cpsr, ())
                check(name, cpsr >> 28 == FLAGS >> 28, "flags %#x" % (cpsr >> 28))
                print("  ok   %-16s -> cp-climate" % name)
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
            print("  ok   %-16s -> %s" % (name, "cp-climate" if went_on else "stock"))
        if not failures:
            print("  ok   %#x (all cases)" % site)


def client(path):
    print("libiap2client gate:", path)
    uc = load(path)
    site, ret = m(0xA14E), m(0xA152)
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
client(sys.argv[2])
print("FAILED: %d" % failures if failures else "all gate tests passed")
sys.exit(1 if failures else 0)
