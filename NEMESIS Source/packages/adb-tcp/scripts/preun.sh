#!/system/bin/sh
# The service is stopped by now (SIGKILL can beat its trap): take its firewall chain out.
sh ./svc/keep.sh down
exit 0
