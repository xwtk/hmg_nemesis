# NEMESIS Manager: how the screens are built

Plain Java 7 for Android 4.4 (API 19), no libraries. Everything below is in `src/com/nemesis/manager/`.

## Where things are

| You want to change | Look at |
| --- | --- |
| A section's page | `MainActivity` (My Packages), `StoreActivity`, `StorageActivity`, `LogActivity`, `SettingsActivity`, `ToolsActivity` |
| A package's page | `PackageActivity` |
| A package's own settings (`examples/package-settings`) | `PkgSettings` (their rows), `SettingPane` (what a row opens in the right column, its name in the title bar: a list, a field, more settings) |
| A page under Settings | `DrawerActivity`, `AppsActivity`, `ChoiceActivity` (pick one of several) |
| Services, a page under Advanced | `ServiceActivity`; My Packages opens it too, from the row about stopped services |
| A package's screenshots | `Row.SHOTS`, `layout/row_shots.xml`; on the whole screen `ShotActivity`, `layout/shots.xml`. They come from the portal with the package's details, for this unit's screen. Only a page opened from the Store has them (`ShotRule`) |
| About | `AboutActivity`, `layout/about_body.xml`; its large number `Version`; the five lines behind it `Lines`. Donate: `DonateActivity`, `layout/donate_body.xml`; its QR codes `qr_github.png` and `qr_portal.png`, in `res/drawable-nodpi` (8-inch) and `res/drawable-w1000dp-nodpi` |
| What moves | `Move` (one movement), `Curve` (how it goes over its time), `Stage` (one page in the place of another), `Opening` (as the Manager opens), `Disc` (the logo and the light round it), `Beam` (where that light and the lines' are) |
| What all pages share: title bar, left column (it scrolls when the sections do not fit), badges, bars, looking again | `Page`, `layout/page.xml` |
| The bars over a page: safe mode, feedback, messages | `Bar`, `layout/bar.xml`. `new Bar(kind, text)`, with `word`, `tap`, `button` and `close` as needed; a page adds its own in `bars(List)`. A kind is its colours and sign: `INFO`, `WARN`, in `Bar.Kind`, with the colours `info`, `warn` and their `_ground`. `Row.banner` is the same as a row of a list, with a summary |
| A question, note or progress popup | `DialogActivity`, `layout/dialog_alert.xml` |
| How a row looks | `Rows`, `layout/row*.xml`; the bar of a slider is `Slider`, a color `Swatch` |
| The Store's sections | `StoreActivity.online`; which there are, their names and looks come from the portal (`/store/sections`, `Portal.sections`). One shown as rows starts with a few (`StoreList.first`), and Show More adds the rest. Below them all packages, `STEP` more with each Show More |
| The cards of a section | `Carousel`, `layout/row_pick.xml`, `layout/pick.xml`; their NEMESIS and LivePatch tags `Look.pill`, style `Tag` |
| The cards on the Storage page | `layout/row_space.xml`, `layout/space.xml`; the frame of the one picked `Look.Bevel.chosen`, as for the pull areas |
| The lines of a log, and the handle that pulls a long one along | `LogLines`, `Handle`, `layout/log_*.xml` |
| Reading a log, and what is added to it while its page shows | `LogFeed` |
| Buttons, plates and the glow of the selected section | `Btn`, `Look` |
| A line icon | `Glyph` |
| Colours, sizes, texts | `res/values/` (night), `res/values-notnight/` (day), `res/values-w1000dp/` (wide screens). A colour that is the same by day and night is in `colors_fixed.xml`. Only `Ui.fallbackDialog`, the popup for when the resources fail, has colours of its own |
| How buttons, tags and the two common kinds of text look | `res/values/styles.xml` |
| The shortcut drawer | `DrawerService` (its own process), `DrawerStrip` (the edge), `DrawerShade` (the panel), `DrawerConfig` |
| The USB package's Installer, one page before NEMESIS is there | `USB package path/installer/` (root of the repository): an app of its own, with copies of the colours, shapes and popup it uses |

What the pages show comes from classes without a screen:

| Class | What it knows |
| --- | --- |
| `Cli` | Runs `nemesis <args>` |
| `Installed` | The installed packages (`pkg-list`), and which of them are damaged |
| `Catalog`, `Portal`, `StoreList` | What can be installed, from the Store and from a USB drive; the requests; the rows and their order |
| `PkgSetting`, `PkgSettings` | A package's settings (`nemesis setting list`), one copy for all that shows them; changes go out one after another |
| `Watch` | When something may have changed: NEMESIS's files, the USB drives, the connection. It has what is on screen look again |
| `Stick` | What a USB drive holds, one copy for all pages: read again when another one may be in |
| `PkgUpdates`, `UpdateRule` | Which updates the Store has |
| `InstallPlan`, `DepPlan` | What an install or update brings along, and what forbids it |
| `Downloads`, `Queue`, `Jobs` | Downloads, the native install queue, and both as rows |
| `DownloadRule` | What is kept of a download that was cut off, for how long, and when it is tried again |
| `Icons`, `StoreIcons` | Package icons: the pictures in memory, the files from the Store |
| `Shots`, `ShotRule` | Screenshots from the Store: only in memory, never a file, and gone when the package's page closes; when a page has them |
| `Space` | What each package takes up on `/data` and on NEMESIS's storage (`nemesis storage`, native `space.c`) |
| `Health` | Safe mode, for the bar, and stopped services |
| `Feedback`, `FeedbackRule` | Package feedback: who may be asked (in the Store and not newer than its version, also when installed from a USB drive; installed over 5 hours, not reviewed for that version, not dismissed with the X until it is uninstalled; they are listed in My Packages under a bar that can be closed for good), the local queue, and the upload to xwtk.Portal |
| `UpdateService` | NEMESIS's own update: the check and the download |

## How a page works

1. `open(...)` in `onCreate` puts the title bar, the left column and the page's layout on screen.
2. `poll()` runs while the page shows, each time `Watch` says that something may have changed: at most twice a
   second, and every 5 s in any case. It reads all that the page shows anew, and only local files; what takes longer
   it starts in the background. What changes otherwise has to ask for it: `Watch.tell()` after a change,
   `Watch.again(ms)` for what goes by the clock.
3. `show()` makes the whole list again as `Row`s and hands it to `rows.show(...)`. Nothing is drawn unless a
   row looks different, so call it whenever something may have changed.
4. Slow work goes through `background(...)`. Its answer comes back with `post(gen, ...)`, which drops it when
   the page has asked again since or is gone. `cli(key, fail, after, args...)` does this for one command; when it
   fails, the row with that key says `fail` and why.
5. Close, and back from a section, put My Packages behind everything else and end the other pages (`quit`). Opened
   again it only has to be drawn, and starts from the top (`MainActivity.anew`): what it must not remember is reset
   there, and what it keeps in `onSaveInstanceState` by an `onRestoreInstanceState` with nothing in it.
6. While My Packages comes on screen with a list to show, `background(...)` waits until it is drawn (`hold`): each
   `nemesis` that runs meanwhile keeps the first picture back.

## Telling the user something

No toasts while a page is on screen: they cover it, go away unread and do not say which row they are about. What
happened shows where it was pressed:

| What | Where |
| --- | --- |
| It is under way, or done | The row or button itself: "Queued", "Copying…", "Copied", the number at My Packages |
| A row's button failed | In that row: put the text in `wrong` under the row's key and draw the row with `trouble(row, key)`. It stays until the button is pressed again |
| Nothing on the page to say it on | `note(...)`: a bar over the page, with an X |
| It holds for the whole page or the unit (safe mode) | `bars(List<Bar>)`: add a `Bar`, with what a tap and its X do. Bars stack, in the order they are added, with the note under them |
| What a package's script printed, or why it did not launch | `said(...)`: a row on the package's page, else the bar over the page |
| A question, or something the user must know before going on | A popup |

A toast is for what happens over other apps: what a shortcut in the drawer printed (`DrawerService.launch`).

## Adding things

- **A row:** `out.add(Row.tall(title, summary).more(tap))` in the page's `show()`. `act(...)` adds a button,
  `box(...)` a checkbox, `value(...)` text at the right, `icon(...)` a picture.
- **A setting:** a row like the ones in `SettingsActivity`. No checkbox until the unit has said what is on.
- **A type of setting for packages:** `native/setting.c` (what is allowed, what fits), `PkgSetting` (its text in a
  row), `PkgSettings.row` and, if it opens something, `SettingPane`; then `tools/make_nemesis_package.py` and the example.
- **A page:** extend `Page`, call `open(...)`, add it to the manifest.
- **A question:** a mode in `DialogActivity`: its text in `bind()`, its buttons in `label()`, its yes in
  `onYes()`. What waits for the network uses `waitForPortal(...)`.
- **An icon:** a path on a 24x24 grid in `Glyph`. Android 4.4 has no SVG or vector drawables; a picture that
  cannot be drawn that way is a palette PNG in `res/drawable-hdpi/` at the size it shows (1 dp = 1.5 px).

## Worth knowing

- **Slow or no internet:** a page without rows, or the rest of one, shows `Wait`: a ring over "Loading…". What is
  already known stays on screen until the portal has failed to answer; then the Store says so, and the catalog is
  asked for again every half minute.
- **A step under way:** the running job's line ends in dots that move every half second (`Dots`), so a long
  step does not look stuck. Its row's `dots` holds how many show, or the list would not be drawn again.
- **Restart, for a setting that needs one:** a button in the title bar (`PkgSettings.restart`). A row above the list
  would push away what was just tapped.
- **Taps:** Android 4.4 drops a press when its list is drawn again. `RowList` holds new rows back until the
  finger is up.
- **Long text:** a `TextView` lays out all of its text before it shows any, on the main thread, and the Manager stands
  still meanwhile. Text of any length goes in a list, a row for each line, as in `LogLines`.
- **Logs are live:** `LogFeed` reads on until the page is left, and `LogActivity.follow` takes the new rows twice a
  second. At the end the page goes along with them; scrolled up, or with a finger on it, it stays still, and
  `Handle` shows the button that goes back to the end. Logcat runs in the root shell of `nemesis root`, since
  `nemesis log logcat` only answers when logcat has ended. Nothing may run a nemesis command on a timer there: each
  one adds a line to NEMESIS's log.
- **Lists side by side with something:** the horizontal `LinearLayout` around them needs `baselineAligned="false"`.
  Without it Android 4.4 measures the list once without a width, and text in rows it uses again may not wrap.
- **Popups:** `DialogActivity` is a task of its own and there is only one. A new popup takes the place of the open
  one, or follows it when it has the `WAITS` extra. Work that a yes started ends with `end(...)`, which shows the
  result also when another popup has come meanwhile. Open it with `DialogActivity.show(...)` when a page may have
  come to the front just before.
- **Screens:** 1280x480 dp (10.25 inch) and 853x480 dp (8 inch). `Ui.narrow()` tells them apart.
- **Day and night:** the system makes a page again when it changes. The list stays where it was (`Rows.keep`).
- **Fonts:** the car's theme gives text the car's own font, not the emulator's Roboto, and it can be wider. Text
  drawn by hand or restyled takes its font from a `TextView` (`Typeface.create(view.getTypeface(), style)`), never
  `Typeface.DEFAULT`. A layout that wants another font names it with `fontFamily`: on Android 4.4 the theme's font
  wins over `typeface`.

## Feedback API (xwtk.Portal)

Manager sends feedback with `POST {BASE_URL}/feedback` using the same HTTPS, TLS, timeouts, network policy and
`User-Agent` as the other Portal calls. `Content-Type: application/json; charset=utf-8`; HTTP 200 is the only
successful answer. The endpoint is `POST /nemesis/v1/feedback`.

```json
{
  "manager": "1.18.1",
  "items": [
    {
      "id": "<unique item id, reused by retries>",
      "package": "projection.carplay-aa",
      "package-version": "1.0.16",
      "rating": "up",
      "reason": "",
      "comment": "",
      "at": 1790000000
    }
  ]
}
```

`rating` is `up` or `down`. `reason` is empty or one of `not_working`, `crashed`, `hard_to_use`, `unit_issues`;
`comment` is empty or up to 256 characters; `at` is Unix seconds. `id` lets the server discard a retried item.
Manager removes pending items only after HTTP 200 and keeps the reviewed package version locally so that version is
not asked about again. Feedback is stored on the head unit until it can be sent, and turning feedback off in
Manager > Settings erases the pending items, the reviewed versions and the dismissed packages.

The portal counts one item for each internet connection, package and version, the newer one if there are two, and
drops items of packages or versions the Store does not have, with HTTP 200. The catalog has the counts of packages
with feedback, renewed every hour; `reasons` is left out when none was given:

```json
"feedback": { "up": 51, "down": 12, "reasons": { "hard_to_use": 6, "crashed": 3 } }
```

Comments are not in the public API. The publisher of a package reads them on its statistics page.

Build: `Makefile` here. Host tests: `NEMESIS Source/tests/`.
