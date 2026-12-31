#!/usr/bin/env python3
"""LinkRule on the host: whom the Manager trusts when the car's date is right or wrong. Makes its certificates with keytool."""
from __future__ import annotations

import shutil
import subprocess
import sys
import tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PKG = ROOT / "manager" / "src" / "com" / "nemesis" / "manager"
RUN = ROOT / "tests" / "src" / "com" / "nemesis" / "manager" / "LinkLogicRun.java"
CA = ["-ext", "bc:c", "-ext", "ku:c=keyCertSign"]
SERVER = ["-ext", "eku=serverAuth"]
HERE = ["-ext", "san=ip:127.0.0.1"]
OLD = ("2020/01/01 00:00:00", 9000)
GOOD = ("2026/12/27 00:00:00", 90)
LATER = ("2027/02/20 00:00:00", 90)

# name: issuer (None: itself), first day and days, extensions
CERTS = {
    "root": (None, OLD, CA),
    "other": (None, OLD, CA),
    "stranger": (None, OLD, CA),
    "self": (None, GOOD, SERVER + HERE),
    "middle": ("root", OLD, CA),
    "good": ("middle", GOOD, SERVER + HERE),
    "later": ("middle", LATER, SERVER + HERE),
    "ended": ("middle", ("2026/09/01 00:00:00", 90), SERVER + HERE),
    "client": ("middle", GOOD, ["-ext", "eku=clientAuth"] + HERE),
    "elsewhere": ("middle", GOOD, SERVER + ["-ext", "san=dns:example.com"]),
    "foreign": ("stranger", GOOD, SERVER + HERE),
    "laterforeign": ("stranger", LATER, SERVER + HERE),
    "sub": ("good", GOOD, SERVER + HERE),
}


def keytool(d: Path, name: str, *args: str, data: bytes | None = None) -> bytes:
    r = subprocess.run(["keytool", *args, "-keystore", str(d / f"{name}.jks"), "-storetype", "JKS", "-storepass", "nemesis"],
                       input=data, capture_output=True)
    if r.returncode:
        sys.exit("FAIL: keytool %s: %s" % (name, (r.stdout + r.stderr).decode(errors="replace")))
    return r.stdout


def make(d: Path, name: str) -> None:
    _, (start, days), ext = CERTS[name]
    keytool(d, name, "-genkeypair", "-alias", name, "-keypass", "nemesis", "-keyalg", "RSA", "-keysize", "2048",
            "-sigalg", "SHA256withRSA", "-dname", f"CN={name}", "-startdate", start, "-validity", str(days), *ext)


def sign(d: Path, name: str) -> None:
    by, (start, days), ext = CERTS[name]
    if by is None:
        return
    csr = keytool(d, name, "-certreq", "-alias", name, "-keypass", "nemesis")
    crt = keytool(d, by, "-gencert", "-alias", by, "-keypass", "nemesis", "-sigalg", "SHA256withRSA", "-rfc",
                  "-startdate", start, "-validity", str(days), *ext, data=csr)
    # Its own, then those over it
    above = b"" if CERTS[by][0] is None else keytool(d, by, "-exportcert", "-alias", by, "-rfc")
    over = by
    while CERTS[over][0] is not None:
        over = CERTS[over][0]
        if CERTS[over][0] is not None:
            above += keytool(d, over, "-exportcert", "-alias", over, "-rfc")
    root = keytool(d, over, "-exportcert", "-alias", over, "-rfc")
    keytool(d, name, "-importcert", "-noprompt", "-alias", name, "-keypass", "nemesis", data=crt + above + root)


def main() -> None:
    # The host's name is Android's to check: nothing in the Manager may take that over.
    for f in PKG.glob("*.java"):
        if "HostnameVerifier" in f.read_text():
            sys.exit(f"FAIL: {f.name} changes how a host's name is checked")
    out = Path(tempfile.mkdtemp(prefix="nemesis-link-logic-"))
    try:
        with ThreadPoolExecutor(4) as pool:
            list(pool.map(lambda n: make(out, n), CERTS))
        for name in CERTS:  # an issuer comes before what it signs
            sign(out, name)
        subprocess.check_call(["javac", "-source", "1.7", "-target", "1.7", "-d", str(out), str(PKG / "LinkRule.java"), str(RUN)])
        subprocess.check_call(["java", "-cp", str(out), "com.nemesis.manager.LinkLogicRun", str(out)])
    finally:
        shutil.rmtree(out, ignore_errors=True)


if __name__ == "__main__":
    main()
