#!/usr/bin/env python3
"""Make the small USB template the release workflow needs, from a stock new_system_package_*.tar.

The USB installer keeps only the stock scaffold of the template (update.info, usb_news/...); this
writes just those members, so the result fits in a GitHub secret as base64.

usage: python3 .github/scripts/slim_usb_template.py new_system_package_XXX.tar slim.tar
       base64 < slim.tar | gh secret set NEMESIS_USB_TEMPLATE_B64 -R xwtk/hmg_nemesis
"""
from __future__ import annotations

import base64
import io
import sys
import tarfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "USB package path"))
sys.path.insert(0, str(ROOT / "NEMESIS Source" / "tools"))
from make_nemesis_installer import stock_members  # noqa: E402


def main() -> None:
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    src, dst = Path(sys.argv[1]), Path(sys.argv[2])
    members = stock_members(src)
    with tarfile.open(dst, "w", format=tarfile.GNU_FORMAT) as tar:
        for m, data in members:
            tar.addfile(m, io.BytesIO(data) if m.isreg() else None)
    size = len(base64.b64encode(dst.read_bytes()))
    print(f"wrote {dst}: {len(members)} members, {size} bytes as base64"
          + ("" if size < 48 * 1024 else " (over the 48 KB secret limit: use NEMESIS_USB_TEMPLATE_URL)"))


if __name__ == "__main__":
    main()
