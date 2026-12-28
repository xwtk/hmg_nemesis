# NEMESIS documentation site

A static, navigable website generated from the NEMESIS wiki markdown. Dark/light theme
echoing the Manager 1.18.0 night palette, full-text search, per-page "On this page" table
of contents, prev/next paging, syntax-highlighted code, GitHub-style callouts, and a
screenshot gallery of every Manager screen.

**Everything is local.** No build step is needed to view it — `site/` is already built.

## View it

```bash
cd site && python3 -m http.server 8099
```

Then open <http://localhost:8099>. (A plain `file://` open mostly works, but search needs a
server because it fetches `search-index.json`.)

## Rebuild after editing the wiki

The source of truth is the wiki checkout at `../hmg_nemesis.wiki/*.md` — this site is
generated from it, never edited by hand. After changing the wiki, regenerate:

```bash
python3 -m venv .venv
.venv/bin/pip install markdown pygments
.venv/bin/python build.py
```

`build.py` writes the whole site into `site/`.

## Layout

| Path | What it is |
|------|------------|
| `build.py` | The generator: reads the wiki, writes `site/`. Nav, link-rewriting and the screenshot list live here. |
| `assets/css/site.css` | Theme and layout. |
| `assets/js/site.js` | Search, sidebar, copy buttons, TOC scrollspy, lightbox, theme toggle. |
| `assets/img/*.png` | Manager 1.18.0 screenshots captured from the screenshot walk. |
| `site/` | Generated output (safe to delete; rebuilt by `build.py`). |

## Notes

- Wiki links like `[Packages](Packages)` and `[…](NEMESIS-Documentation#safety)` are
  rewritten to the local HTML files automatically.
- To add or change a gallery screenshot, drop a PNG in `assets/img/` and edit the `SHOTS`
  list in `build.py`.
