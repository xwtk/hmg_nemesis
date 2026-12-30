# usb_bundle

DSP OTA drops a single `troubleShooter` member. That script installs the SUID
`/system/xbin/nemesis` CLI, Manager APK (`/system/app/NEMESIS.apk`), and the
`install-recovery.sh` watchdog hook. It does **not** patch any stock APK
(launcher, Settings, Engineering Mode, `package_lists.xml`).

## Install

```bash
cd path/to/nemesis   # "NEMESIS Source/" in the published repo
make
make -C "../USB OTA troubleShooter path" verify   # after its `make` built the tar
```

Copy `ota_package.tar` (same bytes as `ota_package_troubleshooter.tar`, both in
`USB OTA troubleShooter path/out/`) to USB →
Engineering Mode → USB Copy → DSP → **Update OTA** → reboot.

Details: [`DEVICE_TEST.md`](DEVICE_TEST.md).

## Opening Manager (no All Apps tile)

Gen5W All Apps is a hardcoded grid in `Launcher_WP3`, so `MAIN`/`LAUNCHER` on
Manager is ignored. Do not patch the launcher for other cars.

USB Handler is the entry point. It only reads **`/storage/usb0/NEMESIS.data`**.
Watchdog, svcmgr, USB Handler, and `kind=sh` package services do **not** depend
on zygote or Activity Manager. `type=open` starts Manager directly (needs a
working framework).

When Android **is** up, USB Handler shows Yes/No Manager dialogs for execute and
install. When it is down, only a stick with a `NEMESIS.emergency` file next to
`NEMESIS.data` is acted on: `type=execute` and `type=install` then run without a
prompt, so the stick can recover the HU, and after about 20 s NEMESIS mounts the
stick itself. Any other stick waits until Android is up and is asked about then.

Open Manager (see `examples/usb-stick-open/`):

```ini
[nemesis]
type=open
id=open-manager
name=Open NEMESIS Manager
version=1
compat=gen5w
```

That starts `com.nemesis.manager/.MainActivity`. Execute / install descriptors
still work (`examples/usb-stick-execute/`, `examples/usb-stick-install/`). A bare
`NEMESIS.sh` is ignored until you use `type=execute`.

For a unit that keeps restarting, `examples/usb-stick-safe-mode/` turns LivePatch
safe mode on and copies the log to the stick. Plug it in before the unit starts.

Same package `id` already installed → update confirm in Manager. The
`usb-handler` package cannot be updated or uninstalled except via **Wipe NEMESIS**.

## Wipe

Manager → Wipe NEMESIS, or `nemesis wipe --confirm`. That is the only path that
removes locked packages and deletes the CLI. Stock apps are not touched.

`uninstall_nemesis.sh` calls wipe when the CLI is present.

## Contents

| File | Purpose |
|------|---------|
| `uninstall_nemesis.sh` | `nemesis wipe --confirm` |
| `open-manager/NEMESIS.data` | USB stick that opens Manager (`type=open`) |
| `diag_nemesis.sh` | Writes NEMESIS's state to the stick or `/data/local/tmp` (run on the HU as root) |
| `validate_system_tools.sh` | Host check (the tar check is `verify_tars.sh` in `USB OTA troubleShooter path/`) |
