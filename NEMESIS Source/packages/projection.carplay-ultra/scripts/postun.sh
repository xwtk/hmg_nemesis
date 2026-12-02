#!/system/bin/sh
# the mod and its switch go; carplay_ultra stays in the settings for a reinstall
rm -rf /data/local/epp/mods/cp-climate /data/local/epp/state/cp-climate
rm -f /data/local/epp/switches/carplay_ultra
rm -f /data/local/epp/native/libCarPlayCore.so
exit 0
