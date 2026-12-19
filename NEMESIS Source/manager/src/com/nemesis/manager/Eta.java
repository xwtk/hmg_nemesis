package com.nemesis.manager;

import android.content.Context;
import android.os.SystemClock;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/** Time left, shown after a running row's percent: "42%, about 3 min left".
 *  An install's comes from ui.eta, the epoch second LivePatch expects porting to end (it learns
 *  this unit's seconds per MB for each kind of step, see livepatch.c eta_write). A download's
 *  comes from its average speed. Both count down between updates and never jump up by a little. */
final class Eta {
    /** A later end replaces the shown one only when it adds more than a quarter. */
    private static final double JUMP_UP = 1.25;
    /** A download says nothing for its first seconds, while the speed settles. */
    private static final long DL_QUIET_MS = 4000;
    /** Nor when it stalls: the speed falls towards zero and the time left has no meaning. */
    private static final long DL_MAX_MS = 3 * 3600000L;

    private static final class Shown {
        long endMs;
    }

    private static final Map<Object, Shown> shown = new HashMap<Object, Shown>();

    private static final class Speed {
        long startMs, lastMs, lastBytes;
        /** bytes per ms, -1 until measured. */
        double rate = -1;
    }

    private static final Map<Object, Speed> speeds = new HashMap<Object, Speed>();

    private Eta() {
    }

    /** The running job's time left from ui.eta in dir, or null when there is none. key: the job. */
    static String job(Context c, File dir, String key) {
        String line = Queue.firstLine(new File(dir, "ui.eta"));
        if (line == null || line.length() == 0) {
            synchronized (shown) {
                shown.remove(key);
            }
            return null;
        }
        long end;
        try {
            end = Long.parseLong(line.trim()) * 1000L;
        } catch (NumberFormatException e) {
            return null;
        }
        return text(c, smooth(key, end));
    }

    /** A download's time left, or null while its speed is still unknown. */
    static String download(Context c, Portal.Fetch key) {
        long now = SystemClock.elapsedRealtime(), bytes = key.got, size = key.size;
        Speed s;
        synchronized (speeds) {
            s = speeds.get(key);
            if (s == null && speeds.size() > 32) speeds.clear();
            if (s == null || bytes < s.lastBytes) {
                s = new Speed();
                s.startMs = s.lastMs = now;
                s.lastBytes = bytes;
                speeds.put(key, s);
                return null;
            }
            long dt = now - s.lastMs;
            if (dt >= 500) {
                double r = (bytes - s.lastBytes) / (double) dt;
                s.rate = s.rate < 0 ? r : s.rate * 0.8 + r * 0.2;
                s.lastMs = now;
                s.lastBytes = bytes;
            }
            if (size <= 0 || s.rate <= 0 || now - s.startMs < DL_QUIET_MS) return null;
        }
        long left = (long) ((size - bytes) / s.rate);
        return left > DL_MAX_MS ? null : text(c, smooth(key, System.currentTimeMillis() + left));
    }

    /** ms left after smoothing: an earlier end is taken at once, a later one only when it adds over 25%. */
    private static long smooth(Object key, long endMs) {
        long now = System.currentTimeMillis();
        synchronized (shown) {
            Shown s = shown.get(key);
            if (s == null && shown.size() > 32) shown.clear();
            if (s == null) {
                s = new Shown();
                s.endMs = endMs;
                shown.put(key, s);
            } else if (endMs < s.endMs) {
                s.endMs = endMs;
            } else {
                long had = Math.max(s.endMs - now, 30000);
                if (endMs - now > had * JUMP_UP) s.endMs = endMs;
            }
            return s.endMs - now;
        }
    }

    /** "Almost done", "Under a minute left", "About 3 min left",
     *  "About 1 hr 20 min left". */
    static String text(Context c, long ms) {
        if (ms <= 5000) return c.getString(R.string.eta_almost);
        if (ms < 60000) return c.getString(R.string.eta_under_min);
        long min = Math.max(1, Math.round(ms / 60000.0)), h = min / 60, m = min % 60;
        String span = h == 0 ? unit(c, m, R.string.eta_min_one, R.string.eta_min)
                : m == 0 ? unit(c, h, R.string.eta_hour_one, R.string.eta_hour)
                : unit(c, h, R.string.eta_hour_one, R.string.eta_hour) + " " + unit(c, m, R.string.eta_min_one, R.string.eta_min);
        return c.getString(R.string.eta_approx).replace("%s", span);
    }

    private static String unit(Context c, long n, int one, int many) {
        return n == 1 ? c.getString(one) : c.getString(many).replace("%d", String.valueOf(n));
    }

    /** "42%" and the time left, joined. */
    static String join(String count, String eta) {
        if (eta == null) return count;
        if (count == null || count.length() == 0) return eta;
        return count + ", " + Character.toLowerCase(eta.charAt(0)) + eta.substring(1);
    }
}
