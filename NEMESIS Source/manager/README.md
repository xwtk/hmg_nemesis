# NEMESIS Manager: how the screens are built

Plain Java 7 for Android 4.4 (API 19), no libraries. Everything below is in `src/com/nemesis/manager/`.

## Where things are

| You want to change | Look at |
| --- | --- |
| A section's page | `MainActivity` (My Packages), `StoreActivity`, `ServiceActivity`, `LogActivity`, `SettingsActivity`, `ToolsActivity` |
| A package's page | `PackageActivity` |
| A page under Settings | `DrawerActivity`, `AppsActivity`, `ChoiceActivity` (pick one of a list) |
| What all pages share: title bar, left column, badges, banner, polling | `Page`, `layout/page.xml` |
| A question, note or progress popup | `DialogActivity`, `layout/dialog_alert.xml` |
| How a row looks | `Rows`, `layout/row*.xml` |
| Buttons, plates and the glow of the selected section | `Btn`, `Look` |
| A line icon | `Glyph` |
| Colours, sizes, texts | `res/values/` (night), `res/values-notnight/` (day), `res/values-w1000dp/` (wide screens) |
| The shortcut drawer | `DrawerService` (its own process), `DrawerStrip` (the edge), `DrawerShade` (the panel), `DrawerConfig` |

What the pages show comes from classes without a screen:

| Class | What it knows |
| --- | --- |
| `Cli` | Runs `nemesis <args>` |
| `Installed` | The installed packages (`pkg-list`) |
| `Catalog`, `Portal`, `StoreList` | What can be installed, from the Store and from a stick; the requests; the rows and their order |
| `PkgUpdates`, `UpdateRule` | Which updates there are |
| `InstallPlan`, `DepPlan` | What an install or update brings along, and what forbids it |
| `Downloads`, `Queue`, `Jobs` | Downloads, the native install queue, and both as rows |
| `Icons`, `StoreIcons` | Package icons: the pictures in memory, the files from the Store |
| `Health` | Safe mode and broken packages, for the banner |
| `UpdateService` | NEMESIS's own update: the check and the download |

## How a page works

1. `open(...)` in `onCreate` puts the title bar, the left column and the page's layout on screen.
2. `poll()` runs twice a second while the page shows. It only reads local files; what takes longer it
   starts in the background.
3. `show()` makes the whole list again as `Row`s and hands it to `rows.show(...)`. Nothing is drawn unless a
   row looks different, so call it whenever something may have changed.
4. Slow work goes through `background(...)`. Its answer comes back with `post(gen, ...)`, which drops it when
   the page has asked again since or is gone. `cli(...)` does this for one command and says when it failed.

## Adding things

- **A row:** `out.add(Row.tall(title, summary).more(tap))` in the page's `show()`. `act(...)` adds a button,
  `box(...)` a checkbox, `value(...)` text at the right, `icon(...)` a picture.
- **A setting:** a row like the ones in `SettingsActivity`. No checkbox until the unit has said what is on.
- **A page:** extend `Page`, call `open(...)`, add it to the manifest.
- **A question:** a mode in `DialogActivity`: its text in `bind()`, its buttons in `label()`, its yes in
  `onYes()`. What waits for the network uses `waitForPortal(...)`.
- **An icon:** a path on a 24x24 grid in `Glyph`. Android 4.4 has no SVG or vector drawables; a picture that
  cannot be drawn that way is a palette PNG in `res/drawable-hdpi/` at the size it shows (1 dp = 1.5 px).

## Worth knowing

- **Slow or no internet:** a page without rows, or the rest of one, shows `Wait`: a ring over "Loading…". What is
  already known stays on screen until the portal has failed to answer; then the Store says so, and the catalog is
  asked for again every half minute.
- **Taps:** Android 4.4 drops a press when its list is drawn again. `RowList` holds new rows back until the
  finger is up.
- **Popups:** `DialogActivity` is a task of its own and there is only one. A new popup takes the place of the open
  one, or follows it when it has the `WAITS` extra. Work that a yes started ends with `end(...)`, which shows the
  result also when another popup has come meanwhile. Open it with `DialogActivity.show(...)` when a page may have
  come to the front just before.
- **Screens:** 1280x480 dp (10.25 inch) and 853x480 dp (8 inch). `Ui.narrow()` tells them apart.
- **Day and night:** the system makes a page again when it changes. The list stays where it was (`Rows.keep`).

Build: `Makefile` here. Host tests: `NEMESIS Source/tests/`.
