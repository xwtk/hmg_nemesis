#!/system/bin/sh
# Early refusal; LivePatch itself checks every app build and library when it builds the outputs
# (lp-lib puts the reason on the installer's line). The installer shows only "preinstall failed rc=N",
# so each refusal has its own code: 2 an old package's backup, 3 an app that is not an odex.
for _old in carplay.session projection.tbt enhanced.projection enhanced.projection.universal; do
    if [ -d "/data/nemesis/backup/$_old" ]; then
        echo "uninstall $_old first (it edits /system directly)"
        exit 2
    fi
done
for _a in HKMC_DiPO Iap2ServerApp Bluetooth PhoneProjection HKMC_GPM HKMC_Navi_ExSL; do
    ./bin/livepatch dexsig /system/app/$_a.odex >/dev/null 2>&1 || { echo "$_a.odex missing or not an odex"; exit 3; }
done
exit 0
