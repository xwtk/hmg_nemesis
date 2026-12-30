package com.nemesis.manager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Store rows: the USB list file, search, filter and sort. No Android. */
final class StoreList {
    static final int UNKNOWN = 0;
    static final int FULL = 1;
    static final int PARTIAL = 2;
    static final int NONE = 3;

    static final class Entry implements Cloneable {
        Entry copy() {
            try {
                return (Entry) super.clone();
            } catch (CloneNotSupportedException e) {
                throw new IllegalStateException(e);
            }
        }

        String id = "";
        String path = "";
        String name = "";
        String shortDesc = "";
        String published = "";
        /** When its first version came out; as published while the catalog does not say. */
        String added = "";
        String version = "";
        String installed = "";
        boolean isInstalled;
        boolean locked;
        boolean legacy;
        String detailedDesc = "";
        /** What this version changed: one line, "" when the package has none. */
        String changelog = "";
        int compat = UNKNOWN;
        String url = "";
        String sha256 = "";
        String depends = "";
        /** Set for a zip on the stick; such a row needs no download. */
        String localZip = "";
        /** Which file that is (Stick.stamp): another drive can have another one under the same name. */
        String stamp = "";
        /** The os and model lines of the verdict, one per line. */
        String reasons = "";
        /** Metadata 1.2 favicon, extracted by pkg-info; "" for none. */
        String favicon = "";
        /** Zip bytes from the descriptor; -1 when unknown. */
        long size = -1;
        String os = "any";
        String models = "any";
        /** The catalog's icon, downloaded when the row is shown; "" for none. */
        String iconUrl = "";
        /** A catalog without "depends": the verdict waits for the row's descriptor. */
        boolean needsDescriptor;
        /** The catalog's order of what is featured, from 1; 0 for a package that is not. */
        int featured;
        /** How often it was downloaded; 0 when the catalog does not say. */
        long downloads;
        /** Published by someone other than NEMESIS. */
        boolean community;
        /** The catalog says its patches go through LivePatch. */
        boolean livepatch;
        /** The source's address; "" when the package names none. */
        String repository = "";
        /** "1 app, 2 services", from the descriptor. */
        String holds = "";
        /** Installed, with something to open. */
        boolean opens;
    }

    private StoreList() {
    }

    /** New row objects: a load updates its own while the list still shows the others. */
    static List<Entry> copy(List<Entry> rows) {
        List<Entry> out = new ArrayList<Entry>(rows.size());
        for (int i = 0; i < rows.size(); i++) out.add(rows.get(i).copy());
        return out;
    }

    /** [section] key=value text, as the native INI reader takes it. */
    static Map<String, Map<String, String>> parseIni(String text) {
        Map<String, Map<String, String>> out = new HashMap<String, Map<String, String>>();
        Map<String, String> cur = null;
        if (text == null) return out;
        String[] lines = text.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String ln = lines[i].trim();
            if (ln.length() == 0 || ln.charAt(0) == '#' || ln.charAt(0) == ';') continue;
            if (ln.charAt(0) == '[' && ln.indexOf(']') > 0) {
                cur = new HashMap<String, String>();
                out.put(ln.substring(1, ln.indexOf(']')).trim(), cur);
                continue;
            }
            int eq = ln.indexOf('=');
            if (eq <= 0 || cur == null) continue;
            cur.put(ln.substring(0, eq).trim(), value(ln.substring(eq + 1).trim()));
        }
        return out;
    }

    /** NEMESIS.data as ini.c reads it for pkg-launch, which parseIni does not quite do: a section given again adds to
     *  the first, a key's first value counts, a quoted value runs to its closing quote across lines (\" and \\
     *  escaped), an unquoted one is the rest of its line, " #" included. null for an unterminated quote, which
     *  ini.c refuses. */
    static Map<String, Map<String, String>> parseNative(String text) {
        if (text == null) return null;
        Map<String, Map<String, String>> out = new HashMap<String, Map<String, String>>();
        String sec = "";
        int n = text.length(), p = text.startsWith("\uFEFF") ? 1 : 0;
        while (p < n) {
            char c = text.charAt(p);
            if (c == ' ' || c == '\t' || c == '\r' || c == '\n') {
                p++;
                continue;
            }
            int eol = p;
            while (eol < n && text.charAt(eol) != '\n' && text.charAt(eol) != '\r') eol++;
            int eq = text.indexOf('=', p);
            if (c == '#' || c == ';' || c == '[' || eq < 0 || eq > eol) {
                int end = text.indexOf(']', p);
                if (c == '[' && end >= 0 && end < eol) sec = text.substring(p + 1, end).trim();
                p = eol;
                continue;
            }
            String key = text.substring(p, eq).trim(), val;
            for (p = eq + 1; p < eol && (text.charAt(p) == ' ' || text.charAt(p) == '\t'); p++) {
            }
            if (p < eol && text.charAt(p) == '"') {
                StringBuilder v = new StringBuilder();
                for (p++; ; ) {
                    if (p >= n) return null;
                    char q = text.charAt(p++);
                    if (q == '"') break;
                    if (q == '\\' && p < n && (text.charAt(p) == '"' || text.charAt(p) == '\\')) q = text.charAt(p++);
                    else if (q == '\r') {
                        if (p < n && text.charAt(p) == '\n') p++;
                        q = '\n';
                    }
                    v.append(q);
                }
                val = v.toString();
                while (p < n && text.charAt(p) != '\n' && text.charAt(p) != '\r') p++;
            } else {
                val = text.substring(p, eol).trim();
                p = eol;
            }
            if (key.length() == 0) continue;
            Map<String, String> s = out.get(sec);
            if (s == null) out.put(sec, s = new HashMap<String, String>());
            if (!s.containsKey(key)) s.put(key, val);
        }
        return out;
    }

    private static String value(String v) {
        if (v.length() > 0 && v.charAt(0) == '"') {
            int end = v.indexOf('"', 1);
            return end > 0 ? v.substring(1, end) : v.substring(1);
        }
        int hash = v.indexOf(" #");
        return hash >= 0 ? v.substring(0, hash).trim() : v;
    }

    /** A path inside the stick: no leading slash and no "..". */
    static boolean relOk(String p) {
        if (p == null || p.length() == 0 || p.charAt(0) == '/') return false;
        String[] parts = p.split("/");
        for (int i = 0; i < parts.length; i++) {
            if ("..".equals(parts[i])) return false;
        }
        return true;
    }

    /** [package.N] sections of a type=list descriptor, in N order. Bad paths are dropped. */
    static List<Entry> parseList(String text) {
        Map<String, Map<String, String>> ini = parseIni(text);
        List<Entry> out = new ArrayList<Entry>();
        Map<String, String> head = ini.get("nemesis");
        if (head == null || !hasWord(head.get("type"), "list")) return out;
        for (int n = 0; ; n++) {
            Map<String, String> s = ini.get("package." + n);
            if (s == null) break;
            String path = s.get("path");
            if (!relOk(path)) continue;
            Entry e = new Entry();
            e.path = path;
            e.name = or(s.get("name"), path);
            e.shortDesc = or(s.get("short-desc"), "");
            e.published = or(s.get("published"), "");
            out.add(e);
        }
        return out;
    }

    private static boolean hasWord(String list, String word) {
        if (list == null) return false;
        String[] p = list.split("[,\\s]+");
        for (int i = 0; i < p.length; i++) {
            if (word.equals(p[i])) return true;
        }
        return false;
    }

    private static String or(String v, String d) {
        return v == null || v.length() == 0 ? d : v;
    }

    static int compatOf(String name) {
        if ("full".equals(name)) return FULL;
        if ("partial".equals(name)) return PARTIAL;
        if ("incompatible".equals(name)) return NONE;
        return UNKNOWN;
    }

    /** A 1.0 descriptor declares no OS or car, so its "full" says nothing: never show it green. */
    static boolean isLegacy(String descriptor) {
        return descriptor != null && descriptor.length() > 0 && UpdateRule.compare(descriptor, "1.1") < 0;
    }

    /** The colour a row gets. Stays listed by default, unlike a real PARTIAL. */
    static int shade(Entry e) {
        return e.legacy && e.compat == FULL ? PARTIAL : e.compat;
    }

    /** Why the unit did not match, readable, from pkg-info or compat-check output. */
    static String reasons(String out) {
        StringBuilder sb = new StringBuilder();
        String[] lines = out == null ? new String[0] : out.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String ln = lines[i].trim();
            String text = ln.startsWith("os ") ? reason(ln.substring(3), "Made for software ", ". This unit runs ", "Software ")
                    : ln.startsWith("model ") ? reason(ln.substring(6), "Made for ", ". This car is ", "Car model ") : null;
            if (text == null) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(text);
        }
        return sb.toString();
    }

    /** In pkg-info's word on a zip that it does not take: what is wrong in its NEMESIS.data. Null for any other reason. */
    static String invalid(String said) {
        String is = "invalid package metadata: ";
        return said == null || !said.startsWith(is) || said.equals(is + "no NEMESIS.data") ? null : said.substring(is.length());
    }

    /** "X not in Y" (meta.c) as "Made for Y. This unit runs X."; any other wording as it came. */
    private static String reason(String rest, String made, String has, String plain) {
        int at = rest.indexOf(" not in ");
        if (at <= 0) return plain + rest;
        return made + rest.substring(at + 8).trim().replace(",", ", ").replace(",  ", ", ") + has + rest.substring(0, at) + ".";
    }

    private static final Map<String, String> NAMES = new HashMap<String, String>();

    /** Names the catalog and pkg-list gave, for a details page that lists ids. */
    static synchronized void rememberName(String id, String name) {
        if (id != null && id.length() > 0 && name != null && name.length() > 0) NAMES.put(id, name);
    }

    static synchronized String nameOf(String id) {
        String n = NAMES.get(id);
        return n == null ? id : n;
    }

    /** Reverses nemesis pkg-list percent-encoding (%25 %7C %0A %0D). Here so the host test has it. */
    static String unescape(String s) {
        if (s.indexOf('%') < 0) return s;
        StringBuilder sb = new StringBuilder(s.length());
        for (int k = 0; k < s.length(); k++) {
            char c = s.charAt(k);
            if (c == '%' && k + 2 < s.length()) {
                try {
                    sb.append((char) Integer.parseInt(s.substring(k + 1, k + 3), 16));
                    k += 2;
                    continue;
                } catch (NumberFormatException ignored) {
                }
            }
            sb.append(c);
        }
        return sb.toString();
    }

    /** In a line of pkg-list: installed, but its files are missing or cannot be read. */
    static boolean damaged(String[] f) {
        return f.length > 7 && "1".equals(f[7].trim());
    }

    /** id to package-version from pkg-list: id|name|locked|types|package-version|short-desc|favicon|damaged. */
    static Map<String, String> parseInstalled(String text) {
        Map<String, String> out = new HashMap<String, String>();
        String[] lines = text == null ? new String[0] : text.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String[] f = lines[i].split("\\|", -1);
            if (f.length >= 5 && f[0].trim().length() > 0) out.put(f[0].trim(), f[4].trim());
        }
        return out;
    }

    /** What is installed, onto rows that did not come from pkg-info: pkg-list's lines (see parseInstalled). */
    static void applyInstalled(List<Entry> rows, String pkgList) {
        Map<String, String[]> have = new HashMap<String, String[]>();
        String[] lines = pkgList == null ? new String[0] : pkgList.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String[] f = lines[i].split("\\|", -1);
            if (f.length >= 5 && f[0].trim().length() > 0) {
                have.put(f[0].trim(), f);
                rememberName(f[0].trim(), unescape(f[1].trim()));
            }
        }
        for (int i = 0; i < rows.size(); i++) {
            Entry e = rows.get(i);
            String[] f = have.get(e.id);
            // To be installed again, which repairs it
            if (f != null && damaged(f)) f = null;
            e.isInstalled = f != null;
            e.installed = f == null ? "" : f[4].trim();
            e.locked = f != null && "1".equals(f[2]);
            e.opens = f != null && hasWord(f[3], "application");
            e.favicon = f != null && f.length >= 7 ? f[6].trim() : "";
        }
    }

    /** The file for `nemesis compat-batch -f`: one os, models, depends line per row. Not arguments:
     *  the Manager's calls go through the root daemon, which takes 32 of them. */
    static String batchText(List<Entry> rows) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            Entry e = rows.get(i);
            sb.append(oneLine(e.os)).append('\t').append(oneLine(e.models)).append('\t')
                    .append(oneLine(e.depends)).append('\n');
        }
        return sb.toString();
    }

    private static String oneLine(String s) {
        return s == null ? "" : s.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ');
    }

    /** compat-batch output, one "--"-ended block per row. Rows without a block keep what they had. */
    static void applyVerdicts(List<Entry> rows, String out) {
        StringBuilder block = new StringBuilder();
        String[] lines = out == null ? new String[0] : out.split("\n");
        int n = 0;
        for (int i = 0; i < lines.length && n < rows.size(); i++) {
            if (!"--".equals(lines[i])) {
                block.append(lines[i]).append('\n');
                continue;
            }
            String text = block.toString();
            block.setLength(0);
            Entry e = rows.get(n++);
            int end = text.indexOf('\n');
            e.compat = text.startsWith("compat=") ? compatOf(text.substring(7, end).trim()) : UNKNOWN;
            e.reasons = reasons(text);
        }
    }

    /** The one rule for "this row updates an installed package": the Store's marker, its badge and Package Manager. */
    static boolean isUpdate(Entry e) {
        return e.isInstalled && e.compat != NONE && against(e, e.installed) > 0;
    }

    /** Over 0 when e is newer than the installed version have, under 0 when older; 0 also while that does not count:
     *  NEMESIS's own, or not known yet whether this unit can run it. */
    static int against(Entry e, String have) {
        return e.locked || e.compat == UNKNOWN || e.version.length() == 0 ? 0 : UpdateRule.compare(e.version, have);
    }

    /** The row a package would be updated from: the newest of each id. */
    static List<Entry> updates(List<Entry> rows) {
        Map<String, Entry> best = new java.util.LinkedHashMap<String, Entry>();
        for (int i = 0; i < rows.size(); i++) {
            Entry e = rows.get(i);
            if (!isUpdate(e)) continue;
            Entry had = best.get(e.id);
            if (had == null || UpdateRule.compare(e.version, had.version) > 0) best.put(e.id, e);
        }
        return new ArrayList<Entry>(best.values());
    }

    /** Whether a and b are one file. The car has a USB drive at the first of these places, and at the other as well a
     *  moment later. */
    static boolean sameFile(String a, String b) {
        return shown(a).equals(shown(b));
    }

    /** Path at the second of them, the one this app can read. */
    static String shown(String path) {
        String at = "/mnt/media_rw/";
        return path.startsWith(at) ? "/storage/" + path.substring(at.length()) : path;
    }

    /** How many packages are not installed and fit this unit, without those of busy. */
    static int fresh(List<Entry> rows, Set<String> busy) {
        Set<String> ids = new HashSet<String>();
        for (Entry e : rows)
            if (!e.isInstalled && e.compat != NONE && e.compat != UNKNOWN && !busy.contains(e.id)) ids.add(e.id);
        return ids.size();
    }

    /** The row that updates id to this very version, also with a newer one beside it; null without one. */
    static Entry sameUpdate(List<Entry> rows, String id, String version) {
        for (Entry e : rows)
            if (e.id.equals(id) && isUpdate(e) && UpdateRule.compare(e.version, version) == 0) return e;
        return null;
    }

    /** Featured by the catalog, NEMESIS's own when it marks none, and under New and Recently updated each: at most
     *  this many. */
    private static final int PICKS = 6, OWN = 4, NEW = 4;

    /** What Featured, New and Recently updated choose from, newest first: what this unit can run, and not what shown
     *  has, the ids above them. */
    private static List<Entry> fitting(List<Entry> all, Set<String> shown) {
        List<Entry> out = new ArrayList<Entry>();
        for (Entry e : view(all, "", false, NEWEST)) if (!e.locked && !shown.contains(e.id)) out.add(e);
        return out;
    }

    /** What the catalog marks, in its order. One that marks none has NEMESIS's own packages here, newest first. */
    static List<Entry> featured(List<Entry> all, Set<String> shown) {
        List<Entry> out = new ArrayList<Entry>();
        boolean marked = false;
        for (Entry e : all) marked |= e.featured > 0;
        for (Entry e : fitting(all, shown)) if (marked ? e.featured > 0 : !e.community) out.add(e);
        if (!marked) return first(out, OWN);
        Collections.sort(out, new Comparator<Entry>() {
            public int compare(Entry a, Entry b) {
                return a.featured - b.featured;
            }
        });
        return first(out, PICKS);
    }

    /** 982, 1k, 1.1k, 15.2k, 2.3M: rounded down. */
    static String count(long n) {
        if (n < 1000) return String.valueOf(n);
        boolean big = n >= 1000000;
        long tenths = n / (big ? 100000 : 100);
        return tenths / 10 + (tenths % 10 == 0 ? "" : "." + tenths % 10) + (big ? "M" : "k");
    }

    /** The catalog counts downloads: there is something to sort by. */
    static boolean counted(List<Entry> all) {
        for (Entry e : all) if (e.downloads > 0) return true;
        return false;
    }

    /** What came to the Store last. By published alone, an update makes a package new again. */
    static List<Entry> newest(List<Entry> all, Set<String> shown) {
        List<Entry> out = fitting(all, shown);
        Collections.sort(out, new Comparator<Entry>() {
            public int compare(Entry a, Entry b) {
                return b.added.compareTo(a.added);
            }
        });
        return first(out, NEW);
    }

    /** What got a new version last, of what was in the Store before it. None while the catalog does not say since
     *  when a package is there. */
    static List<Entry> updated(List<Entry> all, Set<String> shown) {
        List<Entry> out = new ArrayList<Entry>();
        for (Entry e : fitting(all, shown)) if (e.published.compareTo(e.added) > 0) out.add(e);
        return first(out, NEW);
    }

    private static List<Entry> first(List<Entry> rows, int n) {
        return rows.size() > n ? rows.subList(0, n) : rows;
    }

    static List<Entry> without(List<Entry> rows, Set<String> ids) {
        List<Entry> out = new ArrayList<Entry>();
        for (Entry e : rows) if (!ids.contains(e.id)) out.add(e);
        return out;
    }

    static boolean matches(Entry e, String query) {
        if (query == null || query.trim().length() == 0) return true;
        String q = query.trim().toLowerCase(Locale.US);
        return e.name.toLowerCase(Locale.US).contains(q)
                || e.shortDesc.toLowerCase(Locale.US).contains(q)
                || e.id.toLowerCase(Locale.US).contains(q);
    }

    /** Rows hidden by the default filter: known and not fully compatible. */
    static int hiddenCount(List<Entry> all) {
        int n = 0;
        for (int i = 0; i < all.size(); i++) {
            int c = all.get(i).compat;
            if (c == PARTIAL || c == NONE) n++;
        }
        return n;
    }

    /** The orders of the list. By downloads, those with as many go by date, and by date those of one time by name. */
    static final int NEWEST = 0, OLDEST = 1, AZ = 2, ZA = 3, MOST = 4, FEWEST = 5;

    static List<Entry> view(List<Entry> all, String query, boolean showAll, final int order) {
        List<Entry> out = new ArrayList<Entry>();
        for (int i = 0; i < all.size(); i++) {
            Entry e = all.get(i);
            if (!matches(e, query)) continue;
            if (!showAll && (e.compat == PARTIAL || e.compat == NONE)) continue;
            out.add(e);
        }
        Collections.sort(out, new Comparator<Entry>() {
            public int compare(Entry a, Entry b) {
                int r = order == MOST ? Long.compare(b.downloads, a.downloads)
                        : order == FEWEST ? Long.compare(a.downloads, b.downloads) : 0;
                if (r == 0 && order != AZ && order != ZA) {
                    r = order == OLDEST ? a.published.compareTo(b.published) : b.published.compareTo(a.published);
                }
                if (r != 0) return r;
                r = a.name.compareToIgnoreCase(b.name);
                return order == ZA ? -r : r;
            }
        });
        return out;
    }
}
