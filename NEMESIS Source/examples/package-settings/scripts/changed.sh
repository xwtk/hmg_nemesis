#!/system/bin/sh
# After each change, as root, with 10 seconds at most: $1 is the key, $2 its new value.
# Ending with anything but 0 shows the first line printed under the setting.
if [ "$1" = pin ]; then
    [ "$2" = 0000 ] && { echo "0000 is too easy to guess."; exit 1; }
    set -- pin "(not shown)"
fi
# It may set others itself: this one is an info, which shows what the package puts there.
nemesis setting set example.settings status "$1 is now $2"
