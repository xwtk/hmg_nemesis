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
  moves the stock `new_system_package_*.tar` on the stick, then their list, into
  `NEMESIS-used/` (see below), copies the zip to `/data`, installs it via the shared
  `nemesis update` path, clears the trigger, puts QuickBoot back, removes the Installer,
  reboots.

## Why move the stock tars

The stock SW-upgrade scan re-applies every `new_system_package_*.tar` it finds on the stick.
Each re-apply rewrites `/data/app/NEMESIS-Installer.apk`, which makes PM kill the very app the
binary is using for its status screen. As soon as the binary has the stick, it moves those
tars into `NEMESIS-used/` on the stick, then `NEW_TarList.txt_encrypted` and its `.rsa`, so
the scan finds neither tars nor a list (the list goes last, so a scan reading it finds no
tars) and the loop stops. A stick that is in at the start gets this before the status screen
is raised, as the scan looks a few seconds after the start. It is best-effort: the vfat stick
may be read-only to our process (we only depend on being able to *read* it), so a failure is
logged, not fatal — the persisted `swverify` trigger drives the install (and any retry) either
way, and moving never blocks a retry since the binary and APK are already staged. To use the
stick on another car, move the files in `NEMESIS-used/` back to the top of the stick.

## Why reuse `cmd_update`

`cmd_update` already does extract → verify `MD5SUMS` → ELF+run check → backup →
atomic `apply_update` (which also does the QB hook + cacerts + core packages + migrate)
→ power-cut recovery (`finish_cut`) → reboot via `real_reboot` (setprop sys.powerctl,
kernel fallback). `usb-install` is orchestration around it: USB discovery, status push,
trigger teardown, Installer removal. The staged binary's version equals the package's, so
the normal version gate would call any install up to date: `usb-install` asks the installed
`/system/xbin/nemesis version` instead. A fresh unit, an older NEMESIS, or one whose binary
does not answer passes `--force`; the same version goes through the normal gate (rc 9
"already current", or finishing a cut-off update); a newer one is left alone.

## QuickBoot

The ON poke turns `persist.sys.QB.use.allow` off. Before its first poke (trigger not set yet)
the Installer writes `was=<value>` to `/storage/upgrade/NEMESISQB`; whenever the binary
clears the trigger it puts that value back (`true` without a note) and deletes the note.

## Invocation

init runs the staged binary at `/data/local/tmp/nemesis/nemesis` with no args. `main()`
treats "no args + argv[0] under /data/local/tmp/nemesis" as `usb-install`. `usb-install`
is also a normal verb for tests. (Risk: if a car shows init passes a different argv[0],
add a 2-line exec wrapper as the service path instead — trivial.)

## Status contract (binary → app)

File `/storage/upgrade/NEMESIS-status`, four lines: `<state>\n<detail>\n<boot id>\n<note>\n`.
The app polls it and shows `detail` as the main line (the version, when there is one) and `note`,
if any, smaller under it (what to do with the stick). The binary also `am start`s the activity
so it comes back if the stock re-scan closed it or another screen covered it. `am` starts a whole
VM, so after the first time it skips that while `/storage/upgrade/NEMESIS-front` holds the pid of
a live `com.nemesis.installer` (the screen writes it when it comes to the front and deletes it when
it leaves; the binary deletes an earlier start's). The boot id (`/proc/sys/kernel/random/boot_id`)
lets the app pass over a file an earlier start left; with no status of this start 30 s after its
poke, the app says the install did not start. States:

| state | meaning |
|---|---|
| `starting` | preparing |
| `waiting` | waiting for the stick to mount / the package to appear (bounded, 180s) |
| `copying` | copying the zip off the stick |
| `installing` | the update path is running — do not remove the stick |
| `installed` | done; Installer removed, rebooting |
| `already` | same or newer NEMESIS installed, nothing changed; Installer removed after 15 s |
| `nostick` | no package found within the wait; trigger cleared; the second time in a row, the Installer is removed after 15 s, and if an unfinished earlier start moved the stick's files (`usb-moved` note) the message says to move them back first |
| `failed` | left as it was; re-insert and restart to retry (trigger kept) |

## Done on this branch

- `native/install.c` (`cmd_usb_install`) — the root bootstrap. Builds clean.
- `make_nemesis_installer.py` — slim tars (binary + Installer APK) + `NEMESIS-core.zip` on the
  stick; control script removed. Logic self-tested.
- Installer app — `BootReceiver`/`Prompt` poke the misc service on boot (no Proceed/Decline),
  `InstallerActivity` is a status viewer reading `/storage/upgrade/NEMESIS-status`. Dead
  Proceed/Decline UI (card/installer layouts, SweepBar, PathText) removed, and later the
  strings, drawables, styles, sizes and certificate bundle only it used. APK compiles
  (unsigned; signing needs the keystore on the build machine).

## Still TODO on this branch

- Tests: host/native coverage for `usb-install` (needs stubs for `am`, `pm`, the misc service,
  and a stand-in stick + `/system`), added to `make test-hooks`.
- Validation: the boot auto-trigger and the real USB-sourced install only prove out on a
  car; the test harness covers the logic meanwhile. Root reading the vfat stick is confirmed.
