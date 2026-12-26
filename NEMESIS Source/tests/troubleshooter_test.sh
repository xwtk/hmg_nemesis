#!/bin/bash
# Host check of the troubleshooter stick's script (USB OTA troubleShooter path/make_troubleshooter_tar.py),
# built from stand-in payload files and run as the unit's updater runs it, in a private root (user+mount
# namespace) with stand-ins for the unit's am, mount and reboot, and a cp and cat that can fall short.
# A clean install places NEMESIS, adds the QuickBoot hook and restarts. Every file is staged before any is
# put in place, so a step that fails leaves an earlier install as it was. The QuickBoot script's copy is
# named only once it is whole, a write that falls short is put back, and a script a run left cut short
# (power off) is put back from its copy before anything else, also when the hook's marker was already
# written. 1.17.4's qb_runtime.bak can be short, so it is never used.
# Runs the script in mksh when it is installed (bash otherwise); the unit's toolbox needs a unit or emulator.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

if [ "${NEMESIS_TS_NS:-}" != 1 ]; then
    command -v unshare >/dev/null 2>&1 || { echo "FAIL: unshare is not installed"; exit 1; }
    unshare --user --map-root-user --mount true || {
        echo "FAIL: unshare user+mount namespace is not available (Ubuntu 24.04: sudo sysctl -w kernel.apparmor_restrict_unprivileged_userns=0)"
        exit 1
    }
    T=$(mktemp -d /tmp/nemesis-ts.XXXXXX)
    trap 'rm -rf "$T"' EXIT
    P=$T/payload
    mkdir -p "$P"
    # the "ELF" is a script, so the run test and cacerts-install are logged; /bad-bin makes it fail
    printf '#!/system/bin/sh\n[ -e /bad-bin ] && exit 1\necho "nemesis $*" >> /log\n' > "$P/nemesis.bin"
    # sizes for every slice the script cuts: under one 4 KB block, blocks and a rest, whole blocks only
    head -c 20000 /dev/urandom > "$P/NEMESIS.apk"
    head -c 8192 /dev/urandom > "$P/porter.jar"
    echo 7 > "$P/porter.out"
    python3 - "$ROOT/../USB OTA troubleShooter path/make_troubleshooter_tar.py" "$P" > /dev/null << 'EOF'
import importlib.util, sys, tarfile
from pathlib import Path
spec = importlib.util.spec_from_file_location("ts", sys.argv[1])
ts = importlib.util.module_from_spec(spec)
spec.loader.exec_module(ts)
p = Path(sys.argv[2])
ts.ELF_PATH, ts.APK_PATH, ts.PORTER_PATH = p / "nemesis.bin", p / "NEMESIS.apk", p / "porter.jar"
ts.OUT = p / "out" / "ota_package_troubleshooter.tar"
ts.main()
with tarfile.open(ts.OUT) as tar:
    (p / "troubleShooter").write_bytes(tar.extractfile(ts.MEMBER).read())
EOF
    UNIT_SH=$(command -v mksh || command -v bash)
    set +e
    NEMESIS_TS_NS=1 TS_T=$T UNIT_SH=$UNIT_SH unshare --user --map-root-user --mount bash "${BASH_SOURCE[0]}"
    status=$?
    set -e
    exit "$status"
fi

# ---- inside the namespace: a private root at $r
P=$TS_T/payload
r=$TS_T/r
mkdir -p "$r/usr/bin" "$r/usr/lib64" "$r/usr/lib/x86_64-linux-gnu" "$r/dev" "$r/system/bin" "$r/tmp" "$r/proc"
mount --bind /usr/bin "$r/usr/bin"
[ -d /usr/lib64 ] && mount --bind /usr/lib64 "$r/usr/lib64"
mount --bind /usr/lib/x86_64-linux-gnu "$r/usr/lib/x86_64-linux-gnu"
for n in null zero urandom; do
    touch "$r/dev/$n"
    mount --bind "/dev/$n" "$r/dev/$n"
done
mount --rbind /proc "$r/proc"
ln -s usr/bin "$r/bin"
ln -s usr/lib64 "$r/lib64"
ln -s usr/lib "$r/lib"

B=$r/system/bin
ln -s "$UNIT_SH" "$B/sh"
for t in rm mkdir chmod cmp sync grep kill ls dd touch mv; do ln -s "/usr/bin/$t" "$B/$t"; done
stub() { printf '#!/bin/sh\n%s\n' "$2" > "$B/$1"; chmod 755 "$B/$1"; }
for t in reboot chown am mount; do stub "$t" "echo \"$t \$*\" >> /log; exit 0"; done
# /short-bak: the QuickBoot script's copy comes out short; /fail-apk: the Manager cannot be copied
stub cp 'for a; do last=$a; done
[ -e /fail-apk ] && case $last in */NEMESIS.apk.new) exit 1 ;; esac
/usr/bin/cp "$@"; rc=$?
[ -e /short-bak ] && case $last in */qb_runtime.orig.new) printf stock > "$last" ;; esac
exit $rc'
# /cut-qb-1, /cut-qb-2: the first or the second write into the QuickBoot script stops after the bytes
# the file names; /cut-rec: the boot script stops after 10 bytes
stub cat 'case $(/usr/bin/readlink /proc/$$/fd/1 2>/dev/null) in
/system/etc/qb_runtime.sh)
    for f in /cut-qb-1 /cut-qb-2; do
        [ -e $f ] || continue
        n=$(/usr/bin/cat $f); /usr/bin/rm -f $f
        exec /usr/bin/head -c "$n" "$@"
    done ;;
/system/etc/install-recovery.sh.new)
    [ -e /cut-rec ] && exec /usr/bin/head -c 10 "$@" ;;
esac
exec /usr/bin/cat "$@"'
stub sleep 'exec /usr/bin/sleep 0.02'
case $UNIT_SH in *mksh) ;; *) stub print '[ "$1" = -r ] && shift; [ "$1" = -- ] && shift; printf "%s\n" "$*"' ;; esac
# the unit's own app_process, so the compatibility check lets the install go on
printf '/system/bin/linker\ncom.android.internal.os.ZygoteInit\nNO_ADDR_COMPAT_LAYOUT_FIXUP\n' > "$B/app_process"

D=$r/data/nemesis
fail=0
check() { local name=$1; shift; if "$@"; then echo "ok    $name"; else echo "FAIL  $name"; fail=1; fi; }
logged() { grep -q -F -- "$1" "$r/log"; }
told() { logged "TOAST_MESSAGE NEMESIS: $1"; }
not() { ! "$@"; }
qb() { cat "$r/system/etc/qb_runtime.sh"; }
no_copies() { [ ! -e "$D/qb_runtime.orig" -a ! -e "$D/qb_runtime.orig.new" -a ! -e "$D/qb_runtime.new" ]; }

reset() {
    rm -rf "$r/system/xbin" "$r/system/app" "$r/system/etc" "$r/data" "$r/storage" "$r/cache" \
        "$r/short-bak" "$r/cut-qb-1" "$r/cut-qb-2" "$r/bad-bin" "$r/fail-apk" "$r/cut-rec"
    mkdir -p "$r/system/xbin" "$r/system/app" "$r/system/etc" "$D/livepatch/engine" "$r/storage/upgrade" "$r/cache"
    printf 'stock line\n' > "$r/system/etc/qb_runtime.sh"
    : > "$r/log"
}

run() { # the stick's script as the unit's updater starts it
    cp "$P/troubleShooter" "$r/storage/upgrade/troubleShooter"
    set +e
    chroot "$r" /system/bin/sh /storage/upgrade/troubleShooter > "$r/out" 2>&1
    rc=$?
    set -e
}

installed() { # a finished install, restarted, the QuickBoot script hooked once from the stock one
    check "$1: binary placed" cmp -s "$P/nemesis.bin" "$r/system/xbin/nemesis"
    check "$1: Manager placed" cmp -s "$P/NEMESIS.apk" "$r/system/app/NEMESIS.apk"
    check "$1: LivePatch engine placed" cmp -s "$P/porter.jar" "$D/livepatch/engine/porter.jar"
    check "$1: boot script" [ -s "$r/system/etc/install-recovery.sh" ]
    check "$1: told it finished" logged "TOAST_MESSAGE NEMESIS installation completed successfully"
    check "$1: restarted" logged "reboot"
    check "$1: the stick's files removed" [ ! -e "$r/storage/upgrade/troubleShooter" ]
    check "$1: no QuickBoot copies left" no_copies
    check "$1: nothing staged left" no_staged
    if [ -f "$TS_T/qb-hooked" ]; then
        check "$1: QuickBoot script as a clean install leaves it" cmp -s "$TS_T/qb-hooked" "$r/system/etc/qb_runtime.sh"
    fi
}

not_installed() { # $1 case, $2 the reason told
    check "$1: told why" told "$2"
    check "$1: not restarted" not logged "reboot"
}

old_install() { # an earlier NEMESIS in place, its QuickBoot hook lost
    echo old-bin > "$r/system/xbin/nemesis"
    echo old-apk > "$r/system/app/NEMESIS.apk"
    echo old-rec > "$r/system/etc/install-recovery.sh"
    echo old-porter > "$D/livepatch/engine/porter.jar"
    echo 6 > "$D/livepatch/engine/porter.out"
}
is() { [ "$(cat "$1")" = "$2" ]; }
no_staged() {
    [ ! -e "$r/system/xbin/nemesis.new" -a ! -e "$r/system/app/NEMESIS.apk.new" -a \
      ! -e "$r/system/etc/install-recovery.sh.new" -a ! -e "$D/livepatch/engine/porter.jar.new" ] &&
        ! ls "$D"/.extract.* > /dev/null 2>&1
}
as_before() { # $1 case: nothing in place changed and nothing staged is left
    check "$1: binary as it was" is "$r/system/xbin/nemesis" old-bin
    check "$1: Manager as it was" is "$r/system/app/NEMESIS.apk" old-apk
    check "$1: boot script as it was" is "$r/system/etc/install-recovery.sh" old-rec
    check "$1: LivePatch engine as it was" is "$D/livepatch/engine/porter.jar" old-porter
    check "$1: engine version as it was" is "$D/livepatch/engine/porter.out" 6
    check "$1: QuickBoot script as it was" [ "$(qb)" = "stock line" ]
    check "$1: nothing staged left" no_staged
}

reset; run
installed "clean install"
check "clean install: the stock script kept at its head" [ "$(head -n 1 "$r/system/etc/qb_runtime.sh")" = "stock line" ]
check "clean install: one hook marker" [ "$(grep -c NEMESIS_QB_HOOK "$r/system/etc/qb_runtime.sh")" = 1 ]
cp "$r/system/etc/qb_runtime.sh" "$TS_T/qb-hooked"
run
installed "second run over an install"

# A write into the QuickBoot script that falls short is put back from the copy
reset; echo 20 > "$r/cut-qb-1"; run
not_installed "QuickBoot write short" "the quickboot hook did not write fully, it was restored"
check "QuickBoot write short: the script as it was" [ "$(qb)" = "stock line" ]
check "QuickBoot write short: no copies left" no_copies
# ...and when the put-back falls short too, both copies stay and the next run puts it back first
reset; echo 40 > "$r/cut-qb-1"; echo 5 > "$r/cut-qb-2"; run
not_installed "QuickBoot not put back" "the quickboot script could not be restored, its copy is /data/nemesis/qb_runtime.orig"
check "QuickBoot not put back: its copy kept" [ "$(cat "$D/qb_runtime.orig")" = "stock line" ]
check "QuickBoot not put back: the hooked one kept" cmp -s "$TS_T/qb-hooked" "$D/qb_runtime.new"
: > "$r/log"; run
installed "run after the QuickBoot script was not put back"
# A copy that comes out short stops the run before the script is touched
reset; touch "$r/short-bak"; run
not_installed "QuickBoot copy short" "cannot back up the quickboot script, the quickboot hook was not added"
check "QuickBoot copy short: the script as it was" [ "$(qb)" = "stock line" ]
check "QuickBoot copy short: no copies left" no_copies

# A power cut while the QuickBoot script was written leaves it part written, its original in the copy
# and the hooked one beside it. Past the hook's marker, a run that only looked for the marker kept it.
cut_qb() { # cut_qb <bytes of the hooked script left in the live one>
    printf 'stock line\n' > "$D/qb_runtime.orig"
    cp "$TS_T/qb-hooked" "$D/qb_runtime.new"
    head -c "$1" "$TS_T/qb-hooked" > "$r/system/etc/qb_runtime.sh"
}
reset; cut_qb 40; run
installed "QuickBoot write cut past the marker"
reset; cut_qb 5; run
installed "QuickBoot write cut before the marker"
reset; cut_qb 40; echo 3 > "$r/cut-qb-1"; run
not_installed "QuickBoot write cut, put-back short" "the quickboot script could not be restored, its copy is /data/nemesis/qb_runtime.orig"
check "QuickBoot write cut, put-back short: its copy kept" [ "$(cat "$D/qb_runtime.orig")" = "stock line" ]
check "QuickBoot write cut, put-back short: nothing else changed" [ ! -e "$r/system/xbin/nemesis" -a ! -e "$r/system/app/NEMESIS.apk" ]
: > "$r/log"; run
installed "QuickBoot write cut, put-back short, then a run"
# ...a cut after the write was whole keeps the hook once, and one while the copy was made changes nothing
reset; cut_qb 100000; run
installed "cut after the QuickBoot write"
reset; rm -f "$D/qb_runtime.orig"; echo sto > "$D/qb_runtime.orig.new"; cp "$TS_T/qb-hooked" "$D/qb_runtime.new"; run
installed "cut while the QuickBoot copy was made"
# 1.17.4's copy can be short while the script is whole: it is never put back, and it is left as it is
reset; echo sto > "$D/qb_runtime.bak"; cp "$TS_T/qb-hooked" "$D/qb_runtime.new"; run
installed "1.17.4's short copy"
check "1.17.4's short copy: left as it is" [ "$(cat "$D/qb_runtime.bak")" = sto ]

# A step that fails part-way leaves an earlier install as it was: nothing is put in place until every
# file is staged. The next run installs it all.
fails_over_old() { # fails_over_old <case> <reason told> <trigger file>...
    local name=$1 why=$2
    shift 2
    reset; old_install
    for t; do echo 20 > "$r/$t"; done
    run
    not_installed "$name" "$why"
    as_before "$name"
    rm -f "$r/bad-bin" "$r/fail-apk" "$r/cut-rec" "$r/short-bak" "$r/cut-qb-1"
    : > "$r/log"; run
    installed "$name, then a run"
}
fails_over_old "new binary will not run" "the new binary will not run on this unit" bad-bin
fails_over_old "Manager not copied" "the Manager APK could not be staged" fail-apk
fails_over_old "boot script short" "the boot hook did not write fully" cut-rec
fails_over_old "QuickBoot copy short over an install" \
    "cannot back up the quickboot script, the quickboot hook was not added" short-bak
fails_over_old "QuickBoot write short over an install" "the quickboot hook did not write fully, it was restored" cut-qb-1

echo "shell: $UNIT_SH"
exit "$fail"
