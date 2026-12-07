#!/system/bin/sh
# The logger's pipes (NEMESIS stops only its shell). /data/nemesis/epp stays: an update runs this version's
# uninstall hooks too, and the settings and recorded logs must survive it. The app's Delete Logs clears them.
sh ./svc/logger.sh stop
exit 0
