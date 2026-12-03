#!/system/bin/sh
# The switch the EPP app shows (enhanced.projection ADDONS.md). Iap2ServerApp reads ev_routing= from /data/nemesis/epp/settings
# once, when it starts (native/ev/Ev.java); no line means on. enhanced.projection made state/.
D=/data/nemesis/epp
umask 022
mkdir -p $D/switches || exit 1
chmod 755 /data/nemesis $D $D/switches
print -r -- "name=EV Routing
summary=Battery level and charging stops in Apple Maps and Google Maps.
default=1
package=projection.ev-routing
applies=restart
state=egmp-carplay-ev-routing
loads-in=Iap2
status=/data/nemesis/apps/projection.ev-routing/bin/status.sh
log-tags=CarPlayEV" > $D/switches/ev_routing.new || exit 1
[ -s $D/switches/ev_routing.new ] || { rm -f $D/switches/ev_routing.new; exit 1; }
chmod 644 $D/switches/ev_routing.new
mv $D/switches/ev_routing.new $D/switches/ev_routing
exit 0
