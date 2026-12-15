# NEMESIS packages

NEMESIS is the head unit’s **Debugging Execution Interface**. A **package** is a zip you install through that interface so tools, daemons, and optional APKs live under `/data/nemesis/apps/<id>/` and can be started, launched, or removed without flashing the system image again.

This document assumes NEMESIS is already on the unit. USB install of a zip uses `NEMESIS.data` with `type=install` (see [06](06-Run-Scripts.md) for execute vs install). Opening Manager is `type=open` ([03](03-Debugging-Execution-Interface.md)).

---

## 1. What a package is

A zip whose **root** contains **`NEMESIS.data`** (INI). The builder copies the whole directory tree into the zip, paths relative to the package folder.

Installed layout:

```text
/data/nemesis/apps/<id>/          unpacked tree
/data/nemesis/packages.db         id|name|locked|types (a name may hold a |)
/data/nemesis/services.db         registered services
```

The locked core packages **`usb-handler`** and **`nemesis.update-monitor`** are seeded by the service manager. They cannot be updated or uninstalled except by wiping NEMESIS or by a `nemesis update` package that carries a newer copy.

Same `id` already installed → **update** (Yes/No in Manager when Android is up). With Android down, a stick is handled only if it has `NEMESIS.emergency`, and then without a prompt. There is never a second copy of the same id.

---

## 2. `NEMESIS.data` — `[nemesis]`

| Key | Required | Meaning |
|-----|----------|---------|
| `version` | recommended | Descriptor format: `1.3`, `1.2`, `1.1` or `1.0`. Missing means `1.0`. Dotted numbers only. `1.3` is needed for a LivePatch fingerprint pack (see 09-LivePatch.md §3.5). A newer version than this release reads (for example `1.4`) makes the package incompatible: the Store says to update NEMESIS, and install refuses it even with the risk accepted. NEMESIS update packages are exempt. |
| `favicon` | no | `1.2`: an image inside the package (PNG or JPEG, up to 256 KiB), shown in the Store, My Packages and Package Manager. It must be a relative path with no `..`. Missing, too large, or not an image shows the generic app icon. |
| `id` | yes | Install id. Max 64 characters: letters, digits, `.`, `_`, `-`. No leading `.` or `-`, no `..`. |
| `name` | recommended | Display name (defaults to `id`) |
| `type` | recommended | Comma list, e.g. `application,service` (shown in `pkg-list`). A `1.0` descriptor names this key `types`, and each format reads the other name as a fallback. |
| `package-version` | recommended | The package's own version. Dotted numbers only; anything else is refused. Used for updates and for `depends`. |
| `short-desc` | recommended | One line for lists. Over 64 characters is refused. |
| `detailed-desc` | no | Text for the details screen. Over 256 characters is refused. |
| `changelog` | no | One line on what this version changed, shown as "What's new" under the update in Package Manager and on the details screens. Over 64 characters is refused. Older NEMESIS ignores it, so it needs no `version` bump. |
| `depends` | no | Comma list of `id` or `id@spec`, and `!id` or `!id@spec` for packages this one cannot live with. See below. |
| `os` | no | Comma list of OS version globs, or `any`. Missing means `any`. Over 1024 characters is refused. |
| `models` | no | Comma list of model globs, or `any`. Missing means `any`. Over 1024 characters is refused. |
| `preinstall` | no | Script run **before** the tree is copied, cwd = staging dir |
| `postinstall` | no | Script run **after** copy, APK install, and service register; cwd = `/data/nemesis/apps/<id>` |
| `preuninstall` | no | Script run after services are stopped, before APKs/`rm` |
| `postuninstall` | no | Copied to tmp then run so it still exists after the tree is deleted |
| `livepatch-first` | no | `1`: this package's `[file.N]` outputs go under every other package's LivePatch steps. For tools that manage files themselves. See [09 - LivePatch](09-LivePatch.md#38-tools-that-manage-files-themselves-livepatch-first). |

A package may also carry `[patch.N]`, `[file.N]` and `[prop.N]` sections to change stock files and properties without writing `/system`. See [09 - LivePatch](09-LivePatch.md).

All listed scripts run as **root** (or `system` if you set `uid=system` on a service; hooks themselves use root).

Hook, `[app.N]`, and `[service.N]` paths may be absolute, but a path with a `..` component is refused at install.

A `spec` in `depends` is one of:

| Spec | Installed version must be |
|------|---------------------------|
| `any`, or no `@spec` | Anything |
| `1.2` | Exactly 1.2 (`1.2.0` counts as the same) |
| `>=1.2` | 1.2 or newer |
| `<=1.2` | 1.2 or older |
| `1.2-1.5` | From 1.2 to 1.5 |

A `!` makes the item an incompatibility: `depends="base@>=1.0,!other,!legacy@<=2.0"`. The package will not install while `other`, or `legacy` at 2.0 or older, is installed, and those packages cannot install while it is. The user has to uninstall one of them first. A package cannot name itself, and cannot both need and refuse the same id.

`os` and `models` items may use `*` and `?`. `nemesis compat <zip|package-id>` prints the verdict and its reasons:

| Verdict | When |
|---------|------|
| `full` | `os` matches |
| `partial` | `os` does not match, and `models` matches |
| `incompatible` | Neither `os` nor `models` matches |

`incompatible` stops the install with exit code 20 until `--accept-risk` is passed. Manager asks first.

The verdict is about the head unit only. Dependencies are listed as reasons but do not change it. They are checked at install:

| Exit code | When | Output lines |
|-----------|------|--------------|
| 21 | The update no longer satisfies an installed package that depends on this one | `dependent <id>\|<name>` |
| 22 | A dependency is missing or the wrong version. `--accept-risk` does not override this. | `dep-missing <id>`, `dep-version ...` |
| 23 | This package and an installed one exclude each other with `!` | `conflict <id>\|<name>` |

Uninstalling a package that others depend on exits 4 and lists them. A dependency can be updated while its dependents stay installed, as long as the new version still satisfies them. `install --force` does not skip these checks: it only carries on when the old version's uninstall hook or `pm` fails during an update.

When a package needs something, Manager looks for it on the USB drive first and then online. If everything can be found, it lists what will be installed or updated and asks before continuing, dependencies first. If something cannot be found, the install stops and says what is missing.

---

## 3. Applications — `[app.N]`

Zero or more sections `[app.0]`, `[app.1]`, …

| Key | Meaning |
|-----|---------|
| `kind` | `sh` — launchable script. `apk` — file passed to `pm install -r` |
| `path` | Relative path of that script or apk inside the package (`bin/tool.sh`, `app/Something.apk`) |
| `package` | Android package name. Uninstall calls `pm uninstall` with this name |
| `component` | Activity `package/class`. `pkg-launch` prefers this |
| `uid` | `root` (default) or `system` |

`nemesis pkg-launch <id>` walks `[app.N]` in order. A `component` starts that activity. Otherwise a `package` starts its launcher activity. Otherwise `kind=sh` runs the script. A `kind=instance` service for that package is started too.

`kind=apk`: install runs `pm install -r` on the file at `path`. KitKat `pm` prints `Success` or `Failure [...]` and still exits 0, so NEMESIS trusts that text. While `sys.boot_completed` is `1`, this head unit rejects a signer that is not on the OEM allowlist and `pm` prints `INSTALL_PARSE_FAILED_INCONSISTENT_CERTIFICATES`, including for a package that was never installed. NEMESIS sets `sys.boot_completed` to `0` for that `pm` call only, then restores the previous value. It does not rebroadcast `BOOT_COMPLETED`. If that failure is `INCONSISTENT_CERTIFICATES` and `pm path` shows the package is already present, NEMESIS uninstalls it and retries once. Uninstall calls `pm uninstall` with `package`, or with the package half of `component`. With neither key, uninstall does not call `pm`. When Android is up, a `pm` result other than `Success` fails the NEMESIS install. When Android is down, the apk stays in the package tree and `pkg-launch` tries `pm install` then.

---

## 4. Services — `[service.N]`

Sections `[service.0]`, `[service.1]`, … Registry name is **`<package-id>/<name>`** so two packages can both use `name=daemon`.

| Key | Meaning |
|-----|---------|
| `name` | Local name (required) |
| `kind` | `sh` (default) — `/system/bin/sh` on `path`. `instance` — `am start` / `am startservice` on `path` (needs Android). |
| `path` | Script relative to the package, or activity/service component for `instance` |
| `uid` | `root` (default) or `system` (uid/gid 1000) |
| `mode` | `restart` — svcmgr restarts when the pid dies. Ordinary packages stop after 5 rapid deaths; the locked `usb-handler` is always restarted. `background` — start once, no restart. `once` — wait for exit. |

`kind=instance` is deferred while Android is down. `kind=sh` does not need zygote.

A `mode=restart` service that dies 5 times is disabled and `service list` shows it as `failed`. Starting it by hand gives it one more run, and if it stays up for 10 seconds the count is cleared so restarts work again. If it dies during that run it stays disabled. Installing, updating, or uninstalling the package also clears the count.

Stdout/stderr of `sh` services go to `/data/nemesis/logs/<id>/<name>.log` (survives reboot).

CLI:

```sh
nemesis service list
nemesis service start hello.tool/hello-daemon
nemesis service stop hello.tool/hello-daemon
nemesis service status hello.tool/hello-daemon
nemesis log service hello.tool/hello-daemon
```

`service stop` holds until `service start`, a reinstall, or the next time the service manager starts (a reboot). Built-in services always restart.

---

## 5. How to create a package

### 5.1 Directory

```text
my-tool/
  NEMESIS.data
  bin/tool.sh          # optional app
  svc/daemon.sh        # optional service
  scripts/pre.sh
  scripts/post.sh
  scripts/preun.sh
  scripts/postun.sh
  app/Something.apk    # optional
```

Minimal `NEMESIS.data`:

```ini
[nemesis]
version=1.1
id=my.tool
name=My Tool
type=application,service
package-version=1.0
short-desc="One line for the list"
os=any
models=any
preinstall=scripts/pre.sh
postinstall=scripts/post.sh
preuninstall=scripts/preun.sh
postuninstall=scripts/postun.sh

[app.0]
kind=sh
path=bin/tool.sh
uid=root

[service.0]
name=my-daemon
kind=sh
path=svc/daemon.sh
uid=root
mode=restart
```

Scripts must be `#!/system/bin/sh` and toolbox-only. Prefer `nemesis remount rw` / `nemesis remount ro` to change `/system`. Toolbox `mount -o remount,rw /system` returns `Operation not permitted` on this unit even as uid 0 (the kernel refuses a remount that would drop `nosuid`). Hooks and `nemesis root` put `/data/nemesis/bin` first on `PATH`, so a bare `mount -o remount,rw /system` in a hook is wrapped. You can still `export PATH=/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin` for other tools.

Before installing or updating from a USB drive or the Package Store, NEMESIS Manager asks the user to confirm a package that may get past LivePatch: with descriptor `version` 1.2 or earlier, a script line with `remount rw`; from 1.3, a `remount` line with `--bypass-livepatch`. Comment lines, `.md`, `.txt`, `.html` and `.data` files, and binaries are not read. `nemesis pkg-info <zip>` shows the result as `syswrite=1`. `nemesis install` on the command line does not ask, and neither does an update from a stick while Android is down.

Worked examples in the source tree: `examples/package-hello/`, `examples/package-hello-v2/` (`mode=background` on v2), `packages/usb-handler/`.

Packages that change files or properties already on the head unit (`adb.tcp`, `wireless.projection`, `voicehandler.vr-gates`, `carplay.session`, and the `projection.*` packages below) do it with LivePatch: `[patch.N]`, `[file.N]` and `[prop.N]` sections in `NEMESIS.data`. `/system` is not written, and no hook backs up or restores live files. See [09 - LivePatch](09-LivePatch.md). Their 1.x releases edited `/system` in place and kept a copy in `/data/nemesis/backup/<id>/`. The 2.x `preinstall` refuses to install while that backup exists, so uninstall the 1.x copy first. `carplay.session` is built for firmware 260507. `projection.tbt` is deprecated and removed; `projection.turn-by-turn` covers it.

`adb.tcp` has its own repository, [adb.tcp](https://github.com/xwtk/adb.tcp). The projection packages and Enable Wireless Features have their own repositories too: [enhanced.projection](https://github.com/xwtk/enhanced.projection), [projection.carplay-aa](https://github.com/xwtk/projection.carplay-aa), [projection.turn-by-turn](https://github.com/xwtk/projection.turn-by-turn), [projection.wifi-recovery](https://github.com/xwtk/projection.wifi-recovery), [projection.ev-routing](https://github.com/xwtk/projection.ev-routing), [projection.carplay-ultra](https://github.com/xwtk/projection.carplay-ultra), [wireless.projection](https://github.com/xwtk/wireless.projection), and [projection-tools](https://github.com/xwtk/projection-tools) for the add-ons' build.

`enhanced.projection` 3.x is split into packages that stack:

- `projection.carplay-aa` (Wireless CarPlay and Improved Android Auto) is the base.
- `projection.turn-by-turn` (Turn-by-Turn Navigation Projection) needs the base.
- `projection.wifi-recovery` (Phone Projection after Wi-Fi Use) needs only the base.

Each one ports on the output of the one below it. None of them installs next to `enhanced.projection` 3.x, so uninstall that first.

`enhanced.projection` 4.x patches nothing itself. It depends on the three packages above and adds the EPP app: a switch for each feature and add-on, a Status tab, and Logging (formerly the HU Logger package) with export to USB. Switches live in `/data/nemesis/epp` (`settings`, `switches/`; see the package's `ADDONS.md`). A patched app reads its switch once, when it starts, so the EPP app offers to restart the head unit after a change. Logging applies at once.

### 5.2 Zip

```bash
python3 tools/make_nemesis_package.py /path/to/my-tool -o my.tool.zip
```

That zips every file under the directory. Inspect with `nemesis pkg-info my.tool.zip` on the unit.

### 5.3 Install on the unit

**USB (usual):**

```ini
[nemesis]
version=1.0
type=install
path=packages/my.tool.zip
```

USB root:

```text
NEMESIS.data
packages/my.tool.zip
```

`path` must be relative (no `/`, no `..`, no shell metacharacters). Insert the stick. If Android is up, confirm install. If the id exists, you get an update prompt. If Android is down, the stick waits for Android unless its root also has `NEMESIS.emergency`.

**USB package list:** `type=list` opens the Package Store on the stick's own list. Each row is a section:

```ini
[nemesis]
version=1.1
type=list

[package.0]
path=packages/my.tool.zip
name=My Tool
short-desc=One line for the list
published=2026-10-31
```

`path` is required and follows the same rules. A row with a bad `path` is dropped. `name` falls back to `path`. Use `YYYY-MM-DD` for `published`, because sorting by date compares the text.

**CLI:**

```sh
nemesis install /storage/usb0/packages/my.tool.zip
nemesis install --update /storage/usb0/packages/my.tool.zip
```

**Manager:** **Package Store** installs from the portal or a USB stick (a `type=list` stick, or a `type=install` stick, which shows its one package). Anything installed by any path appears in **My Packages**, which has Launch and Uninstall on the package's screen.

**Queue:** Store installs, USB installs and Manager uninstalls go through one queue in `/data/nemesis/queue`, one job at a time. No progress popup appears: each one opens **Package Manager** on that package. Package Manager lists Available updates, In progress, Interrupted and Installed. Its rows show the script's status line and a progress bar. The Store downloads up to 3 packages at once, and each download has an X to cancel it. A zip on a USB stick is copied to NEMESIS storage (`/data/nemesis/queue-zips`, on `oem_data`) first, so pulling the stick does not break the install.

```sh
nemesis queue add [--accept-risk] [--move] <zip>   # prints "queued <seq> <id>"
nemesis queue uninstall <id>
nemesis queue resume <seq|all> [--accept-risk]
nemesis queue delete <seq|all>
nemesis queue list
nemesis queue run                                  # works the queue; if it is already running, follows it.
                                                   # Prints each job's result, then what is left and any pending reboot.
                                                   # From a package's hook it returns at once instead of following

```

A `reboot` from a hook while a job runs does not reboot. It is held until the queue is empty. Then NEMESIS shows a 15 s countdown: **Restart Now**, or **Later** to skip the reboot. Outside a job, `reboot` and `nemesis reboot` reboot right away. Jobs that a reboot or power loss cut off are **Interrupted**. On the next boot Package Manager asks whether to continue them. One that stopped inside a script is flagged, because the unit may be half-changed.

### 5.4 Uninstall

```sh
nemesis uninstall my.tool
```

Uninstall runs `preuninstall` in `/data/nemesis/apps/<id>/`, removes that package's APKs and services, runs `postuninstall` if the package lists one, then deletes the package directory. A LivePatch package's mounts and props are removed as part of the same queue job (see [09 - LivePatch](09-LivePatch.md)).

Locked packages print `package is locked` and stay. Wipe NEMESIS removes everything, including locked. If `preuninstall` or `pm uninstall` fails, the package stays, its services are started again, and the exit code is 5. `--force` carries on past that failure.

---

## 6. Install order (what the CLI does)

1. Read `NEMESIS.data` from the zip, the copy nearest the root if there are several; reject a bad `id` or a `..` path.
2. Refuse if locked and already installed.
3. Require `--update` (or USB update confirm) if the id exists.
4. Refuse an update that would break an installed dependent (exit 21).
5. Refuse unmet dependencies (exit 22) and packages excluded with `!` (exit 23).
6. Refuse an `incompatible` package unless `--accept-risk` is passed (exit 20).
7. Extract to `/data/nemesis/stage/<id>`, on `oem_data` (zip-slip `..` members are not applied). Until 1.17.3 the stage was `/data/local/tmp/nemesis/stage/<id>`. That path is now a link to the new one, so an old version's `preuninstall` that looks there for the incoming version during an update still finds it.
8. `preinstall` → LivePatch space check and porting (exit 25 / 26) → copy tree to `/data/nemesis/apps/<id>/` → `pm install` APKs → LivePatch commit → register services → write `packages.db` → `postinstall` → start services. A `preinstall` that refuses therefore shows its own message before LivePatch reads any target.
9. An update first removes the old version (its `preuninstall`, `pm uninstall`, `postuninstall`) and keeps its folder as `/data/nemesis/apps/.<id>.old`, then runs step 8. Its LivePatch entries keep their place in each chain. If the new version fails before it is in (any step up to the LivePatch commit), the old version is installed again from that folder: its `preinstall` and `postinstall` run again, and its patches are still in place, so nothing is ported. The job still fails, and its last line is still why the new version failed: what the old version's install prints is left out of the job's output (`nemesis.log` has NEMESIS's own lines about it). A new version whose `postinstall` fails stays installed, as before.
   If the old version cannot be installed again either, it is removed and its patches are taken off, so nothing stays mounted for a package that is gone. When installed packages depend on it, it stays listed with its files and patches instead, and the job says to install it again.
   An update that the queue resumes after a power cut keeps that folder as the way back. What `apps/<id>` holds then is the stopped run's, so it is removed, even when its scripts fail.

Uninstall runs `preuninstall` → LivePatch re-ports the other packages' chains → `pm uninstall` → `postuninstall` → files removed.

Logs: `nemesis log dump` and `/data/nemesis/nemesis.log`.
