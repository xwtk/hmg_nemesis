package com.nemesis.manager;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/** Shortcut drawer settings as key=value lines (on, shortcuts, edge, area, handle, close). Host-tested. */
final class DrawerConfig {
    static final int MAX = 6;
    static final String[] EDGES = {"top", "bottom"};
    static final String[] AREAS = {"center", "left", "right", "full"};
    static final int[] CLOSES = {8, 12, 20, 0};

    boolean on = true;
    final List<String> shortcuts = new ArrayList<String>();
    String edge = "top";
    String area = "center";
    boolean handle;
    int close = 8;

    /** With nothing saved yet (a new install), the defaults and first as the one shortcut. A saved
     *  list is kept, even an empty one. */
    static DrawerConfig load(String saved, String first) {
        DrawerConfig c = parse(saved);
        if (saved == null && first != null) c.add(first);
        return c;
    }

    static DrawerConfig parse(String text) {
        DrawerConfig c = new DrawerConfig();
        if (text == null) return c;
        for (String raw : text.split("\n")) {
            int eq = raw.indexOf('=');
            if (eq <= 0) continue;
            String k = raw.substring(0, eq).trim(), v = raw.substring(eq + 1).trim();
            if (k.equals("on")) c.on = !v.equals("0");
            else if (k.equals("handle")) c.handle = v.equals("1");
            else if (k.equals("edge") && known(EDGES, v)) c.edge = v;
            else if (k.equals("area") && known(AREAS, v)) c.area = v;
            else if (k.equals("close")) {
                for (int s : CLOSES) if (String.valueOf(s).equals(v)) c.close = s;
            } else if (k.equals("shortcuts")) {
                for (String id : v.split(",")) c.add(id.trim());
            }
        }
        return c;
    }

    String format() {
        StringBuilder sb = new StringBuilder();
        sb.append("on=").append(on ? 1 : 0).append("\nshortcuts=");
        for (int i = 0; i < shortcuts.size(); i++) sb.append(i == 0 ? "" : ",").append(shortcuts.get(i));
        sb.append("\nedge=").append(edge).append("\narea=").append(area);
        sb.append("\nhandle=").append(handle ? 1 : 0).append("\nclose=").append(close).append('\n');
        return sb.toString();
    }

    boolean bottom() {
        return "bottom".equals(edge);
    }

    /** False when full, already in, or not a package id. */
    boolean add(String id) {
        if (!validId(id) || shortcuts.contains(id) || shortcuts.size() >= MAX) return false;
        shortcuts.add(id);
        return true;
    }

    /** Moves id by places in the drawer order (up is negative). False when it is not in or is at that end. */
    boolean move(String id, int by) {
        int at = shortcuts.indexOf(id), to = at + by;
        if (at < 0 || by == 0 || to < 0 || to >= shortcuts.size()) return false;
        shortcuts.add(to, shortcuts.remove(at));
        return true;
    }

    /** Unticks the packages that were uninstalled: pkg-list has no line for them and their folder in apps
     *  (native NEMESIS_APPS) is gone. An update keeps both, so an updated package stays. keep (the
     *  Manager's own) and Android apps are not NEMESIS packages. True when one went. */
    boolean drop(Set<String> installed, String keep, File apps) {
        boolean gone = false;
        for (Iterator<String> it = shortcuts.iterator(); it.hasNext();) {
            String id = it.next();
            if (id.equals(keep) || id.startsWith(APP) || installed.contains(id) || new File(apps, id).exists()) continue;
            it.remove();
            gone = true;
        }
        return gone;
    }

    static final File APPS = new File("/data/nemesis/apps");

    /** The ids pkg-list lists, the locked core ones too. null when it gave no line at all: it always lists
     *  NEMESIS's core packages, so that is a failed read (NEMESIS still starting), not a unit with none. */
    static Set<String> installed(String pkgList) {
        Set<String> ids = new HashSet<String>();
        if (pkgList != null) for (String l : pkgList.split("\n")) {
            l = l.trim();
            String[] p = l.split("\\|", -1);
            if (!l.startsWith("nemesis:") && p.length >= 3 && p[0].length() > 0) ids.add(p[0]);
        }
        return ids.isEmpty() ? null : ids;
    }

    /** Before an Android app's package name in the list, as Icons.APP: a NEMESIS id can look the same. */
    static final String APP = "app:";

    /** As native pkg_id_ok, or APP and a package name; also keeps ',' and '\n' out. */
    static boolean validId(String id) {
        if (id != null && id.startsWith(APP)) id = id.substring(APP.length());
        if (id == null || id.length() == 0 || id.length() > 64 || id.charAt(0) == '.' || id.charAt(0) == '-'
                || id.contains("..")) return false;
        for (int i = 0; i < id.length(); i++) {
            char ch = id.charAt(i);
            if (!(ch >= 'a' && ch <= 'z' || ch >= 'A' && ch <= 'Z' || ch >= '0' && ch <= '9' || ch == '.' || ch == '_'
                    || ch == '-')) return false;
        }
        return true;
    }

    private static boolean known(String[] all, String v) {
        for (String s : all) if (s.equals(v)) return true;
        return false;
    }
}
