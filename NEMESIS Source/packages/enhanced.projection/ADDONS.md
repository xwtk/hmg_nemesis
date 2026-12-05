# EPP add-ons

An add-on is its own NEMESIS package that builds on Enhanced Phone Projection (EPP), for example
CarPlay Ultra or EV Routing. It ships and patches its own code with LivePatch, and EPP's app shows its
switch, its status and its log lines. EPP does not need to know about an add-on in advance.

EPP 4 has no patches of its own: its features are packages too (`projection.carplay-aa`,
`projection.turn-by-turn`, `projection.wifi-recovery`), and `projection.turn-by-turn` registers its switch
the way an add-on does.

## The package

- `depends=` the feature packages whose output it patches (`projection.carplay-aa@>=1.0.0`, and
  `projection.turn-by-turn@>=1.1.0` if it patches what that one patches), so it ports after them, and
  `!enhanced.projection@<=3.99`. Not EPP 4 itself: an add-on works without it, on its switch's default,
  and the EPP app is only the place to turn it off. Its postinstall makes `switches/` and `state/` (uid
  1000) itself.
- Its LivePatch steps only touch what the feature packages leave alone:
  - A dex step (`engine=dex`) on an app a feature package also patches ports on that package's output, so
    the add-on's delta must not edit a method their deltas edit. Hook from a method they leave stock.
  - An exec step on a library a feature package also patches runs on that package's output, so its tool
    must expect those bytes there.
  - Classes an add-on adds to an app must not be added there by EPP or another add-on. Where two
    add-ons patch the same app, each needs its own class names (a mod runtime included).
  - Where an add-on needs to run after a method EPP edits, it hooks the first method that runs after
    it instead (for example `Iap2Service.onBind` and `onStartCommand` after `onCreate`).
- A native patch should find its sites in the unit's own build (symbols, byte windows, checked bytes) and
  leave the library as it is where it can't, rather than ship one build's patched file.
- Its postinstall registers its switch (below). Its postuninstall removes that file. The setting
  itself is kept in `/data/nemesis/epp/settings`, so it comes back if the add-on is installed again.
- Its patched code reads its switch once, when the app it loads in starts (below), not on a timer. The
  EPP app offers to restart the head unit after a `restart` switch changes.

## Reading a switch

Read `settings` once per process, the first time the code asks, and keep the answer: a line `<key>=0`
means off; anything else, a missing line or a missing file means the switch's `default`. In smali, a
static boolean in a class the add-on adds, set in its `<clinit>` (`projection.turn-by-turn`'s
`epp/Gate.tbt()Z` is one, built from `native/gate/Gate.java`), and a call to it first in each method
the switch turns off. Each app has its own copy of the class, so name it after the add-on.

## /data/nemesis/epp

| Path | Who writes it | What it holds |
|------|---------------|---------------|
| `settings` | The EPP app (root) | `key=0|1` per line. A missing key means the switch's default. Readable by every app. |
| `switches/<key>` | EPP's and each add-on's postinstall | One file per switch (below). |
| `state/<name>` | The add-on's code in the app it loads in (uid system) | What it did, for the Status tab (below). |
| `logs/` | EPP's logger service | Recorded log segments (`seg-NNNNNN.log`, older ones gzipped). |

## The switch file

`/data/nemesis/epp/switches/<key>`, where `<key>` is the setting's name (`a-z`, `0-9`, `_`), with
`key=value` lines:

| Key | Required | Meaning |
|-----|----------|---------|
| `name` | Yes | The switch's label, in Title Case (small words lowercase): `CarPlay Ultra`. |
| `summary` | No | One sentence under it, in sentence case. |
| `default` | No | `1` or `0` (the default) while the settings file has no line for the key. |
| `package` | Yes | The add-on's package id. EPP's own switches say `enhanced.projection`. |
| `applies` | No | When a change takes effect: `now`, `connect` (the next phone connection) or `restart` (the default, the next head unit start). The app says so after a change. |
| `state` | No | The name of the add-on's file in `state/`. The Status tab shows what it says. |
| `loads-in` | No | The app the add-on loads in, for the Status tab: `DiPO`, `Iap2`. |
| `status` | No | A tool in the add-on's own folder (`/data/nemesis/apps/<id>/...`) that the Status tab runs as root. |
| `log-tags` | No | Log tags the app's EPP filter shows, comma separated: `CarPlayEV` (a `:I` level suffix is allowed and ignored). The logger records the whole log. |
| `log-match` | No | Text that marks the add-on's lines under other tags: `CarPlay Ultra`. |
| `credit` | No | An attribution the add-on's licence asks to be shown, on its own line under the summary: `Based on LIVI by Lasse Heitgres (https://github.com/f-io/LIVI)`. |

Example, from an add-on's postinstall:

```sh
print -r -- "name=CarPlay Ultra
summary=Climate controls, the vehicle panel and themes in CarPlay. Needs iOS 26 or later.
default=1
package=projection.carplay-ultra
applies=restart
state=cp-climate
loads-in=DiPO
status=/data/nemesis/apps/projection.carplay-ultra/bin/status.sh
log-match=CarPlay Ultra
credit=Based on LIVI by Lasse Heitgres (https://github.com/f-io/LIVI)" > /data/nemesis/epp/switches/carplay_ultra
chmod 644 /data/nemesis/epp/switches/carplay_ultra
```

## The state file

One line, written by the add-on when the app it loads in starts, the time last in milliseconds:

| Line | The Status tab shows |
|------|----------------------|
| `loaded <version> <ms>` | Loaded, with the version and time. A warning if the switch is now off (it goes at the next restart). |
| `failed <reason>` | Failed to load, with the reason. |
| `starting <ms>` | Loading, or stopped while loading. |
| `off <ms>` | Not loaded (the switch was off when the app started). |

The file must be readable by everyone. A native patch that follows the add-on (a gate in a library)
can read it too: on only while the line starts with `loaded`.

## The status tool

Prints one row per line, `<level> <Label>|<value>`, where level is `ok`, `warn`, `bad` or `off`:

```
ok Native Patch|In and active.
warn Hotspot Ports|Closed. They open within 10 seconds.
```

Other lines are ignored. It runs as root each time the Status tab refreshes, so it must be quick and
must not change anything.
