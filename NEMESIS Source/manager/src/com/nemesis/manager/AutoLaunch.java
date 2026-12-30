package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Process;
import android.os.SystemClock;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** Apps started once per boot and when the screen comes back, in the order they were checked. */
final class AutoLaunch {
    private static final String PREFS = "auto_launch";
    private static final String KEY = "packages";
    /** The most that the next one waits for an app to be on screen: one that crashes or hangs never is. */
    private static final long SHOWN_MS = 5000;
    /** How long a USB drive's question may take to come up, and then to be answered (as long as usb.c waits). */
    private static final long COMES_MS = 5000, ANSWER_MS = 60000;
    /** Whether the user said yes to what a USB drive asked since the unit or its screen came on; null while nothing has
     *  been asked. */
    private static volatile Boolean drive;
    static final String ACTION_SCREEN_ON = "com.mobis.intent.action.SCREEN_ON";
    static final String ACTION_SCREEN_OFF = "com.mobis.intent.action.SCREEN_OFF";
    private static final String KEY_OFF = "screen_off_at";

    private AutoLaunch() {
    }

    static List<String> load(Context c) {
        List<String> out = new ArrayList<String>();
        String saved = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "");
        String[] p = saved.split("\n");
        for (int i = 0; i < p.length; i++) {
            if (p[i].length() > 0) out.add(p[i]);
        }
        return out;
    }

    static void save(Context c, List<String> pkgs) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < pkgs.size(); i++) sb.append(pkgs.get(i)).append('\n');
        SharedPreferences.Editor e = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        e.putString(KEY, sb.toString());
        e.commit();
    }

    /** Checks or unchecks pkg. */
    static void toggle(Context c, String pkg) {
        List<String> on = load(c);
        if (!on.remove(pkg)) on.add(pkg);
        save(c, on);
    }

    /** no: also when the drive has nothing to ask about. */
    static void drive(boolean yes) {
        if (yes || drive == null) drive = yes;
        stir();
    }

    /** A popup came or went, or a USB drive's question is settled (afterDrive). */
    static synchronized void stir() {
        AutoLaunch.class.notifyAll();
    }

    /** A USB drive's question goes first: these apps would cover it, and one of them may be what the drive is there to
     *  repair. After a yes they stay closed until the next start. */
    static synchronized boolean afterDrive() throws InterruptedException {
        long t = SystemClock.elapsedRealtime(), left;
        boolean in = new File("/storage/usb0/NEMESIS.data").exists();
        while ((left = t + (DialogActivity.visible ? ANSWER_MS : in && drive == null ? COMES_MS : 0) - SystemClock.elapsedRealtime()) > 0)
            AutoLaunch.class.wait(left);
        return !Boolean.TRUE.equals(drive);
    }

    static void markOff(Context c) {
        drive = null;
        SharedPreferences.Editor e = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        e.putLong(KEY_OFF, SystemClock.elapsedRealtime());
        e.commit();
    }

    /** SCREEN_ON also fires with the screen already on, so only one after SCREEN_OFF counts.
     *  An off time past the current uptime is from before a reboot: ANDROID_UP covers that. */
    static boolean takeOff(Context c, long now) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long off = p.getLong(KEY_OFF, 0);
        if (off == 0) return false;
        p.edit().remove(KEY_OFF).commit();
        return off <= now;
    }

    /** The app's main activity only. MainActivity has no launcher category of its own. */
    static Intent launchIntent(Context c, String pkg) {
        Intent i;
        if (c.getPackageName().equals(pkg)) i = new Intent(c, MainActivity.class);
        else i = c.getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return i;
    }

    static void run(Context c) throws InterruptedException {
        List<String> pkgs = load(c);
        if (pkgs.isEmpty() || !afterDrive()) return;
        for (int i = 0; i < pkgs.size(); i++) {
            String pkg = pkgs.get(i);
            try {
                Intent launch = launchIntent(c, pkg);
                if (launch == null) {
                    CrashLog.note("autolaunch.log", "no main activity: " + pkg);
                    continue;
                }
                show(c, launch);
            } catch (Throwable t) {
                CrashLog.note("autolaunch.log", pkg + ": " + t);
            }
        }
    }

    /** Starts it, and returns once it is on screen, as `am start -W` does: the next one then goes over it. */
    private static void show(final Context c, final Intent launch) throws InterruptedException {
        Thread t = new Thread() {
            @Override
            public void run() {
                try {
                    try {
                        Object am = Class.forName("android.app.ActivityManagerNative").getMethod("getDefault").invoke(null);
                        for (Method m : am.getClass().getMethods()) {
                            if (!m.getName().equals("startActivityAndWait") || m.getParameterTypes().length != 12) continue;
                            m.invoke(am, null, c.getPackageName(), launch, null, null, null, 0, 0, null, null, null,
                                    Process.myUid() / 100000);
                            return;
                        }
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    } catch (Exception e) {
                        CrashLog.note("autolaunch.log", "cannot wait for an app: " + e);
                    }
                    c.startActivity(launch);
                } catch (Throwable t) {
                    CrashLog.note("autolaunch.log", launch.getComponent() + ": " + t);
                }
            }
        };
        t.start();
        t.join(SHOWN_MS);
    }
}
