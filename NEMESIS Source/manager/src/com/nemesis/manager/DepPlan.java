package com.nemesis.manager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** What must happen before a package with this depends= can install. No Android. */
final class DepPlan {
    interface Source {
        /** Installed version, "" when it has none; null when not installed. */
        String installed(String id);

        /** A row that can be installed and satisfies spec, or null. */
        StoreList.Entry find(String id, String spec);
    }

    /** To install or update, dependencies before what needs them. */
    final List<StoreList.Entry> steps = new ArrayList<StoreList.Entry>();
    /** Bullet text of dependencies no Store has. */
    final List<String> missing = new ArrayList<String>();
    /** Ids of installed packages named with a ! in depends=. */
    final List<String> conflicts = new ArrayList<String>();

    private final Source source;
    private final Set<String> seen = new HashSet<String>();

    private DepPlan(Source source) {
        this.source = source;
    }

    static DepPlan of(String self, String depends, Source source) {
        DepPlan p = new DepPlan(source);
        p.seen.add(self);
        p.walk(depends);
        return p;
    }

    private void walk(String depends) {
        String[] items = depends == null ? new String[0] : depends.split(",");
        for (int i = 0; i < items.length; i++) {
            String item = items[i].trim();
            if (item.length() == 0) continue;
            boolean bang = item.charAt(0) == '!';
            if (bang) item = item.substring(1).trim();
            int at = item.indexOf('@');
            String id = (at < 0 ? item : item.substring(0, at)).trim();
            String spec = at < 0 ? "any" : item.substring(at + 1).trim();
            String have = source.installed(id);
            if (bang) {
                if (have != null && UpdateRule.specMatch(spec, have) && !conflicts.contains(id)) conflicts.add(id);
                continue;
            }
            if (have != null && UpdateRule.specMatch(spec, have)) continue;
            if (!seen.add(id)) continue;
            StoreList.Entry e = source.find(id, spec);
            if (e == null) {
                missing.add(describe(id, spec, have));
                continue;
            }
            walk(e.depends);
            steps.add(e);
        }
    }

    /** Update All's groups: one with a package that another needs goes before it, also when the installed version of that
     *  would do. Otherwise they stay as they are. */
    static void order(List<List<StoreList.Entry>> groups) {
        List<List<StoreList.Entry>> out = new ArrayList<List<StoreList.Entry>>();
        Set<List<StoreList.Entry>> put = new HashSet<List<StoreList.Entry>>();
        for (List<StoreList.Entry> g : groups) put(g, groups, put, out);
        groups.clear();
        groups.addAll(out);
    }

    private static void put(List<StoreList.Entry> g, List<List<StoreList.Entry>> all, Set<List<StoreList.Entry>> put,
                            List<List<StoreList.Entry>> out) {
        if (!put.add(g)) return;
        for (StoreList.Entry e : g) {
            List<String> needs = needs(e.depends);
            for (List<StoreList.Entry> other : all)
                for (StoreList.Entry o : other) if (needs.contains(o.id)) put(other, all, put, out);
        }
        out.add(g);
    }

    /** Ids depends= needs installed, without its ! conflicts. */
    static List<String> needs(String depends) {
        List<String> ids = new ArrayList<String>();
        String[] items = depends == null ? new String[0] : depends.split(",");
        for (int i = 0; i < items.length; i++) {
            String item = items[i].trim();
            if (item.length() == 0 || item.charAt(0) == '!') continue;
            int at = item.indexOf('@');
            ids.add((at < 0 ? item : item.substring(0, at)).trim());
        }
        return ids;
    }

    /** Names in the "conflict <id>|<name>" lines of native output, without those of leaving. */
    static List<String> excluding(String out, Set<String> leaving) {
        List<String> names = new ArrayList<String>();
        for (String line : (out == null ? "" : out).split("\n")) {
            if (!line.startsWith("conflict ")) continue;
            String[] f = line.substring(9).trim().split("\\|", 2);
            if (!leaving.contains(f[0])) names.add(f.length > 1 && f[1].length() > 0 ? f[1] : f[0]);
        }
        return names;
    }

    private static String describe(String id, String spec, String have) {
        if (have != null) return id + " (have " + (have.length() > 0 ? have : "no version") + ", need " + spec + ")";
        return "any".equals(spec) ? id : id + " (need " + spec + ")";
    }

    /** One bullet text per dep-missing or dep-version line of native output. */
    static List<String> unmet(String out) {
        List<String> l = new ArrayList<String>();
        String[] lines = out == null ? new String[0] : out.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String[] f = lines[i].trim().split(" ");
            if (f.length >= 2 && "dep-missing".equals(f[0])) {
                l.add(f[1]);
            } else if (f.length >= 6 && "dep-version".equals(f[0])) {
                l.add(describe(f[1], f[5], "unknown".equals(f[3]) ? "" : f[3]));
            }
        }
        return l;
    }
}
