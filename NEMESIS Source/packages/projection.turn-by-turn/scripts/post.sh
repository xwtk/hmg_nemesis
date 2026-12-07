#!/system/bin/sh
# The switch the EPP app shows (enhanced.projection ADDONS.md). The patched apps read tbt= from
# /data/nemesis/epp/settings once, when they start (epp/Gate, native/gate/Gate.java); no line means on.
D=/data/nemesis/epp
umask 022
mkdir -p $D/switches || exit 1
chmod 755 /data/nemesis $D $D/switches
print -r -- "name=Turn-by-Turn Navigation Projection
summary=Directions from CarPlay and Android Auto navigation on the cluster and the HUD.
default=1
package=projection.turn-by-turn
applies=restart" > $D/switches/tbt.new || exit 1
[ -s $D/switches/tbt.new ] || { rm -f $D/switches/tbt.new; exit 1; }
chmod 644 $D/switches/tbt.new
mv $D/switches/tbt.new $D/switches/tbt
exit 0
