#!/usr/bin/env python3
"""Release facts for the workflows, from the tree itself.

  release_meta.py version             NEMESIS_VERSION from native/nemesis.h
  release_meta.py check-tag TAG       TAG must be v<NEMESIS_VERSION>
  release_meta.py changelog VERSION   the README's "### VERSION" changelog section (exit 1 if missing or empty)
  release_meta.py notes VERSION       release notes: the changelog section plus the Files list
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
HEADER = ROOT / "NEMESIS Source" / "native" / "nemesis.h"
README = ROOT / "README.md"


def version() -> str:
    m = re.search(r'#define NEMESIS_VERSION "([^"]+)"', HEADER.read_text(encoding="utf-8"))
    if not m:
        sys.exit(f"NEMESIS_VERSION not found in {HEADER}")
    if not re.fullmatch(r"\d+(\.\d+)*", m.group(1)):
        sys.exit(f"NEMESIS_VERSION {m.group(1)!r} is not dotted numbers")
    return m.group(1)


def changelog(ver: str) -> str:
    text = README.read_text(encoding="utf-8")
    start = re.search(r"^## \**Changelog\**\s*$", text, re.M)
    if not start:
        sys.exit("README.md has no '## Changelog' heading")
    sec = re.search(rf"^### {re.escape(ver)}\s*$", text[start.end():], re.M)
    if not sec:
        sys.exit(f"README.md changelog has no '### {ver}' section")
    body = text[start.end() + sec.end():]
    nxt = re.search(r"^#{2,3} ", body, re.M)
    body = (body[:nxt.start()] if nxt else body).strip()
    if not body:
        sys.exit(f"README.md changelog section '### {ver}' is empty")
    return body


def notes(ver: str) -> str:
    return (
        f"NEMESIS {ver}. See the [README changelog](https://github.com/xwtk/hmg_nemesis#changelog) "
        "for earlier versions.\n\n"
        "## Changes\n\n"
        f"{changelog(ver)}\n\n"
        "## Files\n\n"
        f"- `nemesis-update-{ver}.zip` + `NEMESIS.data`: update an installed NEMESIS from a USB stick, "
        "or from Manager › About › Check for Updates.\n"
        "- `nemesis-usb-update-package.7z`: first install through the USB update path "
        "(extract onto the stick root).\n"
        "- `ota_package.tar`: DSP OTA troubleshooter.\n"
        "- `sha256sums.txt`: SHA-256 of every file above.\n"
    )


def main(argv: list[str]) -> None:
    if argv[:1] == ["version"]:
        print(version())
    elif argv[:1] == ["check-tag"] and len(argv) == 2:
        want = "v" + version()
        if argv[1] != want:
            sys.exit(f"tag {argv[1]} does not match NEMESIS_VERSION (wanted {want})")
        print(want)
    elif argv[:1] == ["changelog"] and len(argv) == 2:
        print(changelog(argv[1]))
    elif argv[:1] == ["notes"] and len(argv) == 2:
        print(notes(argv[1]), end="")
    else:
        sys.exit(__doc__)


if __name__ == "__main__":
    main(sys.argv[1:])
