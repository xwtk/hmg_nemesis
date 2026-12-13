package com.nemesis.installer;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/** The NEMESIS Installation Interface: a warning the user confirms or declines.
 *  The choice is written to /storage/upgrade/nemesis/NEMESISAGREEMENT (1 or 0)
 *  and the head unit's misc service is poked so the root-side nemesis script
 *  at /data/nemesis/nemesis runs. */
public class InstallerActivity extends Activity implements View.OnClickListener {
    private static final String AGREEMENT = "/storage/upgrade/NEMESISAGREEMENT";
    /** What the card over the page is for. */
    private static final int NONE = 0, REFUSED = 1, WORKING = 2, FAILED = 3;

    private int card = NONE;
    private String said = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int refused = Compat.check(this);
        if (refused != 0) {
            // The root script checks again; Decline's cleanup runs once the owner has read why.
            card = REFUSED;
            said = getString(refused);
        }
        build();
    }

    /** Day or night came: the page is made again in its colours, and the card and its work go on. */
    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        build();
    }

    @Override
    public void onBackPressed() {
        if (card == FAILED) show(NONE, "");
        else if (card != REFUSED) super.onBackPressed();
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
        for (int id : new int[] {R.id.proceed, R.id.decline, R.id.ok}) findViewById(id).setOnClickListener(this);
        show(card, said);
    }

    public void onClick(View v) {
        if (v.getId() != R.id.ok) submit(v.getId() == R.id.proceed);
        else if (card == REFUSED) submit(false);
        else show(NONE, "");
    }

    /** The card over the page, or none. Its message's first paragraph is the larger one. */
    private void show(int what, String text) {
        card = what;
        said = text;
        int cut = text.indexOf("\n\n");
        ((TextView) findViewById(R.id.message)).setText(cut < 0 ? text : text.substring(0, cut));
        ((TextView) findViewById(R.id.detail)).setText(cut < 0 ? "" : text.substring(cut + 2));
        see(R.id.detail, cut >= 0);
        see(R.id.bar, what == WORKING);
        see(R.id.ok, what != WORKING);
        see(R.id.card, what != NONE);
    }

    private void see(int id, boolean v) {
        findViewById(id).setVisibility(v ? View.VISIBLE : View.GONE);
    }

    /** Write the choice and poke the misc service that starts the root-side script. */
    private void submit(final boolean agree) {
        if (card == WORKING) return;
        show(WORKING, getString(agree ? R.string.installing : R.string.removing));
        final String v = agree ? "1" : "0";
        new Thread(new Runnable() {
            public void run() {
                // Which step failed and why, so a stuck screen can be diagnosed
                // from a photo instead of needing a logcat nobody can pull here.
                String detail = null;
                try {
                    // nemesis root on this unit runs with CapBnd=0xc0 (SETUID/SETGID only);
                    // no DAC_OVERRIDE, so it cannot read our default 0600. World-readable it.
                    File f = new File(AGREEMENT);
                    FileOutputStream fos = new FileOutputStream(f);
                    fos.write((v + "\n").getBytes("UTF-8"));
                    fos.close();
                    f.setReadable(true, false);
                    f.setWritable(true, false);
                } catch (Throwable t) {
                    detail = "agreement write: " + t;
                }
                if (detail == null) {
                    try {
                        int rc = Runtime.getRuntime().exec(new String[]{"sh", "-c",
                                "service call com.hkmc.misc 6 s16 NEMESISSVC"}).waitFor();
                        if (rc != 0) {
                            detail = "service call exit " + rc;
                        }
                    } catch (Throwable t) {
                        detail = "service call: " + t;
                    }
                }
                // A failure here (storage not yet writable right after boot, the
                // misc service rejecting the transaction) must not leave the user
                // stuck on this card forever with no way to retry.
                if (detail != null) {
                    final String d = detail;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            show(FAILED, getString(R.string.submit_error, d));
                        }
                    });
                }
            }
        }).start();
    }
}
