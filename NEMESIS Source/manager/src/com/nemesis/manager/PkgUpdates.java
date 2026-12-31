package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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
    /** What that check went by (basis); null when it did not get all of them. */
    private static volatile String checked;
    /** check() is running, and was asked for again meanwhile. On the main thread. */
    static boolean finding;
    private static boolean again;
    /** What was installed at the last follow(). */
    private static PkgList followed;

    private PkgUpdates() {
    }

    /** Those the Store shows. One whose details were read stays as it is: the Store's list alone has no address. */
    static synchronized void saw(List<StoreList.Entry> updates) {
        List<StoreList.Entry> out = new ArrayList<StoreList.Entry>();
        for (StoreList.Entry e : updates) {
            StoreList.Entry had = read(e.id, e.version);
            if (had == null) checked = null;
            out.add(had == null ? e : had);
        }
        last = out;
        Watch.tell();
    }

    /** Those of them that are not installed yet. */
    static List<StoreList.Entry> left() {
        PkgList now = Installed.now();
        List<StoreList.Entry> out = new ArrayList<StoreList.Entry>();
        for (StoreList.Entry e : last) if (of(e.id, now.version(e.id)) != null) out.add(e);
        return out;
    }

    /** id's update in the Store, when the last check saw one newer than `have`. */
    static StoreList.Entry of(String id, String have) {
        for (StoreList.Entry e : last)
            if (e.id.equals(id) && have != null && UpdateRule.compare(e.version, have) > 0) return e;
        return null;
    }

    /** The last check's one of this version, with its details; null without. */
    private static StoreList.Entry read(String id, String version) {
        for (StoreList.Entry e : last) if (e.id.equals(id) && e.version.equals(version) && e.url.length() > 0) return e;
        return null;
    }

    /** Only packages the catalog shows as newer than in have cost a descriptor request. One that fails leaves that package
     *  as the last check saw it, and no more are asked for when the portal does not answer. */
    private static List<StoreList.Entry> onlineRows(Context c, PkgList have, Found f) throws Exception {
        List<StoreList.Entry> out = new ArrayList<StoreList.Entry>();
        List<StoreList.Entry> rows = Catalog.fetch(c, false);
        Catalog.fill(c);
        for (int i = 0; i < rows.size(); i++) {
            StoreList.Entry e = rows.get(i);
            String v = have.version(e.id);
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
            StoreList.Entry before = read(e.id, e.version);
            if (before != null) out.add(before);
            else f.onlineFailed = true;
        }
        return out;
    }

    /** Asks the portal: not on the main thread. */
    static Found find(Context c) {
        Found f = new Found();
        List<StoreList.Entry> rows = new ArrayList<StoreList.Entry>();
        PkgList got = Installed.get(), have = got == null ? Installed.now() : got;
        try {
            rows.addAll(onlineRows(c, have, f));
        } catch (Throwable t) {
            f.onlineFailed = true;
            f.silent = Portal.silent(t);
            if (!Portal.blocked(t)) CrashLog.note("update.log", "package updates: " + t);
        }
        f.updates = StoreList.updates(rows);
        synchronized (PkgUpdates.class) {
            last = f.updates;
            checked = f.onlineFailed ? null : basis(got);
        }
        // The Store can take long: what went in meanwhile is no update any more.
        Installed.get();
        Watch.tell();
        return f;
    }

    /** What is installed, and the Store's list; null when one of them is to be asked for again. */
    private static String basis(PkgList have) {
        return have == null || Catalog.noAnswer || Catalog.old() ? null : Catalog.takenAt() + "\n" + have.text;
    }

    /** The same for the pages, unless nothing it goes by has changed since the last one. On the main thread: one at a time,
     *  and once more after it when asked meanwhile. */
    static void check(Context c) {
        again = finding;
        if (finding) return;
        finding = true;
        final Context app = c.getApplicationContext();
        Page.background(new Runnable() {
            public void run() {
                try {
                    String now = basis(Installed.get());
                    if (now == null || !now.equals(checked)) find(app);
                } finally {
                    Watch.MAIN.post(new Runnable() {
                        public void run() {
                            finding = false;
                            if (again) check(app);
                        }
                    });
                }
            }
        });
    }

    /** With each look: an older version that has gone in has an update at once, not only at the next visit. */
    static void follow(Context c) {
        PkgList now = Installed.now(), was = followed;
        if (now == was || !Installed.known() || Queue.busy(Unit.jobs)) return;
        followed = now;
        List<StoreList.Entry> rows = Catalog.last();
        if (was != null && rows != null && StoreList.unseen(rows, now, last)) check(c);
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
