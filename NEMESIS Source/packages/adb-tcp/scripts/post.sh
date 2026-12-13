#!/system/bin/sh
# 2.0.0 owned these and could leave Wireless ADB on. 2.0.1 no longer sets them,
# so clear them once; the reboot below applies it.
/system/bin/setprop persist.service.adb.tcp.enable 0
/system/bin/setprop service.adb.tcp.port -1
# PackageManager reads the permission XMLs (adb_hide) only at boot.
echo "rebooting so PackageManager drops adb_hide"
exec /system/bin/reboot
