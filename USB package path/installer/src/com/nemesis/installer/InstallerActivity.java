package com.nemesis.installer;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.InputStream;
import java.util.Locale;
import java.util.zip.CRC32;

/** The NEMESIS Installation Interface: a warning the user confirms or declines.
 *  The choice (1 or 0, then a token for this attempt) is written to
 *  /storage/upgrade/NEMESISAGREEMENT and the head unit's misc service is poked so
 *  the root-side script at /data/local/tmp/nemesis/nemesis runs. The script marks its start in
 *  NEMESISSTARTED and leaves how the run ended in NEMESISRESULT before it removes this app. A
 *  card over the page shows each stage, and offers Proceed again only when that is safe. The attempt
 *  is kept, so a screen opened again, or a restart of the unit, picks up where it was. Once an attempt
 *  has begun, a few facts for a bug report sit at the foot of the card, small and apart from its
 *  message: the step the script is on (NEMESISSTEP) is one of them.
 *  While a stick with this app's files is in, the head unit copies it again, which closes it until the
 *  next start. So the owner is asked to take it out and restart, the buttons wait until it is out,
 *  and a unit that has this NEMESIS or a newer one is told so first. */
public class InstallerActivity extends Activity implements View.OnClickListener {
    private static final String AGREEMENT = "/storage/upgrade/NEMESISAGREEMENT";
    private static final String RESULT = "/storage/upgrade/NEMESISRESULT";
    private static final String STARTED = "/storage/upgrade/NEMESISSTARTED";
    private static final String STEP = "/storage/upgrade/NEMESISSTEP";
    private static final String SCRIPT = "/data/local/tmp/nemesis/nemesis";
    private static final String FINISHER = "/storage/upgrade/nemesis-finish.sh";
    // The poke sets TRIGGER; init then runs the script as a one-shot service and keeps its state in SERVICE.
    private static final String TRIGGER = "persist.sys.swverify";
    private static final String SERVICE = "init.svc.nemesis";
    private static final String STAGE = "/data/local/tmp/nemesis/";
    private static final String CLI = "/system/xbin/nemesis";
    private static final String MANAGER = "/system/app/NEMESIS.apk";
    private static final String RECOVERY = "/system/etc/install-recovery.sh";
    // On a stick with the installer's files: what the unit's updater looks for, at each start as well
    private static final String STICK = "/storage/usb0/NEW_TarList.txt_encrypted";
    // The poke turns QuickBoot's setting off; QB_WAS keeps what it was, for the script to put back
    private static final String QB = "persist.sys.QB.use.allow";
    private static final String QB_WAS = "/storage/upgrade/NEMESISQB";
    private static final int START_WAIT_S = 30;   // the script marks its start within this
    private static final int RESULT_WAIT_S = 600;  // and reports a result within this
    private static final int GONE_WAIT_S = 20;    // after its result it removes this app within this
    private static final int POKE_WAIT_S = 20;    // the misc service answers within this
    // What the buttons do: Proceed/Decline, nothing (the card has none), Check Status, Remove Installer,
    // Remove Installer/Install Anyway (NEMESIS is on the unit)
    private static final int ASK = 0, WAIT = 1, CHECK = 2, REMOVE = 3, HAVE = 4;
    private static final String P_TOKEN = "token", P_AGREE = "agree", P_BIN = "bin", P_APK = "apk", P_AT = "at";
    private static final String P_BIN_T = "bin_t", P_APK_T = "apk_t", P_REC_T = "rec_t";

    // One attempt per process, shown by whichever screen is open (the car can recreate it).
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static Context app;
    private static volatile InstallerActivity current;
    private static volatile String lastText;
    private static volatile int lastMode = ASK;
    private static volatile boolean retry; // after a failed attempt, the next press clears the trigger first
    private static volatile boolean have; // NEMESIS is on the unit already, and the owner was told so
    private static volatile boolean stick; // a stick with this app's files is in: the buttons wait
    // For the facts under the text: this attempt's token, press time, number, and the script's step
    private static volatile String lastToken;
    private static volatile String lastFacts = "";
    private static volatile long pressedAt = -1;
    private static volatile int attempts;
    private static String build;

    private String refusal; // why this unit is refused, while the card says so
    private final Handler handler = new Handler();
    private long resumedAt;
    private final Runnable seen = new Runnable() {
        public void run() {
            Prompt.seen("on screen " + Prompt.SEEN_MS / 1000 + " s");
        }
    };
    // The facts stay current while a screen waits for the owner, so a photo taken later is right
    private final Runnable refresh = new Runnable() {
        public void run() {
            if (lastToken != null) {
                lastFacts = facts();
                ((TextView) findViewById(R.id.facts)).setText(lastFacts);
                see(R.id.facts_box, true);
            }
            handler.postDelayed(this, 5000);
        }
    };
    // Looks for the stick each second while the screen is in front; out only twice in a row, as a
    // stick can drop out for a moment
    private int outs;
    private final Runnable watch = new Runnable() {
        public void run() {
            boolean in = stickIn();
            outs = in ? 0 : outs + 1;
            if (in != stick && (in || outs >= 2)) stick(in);
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Prompt.catchCrashes();
        app = getApplicationContext();
        current = this;
        stick = stickIn();
        final String token = lastText != null ? null : prefs().getString(P_TOKEN, null);
        if (token != null) {
            // An attempt from before the unit restarted: find out how it ended.
            final boolean agree = prefs().getBoolean(P_AGREE, false);
            lastToken = token;
            attempts = count().getInt("n", 0);
            have = !agree && already() != null;
            show(getString(R.string.checking), WAIT);
            start(new Runnable() {
                public void run() {
                    follow(token, agree, true);
                }
            });
        } else if (lastText == null) {
            first();
        }
        build(); // with lastText set, this process is following an attempt already
    }

    /** What comes before any answer: why this unit is refused, that NEMESIS is on it already, or only
     *  the page. */
    private void first() {
        int refused = Compat.check(this);
        // The root script checks again; Decline's cleanup runs once the owner has read why.
        if (refused != 0) {
            refusal = getString(refused);
            return;
        }
        String text = already();
        have = text != null;
        // Without its files this app can install nothing, and has no script to remove it either
        if (have) show(text, new File(STAGE + "NEMESIS.apk").exists() ? HAVE : REMOVE);
    }

    /** What to tell the owner of a unit that has this installer's NEMESIS or a newer one, else null. */
    private String already() {
        String on = new File(CLI).exists() ? versionOf(MANAGER) : null, here = versionOf(STAGE + "NEMESIS.apk");
        // The last file an install puts in place: without it NEMESIS does not start, and Proceed finishes the job
        String boot = Compat.read(RECOVERY);
        boolean starts = boot != null && boot.contains(CLI);
        Prompt.log("NEMESIS on the unit: " + on + (on == null || starts ? "" : " without its boot script")
                + ", in this installer: " + here + ", stick " + (stickIn() ? "in" : "out"));
        if (on == null || !starts || here != null && Compat.older(on, here)) return null;
        return (here != null && Compat.older(here, on) ? getString(R.string.have_newer, on, here)
                : getString(R.string.have_same, on)) + "\n\n" + getString(R.string.have_note);
    }

    /** The version of NEMESIS that an APK of its Manager belongs to, or null without one. */
    private String versionOf(String apk) {
        PackageInfo p = getPackageManager().getPackageArchiveInfo(apk, 0);
        return p == null ? null : p.versionName;
    }

    /** Day or night came: the page is made again in its colours, and the card and its work go on. */
    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        build();
    }

    @Override
    public void onBackPressed() {
        if (refusal == null) super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (current == this) current = null;
        super.onDestroy();
    }

    // Seen or not decides whether Prompt opens this again when something covers it.
    @Override
    protected void onResume() {
        super.onResume();
        resumedAt = SystemClock.elapsedRealtime();
        Prompt.shown();
        handler.postDelayed(seen, Prompt.SEEN_MS);
        handler.postDelayed(refresh, 5000);
        if (stickIn() != stick) stick(!stick);
        outs = 0;
        handler.postDelayed(watch, 1000);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(seen);
        handler.removeCallbacks(refresh);
        handler.removeCallbacks(watch);
        Prompt.covered(SystemClock.elapsedRealtime() - resumedAt);
        super.onPause();
    }

    // Not onUserInteraction: Android also calls that when another app's screen opens on top.
    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) Prompt.seen("touched");
        return super.dispatchTouchEvent(e);
    }

    /** boot/compat.sh in Java, as far as an app can see: HMG-API's /data is root-only, so its
     *  version is its app's. Returns the refusal's message, or 0. */
    static final class Compat {
        static final String HMGAPI_MIN = "1.1.0-rc.10";
        private static final String WRAPPER = "#!/system/bin/sh\n# NEMESIS LivePatch";
        private static final String[] NEED = {"/system/bin/linker",
                "com.android.internal.os.ZygoteInit", "NO_ADDR_COMPAT_LAYOUT_FIXUP"};
        private static final String[] DENY = {"app_process.", "LD_PRELOAD", "/data/",
                "hmgapi", "HMG-API", "leafia", "Leafia", "xposed", "Xposed"};

        static int check(Context c) {
            String v = null;
            boolean hmgapi = new File("/system/bin/hmgapid").exists();
            try {
                v = c.getPackageManager().getPackageInfo("hmgapi.app", 0).versionName;
                hmgapi = true;
            } catch (Exception e) {
                // not installed
            }
            if (hmgapi) {
                if (v != null && !older(v, HMGAPI_MIN)) return 0;
                return livePatch("/system/bin") ? R.string.compat_hmgapi_lp : R.string.compat_hmgapi;
            }
            return stockAppProcess("/system/bin") ? 0 : R.string.compat_app_process;
        }

        /** NEMESIS 1.17+ is on the unit: its LivePatch wrapper, or the app_process.real it keeps. */
        static boolean livePatch(String dir) {
            if (new File(dir + "/app_process.real").exists()) return true;
            String b = read(dir + "/app_process");
            return b != null && b.startsWith(WRAPPER);
        }

        /** dir/app_process, or the binary behind NEMESIS's LivePatch wrapper, is the AOSP one. */
        static boolean stockAppProcess(String dir) {
            String b = read(dir + "/app_process");
            if (b != null && b.startsWith(WRAPPER)) b = read(dir + "/app_process.real");
            if (b == null) return false;
            if (b == null) return false;
            for (String s : NEED) if (!b.contains(s)) return false;
            for (String s : DENY) if (b.contains(s)) return false;
            return true;
        }

        /** a is an older version than b (release > rc > beta > alpha). */
        static boolean older(String a, String b) {
            int[] x = key(a), y = key(b);
            for (int i = 0; i < 5; i++) {
                if (x[i] != y[i]) return x[i] < y[i];
            }
            return false;
        }

        private static int[] key(String v) {
            int dash = v.indexOf('-');
            String core = dash < 0 ? v : v.substring(0, dash);
            String[] c = core.split("\\.");
            int[] k = new int[5];
            for (int i = 0; i < 3; i++) k[i] = i < c.length ? num(c[i]) : 0;
            if (dash < 0) {
                k[3] = 9;
            } else {
                String pre = v.substring(dash + 1);
                int dot = pre.indexOf('.');
                String t = dot < 0 ? pre : pre.substring(0, dot);
                k[3] = t.equals("rc") ? 3 : t.equals("beta") ? 2 : t.equals("alpha") ? 1 : 0;
                k[4] = dot < 0 ? 0 : num(pre.substring(dot + 1));
            }
            return k;
        }

        private static int num(String s) {
            return s.matches("[0-9]{1,9}") ? Integer.parseInt(s) : 0;
        }

        /** The file's bytes as Latin-1 (one char per byte), or null. */
        private static String read(String path) {
            File f = new File(path);
            if (!f.isFile() || f.length() > (8 << 20)) return null;
            byte[] b = new byte[(int) f.length()];
            try {
                DataInputStream in = new DataInputStream(new FileInputStream(f));
                try {
                    in.readFully(b);
                } finally {
                    in.close();
                }
                return new String(b, "ISO-8859-1");
            } catch (Exception e) {
                return null;
            }
        }
    }

    private void build() {
        setContentView(R.layout.installer);
        for (int id : new int[] {R.id.proceed, R.id.decline, R.id.yes, R.id.no}) findViewById(id).setOnClickListener(this);
        render(lastText, lastFacts, lastMode);
    }

    /** The page's Proceed and Decline, or the card's two buttons, which stand for them. */
    public void onClick(View v) {
        boolean yes = v.getId() == R.id.proceed || v.getId() == R.id.yes;
        // Greyed while the stick is in; this catches one put in since the last look
        if (lastMode != CHECK && stickIn()) {
            if (!stick) stick(true);
            return;
        }
        if (refusal != null) {
            refusal = null;
            answer(false);
        } else if (lastMode == ASK) {
            answer(yes);
        } else if (lastMode == CHECK && yes) {
            checkStatus();
        } else if (lastMode == REMOVE && !yes) {
            removeSelf();
        } else if (lastMode == HAVE && yes) {
            answer(false);
        } else if (lastMode == HAVE) {
            have = false; // Install Anyway: the page asks
            lastText = null;
            lastMode = ASK;
            render(null, "", ASK);
        }
    }

    private static boolean stickIn() {
        return new File(STICK).exists();
    }

    /** The stick came in or went out: the buttons wait for it, or are back. */
    private void stick(boolean in) {
        stick = in;
        Prompt.log(in ? "stick in, the buttons wait" : "stick out, the buttons are back");
        render(lastText, lastFacts, lastMode);
    }

    /** Write the choice and poke the misc service that starts the root-side script. */
    private void answer(final boolean agree) {
        Prompt.answered(agree);
        final String v = agree ? "1" : "0";
        final String token = Long.toString(System.currentTimeMillis());
        lastToken = token;
        pressedAt = SystemClock.elapsedRealtime();
        attempts = count().getInt("n", 0) + 1;
        count().edit().putInt("n", attempts).commit();
        // What a finished install leaves in /system, to tell it from one that never got there, and
        // when the files there now were written: a unit that has this version already has the sizes
        prefs().edit().putString(P_TOKEN, token).putBoolean(P_AGREE, agree)
                .putLong(P_AT, pressedAt)
                .putLong(P_BIN, new File(STAGE + "nemesis.bin").length())
                .putLong(P_APK, new File(STAGE + "NEMESIS.apk").length())
                .putLong(P_BIN_T, new File(CLI).lastModified())
                .putLong(P_APK_T, new File(MANAGER).lastModified())
                .putLong(P_REC_T, new File(RECOVERY).lastModified()).commit();
        show(getString(R.string.sending), WAIT);
        // A trigger an earlier install left on goes off first, so that this press turns it on (#296)
        boolean off = retry || "nemesis".equals(prop(TRIGGER));
        final String poke = (off ? "service call com.hkmc.misc 6 s16 NEMESISSVCX; " : "")
                + "service call com.hkmc.misc 6 s16 NEMESISSVC";
        start(new Runnable() {
            public void run() {
                new File(RESULT).delete(); // an earlier attempt's: its token would not match anyway
                new File(STEP).delete();
                noteQuickBoot();
                // Which step failed and why, so a stuck screen can be diagnosed
                // from a photo instead of needing a logcat nobody can pull here.
                String detail = null;
                String before = prop(SERVICE);
                boolean sent = false;
                try {
                    // nemesis root on this unit runs with CapBnd=0xc0 (SETUID/SETGID only);
                    // no DAC_OVERRIDE, so it cannot read our default 0600. World-readable it.
                    File f = new File(AGREEMENT);
                    FileOutputStream fos = new FileOutputStream(f);
                    fos.write((v + " " + token + "\n").getBytes("UTF-8"));
                    fos.close();
                    f.setReadable(true, false);
                    f.setWritable(true, false);
                    sent = true;
                } catch (Throwable t) {
                    detail = "agreement write: " + t;
                }
                if (detail == null) {
                    try {
                        int rc = exitWithin(Runtime.getRuntime().exec(new String[]{"sh", "-c", poke}), POKE_WAIT_S);
                        if (rc == -1) {
                            detail = "service call did not return within " + POKE_WAIT_S + " seconds";
                        } else if (rc != 0) {
                            detail = "service call exit " + rc;
                        }
                    } catch (Throwable t) {
                        detail = "service call: " + t;
                    }
                }
                Prompt.log("answer " + v + " sent: " + (detail == null ? "ok" : detail) + ", script before '" + before
                        + "', trigger now '" + prop(TRIGGER) + "'");
                // A failure here (storage not yet writable right after boot, the
                // misc service rejecting the transaction) must not leave the user
                // stuck on "Please wait" forever with no way to retry.
                if (detail != null) {
                    // A poke that failed or hung may still have fired the trigger, and a script that took the
                    // answer runs on whatever this screen does: follow it as after a poke that answered.
                    if (sent && (startedWith(token) || !withdrawn(token))) {
                        if (new File(AGREEMENT).exists()) {
                            keep(); // it could not be taken back
                            return;
                        }
                        Prompt.log("script began all the same, " + since() + " s after the press");
                        follow(token, agree, false);
                        return;
                    }
                    new File(AGREEMENT).delete();
                    again(app.getString(R.string.submit_error, detail));
                    return;
                }
                show(app.getString(R.string.waiting_start), WAIT);
                boolean began = started(token);
                Prompt.log(began ? "script began, " + since() + " s after the press"
                        : "script did not begin in " + START_WAIT_S + " s, script '" + prop(SERVICE) + "'");
                if (!began && withdrawn(token)) {
                    again(app.getString(agree ? R.string.no_start : R.string.no_start_remove, whyNoStart(before)));
                    return;
                }
                if (new File(AGREEMENT).exists()) {
                    keep(); // it could not be taken back
                    return;
                }
                follow(token, agree, false);
            }
        });
    }

    /** Why the script did not take the answer, from what the poke and init left: for the owner, and
     *  for a photo of the screen. before: the service's state just before the poke. */
    private static String whyNoStart(String before) {
        String svc = prop(SERVICE);
        if ("running".equals(svc)) return app.getString(R.string.why_busy);
        if ("stopped".equals(svc) && !"stopped".equals(before)) return app.getString(R.string.why_unread);
        if (svc.isEmpty()) {
            // never ran since the unit started
            return app.getString("nemesis".equals(prop(TRIGGER)) ? R.string.why_no_service : R.string.why_ignored);
        }
        return app.getString(R.string.why_wait);
    }

    /** Wait for the attempt's result and show it. resumed: the attempt began in an earlier process of
     *  this app, maybe before the unit restarted, so only the script's files may say what happened. */
    private static void follow(String token, boolean agree, boolean resumed) {
        if (resumed && scriptRunning()) resumed = false; // only the app restarted: the run goes on
        if (resumed && new File(AGREEMENT).exists()) {
            // The answer is still unread, and a start would act on it: the script gets the time a press
            // gives it, and status() takes the answer back if it does not start
            show(app.getString(R.string.waiting_start), WAIT);
            resumed = !started(token);
            Prompt.log(resumed ? "answer still unread after " + START_WAIT_S + " s" : "script began, resumed");
        }
        // Minutes and the time limit count from the press, also in a process opened since
        long at = prefs().getLong(P_AT, 0), now = SystemClock.elapsedRealtime();
        boolean restarted = at <= 0 || at > now; // the unit restarted since: its clock began again
        pressedAt = restarted ? -1 : at;
        if (restarted) at = now;
        boolean seenRunning = false;
        int quiet = 0, shown = -1;
        String showed = null;
        for (;;) {
            long s = (SystemClock.elapsedRealtime() - at) / 1000;
            String doing = step(token);
            // A new step is on screen at once, among the facts
            if (!resumed && (s / 60 != shown || !doing.equals(showed))) {
                shown = (int) (s / 60);
                showed = doing;
                show(agree ? app.getString(R.string.installing, shown == 0 ? "" : " " + shown + " min")
                        + "\n\n" + app.getString(R.string.installing_note)
                        : app.getString(R.string.removing), WAIT);
            }
            String[] r = result(token);
            if (r != null) {
                Prompt.log("result: " + r[0] + " " + r[1] + ", " + s + " s after the press");
                outcome(r[0], r[1], resumed);
                return;
            }
            if (s >= RESULT_WAIT_S) {
                Prompt.log("no result in " + RESULT_WAIT_S + " s, script '" + prop(SERVICE) + "'");
                break;
            }
            if (scriptRunning()) {
                seenRunning = true;
                quiet = 0;
            } else if ((seenRunning || resumed || "stopped".equals(prop(SERVICE))) && ++quiet >= 3) {
                // It stopped without a word. init marked this run as running before it took the answer,
                // so "stopped" now is this run's end even when it was too quick to be seen.
                Prompt.log("script ended without a result after " + s + " s, script '" + prop(SERVICE) + "'");
                break;
            }
            if (!pause(1000)) return;
        }
        status(token, agree);
    }

    /** Show how the script says the run ended. It removes this app next, which closes the screen:
     *  a screen still here after that means the removal failed, so the owner gets a button for it. */
    private static void outcome(String state, String detail, boolean resumed) {
        String head, wait;
        if ("installed".equals(state)) {
            head = app.getString(R.string.installed_left);
            wait = app.getString(R.string.installed);
        } else if ("declined".equals(state)) {
            head = app.getString(new File(CLI).exists() ? R.string.declined_kept : R.string.declined_left);
            wait = app.getString(R.string.removing);
        } else if ("refused".equals(state)) {
            head = app.getString(R.string.refused);
            wait = head + "\n\n" + app.getString(R.string.removing);
        } else if ("incomplete".equals(state)) {
            head = app.getString(R.string.incomplete, detail);
            wait = head + "\n\n" + app.getString(R.string.removing);
        } else {
            // failed: the stage and this app stay, so Proceed can run it again
            again(app.getString(R.string.install_failed, "failed".equals(state) ? detail : state + " " + detail));
            return;
        }
        if (!resumed) {
            show(wait, WAIT);
            if (!pause(GONE_WAIT_S * 1000L)) return;
        }
        show(head + "\n\n" + app.getString(R.string.installer_left), REMOVE);
    }

    /** No result: what the running processes and /system say instead. */
    private static void status(String token, boolean agree) {
        if (scriptRunning()) {
            show(app.getString(R.string.still_running), CHECK);
        } else if (new File(AGREEMENT).exists() && !withdrawn(token)) {
            keep(); // an unread answer is taken back before the attempt ends: a start would act on it
        } else if (agree && installedFiles()) {
            show(app.getString(R.string.installed_left) + "\n\n" + app.getString(R.string.installer_left), REMOVE);
        } else {
            // nothing running and NEMESIS not all in place: safe to try again
            again(app.getString(!agree ? R.string.stopped_remove
                    : placedFiles() ? R.string.stopped_part
                    : sameSizes() ? R.string.stopped_same : R.string.stopped));
        }
    }

    /** Keep QuickBoot's setting as it is before the first poke for the script to put back. Not while
     *  the trigger is set: an earlier poke has turned it off already. */
    private static void noteQuickBoot() {
        File f = new File(QB_WAS);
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
            Prompt.log("QuickBoot note: " + t);
        }
    }

    private void checkStatus() {
        final String token = prefs().getString(P_TOKEN, "");
        final boolean agree = prefs().getBoolean(P_AGREE, false);
        show(getString(R.string.checking), WAIT);
        start(new Runnable() {
            public void run() {
                String[] r = result(token);
                if (r != null) {
                    outcome(r[0], r[1], false);
                } else {
                    status(token, agree);
                }
            }
        });
    }

    /** The system's own uninstall screen, for when the script could not remove this app. */
    private void removeSelf() {
        try {
            startActivity(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            render(lastText + "\n\n" + e, lastFacts, REMOVE);
        }
    }

    /** An answer not taken back: the script took it just now, or it could not be removed and a start
     *  would still act on it. The attempt stays open, and Check Status looks again. */
    private static void keep() {
        Prompt.log("answer not taken back, script '" + prop(SERVICE) + "'");
        show(app.getString(R.string.answer_kept), CHECK);
    }

    /** Show text and let the owner press Proceed or Decline again, or on a unit that has NEMESIS the two
     *  buttons it began with; that press clears the trigger first. */
    private static void again(String text) {
        prefs().edit().clear().commit();
        retry = true;
        show(text, have ? HAVE : ASK);
    }

    /** Show text and the buttons for mode on the card of whichever screen is open, now or when one
     *  opens. Each one goes to the log with its facts. */
    private static void show(final String text, final int m) {
        final String f = facts();
        lastText = text;
        lastFacts = f;
        lastMode = m;
        Prompt.log("screen: " + text.replace('\n', ' ') + " | " + f.replace('\n', ' '));
        main.post(new Runnable() {
            public void run() {
                InstallerActivity a = current;
                if (a != null) a.render(text, f, m);
            }
        });
    }

    /** What a developer asks first, for a photo of the screen: the unit's software, this installer,
     *  which attempt, what init and the script are doing, the time since the press, the last step. */
    private static String facts() {
        if (lastToken == null) return "";
        String unit = prop("ro.build.product");
        if (unit.isEmpty()) unit = prop("ro.build.display.id");
        String svc = prop(SERVICE), trigger = prop(TRIGGER), step = step(lastToken);
        StringBuilder b = new StringBuilder(app.getString(R.string.facts_head)).append('\n')
                .append(app.getString(R.string.facts_unit, unit, version(), attempts)).append('\n')
                .append(app.getString(R.string.facts_script, svc.isEmpty() ? "not run" : svc,
                        trigger.isEmpty() ? "off" : trigger));
        long s = since();
        if (s >= 0) b.append(", ").append(app.getString(R.string.facts_time, s / 60, s % 60));
        if (!step.isEmpty()) b.append('\n').append(app.getString(R.string.facts_step, step));
        return b.toString();
    }

    /** Seconds since the press, or -1 when the unit has restarted since. */
    private static long since() {
        long now = SystemClock.elapsedRealtime();
        return pressedAt < 0 || pressedAt > now ? -1 : (now - pressedAt) / 1000;
    }

    /** This app's version and build. The build is the CRC32 of its own file, which the script's log
     *  names as well: the version alone is the same for every build. */
    private static synchronized String version() {
        if (build == null) {
            String v = "?", crc = "?";
            try {
                v = app.getPackageManager().getPackageInfo(app.getPackageName(), 0).versionName;
                CRC32 c = new CRC32();
                FileInputStream in = new FileInputStream(app.getPackageCodePath());
                try {
                    byte[] b = new byte[8192];
                    for (int n; (n = in.read(b)) > 0; ) c.update(b, 0, n);
                } finally {
                    in.close();
                }
                crc = String.format(Locale.US, "%08x", c.getValue());
            } catch (Throwable t) {
                // shown as "?"
            }
            build = v + " build " + crc;
        }
        return build;
    }

    /** The card over the page, or none before the first answer. Its message's first paragraph is the
     *  larger one; under it the bar while work is under way, or what the owner can press now; the
     *  facts last, under a line. While the stick is in, a note above the buttons asks for it, and the
     *  buttons are greyed. */
    private void render(String text, String f, int m) {
        boolean refused = text == null && refusal != null;
        if (refused) text = refusal;
        boolean held = stick && m != CHECK && m != WAIT;
        see(R.id.card, text != null);
        see(R.id.stick_page, held && text == null);
        hold(R.id.proceed, held);
        hold(R.id.decline, held);
        if (text == null) return;
        see(R.id.stick_card, held);
        hold(R.id.yes, held);
        hold(R.id.no, held);
        int cut = text.indexOf("\n\n");
        ((TextView) findViewById(R.id.message)).setText(cut < 0 ? text : text.substring(0, cut));
        ((TextView) findViewById(R.id.detail)).setText(cut < 0 ? "" : text.substring(cut + 2));
        see(R.id.detail, cut >= 0);
        see(R.id.bar, m == WAIT);
        see(R.id.buttons, m != WAIT);
        TextView yes = (TextView) findViewById(R.id.yes);
        yes.setText(refused ? R.string.ok : m == CHECK ? R.string.check_status
                : m == HAVE ? R.string.remove_installer : R.string.proceed);
        yes.setTextColor(getResources().getColor((m == ASK || m == HAVE) && !refused ? R.color.accent : R.color.ink));
        ((TextView) findViewById(R.id.no)).setText(m == REMOVE ? R.string.remove_installer
                : m == HAVE ? R.string.install_anyway : R.string.decline);
        see(R.id.yes, m != REMOVE);
        see(R.id.no, m != CHECK && !refused);
        ((TextView) findViewById(R.id.facts)).setText(f);
        see(R.id.facts_box, !f.isEmpty());
    }

    private void see(int id, boolean v) {
        findViewById(id).setVisibility(v ? View.VISIBLE : View.GONE);
    }

    /** Greyed and not pressable while held. */
    private void hold(int id, boolean held) {
        View v = findViewById(id);
        v.setEnabled(!held);
        v.setAlpha(held ? 0.35f : 1f);
    }

    private static SharedPreferences prefs() {
        return app.getSharedPreferences("attempt", Context.MODE_PRIVATE);
    }

    /** How many times Proceed or Decline was pressed on this unit, kept when an attempt is cleared. */
    private static SharedPreferences count() {
        return app.getSharedPreferences("count", Context.MODE_PRIVATE);
    }

    private static void start(Runnable r) {
        new Thread(r).start();
    }

    private static boolean pause(long ms) {
        try {
            Thread.sleep(ms);
            return true;
        } catch (InterruptedException e) {
            return false;
        }
    }

    /** The process's exit status, or -1 when it has none after s seconds: it is stopped then. */
    private static int exitWithin(Process p, int s) {
        for (int i = 0; i < s * 10; i++) {
            try {
                return p.exitValue();
            } catch (IllegalThreadStateException e) {
                if (!pause(100)) break;
            }
        }
        p.destroy();
        return -1;
    }

    /** What the script says it is doing for this attempt, or "". */
    private static String step(String token) {
        try {
            BufferedReader in = new BufferedReader(new FileReader(STEP));
            try {
                String t = in.readLine(), what = in.readLine();
                if (token.equals(t) && what != null) return what;
            } finally {
                in.close();
            }
        } catch (Exception e) {
            // none yet
        }
        return "";
    }

    /** This attempt's {state, detail} from RESULT, or null while there is none. */
    private static String[] result(String token) {
        try {
            BufferedReader in = new BufferedReader(new FileReader(RESULT));
            try {
                String t = in.readLine(), state = in.readLine(), detail = in.readLine();
                if (token.equals(t) && state != null) return new String[]{state, detail == null ? "" : detail};
            } finally {
                in.close();
            }
        } catch (Exception e) {
            // none yet
        }
        return null;
    }

    /** NEMESIS's files are in /system at the sizes the stage had when Proceed was pressed. */
    private static boolean sameSizes() {
        long bin = prefs().getLong(P_BIN, 0), apk = prefs().getLong(P_APK, 0);
        return bin > 0 && apk > 0 && new File(CLI).length() == bin && new File(MANAGER).length() == apk;
    }

    /** ...and both were written since the press: an install replaces each with a new file. */
    private static boolean placedFiles() {
        return sameSizes() && new File(CLI).lastModified() != prefs().getLong(P_BIN_T, -1)
                && new File(MANAGER).lastModified() != prefs().getLong(P_APK_T, -1);
    }

    /** ...and so was the boot script, the last file the install puts in place. */
    private static boolean installedFiles() {
        File rec = new File(RECOVERY);
        return placedFiles() && rec.exists() && rec.lastModified() != prefs().getLong(P_REC_T, -1);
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

    /** Whether the control script, or the finisher it hands over to, is running: init's record of the
     *  service, or the processes. False as well when neither can be seen, so the caller only trusts
     *  "not running" once it has seen one. */
    private static boolean scriptRunning() {
        if ("running".equals(prop(SERVICE))) return true;
        File[] ps = new File("/proc").listFiles();
        if (ps == null) return false;
        byte[] b = new byte[4096];
        for (File p : ps) {
            String n = p.getName();
            if (n.isEmpty() || n.charAt(0) < '1' || n.charAt(0) > '9') continue;
            int len = 0;
            try {
                InputStream in = new FileInputStream(new File(p, "cmdline"));
                try {
                    for (int k; len < b.length && (k = in.read(b, len, b.length - len)) > 0; ) len += k;
                } finally {
                    in.close();
                }
            } catch (Exception e) {
                continue; // gone, or not ours to read
            }
            for (int s = 0, e = 0; e <= len; e++) {
                if (e == len || b[e] == 0) {
                    String arg = new String(b, s, e - s);
                    if (arg.equals(SCRIPT) || arg.equals(FINISHER)) return true;
                    s = e + 1;
                }
            }
        }
        return false;
    }

    /** Whether the script has begun this attempt: it writes the token to STARTED, or takes the answer
     *  away. False when neither happens within START_WAIT_S seconds: the script did not run. */
    private static boolean started(String token) {
        for (int i = 0; ; i++) {
            if (!new File(AGREEMENT).exists() || startedWith(token)) return true;
            if (i == START_WAIT_S) return false;
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                return false;
            }
        }
    }

    /** Take back an answer the script has not read, so that a later start of the unit does not act on
     *  it. False when the script got to it first, so it is running after all, or when the answer could
     *  not be removed (the storage no longer writable): a start would still act on it. */
    private static boolean withdrawn(String token) {
        if (!new File(AGREEMENT).delete()) return false;
        try {
            Thread.sleep(2000); // read just before the delete: the start mark follows at once
        } catch (InterruptedException e) {
            // check now
        }
        return !startedWith(token);
    }

    private static boolean startedWith(String token) {
        try {
            BufferedReader in = new BufferedReader(new FileReader(STARTED));
            try {
                return token.equals(in.readLine());
            } finally {
                in.close();
            }
        } catch (Exception e) {
            return false; // not written yet
        }
    }
}
