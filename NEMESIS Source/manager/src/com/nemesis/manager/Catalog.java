package com.nemesis.manager;

import android.content.Context;
import android.content.res.Resources;
import android.os.SystemClock;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * What there is to install, without any screen: the portal's catalog, kept for the life of the process, and
 * the packages on a USB stick. Rows come from a list; resolveOnline and resolveUsb then fill in what only the
 * package's own descriptor says (its address, whether it fits this unit). Nothing here but known(),
 * last() and behind() is for the main thread.
 */
final class Catalog {
    private static final long KEEP_MS = 30 * 60 * 1000;
    private static final Object FETCH = new Object(), FILL = new Object();
    private static volatile List<StoreList.Entry> rows;
    /** Those that were given what this unit says of them (filled), what was installed then, and whether nemesis said
     *  which of them it can run. */
    private static volatile List<StoreList.Entry> told;
    private static volatile PkgList toldOf;
    private static boolean judged;
    /** When the portal gave it: since the unit started, and by the clock on the wall. */
    private static volatile long at;
    static volatile long checkedAt;
    /** The Store's sections; null while the portal has never given them. */
    static volatile List<StoreList.Section> sections;
    /** They are on their way; and when they were last asked for. */
    private static boolean finding;
    private static long soughtAt;
    /** The portal gave no answer when it was last asked for the catalog, at askedAt. */
    static volatile boolean noAnswer;
    private static volatile long askedAt;
    /** So long after one try the next one begins: soon at first, and then less and less often. */
    private static final long SOON_MS = 4000, AGAIN_MS = 30000;
    /** When the last try without an answer began, and the first in a row; 0 while there was no connection. */
    private static volatile long triedAt, vainSince;

    private Catalog() {
    }

    /** The last one, or null; not to be changed. */
    static List<StoreList.Entry> last() {
        return rows;
    }

    static boolean any() {
        return rows != null;
    }

    /** id's row in it, or null. */
    static StoreList.Entry known(String id) {
        List<StoreList.Entry> all = rows;
        if (all != null) for (StoreList.Entry e : all) if (e.id.equals(id)) return e;
        return null;
    }

    /** There is none, or the portal is to be asked for a newer one. */
    static boolean old() {
        return rows == null || SystemClock.elapsedRealtime() - at > KEEP_MS;
    }

    /** It gave no answer, and it is time to ask again. */
    static boolean silent() {
        if (!noAnswer) return false;
        long left = triedAt == 0 ? -1 : triedAt + Math.max(SOON_MS, Math.min(AGAIN_MS, triedAt - vainSince)) - SystemClock.elapsedRealtime();
        if (left >= 0) Watch.again(left + 1);
        return left < 0;
    }

    /** What is installed has changed since the rows were told, or they have not been yet. */
    static boolean behind() {
        List<StoreList.Entry> all = rows;
        return all != null && (all != told || !Installed.now().equals(toldOf));
    }

    static long takenAt() {
        return at;
    }

    /** The portal's list, or the last one while it is recent and the portal answers; the caller may change the
     *  rows. force: one asked for after now. */
    static List<StoreList.Entry> fetch(Context c, boolean force) throws Exception {
        long asked = SystemClock.elapsedRealtime();
        force |= noAnswer;
        // One at a time: whoever waited here takes what the other one got, also when that is nothing.
        synchronized (FETCH) {
            if (noAnswer && askedAt > asked) throw new IOException("the portal did not answer");
            if (rows != null && (force ? at > asked : asked - at < KEEP_MS)) return StoreList.copy(rows);
            find(c);
            List<StoreList.Entry> got;
            long began = SystemClock.elapsedRealtime();
            try {
                got = Portal.catalog(c);
            } catch (Exception e) {
                if (!noAnswer || triedAt == 0) vainSince = began;
                triedAt = Portal.blocked(e) ? 0 : began;
                askedAt = SystemClock.elapsedRealtime();
                noAnswer = true;
                throw e;
            }
            noAnswer = false;
            synchronized (Catalog.class) {
                rows = got;
                at = SystemClock.elapsedRealtime();
            }
            checkedAt = System.currentTimeMillis();
            StoreIcons.fresh(c, got);
            return StoreList.copy(got);
        }
    }

    /** Asks for the sections, at the same time as for the rows, which do not wait for them. The page looks again when it is
     *  done (Page.background). */
    private static synchronized void find(final Context c) {
        if (finding) return;
        finding = true;
        soughtAt = SystemClock.elapsedRealtime();
        Page.background(new Runnable() {
            public void run() {
                try {
                    sections = Portal.sections(c);
                } catch (Exception e) {
                    // The ones from before stay.
                    CrashLog.note("update.log", "sections: " + e);
                } finally {
                    synchronized (Catalog.class) {
                        finding = false;
                    }
                }
            }
        });
    }

    /** There have never been any: asks for them again, now and then. For a page that is open (poll). */
    static synchronized void findMissing(Context c) {
        if (sections == null && rows != null && SystemClock.elapsedRealtime() - soughtAt > AGAIN_MS) find(c);
    }

    /** The last list with what is installed and what this unit can run; null without one. nemesis is only asked about what
     *  has changed since the last time. */
    static List<StoreList.Entry> filled(Context c) {
        synchronized (FILL) {
            PkgList got = Installed.get(), have = got == null ? Installed.now() : got;
            List<StoreList.Entry> was = rows;
            if (was == null || was == told && judged && have.equals(toldOf)) return was;
            List<StoreList.Entry> all = StoreList.copy(was);
            have.onto(all, true);
            judged = judge(c, all);
            toldOf = have;
            told = all;
            synchronized (Catalog.class) {
                // Not over a newer one
                if (rows == was) rows = all;
            }
            return all;
        }
    }

    /** What this unit can run of all, in one call of the CLI. False when it did not say. */
    private static boolean judge(Context c, List<StoreList.Entry> all) {
        List<StoreList.Entry> known = new ArrayList<StoreList.Entry>();
        for (StoreList.Entry e : all) if (!e.needsDescriptor) known.add(e);
        if (known.isEmpty()) return true;
        File f = new File(c.getCacheDir(), "compat.txt");
        try {
            FileOutputStream out = new FileOutputStream(f);
            try {
                out.write(StoreList.batchText(known).getBytes("UTF-8"));
            } finally {
                out.close();
            }
            f.setReadable(true, false);
            Cli.Result r = Cli.exec("compat-batch", "-f", f.getPath());
            if (r.rc != 0) CrashLog.note("update.log", "compat-batch rc=" + r.rc + " " + Queue.lastLine(r.out));
            StoreList.applyVerdicts(known, r.out);
            return r.rc == 0;
        } catch (Throwable t) {
            CrashLog.note("update.log", "compat-batch: " + t);
            return false;
        } finally {
            f.delete();
        }
    }

    /** Pictures that fill reads ahead: some two screens of the Store. */
    private static final int AHEAD = 16;

    /** Rows that have just come are filled, and the Store's first pictures are read: it then opens with all of it, and is not
     *  made a second time. */
    static void fill(Context c) {
        if (rows == null || rows == told) return;
        List<StoreList.Entry> all = filled(c), first = new ArrayList<StoreList.Entry>();
        if (sections != null) for (StoreList.Section s : sections) first.addAll(StoreList.of(s, all));
        Icons.warm(c, first.subList(0, Math.min(AHEAD, first.size())));
    }

    /** What the portal says of e.id, onto e. */
    static void resolveOnline(Context c, StoreList.Entry e) throws Exception {
        resolveOnline(c, e, null);
    }

    /** m: pkg-info's answer for e.id, or null to ask. */
    static void resolveOnline(Context c, StoreList.Entry e, Map<String, String> m) throws Exception {
        // Local state first: an installed package can still be removed when the portal is out of reach.
        if (m == null) m = Cli.fields(Cli.run("pkg-info", e.id));
        installed(e, m);
        // The installed copy's own text, for when the portal cannot be reached.
        if (e.isInstalled) e.detailedDesc = text(m, "detailed-desc");
        JSONObject d = Portal.descriptor(c, e.id, noAnswer);
        e.version = Portal.text(d, "package-version", "");
        e.url = Portal.text(d, "url", "");
        e.sha256 = Portal.text(d, "sha256", "");
        e.size = d.optLong("size", -1);
        e.legacy = StoreList.isLegacy(Portal.text(d, "descriptor", ""));
        e.detailedDesc = Portal.text(d, "detailed-desc", e.detailedDesc);
        e.changelog = Portal.text(d, "changelog", "");
        e.depends = Portal.text(d, "depends", "");
        if (e.name.length() == 0) e.name = Portal.text(d, "name", e.id);
        e.os = Portal.text(d, "os", "any");
        e.models = Portal.text(d, "models", "any");
        e.community = d.optBoolean("community", e.community);
        e.repository = Portal.text(d, "repository", "");
        shots(d.optJSONObject("screenshots"), e, !Ui.narrow(c));
        e.holds = holds(c.getResources(), count(d.optJSONArray("apps")), count(d.optJSONArray("services")));
        String verdict = Cli.run("compat-check", e.os, e.models, e.depends);
        e.compat = StoreList.compatOf(Cli.fields(verdict).get("compat"));
        e.reasons = StoreList.reasons(verdict);
        e.needsDescriptor = false;
    }

    /** s: by screen, "wide" and "narrow"; null for none. */
    private static void shots(JSONObject s, StoreList.Entry e, boolean wide) {
        if (s == null) return;
        e.wideShots = count(s.optJSONArray(wide ? "wide" : "narrow")) > 0 ? wide : !wide;
        JSONArray a = s.optJSONArray(e.wideShots ? "wide" : "narrow");
        e.shots = new String[Math.min(ShotRule.MOST, count(a))];
        e.smallShots = new String[e.shots.length];
        for (int i = 0; i < e.shots.length; i++) {
            JSONObject o = a.optJSONObject(i);
            e.shots[i] = o == null ? "" : Portal.text(o, "url", "");
            e.smallShots[i] = o == null ? "" : Portal.text(o, "thumb", e.shots[i]);
        }
    }

    /** pkg-info's answer: installed, and not damaged. Installing a damaged one again repairs it, so here and for
     *  what needs it, it counts as not installed. */
    static boolean whole(Map<String, String> m) {
        return "1".equals(m.get("installed")) && !"1".equals(m.get("damaged"));
    }

    private static void installed(StoreList.Entry e, Map<String, String> m) {
        e.isInstalled = whole(m);
        e.installed = e.isInstalled ? or(m.get("installed-version"), "") : "";
        e.locked = "1".equals(m.get("locked"));
    }

    private static int count(JSONArray a) {
        return a == null ? 0 : a.length();
    }

    private static String holds(Resources r, int apps, int services) {
        String a = apps == 0 ? "" : r.getQuantityString(R.plurals.apps, apps, apps);
        String s = services == 0 ? "" : r.getQuantityString(R.plurals.services, services, services);
        return a + (a.length() > 0 && s.length() > 0 ? ", " : "") + s;
    }

    /** A stick's rows from `usb-info`'s answer: its list, or the one package of a single-package stick. */
    static List<StoreList.Entry> usbRows(Map<String, String> info) {
        String type = info.get("type");
        if ("list".equals(type)) return StoreList.parseList(Cli.run("usb-info", "--list"));
        List<StoreList.Entry> one = new ArrayList<StoreList.Entry>();
        String root = info.get("root"), path = info.get("path");
        if (type == null || !type.contains("install") || root == null || path == null
                || !path.startsWith(root + "/")) return one;
        StoreList.Entry e = new StoreList.Entry();
        e.path = path.substring(root.length() + 1);
        one.add(e);
        return one;
    }

    /** What the zip on the stick says, onto e. said: its pkg-info answer from before, or null to ask. Returns the answer. */
    static String resolveUsb(StoreList.Entry e, String root, String said) throws IOException {
        e.localZip = root + "/" + e.path;
        // The picture it named is a copy, which may be gone by now.
        String fav = said == null ? null : Cli.fields(said).get("favicon");
        if (fav != null && fav.length() > 0 && !new File(fav).isFile()) said = null;
        if (said == null) {
            Cli.Result r = Cli.exec("pkg-info", e.localZip);
            // Damaged, or pulled out since: not a package that does not fit.
            if (r.rc != 0) throw new IOException(Queue.lastLine(r.out));
            said = r.out;
        }
        Map<String, String> m = Cli.fields(said);
        installed(e, m);
        e.id = or(m.get("id"), "");
        e.version = or(m.get("package-version"), "");
        e.compat = StoreList.compatOf(m.get("compat"));
        e.legacy = StoreList.isLegacy(m.get("version"));
        e.detailedDesc = text(m, "detailed-desc");
        e.changelog = text(m, "changelog");
        e.depends = or(m.get("depends"), "");
        e.reasons = StoreList.reasons(said);
        // A single-package stick has no list to name it: the zip does.
        if (e.name.length() == 0) e.name = or(m.get("name"), e.id);
        if (e.shortDesc.length() == 0) e.shortDesc = text(m, "short-desc");
        e.favicon = or(m.get("favicon"), "");
        e.size = new File(e.localZip).length();
        Icons.remember(e.id, e.favicon);
        return said;
    }

    private static String text(Map<String, String> m, String key) {
        return StoreList.unescape(or(m.get(key), ""));
    }

    private static String or(String v, String d) {
        return v == null ? d : v;
    }
}
