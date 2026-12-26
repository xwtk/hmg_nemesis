#!/usr/bin/env python3
"""OTA package placing bootstrap script at /storage/upgrade/troubleShooter.

Device-tested MAP_PREPARE order (OTAUA_FAIL logs):
  1. bg_ota_pre_descrypt_files (hash misses are non-fatal)
  2. run_bg_troubleShooter  -> execl /storage/upgrade/troubleShooter
  3. _bg_validation_function -> ota_info missing -> 684

Single regfile member troubleShooter (no symlink pair). Self-extractor:
shell header, then raw ELF + Manager APK + porter.jar, each starting on a 4 KB
boundary. Does not patch any stock APK.
"""

from __future__ import annotations

import io
import sys
import tarfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
SOURCE_ROOT = ROOT.parent / "NEMESIS Source"
sys.path.insert(0, str(SOURCE_ROOT / "tools"))
from common import cacerts_heredocs  # noqa: E402

OUT = ROOT / "out" / "ota_package_troubleshooter.tar"
MEMBER = "troubleShooter"
TOAST_ACTION = "com.hkmc.intent.action.TOAST"
TOAST_MSG_EXTRA = "com.hkmc.intent.extra.TOAST_MESSAGE"
TOAST_POPUP_EXTRA = "com.hkmc.intent.extra.TOAST_POPUPSHOWING"
ENG_PKG = "com.hkmc.system.app.engineering"

ELF_PATH = SOURCE_ROOT / "native" / "nemesis"
APK_PATH = SOURCE_ROOT / "manager" / "NEMESIS.apk"
RECOVERY_PATH = SOURCE_ROOT / "boot" / "install-recovery.sh"
QB_HOOK_PATH = SOURCE_ROOT / "boot" / "qb_hook.sh"
CACERTS_DIR = SOURCE_ROOT / "boot" / "cacerts"
PORTER_PATH = SOURCE_ROOT / "out" / "porter.jar"  # LivePatch dex engine (make porter)
COMPAT_PATH = SOURCE_ROOT / "boot" / "compat.sh"  # units NEMESIS 1.17+ refuses


def bootstrap_script(elf_skip: int, elf_len: int, apk_skip: int, apk_len: int,
                     recovery: str, qb_hook: str, cacerts: str,
                     por_skip: int = 0, por_len: int = 0, por_out: str = "") -> str:
    porter = porter_place = ""
    if por_len:
        porter = f"""mkdir -p /data/nemesis/livepatch/engine
if ! extract_blob /data/nemesis/livepatch/engine/porter.jar {por_skip} {por_len}; then
    fail "the LivePatch engine could not be staged"
fi
if ! has_size /data/nemesis/livepatch/engine/porter.jar.new "{por_len}"; then
    fail "the LivePatch engine copied short"
fi
chmod 644 /data/nemesis/livepatch/engine/porter.jar.new
"""
        # in place only once the new binary is: a binary that cannot go in keeps its own engine
        porter_place = f"""if ! mv /data/nemesis/livepatch/engine/porter.jar.new /data/nemesis/livepatch/engine/porter.jar; then
    fail "the LivePatch engine could not be put in place"
fi
echo {por_out} > /data/nemesis/livepatch/engine/porter.out
"""
    recovery_size = len(recovery.encode("utf-8"))
    return f"""#!/system/bin/sh
# execl'd from /storage/upgrade/troubleShooter during OTA MAP_PREPARE (before ota_info check).
export PATH=/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin
export LD_LIBRARY_PATH=/vendor/lib:/system/lib

SELF="$0"
ELF_SKIP={elf_skip}
ELF_LEN={elf_len}
APK_SKIP={apk_skip}
APK_LEN={apk_len}

# The size comes out of ls -l rather than stat: ls is what the repo's own
# unit-side diagnostics already use (usb_bundle/diag_nemesis.sh), and stat's
# presence on the unit is unverified. The size is its own field in ls -l, so this
# works whatever the date format. An empty, short or doubled file is rejected
# here - an empty file still "runs", as an empty shell script exiting 0, so a run
# test cannot reject it alone.
has_size() {{
    for _w in $(ls -l "$1" 2>/dev/null); do
        if [ "$_w" = "$2" ]; then
            return 0
        fi
    done
    return 1
}}

# Stages the slice at "$_dest.new" and verifies it. The caller renames it into
# place once everything is staged, so a destination is never removed before its
# replacement exists. Returns non-zero if the copy was short.
extract_blob() {{
    _dest="$1"
    _skip="$2"
    _len="$3"
    _tmp="/data/nemesis/.extract.$$"
    _new="$_dest.new"
    _n=$((_len / 4096))
    _rest=$((_len % 4096))
    # Slice the concatenated payload; never dd onto a live /system path. Each part
    # starts on a 4 KB boundary: whole 4 KB blocks, then the rest byte by byte.
    rm -f "$_tmp"
    if [ "$_n" -gt 0 ]; then
        dd if="$SELF" of="$_tmp" bs=4096 skip=$((_skip / 4096)) count="$_n" 2>/dev/null
    fi
    if [ "$_rest" -gt 0 ]; then
        dd if="$SELF" bs=1 skip=$((_skip + _n * 4096)) count="$_rest" 2>/dev/null >> "$_tmp"
    fi
    # dd exits 0 on a short read, so compare against the length we asked for.
    if ! has_size "$_tmp" "$_len"; then
        rm -f "$_tmp" "$_new"
        return 1
    fi
    if ! cp -f "$_tmp" "$_new" 2>/dev/null; then
        rm -f "$_tmp" "$_new"
        return 1
    fi
    rm -f "$_tmp"
    return 0
}}

# What this run staged and has not put in place.
drop_staged() {{
    rm -f "/data/nemesis/.extract.$$" /data/nemesis/livepatch/engine/porter.jar.new 2>/dev/null
    rm -f /system/xbin/nemesis.new 2>/dev/null
    rm -f /system/app/NEMESIS.apk.new 2>/dev/null
    rm -f /system/etc/install-recovery.sh.new 2>/dev/null
}}

# Announce the failure, leave /system as it was, and clean up this insertion.
# Same shape as the compat refusal below: no reboot, so the unit stays usable.
fail() {{
    drop_staged
    am broadcast -a {TOAST_ACTION} \\
      -e {TOAST_MSG_EXTRA} "NEMESIS: $1" \\
      --ez {TOAST_POPUP_EXTRA} true 2>&1 || true
    sync
    cat > /data/nemesis/ota-finish.sh << 'END'
#!/system/bin/sh
sleep 5
rm -rf /storage/upgrade/*
sync
END
    chmod 755 /data/nemesis/ota-finish.sh
    exec /data/nemesis/ota-finish.sh
}}

mkdir -p /data/nemesis /data/nemesis/apps /data/local/tmp/nemesis

am start -n {ENG_PKG}/.EngineeringModeMainActivity >/dev/null 2>&1 || true
sleep 1
am broadcast -a {TOAST_ACTION} \\
  -e {TOAST_MSG_EXTRA} "Welcome to NEMESIS." \\
  --ez {TOAST_POPUP_EXTRA} true 2>&1 || true

# ---- boot/compat.sh: units NEMESIS 1.17+ must not be installed on
{{compat}}
if ! nemesis_compat; then
    sleep 2
    nemesis_compat_popup "$NEMESIS_COMPAT_MSG"
    # nothing changed; the OTA stops here (its validation fails), its files go from /data
    cat > /data/nemesis/ota-finish.sh << 'END'
#!/system/bin/sh
sleep 5
rm -rf /storage/upgrade/*
sync
END
    chmod 755 /data/nemesis/ota-finish.sh
    exec /data/nemesis/ota-finish.sh
fi

sleep 2
am broadcast -a {TOAST_ACTION} \\
  -e {TOAST_MSG_EXTRA} "Installing..." \\
  --ez {TOAST_POPUP_EXTRA} true 2>&1 || true

# /system must accept a write, or every write below fails silently and the unit
# is told the installation succeeded.
mount -o remount,rw /system 2>/dev/null || mount -o rw,remount / 2>/dev/null
if ! touch /system/.nemesis-probe 2>/dev/null; then
    fail "/system is read-only, nothing was changed"
fi
rm -f /system/.nemesis-probe

# A run cut short (power off) while it wrote the quickboot script left it neither
# as its copy holds it nor with the hook: put the original back before anything
# else. The copy gets its name only once it is whole; 1.17.4's qb_runtime.bak
# could be left short, so it is never used.
if [ -f /data/nemesis/qb_runtime.orig ] &&
   ! cmp /data/nemesis/qb_runtime.orig /system/etc/qb_runtime.sh >/dev/null 2>&1 &&
   ! cmp /data/nemesis/qb_runtime.new /system/etc/qb_runtime.sh >/dev/null 2>&1; then
    cat /data/nemesis/qb_runtime.orig > /system/etc/qb_runtime.sh
    if ! cmp /data/nemesis/qb_runtime.orig /system/etc/qb_runtime.sh >/dev/null 2>&1; then
        fail "the quickboot script could not be restored, its copy is /data/nemesis/qb_runtime.orig"
    fi
fi
rm -f /data/nemesis/qb_runtime.orig /data/nemesis/qb_runtime.orig.new /data/nemesis/qb_runtime.new

kill_pidfile() {{
    _pf="$1"
    [ -f "$_pf" ] || return 0
    # A pidfile is "pid starttime token". After a reboot the pid may be a stranger.
    read _p _rest < "$_pf"
    case "$_p" in ''|0|1|*[!0-9]*) return 0 ;; esac
    grep -q nemesis "/proc/$_p/cmdline" 2>/dev/null || return 0
    kill -TERM "$_p" 2>/dev/null || true
    sleep 1
    grep -q nemesis "/proc/$_p/cmdline" 2>/dev/null || return 0
    kill -KILL "$_p" 2>/dev/null || true
}}

# Every file is staged and checked before any is put in place, so a failure on the
# way leaves the unit as it was.
{porter}if ! extract_blob /system/xbin/nemesis "$ELF_SKIP" "$ELF_LEN"; then
    fail "the new binary could not be staged"
fi
chown root:root /system/xbin/nemesis.new 2>/dev/null || true
chmod 4755 /system/xbin/nemesis.new
if ! has_size /system/xbin/nemesis.new "$ELF_LEN"; then
    fail "the new binary copied short"
fi
# Prove it runs before it replaces the working one. Mirrors staged_binary_runs()
# in native/update.c; that code turns exec's EACCES into 125 itself, but a shell
# reports it as 126, so any non-zero status here is simply a failure.
/system/xbin/nemesis.new version >/dev/null 2>&1
if [ "$?" -ne 0 ]; then
    fail "the new binary will not run on this unit"
fi

if ! extract_blob /system/app/NEMESIS.apk "$APK_SKIP" "$APK_LEN"; then
    fail "the Manager APK could not be staged"
fi
chmod 644 /system/app/NEMESIS.apk.new
if ! has_size /system/app/NEMESIS.apk.new "$APK_LEN"; then
    fail "the Manager APK copied short"
fi

cat > /system/etc/install-recovery.sh.new << 'RECOVERY_EOF'
{recovery}RECOVERY_EOF
chmod 755 /system/etc/install-recovery.sh.new
if ! has_size /system/etc/install-recovery.sh.new "{recovery_size}"; then
    fail "the boot hook did not write fully"
fi

# Built on /data and verified there before anything is written in place: a short
# append would leave a broken quickboot script, and the marker above would stop a
# retry from repairing it.
qb_add=0
if [ -f /system/etc/qb_runtime.sh ] && ! grep -q NEMESIS_QB_HOOK /system/etc/qb_runtime.sh; then
    cp -f /system/etc/qb_runtime.sh /data/nemesis/qb_runtime.new 2>/dev/null || fail "cannot stage the quickboot hook"
    cat >> /data/nemesis/qb_runtime.new << 'QB_EOF'

{qb_hook}
QB_EOF
    grep -q NEMESIS_QB_HOOK /data/nemesis/qb_runtime.new || fail "the quickboot hook did not build correctly"
    # A whole backup before the live script is touched, named only once it compares
    # equal; every write is compared in full, as the marker sits on the hook's first
    # line. A put-back that falls short keeps both copies for the next run.
    if ! cp -f /system/etc/qb_runtime.sh /data/nemesis/qb_runtime.orig.new 2>/dev/null ||
       ! cmp /system/etc/qb_runtime.sh /data/nemesis/qb_runtime.orig.new >/dev/null 2>&1 ||
       ! mv /data/nemesis/qb_runtime.orig.new /data/nemesis/qb_runtime.orig; then
        rm -f /data/nemesis/qb_runtime.orig.new /data/nemesis/qb_runtime.new
        fail "cannot back up the quickboot script, the quickboot hook was not added"
    fi
    qb_add=1
fi

# All of it is ready. The quickboot script goes first, as the one file written in
# place: one that falls short is put back before anything else has changed.
if [ "$qb_add" = 1 ]; then
    cat /data/nemesis/qb_runtime.new > /system/etc/qb_runtime.sh
    if ! cmp /data/nemesis/qb_runtime.new /system/etc/qb_runtime.sh >/dev/null 2>&1; then
        cat /data/nemesis/qb_runtime.orig > /system/etc/qb_runtime.sh
        if cmp /data/nemesis/qb_runtime.orig /system/etc/qb_runtime.sh >/dev/null 2>&1; then
            rm -f /data/nemesis/qb_runtime.orig /data/nemesis/qb_runtime.new
            fail "the quickboot hook did not write fully, it was restored"
        fi
        fail "the quickboot script could not be restored, its copy is /data/nemesis/qb_runtime.orig"
    fi
    rm -f /data/nemesis/qb_runtime.orig /data/nemesis/qb_runtime.new
fi

if ! mv /system/xbin/nemesis.new /system/xbin/nemesis; then
    fail "could not put the new binary in place"
fi
{porter_place}if ! mv /system/app/NEMESIS.apk.new /system/app/NEMESIS.apk; then
    fail "could not put the Manager in place"
fi
rm -f /data/dalvik-cache/system@app@NEMESIS.apk@classes.dex \\
      /cache/dalvik-cache/system@app@NEMESIS.apk@classes.dex \\
      /data/dalvik-cache/arm/system@app@NEMESIS.apk@classes.dex
if ! mv /system/etc/install-recovery.sh.new /system/etc/install-recovery.sh; then
    fail "could not put the boot hook in place"
fi

# Root CAs for HTTPS: only the ones the unit lacks; owned-cacerts lists them.
rm -rf /data/nemesis/cacerts-new
mkdir -p /data/nemesis/cacerts-new
{cacerts}/system/xbin/nemesis cacerts-install /data/nemesis/cacerts-new 2>&1 || true
rm -rf /data/nemesis/cacerts-new

# Only now stop the running processes. Every failure path above leaves them
# alone, so a failed install never takes a working unit down. The reboot below
# starts them on the new file.
kill_pidfile /data/nemesis/watchdog.pid
kill_pidfile /data/nemesis/svcmgr.pid
kill_pidfile /data/nemesis/pids/usb-handler+usb-handler
kill_pidfile /data/local/tmp/nemesis/watchdog.pid
kill_pidfile /data/local/tmp/nemesis/svcmgr.pid
kill_pidfile /data/local/tmp/nemesis/pids/usb-handler+usb-handler

sync

am broadcast -a {TOAST_ACTION} \\
  -e {TOAST_MSG_EXTRA} "NEMESIS installation completed successfully, restarting." \\
  --ez {TOAST_POPUP_EXTRA} true 2>&1 || true

sync
# The rest runs from /data. Deleting /storage/upgrade while this file is
# still the shell script cuts it off, and the unit reboots before the toast.
cat > /data/nemesis/ota-finish.sh << 'END'
#!/system/bin/sh
sleep 5
rm -rf /storage/upgrade/*
sync
reboot
END
chmod 755 /data/nemesis/ota-finish.sh
exec /data/nemesis/ota-finish.sh
# NEMESIS_PAYLOAD
"""


def main() -> None:
    if not ELF_PATH.is_file():
        raise SystemExit(f"missing {ELF_PATH} — build native first")
    if not APK_PATH.is_file():
        raise SystemExit(f"missing {APK_PATH} — build manager first")
    recovery = RECOVERY_PATH.read_text(encoding="utf-8")
    if not recovery.endswith("\n"):
        recovery += "\n"
    qb_hook = QB_HOOK_PATH.read_text(encoding="utf-8")
    if not qb_hook.endswith("\n"):
        qb_hook += "\n"

    cacerts = cacerts_heredocs(CACERTS_DIR)
    elf = ELF_PATH.read_bytes()
    apk = APK_PATH.read_bytes()
    if not PORTER_PATH.is_file():
        raise SystemExit(f"missing {PORTER_PATH} (make porter): LivePatch needs it")
    por = PORTER_PATH.read_bytes()
    por_out = PORTER_PATH.with_name("porter.out").read_text().strip()
    if not por_out.isdigit():
        raise SystemExit("out/porter.out must hold the porter output version number")
    compat = COMPAT_PATH.read_text(encoding="utf-8")
    assert "nemesis_compat() {" in compat

    # every part starts on a block boundary, so the script's dd copies whole 4 KB blocks
    align = 4096

    def padded(b: bytes) -> bytes:
        return b + b"\0" * (-len(b) % align)

    elf_skip = 0
    hdr = b""
    for _ in range(8):
        apk_skip = elf_skip + len(padded(elf))
        por_skip = apk_skip + len(padded(apk))
        script = bootstrap_script(elf_skip, len(elf), apk_skip, len(apk), recovery, qb_hook, cacerts,
                                  por_skip, len(por), por_out).replace("{compat}", compat)
        hdr = script.encode("utf-8")
        if not hdr.endswith(b"\n"):
            hdr += b"\n"
        pad = (align - (len(hdr) % align)) % align
        hdr += b"\n" * pad
        if len(hdr) == elf_skip:
            break
        elf_skip = len(hdr)
    else:
        raise SystemExit("bootstrap header length did not stabilize")

    # A placeholder left unreplaced ships as literal text, and every size gate
    # built from it would then compare against that string forever.
    for _tok in ("{recovery}", "{qb_hook}", "{cacerts}", "{por_out}", "{recovery_size}"):
        assert _tok not in script, f"unreplaced placeholder {_tok!r}"
    # a quickboot script a cut-short run left is put back before anything is staged
    assert script.index("cat /data/nemesis/qb_runtime.orig >") < script.index("if ! extract_blob "), \
        "the quickboot script must be put back before anything else"

    assert all(s % align == 0 for s in (elf_skip, apk_skip, por_skip)), "a part off its block boundary"

    data = hdr + padded(elf) + padded(apk) + por
    OUT.parent.mkdir(parents=True, exist_ok=True)
    with tarfile.open(OUT, "w", format=tarfile.GNU_FORMAT) as tar:
        reg = tarfile.TarInfo(name=MEMBER)
        reg.size = len(data)
        reg.mode = 0o755
        reg.uid = reg.gid = 0
        reg.mtime = 0
        tar.addfile(reg, io.BytesIO(data))

    alias = OUT.parent / "ota_package.tar"
    alias.write_bytes(OUT.read_bytes())

    print(f"Wrote {OUT} ({OUT.stat().st_size} bytes) -> /storage/upgrade/{MEMBER}")
    print(f"  also {alias}")
    print(f"  header {len(hdr)}  elf {len(elf)}  apk {len(apk)}  porter {len(por)}")
    print("  install: /system/xbin/nemesis (04755), NEMESIS.apk, watchdog hook, root CAs (no stock APK patch)")
    print()
    print("Flash: ota_package_troubleshooter.tar (or ota_package.tar) -> DSP OTA")


if __name__ == "__main__":
    main()
