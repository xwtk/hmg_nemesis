#!/system/bin/sh
# The service is stopped by now (SIGKILL can beat its trap): take its hotspot firewall rules out.
sh ./svc/fw.sh down
exit 0
