package com.nemesis.manager;

import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.ListView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One log at a time: NEMESIS's, logcat, or a package service's ("open" names it). It opens at its end and follows what
 *  is added there; scrolled away from the end it stays where it is, and a button goes back there. */
public class LogActivity extends Page {
    private static final String NEMESIS = "nemesis";
    private static final String LOGCAT = "logcat";
    private static final File DIR = new File("/data/nemesis/logs");
    /** Rows, some ten screens of them: a longer log has the handle. */
    private static final int MANY = 150;
    /** NEMESIS, LOGCAT, or "<pkg>/<svc>" of a per-service log. */
    private String current = NEMESIS;
    /** The source whose text is on screen, or null, and that text. */
    private String shown;
    private LogLines lines;
    /** Reads current while the page is in front, or null. */
    private LogFeed feed;
    /** lines are from feed, not from one before it. */
    private volatile boolean live;
    /** more is on its way, and will show all that has come in until it begins. */
    private volatile boolean coming;
    private final Runnable more = new Runnable() {
        public void run() {
            coming = false;
            if (feed == null) return;
            if (live) follow();
            else if (feed.ready()) show();
            // Logcat does not say when all it had is there.
            else if (feed.pours()) more(50);
        }
    };
    /** From the feed, on its thread. Logcat never rests: new rows show at once, and then no more than this often. */
    private static final int PACE_MS = 500;
    private volatile long followedAt;
    private final Runnable news = new Runnable() {
        public void run() {
            more(live ? (int) Math.max(0, followedAt + PACE_MS - SystemClock.elapsedRealtime()) : 0);
        }
    };
    /** Where the page stood before it was made again, or null. */
    private Bundle place;
    private ListView log;
    private Handle handle;
    /** The copy to the USB drive goes on when the page is closed, so every page shows how it stands. COPIED is for a
     *  moment only. */
    private static final int IDLE = 0, COPYING = 1, COPIED = 2, COPIED_MS = 4000;
    private static int copy = IDLE;
    private static long copiedAt;
    /** Why it failed, until a page has said so; 0 for nothing. */
    private static int copyFault;
    /** copy as this page shows it. */
    private int copyShown = -1;
    /** Package names by id, once read. */
    private Map<String, String> names = new HashMap<String, String>();

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (!open(LOGS, false, getString(R.string.logs), R.layout.log_tools, R.layout.log_body)) return;
        findViewById(R.id.log_plate).setBackgroundDrawable(new Look.Bevel(this, 16)
                .dress(R.color.log_bg, R.color.log_bg, R.color.line, R.color.line));
        log = (ListView) findViewById(R.id.log_lines);
        log.setEmptyView(findViewById(R.id.log_wait));
        handle = (Handle) findViewById(R.id.log_handle);
        Btn end = (Btn) findViewById(R.id.btn_end);
        end.setText(Glyph.text(this, Glyph.END, 24, ""));
        handle.fill(log, end);
        take(getIntent());
        if (saved != null) {
            current = saved.getString("current", NEMESIS);
            place = saved.getBundle("place");
        }
        boolean small = Ui.narrow(this);
        findViewById(R.id.btn_copy).setVisibility(small ? View.GONE : View.VISIBLE);
        findViewById(R.id.btn_clear).setVisibility(small ? View.GONE : View.VISIBLE);
        Btn menu = (Btn) findViewById(R.id.btn_menu);
        menu.setVisibility(small ? View.VISIBLE : View.GONE);
        menu.setText(Glyph.text(this, Glyph.MENU, 24, ""));
        View.OnClickListener tools = new View.OnClickListener() {
            public void onClick(View v) {
                if (v.getId() == R.id.btn_source) sources();
                else if (v.getId() == R.id.btn_copy) Ui.menu(v, new String[] {getString(R.string.copy_all),
                        getString(R.string.copy_one)}, -1, 240, new Ui.Pick() {
                    public void at(int i) {
                        copy(i == 0);
                    }
                });
                else if (v.getId() == R.id.btn_clear) askClear();
                else Ui.menu(v, new String[] {getString(R.string.copy_all_usb), getString(R.string.copy_one_usb),
                        getString(R.string.clear_log)}, -1, 300, new Ui.Pick() {
                    public void at(int i) {
                        if (i < 2) copy(i == 0);
                        else askClear();
                    }
                });
            }
        };
        for (int id : new int[] {R.id.btn_source, R.id.btn_copy, R.id.btn_clear, R.id.btn_menu})
            findViewById(id).setOnClickListener(tools);
        showCopy();
        background(new Runnable() {
            public void run() {
                final Map<String, String> m = new HashMap<String, String>();
                for (String[] p : Installed.parse(Cli.run("pkg-list"))) m.put(p[0], p[1]);
                ui(new Runnable() {
                    public void run() {
                        names = m;
                        name();
                    }
                });
            }
        });
    }

    private void take(Intent i) {
        String key = i.getStringExtra("open");
        if (key != null) current = key;
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        take(i);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("current", current);
        out.putBundle("place", shown == null ? place : lines.place(log));
    }

    /** Also after the clear-log popup closes. */
    @Override
    protected void onResume() {
        super.onResume();
        if (log != null) load();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stop();
    }

    private void name() {
        ((Btn) findViewById(R.id.btn_source)).setText(Glyph.after(this, label(current, services()), Glyph.DOWN, 22));
    }

    /** all: services(), to tell a package's several logs apart. */
    private String label(String key, List<String> all) {
        if (NEMESIS.equals(key)) return getString(R.string.log_nemesis);
        if (LOGCAT.equals(key)) return getString(R.string.log_logcat);
        String id = key.substring(0, key.indexOf('/')), name = names.get(id);
        int n = 0;
        for (String other : all) if (other.startsWith(id + "/")) n++;
        return (name == null ? id : name) + (n > 1 ? ": " + key.substring(id.length() + 1) : "");
    }

    private void sources() {
        List<String> all = services();
        final List<String> keys = new ArrayList<String>(all);
        keys.add(0, NEMESIS);
        keys.add(1, LOGCAT);
        String[] items = new String[keys.size()];
        for (int i = 0; i < items.length; i++) items[i] = label(keys.get(i), all);
        Ui.menu(findViewById(R.id.btn_source), items, keys.indexOf(current), 350, new Ui.Pick() {
            public void at(int i) {
                current = keys.get(i);
                // The same one again: its end, as it is now
                shown = null;
                load();
            }
        });
    }

    private void askClear() {
        startActivity(new Intent(this, DialogActivity.class).putExtra("nemesis_mode", "confirm_clear_log")
                .putExtra("nemesis_id", current).putExtra("nemesis_message",
                        getString(R.string.confirm_clear_log).replace("%s", label(current, services()))));
    }

    /** all: every log and logcat; else the one on screen. */
    private void copy(final boolean all) {
        if (copy == COPYING) return;
        copy = COPYING;
        final String one = all ? null : current;
        note(null, false, true);
        showCopy();
        background(new Runnable() {
            public void run() {
                int bad = R.string.copy_fail;
                try {
                    bad = copyAll(one);
                } finally {
                    final int fault = all || bad != R.string.copy_fail ? bad : R.string.copy_one_fail;
                    handler.post(new Runnable() {
                        public void run() {
                            copy = fault == 0 ? COPIED : IDLE;
                            copiedAt = SystemClock.elapsedRealtime();
                            copyFault = fault;
                            if (top instanceof LogActivity) ((LogActivity) top).showCopy();
                        }
                    });
                }
            }
        });
    }

    @Override
    void poll() {
        super.poll();
        showCopy();
        if (live || feed == null) follow();
        else more(0);
    }

    private void more(int ms) {
        if (coming) return;
        coming = true;
        handler.postDelayed(more, ms);
    }

    /** On the button, or over the page where that is in a menu; a fault always there. */
    private void showCopy() {
        if (copy == COPIED) {
            long left = copiedAt + COPIED_MS - SystemClock.elapsedRealtime();
            if (left <= 0) copy = IDLE;
            else Watch.again(left);
        }
        if (copy != copyShown) {
            copyShown = copy;
            Btn b = (Btn) findViewById(R.id.btn_copy);
            // The buttons beside it stay where they are.
            b.setMinWidth(b.getWidth());
            b.usable(copy != COPYING);
            b.setText(copy == IDLE ? Glyph.text(this, Glyph.USB, 22, Glyph.after(this, getString(R.string.copy_usb),
                    Glyph.DOWN, 20)) : Glyph.text(this, copy == COPIED ? Glyph.CHECK : Glyph.USB, 22,
                    getString(copy == COPYING ? R.string.copying_short : R.string.copied_short)));
            if (Ui.narrow(this)) note(copy == IDLE ? null : getText(copy == COPYING ? R.string.copying : R.string.copied), false, true);
        }
        if (copyFault == 0) return;
        note(getText(copyFault), true, false);
        copyFault = 0;
    }

    /** Empties one log: NEMESIS, LOGCAT or "<pkg>/<svc>". Writers append, so a running service keeps logging. */
    static boolean clear(String key) {
        if (LOGCAT.equals(key)) return Cli.runRc("log", "logcat", "-c") == 0;
        String script;
        if (NEMESIS.equals(key)) {
            script = "for f in /data/nemesis/nemesis.log /data/local/tmp/nemesis/nemesis.log; do"
                    + " [ -f $f ] && : > $f; done; true";
        } else if (key != null && key.matches("[A-Za-z0-9._-]+/[A-Za-z0-9._-]+") && !key.startsWith(".")) {
            String f = DIR + "/" + key + ".log";
            script = "[ -f " + f + " ] && : > " + f;
        } else {
            return false;
        }
        return Cli.runRc("root", "-c", script) == 0;
    }

    private void load() {
        name();
        stop();
        // The same log again stays up until its new text is there.
        if (!current.equals(shown)) {
            shown = null;
            say(null);
            handle.show(false);
            handle.rows(null);
        }
        feed = feed(current);
        background(feed);
    }

    private void stop() {
        if (feed != null) feed.close();
        feed = null;
        live = false;
    }

    private void show() {
        if (shown != null) place = lines.place(log);
        shown = current;
        lines = new LogLines(this);
        feed.into(lines, true);
        say(getText(R.string.log_is_empty));
        handle.show(lines.getCount() > MANY);
        handle.rows(lines);
        lines.go(log, place);
        place = null;
        live = true;
    }

    /** What the log got since the last time. At its end the page goes along with it, and lets go of the oldest rows. */
    private void follow() {
        // While someone moves it: the handle tells when that is over (Watch).
        if (shown == null || feed != null && !live || !handle.still()) return;
        // Its place is not known yet. An empty list is not on screen and has none.
        if (log.isLayoutRequested() && lines.getCount() > 0) {
            more(50);
            return;
        }
        boolean end = lines.atEnd(log);
        if (feed == null) {
            if (end) load();
            return;
        }
        // Nobody reads that far: from here on the log is read again once the page is back at the end.
        if (!end && lines.size() > 2 * LogFeed.CAP) {
            stop();
            return;
        }
        if (!feed.into(lines, end)) return;
        followedAt = SystemClock.elapsedRealtime();
        handle.show(lines.getCount() > MANY);
        if (end) log.setSelection(lines.getCount() - 1);
    }

    /** In place of the lines, as long as there are none. */
    private void say(CharSequence text) {
        ((Wait) findViewById(R.id.log_wait)).say(text);
    }

    /** A file that this app may not read comes from nemesis, its end only and as it is now. */
    private LogFeed feed(String src) {
        if (LOGCAT.equals(src)) return new LogFeed(null, news);
        if (!NEMESIS.equals(src)) return new LogFeed(file(src), news, "log", "service", src);
        File own = new File("/data/nemesis/nemesis.log"), early = new File("/data/local/tmp/nemesis/nemesis.log");
        return new LogFeed(own.length() == 0 && early.length() > 0 && early.canRead() ? early : own, news, "log", "dump");
    }

    /** "<pkg>/<svc>" for each .log under /data/nemesis/logs/<pkg>/<svc>.log, sorted. */
    static List<String> services() {
        List<String> out = new ArrayList<String>();
        File[] pkgs = DIR.listFiles();
        if (pkgs == null) return out;
        for (int i = 0; i < pkgs.length; i++) {
            File[] files = pkgs[i].listFiles();
            if (files == null) continue;
            for (int j = 0; j < files.length; j++) {
                String name = files[j].getName();
                if (!name.endsWith(".log")) continue;
                out.add(pkgs[i].getName() + "/" + name.substring(0, name.length() - 4));
            }
        }
        Collections.sort(out);
        return out;
    }

    static File file(String key) {
        return new File(DIR, key + ".log");
    }

    /** Every log, and logcat. */
    private static void copyEvery(File dst, int[] n) {
        copyTree(DIR, dst, n);
        copyTree(new File("/data/local/tmp/nemesis/logs"), dst, n);
        copyFile(new File("/data/local/tmp/nemesis/nemesis.log"), new File(dst, "nemesis.log.tmp"), n);
        copyFile(new File("/data/local/tmp/nemesis/nemesis.log.1"), new File(dst, "nemesis.log.tmp.1"), n);
        logcat(new File(dst, "logcat.txt"), n);
        /* The live daemon log, its rotated copy, and the package logs sit
         * beside logs/, not under it, so the tree walks above skip them. */
        File[] flat = new File("/data/nemesis").listFiles();
        if (flat != null) {
            for (int i = 0; i < flat.length; i++) {
                String name = flat[i].getName();
                if (!flat[i].isFile()) continue;
                if (!name.endsWith(".log") && !name.endsWith(".log.1")) continue;
                copyFile(flat[i], new File(dst, name), n);
            }
        }
        // What failed and stopped jobs printed: their rows show the last line only
        File[] jobs = new File(Queue.DIR).listFiles();
        if (jobs != null) for (File f : jobs) {
            String name = f.getName();
            if (name.endsWith(".out") || name.endsWith(".job")) copyFile(f, new File(dst, "queue/" + name), n);
        }
    }

    /** The log on screen, under the name Copy All gives it too. */
    private static void copyOne(String key, File dst, int[] n) {
        if (LOGCAT.equals(key)) {
            logcat(new File(dst, "logcat.txt"), n);
        } else if (NEMESIS.equals(key)) {
            copyFile(new File("/data/nemesis/nemesis.log"), new File(dst, "nemesis.log"), n);
            copyFile(new File("/data/nemesis/nemesis.log.1"), new File(dst, "nemesis.log.1"), n);
            copyFile(new File("/data/local/tmp/nemesis/nemesis.log"), new File(dst, "nemesis.log.tmp"), n);
            copyFile(new File("/data/local/tmp/nemesis/nemesis.log.1"), new File(dst, "nemesis.log.tmp.1"), n);
        } else {
            copyFile(file(key), new File(dst, key + ".log"), n);
            copyFile(new File(DIR, key + ".log.1"), new File(dst, key + ".log.1"), n);
        }
    }

    /** 0, or what went wrong. one: only that log; null: all of them. */
    private static int copyAll(String one) {
        File dst = new File("/storage/usb0/NEMESIS-logs");
        int[] n = new int[2];
        if (one != null) copyOne(one, dst, n);
        else copyEvery(dst, n);
        Cli.run("root", "-c", "sync"); // flushes the stick's directory entries and FAT, not just file data
        return n[0] > 0 && n[1] == 0 ? 0 : Stick.mounts().length() == 0 ? R.string.no_usb : R.string.copy_fail;
    }

    private static void copyTree(File src, File dst, int[] n) {
        if (src == null || !src.exists()) return;
        dst.mkdirs();
        File[] files = src.listFiles();
        if (files == null) return;
        for (int i = 0; i < files.length; i++) {
            File f = files[i];
            File t = new File(dst, f.getName());
            if (f.isDirectory()) copyTree(f, t, n);
            else copyFile(f, t, n);
        }
    }

    /** n: how many were copied, and how many were not. One that this app may not read is in neither. */
    private static void copyFile(File src, File dst, int[] n) {
        if (!src.isFile() || !src.canRead()) return;
        dst.getParentFile().mkdirs();
        try {
            FileInputStream in = new FileInputStream(src);
            try {
                FileOutputStream out = new FileOutputStream(dst);
                try {
                    byte[] buf = new byte[65536];
                    int got;
                    while ((got = in.read(buf)) > 0) out.write(buf, 0, got);
                } finally {
                    out.close();
                }
            } finally {
                in.close();
            }
            n[0]++;
        } catch (IOException e) {
            n[1]++;
        }
    }

    /** What the Logcat page shows, as it is now. Through a root shell like the page: the daemon cuts its answer to
     *  `nemesis log logcat` at 512 KiB, about logcat's size. */
    private static void logcat(File dst, int[] n) {
        dst.getParentFile().mkdirs();
        Process p = null;
        try {
            p = new ProcessBuilder("/system/xbin/nemesis", "root").redirectErrorStream(true).start();
            p.getOutputStream().write("exec logcat -d -v time\n".getBytes());
            p.getOutputStream().close();
            InputStream in = p.getInputStream();
            FileOutputStream out = new FileOutputStream(dst);
            long all = 0;
            try {
                byte[] buf = new byte[65536];
                int got;
                while ((got = in.read(buf)) > 0) {
                    out.write(buf, 0, got);
                    all += got;
                }
            } finally {
                out.close();
            }
            // Through the daemon the shell's exit code does not come back: nothing at all is a failure too
            n[p.waitFor() == 0 && all > 0 ? 0 : 1]++;
        } catch (IOException e) {
            n[1]++;
        } catch (InterruptedException e) {
            n[1]++;
        } finally {
            if (p != null) p.destroy();
        }
    }
}
