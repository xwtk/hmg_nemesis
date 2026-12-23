# Tests

Host tests run on a Linux PC with `make test-meta test-db test-log test-verify test-update test-modem test-hooks`. They need `cc`, `python3` and, for the hook check, `unshare` and `bash` (`mksh` if installed).

| Test | What it checks |
|------|----------------|
| `meta_host_test.c` | `NEMESIS.data` parser (`make test-meta`) |
| `db_host_test.c` | `packages.db` and `services.db` writes: a reader sees a whole file, unchanged text is not written, the lock keeps every change and gives up rather than hang (`make test-db`) |
| `log_host_test.c` | Log rotation: the 2 MB cap, the `.log.1` copy, and emptying the log when the copy cannot be saved (`make test-log`) |
| `verify_host_test.c` | Reading from an odex which classes Android's verifier turned down and which libraries it was made with, on made-up and damaged files (`make test-verify`) |
| `update_host_test.c` | A NEMESIS update cut off at every step, and the start after it cut off at every step as well: the unit ends up with all of the new version or all of the old one (`make test-update`) |
| `modem_host_test.c`, `modem_host_test.sh`, `fake_iptables.py` | Use built-in modem: the iptables rules that keep package apps and the Manager off the modem, against a fake `iptables` (`make test-modem`) |
| `setup_press_test.py`, `store_logic_test.py` | Manager button-press and Store logic (needs a JDK) |
| `health_logic_test.py` | Manager home screen health row: which state shows, from `nemesis health` and the queue (needs a JDK) |
| `check_manager_apk.py` | Built Manager APK is well formed |
| `pkg_live_snapshot.sh` | `adb.toggle` example hooks and `adbctl.sh`, in a private namespace |
| `usb_installer_test.sh` | The USB installer's control script, in a private namespace: a finished install asks init for the restart with a command that returns, then NEMESIS's own restart, then the owner; a failed step stops without the restart, keeps the stage and the Installer, leaves the reason for the Installer, and replaces nothing (no file is swapped in until every copy is whole by size and MD5, and the new binary has run); a short or changed staged file removes both, as Decline does; a unit without `md5` goes by the sizes; each run leaves how it ended for the Installer, and keeps it when the Installer will not uninstall; a run cut short does not start over by itself at the next boot; a trigger the misc service does not clear is cleared all the same, after a wait when the unit is still starting; an answer given while a run is ending is acted on; QuickBoot's setting goes back as the Installer noted it (on, without the note); copies a cut-short run left go when the Installer does, also from a read-only `/system`; the write test needs no `touch`; a stuck `am`, `pm` or misc service does not hold the run up; old pidfiles stop only NEMESIS's own processes; NEMESIS's own files in the stage's folder stay; each run logs its steps and errors |
| `troubleshooter_test.sh` | The troubleshooter stick's script, in a private namespace: a clean install, and the QuickBoot script's copy, named only once it is whole. A write that falls short is put back, and a script a run left cut short (power off) is put back from its copy before anything else. 1.17.4's `qb_runtime.bak` is never used. Runs under mksh when installed. |
| `pkg_livepatch_check.py` | LivePatch packages: every `[patch]`/`[file]` points at a shipped file, no hook writes `/system`, head-unit scripts call only commands the unit has |
| `hu_script_check.py` | Head-unit scripts outside LivePatch packages (`boot/`, `usb_bundle/`, the packages' `bin`/`scripts`/`svc`) parse under mksh and call only commands the unit has; `--built` also checks the generated USB-installer control script and OTA troubleShooter bootstrap |
| `porter_fp_test.sh` | A fingerprint pack (`porter convert`) ports exactly like its smali pack (given as the argument, e.g. projection.carplay-aa's `native/porter`), in batch and serve mode, on every build in the porter corpus (`UNIVERSAL`, skipped when it is missing; needs a JDK and `d8`) |

The emulator tests (the QEMU lab that boots a Gen5W system image and installs NEMESIS in it) are not published, because they depend on a firmware image that cannot be redistributed. `make test-emu` is kept for reference and stops unless `NEMESIS_EMU_DIR` points at such a lab. A host run does not prove a head-unit script: the unit's shell has no `printf`, `awk` or `sed`, so run changed scripts on a real unit or an emulator before relying on them.
