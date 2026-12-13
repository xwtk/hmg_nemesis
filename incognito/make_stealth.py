#!/usr/bin/env python3
"""Regenerate the incognito stealth OTA patch from a Gen5W unit tree.

The tree must contain the same layout as a kiasim unit pull:

    <tree>/app/HKMC_DMClient_OTA.odex
    <tree>/lib/libvdmscomo.so
    <tree>/lib/libvdmfumo.so

Run:

    python incognito/make_stealth.py --tree /path/to/tools/unit/tree

It writes the patched files to incognito/artifacts/.  Those files are
firmware-derived and are gitignored; the branch carries the recipe, not the
vendor binaries.

The DM read handlers are untouched.  Only the FUMO/SCOMO download+install path
is neutralized:
  - a/g.confirmDownload / confirmUpdate -> false
  - a/g.executeUpdate -> null
  - a/g.executeFwUpdate -> return
  - VdmScomoDpProxy.resumeDLSession / executeInstall -> bx lr
  - VdmFumoProxy.resumeDLSession / executeFwUpdate -> bx lr
"""
import argparse
import hashlib
import logging
import struct
import zlib
from pathlib import Path

logging.disable(logging.CRITICAL)

OUT = Path(__file__).resolve().parent / "artifacts"

# Dalvik: const/4 vA, #0 ; return vA / return-object v0 / return-void
PATCHES = {
    ("Lcom/hkmc/system/app/OTAClient/a/g;", "confirmDownload"): bytes.fromhex("12 01 0f 01"),
    ("Lcom/hkmc/system/app/OTAClient/a/g;", "confirmUpdate"): bytes.fromhex("12 01 0f 01"),
    ("Lcom/hkmc/system/app/OTAClient/a/g;", "executeUpdate"): bytes.fromhex("12 00 11 00"),
    ("Lcom/hkmc/system/app/OTAClient/a/g;", "executeFwUpdate"): bytes.fromhex("0e 00"),
}
BX_LR = bytes.fromhex("1e ff 2f e1")
LIB_PATCHES = {
    "libvdmscomo.so": (0x20E8C, 0x21E70),
    "libvdmfumo.so": (0x8A5C, 0x9130),
}


def patch_odex(src: Path) -> None:
    from androguard.core.dex import DEX

    b = bytearray(src.read_bytes())
    dex_off, dex_len = struct.unpack_from("<II", b, 8)
    db = bytearray(b[dex_off:dex_off + dex_len])
    dex = DEX(bytes(db))
    hit = set()
    for cls in dex.get_classes():
        for method in cls.get_methods():
            key = (cls.get_name(), method.get_name())
            repl = PATCHES.get(key)
            if not repl:
                continue
            code_off = method.get_code_off()
            if struct.unpack_from("<I", db, code_off + 12)[0] * 2 < len(repl):
                raise SystemExit(f"method too small: {key}")
            db[code_off + 16:code_off + 16 + len(repl)] = repl
            hit.add(key)
    if hit != set(PATCHES):
        raise SystemExit(f"missing methods: {set(PATCHES) - hit}")

    # The original signature is stale; rewrite it, then checksum over 12..end.
    db[12:32] = hashlib.sha1(bytes(db[32:])).digest()
    struct.pack_into("<I", db, 8, zlib.adler32(bytes(db[12:])) & 0xFFFFFFFF)
    struct.pack_into("<I", b, 36, zlib.adler32(bytes(db)) & 0xFFFFFFFF)
    b[dex_off:dex_off + dex_len] = db
    out = OUT / src.name
    out.write_bytes(b)
    print(f"{out.name}: {hashlib.md5(b).hexdigest()}")


def patch_lib(src: Path) -> None:
    b = bytearray(src.read_bytes())
    for off in LIB_PATCHES[src.name]:
        if b[off:off + 4] != bytes.fromhex("10 48 2d e9"):
            raise SystemExit(f"{src.name}: unexpected prologue at {off:#x}")
        b[off:off + 4] = BX_LR
    out = OUT / src.name
    out.write_bytes(b)
    print(f"{out.name}: {hashlib.md5(b).hexdigest()}")


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--tree", required=True, help="unit tree (contains app/ and lib/)")
    args = ap.parse_args()
    tree = Path(args.tree).expanduser().resolve()
    src_odex = tree / "app/HKMC_DMClient_OTA.odex"
    src_libs = [tree / "lib" / name for name in LIB_PATCHES]
    for p in [src_odex, *src_libs]:
        if not p.exists():
            raise SystemExit(f"missing firmware file: {p}")
    OUT.mkdir(exist_ok=True)
    patch_odex(src_odex)
    for src in src_libs:
        patch_lib(src)


if __name__ == "__main__":
    main()
