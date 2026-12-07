#!/system/bin/sh
# EPP's folder, readable by the projection apps and add-ons (ADDONS.md):
#   settings   key=0|1 per line; the EPP app writes it, kept across updates and uninstalls
#   switches/  one file per switch: each feature package's and add-on's (its postinstall)
#   state/     what the apps' runtimes report (uid system writes it)
#   logs/      the logger service's segments
D=/data/nemesis/epp
umask 022
mkdir -p $D/switches $D/logs $D/state || exit 1
[ -s $D/settings ] || print -r -- "logging=0" > $D/settings
chown 0:0 $D $D/switches $D/logs $D/settings
chmod 755 /data/nemesis $D $D/switches $D/logs
chmod 644 $D/settings
chown 1000:1000 $D/state
chmod 755 $D/state
exit 0
