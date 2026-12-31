package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/** The Store's updates, and where dependencies come from: a USB drive (Stick), then the portal. */
final class PkgUpdates {
    static final class Found {
        List<StoreList.Entry> updates = new ArrayList<StoreList.Entry>();
        /** There may be more: the portal did not give its list, or the details of one. */
        boolean onlineFailed;
        /** The portal did not answer. */
        boolean silent;
    }

    /** Updates the last check saw in the Store, for its badge and the rows in My Packages.
     *  shortcut: none until a check runs in this process, cache to prefs if the badge must survive a restart. */
    private static volatile List<StoreList.Entry> last = new ArrayList<StoreList.Entry>();
    /** Those of them that are not installed yet. */
    static volatile List<StoreList.Entry> left = last;
    /** What is installed, id to version, and which asking told so. */
    private static Map<String, String> have = new HashMap<String, String>();
    private static int told;
    private static final AtomicInteger ASKED = new AtomicInteger();

    private PkgUpdates() {
    }

    static synchronized void saw(List<StoreList.Entry> updates) {
        last = updates;
        left = updates;
        Watch.tell();
    }

    /** A number for the pkg-list that is asked for next: an answer never takes the place of a later one. */
    static int ask() {
        return ASKED.incrementAndGet();
    }

    /** An install or uninstall ended, and this is pkg-list since, asked for as n: counts again what the last check saw,
     *  without asking the Store, and what a USB drive has. Not on the main thread. */
    static void recount(int n, String pkgList) {
        Map<String, String> now = StoreList.parseInstalled(pkgList);
        if (now.isEmpty()) return;
        count(n, now, null);
        Stick.installed(n, pkgList);
    }

    /** updates: a new check's; null for the last one's. */
    private static synchronized void count(int n, Map<String, String> now, List<StoreList.Entry> updates) {
        if (updates != null) last = updates;
        if (n > told) {
            told = n;
            have = now;
        }
        List<StoreList.Entry> out = new ArrayList<StoreList.Entry>();
        for (StoreList.Entry e : last) if (of(e.id, have.get(e.id)) != null) out.add(e);
        left = out;
        Watch.tell();
    }

    /** id's update in the Store, when the last check saw one newer than `have`. */
    static StoreList.Entry of(String id, String have) {
        for (StoreList.Entry e : last)
            if (e.id.equals(id) && have != null && UpdateRule.compare(e.version, have) > 0) return e;
        return null;
    }

    /** Only packages the catalog shows as newer cost a descriptor request. One that fails leaves that package as
     *  the last check saw it, and no more are asked for when the portal does not answer. */
    private static List<StoreList.Entry> onlineRows(Context c, Found f) throws Exception {
        Map<String, String> have = StoreList.parseInstalled(Cli.run("pkg-list"));
        List<StoreList.Entry> out = new ArrayList<StoreList.Entry>();
        List<StoreList.Entry> rows = Catalog.fetch(c, false);
        Catalog.fill(c);
        for (int i = 0; i < rows.size(); i++) {
            StoreList.Entry e = rows.get(i);
            String v = have.get(e.id);
            if (v == null || UpdateRule.compare(e.version, v) <= 0) continue;
            if (!f.silent) {
                try {
                    Catalog.resolveOnline(c, e);
                    out.add(e);
                    continue;
                } catch (Exception t) {
                    f.silent = Portal.silent(t);
                    CrashLog.note("update.log", "package update " + e.id + ": " + t);
                }
            }
            StoreList.Entry before = of(e.id, v);
            // The Store's list alone has no address to get it from.
            boolean whole = before != null && before.url.length() > 0;
            if (whole && before.version.equals(e.version)) out.add(before);
            else f.onlineFailed = true;
        }
        return out;
    }

    /** Asks the portal: not on the main thread. */
    static Found find(Context c) {
        Found f = new Found();
        List<StoreList.Entry> rows = new ArrayList<StoreList.Entry>();
        try {
            rows.addAll(onlineRows(c, f));
        } catch (Throwable t) {
            f.onlineFailed = true;
            f.silent = Portal.silent(t);
            if (!Portal.blocked(t)) CrashLog.note("update.log", "package updates: " + t);
        }
        f.updates = StoreList.updates(rows);
        // The Store can take long: what went in meanwhile is no update any more.
        int n = ask();
        Map<String, String> now = StoreList.parseInstalled(Cli.run("pkg-list"));
        if (now.isEmpty()) saw(f.updates);
        else count(n, now, f.updates);
        return f;
    }

    /** usb: they are on a USB drive, and View shows them there; fresh: packages that are not installed, not updates. */
    static void popup(Context c, int count, boolean usb, boolean fresh) {
        Intent i = new Intent(c, DialogActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        i.putExtra("nemesis_mode", "pkg_updates");
        i.putExtra("nemesis_count", count);
        i.putExtra("nemesis_usb", usb);
        i.putExtra("nemesis_new", fresh);
        c.startActivity(i);
    }

    /** Dependencies, from a USB drive first. */
    static final class Source implements DepPlan.Source {
        private final Context c;
        /** The portal did not answer: it is not asked again. */
        boolean offline;

        Source(Context c) {
            this.c = c;
        }

        public String installed(String id) {
            Map<String, String> m = Cli.fields(Cli.run("pkg-info", id));
            if (!Catalog.whole(m)) return null;
            String v = m.get("installed-version");
            return v == null ? "" : v;
        }

        public StoreList.Entry find(String id, String spec) {
            StoreList.Entry best = null;
            for (StoreList.Entry e : Stick.read().rows) {
                if (!id.equals(e.id) || !usable(e, spec)) continue;
                if (best == null || UpdateRule.compare(e.version, best.version) > 0) best = e;
            }
            if (best != null || offline) return best;
            try {
                StoreList.Entry e = new StoreList.Entry();
                e.id = id;
                Catalog.resolveOnline(c, e);
                return usable(e, spec) ? e : null;
            } catch (Throwable t) {
                CrashLog.note("update.log", "dependency " + id + ": " + t);
                offline = Portal.silent(t);
                return null;
            }
        }
    }

    private static boolean usable(StoreList.Entry e, String spec) {
        return e.compat != StoreList.NONE && e.compat != StoreList.UNKNOWN
                && UpdateRule.specMatch(spec, e.version);
    }
}
