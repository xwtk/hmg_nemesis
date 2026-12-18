#!/bin/bash
# Host check of the USB installer's control script (USB package path/make_nemesis_installer.py), built
# from stand-in payload files and run as init would, in a private root (user+mount namespace) with
# stand-ins for the unit's am, pm, service, setprop, getprop, md5 and mount, and cp, cat and mv that can fail. A run that begins writes the
# Installer's token to NEMESISSTARTED, and each run's end goes to NEMESISRESULT (token, state, detail)
# before the Installer is removed. A finished install asks init for the restart with a command that
# returns, then NEMESIS's own restart, then the owner. A failed step stops before the restart, keeps the
# stage and the Installer for another Proceed, and has replaced nothing: every file is made ready first
# and checked by size and MD5 (by size alone on a unit without md5). The QuickBoot script, its backup and
# its put-back are compared byte for byte, and a script a run left cut short is put back from its copy
# first (never from 1.17.4's qb_runtime.bak, which can be short). The binary goes in before its engine. A short or changed staged file
# removes the Installer and the stage, as Decline does. An Installer that will not uninstall keeps the
# result for its next start. Each answer runs once: a run cut short does not start over by itself at the
# next boot. A trigger the misc service does not clear (the unit still starting, or no answer) is
# cleared all the same, and an answer given while a run is ending is acted on. QuickBoot's setting goes
# back as the Installer noted it before its poke (on, without the note), and copies left beside their
# targets by a run that lost power go when the Installer does. The test that /system takes a write
# needs no command (the private root has no touch).
# A stuck am, pm or misc service does not hold the run up, old pidfiles stop only NEMESIS's own
# processes, NEMESIS's own files in the stage's folder stay, and each run logs its steps and errors.
# Runs the script in mksh when it is installed (bash otherwise); the unit's toolbox needs a unit or emulator.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

if [ "${NEMESIS_USBI_NS:-}" != 1 ]; then
    command -v unshare >/dev/null 2>&1 || { echo "FAIL: unshare is not installed"; exit 1; }
    unshare --user --map-root-user --mount true || {
        echo "FAIL: unshare user+mount namespace is not available (Ubuntu 24.04: sudo sysctl -w kernel.apparmor_restrict_unprivileged_userns=0)"
        exit 1
    }
    T=$(mktemp -d /tmp/nemesis-usbi.XXXXXX)
    trap 'rm -rf "$T"' EXIT
    P=$T/payload
    mkdir -p "$P"
    # the "ELF" is a script, so the install's run test and cacerts-install call run and are logged;
    # /bad-bin makes it fail, as a binary that cannot run on the unit
    printf '#!/system/bin/sh\n[ -e /bad-bin ] && exit 1\necho "nemesis $*" >> /log\n' > "$P/nemesis.bin"
    head -c 200000 /dev/urandom > "$P/NEMESIS.apk"
    head -c 50000 /dev/urandom > "$P/porter.jar"
    echo 7 > "$P/porter.out"
    head -c 3000 /dev/urandom > "$P/Installer.apk"
    python3 - "$ROOT/../USB package path/make_nemesis_installer.py" "$P" > "$P/nemesis" << 'EOF'
import importlib.util, sys
from pathlib import Path
spec = importlib.util.spec_from_file_location("mk", sys.argv[1])
mk = importlib.util.module_from_spec(spec)
spec.loader.exec_module(mk)
p = Path(sys.argv[2])
mk.ELF_PATH, mk.MANAGER_APK, mk.PORTER_PATH = p / "nemesis.bin", p / "NEMESIS.apk", p / "porter.jar"
mk.INSTALLER_APK = p / "Installer.apk"
sys.stdout.buffer.write(mk.build_control_script())
EOF
    BUILD=$(python3 -c 'import sys, zlib; print("%08x" % zlib.crc32(open(sys.argv[1], "rb").read()))' "$P/Installer.apk")
    UNIT_SH=$(command -v mksh || command -v bash)
    set +e
    NEMESIS_USBI_NS=1 USBI_T=$T USBI_BUILD=$BUILD UNIT_SH=$UNIT_SH unshare --user --map-root-user --mount bash "${BASH_SOURCE[0]}"
    status=$?
    set -e
    exit "$status"
fi

# ---- inside the namespace: a private root at $r
P=$USBI_T/payload
r=$USBI_T/r
mkdir -p "$r/usr/bin" "$r/usr/lib64" "$r/usr/lib/x86_64-linux-gnu" "$r/dev" "$r/system/bin" "$r/tmp" "$r/proc"
mount --bind /usr/bin "$r/usr/bin"
[ -d /usr/lib64 ] && mount --bind /usr/lib64 "$r/usr/lib64"
mount --bind /usr/lib/x86_64-linux-gnu "$r/usr/lib/x86_64-linux-gnu"
for n in null zero urandom; do
    touch "$r/dev/$n"
    mount --bind "/dev/$n" "$r/dev/$n"
done
# the script reads /proc for its time limits, pidfiles and the log's uptime
mount --rbind /proc "$r/proc"
ln -s usr/bin "$r/bin"
ln -s usr/lib64 "$r/lib64"
ln -s usr/lib "$r/lib"

B=$r/system/bin
ln -s "$UNIT_SH" "$B/sh"
for t in rm rmdir chmod mkdir cmp sync grep kill ls date df id; do ln -s "/usr/bin/$t" "$B/$t"; done
stub() { printf '#!/bin/sh\n%s\n' "$2" > "$B/$1"; chmod 755 "$B/$1"; }
# the unit's reboot asks init and never returns: the script must not call it
for t in reboot chown; do stub "$t" "echo \"$t \$*\" >> /log"; done
# properties are files in /props. /restart-works: init restarts the unit at once (the caller is gone)
stub setprop 'echo "setprop $*" >> /log; printf "%s" "$2" > "/props/$1"
[ "$1" = sys.powerctl ] && [ -e /restart-works ] && kill -9 $PPID
exit 0'
# /bad-copy: the Manager's copy comes out changed, at the right size. /short-bak: the QuickBoot
# script's backup comes out short
stub cp '/usr/bin/cp "$@"; rc=$?
for a; do last=$a; done
if [ -e /bad-copy ]; then
    case $last in */NEMESIS.apk.new) printf DAMAGED-ON-THE-WAY | /usr/bin/dd of="$last" bs=1 seek=7 conv=notrunc 2>/dev/null ;; esac
fi
[ -e /short-bak ] && case $last in */qb_runtime.orig.new) printf stock > "$last" ;; esac
exit $rc'
# /cut-qb-1, /cut-qb-2: the first or the second write into the QuickBoot script stops after the bytes
# the file names
stub cat 'case $(/usr/bin/readlink /proc/$$/fd/1 2>/dev/null) in
/system/etc/qb_runtime.sh)
    for f in /cut-qb-1 /cut-qb-2; do
        [ -e $f ] || continue
        n=$(/usr/bin/cat $f); /usr/bin/rm -f $f
        exec /usr/bin/head -c "$n" "$@"
    done ;;
esac
exec /usr/bin/cat "$@"'
# /bad-mv-bin: the new binary cannot take the old one's place
stub mv '[ -e /bad-mv-bin ] && [ "$1" = /system/xbin/nemesis.new ] && exit 1
exec /usr/bin/mv "$@"'
# toolbox prints "<md5>  <file>", as md5sum does. /no-md5: no such command; /odd-md5: another format
stub md5 '[ -e /no-md5 ] && exit 127
[ -e /odd-md5 ] && { echo "MD5 ($1) = $(/usr/bin/md5sum < "$1")"; exit 0; }
exec /usr/bin/md5sum "$1"'
# /am-hang, /svc-hang, /pm-hang: that command never returns (a busy or stuck system)
stub am 'echo "am $*" >> /log; [ -e /am-hang ] && exec /usr/bin/sleep 60; exit 0'
# The misc service: its 11-character call clears the trigger. /svc-early: it is not there until the unit
# has started; /svc-deaf: it answers and clears nothing; /answer-late: the owner answers during this call
stub service 'echo "service $*" >> /log
[ -e /svc-hang ] && exec /usr/bin/sleep 60
[ -e /answer-late ] && /usr/bin/mv /answer-late /storage/upgrade/NEMESISAGREEMENT
if [ -e /svc-early ] && [ "$(/usr/bin/cat /props/sys.boot_completed 2>/dev/null)" != 1 ]; then
    echo "service: Service com.hkmc.misc does not exist"; exit 10
fi
[ -e /svc-deaf ] && exit 0
case "$*" in *NEMESISSVCX*) /usr/bin/rm -f /props/persist.sys.swverify ;; esac
exit 0'
stub getprop '[ "$1" = ro.build.product ] && echo TEST.USA.0000.V000.000.000000; [ -f "/props/$1" ] && /usr/bin/cat "/props/$1"; exit 0'
stub getenforce 'echo Disabled'
# /pm-stuck: the Installer does not uninstall, so pm path still names its file
stub pm 'echo "pm $*" >> /log; [ -e /pm-hang ] && exec /usr/bin/sleep 60; [ "$1" = path ] && [ -e /pm-stuck ] && echo package:/data/app/NEMESIS-Installer.apk; exit 0'
# /cut-mount: power lost mid-install (the script is killed at the remount). /real-mount: /system
# really changes between read-only and writable
stub mount '[ -e /fail-mount ] && exit 1; [ -e /cut-mount ] && kill -9 $PPID; echo "mount $*" >> /log
if [ -e /real-mount ]; then
    case "$*" in
      *remount,rw*) /usr/bin/mount -o remount,bind,rw /system ;;
      *remount,ro*) /usr/bin/mount -o remount,bind,ro /system ;;
    esac
fi'
# a second of the unit's is 20 ms here, so the time limits run out quickly
stub sleep 'exec /usr/bin/sleep 0.02'
case $UNIT_SH in *mksh) ;; *) stub print '[ "$1" = -r ] && shift; [ "$1" = -- ] && shift; printf "%s\n" "$*"' ;; esac
printf '/system/bin/linker\ncom.android.internal.os.ZygoteInit\nNO_ADDR_COMPAT_LAYOUT_FIXUP\n' > "$B/app_process"

S=$r/data/local/tmp/nemesis
U=$r/storage/upgrade
fail=0
check() { local name=$1; shift; if "$@"; then echo "ok    $name"; else echo "FAIL  $name"; fail=1; fi; }
logged() { grep -q -- "$1" "$r/log"; }
told() { grep -F -- "TOAST_MESSAGE NEMESIS was not installed: " "$r/log" | grep -q -F -- "$1"; }
in_log() { grep -q -F -- "$1" "$U/NEMESIS-script.log"; }
step_is() { [ "$(sed -n 2p "$U/NEMESISSTEP" 2>/dev/null)" = "$1" ]; }
not() { ! "$@"; }
restart_asked() { logged "^setprop sys.powerctl reboot"; }
trigger_off() { [ "$(cat "$r/props/persist.sys.swverify" 2>/dev/null)" != nemesis ]; }
calls() { grep -c -- "$1" "$r/log" || true; }
qb_is() { [ "$(cat "$r/props/persist.sys.QB.use.allow" 2>/dev/null)" = "$1" ]; }

reset() {
    rm -rf "$r/system/xbin" "$r/system/app" "$r/system/etc" "$r/data" "$r/storage" "$r/cache" "$r/fail-mount" "$r/cut-mount" "$r/pm-stuck" \
        "$r/pm-hang" "$r/am-hang" "$r/svc-hang" "$r/bad-bin" "$r/restart-works" "$r/svc-early" "$r/svc-deaf" "$r/answer-late" \
        "$r/no-md5" "$r/odd-md5" "$r/bad-copy" "$r/real-mount" "$r/props" "$r/short-bak" "$r/cut-qb-1" "$r/cut-qb-2" \
        "$r/bad-mv-bin"
    mkdir -p "$r/system/xbin" "$r/system/app" "$r/system/etc" "$S" "$r/data/app" "$U" "$r/cache" "$r/props"
    printf 1 > "$r/props/sys.boot_completed"
    printf 'stock line\n' > "$r/system/etc/qb_runtime.sh"
    cp "$P/nemesis" "$P/nemesis.bin" "$P/NEMESIS.apk" "$P/porter.jar" "$S/"
    chmod 755 "$S/nemesis" "$S/nemesis.bin"
    echo apk > "$r/data/app/NEMESIS-Installer.apk"
    : > "$r/log"
}

run() { # run [agreement line]: the control script as init starts it, the trigger set by the answer's poke
    [ $# = 0 ] || { printf '%s\n' "$1" > "$U/NEMESISAGREEMENT"; printf nemesis > "$r/props/persist.sys.swverify"; }
    set +e
    t0=$(date +%s)
    chroot "$r" /system/bin/sh /data/local/tmp/nemesis/nemesis > "$r/out" 2>&1
    rc=$?
    took=$(($(date +%s) - t0))
    set -e
    settle
}

settle() { # toasts the run left in the background: let them finish (2 s), then stop what is left
    local n=0 busy
    while :; do
        busy=$(find /proc/[0-9]*/root -maxdepth 0 -lname "$r" 2>/dev/null | cut -d/ -f3 || true)
        [ -n "$busy" ] || return 0
        n=$((n + 1))
        [ $n -lt 100 ] || kill -9 $busy 2>/dev/null || true
        [ $n -lt 150 ] || return 0
        sleep 0.02
    done
}

installed() { # a finished install, restarted, with the Installer and the stage gone
    check "$1: exit 0" [ "$rc" = 0 ]
    check "$1: binary placed" cmp -s "$P/nemesis.bin" "$r/system/xbin/nemesis"
    check "$1: binary is setuid" [ "$(stat -c %a "$r/system/xbin/nemesis")" = 4755 ]
    check "$1: Manager placed" cmp -s "$P/NEMESIS.apk" "$r/system/app/NEMESIS.apk"
    check "$1: boot script" [ -x "$r/system/etc/install-recovery.sh" ]
    check "$1: QuickBoot hook" grep -q NEMESIS_QB_HOOK "$r/system/etc/qb_runtime.sh"
    check "$1: LivePatch engine" cmp -s "$P/porter.jar" "$r/data/nemesis/livepatch/engine/porter.jar"
    check "$1: root CAs offered" logged "nemesis cacerts-install"
    check "$1: restart asked of init" restart_asked
    check "$1: the unit's reboot command not used" not logged "^reboot"
    check "$1: trigger cleared" trigger_off
    check "$1: stage removed" [ ! -e "$S" ]
    check "$1: Installer removed" logged "pm uninstall com.nemesis.installer"
    check "$1: no result left" [ ! -e "$U/NEMESISRESULT" ]
    check "$1: no start mark left" [ ! -e "$U/NEMESISSTARTED" ]
    check "$1: no step left" [ ! -e "$U/NEMESISSTEP" ]
    check "$1: log: result" in_log "result: installed"
    check "$1: log: install steps" in_log "step: putting NEMESIS in place"
    check "$1: new binary run before the swap" logged "^nemesis version"
    check "$1: no copies left beside the targets" no_copies
    check "$1: engine version written" [ "$(cat "$r/data/nemesis/livepatch/engine/porter.out" 2>/dev/null)" = 7 ]
    # the stand-in unit stays up, so the finisher goes on: NEMESIS's own restart, then the owner
    check "$1: still up: NEMESIS's own restart" logged "^nemesis reboot"
    check "$1: still up: the owner is asked" logged "Restart it to start NEMESIS"
}

result_is() { # result_is <case> <token> <state>: the run's end, put in place whole
    check "$1: result token" [ "$(sed -n 1p "$U/NEMESISRESULT" 2>/dev/null)" = "$2" ]
    check "$1: result $3" [ "$(sed -n 2p "$U/NEMESISRESULT" 2>/dev/null)" = "$3" ]
    check "$1: no partial result" [ ! -e "$U/NEMESISRESULT.new" ]
}

kept() { # kept <case> <token> <reason text> <step>: stopped, no restart, everything kept for a retry
    check "$1: exit 1" [ "$rc" = 1 ]
    check "$1: step shown" step_is "$4"
    check "$1: log: what failed" in_log "failed to ${3#could not } (exit "
    check "$1: no restart" not restart_asked
    result_is "$1" "$2" failed
    check "$1: result reason" grep -q -F -- "$3" "$U/NEMESISRESULT"
    check "$1: start mark" [ "$(head -n 1 "$U/NEMESISSTARTED" 2>/dev/null)" = "$2" ]
    check "$1: owner told" told "$3"
    check "$1: stage kept" [ -f "$S/nemesis" -a -f "$S/nemesis.bin" ]
    check "$1: Installer kept" [ -f "$r/data/app/NEMESIS-Installer.apk" ]
    check "$1: Installer not uninstalled" not logged "pm uninstall"
    check "$1: agreement cleared" [ ! -e "$U/NEMESISAGREEMENT" ]
    check "$1: misc service asked to clear the trigger" logged "service call com.hkmc.misc 6 s16 NEMESISSVCX"
    check "$1: trigger cleared" trigger_off
    check "$1: QuickBoot allowed again" logged "setprop persist.sys.QB.use.allow true"
}

dropped() { # dropped <case> <file>: a short stage, which Proceed cannot fix: the Installer and the stage go
    check "$1: exit 0" [ "$rc" = 0 ]
    check "$1: no restart" not restart_asked
    check "$1: owner told" told "incomplete or damaged ($2). Run the installation from the USB stick again."
    check "$1: Installer removed" logged "pm uninstall com.nemesis.installer"
    check "$1: Installer APK removed" [ ! -e "$r/data/app/NEMESIS-Installer.apk" ]
    check "$1: stage removed" [ ! -e "$S" ]
    check "$1: agreement cleared" [ ! -e "$U/NEMESISAGREEMENT" ]
    check "$1: misc service asked to clear the trigger" logged "service call com.hkmc.misc 6 s16 NEMESISSVCX"
    check "$1: trigger cleared" trigger_off
    check "$1: QuickBoot allowed again" logged "setprop persist.sys.QB.use.allow true"
    check "$1: /system not remounted" not logged "^mount"
    check "$1: no result left" [ ! -e "$U/NEMESISRESULT" ]
}

idle() { # idle <case>: no answer to act on: clears the trigger and leaves the rest for the Installer
    check "$1: exit 0" [ "$rc" = 0 ]
    check "$1: nothing installed" [ ! -e "$r/system/xbin/nemesis" -a ! -e "$r/system/app/NEMESIS.apk" ]
    check "$1: no restart" not restart_asked
    check "$1: misc service asked to clear the trigger" logged "service call com.hkmc.misc 6 s16 NEMESISSVCX"
    check "$1: trigger cleared" trigger_off
    check "$1: QuickBoot allowed again" logged "setprop persist.sys.QB.use.allow true"
    check "$1: Installer kept" [ -f "$r/data/app/NEMESIS-Installer.apk" ]
    check "$1: Installer not uninstalled" not logged "pm uninstall"
    check "$1: stage kept" [ -f "$S/nemesis" -a -f "$S/NEMESIS.apk" ]
}

ro_system() { mount --bind "$r/system" "$r/system"; mount -o remount,bind,ro "$r/system"; } # a remount that did not take
rw_system() { umount "$r/system"; }
no_copies() { [ ! -e "$r/system/xbin/nemesis.new" -a ! -e "$r/system/app/NEMESIS.apk.new" -a ! -e "$r/system/etc/install-recovery.sh.new" \
    -a ! -e "$r/data/nemesis/qb_runtime.new" -a ! -e "$r/data/nemesis/qb_runtime.orig" -a ! -e "$r/data/nemesis/qb_runtime.orig.new" \
    -a ! -e "$r/data/nemesis/livepatch/engine/porter.jar.new" \
    -a ! -e "$r/data/nemesis/livepatch/engine/porter.out.new" ]; }
# with_old: a NEMESIS already on the unit. all_old <case>: a failed step replaced none of its files
with_old() {
    mkdir -p "$r/data/nemesis/livepatch/engine"
    for f in system/xbin/nemesis system/app/NEMESIS.apk system/etc/install-recovery.sh data/nemesis/livepatch/engine/porter.jar \
             data/nemesis/livepatch/engine/porter.out; do echo old > "$r/$f"; done
}
all_old() {
    local f
    for f in system/xbin/nemesis system/app/NEMESIS.apk system/etc/install-recovery.sh data/nemesis/livepatch/engine/porter.jar \
             data/nemesis/livepatch/engine/porter.out; do
        check "$1: old ${f##*/} kept" [ "$(cat "$r/$f" 2>/dev/null)" = old ]
    done
    check "$1: QuickBoot script as it was" [ "$(cat "$r/system/etc/qb_runtime.sh")" = "stock line" ]
    check "$1: no copies left" no_copies
}
# none_placed <case>: on a unit without NEMESIS, a failed step put none of its files in place
none_placed() {
    check "$1: nothing put in place" [ ! -e "$r/system/xbin/nemesis" -a ! -e "$r/system/app/NEMESIS.apk" \
        -a ! -e "$r/system/etc/install-recovery.sh" -a ! -e "$r/data/nemesis/livepatch/engine/porter.jar" ]
    check "$1: QuickBoot script as it was" [ "$(cat "$r/system/etc/qb_runtime.sh")" = "stock line" ]
}
alive() { local st; st=$(cut -d' ' -f3 "/proc/$1/stat" 2>/dev/null || true); [ -n "$st" ] && [ "$st" != Z ]; }
untouched() { check "$1: /system untouched" [ -z "$(ls -A "$r/system/xbin")" -a -z "$(ls -A "$r/system/app")" ]; }

reset; run "1 t-ok"; installed "finished install"
cp "$r/system/etc/qb_runtime.sh" "$USBI_T/qb-hooked"  # the QuickBoot script as an install leaves it
check "log: what is installed" in_log "installs NEMESIS "
check "log: the Installer's build" in_log "installer build $USBI_BUILD"
check "log: the unit" in_log "unit: TEST.USA.0000.V000.000.000000"
check "log: staged files listed" in_log "porter.jar"
check "log: readable by the Installer" [ "$(stat -c %a "$U/NEMESIS-script.log")" = 644 ]
check "log: files checked by MD5" in_log "checked by size and MD5"
check "the known file for the md5 check is gone" [ ! -e "$U/NEMESISMD5" ]

# The unit restarts at the first request: nothing after it runs
reset; touch "$r/restart-works"; run "1 t-rs"
check "restart at the first request: asked of init" restart_asked
check "restart at the first request: nothing more" not logged "^nemesis reboot"
check "restart at the first request: the owner not asked" not logged "Restart it to start NEMESIS"

# A unit without md5, or with one that prints something else: the sizes decide, and it installs
reset; touch "$r/no-md5"; run "1 t-nomd5"; installed "no md5 on the unit"
check "no md5 on the unit: logged" in_log "no usable md5 on this unit"
reset; touch "$r/odd-md5"; run "1 t-oddmd5"; installed "md5 of another kind"
check "md5 of another kind: logged" in_log "no usable md5 on this unit"

# An installed NEMESIS keeps its own files in the stage's folder: only the stick's go
reset; ln -s /data/nemesis/stage "$S/stage"; echo log > "$S/nemesis.log"; run "1 t-own"
check "NEMESIS's folder: staged files removed" [ ! -e "$S/nemesis" -a ! -e "$S/nemesis.bin" -a ! -e "$S/NEMESIS.apk" -a ! -e "$S/porter.jar" ]
check "NEMESIS's folder: its link kept" [ -L "$S/stage" ]
check "NEMESIS's folder: its log kept" [ -f "$S/nemesis.log" ]

# Old pidfiles: NEMESIS's program is stopped; a number now used by this script or the Installer is not
reset; mkdir -p "$r/data/nemesis/pids"
bash -c 'exec -a /system/xbin/nemesis /usr/bin/sleep 60' & daemon=$!
bash -c 'exec -a /data/local/tmp/nemesis/nemesis /usr/bin/sleep 60' & script=$!
bash -c 'exec -a com.nemesis.installer /usr/bin/sleep 60' & app=$!
sleep 0.2
echo $daemon > "$r/data/nemesis/watchdog.pid"; echo $script > "$r/data/nemesis/svcmgr.pid"
echo $app > "$r/data/nemesis/pids/usb-handler+usb-handler"
run "1 t-pids"
check "old pidfiles: NEMESIS stopped" not alive $daemon
check "old pidfiles: a script of that name kept" alive $script
check "old pidfiles: the Installer kept" alive $app
kill -9 $daemon $script $app 2>/dev/null || true; wait $daemon $script $app 2>/dev/null || true
installed "old pidfiles"

# Commands that never return: the run still ends, within the time limits
reset; touch "$r/am-hang"; run "1 t-am"
installed "toasts stuck"; check "toasts stuck: not held up" [ "$took" -lt 10 ]
reset; touch "$r/svc-hang"; run "0 t-svc"
check "misc service stuck: exit 0" [ "$rc" = 0 ]; check "misc service stuck: not held up" [ "$took" -lt 10 ]
check "misc service stuck: Installer removed" logged "pm uninstall com.nemesis.installer"
check "misc service stuck: QuickBoot allowed again" logged "setprop persist.sys.QB.use.allow true"
check "misc service stuck: logged" in_log "gave up after service call"
check "misc service stuck: asked once" [ "$(calls "^service call")" = 1 ]
check "misc service stuck: trigger cleared all the same" trigger_off
check "misc service stuck: cleared directly" logged "^setprop persist.sys.swverify"

# The misc service answers and clears nothing
reset; touch "$r/svc-deaf"; run "0 t-deaf"
check "misc service clears nothing: exit 0" [ "$rc" = 0 ]
check "misc service clears nothing: trigger cleared all the same" trigger_off
check "misc service clears nothing: logged" in_log "the misc service did not clear the trigger"
reset; touch "$r/pm-hang"; run "1 t-pm"
check "pm stuck: exit 0" [ "$rc" = 0 ]; check "pm stuck: not held up" [ "$took" -lt 15 ]
check "pm stuck: restarts" restart_asked
result_is "pm stuck" t-pm installed
check "pm stuck: logged" in_log "gave up after pm uninstall"
check "pm stuck: owner told" logged "could not remove itself"

reset; truncate -s -1 "$S/NEMESIS.apk"; run "1 t-short"
dropped "short staged APK" NEMESIS.apk; untouched "short staged APK"

reset; rm "$S/porter.jar"; run "1 t-missing"
dropped "missing staged jar" porter.jar; untouched "missing staged jar"

# A staged file of the right size that is not what the stick was built with
reset; printf DAMAGED-BY-A-BAD-STICK | dd of="$S/NEMESIS.apk" bs=1 seek=100 conv=notrunc 2>/dev/null; run "1 t-damaged"
dropped "changed staged APK" NEMESIS.apk; untouched "changed staged APK"
check "changed staged APK: log: the sums" in_log "NEMESIS.apk has MD5"

reset; touch "$r/fail-mount"; ro_system; run "1 t-ro"
kept "remount fails" t-ro "could not make /system writable" "making /system writable"; rw_system; untouched "remount fails"

# The remount says it failed, but /system takes writes (it was writable already): the write test decides
reset; touch "$r/fail-mount"; run "1 t-rw"; installed "remount fails, /system writable"

reset; mkdir "$r/system/etc/install-recovery.sh.new"; run "1 t-boot"
kept "boot script blocked" t-boot "could not write the NEMESIS boot script" "writing the boot scripts"
none_placed "boot script blocked"

reset; mount -t tmpfs -o size=64k tmpfs "$r/system/app"; echo old > "$r/system/app/NEMESIS.apk"; run "1 t-full"
kept "/system full" t-full "could not copy NEMESIS Manager to /system" "copying NEMESIS Manager"
check "/system full: log: the copy's error" in_log "No space left"
check "/system full: the old Manager kept" [ "$(cat "$r/system/app/NEMESIS.apk")" = old ]
check "/system full: no copy left" [ ! -e "$r/system/app/NEMESIS.apk.new" ]
check "/system full: the binary and the engine not put in place" [ ! -e "$r/system/xbin/nemesis" -a ! -e "$r/data/nemesis/livepatch/engine/porter.jar" ]
umount "$r/system/app"

# Over a working NEMESIS, a late failure replaces none of its files: no mix of two versions
reset; with_old; touch "$r/bad-copy"; run "1 t-mix"
kept "changed copy of the Manager" t-mix "could not copy all of NEMESIS Manager to /system" "copying NEMESIS Manager"
all_old "changed copy of the Manager"
check "changed copy of the Manager: log: the sums" in_log "NEMESIS.apk.new has MD5"
reset; with_old; mkdir "$r/system/etc/install-recovery.sh.new"; run "1 t-mix2"
kept "boot script blocked over NEMESIS" t-mix2 "could not write the NEMESIS boot script" "writing the boot scripts"
rmdir "$r/system/etc/install-recovery.sh.new"; all_old "boot script blocked over NEMESIS"

# The QuickBoot script will not take the write: it keeps its stock text and no copies are left
reset; mount --bind "$r/system/etc/qb_runtime.sh" "$r/system/etc/qb_runtime.sh"
mount -o remount,bind,ro "$r/system/etc/qb_runtime.sh"; run "1 t-qb"; umount "$r/system/etc/qb_runtime.sh"
kept "QuickBoot script blocked" t-qb "could not add NEMESIS to the QuickBoot script" "putting NEMESIS in place"
none_placed "QuickBoot script blocked"
check "QuickBoot script blocked: no copies left" no_copies

# The QuickBoot script's backup and its write are compared byte for byte, also on a unit without md5
reset; touch "$r/no-md5" "$r/short-bak"; run "1 t-qbbak"
kept "QuickBoot backup short" t-qbbak "could not keep a copy of the QuickBoot script" "writing the boot scripts"
none_placed "QuickBoot backup short"
check "QuickBoot backup short: no copies left" no_copies
reset; touch "$r/no-md5"; echo 40 > "$r/cut-qb-1"; run "1 t-qbcut"
kept "QuickBoot write stops inside the hook" t-qbcut "could not add NEMESIS to the QuickBoot script" "putting NEMESIS in place"
none_placed "QuickBoot write stops inside the hook"
check "QuickBoot write stops inside the hook: no copies left" no_copies
# ...and when putting it back falls short too, its copy stays, and the next run puts it back first
reset; echo 40 > "$r/cut-qb-1"; echo 5 > "$r/cut-qb-2"; run "1 t-qbback"
kept "QuickBoot not put back" t-qbback "could not put the QuickBoot script back whole. Its original stays in /data/nemesis/qb_runtime.orig" \
    "putting NEMESIS in place"
check "QuickBoot not put back: its copy kept" [ "$(cat "$r/data/nemesis/qb_runtime.orig")" = "stock line" ]
check "QuickBoot not put back: the other copies gone" [ ! -e "$r/system/xbin/nemesis.new" -a ! -e "$r/system/app/NEMESIS.apk.new" ]
check "QuickBoot not put back: nothing else put in place" [ ! -e "$r/system/xbin/nemesis" -a ! -e "$r/data/nemesis/livepatch/engine/porter.jar" ]
: > "$r/log"; run "1 t-qbback2"
installed "Proceed after the QuickBoot script was not put back"
check "Proceed after the QuickBoot script was not put back: put back, then hooked" cmp -s "$USBI_T/qb-hooked" "$r/system/etc/qb_runtime.sh"

# A power cut while the QuickBoot script was written leaves it part written and the original in its
# copy, with the other copies of that run. Decline, and a retry that fails early, keep the copy until
# the script is put back from it; Proceed puts it back first.
cut_qb() { # cut_qb <bytes of the hooked script left in the live one>
    mkdir -p "$r/data/nemesis/livepatch/engine"
    cp "$USBI_T/qb-hooked" "$r/data/nemesis/qb_runtime.new"
    printf 'stock line\n' > "$r/data/nemesis/qb_runtime.orig"
    head -c "$1" "$USBI_T/qb-hooked" > "$r/system/etc/qb_runtime.sh"
    for f in system/xbin/nemesis.new system/app/NEMESIS.apk.new system/etc/install-recovery.sh.new \
             data/nemesis/livepatch/engine/porter.jar.new; do echo cut > "$r/$f"; done
}
reset; cut_qb 40; run "0 t-qbcut0"
check "QuickBoot write cut, then Decline: exit 0" [ "$rc" = 0 ]
check "QuickBoot write cut, then Decline: put back" [ "$(cat "$r/system/etc/qb_runtime.sh")" = "stock line" ]
check "QuickBoot write cut, then Decline: no copies left" no_copies
check "QuickBoot write cut, then Decline: logged" in_log "putting the QuickBoot script back from its copy"
reset; cut_qb 40; touch "$r/fail-mount"; ro_system; run "1 t-qbcutro"; rw_system
check "QuickBoot write cut, then a retry that fails early: its copy kept" [ "$(cat "$r/data/nemesis/qb_runtime.orig")" = "stock line" ]
check "QuickBoot write cut, then a retry that fails early: the hooked one kept" cmp -s "$USBI_T/qb-hooked" "$r/data/nemesis/qb_runtime.new"
rm "$r/fail-mount"; : > "$r/log"; run "1 t-qbcut1"
installed "QuickBoot write cut, then Proceed"
check "QuickBoot write cut, then Proceed: put back, then hooked" cmp -s "$USBI_T/qb-hooked" "$r/system/etc/qb_runtime.sh"
check "QuickBoot write cut, then Proceed: logged" in_log "putting the QuickBoot script back from its copy"
# ...a /system that cannot be made writable keeps the copy for a later run
reset; cut_qb 40; touch "$r/fail-mount"; ro_system; run "0 t-qbcutstuck"; rw_system
check "QuickBoot write cut, /system stuck read-only, Decline: its copy kept" [ "$(cat "$r/data/nemesis/qb_runtime.orig")" = "stock line" ]
check "QuickBoot write cut, /system stuck read-only, Decline: Installer removed" logged "pm uninstall com.nemesis.installer"
# ...a cut after the write was whole keeps the hook, and one before it began changes nothing
reset; cut_qb 100000; run "0 t-qbdone"
check "cut after the QuickBoot write, then Decline: the hook kept" cmp -s "$USBI_T/qb-hooked" "$r/system/etc/qb_runtime.sh"
check "cut after the QuickBoot write, then Decline: no copies left" no_copies
reset; cut_qb 0; printf 'stock line\n' > "$r/system/etc/qb_runtime.sh"; rm "$r/data/nemesis/qb_runtime.orig"
echo sto > "$r/data/nemesis/qb_runtime.orig.new"; run "0 t-qbbaknew"
check "cut while the QuickBoot copy was made, then Decline: the script as it was" [ "$(cat "$r/system/etc/qb_runtime.sh")" = "stock line" ]
check "cut while the QuickBoot copy was made, then Decline: no copies left" no_copies
# 1.17.4 copied the QuickBoot script to qb_runtime.bak in place, so a power cut can leave that copy short
# while the script itself is whole. It is never put back, and it is left as it is.
old_bak() {
    mkdir -p "$r/data/nemesis"; echo sto > "$r/data/nemesis/qb_runtime.bak"
    cp "$USBI_T/qb-hooked" "$r/data/nemesis/qb_runtime.new"
}
reset; old_bak; run "0 t-oldbak0"
check "1.17.4's short copy, then Decline: the script as it was" [ "$(cat "$r/system/etc/qb_runtime.sh")" = "stock line" ]
check "1.17.4's short copy, then Decline: that copy left as it is" [ "$(cat "$r/data/nemesis/qb_runtime.bak")" = sto ]
reset; old_bak; run "1 t-oldbak1"
installed "1.17.4's short copy, then Proceed"
check "1.17.4's short copy, then Proceed: hooked from the script as it was" cmp -s "$USBI_T/qb-hooked" "$r/system/etc/qb_runtime.sh"
check "1.17.4's short copy, then Proceed: that copy left as it is" [ "$(cat "$r/data/nemesis/qb_runtime.bak")" = sto ]

# Over a working NEMESIS, a binary that cannot take its place leaves the old one with its own engine
reset; with_old; touch "$r/bad-mv-bin"; run "1 t-mvbin"
kept "binary will not go in" t-mvbin "could not put the NEMESIS binary in place" "putting NEMESIS in place"
check "binary will not go in: old binary kept" [ "$(cat "$r/system/xbin/nemesis")" = old ]
check "binary will not go in: old engine kept" [ "$(cat "$r/data/nemesis/livepatch/engine/porter.jar")" = old ]
check "binary will not go in: old engine version kept" [ "$(cat "$r/data/nemesis/livepatch/engine/porter.out")" = old ]
check "binary will not go in: no copies left" no_copies

# Over a working NEMESIS, a new binary that will not run on the unit replaces nothing
reset; with_old; touch "$r/bad-bin"; run "1 t-bad"
kept "new binary will not run" t-bad "could not run the new NEMESIS binary on this unit" "copying the NEMESIS binary"
all_old "new binary will not run"

# A reinstall over NEMESIS: the files are replaced, and the QuickBoot hook is not added twice
reset; echo old > "$r/system/xbin/nemesis"; echo old > "$r/system/app/NEMESIS.apk"; run "1 t-re1"
mkdir -p "$S"; cp "$P/nemesis" "$P/nemesis.bin" "$P/NEMESIS.apk" "$P/porter.jar" "$S/"; chmod 755 "$S/nemesis" "$S/nemesis.bin"
echo apk > "$r/data/app/NEMESIS-Installer.apk"; : > "$r/log"; run "1 t-re2"
installed "reinstall"
check "reinstall: one QuickBoot hook" [ "$(grep -c NEMESIS_QB_HOOK "$r/system/etc/qb_runtime.sh")" = 1 ]

# A failed install leaves NEMESIS running: its processes are stopped only once the install went through
reset; mkdir -p "$r/data/nemesis"; bash -c 'exec -a /system/xbin/nemesis /usr/bin/sleep 60' & daemon=$!
sleep 0.2; echo $daemon > "$r/data/nemesis/watchdog.pid"
touch "$r/fail-mount"; ro_system; run "1 t-keep"; rw_system
check "failed install: NEMESIS left running" alive $daemon
kill -9 $daemon 2>/dev/null || true; wait $daemon 2>/dev/null || true

reset; touch "$r/fail-mount"; ro_system; run "1 t-first"; rw_system; rm "$r/fail-mount"; : > "$r/log"; run "1 t-again"
installed "Proceed again after a failure"

reset; run "0 t-no"
check "declined: exit 0" [ "$rc" = 0 ]
check "declined: nothing installed" [ ! -e "$r/system/xbin/nemesis" ]
check "declined: no restart" not restart_asked
check "declined: Installer removed" logged "pm uninstall com.nemesis.installer"
check "declined: stage removed" [ ! -e "$S" ]
check "declined: no start mark left" [ ! -e "$U/NEMESISSTARTED" ]
check "declined: no result left" [ ! -e "$U/NEMESISRESULT" ]
check "declined: /system not remounted" not logged "^mount"

# QuickBoot's setting goes back as the Installer noted it before its poke turned it off, and the note
# goes with the Installer. Without the note, or with one that says nothing known, it is turned on.
reset; echo "was=false" > "$U/NEMESISQB"; printf false > "$r/props/persist.sys.QB.use.allow"; run "1 t-qboff"
installed "QuickBoot was off"
check "QuickBoot was off: left off" qb_is false
check "QuickBoot was off: never turned on" not logged "^setprop persist.sys.QB.use.allow true"
check "QuickBoot was off: the note is in the log" in_log "(was=false)"
check "QuickBoot was off: the note went with the Installer" [ ! -e "$U/NEMESISQB" ]
reset; echo "was=" > "$U/NEMESISQB"; printf false > "$r/props/persist.sys.QB.use.allow"; run "0 t-qbunset"
check "QuickBoot was not set: emptied again" qb_is ""
check "QuickBoot was not set: the note went with the Installer" [ ! -e "$U/NEMESISQB" ]
reset; echo "was=true" > "$U/NEMESISQB"; printf false > "$r/props/persist.sys.QB.use.allow"
touch "$r/fail-mount"; ro_system; run "1 t-qbfail"; rw_system
check "QuickBoot was on, failed run: on again" qb_is true
check "QuickBoot was on, failed run: the note stays for the next press" [ -f "$U/NEMESISQB" ]
reset; echo "something else" > "$U/NEMESISQB"; printf false > "$r/props/persist.sys.QB.use.allow"; run "0 t-qbodd"
check "QuickBoot note of another kind: turned on" qb_is true

# Copies left beside their targets by a run that lost power go when the Installer goes, also from a
# read-only /system, which is read-only again afterwards. NEMESIS's own files are not touched.
leave_copies() {
    local f
    for f in system/xbin/nemesis.new system/app/NEMESIS.apk.new system/etc/install-recovery.sh.new \
             data/nemesis/livepatch/engine/porter.jar.new data/nemesis/qb_runtime.orig.new; do echo cut > "$r/$f"; done
    cp "$r/system/etc/qb_runtime.sh" "$r/data/nemesis/qb_runtime.orig"  # its copy, whole once named
}
system_ro() { ! touch "$r/system/.probe" 2>/dev/null; }
reset; with_old; leave_copies; run "0 t-left"
check "Decline after a cut-short run: exit 0" [ "$rc" = 0 ]
all_old "Decline after a cut-short run"
check "Decline after a cut-short run: logged" in_log "removing the copies an earlier run left"
check "Decline after a cut-short run: /system not remounted" not logged "^mount"
reset; with_old; leave_copies; touch "$r/real-mount"; ro_system; run "0 t-leftro"
check "Decline after a cut-short run, read-only /system: exit 0" [ "$rc" = 0 ]
check "Decline after a cut-short run, read-only /system: read-only again" system_ro
rw_system; all_old "Decline after a cut-short run, read-only /system"
check "Decline after a cut-short run, read-only /system: Installer removed" logged "pm uninstall com.nemesis.installer"
# ...and where /system cannot be made writable, the run ends as it would
reset; with_old; leave_copies; touch "$r/fail-mount"; ro_system; run "0 t-leftstuck"; rw_system
check "copies that cannot be removed: exit 0" [ "$rc" = 0 ]
check "copies that cannot be removed: logged" in_log "some of the copies could not be removed"
check "copies that cannot be removed: Installer removed" logged "pm uninstall com.nemesis.installer"
check "copies that cannot be removed: stage removed" [ ! -e "$S" ]

# The Installer will not uninstall: the run still ends as it would, and its result waits for the Installer
reset; touch "$r/pm-stuck"; run "1 t-stays"
check "installed, Installer stays: exit 0" [ "$rc" = 0 ]
check "installed, Installer stays: binary placed" cmp -s "$P/nemesis.bin" "$r/system/xbin/nemesis"
check "installed, Installer stays: restarts" restart_asked
result_is "installed, Installer stays" t-stays installed
check "installed, Installer stays: owner told" logged "could not remove itself"
check "installed, Installer stays: start mark cleared" [ ! -e "$U/NEMESISSTARTED" ]

reset; touch "$r/pm-stuck"; run "0 t-dstays"
check "declined, Installer stays: exit 0" [ "$rc" = 0 ]
check "declined, Installer stays: no restart" not restart_asked
result_is "declined, Installer stays" t-dstays declined
check "declined, Installer stays: owner told" logged "could not remove itself"

reset; run; idle "no answer yet"
check "no answer yet: no start mark" [ ! -e "$U/NEMESISSTARTED" ]
check "no answer yet: the trigger left alone when it is off" not logged "^setprop persist.sys.swverify"

# A trigger left on starts the script while the unit is still starting, before the misc service is
# there: it waits for the unit and asks again, and the misc service clears it
reset; printf nemesis > "$r/props/persist.sys.swverify"; rm "$r/props/sys.boot_completed"; touch "$r/svc-early"
(sleep 0.4; printf 1 > "$r/props/sys.boot_completed") & run; wait
idle "started with the unit"
check "started with the unit: waited" in_log "waiting to ask again"
check "started with the unit: asked again once the unit was up" [ "$(calls "^service call")" = 2 ]
check "started with the unit: cleared by the misc service" not logged "^setprop persist.sys.swverify"

# The unit never says it has started and the misc service never comes: the wait ends, and the trigger goes
reset; printf nemesis > "$r/props/persist.sys.swverify"; rm "$r/props/sys.boot_completed"; touch "$r/svc-early"; run
idle "the unit never finishes starting"
check "the unit never finishes starting: not held up for ever" [ "$took" -lt 15 ]
check "the unit never finishes starting: cleared directly" logged "^setprop persist.sys.swverify"

# An answer given while a run is ending is acted on: init would not start the script for it
reset; printf nemesis > "$r/props/persist.sys.swverify"; echo "1 t-late" > "$r/answer-late"; run
check "answer while a run was ending: logged" in_log "an answer came in while this run was ending"
installed "answer while a run was ending"
reset; touch "$r/fail-mount"; ro_system; echo "0 t-late2" > "$r/answer-late"; run "1 t-fails"; rw_system
check "Decline while a failed run was ending: exit 0" [ "$rc" = 0 ]
check "Decline while a failed run was ending: Installer removed" logged "pm uninstall com.nemesis.installer"
check "Decline while a failed run was ending: stage removed" [ ! -e "$S" ]
check "Decline while a failed run was ending: no restart" not restart_asked
# ...but a run's own answer that could not be removed is not acted on twice
reset; printf '1 t-stuck\n' > "$r/stuck"; touch "$U/NEMESISAGREEMENT"; mount --bind "$r/stuck" "$U/NEMESISAGREEMENT"
touch "$r/fail-mount"; ro_system; run; rw_system; umount "$U/NEMESISAGREEMENT"; rm -f "$r/stuck"
check "answer that cannot be removed: one run" [ "$rc" = 1 ]
check "answer that cannot be removed: not started over" not in_log "an answer came in while this run was ending"

reset; touch "$r/cut-mount"; run "1 t-cut"
check "cut short: the run was killed" [ "$rc" = 137 ]
check "cut short: agreement used up" [ ! -e "$U/NEMESISAGREEMENT" ]
check "cut short: start mark kept" [ "$(head -n 1 "$U/NEMESISSTARTED" 2>/dev/null)" = t-cut ]
rm "$r/cut-mount"; : > "$r/log"; run
idle "next boot after a cut-short run"
: > "$r/log"; run "1 t-after-cut"
installed "Proceed after a cut-short run"

echo "shell: $UNIT_SH"
exit "$fail"
