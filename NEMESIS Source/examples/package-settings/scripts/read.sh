#!/system/bin/sh
# When the settings are opened, with 5 seconds at most. Only for a package that also keeps settings of its own, which
# can change without NEMESIS: it prints them as they are now, a key=value on each line, and leaves out the rest.
[ -f /data/nemesis/example.settings.own ] && cat /data/nemesis/example.settings.own
exit 0
