package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Where updates and dependencies come from: the stick's list, then the portal. */
final class PkgUpdates {
    static final class Found {
        List<StoreList.Entry> updates = new ArrayList<StoreList.Entry>();
        /** Names of updates the portal has but whose details it did not give. */
        final List<String> unread = new ArrayList<String>();
        boolean onlineFailed;
        /** The portal did not answer. */
        boolean silent;
    }

    /** Updates the last check saw, for the badge on Store and the rows in My Packages.
     *  shortcut: none until a check runs in this process, cache to prefs if the badge must survive a restart. */
    private static volatile List<StoreList.Entry> last = new ArrayList<StoreList.Entry>();
    static volatile int lastCount;

    private PkgUpdates() {
    }

    static void saw(List<StoreList.Entry> updates) {
        last = updates;
        lastCount = updates.size();
    }

    /** An install or uninstall ended: counts again what the last check saw, without asking the Store. */
    static void recount(Map<String, String> have) {
        if (have.isEmpty()) return;
        int n = 0;
        for (StoreList.Entry e : last) if (of(e.id, have.get(e.id)) != null) n++;
        lastCount = n;
    }

    /** id's update, when the last check saw one newer than `have`; one on a stick needs the stick still in. */
    static StoreList.Entry of(String id, String have) {
        for (StoreList.Entry e : last)
            if (e.id.equals(id) && have != null && UpdateRule.compare(e.version, have) > 0
                    && (e.localZip.length() == 0 || new File(e.localZip).exists())) return e;
        return null;
    }

    /** The stick's rows, resolved. Empty when it has no packages. */
    static List<StoreList.Entry> usbRows() {
        Map<String, String> info = Cli.fields(Cli.run("usb-info"));
        List<StoreList.Entry> out = new ArrayList<StoreList.Entry>();
        for (StoreList.Entry e : Catalog.usbRows(info)) {
            try {
                Catalog.resolveUsb(e, info.get("root"));
                out.add(e);
            } catch (IOException t) {
                CrashLog.note("update.log", "stick: " + t);
            }
        }
        return out;
    }

    /** Only packages the catalog shows as newer cost a descriptor request. One that fails leaves that package as
     *  the last check saw it, and no more are asked for when the portal does not answer. */
    private static List<StoreList.Entry> onlineRows(Context c, Found f) throws Exception {
        Map<String, String> have = StoreList.parseInstalled(Cli.run("pkg-list"));
        List<StoreList.Entry> out = new ArrayList<StoreList.Entry>();
        List<StoreList.Entry> rows = Catalog.fetch(c, false);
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
            boolean whole = before != null && before.url.length() + before.localZip.length() > 0;
            if (whole && before.version.equals(e.version)) out.add(before);
            else f.unread.add(e.name);
        }
        return out;
    }

    static Found find(Context c) {
        Found f = new Found();
        List<StoreList.Entry> rows = usbRows();
        try {
            rows.addAll(onlineRows(c, f));
            f.onlineFailed = !f.unread.isEmpty();
        } catch (Throwable t) {
            f.onlineFailed = true;
            f.silent = Portal.silent(t);
            if (!Portal.blocked(t)) CrashLog.note("update.log", "package updates: " + t);
        }
        f.updates = StoreList.updates(rows);
        saw(f.updates);
        return f;
    }

    /** The newest copy of id on the stick, whether or not it fits this unit; null without one. */
    static StoreList.Entry onStick(String id) {
        StoreList.Entry best = null;
        for (StoreList.Entry e : usbRows())
            if (id.equals(e.id) && e.compat != StoreList.UNKNOWN
                    && (best == null || UpdateRule.compare(e.version, best.version) > 0)) best = e;
        return best;
    }

    static void popup(Context c, int count) {
        Intent i = new Intent(c, DialogActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        i.putExtra("nemesis_mode", "pkg_updates");
        i.putExtra("nemesis_count", count);
        c.startActivity(i);
    }

    /** Dependencies, from the stick first. */
    static final class Source implements DepPlan.Source {
        private final Context c;
        private List<StoreList.Entry> usb;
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
            if (usb == null) usb = usbRows();
            StoreList.Entry best = null;
            for (int i = 0; i < usb.size(); i++) {
                StoreList.Entry e = usb.get(i);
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
