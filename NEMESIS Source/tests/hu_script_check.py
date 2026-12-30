#!/usr/bin/env python3
"""Host check of the head-unit shell scripts outside LivePatch packages: boot/, usb_bundle/, the
packages' and examples' bin/scripts/svc and the examples' NEMESIS.sh. With --built (after `make native
manager porter` and the OTA tar), the generated DSP OTA troubleShooter bootstrap instead.

Each script must parse under mksh (the unit's shell; bash -n when mksh is missing) and call only
commands the unit has: the BANNED list of tests/pkg_livepatch_check.py (hu-shell rules), plus
`mv` with an option (the unit's toolbox mv takes none).
usage: python3 tests/hu_script_check.py [--built]   (exit 1 on any problem)"""
from __future__ import annotations

import os
import re
import shutil
import subprocess
import sys
import tarfile
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tests"))
from pkg_livepatch_check import CMD  # noqa: E402  (same banned-command rule as the packages)

MV_OPT = re.compile(r"(?:^|[;&|(]|\bthen|\bdo|\belse|\$\()\s*mv\s+-[a-z]", re.M)
SHELL = shutil.which("mksh") or shutil.which("bash")
# On the stick but run on a PC (cross-checks against a system.ext4), not on the unit.
HOST_ONLY = {"usb_bundle/validate_system_tools.sh"}
COMMENT = re.compile(r"(^|\s)#.*$")


def source_scripts() -> list[Path]:
    out = sorted(ROOT.glob("boot/*.sh")) + sorted(ROOT.glob("usb_bundle/*.sh"))
    out += sorted(ROOT.glob("examples/*/NEMESIS.sh"))
    for sub in ("bin", "scripts", "svc"):
        out += sorted(p for p in ROOT.glob(f"packages/*/{sub}/*") if p.is_file())
        out += sorted(p for p in ROOT.glob(f"examples/*/{sub}/*") if p.is_file())
    return [p for p in out if (p.read_bytes()[:2] == b"#!" or p.suffix == ".sh")
            and str(p.relative_to(ROOT)) not in HOST_ONLY]


def built_scripts(tmp: Path) -> list[Path]:
    # The USB installer no longer ships a control script (the staged binary runs `nemesis usb-install`);
    # only the OTA troubleshooter still has a built shell script to check.
    out = []
    tar = ROOT.parent / "USB OTA troubleShooter path" / "out" / "ota_package_troubleshooter.tar"
    with tarfile.open(tar) as t:
        data = t.extractfile("troubleShooter").read()
    # The bootstrap is shell text up to its last `exec`; the ELF and APK are appended after it.
    cut = data.find(b"\x7fELF")
    p = tmp / "ota-troubleShooter.sh"
    p.write_bytes(data[:cut] if cut > 0 else data)
    out.append(p)
    return out


def strip_heredocs(text: str) -> str:
    """Certificate and file bodies written by quoted heredocs are data, not commands; so are comments
    (a `#` that starts a word: `$#` and `${#v}` stay)."""
    out, end = [], None
    for line in text.splitlines():
        if end is not None:
            if line == end:
                end = None
            out.append("")
            continue
        m = re.search(r"<<-?\s*'([A-Za-z_0-9]+)'", line)
        if m:
            end = m.group(1)
        out.append(COMMENT.sub(r"\1", line))
    return "\n".join(out)


def check(p: Path, label: str) -> list[str]:
    bad = []
    text = p.read_text(encoding="utf-8", errors="replace")
    body = strip_heredocs(text)
    for m in CMD.finditer(body):
        line = body.count("\n", 0, m.start()) + 1
        bad.append(f"{label}:{line}: calls `{m.group(1)}`, which the unit does not have")
    for m in MV_OPT.finditer(body):
        line = body.count("\n", 0, m.start()) + 1
        bad.append(f"{label}:{line}: mv with an option (the unit's mv takes none)")
    r = subprocess.run([SHELL, "-n", str(p)], capture_output=True, text=True)
    if r.returncode:
        bad.append(f"{label}: does not parse under {os.path.basename(SHELL)}: {r.stderr.strip()}")
    return bad


def main() -> int:
    built = "--built" in sys.argv[1:]
    bad, n = [], 0
    with tempfile.TemporaryDirectory() as td:
        # --built after a plain run (make test-hooks): the sources are not checked twice
        if built:
            items = [(p, f"(generated) {p.name}") for p in built_scripts(Path(td))]
        else:
            items = [(p, str(p.relative_to(ROOT))) for p in source_scripts()]
        for p, label in items:
            n += 1
            bad += check(p, label)
    for b in bad:
        print("FAIL", b)
    print(f"{n} head-unit scripts checked with {os.path.basename(SHELL)}, {len(bad)} problem(s)")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
