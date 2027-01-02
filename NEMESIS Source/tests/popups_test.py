#!/usr/bin/env python3
"""Every popup that something opens is in Popups.of, and every kind there is opened by something. Host only."""
from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PKG = ROOT / "manager" / "src" / "com" / "nemesis" / "manager"
# Whatever says "nemesis_mode" or one of these, up to the end of the statement: the kind is in there, by its name.
OPENS = {
    "manager": r'(?:"nemesis_mode"|\b(?:ask|popup|rate|adb|next|found)\()([^;]*);',
    "native": r'(?:"nemesis_mode"|\busb_(?:ask|confirm|notify)\()([^;]*);',
    "boot": r"--es nemesis_mode (\w+)",
}
FILES = {"manager": sorted(PKG.glob("*.java")), "native": [ROOT / "native" / "usb.c", ROOT / "native" / "queue.c"],
         "boot": [ROOT / "boot" / "compat.sh"]}
KIND = r"(?:confirm|feedback|health|first_run|result|update|reboot|install|pkg|up_to|wifi)_\w+|wipe2?|invalid|too_new|forbidden"


def main() -> None:
    opened: dict[str, str] = {}
    for where, how in OPENS.items():
        for f in FILES[where]:
            src = f.read_text(encoding="utf-8")
            said = " ".join(re.findall(how, src) + re.findall(r'\{"\w+", ("confirm_\w+")\}', src))
            kinds = [k for k in re.findall(r"\w+", said) if where == "boot"] or re.findall(r'"(\w+)"', said)
            for k in kinds:
                if re.fullmatch(KIND, k):
                    opened.setdefault(k, f.name)
    src = (PKG / "Popups.java").read_text(encoding="utf-8")
    known = re.findall(r'case "(\w+)":', src) + ["result_fail"]  # the default
    bad = [f"{n} ({where}) is not in Popups.of" for n, where in sorted(opened.items()) if n not in known]
    bad += [f"{n} is in Popups.of, but nothing opens it" for n in known if n not in opened]
    if bad:
        sys.exit("FAIL: " + "\n      ".join(bad))
    print(f"OK: {len(known)} kinds of popup")


if __name__ == "__main__":
    main()
