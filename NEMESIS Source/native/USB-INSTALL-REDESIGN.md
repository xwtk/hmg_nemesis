# USB first-install redesign (Option 2) — WIP on `feat/usb-slim-installer`

Goal: shrink the blind extraction stage and move the heavy copy into the stage where
the app can show status. Built on top of #274 (merged: atomic stage-then-swap).

## Shape

- **Tars (stock extractor):** stage only the full `nemesis` binary (as the init swverify
  service `/data/local/tmp/nemesis/nemesis`) and the Installer app APK. No copy of NEMESIS.
- **On the stick, as a plain file:** `NEMESIS-core.zip` — an ordinary `type=update`,
  `id=nemesis.core` zip built by `tools/make_update_zip.py`. It carries its own `MD5SUMS`
  manifest and all core files (binary, Manager APK, install-recovery.sh, porter.jar/out,
  qb_hook, cacerts). No sizes/MD5s baked into the installer binary.
- **Installer app:** a `BootReceiver` pokes `com.hkmc.misc` on boot (no Proceed/Decline,
  no agreement file). Its activity is a status screen the binary drives.
- **Root binary (`nemesis usb-install`, `native/install.c`):** finds the zip (bounded wait),
  renames the stock `new_system_package_*.tar` on the stick to `*.tar.bak` (see below),
  copies the zip to `/data`, installs it via the shared `nemesis update` path, clears the
  trigger, removes the Installer, reboots.

## Why rename the stock tars

The stock SW-upgrade scan re-applies every `new_system_package_*.tar` it finds on the stick.
Each re-apply rewrites `/data/app/NEMESIS-Installer.apk`, which makes PM kill the very app the
binary is using for its status screen. As soon as the binary has the stick, it renames those
tars to `*.tar.bak` so the scan no longer matches and the loop stops. It is best-effort: the
vfat stick may be read-only to our process (we only depend on being able to *read* it), so a
rename failure is logged, not fatal — the persisted `swverify` trigger drives the install (and
any retry) either way, and renaming never blocks a retry since the binary and APK are already
staged.

## Why reuse `cmd_update`

`cmd_update` already does extract → verify `MD5SUMS` → ELF+run check → backup →
atomic `apply_update` (which also does the QB hook + cacerts + core packages + migrate)
→ power-cut recovery (`finish_cut`) → reboot via `real_reboot` (setprop sys.powerctl,
kernel fallback). `usb-install` is orchestration around it: USB discovery, status push,
trigger teardown, Installer removal. Fresh unit passes `--force` (the staged binary's
version equals the package's, so the normal version gate would call it up to date); an
existing install goes through the normal gate (upgrade, or rc 9 "already current").

## Invocation

init runs the staged binary at `/data/local/tmp/nemesis/nemesis` with no args. `main()`
treats "no args + argv[0] under /data/local/tmp/nemesis" as `usb-install`. `usb-install`
is also a normal verb for tests. (Risk: if a car shows init passes a different argv[0],
add a 2-line exec wrapper as the service path instead — trivial.)

## Status contract (binary → app)

File `/storage/upgrade/NEMESIS-status`, two lines: `<state>\n<detail>\n`. The app polls it
and shows `detail`; the binary also `am start`s the activity so it comes back if the stock
re-scan closed it. States:

| state | meaning |
|---|---|
| `starting` | preparing |
| `waiting` | waiting for the stick to mount / the package to appear (bounded, 180s) |
| `copying` | copying the zip off the stick |
| `installing` | the update path is running — do not remove the stick |
| `installed` | done, rebooting |
| `already` | NEMESIS already current; remove the stick |
| `nostick` | no package found within the wait; trigger cleared |
| `failed` | left as it was; re-insert and restart to retry (trigger kept) |

## Done on this branch

- `native/install.c` (`cmd_usb_install`) — the root bootstrap. Builds clean.
- `make_nemesis_installer.py` — slim tars (binary + Installer APK) + `NEMESIS-core.zip` on the
  stick; control script removed. Logic self-tested.
- Installer app — `BootReceiver`/`Prompt` poke the misc service on boot (no Proceed/Decline),
  `InstallerActivity` is a status viewer reading `/storage/upgrade/NEMESIS-status`. Dead
  Proceed/Decline UI (card/installer layouts, SweepBar, PathText) removed. APK compiles
  (unsigned; signing needs the keystore on the build machine).

## Still TODO on this branch

- Tests: host/native coverage for `usb-install` (needs stubs for `am`, `pm`, the misc service,
  and a stand-in stick + `/system`), added to `make test-hooks`.
- Cleanup: dead strings/drawables left from the old Proceed/Decline UI (harmless, unreferenced).
- Validation: the boot auto-trigger and the real USB-sourced install only prove out on a
  car; the test harness covers the logic meanwhile. Root reading the vfat stick is confirmed.
