#!/system/bin/sh
# Enhanced Phone Projection: what the EPP app's Status tab needs root for, one "key value..." per line.
#   pkg <id> <version>          EPP, Enable Wireless Features, the feature packages and each add-on with a switch
#   lp <target> <state>         LivePatch: mounted/farmed (in use) or unmounted (after the next reboot)
#   svc <name> <state>          those packages' services
#   sw <key> <level> <Label>|<value>   what a switch's status= tool prints (ADDONS.md), level ok|warn|bad|off
#   end 0                       the last line: the app knows the tool ran
N=/system/xbin/nemesis
S=/data/nemesis/epp/switches
pkgs="enhanced.projection wireless.projection projection.carplay-aa projection.wifi-recovery"
for f in $S/*; do
    [ -f "$f" ] || continue
    while IFS='=' read -r k v; do
        [ "$k" = package ] || continue
        case " $pkgs " in *" $v "*) ;; *) case $v in *[!A-Za-z0-9_.-]*|'') ;; *) pkgs="$pkgs $v" ;; esac ;; esac
    done < "$f"
done
for p in $pkgs; do
    v=-
    while IFS='=' read -r k x; do [ "$k" = package-version ] && v=$x; done < /data/nemesis/apps/$p/NEMESIS.data
    print -r -- "pkg $p $v"
done 2>/dev/null
$N livepatch status 2>/dev/null | while read -r t s; do
    case $t in /system/*) print -r -- "lp $t $s" ;; esac
done
$N service list 2>/dev/null | while IFS='|' read -r n m s pid; do
    for p in $pkgs; do
        case $n in $p/*) print -r -- "svc $n $s" ;; esac
    done
done
# each switch's own status tool: only one inside a package's folder (it should answer in well under a second)
for f in $S/*; do
    [ -f "$f" ] || continue
    key=${f##*/}
    case $key in *[!a-z0-9_]*) continue ;; esac
    tool=
    while IFS='=' read -r k v; do [ "$k" = status ] && tool=$v; done < "$f"
    case $tool in /data/nemesis/apps/*/*) ;; *) continue ;; esac
    case $tool in *..*) continue ;; esac
    [ -x "$tool" ] || continue
    "$tool" 2>/dev/null </dev/null | while read -r lvl rest; do
        case $lvl in ok|warn|bad|off) ;; *) continue ;; esac
        case $rest in ?*'|'*) print -r -- "sw $key $lvl $rest" ;; esac
    done
done
print -r -- "end 0"
exit 0
