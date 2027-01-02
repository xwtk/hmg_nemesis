package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Store downloads, three at a time. A group is one user request: its dependencies, then
 *  the package. Each finished zip goes to the native queue in group order, so the queue
 *  always installs dependencies first. A journal in filesDir outlives a reboot. A file stays only
 *  while one on the list has a use for it (sweep). */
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
        /** Not journaled: after a restart it is asked about again. */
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
        /** In the queue. It stays on the list until Unit.jobs has it: a page must find it in one of the two. */
        volatile boolean handed;
        volatile String error = "";
        /** A new one for each attempt: the one before may still be stopping. */
        volatile Portal.Fetch fetch = new Portal.Fetch();
        /** Tried before: the Store may have another version by now, at another address. */
        volatile boolean again;
        /** Cut off, and goes on by itself: once there is a connection (offline), or after a pause. */
        volatile boolean waits;
        volatile boolean offline;
        /** Tries in a row that got no further than most bytes. */
        int tries;
        long most;
        File file;
    }

    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    private static final List<Item> ITEMS = new CopyOnWriteArrayList<Item>();
    /** Writes the journal, off the main thread. */
    private static final ExecutorService DISK = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Object LOOK = new Object();
    private static final int LOOK_MS = 30000;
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
            it.fetch = it.fetch.next();
            it.again = true;
            it.tries = 0;
            it.most = 0;
            begin(c, it);
        }
        save(c);
    }

    static void resumeAll(Context c) {
        for (Item it : items(c)) if (it.state == INTERRUPTED) resume(c, it.group);
    }

    /** Cancel or delete: the rest of the group cannot install without it. Its files go with it. */
    static void drop(Context c, long group) {
        for (Item it : ITEMS) {
            if (it.group != group) continue;
            it.fetch.end(true);
            ITEMS.remove(it);
        }
        for (File f : files(c)) if (f.getName().startsWith(PREFIX + group + "-")) f.delete();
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
            if (j.active() && !"uninstall".equals(j.action) && !"repair".equals(j.action)
                    && !"rebuild".equals(j.action)) ids.add(j.id);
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

    private static String zip(Item it) {
        return PREFIX + it.group + "-" + it.idx + ".zip";
    }

    /** All of ours; the cache holds them from before downloads moved to NEMESIS storage, or while it was missing. */
    private static List<File> files(Context c) {
        List<File> out = new ArrayList<File>();
        for (File d : new File[] {Portal.downloadDir(c), c.getCacheDir()}) {
            File[] all = d.listFiles();
            if (all != null) for (File f : all) if (f.getName().startsWith(PREFIX)) out.add(f);
        }
        return out;
    }

    /** Deletes each file that none on the list has a use for. One that is stopped or waits keeps its own for a time,
     *  while there is room. */
    static void sweep(Context c) {
        load(c);
        for (File f : files(c)) {
            Item mine = null;
            // After the files: a new one is on the list before it has any.
            for (Item it : ITEMS) if (f.getName().equals(zip(it)) || DownloadRule.partOf(f.getName(), zip(it))) mine = it;
            if (mine != null && (mine.state == DL && !mine.waits || mine.state == ASK)) continue;
            if (mine == null || !DownloadRule.keep(System.currentTimeMillis(), f.lastModified(), f.getParentFile().getUsableSpace()))
                f.delete();
        }
    }

    private static void begin(Context page, final Item it) {
        final Context c = page.getApplicationContext(); // a download outlives the page
        final Portal.Fetch fetch = it.fetch;
        it.waits = false;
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
                    // One that was whole already needs no connection.
                    if (it.again) f = Portal.whole(c, zip(it), it.sha256);
                    if (f == null && it.again) {
                        JSONObject d = Portal.descriptor(c, it.id, true);
                        it.url = Portal.text(d, "url", it.url);
                        it.sha256 = Portal.text(d, "sha256", it.sha256);
                        fetch.size = d.optLong("size", it.size);
                    }
                    if (f == null) f = Portal.download(c, it.url, it.sha256, zip(it), fetch);
                    if (f == null) err = c.getString(R.string.download_bad);
                } catch (Portal.Cancelled x) {
                    return;
                } catch (Throwable t) {
                    if (fetch.stop) return;
                    boolean full = String.valueOf(t.getMessage()).contains("ENOSPC");
                    if (!full && later(c, it, fetch, t)) return;
                    CrashLog.note("update.log", "store download " + it.id + ": " + t);
                    err = c.getString(full ? R.string.download_full : Portal.connected(c) ? R.string.download_cut : R.string.download_fail);
                }
                if (fetch.stop || !ITEMS.contains(it)) return;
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

    /** Cut off by t. True when it goes on by itself, false when that has been tried often enough or is no use. */
    private static boolean later(final Context c, final Item it, Portal.Fetch fetch, Throwable t) {
        if (!(t instanceof IOException) || !Portal.silent(t)) return false;
        it.offline = !Portal.connected(c);
        if (fetch.got > it.most) it.tries = 0;
        it.most = Math.max(it.most, fetch.got);
        long pause = it.offline ? 0 : DownloadRule.pause(it.tries++);
        if (pause < 0) return false;
        if (it.tries <= 1) CrashLog.note("update.log", "store download " + it.id + " goes on later: " + t);
        synchronized (fetch) {
            if (fetch.stop) return true;
            it.fetch = fetch.next();
            it.again = true;
            it.waits = true;
        }
        Watch.tell();
        MAIN.postDelayed(new Runnable() {
            public void run() {
                if (!it.offline) {
                    proceed(c, it);
                    return;
                }
                Watch.listen(c);
                online(c);
            }
        }, pause);
        sweep(c);
        flush(c); // it no longer holds the requests after it
        return true;
    }

    private static void proceed(Context c, Item it) {
        if (it.waits && it.state == DL && ITEMS.contains(it)) begin(c, it);
    }

    /** There may be a connection again: those that wait for one go on. On the main thread, as proceed. */
    static void online(final Context c) {
        boolean any = false;
        for (Item it : ITEMS) any |= it.waits && it.offline && it.state == DL;
        MAIN.removeCallbacksAndMessages(LOOK);
        if (!any) return;
        if (Portal.connected(c)) {
            for (Item it : ITEMS) if (it.offline) proceed(c, it);
            return;
        }
        // Android does not tell of an adapter that has a driver of its own.
        MAIN.postAtTime(new Runnable() {
            public void run() {
                online(c);
            }
        }, LOOK, SystemClock.uptimeMillis() + LOOK_MS);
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
     *  A group that failed, was interrupted or waits for the user's yes or a connection holds only its own
     *  rest, and a later group that needs one of the waiting packages (busy() left it out of that group). */
    private static void flush(Context c) {
        synchronized (HANDOFF) {
            long held = Long.MIN_VALUE;
            boolean waits = false; // the held group waits for a yes or a connection
            java.util.Set<String> waiting = new java.util.HashSet<String>();
            for (Item it : ITEMS) {
                if (it.handed) continue;
                if (it.group == held) {
                    if (waits) waiting.add(it.id);
                    continue;
                }
                if (it.state != DL || it.waits || it.fetch.stop) {
                    held = it.group;
                    waits = (it.state == ASK || it.waits) && !it.fetch.stop;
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
                it.handed = true;
                over(it);
                save(c);
            }
        }
    }

    /** Off the list, in one step with the queue that has it now. */
    private static void over(final Item it) {
        MAIN.post(new Runnable() {
            public void run() {
                Unit.queue();
                ITEMS.remove(it);
            }
        });
    }

    /** This item and everything after it in the group stop; the user sees why on the first. What they have stays for
     *  the next try, but for bad's own zip: that was refused. */
    private static void fail(Context c, Item bad, String why) {
        for (Item it : ITEMS) {
            if (it.group != bad.group || it.idx < bad.idx) continue;
            it.fetch.end(false);
            it.file = null;
            it.waits = false;
            it.state = FAILED;
            it.error = it == bad ? why : c.getString(R.string.dep_failed).replace("%s", bad.name);
        }
        new File(Portal.downloadDir(c), zip(bad)).delete();
        sweep(c);
        save(c);
    }

    private static synchronized void load(Context c) {
        if (loaded) return;
        loaded = true;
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
        sweep(c);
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
            if (it.handed) continue; // after a restart the queue has it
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
