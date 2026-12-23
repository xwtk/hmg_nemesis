#!/system/bin/sh
# Prints key=value for every setting once, then for each one that changes. The loop ends with the service.
export PATH=/system/bin:/system/xbin
id=example.settings
nemesis setting watch $id | while IFS= read -r line; do
    key=${line%%=*}
    value=${line#*=}
    [ "$key" = pin ] && value="(not shown)"
    print -r -- "$key is $value"
    print -r -- "$key=$value" >> /data/nemesis/$id.log
done
