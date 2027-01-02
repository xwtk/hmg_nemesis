package com.nemesis.manager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** One answer of pkg-list, never changed: a line for each package, id|name|locked|types|package-version|short-desc|favicon|
 *  damaged, its texts percent-encoded. No Android here. */
final class PkgList {
    static final class Pkg {
        final String id, name, version, shortDesc, favicon;
        /** locked: one of NEMESIS's own; app: it has something to open; damaged: its files are missing or cannot be read. */
        final boolean locked, app, damaged;
        /** All of that as it came: the same as long as nothing about the package has changed. */
        final String line;

        private Pkg(String line, String[] f) {
            this.line = line;
            id = f[0].trim();
            name = f[1].trim().length() > 0 ? StoreList.unescape(f[1].trim()) : id;
            locked = "1".equals(f[2]);
            app = f.length > 3 && Arrays.asList(f[3].split("[,\\s]+")).contains("application");
            version = at(f, 4);
            shortDesc = StoreList.unescape(at(f, 5));
            favicon = at(f, 6);
            damaged = "1".equals(at(f, 7));
        }

        private static String at(String[] f, int i) {
            return f.length > i ? f[i].trim() : "";
        }
    }

    static final PkgList NONE = new PkgList("");
    final String text;
    /** What the user installed, in pkg-list's order: NEMESIS's own stay hidden. */
    final List<Pkg> shown;
    private final Map<String, Pkg> all = new LinkedHashMap<String, Pkg>();

    PkgList(String text) {
        this.text = text == null ? "" : text;
        List<Pkg> own = new ArrayList<Pkg>();
        for (String line : this.text.split("\n")) {
            line = line.trim();
            String[] f = line.split("\\|", -1);
            if (f.length < 3 || f[0].trim().length() == 0 || line.startsWith("nemesis:")) continue;
            Pkg p = new Pkg(line, f);
            all.put(p.id, p);
            if (!p.locked) own.add(p);
        }
        shown = Collections.unmodifiableList(own);
    }

    /** Not an answer: those always have NEMESIS's own. */
    boolean empty() {
        return all.isEmpty();
    }

    /** NEMESIS's own too. */
    Set<String> ids() {
        return Collections.unmodifiableSet(all.keySet());
    }

    /** id's, or null when it is not installed. */
    Pkg of(String id) {
        return all.get(id);
    }

    /** The same, but null for NEMESIS's own: they have no page. */
    Pkg shown(String id) {
        Pkg p = all.get(id);
        return p == null || p.locked ? null : p;
    }

    /** null when it is not installed. */
    String version(String id) {
        Pkg p = all.get(id);
        return p == null ? null : p.version;
    }

    /** Those with something to open, as {id, name, favicon}: what the shortcut drawer can hold. */
    List<String[]> withApp() {
        List<String[]> out = new ArrayList<String[]>();
        for (Pkg p : shown) if (p.app) out.add(new String[] {p.id, p.name, p.favicon});
        return out;
    }

    /** What is installed, onto rows of the Store or of a USB drive. icons: also its picture, in place of the row's own. */
    void onto(List<StoreList.Entry> rows, boolean icons) {
        for (StoreList.Entry e : rows) {
            Pkg p = all.get(e.id);
            // To be installed again, which repairs it
            if (p != null && p.damaged) p = null;
            e.isInstalled = p != null;
            e.installed = p == null ? "" : p.version;
            e.locked = p != null && p.locked;
            e.opens = p != null && p.app;
            if (icons) e.favicon = p == null ? "" : p.favicon;
        }
    }

    /** By what they say. */
    @Override
    public boolean equals(Object o) {
        return o instanceof PkgList && ((PkgList) o).text.equals(text);
    }

    @Override
    public int hashCode() {
        return text.hashCode();
    }
}
