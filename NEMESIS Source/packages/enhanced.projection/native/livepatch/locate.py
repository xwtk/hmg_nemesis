"""Find the nav_bridge patch sites of the 260507 EV6 libautoreceiver in another build of it.

Each site is found by the shortest byte window starting at it that is unique in the reference
library and occurs exactly once in the target. Exported sites must also agree with the target's
dynamic symbol table (same function, same offset).
usage: python3 -I locate.py <ref.so> <target.so>   -> prints JSON {site: target address}
"""
import json, re, subprocess, sys

# site -> (reference address, exported function containing it or None)
SITES = {
    "BRANCH": (0xB6818, "_ZN24NavigationStatusEndpoint12routeMessageEhtRK10shared_ptrI8IoBufferE"),
    "TURN": (0xA71C8, "_ZThn16_N25NavigationStatusCallbacks26navigationNextTurnCallbackERKSsiiS1_ii"),
    "DIST": (0xA7112, "_ZThn16_N25NavigationStatusCallbacks34navigationNextTurnDistanceCallbackEiii45NavigationNextTurnDistanceEvent_DistanceUnits"),
    "INIT": (0xA6BF8, None),
    "FINI": (0xA6BD8, None),
    "VERREQ": (0xB1A2E, "_ZN10Controller18sendVersionRequestEv"),
    "ISVALID": (0x144EFA, "_Z45NavigationStatus_NavigationStatusEnum_IsValidi"),
}
# Builds that inline the range init have no INIT body. The cave's s_prep leaves an empty short
# string, so appending [begin, end) to it is the same call: (obj, begin, end), same allocator.
FALLBACK = {"INIT": "_ZNSs9_M_appendEPKcS0_"}
NM = "arm-linux-gnueabihf-nm"
OBJDUMP = "arm-linux-gnueabihf-objdump"


def syms(path):
    out = subprocess.run([NM, "-D", "--defined-only", path], capture_output=True, text=True, check=True).stdout
    return {p[2]: int(p[0], 16) & ~1 for p in (l.split() for l in out.splitlines()) if len(p) == 3}


def count(buf, pat, limit=2):
    n, i = 0, buf.find(pat)
    while i >= 0 and n < limit:
        n, i = n + 1, buf.find(pat, i + 1)
    return n


def locate(ref_path, tgt_path):
    ref, tgt = open(ref_path, "rb").read(), open(tgt_path, "rb").read()
    rs, ts = syms(ref_path), syms(tgt_path)
    out, errs = {}, []
    for name, (addr, fn) in SITES.items():
        hit = None
        for n in range(8, 65, 2):  # thumb: halfword steps
            pat = ref[addr:addr + n]
            if count(ref, pat) != 1:
                continue
            c = count(tgt, pat)
            if c == 1:
                hit = tgt.find(pat)
            break  # the shortest unique window decides; longer ones only fit fewer builds
        if hit is None:
            # longer windows may still be unique in the target when the short one is not
            for n in range(8, 65, 2):
                pat = ref[addr:addr + n]
                if count(ref, pat) == 1 and count(tgt, pat) == 1:
                    hit = tgt.find(pat)
                    break
        if fn is not None and fn in rs and fn in ts:
            by_sym = ts[fn] + (addr - rs[fn])
            if hit is None and tgt[by_sym:by_sym + 4] == ref[addr:addr + 4]:
                hit = by_sym
            elif hit is not None and hit != by_sym:
                errs.append(f"{name}: bytes at {hit:#x}, symbol says {by_sym:#x}")
                continue
        if hit is None and FALLBACK.get(name) in ts:
            out[name] = ts[FALLBACK[name]]
            continue
        if hit is None:
            errs.append(f"{name}: not found")
            continue
        # same instructions (addresses aside) from the function start, so the registers the
        # cave reads at the branch hold the same values
        start = rs[fn] if fn in rs else addr
        if dis(ref_path, start, addr) != dis(tgt_path, hit - (addr - start), hit):
            errs.append(f"{name}: code at {hit:#x} differs from the reference")
            continue
        out[name] = hit
    return out, errs


BR = re.compile(r"(?:b|cbn?z)(?:eq|ne|cs|cc|hs|lo|mi|pl|vs|vc|hi|ls|ge|lt|gt|le)?(?:\.[nw])?$")
UNCOND = re.compile(r"b(?:\.[nw])?$")
MAXFN = 0x800


def dis(path, lo, site):
    """Normalized instructions from lo to the end of the function holding site. The library is
    stripped, so the end is the first unconditional exit past site with no branch beyond it."""
    out = subprocess.run([OBJDUMP, "-d", f"--start-address={lo:#x}", f"--stop-address={site + MAXFN:#x}", path],
                         capture_output=True, text=True, check=True).stdout
    ins = [m.groups() for m in (re.match(r"^\s+([0-9a-f]+):\t(?:[0-9a-f]{4}(?: [0-9a-f]{4})?\s+\t)?(\S+)\s*(.*)", l)
                                for l in out.splitlines()) if m]
    # every branch target in the window, so code reached only by a later backward branch is kept
    targets = {int(t.group(1), 16) for _, op, args in ins if BR.match(op)
               for t in [re.match(r"(?:\w+, )?([0-9a-f]+)\b", args)] if t}
    res, reach, dead = [], site, False
    for pc, op, args in ins:
        pc, l = int(pc, 16), args
        if dead and pc not in targets:
            continue  # literal pool between an exit and the next branch target
        dead = False
        res.append(re.sub(r"\b(?:0x)?[0-9a-f]{4,8}\b|<[^>]*>", "@", f"{op} {args}").strip())
        if op in ("tbb", "tbh"):
            break  # shortcut: jump tables end the compare; widen if a site ever sits past one
        t = re.match(r"(?:\w+, )?([0-9a-f]+)\b", args) if BR.match(op) else None
        if t and lo <= int(t.group(1), 16) < site + MAXFN:
            reach = max(reach, int(t.group(1), 16))
        exit_ = (UNCOND.match(op) and not (t and lo <= int(t.group(1), 16) <= pc)) or \
            (op == "bx" and args.startswith("lr")) or (op.startswith(("pop", "ldm")) and "pc}" in args) or "out of bounds" in l
        if exit_ or UNCOND.match(op):
            if pc >= reach:
                break
            dead = True
    return res


if __name__ == "__main__":
    out, errs = locate(sys.argv[1], sys.argv[2])
    print(json.dumps({k: hex(v) for k, v in out.items()}))
    for e in errs:
        print("ERROR", e, file=sys.stderr)
    sys.exit(1 if errs else 0)
