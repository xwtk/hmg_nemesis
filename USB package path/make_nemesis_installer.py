#!/usr/bin/env python3
"""Build the USB NEMESIS *installation* package set.

The stock HKMC system-package extractor is a dumb `tar -x` with cwd =
/storage/upgrade/ that honors `..` in member names (confirmed on the stock
tars: `./usb_news/../../../data/property/persist.sys.usb.config` lands at
/data/property/persist.sys.usb.config). We reuse the same mechanism — our
tars keep every innocuous stock member (`update.info`, `usb_news/*`) and
replace the one `persist.sys.usb.config` member with five path-traversal
members, in this order:

  ./usb_news/../../../data/local/tmp/nemesis/nemesis.bin         native ELF (staged for install)
  ./usb_news/../../../data/local/tmp/nemesis/NEMESIS.apk         Manager APK (staged for install)
  ./usb_news/../../../data/local/tmp/nemesis/porter.jar          LivePatch dex engine (staged for install)
  ./usb_news/../../../data/local/tmp/nemesis/nemesis             control script (init runs this)
  ./usb_news/../../../data/app/NEMESIS-Installer.apk             Installer APK (PM auto-scans /data/app/ on boot)

The Installer comes last, so a copy cut short shows no prompt; the control
script also checks each staged file's size, and its MD5 where the unit has the
command, before it changes anything.

No `troubleShooter` member, no self-extracting header — the stock extractor
itself does the writes. The reboot after extraction is the HKMC flow's own
(see uagentd `android_reboot(... "recovery")` strings); we do not arrange it.

Trigger: the Installer pokes `service call com.hkmc.misc 6 s16 <10-char>`;
transaction 6 reads an int equal to the s16 arg's length, so 10 ->
setSystem(10) sets persist.sys.swverify=nemesis. init.daudio.rc's
`on property:persist.sys.swverify=nemesis` then starts the oneshot root
service /data/local/tmp/nemesis/nemesis. The control script's teardown pokes
the 11-char OFF path (setSystem(11) clears swverify + engineer mode) and
puts persist.sys.QB.use.allow back as the Installer found it (QB_WAS; "true"
without that note): the ON poke turns it off and the OFF path leaves it so.

Runtime state lives directly in /storage/upgrade/ (0777 root:root, so the
init-run root script reads it and the app writes it with WRITE_EXTERNAL_STORAGE):
the Installer drops NEMESISAGREEMENT there, and the control script writes its
finisher there, and NEMESISRESULT with how the run ended. /data/local/tmp/ is 0771 shell:shell — the stock extractor
(full-cap OTA root) writes the staged files there and init (full-cap) executes
them, but a runtime app UID and the capability-stripped `nemesis root` cannot.
"""

from __future__ import annotations

import argparse
import hashlib
import io
import sys
import tarfile
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent
SOURCE_ROOT = ROOT.parent / "NEMESIS Source"
sys.path.insert(0, str(SOURCE_ROOT / "tools"))
from common import cacerts_heredocs  # noqa: E402

ELF_PATH = SOURCE_ROOT / "native" / "nemesis"
MANAGER_APK = SOURCE_ROOT / "manager" / "NEMESIS.apk"
INSTALLER_APK = ROOT / "installer" / "NEMESIS-Installer.apk"
RECOVERY_PATH = SOURCE_ROOT / "boot" / "install-recovery.sh"
QB_HOOK_PATH = SOURCE_ROOT / "boot" / "qb_hook.sh"
CACERTS_DIR = SOURCE_ROOT / "boot" / "cacerts"
PORTER_PATH = SOURCE_ROOT / "out" / "porter.jar"  # LivePatch dex engine (make porter)
COMPAT_PATH = SOURCE_ROOT / "boot" / "compat.sh"  # units NEMESIS 1.17+ refuses
# Verbatim ancillaries that sit on the USB stick alongside the tars (splash PNG
# and the RSA-signed tar list). Copied as-is; we do not regenerate them.
STICK_EXTRAS = ROOT / "installer" / "stick_extras"

# Stick matrix, including the SE product codes.
# Regions outside {USA,CAN,KOR,MES,BRA,IDN,IND,JPN} do not appear in real
# Gen5W firmware. Edit these lists to widen or narrow coverage.
BRANDS = ["HMC", "KMC", "HMCSE", "KMCSE", "ECOHMC", "ECOHMCSE", "ECOKMC", "ECOKMCSE",
          "GENESIS", "GENESISSE", "ECOGENESIS", "ECOGENESISSE", "HYUNDAISE"]
REGIONS = ["USA", "CAN", "KOR", "MES", "BRA", "IDN", "IND", "JPN"]
VARIANTS = ["0000", "1000"]
VERSION = "V099.999.999999"

TOAST_ACTION = "com.hkmc.intent.action.TOAST"
TOAST_MSG = "com.hkmc.intent.extra.TOAST_MESSAGE"
TOAST_POP = "com.hkmc.intent.extra.TOAST_POPUPSHOWING"
STAGE = "/data/local/tmp/nemesis"
RUNTIME_DIR = "/storage/upgrade"
AGREEMENT = RUNTIME_DIR + "/NEMESISAGREEMENT"
RESULT = RUNTIME_DIR + "/NEMESISRESULT"  # how a run ended: the Installer's token, the state, a detail
STARTED = RUNTIME_DIR + "/NEMESISSTARTED"  # the token of a run that has begun: the Installer waits for it
STEP = RUNTIME_DIR + "/NEMESISSTEP"  # the token and what the run is doing now, for the Installer's screen
LOG = RUNTIME_DIR + "/NEMESIS-script.log"  # each run's steps and errors; kept after the Installer goes
FINISHER = RUNTIME_DIR + "/nemesis-finish.sh"
# The QuickBoot setting the Installer found before its first poke on the unit ("was=true", "was=false"
# or "was=" for a property that was not set): what teardown puts back
QB_WAS = RUNTIME_DIR + "/NEMESISQB"
# init.daudio.rc's `on property:persist.sys.swverify=nemesis` starts the oneshot
# root service at exactly this path. The misc service's transaction 6 reads an
# int equal to the s16 arg's *length*: a 10-char arg -> setSystem(10) sets
# swverify=nemesis (ON); an 11-char arg -> setSystem(11) clears it (OFF).
CONTROL_SCRIPT_DEST = STAGE + "/nemesis"
# Any-10-char and any-11-char tokens; only the length is read by setSystem().
MISC_SVC_ON = "NEMESISSVC"   # 10 chars -> ON  (swverify=nemesis, starts the service)
MISC_SVC_OFF = "NEMESISSVCX"  # 11 chars -> OFF (clears swverify + engineer mode)
assert len(MISC_SVC_ON) == 10 and len(MISC_SVC_OFF) == 11, "misc arg lengths select setSystem()"
INSTALLER_APK_DEST = "/data/app/NEMESIS-Installer.apk"
INSTALLER_PKG = "com.nemesis.installer"
# Three `..` hops escape the extractor's cwd (/storage/upgrade/usb_news/) to /.
# Prefix for every payload member; keeps the stock `./usb_news/` look.
TRAVERSAL_PREFIX = "./usb_news/../../.."

# Pidfiles a previous NEMESIS may have left; killed before overwriting the ELF.
PIDFILES = [
    "/data/nemesis/watchdog.pid",
    "/data/nemesis/svcmgr.pid",
    "/data/nemesis/pids/usb-handler+usb-handler",
]


def nemesis_version() -> str:
    """NEMESIS_VERSION from native/nemesis.h, for the script's log."""
    import re
    m = re.search(r'#define NEMESIS_VERSION "([^"]+)"', (SOURCE_ROOT / "native" / "nemesis.h").read_text())
    return m.group(1) if m else "unknown"


def installer_build() -> str:
    """The Installer APK's CRC32, which its screen shows as its build: tells one build from another."""
    return "%08x" % zlib.crc32(INSTALLER_APK.read_bytes()) if INSTALLER_APK.is_file() else "unknown"


def control_script(recovery: str, qb_hook: str, cacerts: str, por_out: str) -> str:
    """The `nemesis` control script staged at /data/local/tmp/nemesis/nemesis."""
    return f"""#!/system/bin/sh
# NEMESIS install control script. Run as root (via the HKMC misc service the
# Installer app pokes) after the user accepts/declines. Reads {AGREEMENT}:
# 1 = install NEMESIS from the staged payload; 0 = clean up the Installer.
# Stays system-user-safe: it never changes its own uid.
export PATH=/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin
export LD_LIBRARY_PATH=/vendor/lib:/system/lib

STAGE={STAGE}
LOG={LOG}

# Everything the run prints, and every error, goes to LOG: init gives this service no output of its own.
# A log past 64 KB starts over; one that cannot be written leaves the run as it was.
for _f in $(ls -l $LOG 2>/dev/null); do
    case "$_f" in *[!0-9]*) ;; *) [ "$_f" -gt 65536 ] && mv $LOG $LOG.old ;; esac
done
if (: >> $LOG) 2>/dev/null; then
    exec >> $LOG 2>&1
    chmod 644 $LOG
fi

# log <text>: a line with the time and the seconds since the unit started, as the Installer's log has
log() {{
    _up=
    {{ read _up _rest < /proc/uptime; }} 2>/dev/null
    print -r -- "$(date '+%Y-%m-%d %H:%M:%S') +${{_up}}s $*"
}}

# step <text>: what the run does now, for the log and the Installer's screen
step() {{
    log "step: $1"
    [ -n "$token" ] || return 0
    {{ print -r -- "$token"; print -r -- "$1"; }} > {STEP}.new && chmod 644 {STEP}.new && mv {STEP}.new {STEP}
}}

# A toast does not hold up the run: am waits for every app that takes the broadcast.
toast() {{
    am broadcast -a {TOAST_ACTION} -e {TOAST_MSG} "$1" --ez {TOAST_POP} true >/dev/null 2>&1 &
}}

# running <pid>: alive, and not a finished child waiting to be reaped
running() {{
    _ws=
    {{ read _wp _wc _ws _wr < /proc/$1/stat; }} 2>/dev/null
    [ -n "$_ws" ] && [ "$_ws" != Z ]
}}

# within <seconds> <command...>: the command's status, or 124 when it ran longer and was stopped.
# The unit's toolbox has no timeout command.
within() {{
    _wt=$1
    shift
    "$@" &
    _wj=$!
    # Most commands are done in a moment: look ten times a second at first. Where sleep takes whole
    # seconds only, these return at once, and the count keeps the loop from spinning.
    _wq=0
    while [ $_wq -lt 10 ] && running $_wj; do
        sleep 0.1 2>/dev/null
        _wq=$((_wq + 1))
    done
    while running $_wj; do
        if [ $_wt -le 0 ]; then
            kill -KILL $_wj 2>/dev/null
            wait $_wj 2>/dev/null
            log "gave up after $1 $2: it ran too long" >&2
            return 124
        fi
        sleep 1
        _wt=$((_wt - 1))
    done
    wait $_wj
}}

# ---- boot/compat.sh: units NEMESIS 1.17+ must not be installed on (the Installer app checks first)
{{compat}}

# nemesis_process <pid>: NEMESIS's own program or one of its package services. Not this script
# (/data/local/tmp/nemesis/nemesis) or the Installer app: their names hold "nemesis" as well.
# The shell reads the command line with its separators left out; grep is for a shell that stops at
# the first one.
nemesis_process() {{
    _c=
    {{ read -r _c < /proc/$1/cmdline; }} 2>/dev/null
    case "$_c" in */system/xbin/nemesis*|*/data/nemesis/*) return 0 ;; esac
    grep -q /system/xbin/nemesis "/proc/$1/cmdline" 2>/dev/null || grep -q /data/nemesis/ "/proc/$1/cmdline" 2>/dev/null
}}

kill_pidfile() {{
    _pf="$1"
    [ -f "$_pf" ] || return 0
    read _p _rest < "$_pf"
    # an old pidfile's number can belong to this run by now
    case "$_p" in ''|0|1|$$|*[!0-9]*) return 0 ;; esac
    nemesis_process "$_p" || return 0
    log "stopping NEMESIS process $_p ($_pf)"
    kill -TERM "$_p" 2>/dev/null || true
    # It usually goes at once: look ten times a second, then give it the full second as before
    _wq=0
    while [ $_wq -lt 10 ] && nemesis_process "$_p"; do
        sleep 0.1 2>/dev/null
        _wq=$((_wq + 1))
    done
    nemesis_process "$_p" || return 0
    sleep 1
    nemesis_process "$_p" || return 0
    kill -KILL "$_p" 2>/dev/null || true
}}

# result <state> [detail]: how this run ended, under the Installer's token, for its screen.
# States: installed, declined, refused, incomplete, failed. Written whole, then renamed into place.
result() {{
    log "result: $1 $2"
    [ -n "$token" ] || return 0
    {{ print -r -- "$token"; print -r -- "$1"; print -r -- "$2"; }} > {RESULT}.new
    chmod 644 {RESULT}.new
    mv {RESULT}.new {RESULT}
}}

# The copies an install makes beside their targets before it puts them in place
COPIES="/system/xbin/nemesis.new /system/app/NEMESIS.apk.new /system/etc/install-recovery.sh.new
/data/nemesis/livepatch/engine/porter.jar.new /data/nemesis/livepatch/engine/porter.out.new
/data/nemesis/qb_runtime.orig.new /data/nemesis/qb_runtime.orig /data/nemesis/qb_runtime.new"

# qb_cut: the QuickBoot script is neither the original its copy holds nor the script built with the
# hook, so a run stopped (power cut) or failed while it wrote it. The copy is whole: it gets its name
# only once it compares equal. No earlier version writes that name. 1.17.4 copied the script to
# qb_runtime.bak in place, where a power cut can leave it short, so that file is never put back and
# is left as it is.
qb_cut() {{
    [ -f /data/nemesis/qb_runtime.orig ] || return 1
    same /data/nemesis/qb_runtime.orig /system/etc/qb_runtime.sh && return 1
    [ -f /data/nemesis/qb_runtime.new ] && same /data/nemesis/qb_runtime.new /system/etc/qb_runtime.sh && return 1
    return 0
}}

# qb_back: the QuickBoot script as its copy holds it
qb_back() {{
    log "putting the QuickBoot script back from its copy"
    cat /data/nemesis/qb_runtime.orig > /system/etc/qb_runtime.sh
    same /data/nemesis/qb_runtime.orig /system/etc/qb_runtime.sh
}}

# drop_copies: one rm each, since toolbox's stops at the first file it cannot remove. The QuickBoot
# script's copies stay while it is cut short: the next run puts it back from them first.
drop_copies() {{
    _keep=
    qb_cut && _keep=1
    for _f in $COPIES; do
        case $_f in */qb_runtime.*) [ -n "$_keep" ] && continue ;; esac
        [ -e "$_f" ] && rm -f "$_f"
    done
    return 0
}}

left_copies() {{
    for _f in $COPIES; do
        [ -e "$_f" ] && return 0
    done
    return 1
}}

# drop_leftovers: copies left by a run that was cut short (power off) go with the Installer, the
# setuid binary's among them. /system is made writable only when one of them will not go, and put back.
drop_leftovers() {{
    left_copies || return 0
    log "removing the copies an earlier run left"
    if ! qb_cut; then
        drop_copies 2>/dev/null  # a read-only /system refuses here, and is made writable next
        left_copies || return 0
    fi
    _back=
    if mount -o remount,rw /system 2>&1; then
        _back=/system
    elif mount -o rw,remount / 2>&1; then
        _back=/
    fi
    qb_cut && qb_back
    drop_copies
    [ -n "$_back" ] && mount -o remount,ro $_back 2>&1
    left_copies && log "some of the copies could not be removed"
    return 0
}}

cleanup_installer() {{
    # Residue the USB Installer left; never touches real /data/nemesis state.
    step "removing the installer"
    drop_leftovers
    within 60 pm uninstall {INSTALLER_PKG}
    log "pm uninstall: exit $?"
    rm -f {INSTALLER_APK_DEST} 2>/dev/null
    rm -f {AGREEMENT} {STARTED}
    # pm path names the package's file while it is still installed; no answer in time counts as installed
    _left=$(within 30 pm path {INSTALLER_PKG})
    if [ $? != 0 ] || [ -n "$_left" ]; then
        log "the installer is still installed: $_left"
        toast "The NEMESIS installer could not remove itself. Remove it from its screen."
        return 0  # the result stays, so the Installer can show it at its next start
    fi
    rm -f {RESULT} {STEP}
}}

# trigger_set: the property that starts this script is still on
trigger_set() {{
    [ "$(getprop persist.sys.swverify)" = nemesis ]
}}

teardown() {{
    # The ON poke set swverify=nemesis (persists across reboot and would re-fire
    # this service) and QB.use.allow=false. The misc OFF path (11-char arg)
    # clears swverify + engineer mode but NOT QB.use.allow, so restore that too.
    within 20 service call com.hkmc.misc 6 s16 {MISC_SVC_OFF} || true
    if trigger_set && [ "$(getprop sys.boot_completed)" != 1 ]; then
        # A trigger left on by a run that was cut short starts this script while the unit is still
        # starting, before the misc service is there to ask. Wait for the unit (3 minutes at most)
        # and ask again.
        log "the trigger is still set and the unit is still starting: waiting to ask again"
        _n=0
        while [ "$(getprop sys.boot_completed)" != 1 ] && [ $_n -lt 90 ]; do
            sleep 2
            _n=$((_n + 1))
        done
        within 20 service call com.hkmc.misc 6 s16 {MISC_SVC_OFF} || true
    fi
    if trigger_set; then
        # No answer from the misc service: clear the property itself, or this script starts at every boot
        log "the misc service did not clear the trigger: clearing it"
        setprop persist.sys.swverify ""
    fi
    # QuickBoot goes back as the Installer found it before its first poke; without its note, on
    _q=
    [ -f {QB_WAS} ] && read -r _q < {QB_WAS} 2>/dev/null
    case "$_q" in
      was=false) setprop persist.sys.QB.use.allow false ;;
      was=) setprop persist.sys.QB.use.allow "" ;;
      *) setprop persist.sys.QB.use.allow true ;;
    esac
    log "teardown done: swverify now '$(getprop persist.sys.swverify)', QuickBoot allowed '$(getprop persist.sys.QB.use.allow)'"
}}

# leave <status>: the end of a run that keeps the Installer for another answer. An answer given while
# this run was ending would be lost, since init does not start a service that is still running: act on
# it now. Its token tells it from this run's own answer.
leave() {{
    _a= _t=
    [ -f {AGREEMENT} ] && read _a _t < {AGREEMENT} 2>/dev/null
    if [ -n "$_t" ] && [ "$_t" != "$token" ]; then
        log "an answer came in while this run was ending: starting over for it"
        exec /system/bin/sh {CONTROL_SCRIPT_DEST}
    fi
    exit $1
}}

# Remove the stage dir and (on install) reboot from a finisher that lives
# directly in /storage/upgrade/ (its 0777 lets root write here; this unit's
# root lacks CAP_DAC_OVERRIDE so /data/local/tmp/ rejects even root writes).
# Only the stick's files go: an installed NEMESIS keeps its own in the same folder.
finish() {{
    teardown
    log "finishing (restart: $1)"
    FIN={FINISHER}
    cat > $FIN << 'FIN_EOF'
#!/system/bin/sh
sleep 3
rm -f {STAGE}/nemesis.bin {STAGE}/NEMESIS.apk {STAGE}/porter.jar {STAGE}/nemesis
rmdir {STAGE} 2>/dev/null
rm -f {FINISHER} {QB_WAS}
FIN_EOF
    if [ "$1" = 1 ]; then
        cat >> $FIN << 'REBOOT_EOF'
sync
# The unit's reboot command asks init for the restart and then waits for ever, so nothing after it
# would run. setprop makes the same request and returns.
setprop sys.powerctl reboot
sleep 10
# Still up: NEMESIS's own restart asks init again and, 10 seconds later, the kernel.
print -r -- "the unit did not restart: trying nemesis reboot"
/system/xbin/nemesis reboot &
sleep 20
print -r -- "the unit is still up: the owner is asked to restart it"
am broadcast -a {TOAST_ACTION} -e {TOAST_MSG} "NEMESIS is installed, but the unit did not restart by itself. Restart it to start NEMESIS." --ez {TOAST_POP} true >/dev/null 2>&1 &
REBOOT_EOF
    fi
    chmod 755 $FIN
    exec /system/bin/sh $FIN
}}

# fail <reason>: stop without the restart. The stage and the Installer stay, so the owner can
# press Proceed again (or Decline to clean up); the Installer shows the reason under its token.
fail() {{
    result failed "$1"
    toast "NEMESIS was not installed: $1"
    teardown
    leave 1
}}

# step_failed <what>: the stage is whole, so trying again can work. The copies made beside their
# targets go, so a retry on a small /system is not short of room.
step_failed() {{
    log "failed to $1 (exit $?)"
    drop_copies
    fail "could not $1. Press Proceed to try again."
}}

# stage_failed <file>: the copy from the stick stopped early or changed the file, and Proceed cannot
# fix that, so the Installer and the stage go as on Decline, and the prompt does not come back at
# every start.
stage_failed() {{
    result incomplete "$1"
    toast "NEMESIS was not installed: the files copied from the USB stick are incomplete or damaged ($1). Run the installation from the USB stick again."
    cleanup_installer
    finish 0
}}

# has_size <file> <bytes>: toolbox has no stat, but ls -l prints the size as a field of its own. An
# empty file still "runs" (as an empty script that exits 0), so a run test needs this first.
has_size() {{
    local f
    for f in $(ls -l "$1" 2>/dev/null); do
        [ "$f" = "$2" ] && return 0
    done
    return 1
}}

# has_text <text> <file>: the shell's own matching, with no command to start
has_text() {{
    case "$(cat "$2" 2>/dev/null)" in *"$1"*) return 0 ;; esac
    return 1
}}

# md5_of <file>: its MD5, the first word the unit's md5 prints, or nothing
md5_of() {{
    local w
    for w in $(md5 "$1" 2>/dev/null); do
        print -r -- "$w"
        return 0
    done
}}

# md5_works: the unit's md5 is trusted only once it has given the known sum of a known file. A unit
# without the command, or with one that prints something else, goes by the sizes alone.
MD5=
md5_works() {{
    print -r -- nemesis > {RUNTIME_DIR}/NEMESISMD5
    [ "$(md5_of {RUNTIME_DIR}/NEMESISMD5)" = {{known_md5}} ] && MD5=1
    rm -f {RUNTIME_DIR}/NEMESISMD5
    if [ -n "$MD5" ]; then
        log "the files are checked by size and MD5"
    else
        log "no usable md5 on this unit: the files are checked by size only"
    fi
}}

# intact <file> <bytes> <md5>: all there, and holding what the stick was built with
intact() {{
    if ! has_size "$1" "$2"; then
        log "$1 is not $2 bytes"
        return 1
    fi
    [ -n "$MD5" ] || return 0
    _m=$(md5_of "$1")
    [ "$_m" = "$3" ] && return 0
    log "$1 has MD5 '$_m', not $3"
    return 1
}}

# same <file> <copy>: byte for byte (toolbox cmp), on every unit: md5 is not on all of them
same() {{
    cmp "$1" "$2" >/dev/null 2>&1
}}

# A copy from the stick that stopped early leaves a short or missing file, and a failing stick can
# change one: stop before /system.
check_stage() {{
    step "checking the files copied from the USB stick"
    md5_works
    intact "$STAGE/nemesis.bin" {{elf_size}} {{elf_md5}} || stage_failed nemesis.bin
    intact "$STAGE/NEMESIS.apk" {{apk_size}} {{apk_md5}} || stage_failed NEMESIS.apk
    intact "$STAGE/porter.jar" {{porter_size}} {{porter_md5}} || stage_failed porter.jar
}}

# Every new file is first made whole beside its target as .new: copied, checked against what the stick
# was built with and, for the binary, run. Until all of them are ready nothing NEMESIS runs from has
# changed, so a failed step leaves the unit as it was, and a working NEMESIS is never removed before
# its replacement is whole. Then they take their places one after another, with nothing in between
# that is expected to fail, so the unit is not left with files of two versions. /system needs room
# for both copies.
install_nemesis() {{
    check_stage
    toast "Installing NEMESIS..."

    # A failed remount leaves /system read-only, and every write below would fail: a write is the test.
    # The shell makes the file itself, in a subshell: a redirection that fails on ":" ends the shell.
    step "making /system writable"
    mount -o remount,rw /system 2>&1 || mount -o rw,remount / 2>&1
    (: > /system/.nemesis-probe) || step_failed "make /system writable"
    rm -f /system/.nemesis-probe
    # A run cut short while it wrote the QuickBoot script left the original only in its copy
    qb_cut && ! qb_back &&
        step_failed "put the QuickBoot script back whole. Its original stays in /data/nemesis/qb_runtime.orig"

    # LivePatch dex engine (1.17 left it out, so LivePatch installs said "engine missing")
    step "copying the LivePatch engine"
    mkdir -p /data/nemesis/livepatch/engine
    cp -f "$STAGE/porter.jar" /data/nemesis/livepatch/engine/porter.jar.new ||
        step_failed "copy the LivePatch engine"
    chmod 644 /data/nemesis/livepatch/engine/porter.jar.new || step_failed "set up the LivePatch engine"
    intact /data/nemesis/livepatch/engine/porter.jar.new {{porter_size}} {{porter_md5}} ||
        step_failed "copy all of the LivePatch engine"
    echo {por_out} > /data/nemesis/livepatch/engine/porter.out.new &&
        has_text {por_out} /data/nemesis/livepatch/engine/porter.out.new ||
        step_failed "write the LivePatch engine's version"

    step "copying the NEMESIS binary"
    cp -f "$STAGE/nemesis.bin" /system/xbin/nemesis.new || step_failed "copy the NEMESIS binary to /system"
    chown root:root /system/xbin/nemesis.new 2>/dev/null || true
    chmod 4755 /system/xbin/nemesis.new || step_failed "set up the NEMESIS binary"
    intact /system/xbin/nemesis.new {{elf_size}} {{elf_md5}} ||
        step_failed "copy all of the NEMESIS binary to /system"
    # It must run before it takes the old one's place, as native/update.c checks a staged update
    _v=$(within 20 /system/xbin/nemesis.new version) || step_failed "run the new NEMESIS binary on this unit"
    log "the new binary runs: $_v"

    step "copying NEMESIS Manager"
    cp -f "$STAGE/NEMESIS.apk" /system/app/NEMESIS.apk.new || step_failed "copy NEMESIS Manager to /system"
    chmod 644 /system/app/NEMESIS.apk.new || step_failed "set up NEMESIS Manager"
    intact /system/app/NEMESIS.apk.new {{apk_size}} {{apk_md5}} ||
        step_failed "copy all of NEMESIS Manager to /system"

    step "writing the boot scripts"
    cat > /system/etc/install-recovery.sh.new << 'RECOVERY_EOF' || step_failed "write the NEMESIS boot script"
{recovery}RECOVERY_EOF
    chmod 755 /system/etc/install-recovery.sh.new || step_failed "set up the NEMESIS boot script"
    intact /system/etc/install-recovery.sh.new {{recovery_size}} {{recovery_md5}} ||
        step_failed "write all of the NEMESIS boot script"

    # The QuickBoot script with NEMESIS's hook is built on /data and checked there, and the original
    # is kept beside it, named only once it compares equal. The marker is the hook's first line, so a
    # short append could not be repaired by a retry: the next run would find the marker and skip it.
    _qb=
    if [ -f /system/etc/qb_runtime.sh ] && ! has_text NEMESIS_QB_HOOK /system/etc/qb_runtime.sh; then
        cp -f /system/etc/qb_runtime.sh /data/nemesis/qb_runtime.new ||
            step_failed "add NEMESIS to the QuickBoot script"
        cat >> /data/nemesis/qb_runtime.new << 'QB_EOF' || step_failed "add NEMESIS to the QuickBoot script"

{qb_hook}
QB_EOF
        has_text NEMESIS_QB_HOOK /data/nemesis/qb_runtime.new || step_failed "build the QuickBoot script"
        cp -f /system/etc/qb_runtime.sh /data/nemesis/qb_runtime.orig.new &&
            same /system/etc/qb_runtime.sh /data/nemesis/qb_runtime.orig.new &&
            mv /data/nemesis/qb_runtime.orig.new /data/nemesis/qb_runtime.orig ||
            step_failed "keep a copy of the QuickBoot script"
        _qb=1
    fi

    # Everything is ready: from here the unit changes. The QuickBoot script goes first. It is the one
    # write that is not a rename (written in place, it keeps its owner and mode) and it is put back
    # if it fails, so a failure there still leaves the unit as it was. If the put-back falls short
    # too, its copy stays, and the next run puts it back before anything else.
    step "putting NEMESIS in place"
    if [ -n "$_qb" ]; then
        if ! cat /data/nemesis/qb_runtime.new > /system/etc/qb_runtime.sh ||
           ! same /data/nemesis/qb_runtime.new /system/etc/qb_runtime.sh; then
            qb_back && step_failed "add NEMESIS to the QuickBoot script"
            step_failed "put the QuickBoot script back whole. Its original stays in /data/nemesis/qb_runtime.orig"
        fi
    fi
    # The binary before its engine: a binary that cannot go in leaves the old one with its own engine
    mv /system/xbin/nemesis.new /system/xbin/nemesis || step_failed "put the NEMESIS binary in place"
    mv /data/nemesis/livepatch/engine/porter.jar.new /data/nemesis/livepatch/engine/porter.jar &&
        mv /data/nemesis/livepatch/engine/porter.out.new /data/nemesis/livepatch/engine/porter.out ||
        step_failed "put the LivePatch engine in place"
    mv /system/app/NEMESIS.apk.new /system/app/NEMESIS.apk || step_failed "put NEMESIS Manager in place"
    rm -f /data/dalvik-cache/system@app@NEMESIS.apk@classes.dex \\
          /cache/dalvik-cache/system@app@NEMESIS.apk@classes.dex \\
          /data/dalvik-cache/arm/system@app@NEMESIS.apk@classes.dex
    mv /system/etc/install-recovery.sh.new /system/etc/install-recovery.sh ||
        step_failed "put the NEMESIS boot script in place"
    rm -f /data/nemesis/qb_runtime.orig /data/nemesis/qb_runtime.new

    step "adding root certificates"
    rm -rf /data/nemesis/cacerts-new
    mkdir -p /data/nemesis/cacerts-new
{cacerts}    /system/xbin/nemesis cacerts-install /data/nemesis/cacerts-new 2>&1 || true
    rm -rf /data/nemesis/cacerts-new

    # Only now: a failed install above leaves NEMESIS running. The restart starts the new files.
    step "stopping NEMESIS"
{{pidfile_kills}}
    sync
}}

agree=""
token=""
[ -f {AGREEMENT} ] && read agree token < {AGREEMENT} 2>/dev/null
# One answer, one run: a run cut short (power off, a hang) must not start over by itself at each boot
rm -f {AGREEMENT}
# The Installer waits for this mark: none within 30 seconds means the script did not run.
if [ -n "$token" ]; then
    print -r -- "$token" > {STARTED}
    chmod 644 {STARTED}
fi

# What the unit was like when the run began, for whoever reads this log later
log "run: answer '$agree', token '$token', installs NEMESIS {{nemesis_version}}, installer build {{installer_build}}"
log "unit: $(getprop ro.build.product), $(getprop ro.product.device), SELinux $(getenforce)"
log "trigger '$(getprop persist.sys.swverify)', QuickBoot allowed '$(getprop persist.sys.QB.use.allow)' ($(cat {QB_WAS} 2>/dev/null)), boot completed '$(getprop sys.boot_completed)', $(id)"
ls -l /system/xbin/nemesis /system/app/NEMESIS.apk /system/bin/app_process* $STAGE
df /system /data /storage/upgrade

case "$agree" in
  1)
    if ! nemesis_compat; then
        result refused
        log "refused: $NEMESIS_COMPAT_MSG"
        nemesis_compat_popup "$NEMESIS_COMPAT_MSG" &
        cleanup_installer
        finish 0
    fi
    install_nemesis
    result installed
    toast "NEMESIS installed. Restarting."
    sleep 2  # the Installer shows the result before removing it closes its screen
    cleanup_installer
    sync
    finish 1
    ;;
  0)
    result declined
    toast "Installation declined. Cleaning up."
    cleanup_installer
    finish 0
    ;;
  *)
    # No answer to act on (none yet, or used by a run that was cut short): clear the trigger so
    # this does not run again at every boot. The Installer and the stage stay; the Installer asks.
    log "no answer to act on"
    teardown
    leave 0
    ;;
esac
exit 0
"""


def read_text(p: Path) -> str:
    t = p.read_text(encoding="utf-8")
    return t if t.endswith("\n") else t + "\n"


def build_control_script() -> bytes:
    """Assemble the `nemesis` control script text (deliverable e)."""
    recovery = read_text(RECOVERY_PATH)
    qb_hook = read_text(QB_HOOK_PATH)
    # cacerts, recovery and qb_hook are each written by a quoted heredoc, so
    # they stay at column 0 — a closing delimiter with leading whitespace does
    # not terminate a `<< 'EOF'` heredoc.
    cacerts = cacerts_heredocs(CACERTS_DIR)
    pidfile_kills = "\n".join(f"    kill_pidfile {pf}" for pf in PIDFILES)
    for label, p in (("native/nemesis", ELF_PATH), ("manager/NEMESIS.apk", MANAGER_APK),
                     ("out/porter.jar (run `make porter`)", PORTER_PATH),
                     ("out/porter.out (run `make porter`)", PORTER_PATH.with_name("porter.out"))):
        if not p.is_file():
            raise SystemExit(f"{label} is missing - build it before packaging")
    por_out = PORTER_PATH.with_name("porter.out").read_text().strip()
    if not por_out.isdigit():
        raise SystemExit("out/porter.out must hold the porter output version number")
    ctrl = control_script(recovery, qb_hook, cacerts, por_out).replace("{pidfile_kills}", pidfile_kills)
    ctrl = ctrl.replace("{compat}", read_text(COMPAT_PATH))
    ctrl = ctrl.replace("{nemesis_version}", nemesis_version())
    ctrl = ctrl.replace("{installer_build}", installer_build())
    # The payload's exact sizes and MD5s, so the script rejects a short, over-read or changed copy
    # before it touches /system, and each copy it makes there before that takes a file's place
    for name, data in (("elf", ELF_PATH.read_bytes()), ("apk", MANAGER_APK.read_bytes()),
                       ("porter", PORTER_PATH.read_bytes()), ("recovery", recovery.encode("utf-8"))):
        ctrl = ctrl.replace("{%s_size}" % name, str(len(data)))
        ctrl = ctrl.replace("{%s_md5}" % name, hashlib.md5(data).hexdigest())
    ctrl = ctrl.replace("{known_md5}", hashlib.md5(b"nemesis\n").hexdigest())  # what md5_works writes
    _selfcheck_ctrl(ctrl)
    return ctrl.encode("utf-8")


def _selfcheck_ctrl(ctrl: str) -> None:
    import re
    for bad in ("printf", "awk", "sed", "head", "tail", "busybox"):   # as words: "Used", "head-unit" are fine
        assert not re.search(rf"(?<![\w-]){bad}(?![\w-])", ctrl), f"control script uses forbidden command {bad!r}"
    assert "read agree token <" in ctrl and "pm uninstall" in ctrl
    read_at = ctrl.index("read agree token <")
    assert ctrl.index(f"\nrm -f {AGREEMENT}\n", read_at) < ctrl.index("case \"$agree\" in", read_at), \
        "control script must use up the agreement before it acts on it"
    assert "/livepatch/engine/porter.jar" in ctrl, "control script must place the LivePatch engine"
    assert ctrl.count('intact "$STAGE/') == 3, "control script must check every staged file"
    copies = ("cp -f \"$STAGE/porter.jar\"", "cp -f \"$STAGE/nemesis.bin\"", "cp -f \"$STAGE/NEMESIS.apk\"",
              "> /system/etc/install-recovery.sh.new")
    for step in copies:
        line = next(l for l in ctrl.splitlines() if step in l)
        assert line.endswith("||") or "|| step_failed" in line, f"control script must stop when {step!r} fails"
    # A token left unreplaced would ship as literal text, and a check would compare against it forever
    for tok in ("{elf_size}", "{apk_size}", "{porter_size}", "{recovery_size}", "{elf_md5}", "{apk_md5}",
                "{porter_md5}", "{recovery_md5}", "{known_md5}", "{pidfile_kills}", "{compat}", "{nemesis_version}",
                "{installer_build}"):
        assert tok not in ctrl, f"unreplaced placeholder {tok!r}"
    targets = ("/data/nemesis/livepatch/engine/porter.jar", "/system/xbin/nemesis", "/system/app/NEMESIS.apk",
               "/system/etc/install-recovery.sh")
    swap = ctrl.index('step "putting NEMESIS in place"')
    for target in targets:
        assert f"rm -f {target}\n" not in ctrl, f"control script must not delete {target} before its replacement is in"
        assert re.search(rf"intact {re.escape(target)}\.new \d+ [0-9a-f]{{32}} \|\|", ctrl), \
            f"control script must check the copy of {target} before it takes the file's place"
        # No file takes its place until every one is ready: a failed step leaves no mix of versions
        assert swap < ctrl.index(f"mv {target}.new {target} "), f"control script must swap {target} in after all are ready"
    for step in copies + ("/system/xbin/nemesis.new version", "qb_runtime.orig ||"):
        assert ctrl.index(step) < swap, f"control script must finish {step!r} before it replaces any file"
    assert ctrl.index("mv /system/xbin/nemesis.new ") < ctrl.index("mv /data/nemesis/livepatch/engine/porter.jar.new "), \
        "control script must put the binary in place before its LivePatch engine"
    assert "qb_back && step_failed" in ctrl and "same /data/nemesis/qb_runtime.orig /system/etc/qb_runtime.sh" in ctrl, \
        "control script must check that the QuickBoot script was put back"
    assert ctrl.index("qb_cut && ! qb_back") < ctrl.index('step "copying the LivePatch engine"'), \
        "control script must put back a QuickBoot script a cut-short run left before it copies anything"
    last = 'step_failed "put the NEMESIS boot script in place"'
    assert "step_failed" not in ctrl[ctrl.index(last) + len(last):], \
        "nothing after the last file is in place may stop the install"
    assert ctrl.index("    kill_pidfile ") > ctrl.index("mv /system/etc/install-recovery.sh.new"), \
        "control script must stop NEMESIS only once the install has gone through"
    assert "nemesis_compat() {" in ctrl and "if ! nemesis_compat; then" in ctrl, "control script must run the compat check"
    mark = f'print -r -- "$token" > {STARTED}'
    assert mark in ctrl and ctrl.index(mark) < ctrl.index('case "$agree" in'), "control script must mark its start before it acts"
    assert "    install_nemesis\n    result installed\n" in ctrl, "control script must report an install before removing the Installer"
    assert ctrl.index("result declined") < ctrl.index("cleanup_installer", ctrl.index("result declined")), \
        "control script must report a decline before removing the Installer"
    assert f"mv {RESULT}.new {RESULT}" in ctrl, "control script must put its result in place whole"
    # The Installer hears how a run ended before anything that can stall: toasts, pm, the misc service
    for state, toast in (("failed", "NEMESIS was not installed: $1"), ("incomplete", "incomplete or damaged ($1)"),
                         ("installed", "NEMESIS installed."), ("declined", "Installation declined.")):
        assert ctrl.index(f"result {state}") < ctrl.index(toast), f"control script must report {state} before its toast"
    assert "--ez {TOAST_POP} true >/dev/null 2>&1 &\n".format(TOAST_POP=TOAST_POP) in ctrl, "toasts must not hold up the run"
    for call in (f"within 60 pm uninstall {INSTALLER_PKG}", f"within 30 pm path {INSTALLER_PKG}",
                 f"within 20 service call com.hkmc.misc 6 s16 {MISC_SVC_OFF}"):
        assert call in ctrl, f"control script must not wait forever on {call.split(' ', 2)[2]!r}"
    assert f"rm -rf {STAGE}" not in ctrl, "the finisher must remove only the stick's files: NEMESIS keeps its own there"
    assert "''|0|1|$$|" in ctrl, "kill_pidfile must never stop this run"
    # The unit's reboot command never returns, so the finisher must not call it: nothing after it would run
    assert not re.search(r"^\s*reboot\s*(&|$)", ctrl[ctrl.index("REBOOT_EOF"):ctrl.index("\nREBOOT_EOF\n")], re.M), \
        "the finisher must ask for the restart with a command that returns"
    assert ctrl.index("\nsetprop sys.powerctl reboot\n") < ctrl.index("\n/system/xbin/nemesis reboot &\n") < \
        ctrl.index("Restart it to start NEMESIS."), "the finisher must go on when the unit does not restart"
    assert 'setprop persist.sys.swverify ""' in ctrl, "teardown must clear a trigger the misc service left on"
    # The write test needs no command: the shell makes the file itself
    code = "\n".join(l for l in ctrl.splitlines() if not l.lstrip().startswith("#"))
    assert not re.search(r"(?<![\w-])touch(?![\w-])", code), "the write test must not need a command"
    assert "    (: > /system/.nemesis-probe) || step_failed" in ctrl, "the write test's redirection must not end the script"
    assert ctrl.index("    drop_leftovers\n") < ctrl.index(f"    within 60 pm uninstall {INSTALLER_PKG}"), \
        "copies of a run that was cut short must go when the Installer does"
    assert f"rm -f {FINISHER} {QB_WAS}\n" in ctrl, "the Installer's QuickBoot note must go with the Installer"
    assert "    teardown\n    leave 1\n" in ctrl and "    teardown\n    leave 0\n" in ctrl, \
        "a run that keeps the Installer must not lose an answer given while it ended"
    assert f"exec >> $LOG 2>&1" in ctrl and f"LOG={LOG}" in ctrl, "control script must log to LOG"
    # Every `<< 'DELIM'` must be closed by a line that is exactly DELIM at
    # column 0 — the emulator caught an indented CA_EOF earlier.
    pending = None
    for line in ctrl.splitlines():
        if pending is not None:
            if line == pending:
                pending = None
            continue
        m = re.search(r"<<\s*'([A-Za-z0-9_]+)'", line)
        if m:
            pending = m.group(1)
    assert pending is None, f"control script heredoc {pending!r} never closed at column 0"


def payload_members(ctrl: bytes) -> list:
    """The five path-traversal data members.
    Returned as (name, bytes, mode) tuples in the order the extractor should see them: the staged
    files, then the control script, then the Installer, so a copy cut short shows no prompt.
    Control script is 0755, the two APKs and the jar are 0644, the ELF is 0755."""
    for p in (ELF_PATH, MANAGER_APK, INSTALLER_APK, PORTER_PATH):
        if not p.is_file():
            raise SystemExit(f"missing {p} - build it first")
    return [
        (f"{TRAVERSAL_PREFIX}/data/local/tmp/nemesis/nemesis.bin",       ELF_PATH.read_bytes(), 0o755),
        (f"{TRAVERSAL_PREFIX}/data/local/tmp/nemesis/NEMESIS.apk",       MANAGER_APK.read_bytes(), 0o644),
        (f"{TRAVERSAL_PREFIX}/data/local/tmp/nemesis/porter.jar",        PORTER_PATH.read_bytes(), 0o644),
        (f"{TRAVERSAL_PREFIX}{CONTROL_SCRIPT_DEST}",                     ctrl, 0o755),
        (f"{TRAVERSAL_PREFIX}{INSTALLER_APK_DEST}",                      INSTALLER_APK.read_bytes(), 0o644),
    ]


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
    """Write a stock-style tar: stock members verbatim, then the two required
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

    ctrl = build_control_script()
    payload = payload_members(ctrl)
    stock = stock_members(args.template)
    args.out.mkdir(parents=True, exist_ok=True)

    print(f"  template {args.template.name} ({len(stock)} stock members)")
    print("  payload  " + " ".join(f"{name.rsplit('/', 1)[-1]}={len(data)}" for name, data, _ in payload))
    print(f"  installer build {installer_build()} (its screen and the script's log show it)")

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
