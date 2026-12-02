#!/system/bin/sh
# EV Routing's mod, and its switch in /data/local/epp/switches (key=0|1 in /data/local/epp/settings)
D=/data/local/epp
M=$D/mods/egmp-carplay-ev-routing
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
print -r -- "name=EV Routing
summary=Battery level, range and charging stops in Apple Maps.
default=1
package=projection.ev-routing
applies=restart
state=egmp-carplay-ev-routing
loads-in=Iap2
status=/data/nemesis/apps/projection.ev-routing/bin/status.sh
log-tags=CarPlayEV" > $D/switches/ev_routing || exit 1
chmod 644 $D/switches/ev_routing
exit 0
