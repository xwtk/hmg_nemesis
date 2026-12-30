package com.nemesis.manager;

import android.os.FileObserver;
import android.os.SystemClock;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;

/** Reads a log, and whatever is added to it from then on, until it is closed. Runs off the main thread; the page takes
 *  the rows from it when it is ready for them. */
final class LogFeed implements Runnable {
    /** nemesis starts a log over once it is longer than this, and no page shows more. */
    static final int CAP = 2 * 1024 * 1024;
    /** A file that grows all the time is read this often; one that Android says nothing of, as often as the second. */
    private static final int PACE_MS = 400, SAFE_MS = 5000;
    /** Android has one watch per file and app, and stopping it ends it for all: so there is one, for the feed that
     *  asked last. */
    private static FileObserver eye;
    private static LogFeed eyeOf;
    /** The file has changed since it was last read; and it is not the watched one any more. */
    private boolean stirred, lost;
    /** Logcat first brings all that the head unit has kept, some megabytes at most. That is over when less than POUR
     *  bytes came in POUR_MS, and is not waited for longer than POUR_MOST_MS. */
    private static final int POUR = 32 * 1024, POUR_MS = 200, POUR_MOST_MS = 3000;
    /** The file to read, or null for logcat. */
    private final File file;
    /** What nemesis prints the log with when this app may not read the file. */
    private final String[] ask;
    /** Run after rows came in, and once the first ones are there. */
    private final Runnable news;
    /** Rows that the page has not taken yet, and the characters in them. */
    private ArrayList<String> rows = new ArrayList<String>();
    private int chars;
    /** How many of the page's last rows these replace: a line that had not ended yet. */
    private int again;
    /** The page has taken some already. */
    private boolean taken;
    /** All that was there at the start has been read. */
    private boolean whole;
    private boolean closed;
    private Process logcat;
    /** Since when logcat runs, and for ready() how much came until when. */
    private long since, lookedAt;
    private int got, before;

    LogFeed(File file, Runnable news, String... ask) {
        this.file = file;
        this.news = news;
        this.ask = ask;
    }

    public void run() {
        try {
            if (file == null) logcat();
            else if (file.canRead()) follow();
            else once(split(Cli.run(ask)));
        } catch (IOException e) {
            // Closed, or the log is gone: what came so far stays.
        } catch (InterruptedException e) {
            // Nobody does that.
        } finally {
            synchronized (this) {
                whole = true;
            }
            unwatch();
            news.run();
        }
    }

    synchronized void close() {
        closed = true;
        notifyAll();
        if (logcat != null) end(logcat);
    }

    /** False while the log's first rows are still coming in. */
    synchronized boolean ready() {
        if (whole) return true;
        if (logcat == null) return false;
        long now = SystemClock.elapsedRealtime();
        if (now - since > POUR_MOST_MS) return true;
        if (now - lookedAt < POUR_MS) return false;
        boolean over = before > 0 && got - before < POUR;
        lookedAt = now;
        before = got;
        return over;
    }

    /** Logcat, which does not say when ready() turns true. */
    boolean pours() {
        return file == null;
    }

    /** Puts what came since the last time into l; trim: and lets go of l's oldest rows past CAP. False for nothing new. */
    synchronized boolean into(LogLines l, boolean trim) {
        taken = true;
        if (rows.isEmpty()) return false;
        l.add(rows, again, trim ? CAP : Integer.MAX_VALUE);
        rows = new ArrayList<String>();
        chars = again = 0;
        notifyAll();
        return true;
    }

    /** drop: how many of the last rows these replace. */
    private synchronized void put(List<String> more, int drop) throws InterruptedException {
        // The page takes none while a finger is on it.
        while (taken && chars > CAP && !closed) wait();
        for (; drop > 0 && !rows.isEmpty(); drop--) chars -= rows.remove(rows.size() - 1).length();
        again += drop;
        for (String s : more) chars += s.length();
        rows.addAll(more);
        if (!taken) chars = trim(rows, chars, CAP);
        news.run();
    }

    private void watch() {
        synchronized (LogFeed.class) {
            synchronized (this) {
                if (closed) return;
                lost = false;
            }
            if (eye != null) eye.stopWatching();
            eyeOf = this;
            eye = new FileObserver(file.getPath(), FileObserver.MODIFY | FileObserver.ATTRIB | FileObserver.CLOSE_WRITE
                    | FileObserver.DELETE_SELF | FileObserver.MOVE_SELF) {
                @Override
                public void onEvent(int e, String name) {
                    synchronized (LogFeed.this) {
                        stirred = true;
                        lost |= (e & Watch.GONE) != 0;
                        LogFeed.this.notifyAll();
                    }
                }
            };
            eye.startWatching();
        }
    }

    private void unwatch() {
        synchronized (LogFeed.class) {
            if (eyeOf != this) return;
            eye.stopWatching();
            eye = null;
            eyeOf = null;
        }
    }

    /** Takes the oldest rows away until no more than most of their chars characters are left; returns how many are. */
    static int trim(ArrayList<String> rows, int chars, int most) {
        int n = 0;
        while (chars > most && n < rows.size() - 1) chars -= rows.get(n++).length();
        if (n > 0) rows.subList(0, n).clear();
        return chars;
    }

    private void once(List<String> all) throws InterruptedException {
        if (!blank(all)) put(all, 0);
    }

    private void follow() throws IOException, InterruptedException {
        // Where the last line starts, and how many rows of it are out already in case it had not ended
        long line = 0;
        int open = 0;
        long seen = 0;
        boolean anew = true, told = true;
        while (true) {
            if (anew) watch();
            // First of all: what is added from here on is for the next time.
            synchronized (this) {
                stirred = false;
            }
            long readAt = SystemClock.uptimeMillis(), len = file.length();
            // It changed, and nobody said so: that is another file by now.
            anew = !told && len != seen;
            // nemesis has started it over. What was added just before that is only in its .1 file.
            if (len < seen) seen = line = open = 0;
            if (len > seen) {
                long from = Math.max(line, len - CAP);
                byte[] b = bytes(from, (int) (len - from));
                int end = b.length;
                while (end > 0 && b[end - 1] != '\n') end--;
                List<String> more = split(new String(b, 0, end, "UTF-8"));
                List<String> last = split(new String(b, end, b.length - end, "UTF-8"));
                more.addAll(last);
                if (seen > 0 || !blank(more)) {
                    put(more, open);
                    open = last.size();
                }
                line = from + end;
                seen = from + b.length;
            }
            boolean first;
            synchronized (this) {
                first = !whole;
                whole = true;
            }
            if (first) news.run();
            synchronized (this) {
                if (!stirred && !anew && !closed) wait(SAFE_MS);
                told = stirred;
                anew |= lost;
                if (closed) return;
            }
            long rest = readAt + PACE_MS - SystemClock.uptimeMillis();
            if (rest > 0) SystemClock.sleep(rest);
        }
    }

    private static boolean blank(List<String> rows) {
        for (String s : rows) if (s.trim().length() > 0) return false;
        return true;
    }

    private byte[] bytes(long from, int n) throws IOException {
        RandomAccessFile f = new RandomAccessFile(file, "r");
        try {
            byte[] b = new byte[n];
            f.seek(from);
            int len = 0, more;
            while (len < n && (more = f.read(b, len, n - len)) > 0) len += more;
            return len == n ? b : java.util.Arrays.copyOf(b, len);
        } finally {
            f.close();
        }
    }

    private void logcat() throws IOException, InterruptedException {
        // A root shell: `nemesis log logcat` only answers once logcat has ended. The shell's input ends when this side is
        // closed, also when the Manager dies, and logcat with it.
        Process p = new ProcessBuilder("/system/xbin/nemesis", "root").redirectErrorStream(true).start();
        synchronized (this) {
            logcat = p;
            since = lookedAt = SystemClock.elapsedRealtime();
            if (closed) end(p);
        }
        p.getOutputStream().write("logcat -v time & read x; kill $!\n".getBytes());
        p.getOutputStream().flush();
        InputStream in = p.getInputStream();
        byte[] b = new byte[65536];
        int n = 0, more;
        while ((more = in.read(b, n, b.length - n)) > 0) {
            n += more;
            int end = n;
            while (end > 0 && b[end - 1] != '\n') end--;
            // The rest of a line comes with the next bytes.
            if (end == 0 && n < b.length) continue;
            if (end == 0) end = n;
            put(split(new String(b, 0, end, "UTF-8")), 0);
            System.arraycopy(b, end, b, 0, n - end);
            n -= end;
            synchronized (this) {
                got += more;
            }
        }
    }

    private static void end(Process p) {
        try {
            p.getOutputStream().close();
        } catch (IOException e) {
            // It has ended already.
        }
        p.destroy();
    }

    /** A longer line goes on in the next row: a row is laid out in one go. */
    private static final int LONG = 2000;

    static List<String> split(String text) {
        ArrayList<String> out = new ArrayList<String>();
        int end = -1;
        for (int from = 0; from < text.length(); ) {
            if (end < from) end = text.indexOf('\n', from);
            if (end < 0) end = text.length();
            boolean part = end - from > LONG;
            int to = part ? from + LONG : end, next = part ? to : end + 1;
            while (!part && to > from && text.charAt(to - 1) == '\r') to--;
            out.add(text.substring(from, to));
            from = next;
        }
        return out;
    }
}
