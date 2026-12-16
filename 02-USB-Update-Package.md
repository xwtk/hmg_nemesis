# Entrypoint variant 2 - USB update package

This is the second entrypoint variant for NEMESIS. The first entrypoint variant is documented in [01 - DSP OTA troubleShooter](01-DSP-OTA-troubleShooter.md).

Unlike variant 1, this entrypoint does not need Engineer Mode's DSP OTA menu. It reuses the stock USB system-package upgrade flow already shipped on the unit. The build script is `USB package path/make_nemesis_installer.py`; the control script and Installer APK sources live in the same folder.

Target:

- Head unit: Gen5W (HKMC), Telechips **TCC803x**
- OS: Android **4.4.2** (KitKat)
- Firmware family exercised in development: **260507**
- Entry in the car: standard USB system-package upgrade

---

## 1. Preparing the `new_system_package` file

The stock extractor reads a tar whose name is `new_system_package_{BRAND}.{REGION}.{VARIANT}.{VERSION}.tar`. The build script writes one file per (brand × region × variant) pair so a single stick covers the full matrix; the real-world matrix is listed in `BRANDS`/`REGIONS`/`VARIANTS` near the top of `make_nemesis_installer.py`. `VERSION` is a placeholder high enough that the unit accepts it as an upgrade.

Each tar reuses the members of a genuine stock template (`--template path/to/new_system_package_*.tar`) verbatim, except for the single `./usb_news/../../../data/property/persist.sys.usb.config` entry, which is dropped. In its place the build script writes five new members whose names start with `./usb_news/../../.../` so the extractor, whose working directory is `/storage/upgrade/usb_news/`, writes them outside that directory:

| Tar member name                                                             | Lands at                                          |
|-----------------------------------------------------------------------------|---------------------------------------------------|
| `./usb_news/../../../data/local/tmp/nemesis/nemesis.bin`                    | `/data/local/tmp/nemesis/nemesis.bin` (ELF)       |
| `./usb_news/../../../data/local/tmp/nemesis/NEMESIS.apk`                    | `/data/local/tmp/nemesis/NEMESIS.apk` (Manager)   |
| `./usb_news/../../../data/local/tmp/nemesis/porter.jar`                     | `/data/local/tmp/nemesis/porter.jar` (LivePatch engine) |
| `./usb_news/../../../data/local/tmp/nemesis/nemesis`                        | `/data/local/tmp/nemesis/nemesis` (control script)|
| `./usb_news/../../../data/app/NEMESIS-Installer.apk`                        | `/data/app/NEMESIS-Installer.apk` (Installer)     |

Nothing in the stock flow validates the member names. The extraction order is the order given above: the staged files first, then the control script, then the Installer. A copy that stops early leaves no Installer, so no prompt appears. The control script also checks each staged file against the size and the MD5 the build wrote before it changes anything.

Build:

```sh
cd "USB package path"
make TEMPLATE=/path/to/new_system_package_*.tar
```

Output lands in `USB package path/out/`. Copy its contents to the root of the USB stick alongside the stick-extras already placed there by the build (`splash.png`, the RSA-signed `NEW_TarList.txt_encrypted*`).

## 2. Installing the APK and files into the system

Plug the stick into the head unit. The stock Upgrade UI lists the tars; accept the upgrade. For every tar on the stick the stock extractor runs `tar -x` with `cwd = /storage/upgrade/usb_news/`, which writes:

- The staged files and the control script into `/data/local/tmp/nemesis/` (owned `shell:shell`, extractor-written as root).
- The Installer APK into `/data/app/`, where the Package Manager scans it at the next boot and installs it as `com.nemesis.installer`.

The stick reboots as part of the normal upgrade flow. On the next boot, PM registers the Installer; the Installer's `BootReceiver` launches `InstallerActivity`, which shows the agreement UI. Nothing has been written to `/system` at this stage — if the user declines, the only on-device residue is the Installer APK itself and the files under `/data/local/tmp/nemesis/`, all of which the control script removes if it runs the decline branch.

The Installer opens its screen on the boot broadcast and on the QuickBoot power-on broadcast, at every start until it is answered. Right after a restart the broadcast can arrive late, and the unit's own disclaimer and home screens can open on top of the Installer. So for two minutes after each start, the Installer checks again at 10, 20, 30, 45, 60, 90 and 120 seconds. It brings its screen back if it has not yet been on screen for 4 seconds or been touched. Once the owner has seen it or answered it, it stays where the owner left it.

Each step is appended with its time to `/storage/upgrade/NEMESIS-installer.log` and to logcat under the tag `NEMESIS-Installer`. The steps are the broadcast, each open, on screen, covered, seen, and the answer. The log holds times and steps only. It is world-readable, it starts over past 64 KB, and it stays after the Installer is removed. If no log exists after a restart, the Installer was never installed or never received a start broadcast.

## 3. Initiating the NEMESIS installation

When the user accepts, the Installer writes `1` and a token for this attempt to `/storage/upgrade/NEMESISAGREEMENT` (writable as the app's uid because `/storage/upgrade/` is `0777`) and calls:

```
service call com.hkmc.misc 6 s16 NEMESISSVC
```

Transaction `6` of `com.hkmc.misc` reads an `int` equal to the `s16` argument's **length** and calls `setSystem(int)` with it. A 10-character argument therefore selects `setSystem(10)`, whose effect is to set `persist.sys.swverify=nemesis`. `init.daudio.rc`'s matching line

```
on property:persist.sys.swverify=nemesis
    start nemesis_sw
```

starts a oneshot root service whose `exec` is `/data/local/tmp/nemesis/nemesis` — the control script the extractor just staged there. It runs as `uid=0`.

The control script reads `/storage/upgrade/NEMESISAGREEMENT` and deletes it straight away, so each answer runs at most once. `swverify` survives a reboot, so a run cut short (power lost, a hang) starts the script again at the next boot; with the agreement gone, that run only clears the trigger, and the Installer asks again.

- `1` — installs the ELF to `/system/xbin/nemesis` (mode `4755`), the Manager APK to `/system/app/NEMESIS.apk`, writes `install-recovery.sh` and the quickboot hook, installs root CAs, pokes the 11-character `NEMESISSVCX` to clear `swverify` and engineer mode, puts `persist.sys.QB.use.allow` back as it was (below), removes the Installer and the four staged files, and reboots via a finisher placed in `/storage/upgrade/` (the `0777` location, since `nemesis root` lacks `CAP_DAC_OVERRIDE` for `/data/local/tmp/`). The finisher removes the folder only when it is empty: an installed NEMESIS keeps its own files there. It asks init for the restart with `setprop sys.powerctl reboot`, not with the `reboot` command: that one makes the same request and then waits for ever, so nothing after it could run. If the unit is still up 10 seconds later, the finisher runs `nemesis reboot`, which asks init again and goes to the kernel after 10 more seconds. If the unit is still up after that, a toast asks the owner to restart it.

The script never removes a working file before its replacement is whole, and it replaces no file until all of them are ready. First it makes every new file beside its target as `.new`: the LivePatch engine, the binary, the Manager and `install-recovery.sh`. Each is checked against the size and the MD5 the build wrote, and the new binary must also run (`nemesis version`). The QuickBoot script with NEMESIS's hook is built as a copy on `/data` and checked, and the original is copied beside it, compared byte for byte, and only then named `qb_runtime.orig`. Only then do the files take their places, one rename after another, with nothing in between that is expected to fail. `qb_runtime.sh` goes first, because it is the one write that is not a rename (written in place, it keeps its owner and mode); it is compared with the copy byte for byte afterwards (`cmp`, so also on a unit without `md5`) and put back if the write failed. The put-back is compared too. If it falls short as well, the original stays in `/data/nemesis/qb_runtime.orig`, and the reason names it. The binary goes in before the LivePatch engine, so a binary that cannot go in leaves the old one with its own engine. So a step that fails has replaced nothing, and the unit is not left with files of two versions. A write test (`/system/.nemesis-probe`) decides whether `/system` is writable, not the remount's exit code. The shell makes that file itself, so the test needs no command, and it does so in a subshell: on the unit's shell a redirection that fails on `:` ends the script on the spot. A failed step removes the `.new` copies, so a retry is not short of room; `/system` needs room for one extra copy of each file. A run that lost power can leave copies behind: the next Proceed writes over them, and any run that removes the Installer removes them too. A run that lost power while it wrote `qb_runtime.sh` leaves it neither as its copy holds it nor as the one with the hook. The next Proceed puts the original back from the copy before anything else, the removal of the Installer does the same before the copies go, and no failed step removes the copy while the script is still cut short. The troubleshooter stick (document 01) keeps and puts back the same copy. A `qb_runtime.bak` left by 1.17.4 is never put back and stays as it is: 1.17.4 made it in place, so a power cut can leave it short. For that, `/system` is made writable only when one of them will not go, and read-only again afterwards. A failed step over an installed NEMESIS leaves it as it was, still running.

The MD5 check uses the unit's own `md5` command, and only after that command has given the known sum of a known file. On a unit without the command, or with one that prints something else, the script goes by the sizes alone and says so in its log.

- `0` — skips the install, runs the same teardown (`NEMESISSVCX` + QB restore), removes the Installer, the stage and any copies a cut-short run left, and exits without rebooting.
- anything else — no answer to act on; the script runs the same teardown, so a leftover `swverify` does not start it at every boot, and leaves the Installer and the stage for the next answer.

The teardown does not take the misc service's word for it: it reads `persist.sys.swverify` back. A trigger left on by a run that was cut short starts the script while the unit is still starting, before the misc service is there to ask. In that case the script waits for `sys.boot_completed` (3 minutes at most) and asks again. If the trigger is still set after that, or the misc service gave no answer on a unit that has started, the script clears the property itself.

The 10-character poke also turns `persist.sys.QB.use.allow` off, and the 11-character one does not turn it back on. Before its first poke, while the trigger is not set, the Installer writes what the property was to `/storage/upgrade/NEMESISQB`: `was=true`, `was=false`, or `was=` for a property that was not set. The teardown puts that value back. Without the note, or with one it does not know, it sets `true`, as it always did. A run that ends by removing the Installer removes the note; after a failed run it stays for the next press.

init does not start a service that is still running, so an answer given while a run is ending (a failed run in its teardown, or the run above waiting for the unit) would start nothing. Before such a run exits it looks for a new answer, told from its own by the token, and starts over for it.

If a step that writes to the unit fails (remounting `/system`, a copy or its size or MD5, the new binary's run test, the boot script, the QuickBoot hook, the LivePatch engine), the script stops before the restart. It writes `failed` and the reason to `/storage/upgrade/NEMESISRESULT` (below), shows the reason as a toast, runs the same teardown, and keeps the stage and the Installer. The Installer shows that reason and turns Proceed and Decline back on: Proceed tries again from the stage, and Decline removes the Installer and the stage. Until one of them is pressed, the Installer opens at each start, as it does before the first answer. Root CAs stay best effort, as before.

If a staged file is short, missing or not what the stick was built with, Proceed cannot help, so the script removes the Installer and the stage as on Decline, without the restart, and its toast asks for the USB install to be run again. `/system` is not touched.

Every run that has an answer writes how it ended to `/storage/upgrade/NEMESISRESULT`: the attempt's token, then a state (`installed`, `declined`, `refused`, `incomplete` or `failed`), then a detail line. It writes the file under another name and renames it, so the Installer never reads half of it. The script writes the result before it removes the Installer, and a finished install waits 2 seconds more, so the screen shows the outcome before it closes. Removing the Installer is what closes its screen. The script then asks `pm path` whether the Installer is still installed. If it is, the script says so in a toast and keeps the result for the Installer's next start; otherwise it deletes the result.

Nothing after the result can hold the run up for long. Toasts go out in the background, after the result: `am broadcast` waits for every app that takes the broadcast. `pm uninstall` has 60 seconds, `pm path` 30 and the misc service's `service call` 20 (4.4's toolbox has no `timeout`, so the script stops the command itself; it looks for the command's end ten times in the first second and once a second after that); a `pm path` with no answer in time counts as the Installer still being installed. Once everything is in place, the script stops the NEMESIS daemons its pidfiles name (the restart starts the new ones), but only a process whose command line names `/system/xbin/nemesis` or `/data/nemesis/`: an old pidfile's number can belong to the script or the Installer by then, and their names hold "nemesis" too.

While it works, the script writes the attempt's token and its current step to `/storage/upgrade/NEMESISSTEP`, and the Installer shows the step among the facts at the foot of its card ("Last step: copying NEMESIS Manager").

The Installer checks that the script has begun. As soon as the script reads the answer, it writes the attempt's token to `/storage/upgrade/NEMESISSTARTED`; the answer file being gone also counts as a start. If neither happens within 30 seconds, the Installer deletes the answer, turns Proceed and Decline back on and says why, from `persist.sys.swverify` and init's record of the service (`init.svc.nemesis`, which apps can read):

- The service is still running: an earlier run has not finished, and init does not start a second one. A restart of the unit ends it.
- The service stopped after the poke: the script ran but did not find the answer.
- The service never ran since the unit started, and the trigger is set: init did not start the script (no such service on this software, or a staged script it cannot run).
- The service never ran, and the trigger is not set: the misc service did not act on the poke.

With the answer gone, a trigger left set cannot start an install by itself at the next boot: that run only clears it.

The Installer has the NEMESIS Manager's look, in the unit's day or night colours (Android's night setting) and for both screen sizes. Its page asks the question. From the answer on, a card over the page says what is happening: a short message, a moving bar while work is under way, and an install's minutes. Then the card shows the result, with the buttons for it. Proceed comes back only when another run is safe:

- `failed`: the reason, with Proceed and Decline.
- `installed`, `declined`, `refused` or `incomplete`: what happened while the script removes the Installer. If the screen is still there 20 seconds later, the removal failed, and the card offers Remove Installer, which opens the system's uninstall screen.
- No result, and the script stopped: the Installer reads `init.svc.nemesis` and looks for the script and its finisher among the running processes (`/proc/*/cmdline`). Once the service shows `stopped`, or a script it saw running is gone, for 3 seconds with no result, it checks what is in `/system` at once. It does not wait 10 minutes.
- No result within 10 minutes: if the script is still running, the card says so and offers Check Status. If NEMESIS's binary and Manager are in `/system` at the sizes the stage had when the owner pressed Proceed, and both were written since the press, as was `install-recovery.sh` (the last file an install puts in place), it says NEMESIS is installed and offers Remove Installer. An install replaces each with a new file, and a unit that had this version before has the sizes already: there the screen says that the version was already on the unit and its files were not replaced. If only the binary and the Manager were written, the run stopped before the end, and the screen says so. In all other cases nothing is running and NEMESIS is not all in place, so Proceed and Decline come back.

Two checks come before the answer, because the unit's updater copies the Installer from a USB stick at every start as well as when it is plugged in. A stick left in over the restart puts the Installer back, whatever the answer was. The copy also closes an Installer that is on screen: Android takes an app whose file is written over out of its list of apps, which closes it, and on the units seen so far it is back only at the next start.

- **The stick is still in.** While `/storage/usb0/NEW_TarList.txt_encrypted` is there, the Installer looks for it each second, greys its buttons and asks for the stick to be taken out and the head unit restarted. The buttons are back once the file has been gone for two checks, a second apart, in case the stick came out before the copy closed the screen. A stick that the Installer cannot see does not hold anything up.
- **NEMESIS is already on the unit.** If `/system` has NEMESIS's binary and a Manager of the stage's version or a newer one, the Installer opens with a card that says so. Remove Installer is the same as Decline: NEMESIS stays as it is. Install Anyway goes on to the page, which asks as usual. A unit with an older NEMESIS gets the page at once.

The Installer keeps the attempt (token, answer, the staged sizes, when the installed files were written) in its own preferences until the owner can answer again. A screen that the head unit recreates, or that opens after a restart, picks up the same attempt: from the result file, or from `/system` when there is none. If the app's process was restarted while the script still runs, the screen goes back to the progress text. Every press after a failed attempt first pokes the 11-character `NEMESISSVCX` (it clears `swverify` and engineer mode), so the trigger fires again even if it was still set. The poke has 20 seconds: one that does not return counts as failed, and Proceed and Decline come back with the reason. A press that never starts the script leaves `persist.sys.QB.use.allow=false`, because the control script's teardown note says the ON poke sets it; the Installer cannot restore it, and the next run that reaches teardown does, from the Installer's note.

After a successful install, the stick's files are gone from `/data/local/tmp/nemesis/`, `swverify` is cleared, and the unit boots with NEMESIS present exactly as a variant-1 install leaves it. See [04 - Install and uninstall](04-Install-and-Uninstall.md) for the shared uninstall procedure.

### Logs and the facts on screen

Each run of the script writes `/storage/upgrade/NEMESIS-script.log`, which stays after the Installer is removed and starts over past 64 KB (the previous one is kept as `.old`). A run starts with the answer, the NEMESIS version it installs, the Installer's build, the unit's software (`ro.build.product`), the SELinux mode, the trigger and QuickBoot properties (with the Installer's note), whether the unit has finished starting, the script's ids, a listing of NEMESIS's files, `app_process` and the stage, and the free space on `/system`, `/data` and `/storage/upgrade`. Then come one line per step, the errors of every command, and the result. The Installer keeps its own log in `/storage/upgrade/NEMESIS-installer.log`: the start broadcasts, when the prompt was on screen, how the poke went, when the script began and how it ended, and each screen it showed with the facts below. Lines in both logs carry the seconds since the unit started, so the two line up.

Once an attempt has begun, the card shows a few facts at its foot, under a line of their own and in small print. They are for a photo in a bug report, not for the owner, so they stay apart from the message: the unit's software, the Installer's version and build, the attempt number on this unit, init's state of the service and the trigger, the time since the press, and the last step the script reported. The build is the CRC32 of the Installer's own file, since the version is the same for every build; the script's log and the builder's output name the same number.
