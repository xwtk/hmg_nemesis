# LivePatch

LivePatch is how the NEMESIS Debugging Execution Interface changes files and properties that ship with the head unit. Nothing under `/system` is rewritten. The patched copy lives on `/data` and is mounted over the stock file. Uninstalling a package unmounts it, and the stock file is in view again.

LivePatch is part of NEMESIS 1.17 and later. The packages `adb.tcp`, `wireless.projection`, `voicehandler.vr-gates`, `carplay.session`, `projection.carplay-aa`, `projection.turn-by-turn` and `projection.wifi-recovery` use it.

---

## 1. Features

| Feature | What it means |
|---------|---------------|
| No `/system` writes | Stock files stay byte for byte as shipped. The patched copy is bind-mounted over the stock path. A new file (one the firmware does not have) is shown through a stock-directory overlay, and the directory itself is not changed. |
| Clean rollback | Uninstall unmounts the copy at the next reboot. No backup or restore script is involved. |
| Properties without `build.prop` | `[prop.N]` sections set system properties at every boot, before zygote starts. `build.prop` is not edited. The stock value comes back when the package is gone. |
| Boot safety net | The patches are applied by a small wrapper around zygote (`/system/bin/app_process`). If Android fails to come up several times in a row, the next boot runs stock. See [4. Safe mode](#4-safe-mode). |
| Integrity checks | At boot, each target is checked against the stock file it was built from and against the expected output. If the firmware changed the stock file, or the output on `/data` is damaged, that target stays stock and a repair job is queued. |
| Verified code | After a dex patch, every class of the app is checked with Android's own verifier. If the patch would leave the app with a class Android rejects, the install is refused and the app stays as it was (1.17.4). |
| Chains | Several packages may patch the same file. Each one is applied on top of the one installed before it. Real conflicts are refused at install with a clear reason. |
| Re-port on uninstall | Removing a package from the middle of a chain rebuilds the rest of the chain on stock. The old output stays mounted until the new one is ready. |
| One reboot for the queue | When the install queue finishes, the Manager counts down a single reboot for every package that changed a file. `[prop.N]` changes apply at once. |
| Cache | Results are cached on `/data` (100 MB ceiling), so installing the same package again, or the same patch on the same build, is fast. A dex patch is cached by its pack's files for that app, not by the package's version: an update that leaves an app's patch as it was does not port or restart that app, and a patch that changed is ported again even under the same version. The names matched for a firmware are cached by what the match reads, not by the whole patch, so a patch that changed but uses the same parts of the app skips the matching. The cache is never written when `/data` is low on space. |
| Interrupted jobs | A job cut off by a power loss shows up again in the queue. You can resume it, which skips targets that are already done, or delete it. |

---

## 2. Usage

### 2.1 Install and uninstall

LivePatch packages install and uninstall like any other package, through the Store, the Manager, a USB stick, or `nemesis queue`. See [05 - Packages](05-Packages.md#53-install-on-the-unit). The LivePatch work runs inside the queue job, and the job row shows what it is doing:

| Status | Meaning |
|--------|---------|
| `<app>: reading stock` / `stock cached` | Reading the stock app, or found it in the cache |
| `<app>: matching names` / `names cached` / `same build` | Matching the package's code to this firmware's build |
| `<app>: porting` / `checking` / `building` / `optimizing` | Applying a dex patch, then producing the odex |
| `<app>: from cache` | The same result was built before |
| `<lib>: patching` | An `exec` tool is running on that file |
| `Adding <file>` | A `[file.N]` replacement or new file |
| `Re-porting <app>` | Uninstall is rebuilding the rest of a chain |

When the queue is empty, the Manager counts down a reboot: **Restart Now**, or **Later** to apply the change at the next boot. Until then the stock file stays in view.

### 2.2 Install errors

| Error | Cause |
|-------|-------|
| `Conflicts with <pkg>: <class>.<method>` | Both packages change the same method. With more than one package below, it names the one whose pack edits that method, or all of them (`a package below it (A or B)`) when that can't be told |
| `Conflicts with <pkg>: key=value` | Both packages set the same property to different values |
| `Name clash with <pkg>: <name>` | Both packages add a class or member with the same name, and it cannot be renamed |
| `<app>: no override for <method>` | The package's code does not fit this firmware's build of the app |
| `<app>: Android's verifier rejects <class>` | The patched app has a class Android would refuse to run, so the app would fail once it used it. The package does not fit this firmware, or its code has a mistake. See [Android's verifier](#androids-verifier-1174) |
| `<file>: patching failed: <reason>` | An `exec` tool failed. The reason is the last line it printed |
| `Not enough space for LivePatch outputs` | Checked before any work starts, on the partition the outputs live on (`oem_data` since 1.17.4) |
| `[patch.N]: <target> matches no file` | A required target is missing on this firmware |
| `<file>: <pkg> already replaces it` | Another package already has a `[file.N]` on the same target |
| `<file>: a replacement file must come first in the chain (<pkg> changes it)` | A `[file.N]` would go on top of another package's `[patch.N]` |
| `livepatch-first takes only [file.N] and [prop.N], not [patch.N]` | A `livepatch-first` package has a `[patch.N]` (see 3.8) |

The full tool and porter output is in `livepatch-<id>.log` in the NEMESIS log folder. While a target ports, its part is in `livepatch-<id>.t<n>.log` beside it.

When a dex port fails because the package does not fit this firmware's build, the porter also leaves override templates in `logs/overrides/<id>/<app>/`, and the install error names that folder. See 3.5, *Builds the pack was not made on*.

### 2.3 CLI

```sh
nemesis livepatch status          # wrapper=N safe=N, then one line per target: mounted, farmed or unmounted
nemesis livepatch safe on|off     # force stock at the next boot, or leave safe mode
nemesis livepatch repair <id>     # rebuild a package's outputs
nemesis livepatch discard <id>    # drop a package's outputs and show stock
nemesis livepatch stock <target> <dest>   # copy the stock file under any output; exit 2 if stock has none
nemesis livepatch selftest
nemesis prop get <key>
nemesis prop set <key> <value>
nemesis prop del <key>
```

---

## 3. Writing a LivePatch package

A LivePatch package is a normal package (see [05 - Packages](05-Packages.md)) whose `NEMESIS.data` has one or more of the sections below. They can be mixed with `[app.N]`, `[service.N]` and hooks. Hooks no longer need to copy or restore live files.

`N` runs from 1 to 99. Steps run in section order.

### 3.1 `[patch.N]` — change an existing file

| Key | Required | Meaning |
|-----|----------|---------|
| `target` | yes | A `/system/...` path. One path component may contain `*` (for example `/system/onebin/*/featurexml.cfg`), and each match becomes its own target. |
| `engine` | yes | `exec` or `dex` |
| `tool` | `exec` | Path of the tool inside the package |
| `args` | no | `exec`: extra arguments put before the input and output paths |
| `pack` | `dex` | Directory of the dex pack inside the package |
| `app` | `dex` | App name in the pack, for example `Iap2ServerApp`. Letters, digits, `.`, `_`, `-`. |
| `stop` | no | Comma list of processes to stop when the patch is applied while Android runs, for example `com.tcc.iap2server`. Only `nemesis livepatch repair` does that: an install or uninstall with Android up asks for a reboot instead, and with Android down nothing needs stopping. |
| `restart` | no | Comma list of init services to restart when the patch is applied while Android runs (`nemesis livepatch repair`, as for `stop`) |
| `optional` | no | `1`: skip the section when the target does not exist on this firmware, instead of refusing the install |

### 3.2 `[file.N]` — replace a file or add a new one

| Key | Required | Meaning |
|-----|----------|---------|
| `target` | yes | A `/system/...` path. If it does not exist, the file is added. |
| `source` | yes | The file inside the package |
| `optional` | no | `1`: skip the section when the target cannot be handled on this firmware |

A replacement must be the first step on its target. A `[patch.N]` from another package may still be applied on top of it.

### 3.3 `[prop.N]` — set a system property

| Key | Required | Meaning |
|-----|----------|---------|
| `key` | yes | Property name, under 96 bytes |
| `value` | yes | Value, at most 91 bytes |
| `restart` | no | Comma list of init services that read the property, restarted when it is set or removed |

### 3.4 The `exec` engine

LivePatch runs the tool as:

```sh
<tool> <args> <in> <out>
```

- `<in>` is the file to patch: stock, or the output of the package below in the chain. Do not change it.
- Write the result to `<out>` and nothing else.
- Exit `0` when `<out>` is written. Exit `10` when `<in>` is already patched, and the file passes through. Any other exit fails the install.
- The last line the tool prints is shown as the reason.
- The tool runs as root from the package's own folder, so `args` paths such as `files/x.apk` are relative to the package root.
- The output must depend only on `<in>` and `<args>`. LivePatch rebuilds the same file again on uninstall re-ports and repairs, and caches it by content: `<in>`, the tool, the package's version, `<args>` and each package file `<args>` names.
- It runs on the head unit: an ARM binary, or a `#!/system/bin/sh` script. That shell is mksh with toolbox. There is no `printf`, `awk`, `sed`, `head`, `tail`, `cut`, `tr`, `find`, `basename` or `busybox`. Use `print -r --`, `read`, `case`, `grep`, `cmp`, `md5`, `cp` and `dd`.

A tool that only accepts the stock file it was built for:

```sh
#!/system/bin/sh
# lp-pin <stock md5> <payload> <in> <out>
want="$1"; src="$2"; in="$3"; out="$4"
set -- $(md5 "$in" 2>/dev/null)
[ "$1" = "$want" ] || { echo "lp-pin: $in is ${1:-unreadable}, this package needs $want"; exit 1; }
[ -s "$src" ] || { echo "lp-pin: missing $src"; exit 1; }
rm -f "$out"
cp "$src" "$out" || exit 1
[ -s "$out" ]
```

### 3.5 The `dex` engine

A dex patch is ported onto the app as it is on that unit, so one package can work across firmware builds. Two packages may change different methods of the same app. The pack holds smali, not a finished odex:

```text
<pack>/
  ref/<app>.zip            the stock smali the patch was written against
  ref/<app>.res            resource ids of that stock apk, one "type/name 0x7f..." per line
  patched/<app>/...smali   only the classes the patch changes or adds
  overrides/<app>/*.smali  per-method bodies for builds the automatic match cannot handle
  overrides/<app>/*.names  name hints for members the automatic match cannot pair (see "Builds the pack was not made on")
```

The pack is built on a computer with `porter pack`. Porter is the same dex engine NEMESIS runs on the unit, and its source is in `NEMESIS Source/porter/`. It needs a JDK, `d8`, and the Debian `smali`, `baksmali`, `antlr3` and `stringtemplate` jars in `/usr/share/java` (set `JAVA_LIBS` to use another folder). Build it once from `NEMESIS Source/`, then run it through `tools/porter.sh`:

```sh
make porter
tools/porter.sh pack <src> <out pack dir> <apk dir> <app>...
```

| Input | Meaning |
|-------|---------|
| `<src>/ref/stock/<app>_smali` | Stock app, baksmali'd at API 17. It must round-trip through smali and baksmali unchanged. |
| `<src>/ref/patched/<app>_smali` | The same tree with your changes. Every stock class must still be there. |
| `<src>/overrides/<app>/` | Optional hand-written method bodies |
| `<apk dir>/<app>.apk` | The stock apk, read for resource ids |

The packer keeps only the changed classes. On the unit, LivePatch matches the package's names to the build it finds, rewrites resource ids, and builds the odex with `dexopt`.

#### Fingerprint packs (metadata 1.3)

A smali pack ships the whole stock app in `ref/<app>.zip`. A fingerprint pack ships none of the stock code. It is about a quarter of the size, and it ports exactly like the smali pack it was made from:

```text
<pack>/
  fp/<app>.zip             each stock class as a fingerprint: class and member names, a hash of each body, the names each body uses
  fp/<app>.ids             one hash per stock class, to recognise the build the patch was written against
  delta/<app>.delta        the edits: for each changed method the changed lines with hashes of the stock lines around them, plus added methods, fields and classes in full
  ref/<app>.res            as above
  overrides/<app>/*.smali  as above
```

Build one from the same inputs with `--fp`, or convert a smali pack you already have:

```sh
tools/porter.sh pack --fp <src> <out pack dir> <apk dir> <app>...
tools/porter.sh convert <smali pack dir> <out pack dir> <app>...
```

A package that carries a fingerprint pack must declare `version=1.3`. NEMESIS older than 1.3 refuses the package rather than failing during the port, and `make_nemesis_package.py` will not build it with a lower version. Both kinds of pack can be used on the same unit, and a package may mix them, one kind per app.

The edited methods are still shipped as smali, so anything the patch itself adds or changes can be read from the pack. A method only gets the edit when its body in that build has the same shape as stock, which is the same rule smali packs use. Other bodies need an override, as before.

#### Builds the pack was not made on (1.17.3)

A pack is written against one build. On another build, the port can stop for these reasons, and the report says what to fix:

| Report line | Meaning | What to add |
|-------------|---------|-------------|
| `<method>: target body differs from stock (no override <hash>.smali)` | The method the patch edits has another body on this build. | `<hash>.smali`: the whole method as the patch should leave it on this build, written in the pack's names. |
| `<member> differs` | A member the patch's own lines reference has another body on this build. | Read the member on this build. If it means the same for the patch: an override of the method that references it, or, when the reference is in code the package adds (a new class, method or field), `<key>.ref`. The porter writes whichever fits as a template. |
| `<member> missing (an override references it)` | An override refers to a member this build does not have. | Fix the override. |
| `<method>: method missing in target` | The porter could not find the method on this build. Usually it was renamed and its body changed too, so neither the name nor the body matches. | A line in a `.names` file (below) that names it on this build. Install again: the report then names what else is needed, such as an override. |

Name hints (1.17.4): any file ending in `.names` in the package's `overrides/<app>/`, one pair per line, separated by tabs, in the pack's names on the left:

```text
M	Lcom/example/HfDeviceBTCMService;->ar(Ljava/lang/String;)Z	ap
C	Lcom/example/Iap2Service$1;	Lcom/example/b;
```

`M` names a method or field on this build (the new name only; its signature follows from the classes), and `C` names a class. Other lines are ignored. `overrides/<app>/` goes to every build, so a hint is used only where the porter left a gap. It is skipped when the porter already paired that member or class, when this build still has the member under its own name and signature, or when the named target does not exist or is already taken. The log lists each hint that was not used, with the reason, so one file can hold hints for several builds. A hint cannot change a signature: a method whose parameter types changed still needs another fix.

From 1.17.3:

- A method that is overridden is no longer checked against the references of the patch's own lines for it, since those lines are not used. The override's references are checked instead, for existence only: it was written for that build.
- Constants' notes no longer make a body or a reference differ. The unit's baksmali writes a note after some numeric constants (`const v0, 0x3f2b851f    # 0.67f`) where a PC's may not, because the two use different number formatting. A body that only matches without those notes is treated as matching, and an override is found by either hash. Packs keep the hashes they were built with, so nothing has to be rebuilt.
- An override is used for any body it was made for, including one shaped like stock. Before this change, an override for a method whose body matched stock was never read, so the fix in the table above did not work for the method most often involved.
- `<key>.ref` is back. It says that a member the patch references, as one build has it, means the same as the pack's. `key` is the SHA-1 of that member's shape on that build without constants' notes, first 16 hex digits. Only the file's name counts. It covers one body of that member, so it does not carry over to a build where the member changed again. Keys are the same as in #134, so `.ref` files written then still work.
- Each failed port leaves templates in `logs/overrides/<id>/<app>/`:
  - `<hash>.smali` for a body that differs. This is the build's body as it is, with the lines the package adds listed in comments. It starts with `#!edit-me`, and an override with that line is skipped until someone makes the change and deletes the line.
  - `<hash>.smali` for a member that differs, referenced from a method the patch changes. This is that method as the port merged it, with the member's text on this build in comments. Use it once the member has been read and found to mean the same.
  - `<key>.ref` for a member that differs, referenced from code the package adds. Its comments hold the member's text on this build.
- A unit can carry its own overrides and `.ref` files, without repacking the package, in `/data/nemesis/overrides/<id>/<app>/`. They win over the pack's, and they are part of the key LivePatch caches outputs under, so an output built without them is not reused. `<id>` is the package whose step they fix, here and in the templates' folder: they are used whenever that step is ported, also when another package's install, update or uninstall ports it again. Older templates named the folder of the job that ported the step: a file saved that way for another package's step is not used, so move it. Copy a template there, edit it if it says so, then install the package again. For a package that is already installed, run `nemesis livepatch repair <id>`; an app an uninstall left stock (`stays stock`) is not rebuilt by a repair, so install the package again. A fix that holds for a firmware belongs in the package's `overrides/<app>/` too, so other units get it.
- An override's constructor calls and `invoke-direct` calls must exist even when the pack's build does not have that member. This covers a class only the target build has, or a name that means a different class there. The override is written in the pack's names, so a name the pack's build also uses is translated to its class on the target. A call that ends up on a member the target class does not declare stops the port with `missing (an override references it)`, instead of building an app that fails when that line runs. An override cannot yet name a class that only the target build has when the pack's build uses that name for another class (#142).

#### Android's verifier (1.17.4)

`dexopt` succeeds even when Android's verifier turns a class down. The app then installs and starts, and fails when it first uses that class. LivePatch therefore reads the verifier's result from the finished odex and stops the job with `Android's verifier rejects <class>` when it turned down a class the package adds, or one it accepts in the stock app. Every such class is listed in `livepatch-<id>.log`. Nothing is mounted, and what was installed before stays.

- Classes that use a shared library (`<uses-library>` in the app's manifest) are judged with all of those libraries loaded together, as they will be in the app. If a library cannot be loaded for that, what is still turned down is only written to the log.
- Calling a method, or reading a field, that the firmware does not have is enough for the verifier, even behind a `try`/`catch`. Use reflection for something only some builds have.
- An uninstall that rebuilds the rest of a chain only logs what it finds, so the other packages stay as they were.
- Files an `exec` tool writes are not checked.

### 3.6 Example

```ini
[nemesis]
version=1.2
id=example.patch
name=Example patch
type=application
package-version=1.0.0
short-desc="Shows each LivePatch section."

[patch.1]
target=/system/app/Iap2ServerApp.odex
engine=dex
pack=files/porter
app=Iap2ServerApp
stop=com.tcc.iap2server

[patch.2]
target=/system/lib/libexample.so
engine=exec
tool=bin/lp-edit
args=files/edit.txt
optional=1

[file.1]
target=/system/etc/permissions/example_hide.xml
source=files/empty_permissions.xml
optional=1

[prop.1]
key=ro.adb.secure
value=0
restart=adbd
```

Build and install it the same way as any other package (see [05 - Packages](05-Packages.md#52-zip)).

### 3.7 Rules

- Targets must be under `/system/`. Paths with `..` are refused.
- Do not also write the target from a hook. LivePatch owns what is mounted there.
- A folder where a package adds a new file is served through a read-only overlay. Hooks cannot write into it, and neither can a plain `nemesis remount rw`. Put files there with `[file.N]`; a tool that manages files itself uses 3.8. A script outside NEMESIS that must write the real folder runs `nemesis remount rw --bypass-livepatch`, which takes the overlays and LivePatch's single-file mounts down until the next `nemesis remount ro` or boot. A file the script changed is not covered again at `remount ro`: it stays as the script left it until the next boot rebuilds its patch. Prefer LivePatch (`[file.N]`, or 3.8 for a tool) over `--bypass-livepatch` whenever it can do the job: LivePatch doesn't know about a file written to `/system` directly, so safe mode can't boot stock past it, uninstall can't restore it, and no conflict with another package is caught.
- Packages with descriptor `version` below `1.2` (or none) were written before LivePatch and write `/system` from their hooks. For their hooks a plain `nemesis remount rw` (or `nemesis root -c "mount -o remount,rw /system"`) also takes the overlays down, as `--bypass-livepatch` does, and NEMESIS rebuilds them from the real folders when the hook ends. Packages at `1.2` or newer keep the rule above.
- A new class or member that collides with one from a package below it is renamed `<name>$nms<pos>`, and renamed back when that package is uninstalled. Do not depend on reflection by the name you added.
- Test the package on the unit with another package that patches the same target, installed in both orders. Each uninstall must leave the other package working.

### 3.8 Tools that manage files themselves (`livepatch-first`)

A mod manager such as HMG-API builds whole files from its own mods and hands the results to LivePatch instead of writing `/system`. Its package sets this in `[nemesis]`:

```ini
[nemesis]
livepatch-first=1
```

- Its `[file.N]` outputs go under every other package's steps on the same target, whatever the install order. An update re-ports the chains above it.
- It may hold only `[file.N]` and `[prop.N]`. A `[patch.N]` is refused.
- Another package's `[file.N]` on the same target is still refused (`already replaces it`).
- `nemesis livepatch stock <target> <dest>` gives the tool the stock bytes to build from, even while outputs are mounted over them.
- A tool running inside a NEMESIS job (a package hook) must hand its package over with `nemesis queue add --move <zip>`, not `nemesis install`. A second install waits for the running job's lock and never gets it.
- Changes apply at the next NEMESIS restart. The Manager counts it down when the queue is empty.

---

## 4. Safe mode

The next boot runs fully stock (nothing mounted, no props set) when any of these is true:

- `nemesis livepatch safe on` was run.
- Android failed to finish booting more than twice in a row, or zygote restarted more than three times in one boot.
Inserting a USB stick does not turn safe mode on by itself. To recover a unit whose Android does not come up, put a script on an emergency stick (one with `NEMESIS.emergency` at its root, see 06-Run-Scripts.md) that runs:

```sh
/system/xbin/nemesis livepatch safe on
```

The flag is read at every zygote start, so if Android is restarting in a loop, the next start is already stock without a reboot. Otherwise the next boot is stock.

The installed packages stay installed. Fix or uninstall the package at fault, then run `nemesis livepatch safe off`.

Safe mode works through the wrapper, so it can't help if the wrapper's copy of the stock binary, `/system/bin/app_process.real`, is lost. From 1.17.2, NEMESIS writes that copy to storage before the wrapper replaces `app_process`, so a reset or power loss right after the first install can't leave it empty. Whenever the watchdog finds a stock `app_process`, it copies `.real` fresh from it and never reuses an old one. If `app_process` is another tool's binary and a `.real` is already there, the wrapper is not installed. Replacing `app_process` there would delete that tool, and from 1.17.4 this holds even when `.real` is stock. The stock check is the same one the installer uses.

From 1.17.4, the wrapper is test-run before it is trusted. Each time NEMESIS writes it (first install, or an update that changes its text), it runs the new script, before and again after it replaces `app_process`, the way zygote will: the script calls `nemesis boot-apply --test` (which only answers), then starts `.real`, which starts Dalvik and runs `am` with no arguments. The run must print both NEMESIS's answer and `am`'s usage within 120 seconds. If the run fails before the swap, `app_process` is left as it was. If it fails after, `.real` is moved back over `app_process`. Either way the log says `livepatch: wrapper not installed, its test failed: ...` or `livepatch: wrapper test failed in place: ...` with the reason, and Android starts without LivePatch rather than not at all.

This happens once per NEMESIS version, on the watchdog's first start after an install or update (the reboot that ends the install). The version it ran for is kept in `/data/nemesis/livepatch/wrapper-version`. A failed test is not retried on later boots, so a broken unit doesn't pay for it on every start. The next update tries again, or run `nemesis livepatch wrapper` to try by hand. The same applies if another tool replaces `app_process` later: NEMESIS doesn't put its wrapper back until the next update or a manual `nemesis livepatch wrapper`.
