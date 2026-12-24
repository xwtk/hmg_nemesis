#!/usr/bin/env python3
"""Build the USB NEMESIS *installation* package set (slim Option 2).

The stock HKMC system-package extractor is a dumb `tar -x` with cwd =
/storage/upgrade/ that honors `..` in member names (confirmed on the stock
tars: `./usb_news/../../../data/property/persist.sys.usb.config` lands at
/data/property/persist.sys.usb.config). We reuse the same mechanism — our
tars keep every innocuous stock member (`update.info`, `usb_news/*`) and
replace the one `persist.sys.usb.config` member with two path-traversal
members, in this order:

  ./usb_news/../../../data/local/tmp/nemesis/nemesis    native ELF (init runs this as the swverify service)
  ./usb_news/../../../data/app/NEMESIS-Installer.apk    Installer app (PM auto-scans /data/app/ on boot)

The tars no longer carry a copy of NEMESIS. The real payload is an ordinary
`type=update`, `id=nemesis.core` zip (tools/make_update_zip.py), written onto
the stick as a plain file `NEMESIS-core.zip`. The Installer app pokes
com.hkmc.misc on boot, init runs the staged binary, and `nemesis usb-install`
reads that zip from the stick and installs it through the shared `nemesis
update` path (verify MD5SUMS, ELF+run check, backup, atomic apply). Reading
the heavy payload in that stage — where the app owns the screen — lets the
user be told "do not remove the USB" with live status, instead of guessing
through the blind extraction stage.

The Installer comes last, so an extraction cut short leaves no app and so no
boot poke. No `troubleShooter` member, no self-extracting header — the stock
extractor itself does the writes. The reboot after extraction is the HKMC
flow's own; we do not arrange it.

Trigger: the Installer pokes `service call com.hkmc.misc 6 s16 <10-char>`;
transaction 6 reads an int equal to the s16 arg's length, so 10 ->
setSystem(10) sets persist.sys.swverify=nemesis. init.daudio.rc's
`on property:persist.sys.swverify=nemesis` then starts the oneshot root
service /data/local/tmp/nemesis/nemesis — the staged binary. `usb-install`
clears the trigger (the 11-char OFF path) and puts QuickBoot back as the
Installer noted it before its first poke (/storage/upgrade/NEMESISQB).

/data/local/tmp/ is 0771 shell:shell — the stock extractor (full-cap OTA root)
writes the staged binary there and init (full-cap) executes it. Runtime status
lives in /storage/upgrade/ (0777), which the app reads and the root binary writes.
"""

from __future__ import annotations

import argparse
import io
import subprocess
import sys
import tarfile
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent
SOURCE_ROOT = ROOT.parent / "NEMESIS Source"

ELF_PATH = SOURCE_ROOT / "native" / "nemesis"          # the full binary; also what the core zip installs
INSTALLER_APK = ROOT / "installer" / "NEMESIS-Installer.apk"
MAKE_UPDATE_ZIP = SOURCE_ROOT / "tools" / "make_update_zip.py"
# Verbatim ancillaries that sit on the USB stick alongside the tars (splash PNG
# and the RSA-signed tar list). Copied as-is; we do not regenerate them.
STICK_EXTRAS = ROOT / "installer" / "stick_extras"

# Stick matrix, including the SE product codes.
BRANDS = ["HMC", "KMC", "HMCSE", "KMCSE", "ECOHMC", "ECOHMCSE", "ECOKMC", "ECOKMCSE",
          "GENESIS", "GENESISSE", "ECOGENESIS", "ECOGENESISSE", "HYUNDAISE"]
REGIONS = ["USA", "CAN", "KOR", "MES", "BRA", "IDN", "IND", "JPN"]
VARIANTS = ["0000", "1000"]
VERSION = "V099.999.999999"

STAGE = "/data/local/tmp/nemesis"
# init.daudio.rc's swverify service runs exactly this path, so the staged binary IS the service.
BINARY_DEST = STAGE + "/nemesis"
INSTALLER_APK_DEST = "/data/app/NEMESIS-Installer.apk"
# The NEMESIS package the staged binary reads from the stick (native/install.c: USB_PKG_NAME).
CORE_ZIP_NAME = "NEMESIS-core.zip"
# Three `..` hops escape the extractor's cwd (/storage/upgrade/usb_news/) to /.
TRAVERSAL_PREFIX = "./usb_news/../../.."


def installer_build() -> str:
    """The Installer APK's CRC32, which its screen shows as its build."""
    return "%08x" % zlib.crc32(INSTALLER_APK.read_bytes()) if INSTALLER_APK.is_file() else "unknown"


def payload_members() -> list:
    """The two path-traversal data members, in the order the extractor should see them: the staged
    binary first, then the Installer, so an extraction cut short leaves no app and so no boot poke.
    The ELF is 0755, the APK 0644."""
    for p in (ELF_PATH, INSTALLER_APK):
        if not p.is_file():
            raise SystemExit(f"missing {p} - build it first")
    return [
        (f"{TRAVERSAL_PREFIX}{BINARY_DEST}",          ELF_PATH.read_bytes(), 0o755),
        (f"{TRAVERSAL_PREFIX}{INSTALLER_APK_DEST}",   INSTALLER_APK.read_bytes(), 0o644),
    ]


def build_core_zip(out: Path) -> Path:
    """Build NEMESIS-core.zip (the type=update core package) onto the stick, via make_update_zip.py."""
    dest = out / CORE_ZIP_NAME
    subprocess.run([sys.executable, str(MAKE_UPDATE_ZIP), "-o", str(dest)], check=True)
    if not dest.is_file():
        raise SystemExit("make_update_zip.py did not produce the core zip")
    return dest


def stock_members(template: Path):
    """The OTA scaffold the extractor expects (update.info, update_info, usb_news/*)
    as regular files and directories, verbatim. Dropped: the path-traversal member we
    replace (persist.sys.usb.config), a leftover troubleShooter, a reused payload, and
    navi-backup junk (NEgl* and the symlinks that escape the archive) that some firmware
    templates carry — it is not needed to install NEMESIS and only bloats the stick."""
    out = []
    with tarfile.open(template, "r") as tar:
        for m in tar.getmembers():
            base = m.name.rsplit("/", 1)[-1]
            if "/data/property/" in m.name or m.name == "troubleShooter":
                continue
            if m.name.startswith(TRAVERSAL_PREFIX):  # previous payload if reused
                continue
            if base.startswith("NEgl") or not (m.isreg() or m.isdir()):
                continue
            data = tar.extractfile(m).read() if m.isreg() else b""
            out.append((m, data))
    return out


def payload_dirs() -> list:
    """Directory members required before the payload members. The on-unit
    extractor does not create intermediate directories for a file member, so
    without an explicit entry for each of these, extraction fails with
    tfd open error on some stock templates that omit them."""
    return [
        ("./usb_news", 0o755),
        (f"{TRAVERSAL_PREFIX}{STAGE}", 0o755),
    ]


def write_tar(path: Path, stock: list, payload: list) -> None:
    """Write a stock-style tar: stock members verbatim, then the required
    directory members, then our payload members with traversal names. No
    troubleShooter, no self-extractor."""
    with tarfile.open(path, "w", format=tarfile.GNU_FORMAT) as tar:
        for m, data in stock:
            m2 = tarfile.TarInfo(name=m.name)
            m2.size, m2.mode, m2.mtime = m.size, m.mode, m.mtime
            m2.uid, m2.gid = m.uid, m.gid
            m2.uname, m2.gname = m.uname, m.gname
            m2.type, m2.linkname = m.type, m.linkname
            tar.addfile(m2, io.BytesIO(data) if m.isreg() else None)
        have = {m.name.rstrip("/") for m, _ in stock if m.isdir()}
        for name, mode in payload_dirs():
            if name in have:  # a template that is an earlier build already has it
                continue
            di = tarfile.TarInfo(name=name)
            di.type, di.mode, di.mtime = tarfile.DIRTYPE, mode, 0
            di.uid = di.gid = 1000
            di.uname = di.gname = "system"
            tar.addfile(di)
        for name, data, mode in payload:
            ti = tarfile.TarInfo(name=name)
            ti.size, ti.mode, ti.mtime = len(data), mode, 0
            ti.uid = ti.gid = 1000
            ti.uname = ti.gname = "system"
            tar.addfile(ti, io.BytesIO(data))


def _selfcheck(payload: list) -> None:
    """The payload is exactly the staged binary then the Installer, with the right traversal names."""
    assert len(payload) == 2, "payload must be the binary and the Installer only"
    names = [name for name, _, _ in payload]
    assert names[0].endswith("/data/local/tmp/nemesis/nemesis"), "the binary must be the swverify service path"
    assert names[1].endswith("/data/app/NEMESIS-Installer.apk"), "the Installer must be the last member"
    assert payload[0][1][:4] == b"\x7fELF", "the staged binary must be an ELF"


def _default_template() -> Path | None:
    """First stock tar we can find on a mounted removable-media root, if any.
    Covers WSL drive letters, Linux /media and /run/media, and macOS /Volumes."""
    roots = [Path("/mnt/d"), Path("/mnt/e"), Path("/mnt/f")]
    for parent in (Path("/media"), Path("/run/media"), Path("/Volumes")):
        try:
            if not parent.is_dir():
                continue
            for user in parent.iterdir():
                if user.is_dir():
                    if parent.name == "Volumes":
                        roots.append(user)
                    else:
                        for mount in user.iterdir():
                            if mount.is_dir():
                                roots.append(mount)
        except OSError:
            pass
    for root in roots:
        try:
            if not root.is_dir():
                continue
            for p in sorted(root.glob("new_system_package_*.tar")):
                return p
        except OSError:
            continue
    return None


def main() -> None:
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--template", type=Path, default=_default_template(),
                    help="stock new_system_package_*.tar to clone members from "
                         "(default: first match on any mounted removable-media root)")
    ap.add_argument("--out", required=True, type=Path, help="output directory (e.g. the USB root)")
    args = ap.parse_args()

    if args.template is None:
        raise SystemExit("no --template given and none found on any mounted removable-media root")

    payload = payload_members()
    _selfcheck(payload)
    stock = stock_members(args.template)
    args.out.mkdir(parents=True, exist_ok=True)

    print(f"  template {args.template.name} ({len(stock)} stock members)")
    print("  payload  " + " ".join(f"{name.rsplit('/', 1)[-1]}={len(data)}" for name, data, _ in payload))
    print(f"  installer build {installer_build()} (its screen shows it)")

    core = build_core_zip(args.out)
    print(f"  core zip {core.name} ({core.stat().st_size} bytes) — the NEMESIS payload, read from the stick")

    n = 0
    for brand in BRANDS:
        for region in REGIONS:
            for variant in VARIANTS:
                name = f"new_system_package_{brand}.{region}.{variant}.{VERSION}.tar"
                write_tar(args.out / name, stock, payload)
                n += 1
    print(f"Wrote {n} tars to {args.out}  ({len(BRANDS)} brands x {len(REGIONS)} regions x {len(VARIANTS)} variants)")

    extras = sorted(p for p in STICK_EXTRAS.iterdir() if p.is_file()) if STICK_EXTRAS.is_dir() else []
    for p in extras:
        (args.out / p.name).write_bytes(p.read_bytes())
    if extras:
        print(f"Copied {len(extras)} stick extras: {', '.join(p.name for p in extras)}")


if __name__ == "__main__":
    main()
