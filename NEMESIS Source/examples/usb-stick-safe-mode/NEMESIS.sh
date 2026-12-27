#!/system/bin/sh
# For a unit that keeps restarting: LivePatch safe mode on, so the next start of Android runs
# without the packages' system changes. Out with it again: `nemesis livepatch safe off`, or the
# Safe mode bar in the Manager.
/system/xbin/nemesis livepatch safe on
rc=$?
sync
# What happened so far, onto this stick.
/system/xbin/nemesis livepatch status > ./livepatch.txt 2>&1
/system/xbin/nemesis pkg-list > ./packages.txt 2>&1
cp /data/nemesis/nemesis.log ./nemesis.log
sync
exit $rc
