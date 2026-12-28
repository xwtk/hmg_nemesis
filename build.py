#!/usr/bin/env python3
"""Build the NEMESIS documentation website from the wiki markdown.

Source of truth: the NEMESIS wiki markdown (*.md), kept in a separate repo.
  Set NEM_WIKI to its path, or clone it into ./wiki, or keep an
  ../hmg_nemesis.wiki checkout alongside this one; see _find_wiki().
Output:          ./site/   (static HTML, open index.html or serve the folder)
"""
import html
import json
import os
import re
import shutil

import markdown

HERE = os.path.dirname(os.path.abspath(__file__))


def _find_wiki():
    """Locate the NEMESIS wiki markdown. The wiki lives in its own repo, so it
    is not part of this branch: NEM_WIKI wins, then ./wiki, then a sibling
    ../hmg_nemesis.wiki checkout (the local dev layout)."""
    env = os.environ.get("NEM_WIKI")
    for cand in ([env] if env else []) + [
        os.path.join(HERE, "wiki"),
        os.path.normpath(os.path.join(HERE, "..", "hmg_nemesis.wiki")),
    ]:
        if cand and os.path.isdir(cand):
            return os.path.abspath(cand)
    raise SystemExit(
        "NEMESIS wiki markdown not found. Clone it into ./wiki:\n"
        "    git clone https://github.com/xwtk/hmg_nemesis.wiki.git wiki\n"
        "or point NEM_WIKI at an existing checkout:\n"
        "    NEM_WIKI=/path/to/hmg_nemesis.wiki python3 build.py"
    )


WIKI = _find_wiki()
OUT = os.path.join(HERE, "site")
ASSETS_SRC = os.path.join(HERE, "assets")

SITE_TITLE = "NEMESIS"
VERSION = "1.18.0"
REPO = "https://github.com/xwtk/hmg_nemesis"
STORE = "https://xwtk.cloud/services/nemesis#package-store"

# page key (wiki basename) -> output filename
HOME = "NEMESIS-Documentation"

# wiki pages that exist but are NOT published to the site; links to them in
# other pages' body text are rendered as plain text instead of dead links.
EXCLUDE = {"Install-Internals"}


def slugfile(key):
    if key == HOME:
        return "overview.html"
    if key == "install":
        return "install.html"
    return key.lower() + ".html"


# ---- navigation model: groups -> items ----------------------------------
# item = (key, label, short description for home cards)
NAV = [
    (None, [
        (HOME, "Overview", "What NEMESIS is, safety, compatibility and how to install it."),
    ]),
    ("Getting Started", [
        ("NEMESIS-Documentation#compatibility", "Compatibility", None),
        ("install", "Installation", None),
        ("NEMESIS-Documentation#safety", "Safety", None),
    ]),
    ("Using NEMESIS", [
        ("Debugging-Execution-Interface", "Debugging Execution Interface",
         "The interface once it is on the unit: features, Manager and the CLI."),
        ("Packages", "Packages", "Installable packages: metadata, layout, building and lifecycle."),
        ("Package-Settings", "Package Settings", "A package's own settings: the [setting.N] reference."),
        ("Run-Scripts", "Run Scripts", "USB NEMESIS.sh and type=execute scripts."),
        ("LivePatch", "LivePatch", "Change stock files and properties without writing /system."),
        ("Troubleshooting", "Troubleshooting & Recovery",
         "Recover a unit that won't boot, fix a bad package, read the logs."),
    ]),
    ("Native Packages", [
        ("Phone-Projection", "Phone Projection", "Wired and wireless CarPlay / Android Auto."),
    ]),
    ("Store & Publishing", [
        ("Cloud-Store-API", "Cloud Store API", "What the store server serves to Manager."),
        ("Submit-a-Package", "Submit a Package", "Get your package into the Package Store."),
    ]),
    ("Entrypoints (Internals)", [
        ("Entrypoint-DSP-OTA", "DSP OTA Entrypoint", "Install variant 1: the Engineer-mode DSP OTA path."),
        ("Entrypoint-USB-Update", "USB Update Entrypoint", "Install variant 2: the USB system-package path."),
    ]),
]

# flat ordered list of real content pages for prev/next
PAGE_ORDER = [HOME, "Debugging-Execution-Interface", "Packages", "Package-Settings",
              "Run-Scripts", "LivePatch", "Troubleshooting", "Phone-Projection", "Cloud-Store-API",
              "Submit-a-Package", "Entrypoint-DSP-OTA", "Entrypoint-USB-Update"]

NAV_LABEL = {HOME: "Overview"}
for _g, _items in NAV:
    for _k, _l, _d in _items:
        NAV_LABEL.setdefault(_k.split("#")[0], _l)

# ---- home-page hero screenshot (from the 1.18.0 Manager) -----------------
HERO_SHOT = "my-packages.png"

# =========================================================================

GH_ALERT = re.compile(r"^>\s*\[!(NOTE|TIP|IMPORTANT|WARNING|CAUTION)\]\s*$")


def extract_alerts(text):
    """Pull GitHub-style alert blockquotes out, return (text_with_placeholders, {ph: html})."""
    lines = text.split("\n")
    out = []
    store = {}
    i = 0
    n = 0
    while i < len(lines):
        m = GH_ALERT.match(lines[i])
        if m:
            kind = m.group(1)
            body = []
            i += 1
            while i < len(lines) and lines[i].startswith(">"):
                body.append(re.sub(r"^>\s?", "", lines[i]))
                i += 1
            inner = markdown.markdown("\n".join(body),
                                      extensions=["extra", "sane_lists"])
            ph = "ADMOPLACEHOLDER%d" % n
            store[ph] = (
                '<div class="admonition %s"><p class="admonition-title">%s</p>%s</div>'
                % (kind.lower(), kind.title(), inner)
            )
            out.append("")
            out.append(ph)
            out.append("")
            n += 1
        else:
            out.append(lines[i])
            i += 1
    return "\n".join(out), store


KNOWN = {k for k in NAV_LABEL} | {os.path.splitext(f)[0] for f in os.listdir(WIKI) if f.endswith(".md")}


def strip_excluded_links(htmltext):
    """Links to excluded (unpublished) pages become plain text, keeping the words."""
    names = {e.replace("-", " ") for e in EXCLUDE}

    def repl(m):
        page = m.group(1).partition("#")[0].replace("%20", " ")
        if page in EXCLUDE or page in names:
            return m.group(2)
        return m.group(0)
    return re.sub(r'<a href="([^"]+)">(.*?)</a>', repl, htmltext, flags=re.S)


def rewrite_links(htmltext):
    def repl(m):
        href = m.group(1)
        if re.match(r"^(https?:|mailto:|#|/|\.)", href):
            return 'href="%s"' % href
        page, _, anchor = href.partition("#")
        page = page.replace("%20", " ")
        if page in KNOWN or page.replace("-", " ") in KNOWN or True:
            target = slugfile(page) if page else ""
            return 'href="%s%s"' % (target, ("#" + anchor) if anchor else "")
        return 'href="%s"' % href
    return re.sub(r'href="([^"]+)"', repl, htmltext)


def add_head_anchors(htmltext):
    def repl(m):
        tag, attrs, inner = m.group(1), m.group(2), m.group(3)
        idm = re.search(r'id="([^"]+)"', attrs)
        if not idm:
            return m.group(0)
        return '<%s%s>%s<a class="headanchor" href="#%s" aria-hidden="true">#</a></%s>' % (
            tag, attrs, inner, idm.group(1), tag)
    return re.sub(r'<(h[234])([^>]*)>(.*?)</\1>', repl, htmltext, flags=re.S)


def toc_html(tokens):
    out = []
    for t in tokens:
        if t["level"] > 3:
            continue
        cls = "lvl3" if t["level"] == 3 else "lvl2"
        out.append('<a class="%s" href="#%s">%s</a>'
                   % (cls, t["id"], html.escape(html.unescape(t["name"]))))
        if t.get("children"):
            out.append(toc_html(t["children"]))
    return "".join(out)


def strip_tags(h):
    h = re.sub(r"<(script|style)[^>]*>.*?</\1>", " ", h, flags=re.S)
    h = re.sub(r"<[^>]+>", " ", h)
    h = html.unescape(h)
    return re.sub(r"\s+", " ", h).strip()


def render_md(path):
    raw = open(path, encoding="utf-8").read()
    if os.path.splitext(os.path.basename(path))[0] == HOME:
        # On the site the guided install.html replaces the home page's dense
        # install tables; keep the anchor so existing #installation links land here.
        raw = re.sub(r"^## Installation\b.*?(?=^## Updating NEMESIS)", INSTALL_POINTER_MD,
                     raw, count=1, flags=re.S | re.M)
    text, alerts = extract_alerts(raw)
    # let markdown inside collapsible <details> blocks render (it is raw otherwise)
    text = text.replace("<details>", '<details markdown="1">')
    md = markdown.Markdown(extensions=["extra", "sane_lists", "toc", "codehilite", "md_in_html"],
                           extension_configs={
                               "toc": {"permalink": False},
                               "codehilite": {"guess_lang": False, "noclasses": False},
                           })
    body = md.convert(text)
    for ph, h in alerts.items():
        body = body.replace("<p>%s</p>" % ph, h)
    body = strip_excluded_links(body)
    body = rewrite_links(body)
    body = add_head_anchors(body)
    # keep collapsed <details> headings (e.g. older-release changelog) out of the TOC
    hidden = set()
    for m in re.finditer(r"<details.*?</details>", body, flags=re.S):
        hidden.update(re.findall(r'id="([^"]+)"', m.group(0)))
    return body, _prune_toc(md.toc_tokens, hidden)


def _prune_toc(tokens, hidden):
    out = []
    for t in tokens:
        if t["id"] in hidden:
            continue
        t = dict(t)
        t["children"] = _prune_toc(t.get("children", []), hidden)
        out.append(t)
    return out


def sidebar_html(active_key):
    base_active = active_key.split("#")[0]
    out = ['<nav class="sidebar" id="sidebar">']
    for group, items in NAV:
        if group:
            out.append('<div class="grp">%s</div>' % html.escape(group))
        sub = group in ("Getting Started",)
        if sub:
            out.append('<div class="sub">')
        for key, label, _desc in items:
            href = slugfile(key.split("#")[0]) + (("#" + key.split("#", 1)[1]) if "#" in key else "")
            is_active = (key.split("#")[0] == base_active and "#" not in key) or (key == active_key)
            cls = ' class="active"' if is_active else ""
            out.append('<a href="%s"%s>%s</a>' % (href, cls, html.escape(label)))
        if sub:
            out.append('</div>')
    out.append('</nav>')
    return "".join(out)


ICON_SEARCH = ('<svg class="ic" width="16" height="16" viewBox="0 0 24 24" fill="none" '
               'stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="7"/>'
               '<path d="m21 21-4.3-4.3"/></svg>')
ICON_SUN = ('<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" '
            'stroke-width="2"><circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4 12H2M22 12h-2'
            'M5 5l1.5 1.5M17.5 17.5 19 19M19 5l-1.5 1.5M6.5 17.5 5 19"/></svg>')


def _svg(inner, size=20):
    return ('<svg width="%d" height="%d" viewBox="0 0 24 24" fill="none" stroke="currentColor" '
            'stroke-width="2" stroke-linecap="round" stroke-linejoin="round">%s</svg>'
            % (size, size, inner))


IC_ARROW = _svg('<path d="M5 12h14M13 6l6 6-6 6"/>', 15)
IC_CHEVRON = _svg('<path d="M6 9l6 6 6-6"/>', 22)
IC_CHECK = _svg('<path d="M20 6 9 17l-5-5"/>', 15)
IC_CLOCK = _svg('<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>', 15)
IC_DRIVE = _svg('<rect x="3" y="7" width="18" height="10" rx="2"/><circle cx="8" cy="12" r="1.1"/>'
                '<path d="M13 12h4"/>', 15)

TOPIC_IC = {
    "install": _svg('<path d="M12 3v11M8 10l4 4 4-4"/><path d="M4 21h16"/>', 19),
    "trouble": _svg('<circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="3.4"/>'
                    '<path d="M5 5l3.6 3.6M15.4 15.4 19 19M19 5l-3.6 3.6M8.6 15.4 5 19"/>', 19),
    "packages": _svg('<path d="M12 3 3 8v8l9 5 9-5V8z"/><path d="M3 8l9 5 9-5M12 13v8"/>', 19),
    "dei": _svg('<rect x="3" y="4" width="18" height="16" rx="2"/><path d="M7 9l3 3-3 3M13 15h4"/>', 19),
    "livepatch": _svg('<path d="M12 3 3 8l9 5 9-5zM3 13l9 5 9-5"/>', 19),
    "phone": _svg('<rect x="7" y="3" width="10" height="18" rx="2"/><path d="M11 18h2"/>', 19),
}

REL = REPO + "/releases/latest"


def page_shell(title, body, active_key, toc=None, extra_class="", footer_html=""):
    sidebar = sidebar_html(active_key)
    toc_block = ""
    if toc:
        toc_block = ('<aside class="toc"><div class="lbl">On this page</div>%s</aside>'
                     % toc)
    else:
        toc_block = '<aside class="toc"></aside>'
    return TEMPLATE.format(
        title=html.escape(title), site=SITE_TITLE, version=VERSION, repo=REPO,
        icon_search=ICON_SEARCH, icon_sun=ICON_SUN, sidebar=sidebar,
        body=body, toc=toc_block, extra_class=extra_class, footer=footer_html,
    )


TEMPLATE = """<!DOCTYPE html>
<html lang="en" data-theme="">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{title} · {site} docs</title>
<link rel="icon" href="data:image/svg+xml,<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 32 32'><rect width='32' height='32' rx='7' fill='%230abddb'/><rect x='9' y='9' width='14' height='14' rx='3' fill='%230f1416'/></svg>">
<link rel="stylesheet" href="assets/css/site.css">
<link rel="stylesheet" href="assets/css/code.css">
<script>window.NEM_BASE="";document.documentElement.classList.add('js');</script>
</head>
<body>
<header class="topbar">
  <button class="iconbtn menu-toggle" aria-label="Menu">
    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 6h18M3 12h18M3 18h18"/></svg>
  </button>
  <a class="brand" href="index.html" aria-label="NEMESIS home"><span class="dot" aria-hidden="true"></span>NEMESIS <small>v{version}</small></a>
  <div class="spacer"></div>
  <div class="search">
    {icon_search}
    <input id="search-input" type="text" placeholder="Search docs" autocomplete="off" spellcheck="false" aria-label="Search">
    <kbd>/</kbd>
    <div class="results" id="search-results"></div>
  </div>
  <a class="ext" href="{repo}" target="_blank" rel="noopener">GitHub</a>
  <button class="iconbtn" id="theme-toggle" aria-label="Toggle theme">{icon_sun}</button>
</header>
<div class="scrim"></div>
<div class="layout">
  {sidebar}
  <main class="content {extra_class}">
    {body}
    {footer}
  </main>
  {toc}
</div>
<div class="lbox" id="lbox"><span class="x">&times;</span><img alt=""></div>
<script src="assets/js/site.js"></script>
</body>
</html>
"""


def crumbs(label):
    return ('<div class="crumbs"><a href="index.html">NEMESIS</a> &nbsp;/&nbsp; %s</div>'
            % html.escape(label))


def pager(key):
    if key not in PAGE_ORDER:
        return ""
    i = PAGE_ORDER.index(key)
    parts = ['<nav class="pager">']
    if i > 0:
        p = PAGE_ORDER[i - 1]
        parts.append('<a class="prev" href="%s"><div class="dir">← Previous</div>'
                     '<div class="ttl">%s</div></a>' % (slugfile(p), html.escape(NAV_LABEL[p])))
    if i < len(PAGE_ORDER) - 1:
        nx = PAGE_ORDER[i + 1]
        parts.append('<a class="next" href="%s"><div class="dir">Next →</div>'
                     '<div class="ttl">%s</div></a>' % (slugfile(nx), html.escape(NAV_LABEL[nx])))
    parts.append('</nav>')
    return "".join(parts)


# ---- guided install walkthrough (install.html) --------------------------
# These mirror the "Installation" section of NEMESIS-Documentation.md; keep in
# sync with the wiki. Presented as an interactive checklist for the site only.

# On the home page, the dense install tables are swapped for this pointer to the
# guided page (wiki file itself is untouched). "## Installation" keeps the anchor.
INSTALL_POINTER_MD = """## Installation

Installation is a guided, step-by-step walkthrough. **[Open the guided installer \u2192](./install.html)**

It covers the prerequisites, both methods (Update OTA and USB update), and checks each step off as you go.

"""

INSTALL_PREREQS = [
    ("Gen5W head unit with <strong>S5W_M</strong> firmware",
     "General Settings &rsaquo; SW Info &mdash; the version must contain S5W_M. "
     "S5W_L units are not supported."),
    ("Software Version <strong>250818 or later</strong>",
     "Check the Software Version, not the Firmware Version. Updates are often called "
     "&ldquo;firmware updates&rdquo;, but it&rsquo;s the Software Version that decides "
     "whether NEMESIS installs and runs."),
    ("A blank USB drive, <strong>exFAT or FAT32</strong>",
     "You&rsquo;ll copy the release package onto it. Any size works."),
]

INSTALL_OTA = [
    'Download the <code>ota_package.tar</code> asset from the '
    '<a href="' + REL + '" target="_blank" rel="noopener">latest release</a>.',
    "Format a blank USB drive as exFAT or FAT32.",
    "Copy the tar file onto the drive <strong>as it is</strong> &mdash; don&rsquo;t "
    "extract or repack it.",
    "Plug the drive into the head unit. A message such as &ldquo;No Supported "
    "Files&rdquo; is expected.",
    "Open <strong>Engineering Mode</strong> (search online for how on your car), then "
    "<strong>USB Copy</strong>, then <strong>Update DSP</strong>.",
    "Tap <strong>Update OTA</strong>. Seeing this button doesn&rsquo;t guarantee your "
    "car supports OTA &mdash; a loading animation in the status bar (top right) means "
    "it&rsquo;s working. Wait for the install to finish and the head unit to restart.",
]

INSTALL_USB = [
    'Download the <code>nemesis-usb-update-package.7z</code> asset from the '
    '<a href="' + REL + '" target="_blank" rel="noopener">latest release</a> onto your computer.',
    "Prepare a blank exFAT or FAT32 USB drive.",
    "Extract (don&rsquo;t just copy) the contents of the 7z onto the <strong>root</strong> "
    "of the USB, so the .tar files sit on the drive itself &mdash; not inside a folder.",
    "Insert it into the car&rsquo;s HU USB port. Messages such as &ldquo;No Supported "
    "Files&rdquo; are expected &mdash; wait at least 15 seconds.",
    "Keep the USB connected and restart the HU (the reset pinhole works).",
    "Wait for boot to complete, then for the &ldquo;No Supported Files&rdquo; message to "
    "appear again &mdash; wait at least 5 seconds.",
    "<strong>Leave the USB connected</strong> and restart the HU again. The installer "
    "needs the stick in place to read the package.",
    "Wait for boot to complete. You may briefly see an Updating screen &mdash; that means "
    "the entrypoint worked.",
    "<strong>Do not operate the HU.</strong> The NEMESIS installer opens on its own and "
    "shows its progress. There&rsquo;s no Proceed or Decline to tap.",
    "Wait until &ldquo;Do not remove the USB stick&rdquo; has cleared and the head unit "
    "restarts on its own. Only then remove the stick.",
]


def _steps_panel(items, panel, show):
    rows = "".join(
        '<li class="step"><div class="sn">%d</div><div class="sbody"><p>%s</p>'
        '<button class="mark" type="button"><span class="dot"></span>Mark done</button>'
        '</div></li>' % (i + 1, s) for i, s in enumerate(items))
    done = (
        '<div class="install-done"><div class="d-t">%s Done &mdash; NEMESIS should now install.</div>'
        '<p>Press the NAV button three times, or swipe down from the top of the screen, to open '
        'the NEMESIS drawer and confirm it&rsquo;s on.</p></div>' % IC_CHECK)
    return ('<div class="method-panel %s" data-panel="%s">'
            '<div class="progress"><span>Progress</span><div class="bar"><i></i></div>'
            '<span class="pc">0%%</span></div>'
            '<ol class="steps">%s</ol>%s</div>'
            % ("show" if show else "", panel, rows, done))


def install_body():
    prereq = "".join(
        '<label class="check"><input type="checkbox"><span class="box">%s</span>'
        '<div class="bd"><div class="ct">%s</div><div class="cs">%s</div></div></label>'
        % (IC_CHECK, t, d) for t, d in INSTALL_PREREQS)

    out = [
        '<section class="install-head">'
        '<h1>Install <b>NEMESIS</b></h1>'
        '<p class="lede">A guided, step-by-step walkthrough. Tick each item as you go &mdash; '
        'confirm the basics, pick your method, then follow the steps for your car.</p>'
        '<div class="install-meta">'
        '<span class="chip">%s About 10&ndash;15 minutes</span>'
        '<span class="chip">%s One blank USB drive</span>'
        '<span class="chip">%s Two install methods</span>'
        '</div></section>' % (IC_CLOCK, IC_DRIVE, IC_ARROW),

        '<div class="admonition caution"><p class="admonition-title">Caution</p>'
        '<p>You are fully responsible for anything you do to your car, and every procedure '
        'carries some risk. <strong>S5W_L is not supported</strong> &mdash; its hardware and '
        'software are fundamentally different.</p></div>',

        '<div class="secnum"><span class="n">1</span><h2>Before you start</h2></div>'
        '<p>Confirm all three. Tap each one to check it off.</p>'
        '<div class="checklist">%s</div>' % prereq,

        '<div class="secnum"><span class="n">2</span><h2>Choose your method</h2></div>'
        '<p>Both end at the same NEMESIS install. Pick the one your car supports.</p>'
        '<div class="methods">'
        '<button class="method sel" type="button" data-method="ota">'
        '<div class="m-tag">Option 1</div><div class="m-t">Update OTA</div>'
        '<div class="m-d">The original method, for cars that support a manual OTA update.'
        '</div></button>'
        '<button class="method" type="button" data-method="usb">'
        '<div class="m-tag">Option 2</div><div class="m-t">USB update</div>'
        '<div class="m-d">A little more work, but it doesn&rsquo;t depend on the car&rsquo;s OTA '
        'update support.</div></button>'
        '</div>',

        '<div class="secnum"><span class="n">3</span><h2>Follow the steps</h2></div>'
        + _steps_panel(INSTALL_OTA, "ota", True)
        + _steps_panel(INSTALL_USB, "usb", False),

        '<div class="admonition note"><p class="admonition-title">Note</p>'
        '<p>From NEMESIS 1.18.0 the installer no longer asks you to proceed or decline &mdash; it '
        'installs automatically and shows its status (preparing, waiting for the stick, copying, '
        'installing, done). Nothing on <code>/system</code> changes until every file is ready, so a '
        'stick pulled early leaves the unit unchanged. If it stays on <strong>Installing</strong> for '
        'a long time, keep the stick in and wait; if it says it couldn&rsquo;t find the package, '
        're-insert the stick and restart.</p></div>',

        '<div class="secnum"><span class="n">4</span><h2>After installing</h2></div>'
        '<div class="cardgrid" style="margin-top:6px">'
        '<div class="navcard" style="min-height:auto"><div class="nc-t">How do I know it worked?</div>'
        '<div class="nc-d">Press the NAV button three times, or swipe down from the top of the screen, '
        'to reveal the NEMESIS drawer. A Manager-Open command package on a USB works too.</div></div>'
        '<div class="navcard" style="min-height:auto"><div class="nc-t">Want to back out?</div>'
        '<div class="nc-d">There&rsquo;s no Decline button in 1.18.0. Don&rsquo;t put the package on '
        'the stick (or remove it) and restart. If the installer finds no package twice in a row, it '
        'removes itself and restores the factory state.</div></div>'
        '</div>',

        '<div class="admonition tip"><p class="admonition-title">Updating an existing install?</p>'
        '<p>Already on NEMESIS? See <a href="overview.html#updating-nemesis">Updating NEMESIS</a>. '
        'For the full reference, read the <a href="overview.html">Overview</a>.</p></div>',
    ]
    return crumbs("Installation") + "".join(out)


def build():
    if os.path.exists(OUT):
        shutil.rmtree(OUT)
    os.makedirs(OUT)
    shutil.copytree(ASSETS_SRC, os.path.join(OUT, "assets"))

    # pygments CSS (dark, always)
    from pygments.formatters import HtmlFormatter
    css = HtmlFormatter(style="monokai").get_style_defs(".codehilite")
    with open(os.path.join(OUT, "assets", "css", "code.css"), "w") as f:
        f.write(".codehilite{background:transparent}\n" + css)

    search_index = []
    footer_body, _ = render_md(os.path.join(WIKI, "_Footer.md"))
    footer_html = '<footer style="margin-top:46px;padding-top:22px;border-top:1px solid var(--line);color:var(--sub);font-size:13px">%s</footer>' % footer_body

    for key in [k for k in (os.path.splitext(f)[0] for f in os.listdir(WIKI))
                if k and not k.startswith("_")]:
        src = os.path.join(WIKI, key + ".md")
        if not os.path.exists(src) or key in EXCLUDE:
            continue
        body, toc = render_md(src)
        label = NAV_LABEL.get(key, key.replace("-", " "))

        if key == HOME:
            # strip leading "**Own your car...**" lead paragraph; hero carries it
            body = re.sub(r'^\s*<p><strong>Own your car[^<]*</strong></p>', "", body, count=1)
            hero = (
                '<section class="hero">'
                '<h1>Own your car, to its <b>fullest.</b></h1>'
                '<p class="tag">NEMESIS is a Debugging Execution Interface for Android-based '
                'Gen5W head units in Hyundai, Kia and Genesis cars. Install packages and '
                'run privileged commands to add features the stock system never shipped.</p>'
                '<div class="pills"><span class="pill">Release <b>v%s</b></span>'
                '<span class="pill">Android 4.4.2 · API 19</span>'
                '<span class="pill">Telechips TCC803x</span></div>'
                '<div class="btns">'
                '<a class="btn primary" href="install.html">Install NEMESIS</a>'
                '<a class="btn" href="debugging-execution-interface.html">Open the docs</a>'
                '</div></section>'
            ) % VERSION
            screenshot = (
                '<figure class="shot" style="margin:30px 0 8px;max-width:760px">'
                '<a class="frame" href="assets/img/%s"><img src="assets/img/%s" alt="NEMESIS Manager — My Packages"></a>'
                '<figcaption class="cap"><b>NEMESIS Manager 1.18.0</b>'
                '<span>The My Packages screen — the root of the package manager.</span>'
                '</figcaption></figure>'
            ) % (HERO_SHOT, HERO_SHOT)
            full = hero + screenshot + body + pager(HOME)
            out_html = page_shell(label, full, HOME, toc=toc_html(toc),
                                  footer_html=footer_html)
        else:
            full = crumbs(label) + body + pager(key) + ""
            out_html = page_shell(label, full, key, toc=toc_html(toc), footer_html=footer_html)

        with open(os.path.join(OUT, slugfile(key)), "w", encoding="utf-8") as f:
            f.write(out_html)

        search_index.append({
            "title": label if key != HOME else "Overview",
            "url": slugfile(key),
            "headings": [{"id": t["id"], "text": html.unescape(t["name"])}
                         for t in _flatten(toc)],
            "text": strip_tags(body)[:4000],
        })

    # ---- guided install walkthrough ----
    with open(os.path.join(OUT, "install.html"), "w", encoding="utf-8") as f:
        f.write(page_shell("Installation", install_body(), "install",
                           toc=None, footer_html=footer_html))
    search_index.append({
        "title": "Install NEMESIS",
        "url": "install.html",
        "headings": [{"id": "", "text": "Before you start"},
                     {"id": "", "text": "Choose your method"},
                     {"id": "", "text": "Follow the steps"}],
        "text": ("Guided step-by-step walkthrough to install NEMESIS on your Gen5W head unit. "
                 "Prerequisites, Update OTA (Option 1) and USB update (Option 2) methods, "
                 "checklists and verification."),
    })

    # ---- help hub: the full-screen landing page at index.html ----
    hub_cards = [
        ("install.html", "Quick Start",
         "Install NEMESIS on your head unit \u2014 a guided, step-by-step walkthrough.", "install"),
        ("troubleshooting.html", "Troubleshooting & Recovery",
         "Recover a unit that won't boot, fix a bad package, read the logs.", "trouble"),
        ("packages.html", "Packages",
         "Install, build and manage NEMESIS packages.", "packages"),
        ("debugging-execution-interface.html", "Debugging Execution Interface",
         "The interface and CLI once NEMESIS is on the unit.", "dei"),
        ("livepatch.html", "LivePatch",
         "Change stock files and properties without writing /system.", "livepatch"),
        ("phone-projection.html", "Phone Projection",
         "Wired and wireless CarPlay and Android Auto.", "phone"),
    ]
    hcards = "".join(
        '<a class="navcard reveal d%d" href="%s"><span class="nc-num">%d</span><div class="nc-ic">%s</div>'
        '<div class="nc-t">%s</div><div class="nc-d">%s</div>'
        '<span class="nc-go">Read %s</span></a>'
        % (i % 6 + 1, u, i + 1, TOPIC_IC[ic], html.escape(t), html.escape(d), IC_ARROW)
        for i, (u, t, d, ic) in enumerate(hub_cards))
    hub = (
        '<section class="hubhero">'
        '<div class="eyebrow"><span class="pulse"></span>NEMESIS v' + VERSION + ' &middot; Documentation</div>'
        '<h1>How can we <b>help?</b></h1>'
        '<p class="hub-sub">Search the docs, or jump straight to what you need \u2014 install, '
        'troubleshoot, build packages and more.</p>'
        '<div class="hub-search">' + ICON_SEARCH +
        '<input id="hub-search-input" type="text" autocomplete="off" spellcheck="false" '
        'placeholder="Search the docs\u2026" aria-label="Search the documentation">'
        '<div class="results hub-results" id="hub-search-results"></div></div>'
        '<div class="hub-hint">Press <kbd>/</kbd> to search anywhere</div>'
        '<a class="scrollcue" href="#browse">' + IC_CHEVRON + '<span>Browse</span></a>'
        '</section>'
        '<div class="hubbody">'
        '<section class="hubsec" id="browse">'
        '<div class="sec-h"><h2>Jump to a topic</h2>'
        '<a href="overview.html">Full documentation ' + IC_ARROW + '</a></div>'
        '<div class="cardgrid hub-cards">' + hcards + '</div>'
        '</section>'
        '<div class="hub-cta reveal"><div><div class="ct-t">New to NEMESIS?</div>'
        '<div class="ct-s">Start with a guided install, or read what NEMESIS is and how it works.</div></div>'
        '<div class="btns"><a class="btn primary" href="install.html">Install NEMESIS</a>'
        '<a class="btn" href="overview.html">Read the Overview</a></div></div>'
        '<p class="hub-foot">Developed by Gor Mirzoyan &middot; Licensed under the GNU AGPL 3.0</p>'
        '</div>'
    )
    with open(os.path.join(OUT, "index.html"), "w", encoding="utf-8") as f:
        f.write(page_shell("Help", hub, "__hub", toc=None, extra_class="hub",
                           footer_html=""))

    with open(os.path.join(OUT, "search-index.json"), "w", encoding="utf-8") as f:
        json.dump(search_index, f, ensure_ascii=False)

    print("Built %d pages into %s" % (len(search_index), OUT))


def _flatten(tokens):
    out = []
    for t in tokens:
        out.append(t)
        out.extend(_flatten(t.get("children", [])))
    return out


if __name__ == "__main__":
    build()
