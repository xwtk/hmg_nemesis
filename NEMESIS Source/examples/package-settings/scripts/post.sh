#!/system/bin/sh
# Before the services start. A script of an install may set values too; changed= is not called for them.
hud=0
[ -e /data/nemesis/example.has-hud ] && hud=1
nemesis setting set example.settings has-hud $hud
exit 0
