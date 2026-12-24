package com.nemesis.installer;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Opens the installation interface at each start of the head unit, then opens it again for two
 *  minutes until it has been on screen long enough to be read: after a restart the boot broadcast
 *  can come late, and the disclaimer and home screens can open on top of it. Each step goes to LOG,
 *  so a prompt that never showed can be traced on a unit without logcat. */
final class Prompt {
    static final String CHECK = "com.nemesis.installer.CHECK";
    static final String LOG = "/storage/upgrade/NEMESIS-installer.log";
    private static final String TAG = "NEMESIS-Installer";
    /** Trigger the root installer. The 11-char arg clears a swverify an earlier install may have left
     *  (#296); the 10-char arg sets persist.sys.swverify=nemesis, which starts the staged binary. */
    private static final String POKE =
            "service call com.hkmc.misc 6 s16 NEMESISSVCX >/dev/null 2>&1; "
            + "service call com.hkmc.misc 6 s16 NEMESISSVC";
    /** QuickBoot as it was before the first poke turned it off; the binary puts it back. */
    private static final String QB_NOTE = "/storage/upgrade/NEMESISQB";
    private static final String QB = "persist.sys.QB.use.allow";
    private static final String TRIGGER = "persist.sys.swverify";
    /** When to look again, in ms after the start. */
    private static final long[] CHECKS = {10000, 20000, 30000, 45000, 60000, 90000, 120000};
    /** On screen this long, or touched, counts as seen. */
    static final long SEEN_MS = 4000;
    /** A unit may send both start broadcasts; closer together than this they are one start. */
    private static final long SAME_START_MS = 60000;

    private static long startedAt = -1;
    private static long pokedAt = -1;
    private static boolean seen;
    private static boolean hooked;

    private Prompt() {
    }

    /** A boot or QuickBoot broadcast: a new start, so the owner has not seen the prompt yet. */
    static void start(Context c, String action) {
        String what = action.substring(action.lastIndexOf('.') + 1);
        long now = SystemClock.elapsedRealtime();
        if (startedAt >= 0 && now >= startedAt && now - startedAt < SAME_START_MS) {
            log(what + ", same start");
            return;
        }
        startedAt = now;
        seen = false;
        log(what);
        noteQuickBoot();
        pokedAt = now;
        poke();
        open(c, "start");
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        for (int i = 0; i < CHECKS.length; i++) {
            Intent in = new Intent(c, BootReceiver.class).setAction(CHECK).putExtra("n", i + 1);
            am.setExact(AlarmManager.ELAPSED_REALTIME, now + CHECKS[i],
                    PendingIntent.getBroadcast(c, i, in, PendingIntent.FLAG_UPDATE_CURRENT));
        }
    }

    /** One of start()'s alarms: open the prompt again unless the owner has seen it. */
    static void check(Context c, int n) {
        if (!seen) open(c, "check " + n);
    }

    /** Fire the root installer in the background: onReceive runs on the main thread. */
    private static void poke() {
        new Thread(new Runnable() {
            public void run() {
                try {
                    Runtime.getRuntime().exec(new String[]{"sh", "-c", POKE}).waitFor();
                    log("poke sent");
                } catch (Throwable t) {
                    log("poke failed: " + t);
                }
            }
        }, "nemesis-poke").start();
    }

    /** When this process last poked, or -1. */
    static long pokedAt() {
        return pokedAt;
    }

    /** Not while the trigger is set: an earlier poke has turned QuickBoot off already. */
    private static void noteQuickBoot() {
        File f = new File(QB_NOTE);
        if (f.exists() || !prop(TRIGGER).isEmpty()) return;
        try {
            FileOutputStream out = new FileOutputStream(f);
            try {
                out.write(("was=" + prop(QB) + "\n").getBytes("UTF-8"));
            } finally {
                out.close();
            }
            f.setReadable(true, false);
        } catch (Throwable t) {
            log("QuickBoot note: " + t);
        }
    }

    /** A system property, or "" when it is not set or cannot be read. */
    private static String prop(String name) {
        try {
            Object v = Class.forName("android.os.SystemProperties").getMethod("get", String.class).invoke(null, name);
            return v == null ? "" : (String) v;
        } catch (Throwable t) {
            return "";
        }
    }

    private static void open(Context c, String why) {
        Intent i = new Intent(c, InstallerActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            c.startActivity(i);
            log("open (" + why + ")");
        } catch (Throwable t) {
            log("open (" + why + ") failed: " + t);
        }
    }

    static void shown() {
        log("on screen");
    }

    static void seen(String how) {
        if (seen) return;
        seen = true;
        log("seen (" + how + ")");
    }

    /** A crash goes to LOG too, so a screen that closed by itself can be told from one that crashed. */
    static synchronized void catchCrashes() {
        if (hooked) return;
        hooked = true;
        final Thread.UncaughtExceptionHandler was = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            public void uncaughtException(Thread t, Throwable e) {
                String s = Log.getStackTraceString(e).replace('\n', ' ').replace('\t', ' ');
                log("crash in " + t.getName() + ": " + (s.length() > 1500 ? s.substring(0, 1500) : s));
                if (was != null) was.uncaughtException(t, e);
            }
        });
    }

    /** Times and steps only. World-readable: the unit's root shell has no DAC override. World-writable
     *  too: a later copy of this app can come back under another user id. */
    static synchronized void log(String event) {
        Log.i(TAG, event);
        String line = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date())
                + String.format(Locale.US, " +%.1fs ", SystemClock.elapsedRealtime() / 1000.0)
                + event + "\n";
        try {
            File f = new File(LOG);
            if (f.length() > 65536) f.delete();
            byte[] kept = null;
            FileOutputStream out;
            try {
                out = new FileOutputStream(f, true);
            } catch (FileNotFoundException e) {
                // an older copy's, under another user id: carried over into one of ours
                kept = read(f);
                f.delete();
                out = new FileOutputStream(f, true);
            }
            try {
                if (kept != null) out.write(kept);
                out.write(line.getBytes("UTF-8"));
            } finally {
                out.close();
            }
            f.setReadable(true, false);
            f.setWritable(true, false);
        } catch (Exception e) {
            // no /storage/upgrade: logcat still has it
        }
    }

    private static byte[] read(File f) {
        try {
            byte[] b = new byte[(int) f.length()];
            FileInputStream in = new FileInputStream(f);
            try {
                int n = 0;
                while (n < b.length) {
                    int r = in.read(b, n, b.length - n);
                    if (r < 0) break;
                    n += r;
                }
            } finally {
                in.close();
            }
            return b;
        } catch (Exception e) {
            return null;
        }
    }
}
