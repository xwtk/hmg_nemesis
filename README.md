# NEMESIS documentation site

A static, navigable website generated from the NEMESIS wiki markdown. Dark/light theme
echoing the Manager 1.18.0 night palette, full-text search, per-page "On this page" table
of contents, prev/next paging, syntax-highlighted code, GitHub-style callouts, and a
screenshot gallery of every Manager screen.

**Everything is local.** This branch holds only the generator and its assets — the
source wiki and the built `site/` are not committed here, so you build the site yourself.

## Build it

The source of truth is the NEMESIS **wiki**, which lives in its own repo. Get it, then
build. From the repo root:

```bash
git clone https://github.com/xwtk/hmg_nemesis.wiki.git wiki
python3 -m venv .venv
.venv/bin/pip install markdown pygments
.venv/bin/python build.py
```

`build.py` writes the whole site into `site/`. The wiki is never edited by hand here;
it is only read.

`build.py` finds the wiki in this order: the `NEM_WIKI` environment variable, then
`./wiki`, then a sibling `../hmg_nemesis.wiki` checkout. So either clone it into `wiki/`
as above, or point `NEM_WIKI` at an existing checkout:

```bash
NEM_WIKI=/path/to/hmg_nemesis.wiki .venv/bin/python build.py
```

## View it

```bash
cd site && python3 -m http.server 8099
```

Then open <http://localhost:8099>. (A plain `file://` open mostly works, but search needs a
server because it fetches `search-index.json`.)

## Layout

| Path | What it is |
|------|------------|
| `build.py` | The generator: reads the wiki, writes `site/`. Nav, link-rewriting and the screenshot list live here. |
| `assets/css/site.css` | Theme and layout. |
| `assets/js/site.js` | Search, sidebar, copy buttons, TOC scrollspy, lightbox, theme toggle. |
| `assets/img/*.png` | Manager 1.18.0 screenshots captured from the screenshot walk. |
| `wiki/` | The wiki markdown you cloned in (gitignored; not part of this branch). |
| `site/` | Generated output (gitignored; safe to delete, rebuilt by `build.py`). |

## Notes

- Wiki links like `[Packages](Packages)` and `[…](NEMESIS-Documentation#safety)` are
  rewritten to the local HTML files automatically.
- To add or change a gallery screenshot, drop a PNG in `assets/img/` and edit the `SHOTS`
  list in `build.py`.
