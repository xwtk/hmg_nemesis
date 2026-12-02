#!/system/bin/sh
# EV Routing's mod, and its switch in the EPP app (EPP's ADDONS.md)
D=/data/local/epp
M=$D/mods/egmp-carplay-ev-routing
umask 022
mkdir -p $D/mods $D/switches || exit 1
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
