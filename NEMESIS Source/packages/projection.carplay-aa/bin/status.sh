#!/system/bin/sh
echo "id=projection.carplay-aa"
echo "persist.sys.iap2.wifi=$(getprop persist.sys.iap2.wifi)"
echo "persist.sys.iap2.btconnection=$(getprop persist.sys.iap2.btconnection)"
/system/xbin/nemesis livepatch status
