package com.nemesis.manager;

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

/** What a USB drive holds, as it was last read. All pages have the same one: My Packages lists it and is badged with
 *  what waits on it, and a package's page offers its own from there. */
final class Stick {
    /** Without a look for longer than this, another drive may have come in its place, unless Watch would know. */
    private static final int GAP_MS = 5000;
    /** Never changed, only replaced; null until the first one is read. */
    private static volatile Stick now;
    private static volatile long lookedAt;
    /** now is not what is in the unit any more, or may not be. */
    private static volatile boolean stale = true;
    /** Counts the drives usb-handler told of. */
    private static volatile int arrivals;
    /** The pkg-list its rows were last given (PkgUpdates.ask). */
    private static int told;
    private static final Map<String, String> NONE = new HashMap<String, String>();
    static volatile boolean reading;

    /** One is mounted, with or without packages. */
    final boolean mounted;
    /** The folder the rows' paths start from. */
    final String root;
    final List<StoreList.Entry> rows;
    /** The newest of each package that is newer than the installed one. */
    final List<StoreList.Entry> updates;
    private final String mounts;
    /** What pkg-info said of each zip, by stamp(). */
    private final Map<String, String> said;

    private Stick(String mounts, boolean mounted, String root, List<StoreList.Entry> rows, Map<String, String> said) {
        this.mounts = mounts;
        this.mounted = mounted;
        this.root = root;
        this.rows = rows;
        this.said = said;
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

    /** As it was read last; null while that has not been done. */
    static Stick last() {
        return now;
    }

    /** The drive's own zip of the version up is, which needs no download; null when it has none. */
    static StoreList.Entry copyOf(StoreList.Entry up) {
        Stick s = now;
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
    static synchronized Stick read() {
        if (same()) return now;
        reading = true;
        try {
            Stick was = now;
            int n = arrivals;
            String mounts = mounts();
            Map<String, String> info = mounts.length() == 0 ? new HashMap<String, String>() : Cli.fields(Cli.run("usb-info"));
            if (mounts.length() > 0 && !info.containsKey("mounted")) {
                // No answer: it stays due, and is asked about again at the next look.
                if (was == null || !was.mounts.equals(mounts))
                    now = new Stick(mounts, false, null, new ArrayList<StoreList.Entry>(), NONE);
                return now;
            }
            boolean mounted = "1".equals(info.get("mounted"));
            String root = info.get("root");
            List<StoreList.Entry> rows = Catalog.usbRows(info);
            // A new one: its list first, then what each zip says. A single package has no name until its zip is read.
            if ("list".equals(info.get("type")) && (was == null || !was.mounts.equals(mounts)))
                now = new Stick(mounts, mounted, root, StoreList.copy(rows), NONE);
            Map<String, String> said = new HashMap<String, String>();
            boolean kept = false;
            for (StoreList.Entry e : rows) {
                // Pulled out, or swapped: the next look has what is there now.
                if (!mounts.equals(mounts())) break;
                String key = stamp(root, e.path), before = key == null || was == null ? null : was.said.get(key);
                e.stamp = key == null ? "" : key;
                try {
                    String out = Catalog.resolveUsb(e, root, before);
                    if (key != null) said.put(key, out);
                    kept |= out == before; // not asked again
                } catch (Throwable t) {
                    // Damaged, or pulled out just now: its page says so.
                    if (e.name.length() == 0) e.name = e.path;
                    CrashLog.note("update.log", "descriptor " + e.name + ": " + t);
                }
            }
            // What was said before has what was installed then: one pkg-list for all of those.
            if (kept) {
                int asked = PkgUpdates.ask();
                String list = Cli.run("pkg-list");
                if (!StoreList.parseInstalled(list).isEmpty()) {
                    installedInto(rows, list);
                    told = Math.max(told, asked);
                }
            }
            hold(rows, was);
            now = new Stick(mounts, mounted, root, rows, said);
            lookedAt = SystemClock.elapsedRealtime();
            stale = n != arrivals;
            return now;
        } finally {
            reading = false;
            Watch.tell();
        }
    }

    /** What is installed now, from pkg-list, asked for as n: an install or uninstall ended. Not on the main thread. */
    static synchronized void installed(int n, String pkgList) {
        Stick s = now;
        if (n < told || s == null || s.rows.isEmpty()) return;
        told = n;
        List<StoreList.Entry> rows = StoreList.copy(s.rows);
        installedInto(rows, pkgList);
        hold(rows, s);
        now = new Stick(s.mounts, s.mounted, s.root, rows, s.said);
    }

    private static void installedInto(List<StoreList.Entry> rows, String pkgList) {
        List<String> icons = new ArrayList<String>();
        for (StoreList.Entry e : rows) icons.add(e.favicon);
        StoreList.applyInstalled(rows, pkgList);
        // The icon stays the drive's own.
        for (int i = 0; i < rows.size(); i++) rows.get(i).favicon = icons.get(i);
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
     *  not fit this unit. Null without one. */
    static StoreList.Entry copy(String id, String have) {
        Stick s = now;
        StoreList.Entry best = null;
        if (s != null) for (StoreList.Entry e : s.rows) {
            if (!e.id.equals(id) || e.compat == StoreList.UNKNOWN) continue;
            if (have != null && (e.compat == StoreList.NONE || StoreList.against(e, have) <= 0)) continue;
            if (best == null || UpdateRule.compare(e.version, best.version) > 0) best = e;
        }
        return best;
    }
}
