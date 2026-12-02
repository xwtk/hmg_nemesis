#!/system/bin/sh
# CarPlay Ultra's mod, and its switch in /data/local/epp/switches (key=0|1 in /data/local/epp/settings). Off until turned on there.
D=/data/local/epp
M=$D/mods/cp-climate
umask 022
mkdir -p $D/mods $D/switches $D/state || exit 1
# state/: the patched apps (uid system) report what they loaded there; the native gates and the status read it
chown 0:0 $D $D/mods $D/switches
chmod 755 $D $D/mods $D/switches
chown 1000:1000 $D/state
chmod 755 $D/state
rm -rf $M
cp -r mod $M || exit 1
chmod 755 $D/mods $M
chmod 644 $M/*
print -r -- "name=CarPlay Ultra
summary=Climate controls, the vehicle panel and themes in CarPlay. Needs iOS 26 or later.
default=0
package=projection.carplay-ultra
applies=restart
state=cp-climate
loads-in=DiPO
status=/data/nemesis/apps/projection.carplay-ultra/bin/status.sh
log-match=CarPlay Ultra" > $D/switches/carplay_ultra || exit 1
chmod 644 $D/switches/carplay_ultra
exit 0
