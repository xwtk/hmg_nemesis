package com.nemesis.manager;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.os.FileObserver;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.io.File;
import java.io.FileInputStream;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Has what is on screen look again when something may have changed: a file of NEMESIS's, a USB drive, the connection, or
 *  something of the Manager's own (tell). It never says what: whoever looks reads all that it shows anew, so one look is
 *  enough for any number of changes, and none can be missed for good. For one that Android does not tell of there is a
 *  look every SAFE_MS all the same. On the main thread, but for tell. */
final class Watch {
    interface Eye {
        void look();
    }

    /** During a job files change many times a second: the first one is seen at once, and then no more than this often. */
    private static final int PACE_MS = 500;
    private static final int SAFE_MS = 5000;
    private static final String ROOT = "/data/nemesis/";
    /** The first is ROOT itself, where the lists of packages and services are put in place whole. */
    private static final String[] DIRS = {"", "queue", "usb-session", "apps", "pids", "settings"};
    private static final int EVENTS = FileObserver.CREATE | FileObserver.DELETE | FileObserver.MOVED_FROM | FileObserver.MOVED_TO
            | FileObserver.CLOSE_WRITE | FileObserver.DELETE_SELF | FileObserver.MOVE_SELF;
    /** Deleted, moved, unmounted (0x2000) or let go of (0x8000): what is there by that name now is another one. */
    static final int GONE = FileObserver.DELETE_SELF | FileObserver.MOVE_SELF | 0x2000 | 0x8000;

    static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final List<Eye> EYES = new ArrayList<Eye>();
    private static final Dir[] WATCHED = new Dir[DIRS.length];
    private static boolean started;
    /** A look is on its way that will see all that has changed until it begins. */
    private static boolean told;
    private static volatile long lookedAt;
    /** When the next look is due without being told, or 0. */
    private static long due;
    /** The folders' times as of the last look, null for none; when they had changed untold, and when Android told last. */
    private static String times;
    private static long untoldAt;
    private static volatile long heardAt;
    /** The drives are watched: one that was pulled out and put back has been noticed. */
    static volatile boolean drives;
    /** Counts what happened to the packages: a file's time only has whole seconds. */
    static volatile int apps;

    private static final Runnable TOLD = new Runnable() {
        public void run() {
            look();
        }
    };
    private static final Runnable DUE = new Runnable() {
        public void run() {
            look();
        }
    };
    /** Something had changed, and Android has still not told of it: the folders are watched anew. */
    private static final Runnable DEAF = new Runnable() {
        public void run() {
            if (heardAt >= untoldAt - 1000) return;
            CrashLog.note("update.log", "watch: found a change that was not told");
            for (Dir d : WATCHED) if (d != null) d.gone = true;
            tell();
        }
    };

    private Watch() {
    }

    /** e looks at once, and from then on. */
    static void open(Context c, Eye e) {
        if (EYES.isEmpty()) times = null;
        if (!EYES.contains(e)) EYES.add(e);
        if (!started) start(c.getApplicationContext());
        synchronized (Watch.class) {
            told = true;
        }
        MAIN.removeCallbacks(TOLD);
        MAIN.post(TOLD);
    }

    static void close(Eye e) {
        EYES.remove(e);
    }

    /** Something may have changed. From any thread; before the change is no good, after it always is. */
    static void tell() {
        synchronized (Watch.class) {
            if (told) return;
            told = true;
        }
        MAIN.postAtTime(TOLD, lookedAt + PACE_MS);
    }

    /** What is on screen changes by itself in ms: moving dots, a message that goes away. */
    static void again(long ms) {
        long t = Math.max(SystemClock.uptimeMillis() + ms, lookedAt + PACE_MS);
        if (due != 0 && due <= t) return;
        due = t;
        MAIN.removeCallbacks(DUE);
        MAIN.postAtTime(DUE, t);
    }

    private static void look() {
        boolean untold;
        // First of all: what changes from here on is for the next look.
        synchronized (Watch.class) {
            untold = !told;
            told = false;
        }
        MAIN.removeCallbacks(TOLD);
        MAIN.removeCallbacks(DUE);
        due = 0;
        lookedAt = SystemClock.uptimeMillis();
        if (EYES.isEmpty()) return;
        StringBuilder now = new StringBuilder();
        for (int i = 0; i < DIRS.length; i++) {
            File f = new File(ROOT + DIRS[i]);
            boolean open = f.canRead(); // or it cannot be watched
            if ((WATCHED[i] == null || WATCHED[i].gone) && open) {
                if (WATCHED[i] != null) WATCHED[i].stopWatching();
                WATCHED[i] = new Dir(f, i);
                WATCHED[i].startWatching();
            }
            // ROOT's also changes with what is not looked at
            if (i > 0 && open) now.append(f.lastModified()).append(' ');
        }
        if (untold && times != null && !times.equals(now.toString())) {
            untoldAt = lookedAt;
            MAIN.postDelayed(DEAF, 1000);
        }
        times = now.toString();
        for (Eye e : new ArrayList<Eye>(EYES)) if (EYES.contains(e)) e.look();
        again(SAFE_MS);
    }

    /** Android has one watch per folder and app, and stopping it ends it for all: so there is one, for every page. */
    private static final class Dir extends FileObserver {
        private final int at;
        volatile boolean gone;

        Dir(File f, int at) {
            super(f.getPath(), at == 0 ? EVENTS & ~FileObserver.CLOSE_WRITE : EVENTS);
            this.at = at;
        }

        @Override
        public void onEvent(int e, String name) {
            if ((e & GONE) != 0) gone = true;
            heardAt = SystemClock.uptimeMillis();
            if (at == 0 && !gone && !"packages.db".equals(name) && !"services.db".equals(name) && !Arrays.asList(DIRS).contains(name))
                return;
            if (at == 0 && !"services.db".equals(name) || DIRS[at].equals("apps")) apps++;
            tell();
        }
    }

    /** What `nemesis health` and `nemesis service list` go by: the services there are, what is kept of each, what runs under
     *  its number, and safe mode. That one is in a folder that cannot be watched, and only changes with a job or a restart. */
    static String services() {
        StringBuilder sb = new StringBuilder();
        for (String s : new String[] {"safe", "safeboot"}) {
            File f = new File(ROOT + "livepatch", s);
            sb.append(f.length()).append(' ').append(f.lastModified()).append('\n');
        }
        File db = new File(ROOT, "services.db");
        sb.append(db.lastModified()).append('\n').append(Queue.read(db, 65536));
        String[] names = new File(ROOT + "pids").list();
        if (names == null) return sb.toString();
        Arrays.sort(names);
        for (String n : names) {
            String s = Queue.read(new File(ROOT + "pids", n), 256).trim(), pid = s.split("\\s+")[0];
            sb.append(n).append(' ').append(s);
            if (pid.matches("\\d+")) sb.append(' ').append(Queue.read(new File("/proc/" + pid, "cmdline"), 256));
            sb.append('\n');
        }
        return sb.toString();
    }

    /** Downloads wait for a connection: from here on they are told of one, also while nothing is on screen. */
    static void listen(Context c) {
        if (!started) start(c.getApplicationContext());
    }

    private static void start(Context app) {
        started = true;
        IntentFilter f = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
        // The one above comes three seconds late when there is a connection again.
        f.addAction("android.net.conn.CONNECTIVITY_CHANGE_IMMEDIATE");
        f.addAction("android.net.wifi.WIFI_AP_STATE_CHANGED");
        app.registerReceiver(new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                Downloads.online(c.getApplicationContext());
                tell();
            }
        }, f);
        Thread t = new Thread("drives") {
            @Override
            public void run() {
                try {
                    drives();
                } catch (Throwable t) {
                    CrashLog.note("update.log", "watch: drives: " + t + " " + t.getCause());
                }
                drives = false;
            }
        };
        t.setDaemon(true);
        t.start();
    }

    /** Waits for the kernel to say that something was mounted or unmounted. Android's own word comes later, and not for a
     *  drive that NEMESIS mounted. Os.poll is hidden in Android 4.4. */
    private static void drives() throws Exception {
        FileInputStream in = new FileInputStream("/proc/mounts");
        Class<?> one = Class.forName("libcore.io.StructPollfd"), k = Class.forName("libcore.io.OsConstants");
        Object os = Class.forName("libcore.io.Libcore").getField("os").get(null), fd = one.newInstance();
        one.getField("fd").set(fd, in.getFD());
        one.getField("events").setShort(fd, (short) (k.getField("POLLERR").getInt(null) | k.getField("POLLPRI").getInt(null)));
        Object fds = Array.newInstance(one, 1);
        Array.set(fds, 0, fd);
        Method poll = Class.forName("libcore.io.Os").getMethod("poll", fds.getClass(), int.class);
        String had = Stick.mounts();
        // Another drive may have come in before this began.
        Stick.same();
        drives = true;
        while (true) {
            poll.invoke(os, fds, -1);
            String now = Stick.mounts();
            if (now.equals(had)) continue;
            had = now;
            Stick.arrived();
            heardAt = SystemClock.uptimeMillis();
            tell();
        }
    }
}
