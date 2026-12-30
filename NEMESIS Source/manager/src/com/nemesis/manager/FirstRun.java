package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** The one-time questions (block OTA, disable SELinux): asked one after another, each until
 *  it is answered once, here or in Settings. Every answer ends on the same note that Settings
 *  can change it, then the next question follows. The first Android-up on a new install or version
 *  opens the Manager with them (UpdateService); otherwise they wait until the Manager is opened. */
final class FirstRun {
    static final String EXTRA = "first_run";
    private static final String PREFS = "flags";
    private static final String PREFIX = "choice_";
    /** 1.17.2 and older asked about OTA once per version and kept that here. */
    private static final String OLD_OTA_ASKED = "ota_asked_version";
    /** The Manager version that last had its first Android-up. */
    private static final String SEEN_VERSION = "first_run_seen_version";

    /** key, DialogActivity mode, in the order they are asked. */
    private static final String[][] ASKS = {
            {"ota", "confirm_ota_block"},
            {"selinux", "confirm_selinux_off"},
    };

    /** Questions that got a yes since the Manager started. One whose yes failed is still open, but is asked again only
     *  when the Manager starts anew: the failure's OK would bring it right back, and the next one would never come. */
    private static final Set<String> TRIED = Collections.synchronizedSet(new HashSet<String>());

    private static volatile boolean busy;

    private FirstRun() {
    }

    static boolean answered(Context c, String key) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if ("ota".equals(key) && p.getString(OLD_OTA_ASKED, "").length() > 0) return true;
        return p.getString(PREFIX + key, "").length() > 0;
    }

    /** "yes" or "no"; a choice made in Settings counts too. */
    static void answer(Context c, String key, String choice) {
        if (key == null) return;
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(PREFIX + key, choice).commit();
    }

    /** A yes that is about to be carried out; answer() follows when it worked. */
    static void tried(String key) {
        TRIED.add(key);
    }

    /** Whether the question still makes sense on this unit; one that is already done is answered "yes". */
    private static boolean applies(Context c, String key) {
        if ("ota".equals(key)) {
            String s = Cli.run("ota-block", "status").trim();
            if ("none".equals(s)) return false; // the unit has no online updates
            if (!"on".equals(s)) return true;
        } else if ("selinux".equals(key)) {
            // Settings shows the toggle only on a unit that boots enforcing.
            if (!"enforcing".equals(Cli.run("selinux", "cmdline").trim())) return false;
            // status is getenforce lowercased: only enforcing still needs switching.
            if ("enforcing".equals(Cli.run("selinux", "status").trim())) return true;
        } else {
            return false;
        }
        answer(c, key, "yes");
        return false;
    }

    /** The first question still open on this unit, or null. Runs the CLI: not on the main thread. */
    private static String[] first(Context c) {
        for (int i = 0; i < ASKS.length; i++)
            if (!answered(c, ASKS[i][0]) && !TRIED.contains(ASKS[i][0]) && applies(c, ASKS[i][0])) return ASKS[i];
        return null;
    }

    /** True once per installed Manager version, on its first Android-up, when a question is open.
     *  The version is marked before anything is shown, so a popup that fails cannot come back
     *  every boot; an unanswered question still waits for the next time the Manager is opened.
     *  Not on the main thread. */
    static boolean takeFirstBoot(Context c) {
        String v = Ui.versionName(c);
        if (v == null || v.length() == 0) return false;
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (v.equals(p.getString(SEEN_VERSION, ""))) return false;
        p.edit().putString(SEEN_VERSION, v).commit();
        return first(c) != null;
    }

    /** Shows the first open question, if any. Safe to call from any thread, and more than once. */
    static void next(final Context c) {
        final Context app = c.getApplicationContext();
        if (busy) return;
        busy = true;
        new Thread(new Runnable() {
            public void run() {
                String[] ask;
                try {
                    ask = first(app);
                } finally {
                    busy = false;
                }
                if (ask == null) return;
                final String[] a = ask;
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    public void run() {
                        // Our popup covering the Manager is not Setup: keep MainActivity's refront off it.
                        ButtonOpen.cancel();
                        Intent i = new Intent(app, DialogActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        i.putExtra("nemesis_mode", a[1]);
                        i.putExtra(EXTRA, a[0]);
                        i.putExtra(DialogActivity.WAITS, true);
                        app.startActivity(i);
                    }
                });
            }
        }).start();
    }
}
