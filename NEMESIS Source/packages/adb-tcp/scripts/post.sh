#!/system/bin/sh
# 2.0.0 owned these and could leave Wireless ADB on. 2.0.1 no longer sets them,
# so clear them; the reboot below applies it. Not when the user turned Wireless
# ADB on in the Manager (it keeps adb_tcp_prev until they turn it off), so an
# install or a later update never undoes their choice.
if [ ! -f /data/nemesis/adb_tcp_prev ]; then
    /system/bin/setprop persist.service.adb.tcp.enable 0
    /system/bin/setprop service.adb.tcp.port -1
fi
# PackageManager reads the permission XMLs (adb_hide) only at boot.
echo "rebooting so PackageManager drops adb_hide"
exec /system/bin/reboot
