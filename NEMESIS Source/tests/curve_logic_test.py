#!/usr/bin/env python3
"""Compile and run Curve and Beam without Android. Host only."""
from __future__ import annotations

import subprocess
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRCS = [
    ROOT / "manager" / "src" / "com" / "nemesis" / "manager" / "Curve.java",
    ROOT / "manager" / "src" / "com" / "nemesis" / "manager" / "Beam.java",
    ROOT / "tests" / "src" / "com" / "nemesis" / "manager" / "CurveLogicRun.java",
]


def main() -> None:
    with tempfile.TemporaryDirectory(prefix="nemesis-curve-logic-") as out:
        subprocess.check_call(["javac", "-source", "1.7", "-target", "1.7", "-d", out] + [str(s) for s in SRCS])
        subprocess.check_call(["java", "-cp", out, "com.nemesis.manager.CurveLogicRun"])


if __name__ == "__main__":
    main()
