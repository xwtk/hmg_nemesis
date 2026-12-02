#!/system/bin/sh
# Early refusal; LivePatch itself checks the app's build and the native libraries when it builds the outputs
# (lp-lib puts the reason on the installer's line). Exit 3 as in projection.carplay-aa, whose own check covers the
# old packages' backups (this package depends on it).
./bin/livepatch dexsig /system/app/HKMC_DiPO.odex >/dev/null 2>&1 || { echo "HKMC_DiPO.odex missing or not an odex"; exit 3; }
exit 0
