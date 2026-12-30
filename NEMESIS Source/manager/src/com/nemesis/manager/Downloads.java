package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** Store downloads, three at a time. A group is one user request: its dependencies, then
 *  the package. Each finished zip goes to the native queue in group order, so the queue
 *  always installs dependencies first. A journal in filesDir outlives a reboot. */
final class Downloads {
    static final int DL = 0;
    static final int FAILED = 1;
    static final int INTERRUPTED = 2;
    /** Downloaded, but not queued until the user accepts the LivePatch warning. */
    static final int ASK = 3;
    private static final String JOURNAL = "downloads.txt";
    private static final String PREFIX = "store-package-";

    static final class Item {
        long group;
        int idx;
        boolean last;
        boolean risk;
        /** Not journaled: after a restart the zip is fetched again and asked about again. */
        volatile boolean allowed;
        String id = "";
        String name = "";
        String url = "";
        String sha256 = "";
        String local = "";
        /** What was asked for; null when the journal does not say. */
        String version;
        String favicon = "";
        long size = -1;
        volatile int state = DL;
        volatile boolean started;
        volatile boolean done;
        volatile String error = "";
        /** A new one for each attempt: the one before may still be stopping. */
        volatile Portal.Fetch fetch = new Portal.Fetch();
        /** Tried before: the Store may have another version by now, at another address. */
        volatile boolean again;
        File file;
    }

    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    private static final List<Item> ITEMS = new CopyOnWriteArrayList<Item>();
    /** Writes the journal, off the main thread. */
    private static final ExecutorService DISK = Executors.newSingleThreadExecutor();
    /** Goes up with each attempt, for a file name of its own. */
    private static final AtomicInteger ATTEMPTS = new AtomicInteger();
    /** Hand-off to the queue runs one at a time, so groups do not interleave. */
    private static final Object HANDOFF = new Object();
    private static boolean loaded;

    private Downloads() {
    }

    private static long lastGroup;

    /** A group id no other request has: Update all starts several in the same millisecond, and the id
     *  names their files and ties their failures together. */
    private static synchronized long newGroup() {
        for (Item it : ITEMS) lastGroup = Math.max(lastGroup, it.group);
        lastGroup = Math.max(lastGroup + 1, System.currentTimeMillis());
        return lastGroup;
    }

    static List<Item> items(Context c) {
        load(c);
        return new ArrayList<Item>(ITEMS);
    }

    static boolean hasInterrupted(Context c) {
        List<Item> all = items(c);
        for (int i = 0; i < all.size(); i++) if (all.get(i).state == INTERRUPTED) return true;
        return false;
    }

    /** steps in install order; the last is what the user asked for, and only it takes risk. */
    static void start(Context c, List<StoreList.Entry> steps, boolean risk) {
        load(c);
        // A new try takes the place of one that failed or was interrupted.
        String id = steps.get(steps.size() - 1).id;
        for (Item it : ITEMS)
            if (it.last && it.id.equals(id) && (it.state == FAILED || it.state == INTERRUPTED)) drop(c, it.group);
        long g = newGroup();
        List<Item> mine = new ArrayList<Item>();
        for (int k = 0; k < steps.size(); k++) {
            StoreList.Entry e = steps.get(k);
            Item it = new Item();
            it.group = g;
            it.idx = k;
            it.last = k == steps.size() - 1;
            it.risk = risk && it.last;
            it.id = e.id;
            it.name = e.name.length() > 0 ? e.name : e.id;
            it.url = e.url == null ? "" : e.url;
            it.sha256 = e.sha256 == null ? "" : e.sha256;
            it.local = e.localZip == null ? "" : e.localZip;
            it.version = e.version;
            it.favicon = e.favicon;
            it.size = e.size;
            mine.add(it);
        }
        ITEMS.addAll(mine);
        save(c);
        for (int k = 0; k < mine.size(); k++) begin(c, mine.get(k));
    }

    /** Continue an interrupted or failed group from its first item still here. */
    static void resume(Context c, long group) {
        for (Item it : items(c)) {
            if (it.group != group || it.state == DL || it.state == ASK) continue;
            it.state = DL;
            it.error = "";
            it.fetch = new Portal.Fetch();
            it.again = true;
            begin(c, it);
        }
        save(c);
    }

    static void resumeAll(Context c) {
        for (Item it : items(c)) if (it.state == INTERRUPTED) resume(c, it.group);
    }

    /** Cancel or delete: the rest of the group cannot install without it. */
    static void drop(Context c, long group) {
        for (Item it : ITEMS) {
            if (it.group != group) continue;
            it.fetch.stop = true;
            if (it.file != null) it.file.delete();
            ITEMS.remove(it);
        }
        save(c);
        flushAsync(c); // requests after a dropped download may go on
    }

    /** The user's yes to the LivePatch warning. */
    static void allow(Context c, long group) {
        for (Item it : items(c)) {
            if (it.group != group || it.state != ASK) continue;
            it.allowed = true;
            it.state = DL;
        }
        flushAsync(c);
    }

    /** Ids on their way in: downloading, waiting for the user, or waiting in the native queue to install.
     *  A new request leaves them out of its dependencies rather than install them twice.
     *  shortcut: the version on its way is not compared with what the request needs; a mismatch
     *  fails the install with its "needs these packages" reason. */
    static java.util.Set<String> busy(Context c) {
        return busy(c, Queue.list());
    }

    /** The same, with the queue as a page's last look read it. */
    static java.util.Set<String> busy(Context c, List<Queue.Job> jobs) {
        java.util.Set<String> ids = new java.util.HashSet<String>();
        for (Item it : items(c)) if (it.state == DL || it.state == ASK) ids.add(it.id);
        for (Queue.Job j : jobs)
            if (j.active() && !"uninstall".equals(j.action) && !"repair".equals(j.action)) ids.add(j.id);
        return ids;
    }

    /** The LivePatch warning for a held item. Several come one after the other; one that is closed without an
     *  answer leaves Resume on its row. */
    static void ask(Context c, Item it) {
        Intent i = new Intent(c, DialogActivity.class);
        i.putExtra(DialogActivity.WAITS, true);
        if (c instanceof Page) i.putExtra(Page.STAY, true);
        i.putExtra("nemesis_mode", "confirm_syswrite");
        i.putExtra("nemesis_group", it.group);
        i.putExtra("nemesis_id", it.id);
        i.putExtra("nemesis_name", it.name);
        DialogActivity.show(c, i);
    }

    private static void begin(Context page, final Item it) {
        final Context c = page.getApplicationContext(); // a download outlives the page
        final Portal.Fetch fetch = it.fetch;
        it.started = false;
        it.done = false;
        fetch.size = it.size; // Portal replaces it with Content-Length when the server sends one
        if (it.local.length() > 0) {
            it.started = true;
            it.done = true;
            flushAsync(c);
            return;
        }
        POOL.execute(new Runnable() {
            public void run() {
                if (fetch.stop) return;
                it.started = true;
                Watch.tell();
                File f = null;
                String err = null;
                try {
                    if (it.again) {
                        JSONObject d = Portal.descriptor(c, it.id, true);
                        it.url = Portal.text(d, "url", it.url);
                        it.sha256 = Portal.text(d, "sha256", it.sha256);
                    }
                    f = Portal.download(c, it.url, it.sha256, PREFIX + it.group + "-" + it.idx + "-"
                            + ATTEMPTS.incrementAndGet() + ".zip", fetch);
                    if (f == null) err = c.getString(R.string.download_bad);
                } catch (Portal.Cancelled x) {
                    return;
                } catch (Throwable t) {
                    CrashLog.note("update.log", "store download " + it.id + ": " + t);
                    err = c.getString(String.valueOf(t.getMessage()).contains("ENOSPC") ? R.string.download_full
                            : Portal.connected(c) ? R.string.download_cut : R.string.download_fail);
                }
                if (fetch.stop || !ITEMS.contains(it)) {
                    if (f != null) f.delete();
                    return;
                }
                if (err != null) {
                    Portal.forget(it.id);
                    fail(c, it, err);
                } else {
                    it.file = f;
                    it.done = true;
                }
                Watch.tell();
                flush(c); // a failed one no longer holds the requests after it
            }
        });
    }

    private static void flushAsync(Context page) {
        final Context c = page.getApplicationContext();
        Page.background(new Runnable() {
            public void run() {
                flush(c);
            }
        });
    }

    /** Hand finished items to the queue in the order they were asked for, up to the first one still
     *  downloading: a later request may need it (busy() left it out of that request's dependencies).
     *  A group that failed, was interrupted or waits for the user's yes holds only its own rest, and
     *  a later group that needs one of the waiting packages (busy() left it out of that group). */
    private static void flush(Context c) {
        synchronized (HANDOFF) {
            long held = Long.MIN_VALUE;
            boolean waits = false; // the held group waits for a yes
            java.util.Set<String> waiting = new java.util.HashSet<String>();
            for (Item it : ITEMS) {
                if (it.group == held) {
                    if (waits) waiting.add(it.id);
                    continue;
                }
                if (it.state != DL || it.fetch.stop) {
                    held = it.group;
                    waits = it.state == ASK && !it.fetch.stop;
                    if (waits) waiting.add(it.id);
                    continue;
                }
                if (!it.done) return;
                String zip = it.file != null ? it.file.getPath() : it.local;
                if (it.file == null && !new File(zip).isFile()) {
                    fail(c, it, c.getString(R.string.stick_gone));
                    held = it.group;
                    continue;
                }
                java.util.Map<String, String> info = Cli.fields(Cli.exec("pkg-info", zip).out);
                boolean needsWaiting = false;
                for (String d : DepPlan.needs(info.get("depends"))) needsWaiting |= waiting.contains(d);
                boolean asks = !it.allowed && "1".equals(info.get("syswrite"));
                if (needsWaiting || asks) {
                    if (asks) {
                        it.state = ASK;
                        Watch.tell();
                        ask(c, it);
                    }
                    held = it.group;
                    waits = true;
                    waiting.add(it.id);
                    continue;
                }
                List<String> args = new ArrayList<String>();
                args.add("queue");
                args.add("add");
                if (it.risk) args.add("--accept-risk");
                // A download is ours to move; a stick's zip is copied so the stick may come out.
                if (it.file != null) args.add("--move");
                args.add(zip);
                Cli.Result r = Cli.exec(args.toArray(new String[args.size()]));
                if (r.rc != 0) {
                    CrashLog.note("update.log", "queue add " + it.id + " rc=" + r.rc + " " + r.out);
                    String why = Queue.lastLine(r.out);
                    fail(c, it, why.length() > 0 ? why : c.getString(R.string.result_fail));
                    held = it.group;
                    continue;
                }
                if (it.file != null) it.file.delete();
                ITEMS.remove(it);
                save(c);
            }
        }
    }

    /** This item and everything after it in the group stop; the user sees why on the first. */
    private static void fail(Context c, Item bad, String why) {
        for (Item it : ITEMS) {
            if (it.group != bad.group || it.idx < bad.idx) continue;
            it.fetch.stop = true;
            if (it.file != null) it.file.delete();
            it.file = null;
            it.state = FAILED;
            it.error = it == bad ? why : c.getString(R.string.dep_failed).replace("%s", bad.name);
        }
        save(c);
    }

    private static synchronized void load(Context c) {
        if (loaded) return;
        loaded = true;
        // A zip from before this process cannot be trusted to be whole: download again. The cache
        // holds them from before downloads moved to NEMESIS storage, or while it was missing.
        File[] dirs = {Portal.downloadDir(c), c.getCacheDir()};
        for (int d = 0; d < dirs.length; d++) {
            File[] old = dirs[d].listFiles();
            for (int k = 0; old != null && k < old.length; k++) {
                if (old[k].getName().startsWith(PREFIX)) old[k].delete();
            }
        }
        String[] lines = Queue.read(new File(c.getFilesDir(), JOURNAL), 1 << 20).split("\n");
        for (int k = 0; k < lines.length; k++) {
            String[] p = lines[k].split("\t", -1);
            if (p.length < 10) continue;
            Item it = new Item();
            try {
                it.group = Long.parseLong(p[0]);
                it.idx = Integer.parseInt(p[1]);
            } catch (NumberFormatException e) {
                continue;
            }
            it.last = "1".equals(p[2]);
            it.risk = "1".equals(p[3]);
            it.id = p[4];
            it.name = p[5];
            it.url = p[6];
            it.sha256 = p[7];
            it.local = p[8];
            it.favicon = p[9];
            if (p.length > 11 && p[11].length() > 0) it.version = p[11];
            try {
                if (p.length > 10) it.size = Long.parseLong(p[10]);
            } catch (NumberFormatException e) {
                it.size = -1;
            }
            it.state = INTERRUPTED;
            ITEMS.add(it);
        }
    }

    /** After each change of the list, or of the state of what is on it. */
    private static void save(Context page) {
        Watch.tell();
        final Context c = page.getApplicationContext();
        DISK.execute(new Runnable() {
            public void run() {
                write(c);
            }
        });
    }

    private static void write(Context c) {
        StringBuilder sb = new StringBuilder();
        for (Item it : ITEMS) {
            sb.append(it.group).append('\t').append(it.idx).append('\t').append(it.last ? 1 : 0)
                    .append('\t').append(it.risk ? 1 : 0).append('\t').append(clean(it.id))
                    .append('\t').append(clean(it.name)).append('\t').append(clean(it.url))
                    .append('\t').append(clean(it.sha256)).append('\t').append(clean(it.local))
                    .append('\t').append(clean(it.favicon)).append('\t').append(it.size)
                    .append('\t').append(clean(it.version)).append('\n');
        }
        File f = new File(c.getFilesDir(), JOURNAL);
        File tmp = new File(c.getFilesDir(), JOURNAL + ".tmp");
        try {
            FileOutputStream os = new FileOutputStream(tmp);
            try {
                os.write(sb.toString().getBytes("UTF-8"));
                os.getFD().sync();
            } finally {
                os.close();
            }
            tmp.renameTo(f);
        } catch (Throwable t) {
            CrashLog.note("update.log", "download journal: " + t);
        }
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace('\t', ' ').replace('\n', ' ');
    }
}
