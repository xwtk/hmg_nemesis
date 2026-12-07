#!/system/bin/sh
# The switch the EPP app shows (enhanced.projection ADDONS.md). DiPO reads carplay_ultra= from /data/nemesis/epp/settings
# once, when it starts (native/ultra/Ultra.java); no line or no file (no EPP) means on.
D=/data/nemesis/epp
umask 022
mkdir -p $D/switches $D/state || exit 1
chmod 755 /data/nemesis $D $D/switches $D/state
chown 1000:1000 $D/state   # the app's code reports here (uid system); EPP's postinstall does the same
print -r -- "name=CarPlay Ultra
summary=Climate controls, the vehicle panel and themes in CarPlay. Needs iOS 26 or later.
default=1
package=projection.carplay-ultra
applies=restart
state=cp-climate
loads-in=DiPO
status=/data/nemesis/apps/projection.carplay-ultra/bin/status.sh
log-match=CarPlay Ultra
credit=Based on LIVI by Lasse Heitgres (https://github.com/f-io/LIVI)" > $D/switches/carplay_ultra.new || exit 1
[ -s $D/switches/carplay_ultra.new ] || { rm -f $D/switches/carplay_ultra.new; exit 1; }
chmod 644 $D/switches/carplay_ultra.new
mv $D/switches/carplay_ultra.new $D/switches/carplay_ultra
exit 0
