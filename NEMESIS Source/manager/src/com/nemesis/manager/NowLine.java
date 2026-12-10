package com.nemesis.manager;

import android.content.Context;

import java.io.File;
import java.util.List;

/** The home screen's line for what is installing or downloading now: "Map Pack · Installing 42%". */
final class NowLine {
    /** The line, and the running row's percent for a bar: -1 unknown (a sweep), -2 nothing runs (no bar). */
    static final class Now {
        String brief;
        int pct = -2;
    }

    private NowLine() {
    }

    /** null when nothing is running or waiting. */
    static Now read(Context c) {
        List<Queue.Job> jobs = Queue.list();
        List<Downloads.Item> dl = Downloads.items(c);
        Now n = null;
        int waiting = 0;
        for (int i = 0; i < jobs.size(); i++) {
            Queue.Job j = jobs.get(i);
            if (!j.active() || "repair".equals(j.action)) continue;
            if (n == null && "running".equals(j.state)) {
                n = new Now();
                n.pct = percent(Queue.firstLine(new File(Queue.SESSION, "ui.progress")));
                String verb = c.getString("uninstall".equals(j.action) ? R.string.uninstalling : R.string.installing);
                n.brief = j.name + " · " + strip(verb) + (n.pct >= 0 ? " " + n.pct + "%" : "");
            } else {
                waiting++;
            }
        }
        for (int i = 0; i < dl.size(); i++) {
            Downloads.Item it = dl.get(i);
            if (it.state != Downloads.DL || it.done) continue;
            if (n == null && it.started) {
                n = new Now();
                long cur = it.prog[0], max = it.prog[1];
                n.pct = max > 0 ? (int) Math.min(100, cur * 100 / max) : -1;
                n.brief = it.name + " · " + strip(c.getString(R.string.downloading)) + (n.pct >= 0 ? " " + n.pct + "%" : "");
            } else {
                waiting++;
            }
        }
        if (n == null && waiting == 0) return null;
        if (n == null) {
            n = new Now();
            n.brief = c.getString(R.string.now_waiting).replace("%d", String.valueOf(waiting));
        }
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
