# Settings for a package

A package can have settings on its page in NEMESIS Manager. It lists them in `NEMESIS.data`; the Manager draws them,
NEMESIS checks and keeps the values, and the package is told when one changes. No app of its own is needed, and one that
has its own screens can still use this for the basics: both sides see the same values.

This package has every kind of setting. Build it with `make packages`, or copy what you need:

```ini
[setting.0]
key=units
type=choice
title=Distance units
choices=car:Same as the car|km:Kilometers|mi:Miles
```

```sh
units=$(nemesis setting get my.package units)
```

Settings need NEMESIS 1.18.0. An older one ignores these sections, and `nemesis setting` fails there.

## A setting

Each is a section `[setting.N]`, N from 0 to 255. They show in the order of N; gaps are fine. A line can have 1000
bytes, which many long `choices=` reach first (a Korean character takes three), and the whole file 64 KB.

| Line | What it is |
| --- | --- |
| `key=` | Its name for the package: up to 32 of `a-z A-Z 0-9 _ -`, not a `-` first |
| `type=` | One of those below |
| `title=` | Its name on screen, up to 64 characters. On an 8-inch unit it takes a second line from about 25 |
| `summary=` | A line about it, up to 256 characters |
| `default=` | Its value until the owner changes it. Without it: a checkbox is off, a choice or color the first one, a number its `min=` or 0, the others empty |
| `page=` | The key of a `type=page` setting: it shows on that page |
| `show-if=` | It shows only while another setting has one of these values: `mode=auto\|manual`, or with `!=`, while it has none of them. What hangs on a setting that is not shown is not shown either |
| `applies=` | When a change counts, see below. Without it, at once |

| `type=` | On screen | Value | Its own lines |
| --- | --- | --- | --- |
| `checkbox` | A checkbox | `1` or `0` | |
| `choice` | A page with one to choose | The word chosen | `choices=word:Name\|word:Name`, up to 32, a name up to 64 characters |
| `multi` | A page with checkboxes | The chosen words with commas between, in the order of `choices=`; may be empty | `choices=`; `min=` and `max=`: how many. With a `min=`, `default=` has to tick as many |
| `slider` | A slider with − and + | A number | `min=`, `max=`, at most 1000 steps apart; `step=` (1), `unit=`, up to 16 characters. A step like `0.5` gives decimals, up to three. A point, never a comma |
| `number` | A page to enter one | A number | The same, all optional |
| `text` | A page to enter it | One line, may be empty | `min=` and `max=` characters, 255 at most; `pattern=`, an extended regular expression, at most 500 characters with each `{n}` written out. With `^` and `$` it is for the whole text. `[0-9]` is a digit, `\d` only a `d`; `hint=`, an example of what fits, up to 64; `secret=1` shows dots |
| `color` | A page with colors | `#rrggbb` | `choices=#0abddb:Blue\|#ffffff:White` |
| `app` | A page with the installed apps | The app's package name, empty for none | |
| `info` | A line of text | Whatever the package sets, up to 255 characters | Until then `summary=` shows |
| `hidden` | Nothing | The same | For values of the package's own, and for `show-if=` |
| `button` | A button | None | `run=`, a script in the package, see below. The first line it prints shows under the button; `button=`, the word on it, up to 16 characters; `confirm=`, a question before it runs, up to 256 |
| `heading` | A heading over what follows | None | Needs no `key=` |
| `page` | Opens a page with the settings that name it | None | A page cannot be on another page |

A package with a mistake in these is not installed, and `tools/make_nemesis_package.py` finds most of them on the PC. A
type this NEMESIS does not know keeps its value and is not shown, so a package may use one of a newer NEMESIS.

**Text** is UTF-8 and shows as it is written: `<b>`, `&`, `%`, `$` and `\` mean nothing special, and any language works.
Only `|` cannot be in the name of a choice. A line that begins with `"` or has line breaks goes in double quotes, with
`\"` and `\\` inside. Spaces and line breaks in a row show as one space, and a title of spaces alone is no title. Long text
wraps, and a word too long for a line breaks. A value never has spaces at its ends or a line break.

`applies=` tells the owner when a change counts:

| `applies=` | |
| --- | --- |
| `now` | At once |
| `connect` | The next time the phone connects. The Manager says so under the setting |
| `service` | At once: the package's running services are started again |
| `restart` | After the head unit restarts. The Manager says so and offers it |

## Hearing of a change

Use whichever suits the package. They work side by side.

**A service follows them.** `nemesis setting watch <id>` prints `key=value` for every setting, then again for each one
that changes, and ends with the service. It waits without using the processor. See `svc/daemon.sh`:

```sh
nemesis setting watch my.package | while IFS= read -r line; do
    key=${line%%=*}
    value=${line#*=}
    ...
done
```

Print such a value with `print -r -- "$value"`: `echo` makes a line break of a `\n` in it.

**A service that reads them once** at its start: give those settings `applies=service`.

**A script is run**, `changed=` in `[settings]`: as root, in the package's folder, with the key as `$1` and the value as
`$2`, once for each setting that changed. It has 10 seconds. When it ends with anything but 0, the first line it printed
shows under the setting: "Saved, but the package could not apply it: …". After one that took too long, it is not run for
the rest of that change. Something it leaves running is not waited for.

**A button** runs its `run=` script the same way, with only the key as `$1`. It has 60 seconds, and other settings can be
changed meanwhile. To show how far it is, let it `set --quiet` an `info`. When it ends with anything but 0, its line shows as a fault.

**An app gets a broadcast**, `receiver=com.example.app/.SettingReceiver` in `[settings]`: action
`com.nemesis.action.SETTING_CHANGED`, with `nemesis.id` and each changed key with its value as string extras. The receiver
is best not exported: it gets the broadcast all the same, and no other app can send it one. More than 100 settings changed at once come in several broadcasts, and of quick changes to one setting
maybe only the last. A broadcast is not kept for later: one that is disabled, or not installed yet, misses it. So read the
values when the app starts as well. An app that runs can also watch the file below with a `FileObserver` (`MOVED_TO` on its
folder).

## Changing them from the package

A package with its own screen for the same setting changes it with `nemesis setting set`. The Manager shows it at once, or
when it is opened next.

```sh
nemesis setting set my.package units km voice 0     # several at once: all of them, or none if one does not fit
nemesis setting set --quiet my.package status "Connected, 5 GHz"
nemesis setting reset my.package units              # back to its default; without a key, all but info and hidden
```

An app, which is not root, can set up to 14 at once this way.

`--quiet` only saves: `changed=`, `receiver=` and `applies=service` are left out. The same goes for a `set` inside
`changed=` and `read=` and in the package's install scripts, so none can go round in circles. What a button's script sets is
told like any other change. `watch` prints them all. Every change is written to the storage, so set an `info` when it changes, not on a timer.

**When the package keeps its settings itself**, in a file of its own say, `read=` in `[settings]` names a script that
prints them as they are now, a `key=value` on each line. It runs when the settings are opened in the Manager, and has 5
seconds. Together with a `changed=` that writes them there, an existing package needs nothing else. `changed=` has to be
done writing when it ends.

## The values

| Command | |
| --- | --- |
| `nemesis setting get <id> <key>` | One value |
| `nemesis setting list <id>` | Every setting that shows, with `value=` and what the Manager needs to draw it. `%25` in it is a `%`, `%7C` a `\|` |
| `nemesis setting run <id> <key>` | Presses a button |

They end with 0 when it is done, 1 when it is not (why is printed), and `set` and `reset` with 2 when the value is saved
but the package could not apply it. `run` ends with what the script ended with.

The values are in `/data/nemesis/settings/<id>`, a `key=value` on each line for every setting, also those at their
default, and a line or two with `#`. Any app and package may read it. Write only with `nemesis setting set`, and take a
line apart at its first `=`: do not run the file with `.` or `eval`, since a text can hold anything. For the same reason quote `"$value"` in scripts, and do not
keep a password there that must stay secret: `secret=1` only hides it on screen.

**A package can only change its own settings.** `set`, `reset` and `run` for another package's id end with 1, from its
scripts, services and apps. Those of the owner work: the Manager, and a shell. Not even root can write the file itself, as
long as `/data` is ext4. An app belongs to the package that has it in `[app.N]` with its `package=`. This stops mistakes and shortcuts, not a script that is out to get round it: a package's
scripts are root, and there is nothing on the unit that root cannot undo.

Each change goes to the NEMESIS log, a `secret=1` as `***`; an `info` or `hidden` does not, since a package may set those often.

- **A first install** starts with the defaults. What its `postinstall` sets, for example from a file the package had
  before, is how things are, and no restart is asked for.
- **An update** keeps what the owner changed, as long as it still fits; the others take the new version's defaults. Of a
  `multi`, the choices that are still there stay ticked. A setting that is gone loses its value, also when a later version
  has it again. The file is ready before `postinstall` runs.
- **An uninstall** deletes the file, after `preuninstall`. One that is lost otherwise comes back with the defaults, and a line
  in it that does not fit counts as the default.
- **While the package is being installed, updated or removed** only its own install scripts can change them.
