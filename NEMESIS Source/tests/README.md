# Tests

Host tests run on a Linux PC with `make test-meta test-zip test-db test-log test-verify test-update test-space test-setting test-ota test-svc test-usb-install test-usb-handler test-wake test-try test-queue test-modem test-hooks`. They need `cc`, zlib's headers (`test-zip`), `python3` and, for the hook check, `unshare` and `bash` (`mksh` if installed).

| Test | What it checks |
|------|----------------|
| `meta_host_test.c` | `NEMESIS.data` parser (`make test-meta`) |
| `zip_host_test.c` | Package zips: every member unpacks to the size and checksum the zip gives, and a damaged one (a changed byte or bit, wrong sizes or checksum, stored or deflated, with or without a data descriptor) is refused by every reader of it and named; a reader of one file unpacks only that file, and the /system-write scan reads binary files only up to their first NUL (`make test-zip`) |
| `db_host_test.c` | `packages.db` and `services.db` writes: a reader sees a whole file, unchanged text is not written, the lock keeps every change and gives up rather than hang (`make test-db`) |
| `log_host_test.c` | Log rotation: the 2 MB cap, the `.log.1` copy, and emptying the log when the copy cannot be saved; a failed job's last line (`make test-log`) |
| `try_host_test.c` | Try Anyway: a port the porter is not sure of is asked about, not cached before the answer, accepted for its app alone and forgotten by an uninstall (`make test-try`) |
| `queue_host_test.c` | LivePatch's notes for the queue: each package gets one job, also one noted while the queue reads the note (`make test-queue`) |
| `verify_host_test.c` | Reading from an odex which classes Android's verifier turned down and which libraries it was made with, on made-up and damaged files (`make test-verify`) |
| `update_host_test.c` | A NEMESIS update cut off at every step, and the start after it cut off at every step as well: the unit ends up with all of the new version or all of the old one (`make test-update`) |
| `space_host_test.c` | `nemesis storage`: what counts for which package, that no file counts twice, clearing the cache, and storage that is not mounted (`make test-space`) |
| `setting_host_test.c` | A package's settings: what its `NEMESIS.data` may declare, which values fit, the values file over an update, and what is told when one changes: its script, services, app and `nemesis setting watch` (`make test-setting`) |
| `ota_host_test.c` | Disable OTA system updates: a unit without the factory update app, one whose app lacks a part, and a `pm` that fails (`make test-ota`) |
| `svc_host_test.c` | Services. In safe mode those of a package that uses LivePatch stop and wait, and only those; `svcmgr` restarts what ends, gives up on what keeps crashing, honours a stop, cuts a log written fast, brings the watchdog back, and rests while nothing happens. The watchdog brings `svcmgr` back, never twice, tells once that Android is up, and answers the root channel at once (`make test-svc`) |
| `usb_install_host_test.c` | The USB installer: it says the stick is there as soon as it is mounted, before the stock files are moved, and tells a stick without the package from no stick (`make test-usb-install`) |
| `usb_handler_host_test.c` | The USB handler on a made-up clock: when it asks about a drive that goes in, comes out, is swapped, half copied, in at start-up or an emergency one, and how seldom it looks when nothing happens (`make test-usb-handler`) |
| `wake_host_test.c` | What the USB handler, `svcmgr` and the watchdog sleep on: files, mounts, the end of a child or the parent, each told once, the sockets of the root channel, and no spinning when a source is gone (`make test-wake`) |
| `modem_host_test.c`, `modem_host_test.sh`, `fake_iptables.py` | Use built-in modem: the iptables rules that keep package apps and the Manager off the modem, against a fake `iptables` (`make test-modem`) |
| `setup_press_test.py`, `store_logic_test.py` | Manager button-press and Store logic (needs a JDK) |
| `package_state_test.py` | A package's page in the Manager: what it shows and what its buttons do in each state (needs a JDK) |
| `feedback_logic_test.py` | Feedback Manager rules: Store packages only, 5 h wait, version lock, dismissals and state encoding (needs a JDK) |
| `popups_test.py` | Every popup that the Manager, the USB handler, the queue or a boot script opens is one the Manager knows, and it knows none that nothing opens |
| `health_logic_test.py` | Manager home screen health row: which state shows, from `nemesis health` and the queue (needs a JDK) |
| `installed_logic_test.py` | When the Manager asks nemesis again and whose answer stands, and the list of installed packages (needs a JDK) |
| `check_manager_apk.py` | Built Manager APK is well formed |
| `pkg_live_snapshot.sh` | `adb.toggle` example hooks and `adbctl.sh`, in a private namespace |
| `troubleshooter_test.sh` | The troubleshooter stick's script, in a private namespace: a clean install, and the QuickBoot script's copy, named only once it is whole. A write that falls short is put back, and a script a run left cut short (power off) is put back from its copy before anything else. 1.17.4's `qb_runtime.bak` is never used. Runs under mksh when installed. |
| `pkg_livepatch_check.py` | LivePatch packages: every `[patch]`/`[file]` points at a shipped file, no hook writes `/system`, head-unit scripts call only commands the unit has |
| `hu_script_check.py` | Head-unit scripts outside LivePatch packages (`boot/`, `usb_bundle/`, the packages' and examples' `bin`/`scripts`/`svc`, the examples' `NEMESIS.sh`) parse under mksh and call only commands the unit has; `--built` checks the generated OTA troubleShooter bootstrap instead |
| `porter_fp_test.sh` | A fingerprint pack (`porter convert`) ports exactly like its smali pack (given as the argument, e.g. projection.carplay-aa's `native/porter`), in batch and serve mode, on every build in the porter corpus (`UNIVERSAL`, skipped when it is missing; needs a JDK and `d8`) |

The emulator tests (the QEMU lab that boots a Gen5W system image and installs NEMESIS in it) are not published, because they depend on a firmware image that cannot be redistributed. `make test-emu` is kept for reference and stops unless `NEMESIS_EMU_DIR` points at such a lab. A host run does not prove a head-unit script: the unit's shell has no `printf`, `awk` or `sed`, so run changed scripts on a real unit or an emulator before relying on them.
