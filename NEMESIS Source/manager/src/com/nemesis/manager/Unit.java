package com.nemesis.manager;

import android.content.Context;
import android.os.SystemClock;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** What every page goes by, looked at once for all of them: the connection, the install queue, what is installed
 *  (Installed), a USB drive (Stick) and what nemesis says of its health. Watch says when; what has changed is then read on
 *  another thread, and the page on screen hears of it at once (Page.poll). On the main thread. */
final class Unit {
    private static final int STICK_MS = 2000;
    /** There is a connection, as of the last look. */
    static boolean online;
    /** The install queue, as of the last look. */
    static List<Queue.Job> jobs = new ArrayList<Queue.Job>();
    /** Packages whose job is over while what is installed has not been read since: no update of theirs waits. */
    static final Set<String> OVER = new HashSet<String>();
    /** Another one when something was installed or uninstalled since. What a job under way does is told of when it is over. */
    static volatile String moved;
    /** When the USB drive was last asked for what is on it. */
    private static long stickAt;

    private static final Kept<Health.State> HEALTH = new Kept<Health.State>(30000) {
        @Override
        String basis() {
            Health.State s = now();
            // It then names the package installed last.
            return Watch.services() + (s != null && s.safe > 1 ? moved : "");
        }

        @Override
        Health.State ask() {
            return Health.parse(Cli.run("health"));
        }
    };

    private Unit() {
    }

    /** What `nemesis health` said last; null until it has, or when it did not answer. */
    static Health.State health() {
        return HEALTH.failed() ? null : HEALTH.now();
    }

    /** Whatever can change by itself. A page's poll() comes after it. */
    static void look(Context c) {
        online = Portal.connected(c);
        if (online) Feedback.sync(c);
        queue();
        boolean busy = Queue.busy(jobs);
        if (!busy) moved = Queue.moved();
        due(HEALTH);
        // While something is under way its files come and go.
        if (!busy || Installed.KEPT.owed()) due(Installed.KEPT);
        if (Stick.same() || Stick.reading) return;
        // One that gives no answer is asked again after a while.
        long now = SystemClock.elapsedRealtime(), left = stickAt + STICK_MS - now;
        if (left > 0) {
            Watch.again(left);
            return;
        }
        stickAt = now;
        Page.background(new Runnable() {
            public void run() {
                Stick.read();
                told(null);
            }
        });
    }

    /** Reads the queue. What is installed is asked for again after each job that is over. */
    static void queue() {
        List<Queue.Job> had = jobs;
        jobs = Queue.list();
        Set<String> here = new HashSet<String>(), active = new HashSet<String>();
        for (Queue.Job j : jobs) {
            String key = j.seq + j.id; // the numbers start over when the queue is empty
            here.add(key);
            if (j.active()) active.add(key);
        }
        for (Queue.Job j : had) {
            boolean gone = !here.contains(j.seq + j.id);
            if (gone) OVER.add(j.id);
            if (gone || j.active() && !active.contains(j.seq + j.id)) Installed.KEPT.stale();
        }
    }

    /** A page opens: what is installed is looked at more closely than each time. */
    static void opened() {
        read(Installed.KEPT);
    }

    /** Reads k when what it goes by has changed, or nemesis gave no answer a while ago. */
    static void due(Kept<?> k) {
        long left = k.left();
        if (left == 0) read(k);
        else if (left > 0) Watch.again(left);
    }

    private static void read(final Kept<?> k) {
        k.claim();
        final List<String> over = k == Installed.KEPT ? new ArrayList<String>(OVER) : new ArrayList<String>();
        final Object was = k.now();
        final boolean failed = k.failed();
        Page.background(new Runnable() {
            public void run() {
                try {
                    k.get();
                } finally {
                    // Without anything new there is nothing to draw, and the next look comes all the same
                    if (k.now() != was || k.failed() != failed || !over.isEmpty()) told(over);
                }
            }
        });
    }

    /** Something was read, since the jobs of these ended (or null). From any thread. */
    private static void told(final List<String> over) {
        Watch.MAIN.post(new Runnable() {
            public void run() {
                if (over != null) OVER.removeAll(over);
                Page.told();
            }
        });
    }
}
