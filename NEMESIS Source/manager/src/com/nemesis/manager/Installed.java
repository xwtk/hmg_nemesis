package com.nemesis.manager;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Arrays;

/** What is installed. The one place that runs pkg-list, for every page: it is asked again when something has gone in or
 *  out (Unit.look), and by get(). */
final class Installed {
    /** The last answer, kept in the app's files for the next start. */
    private static File file;
    private static volatile PkgList disk = PkgList.NONE;
    /** What nemesis said in place of a list. */
    private static volatile String fault = "";
    /** files() from before the last asking. */
    private static volatile String seen;

    static final Kept<PkgList> KEPT = new Kept<PkgList>(5000) {
        @Override
        String basis() {
            return Queue.moved();
        }

        @Override
        boolean holds() {
            String s = seen;
            return s != null && s.equals(files());
        }

        @Override
        PkgList ask() {
            String from = files(), out = Cli.run("pkg-list");
            PkgList got = new PkgList(out);
            if (got.empty()) {
                fault = out.trim();
                return null;
            }
            seen = from;
            // As it was at the last start: nothing new to show. After that each answer is another one, also when it says the
            // same: that tells a job is over (Stick).
            if (now() == null && got.equals(disk)) return disk;
            remember(got);
            keep(got);
            return got;
        }
    };

    private Installed() {
    }

    /** A page opens: until nemesis has answered it shows what was installed the last time. */
    static void open(Context c) {
        if (file != null) return;
        file = new File(c.getFilesDir(), "pkg-list");
        disk = new PkgList(Queue.read(file, (int) file.length()));
        remember(disk);
        PkgList now = KEPT.now();
        // A service had it read before there was a file to keep it in
        if (now != null && !now.equals(disk)) KEPT.stale();
    }

    /** As it was read last, for any thread. */
    static PkgList now() {
        PkgList l = KEPT.now();
        return l == null ? disk : l;
    }

    /** nemesis has answered since the Manager started: now() is not from the time before. */
    static boolean known() {
        return KEPT.now() != null;
    }

    /** Why there is no list this time, "" for no reason given; null when there is one, or none has been asked for. */
    static String fault() {
        return KEPT.failed() ? fault : null;
    }

    /** As it is at this moment, or null when nemesis does not say. Not on the main thread. */
    static PkgList get() {
        return KEPT.get();
    }

    /** The same, and nemesis is asked in any case. */
    static PkgList again() {
        KEPT.stale();
        return get();
    }

    /** What pkg-list goes by, more closely than Queue.moved(): each package's folder, and the file that describes it. Null
     *  when one has just changed: a file's time has whole seconds, so what changes next may not show. */
    private static String files() {
        File[] all = DrawerConfig.APPS.listFiles();
        if (all == null) return "";
        Arrays.sort(all);
        long now = System.currentTimeMillis();
        StringBuilder sb = new StringBuilder();
        for (File dir : all) {
            File data = new File(dir, "NEMESIS.data");
            long at = dir.lastModified(), was = data.lastModified();
            if (Math.abs(now - at) < 2000 || Math.abs(now - was) < 2000) return null;
            sb.append(dir.getName()).append(' ').append(at).append(' ').append(was).append(' ').append(data.length()).append('\n');
        }
        return sb.toString();
    }

    static java.util.List<String[]> parse(String pkgList) {
        java.util.List<String[]> out = new java.util.ArrayList<String[]>();
        for (PkgList.Pkg p : new PkgList(pkgList).shown)
            out.add(new String[] {p.id, p.name, p.shortDesc, p.favicon, p.damaged ? "1" : ""});
        return out;
    }

    static java.util.List<String[]> withApp(String pkgList) {
        return new PkgList(pkgList).withApp();
    }

    /** Names and pictures, for pages and questions that only know an id. */
    private static void remember(PkgList l) {
        for (String id : l.ids()) StoreList.rememberName(id, l.of(id).name);
        for (PkgList.Pkg p : l.shown) Icons.remember(p.id, p.favicon);
    }

    private static void keep(PkgList l) {
        if (file == null || l.equals(disk)) return;
        File next = new File(file.getPath() + ".new");
        try {
            FileOutputStream out = new FileOutputStream(next);
            try {
                out.write(l.text.getBytes("UTF-8"));
            } finally {
                out.close();
            }
            if (next.renameTo(file)) disk = l;
        } catch (IOException e) {
            // The list is then only there a moment later.
            next.delete();
        }
    }
}
