package com.nemesis.manager;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Feedback state in app-private SharedPreferences and its upload to xwtk.Portal. */
final class Feedback {
    private static final String PREFS = "feedback";
    private static final String KEY_STATE = "state";
    private static final String APPS = "/data/nemesis/apps";
    private static final long RETRY_MS = 60000L;
    private static final Object LOCK = new Object();
    private static FeedbackRule.State cache;
    private static boolean syncing;
    private static int generation;
    private static long retryAt;
    private static String lastError;

    private Feedback() {
    }

    static final class Pending {
        String id = "", name = "", shortDesc = "", icon = "", version = "";
        long installedAt;
        /** An earlier version was rated. */
        boolean updated;
    }

    private static FeedbackRule.State load(Context c) {
        if (cache == null) {
            SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            cache = FeedbackRule.State.decode(p.getString(KEY_STATE, ""));
        }
        return cache;
    }

    private static void save(Context c, FeedbackRule.State s) {
        cache = s;
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_STATE, s.encode()).commit();
    }

    private static long installedAt(String id) {
        if (id == null || id.length() == 0) return 0;
        return new File(new File(APPS, id), "NEMESIS.data").lastModified();
    }

    /** False too while the Store's list is not here: it comes with the first connection. */
    private static boolean inStore(String id, String version) {
        StoreList.Entry e = Catalog.known(id);
        return e != null && FeedbackRule.inStore(version, e.version);
    }

    static boolean enabled(Context c) {
        synchronized (LOCK) {
            return load(c).enabled;
        }
    }

    static void setEnabled(Context c, boolean on) {
        synchronized (LOCK) {
            FeedbackRule.State s = load(c);
            generation++;
            s.enabled = on;
            retryAt = 0;
            lastError = null;
            if (!on) s.erase();
            save(c, s);
        }
    }

    /** These installed rows that may be reviewed now; installed is Installed.parse rows. */
    static List<Pending> pending(Context c, List<String[]> installed, Map<String, String> versions) {
        List<Pending> out = new ArrayList<Pending>();
        if (installed == null) return out;
        long now = System.currentTimeMillis();
        synchronized (LOCK) {
            FeedbackRule.State s = load(c);
            if (!s.enabled) return out;
            for (int i = 0; i < installed.size(); i++) {
                String[] p = installed.get(i);
                if (p == null || p.length < 5) continue;
                String id = p[0] == null ? "" : p[0];
                String version = versions == null ? null : versions.get(id);
                if (version == null) version = "";
                boolean damaged = p[4] != null && p[4].length() > 0;
                long at = installedAt(id);
                if (!s.eligible(id, version, damaged, at, now) || !inStore(id, version)) continue;
                Pending f = new Pending();
                f.id = id;
                f.name = p[1] != null ? p[1] : id;
                f.shortDesc = p[2] != null ? p[2] : "";
                f.icon = p[3] != null ? p[3] : "";
                f.version = version;
                f.installedAt = at;
                f.updated = s.given.containsKey(id);
                out.add(f);
            }
        }
        return out;
    }

    /** Off the main thread: pkg-info of the installed package, or null when it may not be reviewed now. */
    static Pending uninstallPrompt(Context c, String id, String name) {
        if (id == null || id.length() == 0 || !enabled(c)) return null;
        Map<String, String> m = Cli.fields(Cli.exec("pkg-info", id).out);
        if (!"1".equals(m.get("installed")) || "1".equals(m.get("damaged"))) return null;
        String version = m.get("installed-version");
        if (version == null || version.length() == 0) version = m.get("package-version");
        if (version == null) version = "";
        long at = installedAt(id);
        long now = System.currentTimeMillis();
        synchronized (LOCK) {
            if (!load(c).eligible(id, version, false, at, now) || !inStore(id, version)) return null;
        }
        Pending p = new Pending();
        p.id = id;
        String found = m.get("name");
        p.name = found != null && found.length() > 0 ? found : (name == null ? id : name);
        String shortDesc = m.get("short-desc");
        p.shortDesc = shortDesc == null ? "" : StoreList.unescape(shortDesc);
        String icon = m.get("favicon");
        p.icon = icon == null ? "" : icon;
        p.version = version;
        p.installedAt = at;
        return p;
    }

    static Pending of(String id, String name, String version) {
        Pending p = new Pending();
        p.id = id == null ? "" : id;
        p.name = name == null ? "" : name;
        p.version = version == null ? "" : version;
        return p;
    }

    static void up(Context c, Pending p) {
        if (p == null) return;
        boolean gave;
        synchronized (LOCK) {
            FeedbackRule.State s = load(c);
            gave = s.give(p.id, p.name, p.version, FeedbackRule.UP, "", "",
                    System.currentTimeMillis()) != null;
            if (gave) {
                save(c, s);
                retryAt = 0;
                lastError = null;
            }
        }
        if (gave) sync(c);
    }

    static void down(Context c, Pending p, String reason, String comment) {
        if (p == null) return;
        boolean gave;
        synchronized (LOCK) {
            FeedbackRule.State s = load(c);
            gave = s.give(p.id, p.name, p.version, FeedbackRule.DOWN, reason, comment,
                    System.currentTimeMillis()) != null;
            if (gave) {
                save(c, s);
                retryAt = 0;
                lastError = null;
            }
        }
        if (gave) sync(c);
    }

    static void dismiss(Context c, String id) {
        synchronized (LOCK) {
            FeedbackRule.State s = load(c);
            if (s.dismissed.add(id)) save(c, s);
        }
    }

    /** What pkg-list gave, with no job under way. */
    static void installed(Context c, Collection<String> ids) {
        synchronized (LOCK) {
            FeedbackRule.State s = load(c);
            if (s.installed(ids)) save(c, s);
        }
    }

    static boolean barClosed(Context c) {
        synchronized (LOCK) {
            return load(c).barClosed;
        }
    }

    static void closeBar(Context c) {
        synchronized (LOCK) {
            FeedbackRule.State s = load(c);
            s.barClosed = true;
            save(c, s);
        }
    }

    /** Cheap enough for the UI poll: starts one background upload only when there is something to send. */
    static void sync(final Context context) {
        if (context == null) return;
        final Context c = context.getApplicationContext() != null
                ? context.getApplicationContext() : context;
        final List<FeedbackRule.Item> items;
        final int gen;
        synchronized (LOCK) {
            FeedbackRule.State s = load(c);
            if (!s.enabled || syncing) return;
            if (s.pending.isEmpty()) return;
            if (SystemClock.elapsedRealtime() < retryAt) return;
            if (!Portal.connected(c)) return;
            gen = generation;
            items = new ArrayList<FeedbackRule.Item>(s.pending.size());
            for (int i = 0; i < s.pending.size(); i++) {
                FeedbackRule.Item it = s.pending.get(i);
                FeedbackRule.Item copy = new FeedbackRule.Item();
                copy.key = it.key;
                copy.id = it.id;
                copy.name = it.name;
                copy.version = it.version;
                copy.rating = it.rating;
                copy.reason = it.reason;
                copy.comment = it.comment;
                copy.at = it.at;
                items.add(copy);
            }
            syncing = true;
        }
        try {
            new Thread(new Runnable() {
                public void run() {
                    try {
                        synchronized (LOCK) {
                            // Turned off or re-enabled while this upload waited: the snapshot may be erased.
                            if (gen != generation || !load(c).enabled) return;
                        }
                        Portal.sendFeedback(c, body(c, items));
                        synchronized (LOCK) {
                            FeedbackRule.State s = load(c);
                            for (int i = 0; i < items.size(); i++) s.sent(items.get(i).key);
                            save(c, s);
                            retryAt = 0;
                            lastError = null;
                        }
                    } catch (Throwable t) {
                        String err = t.getClass().getName() + ": " + t.getMessage();
                        synchronized (LOCK) {
                            retryAt = SystemClock.elapsedRealtime() + RETRY_MS;
                            if (!err.equals(lastError)) {
                                lastError = err;
                                CrashLog.note("feedback.log", "send failed: " + err);
                            }
                        }
                    } finally {
                        synchronized (LOCK) {
                            syncing = false;
                        }
                    }
                }
            }).start();
        } catch (Throwable t) {
            synchronized (LOCK) {
                syncing = false;
                retryAt = SystemClock.elapsedRealtime() + RETRY_MS;
                lastError = t.getClass().getName() + ": " + t.getMessage();
            }
        }
    }

    /** Request JSON: {"manager":"1.18.1","items":[{"id","package","package-version","rating","reason","comment","at"}]};
     *  at is Unix seconds, id is the queue item's key so the portal can drop a retried item. */
    private static String body(Context c, List<FeedbackRule.Item> items) throws Exception {
        JSONObject root = new JSONObject();
        root.put("manager", Ui.versionName(c));
        JSONArray arr = new JSONArray();
        for (int i = 0; i < items.size(); i++) {
            FeedbackRule.Item it = items.get(i);
            JSONObject o = new JSONObject();
            o.put("id", it.key == null ? "" : it.key);
            o.put("package", it.id == null ? "" : it.id);
            o.put("package-version", it.version == null ? "" : it.version);
            o.put("rating", it.rating == null ? "" : it.rating);
            o.put("reason", it.reason == null ? "" : it.reason);
            o.put("comment", it.comment == null ? "" : it.comment);
            o.put("at", it.at / 1000L);
            arr.put(o);
        }
        root.put("items", arr);
        return root.toString();
    }
}
