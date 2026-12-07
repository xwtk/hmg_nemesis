package epp.ultra;

import android.content.Context;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;

/** What CarPlay Ultra's classes (native/mod) need around them: the app, the log, fixed settings, /data/nemesis/epp. */
public final class Mod {
    static final String ROOT = "/data/nemesis/epp";
    public final Context context;
    public final ClassLoader classLoader = Mod.class.getClassLoader();
    public final String packageName, processName;

    Mod(Context c) {
        context = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        packageName = processName = c.getPackageName();
    }

    public void log(String s) {
        Log.i("EPP", "[CarPlay Ultra] " + s);
    }

    public void error(String s, Throwable t) {
        Log.e("EPP", "[CarPlay Ultra] " + s + (t == null ? "" : ": " + Log.getStackTraceString(t)));
    }

    /** The mod's settings, at its released defaults (each is also the fallback its code passes). */
    public String settingString(String key, String fallback) {
        return fallback;
    }

    public boolean settingBoolean(String key, boolean fallback) {
        return fallback;
    }

    /** key=0|1 in /data/nemesis/epp/settings; def without a line or a file */
    static boolean on(String key, boolean def) {
        try {
            BufferedReader r = new BufferedReader(new FileReader(ROOT + "/settings"));
            try {
                for (String l; (l = r.readLine()) != null;)
                    if (l.startsWith(key + "=")) return l.substring(key.length() + 1).trim().equals("1");
            } finally {
                r.close();
            }
        } catch (Exception e) {
            // no file yet, or unreadable: the default
        }
        return def;
    }

    /** state/cp-climate: the EPP app's Status tab, the libCarPlayCore gate and svc/fw.sh read it */
    void state(String text) {
        File dir = new File(ROOT, "state"), tmp = new File(dir, ".cp-climate.tmp");
        try {
            FileOutputStream o = new FileOutputStream(tmp);
            try {
                o.write((text + "\n").getBytes("UTF-8"));
            } finally {
                o.close();
            }
            tmp.setReadable(true, false);
            if (!tmp.renameTo(new File(dir, "cp-climate"))) tmp.delete();
        } catch (Exception e) {
            error("state", e);
        }
    }
}
