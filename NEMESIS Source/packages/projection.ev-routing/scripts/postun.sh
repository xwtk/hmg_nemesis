#!/system/bin/sh
# the mod and its switch go; ev_routing stays in the settings for a reinstall
rm -rf /data/local/epp/mods/egmp-carplay-ev-routing /data/local/epp/state/egmp-carplay-ev-routing
rm -f /data/local/epp/switches/ev_routing
rm -f /data/local/epp/native/libiap2session.so /data/local/epp/native/libiap2client.so
exit 0
