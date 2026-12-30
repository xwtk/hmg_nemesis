package com.nemesis.manager;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Shortcut drawer settings as key=value lines (on, shortcuts, edge, area, handle, close). Host-tested. */
final class DrawerConfig {
    static final int MAX = 6;
    static final String[] EDGES = {"top", "bottom"};
    static final String[] AREAS = {"left", "center", "right", "full"};
    static final int[] CLOSES = {8, 12, 20, 0};

    boolean on = true;
    final List<String> shortcuts = new ArrayList<String>();
    String edge = "top";
    String area = "center";
    boolean handle;
    int close = 8;

    /** null, nothing saved yet: the defaults, without a shortcut. */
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

    /** Whether id is listed among what is not in the drawer. twins: an Android app to the package whose shortcut opens
     *  it too. Of such a pair only the package is, and not it either while the app is ticked. */
    boolean offers(String id, Map<String, String> twins) {
        if (shortcuts.contains(id) || twins.containsKey(id)) return false;
        for (Map.Entry<String, String> t : twins.entrySet())
            if (t.getValue().equals(id) && shortcuts.contains(t.getKey())) return false;
        return true;
    }

    /** The Android apps whose screens a package's shortcut opens, from its NEMESIS.data as pkg-launch reads it: the
     *  app's package name to the screen, "" for its main one. */
    static Map<String, String> screens(Map<String, Map<String, String>> ini) {
        Map<String, String> out = new LinkedHashMap<String, String>();
        for (int n = 0; n < SECTIONS; n++) {
            Map<String, String> app = ini.get("app." + n);
            if (app == null) continue;
            String comp = app.get("component"), pkg = app.get("package");
            if (given(comp) && comp.indexOf('/') > 0) out.put(comp.substring(0, comp.indexOf('/')), comp);
            else if (!given(comp) && given(pkg)) out.put(pkg, "");
        }
        return out;
    }

    /** Whether the shortcut also runs what may open any app: a script, or an instance service. */
    static boolean runs(Map<String, Map<String, String>> ini) {
        for (int n = 0; n < SECTIONS; n++) {
            Map<String, String> app = ini.get("app." + n), svc = ini.get("service." + n);
            if (app != null && "sh".equals(app.get("kind")) && given(app.get("path")) && !given(app.get("component"))
                    && !given(app.get("package"))) return true;
            if (svc != null && "instance".equals(svc.get("kind")) && given(svc.get("name"))) return true;
        }
        return false;
    }

    /** The apk files the package has installed without naming their apps: only what it runs can open those. */
    static List<String> unnamed(Map<String, Map<String, String>> ini) {
        List<String> out = new ArrayList<String>();
        for (int n = 0; n < SECTIONS; n++) {
            Map<String, String> app = ini.get("app." + n);
            if (app != null && "apk".equals(app.get("kind")) && given(app.get("path")) && !given(app.get("component"))
                    && !given(app.get("package"))) out.add(app.get("path"));
        }
        return out;
    }

    /** As many [app.N] and [service.N] as native reads. */
    private static final int SECTIONS = 32;

    private static boolean given(String v) {
        return v != null && v.length() > 0;
    }

    /** Moves id by places in the drawer order (up is negative). False when it is not in or is at that end. */
    boolean move(String id, int by) {
        int at = shortcuts.indexOf(id), to = at + by;
        if (at < 0 || by == 0 || to < 0 || to >= shortcuts.size()) return false;
        shortcuts.add(to, shortcuts.remove(at));
        return true;
    }

    /** Of ticked, those that look uninstalled: a package that pkg-list has no line for and whose folder in apps
     *  (native NEMESIS_APPS) is gone, and an Android app not in known (the ticked apps Android knows). An update
     *  keeps a package's line, so an updated package stays. known is null when no app can be judged (package
     *  work unfinished), so every app stays. */
    static Set<String> gone(List<String> ticked, Set<String> installed, Set<String> known, File apps) {
        Set<String> out = new LinkedHashSet<String>();
        for (String id : ticked) {
            if (id.startsWith(APP) ? known != null && !known.contains(id)
                    : !installed.contains(id) && !new File(apps, id).exists())
                out.add(id);
        }
        return out;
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
