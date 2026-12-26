#!/usr/bin/env python3
"""Build a NEMESIS install zip from a package directory containing NEMESIS.data."""
from __future__ import annotations

import argparse
import re
import zipfile
from decimal import Decimal, InvalidOperation
from pathlib import Path

SHORT_MAX = 64
FAVICON_MAX = 256 * 1024
DETAIL_MAX = 256
VER_RE = re.compile(r"^\d+(\.\d+)*$")
SETTING_TYPES = ("checkbox", "choice", "multi", "slider", "number", "text", "app", "color", "info", "hidden",
                 "button", "heading", "page")
NO_VALUE = ("button", "heading", "page")
SETTING_FIELDS = ("key", "type", "title", "summary", "choices", "min", "max", "step", "unit", "hint", "secret", "page", "applies",
                  "button", "confirm", "default", "show-if", "pattern", "run")
ID_RE = re.compile(r"^[A-Za-z0-9_][A-Za-z0-9._-]{0,63}$")


def parse_ini(text: str) -> dict[tuple[str, str], str]:
    """Same rules as native/ini.c: a value starting with '"' may span lines,
    with \\" and \\\\ escapes; CRLF and lone CR become LF."""
    out: dict[tuple[str, str], str] = {}
    sec = ""
    i, n, line = 0, len(text), 1
    while i < n:
        while i < n and text[i] in " \t":
            i += 1
        if i >= n:
            break
        if text[i] in "\r\n":
            if text[i] == "\r" and i + 1 < n and text[i + 1] == "\n":
                i += 1
            i += 1
            line += 1
            continue
        j = i
        while j < n and text[j] not in "\r\n":
            j += 1
        if text[i] in "#;[":
            if text[i] == "[" and "]" in text[i:j]:
                sec = text[i + 1:text.index("]", i)].strip()
            i = j
            continue
        eq = text.find("=", i, j)
        if eq < 0:
            i = j
            continue
        key = text[i:eq].strip()
        k = eq + 1
        while k < n and text[k] in " \t":
            k += 1
        start = line
        if k < n and text[k] == '"':
            k += 1
            val = []
            while True:
                if k >= n:
                    raise ValueError(f"line {start}: unterminated quoted value")
                c = text[k]
                k += 1
                if c == '"':
                    break
                if c == "\\" and k < n and text[k] in '"\\':
                    c = text[k]
                    k += 1
                elif c == "\r":
                    if k < n and text[k] == "\n":
                        k += 1
                    c = "\n"
                    line += 1
                elif c == "\n":
                    line += 1
                val.append(c)
            value = "".join(val)
            while k < n and text[k] not in "\r\n":
                k += 1
            i = k
        else:
            value = text[k:j].strip()
            i = j
        if len(value.encode()) >= 1024:
            raise ValueError(f"line {start}: value too long")
        if key:
            out.setdefault((sec, key), value)
    return out


def spec_ok(spec: str) -> bool:
    if spec == "any":
        return True
    if spec[:2] in (">=", "<="):
        return bool(VER_RE.match(spec[2:]))
    if "-" in spec:
        lo, _, hi = spec.partition("-")
        return bool(VER_RE.match(lo) and VER_RE.match(hi))
    return bool(VER_RE.match(spec))


def script_ok(root: Path, rel: str) -> bool:
    return not rel.startswith("/") and ".." not in rel and (root / rel).is_file()


def spelled(pattern: str) -> int:
    """How long a pattern is once each {n} is written out, which is what the unit does with it."""
    parts, last = [0], 0
    for m in re.finditer(r"\\.|\[\^?\]?[^\]]*\]|\{(\d+)(?:,(\d*))?\}|.", pattern):
        if m.group(0) == "(":
            parts.append(0)
        elif m.group(1):
            n = int(m.group(2) or m.group(1))
            parts[-1] += last * (n - 1) if n > 1 else 0
            last *= max(n, 1)
        else:
            last = parts.pop() if m.group(0) == ")" and len(parts) > 1 else 1
            parts[-1] += last
    return sum(parts)


def check_setting(s: dict[str, str], by_key: dict[str, dict[str, str]], root: Path) -> list[str]:
    """What native/setting.c refuses, and a show-if= that can never hold. The format: examples/package-settings/README.md."""
    kind, key = s["type"], s.get("key", "")
    errors = []
    if not re.fullmatch(r"[A-Za-z0-9_][A-Za-z0-9_-]{0,31}", key) and (key or kind != "heading"):
        errors.append(f"bad or missing key={key!r}")
    if kind != "hidden" and not s.get("title", "").strip():
        errors.append("title= is missing")
    for field, limit in (("title", 64), ("summary", 256), ("unit", 16), ("hint", 64), ("button", 16), ("confirm", 256)):
        if len(s.get(field, "")) > limit:
            errors.append(f"{field} is {len(s[field])} characters (max {limit})")
    if s.get("applies", "now") not in ("now", "connect", "service", "restart"):
        errors.append(f"applies={s['applies']} is not now, connect, service or restart")
    if "page" in s and (kind == "page" or by_key.get(s["page"], {}).get("type") != "page"):
        errors.append(f"page={s['page']} is no page this can be on")
    if "show-if" in s:
        on = re.fullmatch(r"([^=!]+)!?=(.*)", s["show-if"])
        other = by_key.get(on.group(1)) if on else None
        if not other or other is s or other["type"] in NO_VALUE:
            errors.append(f"show-if={s['show-if']} does not name another setting's value")
        elif "choices" in other and not set(on.group(2).split("|")) <= {c.split(":")[0].strip() for c in other["choices"].split("|")}:
            errors.append(f"show-if={s['show-if']} is no choice of {on.group(1)}")
    default = s.get("default", "")
    if kind in ("choice", "multi", "color"):
        word = r"#[0-9a-fA-F]{6}" if kind == "color" else r"[^\s,=\":|]{1,63}"
        words = []
        for c in s.get("choices", "").split("|"):
            m = re.fullmatch(rf"\s*({word})\s*:(.*\S.*)", c)
            if m and len(m.group(2)) > 64:
                errors.append(f"the name of choice {m.group(1)} is {len(m.group(2))} characters (max 64)")
            elif m:
                words.append(m.group(1))
            else:
                errors.append(f"bad or missing choice {c!r}, want {'#rrggbb' if kind == 'color' else 'word'}:Name")
        if len(words) > 32 or len(set(words)) != len(words):
            errors.append("choices= has more than 32, or one twice")
        if default and not set(default.split(",") if kind == "multi" else [default]) <= set(words):
            errors.append(f"default={default} is not one of its choices")
        if kind == "multi" and not int(s.get("min", 0)) <= len(default.split(",") if default else []) <= int(s.get("max", 32)):
            errors.append(f"default={default} ticks fewer than min= or more than max=")
    elif kind == "checkbox" and default not in ("", "0", "1", "on", "off", "true", "false", "yes", "no"):
        errors.append(f"default={default} is not 1 or 0")
    elif kind in ("slider", "number"):
        try:
            lo, hi, step, val = (Decimal(s[f]) if s.get(f) else None for f in ("min", "max", "step", "default"))
        except InvalidOperation:
            return errors + ["min, max, step and default have to be numbers"]
        step = Decimal(1) if step is None else step
        if step <= 0 or step.as_tuple().exponent < -3:
            errors.append(f"bad step={step}")
        elif kind == "slider" and (lo is None or hi is None or lo >= hi or (hi - lo) % step):
            errors.append("a slider needs min= and max=, a whole number of steps apart")
        elif kind == "slider" and (hi - lo) / step > 1000:
            errors.append("a slider has at most 1000 steps, use a larger step= or a number")
        elif val is not None and ((lo is not None and val < lo) or (hi is not None and val > hi) or (val - (lo or 0)) % step):
            errors.append(f"default={default} does not fit it")
    if s.get("pattern"):
        if spelled(s["pattern"]) > 500:
            errors.append("pattern= is over 500 characters with its {} written out")
        if any(int(n) > 255 for n in re.findall(r"\d+", " ".join(re.findall(r"\{([\d,]+)\}", s["pattern"])))):
            errors.append("pattern= has a {} over 255")
        plain = re.sub(r"\[\^?\]?[^\]]*\]", "x", s["pattern"])
        if re.search(r"(?<!\\)(?:\\\\)*\\[A-Za-z]", plain):
            errors.append("pattern= has a \\ before a letter, which is only that letter on the unit: [0-9] for a digit")
        if re.search(r"^\||(?<!\\)[(|][|)]|(?<!\\)\|$", plain):
            errors.append("pattern= has an empty part, which the unit refuses: (a|b)? for (a|b|)")
    if kind == "button" and not script_ok(root, s.get("run", "")):
        errors.append(f"run={s.get('run', '')} is not a script in the package")
    return errors


def check_settings(kv: dict[tuple[str, str], str], root: Path, errors: list[str], warnings: list[str]) -> None:
    settings: dict[str, dict[str, str]] = {}
    for (sec, key), value in kv.items():
        if sec.startswith("setting."):
            settings.setdefault(sec, {})
            if value:
                settings[sec][key] = value
    by_key: dict[str, dict[str, str]] = {}
    for sec, s in settings.items():
        if not re.fullmatch(r"setting\.[0-9]{1,3}", sec) or int(sec[8:]) > 255:
            errors.append(f"[{sec}]: settings are numbered 0 to 255")
        if "type" not in s:
            errors.append(f"[{sec}] type= is missing")
        elif s.get("key") and by_key.setdefault(s["key"], s) is not s:
            errors.append(f"[{sec}] its key {s['key']} is there twice")
    for sec, s in settings.items():
        warnings += [f"[{sec}] {f}= is not known" for f in s if f not in SETTING_FIELDS]
        if s.get("type") in SETTING_TYPES:
            errors += [f"[{sec}] {e}" for e in check_setting(s, by_key, root)]
        elif "type" in s:
            warnings.append(f"[{sec}] type={s['type']} is not known, the Manager will not show it")
    warnings += [f"[settings] {f}= is not known" for sec, f in kv if sec == "settings" and f not in ("changed", "read", "receiver")]
    for field in ("changed", "read"):
        rel = kv.get(("settings", field))
        if rel and not script_ok(root, rel):
            errors.append(f"[settings] {field}={rel} is not a script in the package")


def validate(meta_path: Path) -> list[str]:
    """Returns warnings; raises SystemExit on errors the head unit would reject."""
    warnings: list[str] = []
    if meta_path.stat().st_size > 65536:
        raise SystemExit(f"{meta_path}: over 64 KB")
    try:
        kv = parse_ini(meta_path.read_bytes().decode("utf-8-sig"))
    except (UnicodeDecodeError, ValueError) as e:
        raise SystemExit(f"{meta_path}: {e}")

    def get(key: str) -> str | None:
        return kv.get(("nemesis", key))

    errors = []
    ver = get("version") or "1.0"
    if not VER_RE.match(ver):
        errors.append(f"bad version={ver}")
    pid = get("id") or ""
    if not ID_RE.match(pid) or ".." in pid:
        errors.append(f"bad or missing id={pid!r}")
    v11 = VER_RE.match(ver) and tuple(map(int, ver.split("."))) >= (1, 1)
    if v11:
        if get("types") is not None and get("type") is None:
            warnings.append("version=1.1 uses type=, not types=")
        if not get("type") and not get("types"):
            warnings.append("no type= given")
        for key in ("package-version", "short-desc"):
            if not get(key):
                warnings.append(f"{key}= is not set")
    elif any(get(k) is not None for k in ("type", "package-version", "short-desc", "depends", "os", "models")):
        warnings.append("1.1 keys present but version is not 1.1")
    # packages.db, services.db, a queue job and pkg-list keep these on one line, and some split it at bars
    def one_line(key: str, val: str | None, bar: bool = True) -> None:
        if val and ("\n" in val or "\r" in val):
            errors.append(f"{key} must be on one line")
        elif val and bar and "|" in val:
            errors.append(f"{key} cannot hold |")

    name = get("name") or ""
    if "\n" in name or "\r" in name:
        errors.append('name must be on one line (is its closing " missing?)')
    one_line("type", (get("type") or get("types")) if v11 else (get("types") or get("type")))
    one_line("favicon", get("favicon"))
    for i in range(32):
        for key in ("name", "kind", "path", "uid", "mode"):
            one_line(f"[service.{i}] {key}", kv.get((f"service.{i}", key)))
    pv = get("package-version")
    if pv and not VER_RE.match(pv):
        errors.append(f"package-version must be dotted numbers: {pv}")
    for key, limit in (("short-desc", SHORT_MAX), ("changelog", SHORT_MAX), ("detailed-desc", DETAIL_MAX)):
        val = get(key)
        if val is not None and len(val) > limit:
            errors.append(f"{key} is {len(val)} characters (max {limit})")
    for item in filter(None, (s.strip() for s in (get("depends") or "").split(","))):
        dep, _, spec = item.partition("@")
        dep, spec = dep.strip(), spec.strip() or "any"
        if not dep or not spec_ok(spec):
            errors.append(f"bad depends entry: {item}")
        elif dep == pid:
            errors.append("package depends on itself")
    fav = get("favicon")
    if fav:
        if not (VER_RE.match(ver) and tuple(map(int, ver.split("."))) >= (1, 2)):
            warnings.append("favicon= needs version=1.2")
        img = meta_path.parent / fav
        if fav.startswith("/") or ".." in fav or "\\" in fav:
            errors.append(f"favicon must be a path inside the package: {fav}")
        elif not img.is_file():
            errors.append(f"favicon file is missing: {fav}")
        elif img.stat().st_size > FAVICON_MAX:
            errors.append(f"favicon is {img.stat().st_size} bytes (max {FAVICON_MAX})")
    # a fingerprint porter pack (porter pack --fp / convert): NEMESIS before 1.3 would take it and fail at the port
    if any(meta_path.parent.rglob("delta/*.delta")) and not (VER_RE.match(ver) and tuple(map(int, ver.split("."))) >= (1, 3)):
        errors.append("a fingerprint porter pack (delta/*.delta) needs version=1.3")
    check_settings(kv, meta_path.parent, errors, warnings)
    if errors:
        raise SystemExit(f"{meta_path}: " + "; ".join(errors))
    return warnings


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("pkg_dir", type=Path)
    ap.add_argument("-o", "--output", type=Path, default=None)
    args = ap.parse_args()
    src = args.pkg_dir.resolve()
    meta = src / "NEMESIS.data"
    if not meta.is_file():
        raise SystemExit(f"missing {meta}")
    for w in validate(meta):
        print(f"warning: {meta}: {w}")
    out = args.output or (src.parent / f"{src.name}.zip")
    with zipfile.ZipFile(out, "w", compression=zipfile.ZIP_DEFLATED) as z:
        for p in sorted(src.rglob("*")):
            # native/ holds host-side sources for files/*.so; the unit has no compiler.
            # Dot paths (.git, .gitignore) are the package repository's, not the package's.
            parts = p.relative_to(src).parts
            if p.is_file() and parts[0] != "native" and not any(x.startswith(".") for x in parts):
                z.write(p, p.relative_to(src).as_posix())
    print(f"Wrote {out} ({out.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
