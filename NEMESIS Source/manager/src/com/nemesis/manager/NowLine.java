package com.nemesis.manager;

import android.content.Context;

import java.io.File;
import java.util.List;

/** What is installing or downloading now, for the package's row on the home screen: "Installing 42%". */
final class NowLine {
    /** The line, and the running row's percent for a bar: -1 unknown (a sweep), -2 nothing runs (no bar). */
    static final class Now {
        String brief;
        int pct = -2;
        /** The package that is running, for its row in My Packages; null when everything only waits. */
        String id;
        String name;
        /** "Installing 42%": brief without the name. */
        String doing;
        /** Arriving (a download or an install), not leaving. */
        boolean incoming;
    }

    private NowLine() {
    }

    /** null when nothing is running or waiting. */
    static Now read(Context c) {
        List<Queue.Job> jobs = Queue.list();
        List<Downloads.Item> dl = Downloads.items(c);
        Now n = null;
        // The first one that only waits: shown when nothing runs, so its row does not come and go between steps.
        Now first = null;
        int waiting = 0;
        for (int i = 0; i < jobs.size(); i++) {
            Queue.Job j = jobs.get(i);
            if (!j.active() || "repair".equals(j.action)) continue;
            if (n == null && "running".equals(j.state)) {
                n = new Now();
                n.pct = percent(Queue.firstLine(new File(Queue.SESSION, "ui.progress")));
                String verb = c.getString("uninstall".equals(j.action) ? R.string.uninstalling : R.string.installing);
                n.id = j.id;
                n.name = j.name;
                n.incoming = !"uninstall".equals(j.action);
                n.doing = strip(verb) + (n.pct >= 0 ? " " + n.pct + "%" : "");
                n.brief = j.name + " · " + n.doing;
            } else {
                waiting++;
                if (first == null)
                    first = wait(j.id, j.name, !"uninstall".equals(j.action),
                            c.getString("uninstall".equals(j.action) ? R.string.queued_uninstall : R.string.queued));
            }
        }
        for (int i = 0; i < dl.size(); i++) {
            Downloads.Item it = dl.get(i);
            if (it.state != Downloads.DL) continue;
            if (it.done) {
                // Downloaded, and its install job is not in the queue yet.
                if (first == null) first = wait(it.id, it.name, true, c.getString(R.string.queued));
                continue;
            }
            if (n == null && it.started) {
                n = new Now();
                long cur = it.prog[0], max = it.prog[1];
                n.pct = max > 0 ? (int) Math.min(100, cur * 100 / max) : -1;
                n.id = it.id;
                n.name = it.name;
                n.incoming = true;
                n.doing = strip(c.getString(R.string.downloading)) + (n.pct >= 0 ? " " + n.pct + "%" : "");
                n.brief = it.name + " · " + n.doing;
            } else {
                waiting++;
                if (first == null) first = wait(it.id, it.name, true, c.getString(R.string.waiting_download));
            }
        }
        if (n != null) return n;
        if (first != null) return first;
        if (waiting == 0) return null;
        n = new Now();
        n.brief = c.getString(R.string.now_waiting).replace("%d", String.valueOf(waiting));
        return n;
    }

    private static Now wait(String id, String name, boolean incoming, String text) {
        Now n = new Now();
        n.id = id;
        n.name = name;
        n.incoming = incoming;
        n.doing = strip(text);
        n.brief = name + " · " + n.doing;
        n.pct = -1;
        return n;
    }

    /** "Installing…" without its dots, to sit before a percent. */
    static String strip(String s) {
        return s.endsWith("…") ? s.substring(0, s.length() - 1) : s;
    }

    /** ui.progress "type max cur" as a percent, -1 when there is none. */
    static int percent(String line) {
        String[] t = line == null ? new String[0] : line.trim().split("\\s+");
        if (t.length < 3) return -1;
        try {
            int type = Integer.parseInt(t[0]), max = Integer.parseInt(t[1]), cur = Integer.parseInt(t[2]);
            if (type == 0) return Math.max(0, Math.min(100, cur));
            return max <= 0 ? -1 : (int) (Math.max(0, Math.min(max, cur)) * 100L / max);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
