#!/system/bin/sh
# The switch the EPP app shows (enhanced.projection ADDONS.md). Iap2ServerApp reads ev_routing= from /data/nemesis/epp/settings
# once, when it starts (native/ev/Ev.java); no line or no file (no EPP) means on.
D=/data/nemesis/epp
umask 022
mkdir -p $D/switches $D/state || exit 1
chmod 755 /data/nemesis $D $D/switches $D/state
chown 1000:1000 $D/state   # the app's code reports here (uid system); EPP's postinstall does the same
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
