#!/usr/bin/env python3
"""Compile and run PkgState without Android: what a package's page shows in each state. Host only."""
from __future__ import annotations

import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PKG = ROOT / "manager" / "src" / "com" / "nemesis" / "manager"
RUN = ROOT / "tests" / "src" / "com" / "nemesis" / "manager" / "PkgStateRun.java"


def main() -> None:
    srcs = [PKG / "UpdateRule.java", PKG / "StoreList.java", PKG / "FeedbackRule.java", PKG / "PkgList.java", PKG / "PkgState.java", RUN]
    for s in srcs:
        if not s.is_file():
            print(f"FAIL: missing {s}", file=sys.stderr)
            sys.exit(1)
    with tempfile.TemporaryDirectory(prefix="nemesis-package-state-") as out:
        subprocess.check_call(["javac", "-source", "1.7", "-target", "1.7", "-d", out] + [str(s) for s in srcs])
        subprocess.check_call(["java", "-cp", out, "com.nemesis.manager.PkgStateRun"])


if __name__ == "__main__":
    main()
