# NEMESIS as a Debugging Execution Interface

NEMESIS is a **Debugging Execution Interface** for a Gen5W head unit. After it is present on the unit, it is used to **install packages** and **run commands with root rights** for engineering, diagnostics, and in-house development. This document does not describe how the interface was placed on the unit. For that, see [04 — Install and uninstall](04-Install-and-Uninstall.md).

NEMESIS Manager app can be opened from USB or from a shell.

---

## 1. What it is made of

| Piece | Path / identity | Role |
|-------|-----------------|------|
| CLI | `/system/xbin/nemesis` | Command entry for packages, services, logs, wipe, and a root shell |
| Manager | `/system/app/NEMESIS.apk` (`com.nemesis.manager/.MainActivity`) | My Packages, Store, services, logs, settings, tools |
| Watchdog | `nemesis watchdog` | Started at cold boot and QuickBoot; keeps the rest of the stack up |
| Service manager | `nemesis svcmgr` | Starts and restarts registered package services |
| USB Handler | Locked package `usb-handler` | Watches the USB mount and reads **`NEMESIS.data`** |
| Update Monitor | Locked package `nemesis.update-monitor` | Asks Manager every hour whether the 24 hour update check is due |
| Privileged channel | `/dev/nemesis.sock` and `/data/nemesis/root.sock` | Lets the Manager (and any other UID) run CLI operations with root rights while `/system` is `nosuid` |

On-disk data:

| Path | Survives reboot? | Use |
|------|------------------|-----|
| `/data/nemesis/` | Yes | `nemesis.log`, `packages.db`, `services.db`, socket, pidfiles, install queue, USB session reply |
| `/data/nemesis/apps/*` | Yes | Unpacked package trees (on `oem_data`, see below) |
| `/data/nemesis/logs/` | Yes | Service, LivePatch, porter and Manager logs (on `oem_data`) |
| `/data/nemesis/queue-zips/`, `/data/nemesis/stage/` | Yes | Zips waiting in the install queue, and the package being extracted (on `oem_data`) |
| `/data/nemesis/storage/` | Yes | `/oem_data/nemesis` mounted here |
| `/data/local/tmp/nemesis/` | Yes | Uninstall hooks and small temporary files. Recreated when needed. |

`/data` is 1 GiB on these units and shared with every app, so the bulky parts live on the 3 GiB `oem_data` partition. At boot NEMESIS checks that `/oem_data/nemesis` belongs to root and that nobody else can write to it, mounts it on `/data/nemesis/storage`, and `apps`, `logs`, `queue-zips`, `stage` and LivePatch's `out`, `pkg`, `work`, `cache` and `tmp` are links into it. An install therefore needs room on `/data` only for the APKs Android installs. Existing folders are copied over at boot before Android starts, never while Android or LivePatch is running: after an update, that is the reboot that follows it. LivePatch's folders move together or stay on `/data` together. Paths do not change for packages or scripts. A folder that fails the check (any app can rename entries in `/oem_data`) is moved aside to `/oem_data/nemesis.bad-<time>` and a new one is made; packages then have to be installed again. If `oem_data` does not mount, NEMESIS logs it, LivePatch leaves the stock files in place, and package files are missing until it does. To list a linked folder with `ls`, end the path with `/` (`ls -la /data/nemesis/apps/`). A factory reset wipes `/data` and `oem_data` alike. Versions before 1.17.4 do not mount `oem_data`, so going back to one leaves package files and LivePatch outputs unreachable.

Stock applications, the launcher, and Engineering Mode are not modified.

---

## 2. How you open it (after it is on the unit)

### 2.1 USB `type=open` (normal)

Place only this file at USB root as **`NEMESIS.data`**:

```ini
[nemesis]
type=open
id=open-manager
name=Open NEMESIS Manager
version=1
compat=gen5w
```

Insert the stick. The USB Handler starts `com.nemesis.manager/.MainActivity`. Example tree: `examples/usb-stick-open/` in the NEMESIS source.

The Handler looks for `NEMESIS.data` on `/storage/usb0` (and `usb1` / `usb2` plus `/mnt/media_rw/usb*`). A stick with only `NEMESIS.sh` and **no** `NEMESIS.data` is ignored by the Handler.

Android must be up for `type=open`. If the framework is not up, open is skipped.

### 2.2 Shell

When a shell is available:

```sh
am start -n com.nemesis.manager/.MainActivity
```

or:

```sh
/system/xbin/nemesis pkg-list
```

### 2.3 Faceplate or steering button

Three presses of the button chosen in **Settings** open Manager. Presses more than 1.5 seconds apart start the count over. A second broadcast of the same physical press within 300 ms does not count, and neither does a broadcast from a different key family than the one being counted. The button's normal action still runs.

**Settings** lists **Setup** and **Navigation**. A new install uses Navigation. A saved Setup stays Setup. Any other saved value, including an older Custom choice, becomes Navigation.

---

## 3. Manager screens

Every page has the sections down its left side: **My Packages**, **Store**, **Services**, **Logs**, **Settings** and **Tools**. Manager opens on My Packages. A number beside My Packages counts the downloads and installs under way or stopped, and one beside Store the updates. The colours follow the head unit's day and night display setting.

| Section | What is there |
|-----|--------|
| My Packages | Packages that need attention, with Retry and Remove, then those in progress, with the time left where it is known, the installed ones, and the updates to be had while the head unit has a connection. Beside the title, how many packages are loaded. Locked core packages are not listed. A tap opens the package's page. The first row says when a service was stopped, and a tap offers the fix. While safe mode is on, a bar over every page of the Manager says so, and a tap on it offers to leave it. |
| Store | Online and USB packages: Install, Update, Update All. See 3.1. |
| Services | List with each one's state and PID, Start, Stop (`<package-id>/<local-name>`) |
| Logs | Last NEMESIS log; **Copy to USB** writes `/storage/usb0/NEMESIS-logs`; **Clear Log** empties the selected log (NEMESIS, logcat, or one service's) after asking |
| Settings | Trigger button, Auto-launch, Shortcut drawer, Use built-in modem for network services, Disable OTA system updates, Check for updates, Restart, Wipe NEMESIS |
| Tools | Engineering menu, Dealership menu, Wi-Fi settings, USB ADB, Wireless ADB, the other apps on the head unit |

Close is on the title bar and leaves Manager from any page. A package's page has Update, Launch, Uninstall and View Log, which opens Logs at that package's log. It says which version is installed, how the package fits the head unit, what it requires and conflicts with, and at the foot when it was published and installed, its size, its id and where it comes from. Launch shows a message only if it fails.

### 3.1 Store

**Featured** shows what the catalog features, **All** the whole catalog with the updates first, and **USB** what is on the stick. A package's fit with the head unit:

| `compat=` | In the list | Meaning |
|-----------|-------------|---------|
| `full` | its version | The OS version matches |
| `partial` | Compatibility unconfirmed | The model matches, but the OS version does not |
| `incompatible` | faint, Not for this unit | Neither OS nor model matches |

Packages that are not `full` are hidden until **Compatible only** is off. Installing an incompatible one asks for confirmation first, on every tab, and then passes `--accept-risk`. The package's page says why it does not fit.

Dependencies do not count here. They are checked when you install, and Manager offers to install anything missing that the USB drive or the portal has. See [05 - Packages](05-Packages.md).

**Update All** asks once, then updates every package that can be updated, with whatever those need, and names the ones it leaves out. Manager checks for package updates once a day, and when the Store opens from a USB drive that has a package list, and offers a popup when it finds some. A download can be cancelled from its row in My Packages or from the package's page.

Featured and All read the catalog from xwtk.Portal. If the portal cannot be reached, both show only a banner that says so and what to turn on, the Store has no number beside it, the refresh button shows a no-connection sign, and the Store opens on the USB tab if a stick with packages is mounted. Downloads go to Manager's private cache, are checked against the SHA-256 the portal gives, and are deleted after the install.

### 3.2 Checking for updates

**Settings → Check for updates** looks at a USB stick first, then the portal. If neither has an update, the popup says which one failed.

The background check runs on the Update Monitor's hourly tick and only goes out if 24 hours have passed since the last successful check. If the clock is not yet sane (the unit reads 2015 until it has real time), elapsed time since boot is used. A failed background check is silent and is retried on the next tick. See [04 — Install and uninstall](04-Install-and-Uninstall.md) for what `nemesis update` does.

### 3.3 Which connection Manager uses

All of Manager's traffic (Store, downloads, update checks) goes through one check. By default it allows Wi-Fi and a USB or Bluetooth hotspot, and blocks the head unit's SIM connection. **Settings → Use built-in modem for network services** lifts the block. A blocked attempt shows the usual connection popup and adds a line to `/data/nemesis/logs/manager/network.log` with the connection type and interface. The check goes by Android's connection type, then by the default route's interface: `wlan*`, `bnep*`, `usb*` and `rndis*` pass, anything else is blocked.

The same switch covers the Android apps that packages install (their `[app.N]` with `kind=apk`) and Manager itself, in the kernel. While it is off, the watchdog keeps firewall rules that reject those apps' traffic on the modem's interfaces (`rmnet*`, `ppp*` and the other names above), for IPv4 and IPv6; Wi-Fi and hotspots are not affected. It checks every 10 seconds, so a change of the switch, an install or an uninstall applies within that time, and rules the stock firewall removed come back. The NEMESIS log says which app uids are covered (`modem: 2 app(s) kept off the built-in modem`). Package services, hooks and scripts that run as root or `system` are not covered yet, and DNS lookups still go through Android's resolver.

### 3.4 Recovery with Android down

NEMESIS was built to allow recovering the Android system in case it was corrupted by incorrect changes and services such as Zygote fail to run.

USB insert while Android is **up**: Yes/No dialogs for execute, install, and update. While Android is **down**: the Handler acts only if the stick root also has a file named **`NEMESIS.emergency`**. With that file, execute, install, and update run without a dialog. Without it, the stick waits until Android comes up and is then prompted as usual, so a stick left plugged in does not run again on the next boot. `type=open` and `type=list` always need Android.

---

## 4. CLI reference

All of these go through `/system/xbin/nemesis`. From the Manager they are invoked as the app user; the watchdog’s command channel runs them with root rights.

```text
nemesis install [--update] [--core] [--accept-risk] <zip>
nemesis uninstall [--force] <package-id>
nemesis pkg-list
nemesis pkg-info <zip|package-id>
nemesis pkg-launch <package-id>
nemesis compat <zip|package-id>
nemesis compat-check <os> <models> [depends]
nemesis compat-batch (<os> <models> <depends>)... | -f <file>   # file: one os<TAB>models<TAB>depends line per row
nemesis blacklist [<package-id> <package-version> [name]]
nemesis update [--force] [--accept-risk] [--no-reboot] <zip>
nemesis cacerts-install <dir>
nemesis usb-info [--list]
nemesis root [uid] [-c command]
nemesis remount [rw|ro] [--bypass-livepatch]
nemesis service start|status|stop|list <package-id>/<name>
nemesis log dump|logcat|dmesg|service <package-id>/<name>
nemesis livepatch status|safe on|off|repair <id>|discard <id>|selftest
nemesis prop get <key> | set <key> <value> | del <key>
nemesis health          # safe=<0-3> (0 packages on, 1 safe mode on, 2 boot loop, 3 framework restarts), last=<id>|<name>, service=<package-id>/<name> per failed service
nemesis wipe --confirm [--no-reboot]
nemesis version
nemesis watchdog | svcmgr | usb-handler | ping
```

Notes:

- `pkg-list` lines: `id|name|locked|types|package-version|short-desc|favicon` (`locked` is `1` or `0`). `name` and `short-desc` are percent-encoded for `%`, `|`, CR, and LF.
- `install` exit codes: 20 not marked compatible (pass `--accept-risk`), 21 the update would break an installed dependent, 27 the package version is on NEMESIS's blacklist (neither `--accept-risk` nor `--force` gets past it).
- `blacklist` with no arguments prints the package versions this NEMESIS refuses, one `id@spec` per line, in `depends=` syntax. 1.17.1 has `hmgapi@<=1.0.99.9` (HMG-API 1.1.0-rc.9 and older). With an id and a package-version it exits 1 and prints the refusal when that version is listed, else exits 0. The Manager asks before it downloads or queues a package or its dependencies, and shows the refusal in a popup. A USB stick package that is listed opens the same popup instead of the install question.
- `uninstall` exit codes: 4 other packages depend on it, 5 a hook or `pm uninstall` failed. `--force` carries on past 5, not past 4.
- `update` exit codes are in [04 — Install and uninstall](04-Install-and-Uninstall.md).
- `usb-info` prints `mounted=`, `meta=`, `root=`, `type=`, `path=`. `usb-info --list` prints the stick's `NEMESIS.data`.
- `service list` lines: `qname|mode|state|pid`.
- `nemesis root` with no `-c` is an interactive root shell. `nemesis root -c 'id'` runs one command. Any UID may use this channel.
- `nemesis remount rw` (or `ro`) remounts `/system` with `mount(2)` while keeping `nosuid`/`nodev`. Toolbox `mount -o remount,rw /system` returns `Operation not permitted` on this unit even as uid 0; do not use it. `nemesis root -c 'mount -o remount,rw /system'` is intercepted and uses the same path. Package hooks get `/data/nemesis/bin/mount` first on `PATH`.
- Folders where a LivePatch package adds a new file stay read-only after `remount rw`. `remount rw --bypass-livepatch` also takes those overlays down, and the single files LivePatch serves elsewhere (for example a `featurexml.cfg` from a wildcard target), so a script outside NEMESIS can write the real folders and files; the next `remount ro` (with or without the flag) puts them back, and so does the next boot. A file the script changed stays as the script left it until the next boot rebuilds its patch. The files LivePatch serves are not visible while LivePatch is down. Packages should use `[file.N]` instead, and a tool that manages files should hand them to LivePatch ([09 — LivePatch](09-LivePatch.md), 3.8). Use the flag only when LivePatch can't do the job: a file written to `/system` directly is outside LivePatch, so safe mode can't boot stock past it, uninstall can't restore it, and conflicts with other packages aren't caught. Hooks of packages below descriptor `1.2` get the same effect from a plain `remount rw`, and the overlays come back when the hook ends ([09 — LivePatch](09-LivePatch.md)).
- From `adb shell`, the unit's adbd leaves processes unable to mount even as root. `nemesis` notices this and runs the command through its root daemon instead, so installs, the install queue, LivePatch and `remount` work the same as from the Manager. A relative path to a zip is passed on as an absolute one. The command's output appears when it finishes.
- `watchdog` / `svcmgr` / `usb-handler` are the long-running pieces. They are started at boot; you do not start them from Manager.
- `wipe --confirm` is required; `nemesis wipe` alone prints usage. Wipe reboots the unit unless `--no-reboot` is passed.

PATH inside privileged commands:

```text
/data/nemesis/bin:/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin
```

Use toolbox (`sh`, `cp`, `mv`, `rm`, `mount`, `logcat`, `am`, `dd`). Do not assume busybox or `awk`.

---

## 5. Boot behaviour (why it is still there after reboot)

Cold boot: init `flash_recovery` runs `/system/etc/install-recovery.sh`, which starts `nemesis watchdog`. The shell waits until the watchdog has left that service’s process group and opened its command socket (`nemesis ping`), then returns so init does not kill the daemon with the oneshot.

QuickBoot: `on quickboot_fs` runs `qb_uid_check`, which executes `/system/etc/qb_runtime.sh`. The marked block at the end of that script starts the watchdog the same way.

The watchdog binds the command sockets, remounts `/system` read-write when it can, and polls for CLI requests. Pidfiles live under `/data/nemesis/` so they survive QuickBoot clearing `/data/local/tmp`. A pidfile is trusted only when that pid’s `/proc` start time still matches (older files: the command line must still be `nemesis watchdog`). A reused pid cannot block the next start, which is what left the USB Handler down after a reboot. The locked `usb-handler` service is restarted without a 5-strike limit. USB inserts are handled only while that service is running; `svcmgr` starts it, and the watchdog starts `svcmgr`.

---

## 6. Quick usage

1. Insert a USB stick whose root contains `NEMESIS.data` with `type=open`.
2. Confirm Manager. Use My Packages / Services / Logs as needed.
3. To add software, use a stick with `type=install` and a zip — see [05 — Packages](05-Packages.md).
4. To run a one-off script, use `type=execute` and `NEMESIS.sh` — see [06 — Run scripts](06-Run-Scripts.md).
5. To work from a PC shell: `nemesis pkg-list`, `nemesis root`, `nemesis log dump`.
