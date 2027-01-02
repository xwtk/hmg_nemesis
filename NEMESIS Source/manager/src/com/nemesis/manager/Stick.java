package com.nemesis.manager;

import android.content.Context;
import android.os.SystemClock;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** What a USB drive holds, as it was last read, with what is installed by now. All pages have the same one: My Packages
 *  lists it and is badged with what waits on it, and a package's page offers its own from there. */
final class Stick {
    /** Without a look for longer than this, another drive may have come in its place, unless Watch would know. */
    private static final int GAP_MS = 5000;
    /** Never changed, only replaced (show); null until the first one is read. */
    private static volatile Stick now;
    private static volatile long lookedAt;
    /** now is not what is in the unit any more, or may not be. */
    private static volatile boolean stale = true;
    /** Counts the drives usb-handler told of. */
    private static volatile int arrivals;
    private static final Map<String, String> NONE = new HashMap<String, String>();
    private static final Object READ = new Object();
    static volatile boolean reading;

    /** One is mounted, with or without packages. */
    final boolean mounted;
    /** The folder the rows' paths start from. */
    final String root;
    final List<StoreList.Entry> rows;
    /** The newest of each package that is newer than the installed one. */
    final List<StoreList.Entry> updates;
    private final String mounts;
    /** What pkg-info said of each zip, by stamp(); NONE while the zips have not been read. */
    private final Map<String, String> said;
    /** What its rows go by for what is installed; null as it was just read. */
    private final PkgList have;

    private Stick(String mounts, boolean mounted, String root, List<StoreList.Entry> rows, Map<String, String> said, PkgList have) {
        this.mounts = mounts;
        this.mounted = mounted;
        this.root = root;
        this.rows = rows;
        this.said = said;
        this.have = have;
        updates = StoreList.updates(rows);
    }

    /** A zip's path, size and time, and the checksums of what is in it: while they stay the same, so does what it says.
     *  Without the last, another drive's zip could pass for it. Null when it cannot be read. */
    private static String stamp(String root, String path) {
        if (root == null) return null;
        File f = new File(root + "/" + path);
        CRC32 sum = new CRC32();
        try {
            ZipFile z = new ZipFile(f);
            try {
                for (ZipEntry e : Collections.list(z.entries())) sum.update((e.getName() + e.getCrc()).getBytes("UTF-8"));
            } finally {
                z.close();
            }
        } catch (Exception e) {
            return null;
        }
        return f.getPath() + " " + f.length() + " " + f.lastModified() + " " + sum.getValue();
    }

    /** The mounted USB drives; empty without one. */
    static String mounts() {
        StringBuilder sb = new StringBuilder();
        for (String line : Queue.read(new File("/proc/mounts"), 65536).split("\n"))
            if (line.contains("/usb")) sb.append(line).append('\n');
        return sb.toString();
    }

    /** As it was read last, and with what is installed now; null while that has not been done. */
    static Stick last() {
        Stick s = now;
        return s == null || s.have == Installed.now() ? s : show(s, s);
    }

    /** s, with what is installed now, is the last one from here on. was: the one before it, or s itself. */
    private static synchronized Stick show(Stick s, Stick was) {
        if (s == was && s != now) return now;
        PkgList have = Installed.now();
        List<StoreList.Entry> rows = StoreList.copy(s.rows);
        if (s.said != NONE && !have.empty()) {
            have.onto(rows, false);
            hold(rows, was);
        }
        return now = new Stick(s.mounts, s.mounted, s.root, rows, s.said, have);
    }

    /** The updates on it that wait for the user. With another version of one stuck, the drive's can still be installed;
     *  with the drive's own stuck, that has Retry. */
    static List<StoreList.Entry> updates(Context c, List<Queue.Job> jobs) {
        Stick s = last();
        return s == null ? new ArrayList<StoreList.Entry>() : waiting(c, jobs, s.updates);
    }

    /** How many packages on it wait for the user: its updates, and those that are not installed yet. */
    static int waiting(Context c, List<Queue.Job> jobs) {
        Stick s = last();
        return s == null ? 0 : waiting(c, jobs, s.updates).size() + StoreList.fresh(waiting(c, jobs, s.rows), new HashSet<String>());
    }

    /** Those of from that are not under way or stuck. */
    private static List<StoreList.Entry> waiting(Context c, List<Queue.Job> jobs, List<StoreList.Entry> from) {
        List<StoreList.Entry> out = new ArrayList<StoreList.Entry>();
        if (from.isEmpty()) return out;
        Set<String> busy = Downloads.busy(c, jobs);
        busy.addAll(Jobs.ids(c, jobs, false));
        busy.addAll(Unit.OVER);
        for (StoreList.Entry e : from) if (!busy.contains(e.id) && !Jobs.stuck(c, jobs, e)) out.add(e);
        return out;
    }

    /** The drive's own zip of the version up is, which needs no download; null when it has none. */
    static StoreList.Entry copyOf(StoreList.Entry up) {
        Stick s = last();
        return s == null ? null : StoreList.sameUpdate(s.rows, up.id, up.version);
    }

    /** Whether last() still holds. Asks nothing of the drive itself, so the main thread may. */
    static boolean same() {
        long t = SystemClock.elapsedRealtime();
        Stick s = now;
        if (s == null || !Watch.drives && t - lookedAt > GAP_MS || !s.mounts.equals(mounts())) stale = true;
        lookedAt = t;
        return !stale;
    }

    /** A drive is in, and has yet to be read. */
    static boolean due() {
        return stale && mounts().length() > 0;
    }

    /** usb-handler says that one was put in. Swapped quickly, it is mounted just like the one before. */
    static void arrived() {
        arrivals++;
        stale = true;
    }

    /** Reads it, unless last() still holds. Asks the CLI: not on the main thread. */
    static Stick read() {
        synchronized (READ) {
            if (same()) return last();
            reading = true;
            try {
                Stick was = now;
                int n = arrivals;
                String mounts = mounts();
                Map<String, String> info = mounts.length() == 0 ? new HashMap<String, String>() : Cli.fields(Cli.run("usb-info"));
                if (mounts.length() > 0 && !info.containsKey("mounted")) {
                    // No answer: it stays due, and is asked about again at the next look.
                    if (was == null || !was.mounts.equals(mounts))
                        show(new Stick(mounts, false, null, new ArrayList<StoreList.Entry>(), NONE, null), was);
                    return last();
                }
                boolean mounted = "1".equals(info.get("mounted"));
                String root = info.get("root");
                List<StoreList.Entry> rows = Catalog.usbRows(info);
                // A new one: its list first, then what each zip says. A single package has no name until its zip is read.
                if ("list".equals(info.get("type")) && (was == null || !was.mounts.equals(mounts)))
                    show(new Stick(mounts, mounted, root, rows, NONE, null), was);
                Map<String, String> said = new HashMap<String, String>();
                for (StoreList.Entry e : rows) {
                    // Pulled out, or swapped: the next look has what is there now.
                    if (!mounts.equals(mounts())) break;
                    String key = stamp(root, e.path);
                    e.stamp = key == null ? "" : key;
                    try {
                        String out = Catalog.resolveUsb(e, root, key == null || was == null ? null : was.said.get(key));
                        if (key != null) said.put(key, out);
                    } catch (Throwable t) {
                        // Damaged, or pulled out just now: its page says so.
                        if (e.name.length() == 0) e.name = e.path;
                        CrashLog.note("update.log", "descriptor " + e.name + ": " + t);
                    }
                }
                // What a zip said the last time has what was installed then.
                if (!rows.isEmpty()) Installed.get();
                show(new Stick(mounts, mounted, root, rows, said, null), was);
                lookedAt = SystemClock.elapsedRealtime();
                stale = n != arrivals;
                return last();
            } finally {
                reading = false;
                Watch.tell();
            }
        }
    }

    /** A package that is being installed counts as it did before: its files are in before the install is over. */
    private static void hold(List<StoreList.Entry> rows, Stick was) {
        Set<String> busy = new HashSet<String>();
        for (Queue.Job j : Queue.list()) if (j.active()) busy.add(j.id);
        for (StoreList.Entry e : rows) {
            if (was == null || !busy.contains(e.id)) continue;
            for (StoreList.Entry old : was.rows) {
                if (!old.id.equals(e.id)) continue;
                e.isInstalled = old.isInstalled;
                e.installed = old.installed;
                break;
            }
        }
    }

    /** The newest copy of id: over the installed version have, only an update of it; for null any, also one that does
     *  not fit this unit, one that needs a newer NEMESIS last. Null without one. */
    static StoreList.Entry copy(String id, String have) {
        Stick s = last();
        StoreList.Entry best = null;
        if (s != null) for (StoreList.Entry e : s.rows) {
            if (!e.id.equals(id) || e.compat == StoreList.UNKNOWN) continue;
            if (have != null && (e.compat == StoreList.NONE || StoreList.against(e, have) <= 0)) continue;
            if (best == null || best.tooNew && !e.tooNew
                    || best.tooNew == e.tooNew && UpdateRule.compare(e.version, best.version) > 0) best = e;
        }
        return best;
    }
}
