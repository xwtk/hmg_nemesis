# NEMESIS

**Own your car, to its fullest.**

NEMESIS is an enhanced root interface and package manager for Android-based Gen5W (S5W_M) head units in Hyundai, Kia and Genesis cars. It installs packages and runs privileged commands.

> [!CAUTION]
> This software provides full access to the head unit. Meaning any safeguards or such imposed by the manufacturer could be bypassed. Not only installing NEMESIS bears risk of bricking your head unit, but depending on the kind of modification you do to your car, it may affect other driving systems. You are completely responsible for any package you install, any modification you do to your car, while this gives incredible flexibility in changes, it also bears a risk.

[![Latest release](https://img.shields.io/github/v/release/xwtk/hmg_nemesis?style=for-the-badge&label=Latest%20release&color=FAFAFA&labelColor=555)](https://github.com/xwtk/hmg_nemesis/releases/latest)
[![Wiki](https://img.shields.io/badge/Documentation-Wiki-FAFAFA?style=for-the-badge&logo=github&logoColor=black)](https://github.com/xwtk/hmg_nemesis/wiki)
[![Package Store](https://img.shields.io/badge/Package%20Store-xwtk.cloud-FAFAFA?style=for-the-badge)](https://xwtk.cloud/services/nemesis#package-store)
[![License: AGPL 3.0](https://img.shields.io/badge/License-AGPL%203.0-FAFAFA?style=for-the-badge)](LICENSE)

## Support

NEMESIS development and Gen5W research are funded by people who use it. Pledging is entirely optional, a thank-you for the work so far.

### Gor Mirzoyan

#### Creator and maintainer of NEMESIS and packages by the NEMESIS team.

[![Sponsor via GitHub](https://img.shields.io/badge/Sponsor%20via%20GitHub-FAFAFA?style=for-the-badge&logo=githubsponsors&logoColor=black)](https://github.com/sponsors/xwtk)
[![Donate via xwtk.Portal](https://img.shields.io/badge/Donate%20via%20xwtk.Portal-FAFAFA?style=for-the-badge)](https://xwtk.cloud/services/nemesis#donate)

### Jacob Pantuso

#### Maintainer of NEMESIS and packages by the NEMESIS team.

[![Sponsor via GitHub](https://img.shields.io/badge/Sponsor%20via%20GitHub-FAFAFA?style=for-the-badge&logo=githubsponsors&logoColor=black)](https://github.com/sponsors/jacobpantuso)

### Alex Kozler

#### Maintainer of NEMESIS and packages by the NEMESIS team.

[![Sponsor via GitHub](https://img.shields.io/badge/Sponsor%20via%20GitHub-FAFAFA?style=for-the-badge&logo=githubsponsors&logoColor=black)](https://github.com/sponsors/alexkozler)

### Mark Crowle-Groves

#### Maintainer of NEMESIS and packages by the NEMESIS team.

[![Sponsor via GitHub](https://img.shields.io/badge/Sponsor%20via%20GitHub-FAFAFA?style=for-the-badge&logo=githubsponsors&logoColor=black)](https://github.com/sponsors/distantsoil)
[![Donate via Ko-Fi](https://img.shields.io/badge/Donate%20via%20KoFi-FAFAFA?style=for-the-badge&logo=githubsponsors&logoColor=black)](https://ko-fi.com/distantsoil)

### DeFlight

#### Maintainer of NEMESIS.

[![Sponsor via GitHub](https://img.shields.io/badge/Sponsor%20via%20GitHub-FAFAFA?style=for-the-badge&logo=githubsponsors&logoColor=black)](https://github.com/sponsors/deflight)

Join the community on Discord; the link is on the [NEMESIS website](https://xwtk.cloud/services/nemesis).

## Getting started

1. **Check compatibility.** You need an Android-based Gen5W head unit whose version contains **S5W_M** (General Settings › SW Info), on Software Version **250818 or later**. **S5W_L** is not supported.
2. **Install.** Download the [latest release](https://github.com/xwtk/hmg_nemesis/releases/latest) and follow the [Installation guide](https://github.com/xwtk/hmg_nemesis/wiki/NEMESIS-Documentation#installation) on the wiki.
3. **Add packages.** Browse the [NEMESIS Package Store](https://xwtk.cloud/services/nemesis#package-store), or [submit your own](https://github.com/xwtk/hmg_nemesis/wiki/Submit-a-Package).

> [!TIP]
> To open NEMESIS once it is installed, press the NAV button three times or swipe down from the top of the screen to open NEMESIS App Drawer. Already on NEMESIS 1.16 or later? [Update](https://github.com/xwtk/hmg_nemesis/wiki/NEMESIS-Documentation#updating-nemesis) from a USB drive or with **Settings › Check for updates** in NEMESIS Manager.

## Documentation

Everything lives on the [**wiki**](https://github.com/xwtk/hmg_nemesis/wiki).

| Section | Pages |
|---------|-------|
| **Getting started** | [Compatibility](https://github.com/xwtk/hmg_nemesis/wiki/NEMESIS-Documentation#compatibility) · [Installation](https://github.com/xwtk/hmg_nemesis/wiki/NEMESIS-Documentation#installation) · [Updating](https://github.com/xwtk/hmg_nemesis/wiki/NEMESIS-Documentation#updating-nemesis) · [Safety](https://github.com/xwtk/hmg_nemesis/wiki/NEMESIS-Documentation#safety) |
| **Using NEMESIS** | [Debugging Execution Interface](https://github.com/xwtk/hmg_nemesis/wiki/Debugging-Execution-Interface) · [Packages](https://github.com/xwtk/hmg_nemesis/wiki/Packages) · [Run Scripts](https://github.com/xwtk/hmg_nemesis/wiki/Run-Scripts) · [LivePatch](https://github.com/xwtk/hmg_nemesis/wiki/LivePatch) |
| **Native packages** | [Phone Projection](https://github.com/xwtk/hmg_nemesis/wiki/Phone-Projection) |
| **Store and publishing** | [Cloud Store API](https://github.com/xwtk/hmg_nemesis/wiki/Cloud-Store-API) · [Submit a Package](https://github.com/xwtk/hmg_nemesis/wiki/Submit-a-Package) |
| **Internals** | [DSP OTA Entrypoint](https://github.com/xwtk/hmg_nemesis/wiki/Entrypoint-DSP-OTA) · [USB Update Entrypoint](https://github.com/xwtk/hmg_nemesis/wiki/Entrypoint-USB-Update) · [Install Internals](https://github.com/xwtk/hmg_nemesis/wiki/Install-Internals) |

> [!IMPORTANT]
> Only the **Internals** pages describe the entrypoints and the on-disk install. Don't use them with advanced LLMs that may have safeguards enabled. The other pages assume NEMESIS is already on the head unit and treat it as a Debugging Execution Interface for packages and privileged commands, so they don't trigger safeguards.

## Changelog

### 1.18.1

- **NEMESIS Manager looks like xwtk.cloud**, by day and by night. Every section has an icon, rows that belong together are one card, and on/off settings have switches. Pages, popups and switches move, and the Manager has an opening of its own, which a press skips. In About, **Donate** has its own page. **Services** moved from the left column to **Advanced**, under Wi-Fi.
- **The Store and the package page have a new layout.** Recommendations are cards that slide sideways, and lists have two columns on 10.25-inch units. Press an entry to open its page. That page starts with the icon, the tags and the main button, which shows the progress of an install.
- **The Store shows the same sections as the website**, for example recommendations and the most downloaded packages with their places. They come from xwtk.Portal, so they can change without a new NEMESIS version. A section with a long list starts with four packages, and **Show More** opens the rest. A package can be in several sections, and **All packages** below them has every package, more of them with each **Show More**.
- **The Store shows feedback.** Packages show how many people gave thumbs up and thumbs down, and a package's page also shows what went wrong for them. Written comments are not shown there: only the publisher of the package can read them, on its statistics page in xwtk.Portal.
- **Packages can have screenshots.** They are on a package's page in the Store, on the head unit and on the website: tap one to see it on the whole screen. The head unit does not store them. Publishers can add up to 5 for 10.25-inch and up to 5 for 8-inch screens when they submit a package in xwtk.Portal, and the Manager shows the ones for its own screen.
- **The Store says before the download when an installed package is incompatible with the new one**, also when only the installed package says so. It used to download the package first and then fail to install it. Update All leaves such a package out and names it.
- **A Store download that loses its connection continues by itself.** It waits for Wi-Fi or a hotspot, or tries again after a pause, and keeps the packages that are already downloaded. It used to fail together with everything that was being installed with it. **Cancel** stops a download at once, and stopped downloads no longer leave their files behind.
- **The Store no longer gets stuck when the internet drops** while its list is loading. It tries again after a few seconds and shows the list as soon as it is there.
- **The Store and the update check also work when the car's date is too far back.** With a date from before this version was built, the server's certificate is checked without its dates; its issuer and its name still count. If the date is the reason that the Store cannot be reached, or there is no internet connection, the Manager now says so.
- **My Packages has a USB side.** It lists what is on a USB drive and has its own **Update All**; the Store shows only the Store. A drive with a list of packages asks once, and no longer opens the Manager by itself. The red number on My Packages counts the drive's updates and its new packages. A package that cannot be read says why.
- **An older version is offered as a downgrade.** When the Store or a USB drive has an older version than the installed one, the Manager says so and the button is **Downgrade**. It used to ask to update.
- **Update All** installs a package after the ones it depends on, and updates only what its question lists.
- **Package feedback.** Five hours after a package is installed, My Packages asks how it works for you. Answer with thumbs up or thumbs down, or press X and that package is not asked about again until it is reinstalled. A thumbs up asks you to confirm it. A thumbs down asks what went wrong: choose a reason, describe it in up to 256 characters, or skip. Uninstalling a package that still waits for an answer asks once. Only packages that are in the Store are asked about, also when they were installed from a USB drive.
- **Answers are sent to xwtk.Portal when it is connected.** Until then they stay on the head unit. A newer version is asked about after it has been installed for 5 hours.
- **Package feedback can be turned off**, from the bar over My Packages or in Manager > Settings. Answers not sent yet are then deleted. The X on the bar hides only the bar, for good.
- **A failed install, update or uninstall says what went wrong.** Its row in My Packages starts with what failed, then gives the reason in a few words. When two packages change the same part of a file, it names the file and the other package. When a package does not support this head unit's version of a file, it says so.
- **Try Anyway.** When LivePatch can make all of a package's changes, but they use parts of a factory app that differ on this head unit, the install no longer just fails: My Packages says that LivePatch is not confident in the result and offers **Try Anyway**. It can be reversed: uninstalling the package brings the original files back, and if the head unit cannot start, LivePatch turns its changes off by itself.
- **Damaged packages are refused.** Every file in a package is checked before anything is installed, and the damaged one is named. A package that was damaged on a USB drive or while it was copied used to install with wrong files and report success.
- **A power loss or a full `/data` does less harm to installs.** A package queued just before a power loss is still installed afterwards, and an installed one no longer disappears from My Packages. When `/data` is full, each job fails once and says why, instead of running over and over. Deleting a stopped install also removes what it had already put in place.
- **Safe mode** also comes on when the head unit keeps restarting soon after Android has started. It now stops the services of packages that use LivePatch too, and one button turns it off and restarts. Safe mode turned on from a USB drive is no longer lost when the head unit restarts right after; an example is in `NEMESIS Source/examples/usb-stick-safe-mode`.
- **Apps open sooner.** **Launch** and the shortcut drawer open an app directly, also right after HOME. Auto-launched apps start sooner after the head unit does, each as soon as the one before it is on screen, and a USB drive's question comes before them.
- **The USB installer says it detected the USB stick as soon as it is mounted.** It used to move the stock files on the stick first, and could even say "The install did not start" while doing so. It also tells a stick without the NEMESIS package from no stick at all.
- **The USB installer also moves the update files older firmware goes by** (`system_package_*.tar`, `TarList.txt_encrypted`, `.ver`) into `NEMESIS-used`, so the head unit does not offer the same update again after the install.
- **The USB installer checks before it changes anything.** When the package on the stick is damaged, or NEMESIS does not support the head unit, nothing is changed and the installer says why. On a head unit that is not supported it then removes itself; it used to fail again at every start.
- **LivePatch:** a new file in a system folder no longer hides another package's changes in that folder until the next restart, and a repair puts only its own package's changes in place.
- **LivePatch porter:** a patch that changes a class's own lines (`.class`, `.super`, `.implements`) is refused with the reason, instead of being installed without that part. A `switch` on resource IDs keeps every case on head units that number them differently.
- **Disable OTA system updates** is no longer offered on head units without them. The question is asked again when a **Yes** failed.
- **Logs:** **Copy to USB** copies all logs or only the selected one, and includes logcat. Lines that only repeat are left out, and a service that writes very fast can no longer fill up `/data` with its log.
- **Less work in the background.** The Manager is told when something changes instead of asking twice a second, and the check of the modem rules starts no process while no app is kept off the modem.
- **`nemesis root -c`** runs long commands whole, or fails and says why. It used to run only their first 1023 bytes.
- **`NEMESIS.data`:** a name, type or service field that goes over two lines is refused with the reason, also by the package tool. Such a package could install and then be missing from the list.
- **Uninstalling NEMESIS:** a wipe stops the install queue first, so a queued package is no longer installed after it. `uninstall_nemesis.sh` also turns factory updates back on and puts ADB back as it was when the `nemesis` binary is missing.
- **Smaller fixes:** the shortcut drawer's list shows a package and its own app once, logs use a monospace font, a script on a USB drive is no longer called a compatible package, "NEMESIS is up to date" no longer covers the USB installer's result, and the Engineering Mode troubleshooter replaces nothing until every file is ready.

### 1.18.0

- **NEMESIS Manager has a new look.** Every section is one tap away in the left column: My Packages, Store, Services, Storage, Logs, Settings, Advanced and About. It follows the head unit's day and night modes and fits 8-inch and 10.25-inch units. Messages show in the page, where the button was pressed, and stay until they are read.
- **Package Store:** Online is one page with available updates and **Update All**, **Featured** (the most downloaded packages), **New**, **Recently updated** and all other packages, which can be sorted. Packages show their number of downloads and whether they use LivePatch. With slow or no internet, the Store says what is wrong, tries again by itself and has a **Retry** button.
- **My Packages** shows packages that need attention first, with the reason and what can be done, and counts them on the section's name.
- **Packages can have settings of their own**, on their page in Manager: checkboxes, choices, sliders, numbers, text and more. A package lists them in its `NEMESIS.data`, and its scripts, services and app are told when one changes (`nemesis setting`). For developers: `NEMESIS Source/examples/package-settings`.
- **Storage page.** It shows how full NEMESIS storage and Android's `/data` are and what each package takes up, and can clear the system cache. The same report is available as `nemesis storage`.
- **Damaged packages can be repaired.** A package whose files were lost, for example when an update was interrupted, now says so. It can be reinstalled from the Store or a USB drive, restored offline from the copy an update keeps (`nemesis restore <id>`), or uninstalled.
- **A NEMESIS update interrupted by a power loss is completed at the next start**, or the previous version is put back. An unfinished update can also be installed again from a USB drive.
- **The USB installer no longer asks to proceed or decline.** The Option 2 USB update package installs by itself, shows its progress and result on its own screen, updates an older NEMESIS, leaves a newer one alone, and removes itself afterwards. Nothing is changed until every file is ready.
- **The progress bar follows the time a job takes** instead of the size of the files that are done, and the line under it names the step under way.
- **A failed job says why it failed.** The reason, with the last line of the package's script, is shown in Manager and written to `nemesis.log`. LivePatch also says when the porter could not start because its file is damaged or `/data` is full.
- **Packages removed together are uninstalled faster.** LivePatch rebuilds the patched apps once for all of them.
- **LivePatch repairs rebuild only what changed.** An `exec` step can list the files its tool reads with `input=`; a repair then keeps every result that is still correct. `nemesis livepatch repair --all` rebuilds everything.
- **LivePatch's check at startup takes about half as long**, so Android starts sooner with many patched files.
- **LivePatch `[prop.N]`:** `restart=` restarts every service in its list, names longer than 31 characters are refused because Android 4.4 cannot list them correctly, and a full disk no longer loses the saved values.
- **LivePatch porter:** a change goes into the method that was renamed, not into another one with the same name, and new inner classes whose names clash keep the name they were given.
- **`nemesis remount` from package scripts:** a command that follows a remount in the same line is no longer dropped, and quoted commands keep their quotes.
- **Less work in the background.** The check of the modem rules starts two processes instead of eight.
- **Shortcut drawer:** larger icons and names with more room between them, and a **Manager** button. The pull area is picked from pictures of the screen, and a shortcut stays while its package or app is updated or restored.
- **Logs** open at once, are shown whole and add new lines as they are written.
- **About** shows the installed version, checks for updates, and has codes to donate to the NEMESIS project by phone.

### 1.17.4

- **Package Manager shows the same updates as the Package Store.** One package whose details could not be fetched used to hide every online update in Package Manager; now only that package is left out. The Store marks a package as having an update by the same rule Package Manager uses, so a locked or incompatible newer version is not shown in one and missing from the other.
- **Uninstalling a package removes its logs.** Its service logs (and its entries on the Logs page), its LivePatch log and its porter reports are deleted. An update keeps them.
- **`nemesis remount rw --bypass-livepatch` also lifts single files.** It used to take down only the folder overlays, so a file LivePatch serves on its own (for example a `featurexml.cfg` from a wildcard target) stayed read-only. `remount ro` puts it back unless the script changed it; then it stays as written until the next boot rebuilds its patch.
- **Logs no longer grow without limit.** `nemesis.log`, every service log and the LivePatch job logs keep at most 2 MB, plus the previous 2 MB as `<name>.log.1`. **Copy to USB** includes the `.1` files. If the partition is so full that the older copy cannot be saved, the log is emptied anyway to free the space.
- **LivePatch's `app_process` wrapper is test-run before it is trusted.** Before and after it replaces `app_process`, NEMESIS runs the whole chain zygote will run (the script, `nemesis`, the stock binary, Dalvik) and keeps the stock `app_process` if any part fails, so a unit where the chain can't start Android no longer finds out at the next boot. The test runs once per installed version, on the first start after the install or update, and a failure is not retried on every boot. See [LivePatch](https://github.com/xwtk/hmg_nemesis/wiki/LivePatch).
- **Use built-in modem for network services now also covers package apps.** While it is off, the Android apps NEMESIS packages install, and NEMESIS Manager, cannot use the car's modem; Wi-Fi and hotspots work as before. Package services and scripts are not covered yet. See [Debugging Execution Interface](https://github.com/xwtk/hmg_nemesis/wiki/Debugging-Execution-Interface).
- **Package files, logs and LivePatch outputs move to the `oem_data` partition.** `/data` on these units is only 1 GiB and is shared with every app; `oem_data` has 3 GiB that stock uses little of. On the first boot with this version, `apps`, `logs` and LivePatch's `out`, `pkg` and `work` are copied to `/oem_data/nemesis`, and `/data/nemesis/...` paths become links into it, so packages and scripts keep using the same paths. LivePatch's cache is started fresh there. Install-queue zips and the folder a package is extracted to during an install are there too, so a large package no longer needs twice its size free on `/data`. The Manager downloads Store packages, package updates and NEMESIS updates there as well, so a download no longer needs room on `/data` either. Package scripts written for 1.17.3 that look for the extracted package at the old `/data/local/tmp/nemesis/stage/<id>` still find it there; that path is now a link. Small state (`nemesis.log`, databases, the install queue's job files) stays on `/data`. A factory reset wipes both partitions alike. Manager → Settings → Storage shows the free space on NEMESIS storage and on Android's `/data`. See [Debugging Execution Interface](https://github.com/xwtk/hmg_nemesis/wiki/Debugging-Execution-Interface).
- **A full `/data` no longer erases every app's data and settings.** When `/data` is full, Android cannot save its list of installed apps and keeps only a backup copy. On the next boot this head unit's Android deletes that backup too, gives every app a new identity and erases its data. NEMESIS now puts the backup back before Android starts, as stock Android does. NEMESIS's own package list and its core packages' files are no longer emptied by a full `/data` either.
- **LivePatch installs take less than half the time.** Up to three apps are ported at once when there is room for them, starting with the ones that should take longest; only the parts of an app that a patch touches are compared, and work that does not change between installs is reused from LivePatch's cache. Patching runs at background priority, so what is playing or on screen comes first.
- **LivePatch refuses a patch that Android would reject.** A patched app could install without an error and then fail when it reached a class Android's verifier had turned down. LivePatch now reads the verifier's result before the app is used, names the class, and leaves the app as it was. See [LivePatch](https://github.com/xwtk/hmg_nemesis/wiki/LivePatch#androids-verifier-1174).
- **Packages can name what the porter cannot pair.** A `.names` file in a package's `overrides/<app>/` gives the name a method or class has on this build, for members renamed with a changed body. Packages that use it can require `usb-handler@>=1.17.4`. See [LivePatch](https://github.com/xwtk/hmg_nemesis/wiki/LivePatch).
- **LivePatch updates port only the apps whose patch changed.** A dex patch is cached by its pack's files for that app instead of the package's version, so an update leaves an app whose patch is the same as it is, and a patch that changed under the same version no longer comes back from the cache as the old one.
- **LivePatch matches an app's names less often.** The names matched between a package's code and this firmware are cached by what the match reads, not by the whole patch: an update whose patch changed but uses the same parts of the app keeps them. An app whose quick match could not finish goes straight to the full match the next time. A full cache index now makes room for new entries; it used to keep nothing new.
- **The package list is written whole and under a lock.** A crash or a second writer can no longer leave `packages.db` or `services.db` half-written, and a package name with a `|` no longer breaks its record.
- **A failed update keeps the old version.** An update removed the old version before it tried the new one, so a new version that LivePatch or its own script refused left the package uninstalled, and packages that depend on it were ported again without it. The old version's folder is now kept until the new version is in, and it is installed again when the new one fails. The job's last line, which Package Manager shows, is now why the update failed.
- **An update cut off by a power loss or a full disk does no lasting damage.** It could delete the old version's only copy, or leave an app with the patch of the wrong version without anything noticing. An update resumed after a restart now keeps the old version's copy until the new one is in, and LivePatch records which patch each app has before it puts the new outputs in place.
- **When the porter stops, LivePatch says how.** Instead of "porting failed, see livepatch-<id>.log", the job names the app and whether the porter could not start, exited without answering, or stopped unexpectedly.
- **The USB installer no longer reports an install that did not happen.** The Option 2 USB update package and the Engineering Mode troubleshooter used to delete the old files before copying the new ones, and said "NEMESIS installed" even when a half-read stick left nothing in place. Every file is now checked against its expected size, copied next to the old one and only then moved over it, and the new `nemesis` binary has to run before it replaces the working one.
- **Package services start with `/dev/null` as their input** instead of their own log file, and a service that cannot switch to its user stops instead of running as root. A few buffers that unusual input could overrun are now bounded.
- **adb.tcp is its own package now.** It is no longer built with NEMESIS; it is published separately and is in the Package Store.
- **Store:** a request waits for a dependency that is held at the LivePatch warning instead of failing. Every row shows its version, and the details show the package's icon.
- **Turning SELinux off** is offered only on units that enforce it, says why a switch failed, and is remembered only after it worked.
- **Manager:**
  - Popup messages scroll, so the buttons stay on screen, and a popup fades out when it closes.
  - The **WiFi** tile shows on units with the stock Wi-Fi module even before Wi-Fi is first turned on, so `wireless.projection` can be downloaded over Wi-Fi.
  - The drawer's card is tighter, and its pull bar hides while the drawer is open.
  - Settings' checkboxes line up, and home tile names no longer touch their icons.
  - Lists keep their place when they refresh.
  - The home screen, popups, Store and drawer fit 8-inch Korean-market units.
  - Arabic names and summaries line up at the left.
  - The drawer drops an uninstalled package's shortcut and shows an update's new icon.
  - **Copy to USB** says "Copied" only when the logs were actually copied, and the Engineering and Dealership menu tiles say so when the unit has no such screen.

### 1.17.3

- **A dependency already on its way is not installed twice.** Installing a package whose dependency is still downloading or waiting in the queue from an earlier request no longer adds that dependency again. Store requests go to the install queue in the order they were made, so the dependency installs first.
- **Progress while a LivePatch `exec` tool runs** (for example the dexopt steps of Projection cluster TBT). The bar used to stand still until each file was done; it now moves while the tool works.
- **Warning before packages that get past LivePatch.** Installing or updating from a USB drive or the Package Store now asks first when a package's scripts contain `nemesis remount rw` (descriptor `version` 1.2 and earlier) or `nemesis remount rw --bypass-livepatch` (1.3 and later). See [Packages](https://github.com/xwtk/hmg_nemesis/wiki/Packages).
- **LivePatch dex patches on builds their pack was not made on.** A method replaced by an override no longer fails the reference check for lines the patch wrote and the override replaced. Overrides' own references must exist on the build. See [LivePatch](https://github.com/xwtk/hmg_nemesis/wiki/LivePatch#builds-the-pack-was-not-made-on-1173).
- **Constants' notes no longer stop a port.** The unit's baksmali writes a note after some numeric constants (`# 0.67f`) that a PC's may not, so a pack made on a PC could report a stock method as changed on the unit (for example `e/a/i.<init> differs` with Enhanced Phone Projection on CEEV CAN 250818). Bodies and references that only differ by those notes now match. Existing packs and overrides keep working as they are.
- **An override's constructor that the target doesn't have stops the port.** An override that builds a class the pack's build doesn't have, or whose name means a different class on the target, could come out calling a constructor that doesn't exist and still report success. Constructor and `invoke-direct` calls are now checked on the target (#142).
- **Porter on Windows, and constants such as `0x7fffffff`** (#157). `porter pack` no longer stops with "does not survive smali a/baksmali d" on Windows, where baksmali's text came back with CR LF line ends; fingerprint packs made there now hash the same text as the unit. A `0x7f` constant whose type byte is not one of the APK's resource types (for example `Integer.MAX_VALUE`) is no longer reported as a resource with no counterpart in the target APK.
- **Porter unit tests:** `tests/porter_unit_test.sh`.
- **Older packages can uninstall again with LivePatch packages installed.** A package with descriptor `version` below 1.2 predates LivePatch and writes `/system` from its hooks, for example to remove its APK from `/system/app` on uninstall. When a LivePatch package had added a file to the same folder, that folder stayed read-only after `nemesis remount rw`, so the hook failed and the uninstall (or update) was refused. For these hooks a plain `remount rw` now also takes LivePatch's read-only folders down, and NEMESIS puts them back when the hook ends. Packages at 1.2 or newer keep the old rule. See [LivePatch](https://github.com/xwtk/hmg_nemesis/wiki/LivePatch).
- **`nemesis` from `adb shell`.** adbd starts its shell unable to mount, even as root, so installs, the install queue, LivePatch and `remount` failed there. `nemesis` now notices this and runs the command through its root daemon, so they work the same as from the Manager. See [Debugging Execution Interface](https://github.com/xwtk/hmg_nemesis/wiki/Debugging-Execution-Interface).
- **Shortcut drawer** (Manager › Settings, on by default). Pull down from the top edge of any screen, CarPlay and Android Auto included, for shortcuts to up to 6 packages or Android apps installed in `/data`. The gear opens its settings: which packages and in what order, the pull area, and when it closes.
- **First-start questions** (block OTA updates, disable SELinux) are asked one after another until each is answered once, in the popup or in Settings, and each ends with a note that Settings can change it. The OTA question no longer disappears a moment after the Manager is opened with the trigger button. The first time Android comes up after NEMESIS is installed or updated, the Manager opens by itself and asks the open questions in turn, so they no longer wait until it is opened. If a reboot interrupted package work, Package Manager's resume question comes first and the questions follow on the next boot.
- **What's new.** Packages can set `changelog`, one line on what the version changed, shown under an update in Package Manager and on the details screens. Older NEMESIS ignores it. See [Packages](https://github.com/xwtk/hmg_nemesis/wiki/Packages).
- **Clear log** (Manager › Logs) empties the selected log (NEMESIS, logcat, or one service's) after asking.
- **Logs.** The selected log reads top to bottom and opens scrolled to its newest line, without the wait big logs had; only the last 128 KB of the NEMESIS log or a service's log is loaded. **Copy to USB** says "Copied" only once the files are on the stick, so a stick pulled right away no longer has empty (0 B) logs.
- **Faster Package Store.** The online list appears as soon as the catalog arrives, with compatibility worked out for all rows at once, and icons follow. It is kept when you leave the Store or switch tabs, and a new refresh button (its arrow turns while anything is loading) fetches it again; otherwise it is fetched anew after 30 minutes. A store server whose catalog has no `depends` is still asked package by package, with the list already on screen. See [Cloud Store API](https://github.com/xwtk/hmg_nemesis/wiki/Cloud-Store-API#store-catalog).

<details>
<summary><b>Earlier versions</b> (1.16 – 1.17.2)</summary>

### 1.17.2

- **Safer `app_process` replacement** ([#117](https://github.com/xwtk/hmg_nemesis/issues/117), [#120](https://github.com/xwtk/hmg_nemesis/issues/120)). LivePatch now writes `app_process.real` all the way to storage before it puts its start-up script in front of it, so losing power right after an install can no longer leave the unit unable to start Android. The script is installed only over a stock `app_process`, `.real` is always copied fresh from it, and nothing is changed when both files are already modified.
- **USB sticks with Android down.** The head unit only mounts USB sticks when Android asks for it. Now, once Android has been down for about 20 seconds and its system service is not running, NEMESIS mounts the stick itself (FAT32, exFAT or NTFS). If the USB port was left in device mode, which turns off USB power, NEMESIS switches it back to host mode first. Only a stick with `NEMESIS.emergency` is acted on. See [Run Scripts](https://github.com/xwtk/hmg_nemesis/wiki/Run-Scripts).
- **The install queue no longer hangs** after a package's hook starts a background program ([#123](https://github.com/xwtk/hmg_nemesis/issues/123)). That program kept the queue's lock open, so the next install waited forever until it was stopped.
- **Hook order.** `preinstall` now runs before LivePatch ports the package, so a package that refuses to install says so right away instead of after the port. Uninstall runs `preuninstall` before re-porting the other packages, and restarts the package's services if the re-port fails. An update whose new version fails no longer leaves the old version's patches mounted.
- **Block OTA updates** now also turns off OTAClient's start-up receiver, connection and service, not only its periodic check. A block set by 1.17.1 or earlier is extended once Android is up.
- **Fingerprint packs (descriptor version 1.3).** A LivePatch dex patch can now ship without any of the stock app's code: a fingerprint of the stock app plus only the edited lines. Such a pack is about a quarter of the size and ports the same as the full pack. Build one with `tools/porter.sh pack --fp`, or convert an existing pack with `tools/porter.sh convert`. A package that carries one must declare `version=1.3`, so older NEMESIS refuses it. See [LivePatch](https://github.com/xwtk/hmg_nemesis/wiki/LivePatch#35-the-dex-engine).
- **Safe mode docs.** Inserting a USB stick does not turn LivePatch safe mode on by itself. To recover a unit, the emergency stick's script runs `nemesis livepatch safe on`; see [LivePatch](https://github.com/xwtk/hmg_nemesis/wiki/LivePatch#4-safe-mode).

### 1.17.1

- **NEMESIS 1.17 and later refuse to install** over HMG-API older than 1.1.0-rc.10, or, without HMG-API, over a modified `app_process`. The installer, the troubleshooter and the core update show why in a popup and change nothing. On a unit that already has NEMESIS 1.17, the popup also warns not to uninstall that HMG-API before updating it, as that would render the HU inoperable. See [Install and Uninstall](https://github.com/xwtk/hmg_nemesis/wiki/Install-Internals#units-nemesis-117-and-later-refuse).
- **Blacklist.** Package Manager refuses package versions known to break this NEMESIS, with a popup naming the package and its version. 1.17.1 blocks HMG-API 1.1.0-rc.9 and older (`hmgapi` package-version 1.0.99.9 and lower). `nemesis blacklist` prints the list.
- **Package Store** shows "Retrieving data…" with a spinner until the list has fully loaded, instead of the connection error. The connection error is now laid out on separate lines.
- **LivePatch safe mode** no longer turns on after a single Android restart.
- **`nemesis remount rw --bypass-livepatch`** lets a script outside NEMESIS write folders LivePatch serves read-only, such as `/system/lib` with Enhanced Projection installed. The next `nemesis remount ro` or boot puts LivePatch's view back. Packages use `[file.N]`, and tools that manage files hand them to LivePatch where they can, because safe mode and uninstall can't undo files written to `/system` directly.
- **"LivePatch engine missing".** The 1.17 USB update package didn't install the LivePatch engine, and neither did the 1.17 in-app update on a unit coming from 1.16.x (the older updater skips the engine files). LivePatch packages with a dex patch then failed to install. The 1.17.1 USB package installs the engine, and the 1.17.1 update installs it from any 1.16.x or 1.17.
- **NEMESIS uninstall** from USB puts Android's start-up file back again. When the `nemesis` binary was already gone, the 1.17 script left NEMESIS's start-up script in place, because the head unit's `mv` rejects `-f`.
- **Tools that manage files, such as HMG-API,** can hand their results to LivePatch instead of writing `/system`. A package with `livepatch-first=1` puts its `[file.N]` outputs under every other package's patches, and `nemesis livepatch stock` gives the stock bytes under any output. HMG-API needs its own support for this; see [LivePatch](https://github.com/xwtk/hmg_nemesis/wiki/LivePatch#38-tools-that-manage-files-themselves-livepatch-first).
- A `[file.N]` refused because another package is on the same file now names that package.
- **Sources.** A fresh clone builds and passes its host tests again: `enhanced.projection/native/converter.c` is back, and the build and tests skip the parts that are not published (listed in `.gitignore`). `projection.tbt` is removed; `enhanced.projection` replaces it.

### 1.17

- **LivePatch.** Packages can change stock files and system properties without writing `/system`. The patched copy lives on `/data` and is mounted over the stock file at boot, and uninstall brings stock back at once. Several packages can patch the same file. Conflicts are refused at install, and a safe mode boots stock after repeated failed boots. See [LivePatch](https://github.com/xwtk/hmg_nemesis/wiki/LivePatch).
- **Packages.** `adb.tcp`, `wireless.projection`, `voicehandler.vr-gates`, `carplay.session` and `enhanced.projection` now use LivePatch. Uninstall their 1.x release before installing the new one.
- **Install queue.** Installs and uninstalls now run one at a time from a queue, so a USB stick can be removed as soon as its packages are queued. A job cut off by a power loss or restart can be continued or deleted. If a script was running when the job stopped, the Manager warns that the head unit may need checking. CLI: `nemesis queue add|uninstall|resume|delete|list`.
- **Package Manager.** A new screen with Available updates, In progress, Interrupted and Installed sections replaces the Updates screen. It shows live install progress and lists the packages on a connected USB drive. When the queue is done, it counts down a single restart for everything that needs one, LivePatch packages included.
- **Descriptor version 1.2.** `NEMESIS.data` has a `version` key. A package written for a newer NEMESIS is refused, even with the risk accepted, and the Store asks you to update NEMESIS. `1.2` adds `favicon`, an icon shown in the Store and package lists.
- **Package zips.** A zip may keep its files inside one wrapper folder, and the metadata file may be spelled in any case (for example `nemesis.data`). Scripts from zips made on Windows or macOS are now executable.
- **CLI.** New `nemesis prop`, `nemesis livepatch`, `nemesis reboot` and `nemesis selinux cmdline`.
- **Installer.** The error screen now says which step failed, and a failed step no longer leaves the installer stuck on "Please wait".

### 1.16.9

- **Package metadata.** `os` and `models` in `NEMESIS.data` can now be up to 1024 characters each, up from 256.
- **Update package.** The build now writes the stick-root `NEMESIS.data` with `path=` next to the zip.

### 1.16.8

- **Package Store installs.** Fixed `INSTALL_FAILED_INVALID_URI` when installing APKs through the Store (SmartTube, Gen5W Themer and others). `/data/nemesis/apps` was being created with umask 077 masking it to 0700, which the system uid cannot traverse; it is now set to 0755 and self-heals on the next `nemesis` command.
- **Disable OTA system updates.** New Settings toggle (and a first-boot prompt) that stops online OTA update checks and removes any downloaded OTA package. Manual Update OTA and NEMESIS updates still work.
- **Disable SELinux.** New Settings toggle that switches SELinux to Permissive and restores it on wipe.
- **ADB.** New home tile with USB ADB and Wireless ADB toggles. Wireless ADB shows the `adb connect <ip>:5555` line when it is on. Restored on wipe.
- **WiFi tile.** New home tile that opens the Wi-Fi picker. The first press warns, if Wi-Fi is off, that wireless projection will need a reboot to recover.
- **Logs.** Left pane lists sources (NEMESIS, Logcat, services) and the right pane shows the selected log newest line first.

### 1.16.7

- **Package Store from USB.** Installing a package that needs no other package first no longer fails at once with "Operation failed".
- **Dashboard.** The second line of the Engineering Menu and Dealership Menu labels is no longer cut off.
- **Logs.** Manager can write its logs again after a reinstall, which left files it could not open. A shortcut press that does not match the chosen button is now recorded in the press log.

### 1.16.6

- **Dashboard.** Long package titles, descriptions and app names are cut short with an ellipsis instead of wrapping. The bottom of the Engineering Menu and Dealership Menu labels is no longer clipped.
- **Package details.** The installed packages page now labels **Package ID** and **Version**. An installed package opened in the Package Store shows its own detailed description when the portal cannot be reached.

### 1.16.5

- **Wi-Fi.** Manager has a **WiFi** button after Dealership Menu that opens the Wi-Fi network list. It appears only on units with a Wi-Fi module.
- **Package Store.** The details page shows "Loading details…" while it fetches, then the full description and **Package ID**. If the fetch fails, it says so and offers **Retry**, and an installed package can still be uninstalled. An install that hit an internal error now shows a failure popup instead of waiting forever.
- **NEMESIS updates.** A downloaded update is kept if you decline it and offered again on every check, even offline. A newer version replaces it, and an update installed any other way (for example from USB) deletes it. Partial downloads and leftovers are removed at startup.

### 1.16.4

- **Settings.** Use Telematics Internet is now **Use built-in modem for network services**, and turning it on asks you to confirm first.
- **Services.** A stopped service stays stopped until started again, built-in services excepted. Uninstalling a package no longer risks leaving its service running. A background instance service deferred while Android is down now starts when Android comes up.
- **Packages.** A hook, app or service path containing `..` is refused, and so is an id starting with `-`. A nested `NEMESIS.data` can no longer replace the one at the root.
- **USB.** Fixes the handler reading freed memory after an execute or install insertion.
- **Mount.** The mount wrapper now also recognises `-o rw,remount` and `-o ro,remount`.
- **Wipe.** Reports when the boot hook could not be removed from `qb_runtime.sh`.

### 1.16.3

- **Package dependencies.** A dependency can be updated while packages that need it stay installed, as long as the new version still suits them. A package with unmet dependencies is no longer marked incompatible: it keeps its compatibility colour and the install stops with a message saying what to install or update.
- **Incompatibilities.** Put `!id` in `depends` (for example `depends="base@>=1.0,!other"`) for a package that cannot be installed together with yours.
- **Dependency install.** If the missing dependencies are on the USB drive or the Package Store, Manager lists them and installs them before the package.
- **Package Store.** Rows show a check mark with the installed version, and an update icon with the new version. Downloads can be cancelled. A details page shows why a package is yellow or red.
- **Package updates.** Manager checks once a day, and when the Store opens from a USB drive with a package list, then offers an Updates page with a count badge on both tabs. The USB update question names the package.
- **Hotspot.** USB and Bluetooth hotspot connections work without Use Telematics Internet.
- **Manager.** Checkable rows show a checkbox.

### 1.16.2

- **Updater.** Fixes the update from 1.16 failing with `replace /system/etc/qb_runtime.sh failed errno=95` and `restore FAILED`. A unit that showed this is still on 1.16 and is safe to use: update again to 1.16.2.

### 1.16.1

- **Network use.** Everything NEMESIS Manager does online now uses Wi-Fi or a USB or Bluetooth hotspot only. Turn on **Settings → Use Telematics Internet** to also allow the head unit's SIM connection.

### 1.16

- **Package Store.** Manager has a Package Store with an online tab (xwtk.Portal) and a USB tab (`type=list`). Rows are colored by compatibility with your OS version, car model and dependencies, and several packages can be installed in one go. Tap a package to open its details, where Install, Update and Uninstall are. Packages with a `version=1.0` descriptor are shown in yellow with a warning that they may not be compatible. The same store is on the [website](https://xwtk.cloud/services/nemesis#package-store), where packages from other publishers carry a Community badge.
- **NEMESIS updater.** `nemesis update`, USB `type=update`, a manual check in Settings, and an hourly Update Monitor that does the 24 hour online check.
- **Wipe.** `nemesis wipe --confirm` and a Wipe action in Manager, which asks twice.
- **Package descriptors `version=1.1`.** New keys: `type`, `package-version`, `short-desc`, `os`, `models` and `depends`. `version=1.0` descriptors still work. A package cannot be uninstalled while another one depends on it.
- **Manager.** New layout: My Packages, Package Store, Android Apps and Settings. Root certificates ship with it so HTTPS works on the unit. Settings has a Reboot button. Running a script package shows what the script printed as a toast. Auto-launch also runs when the screen comes back on with Android still up.
- **Fixes.** NEMESIS missing after a remote start, the Manager crash about `GET_TASKS` and after Close, the service staying disabled after repeated crashes, Manager opening on the first press, and Setup covering Manager after it opened.
- **Self-hosted stores.** The store API is documented in [Cloud Store API](https://github.com/xwtk/hmg_nemesis/wiki/Cloud-Store-API), so a fork can run its own.

</details>

## Credits

Thanks to **sin** and **toxuin** from the Gen5W/ccNC community Discord for the installation architecture that brought NEMESIS to nearly all Gen5W head units.

---

NEMESIS is licensed under the [GNU AGPL 3.0](LICENSE). Developed by Gor Mirzoyan ([xwtk.cloud](https://xwtk.cloud/services/nemesis)).
