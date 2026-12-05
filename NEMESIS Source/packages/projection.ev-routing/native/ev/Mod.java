package epp.ev;

import android.content.Context;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.lang.reflect.Field;

/** What EV Routing's classes (native/mod) need around them: the app, the log, fixed settings, /data/nemesis/epp. */
public final class Mod {
    static final String ROOT = "/data/nemesis/epp";
    public final Context context;
    public final ClassLoader classLoader = Mod.class.getClassLoader();

    Mod(Context c) {
        context = c.getApplicationContext() != null ? c.getApplicationContext() : c;
    }

    public void log(String s) {
        Log.i("EPP", "[EV Routing] " + s);
    }

    public void error(String s, Throwable t) {
        Log.e("EPP", "[EV Routing] " + s + (t == null ? "" : ": " + Log.getStackTraceString(t)));
    }

    public boolean enabled() {
        return true;
    }

    /** The mod's settings, at its released defaults. Its CarPlay theme needs CarPlay Ultra: only while that is on. */
    public String settingString(String key, String fallback) {
        if (key.equals("carplay_theme")) return on("carplay_ultra", new File(ROOT, "switches/carplay_ultra").exists()) ? "44C9FA31EC:985:19.0" : "off";
        return fallback; // carplay_theme_alt off, carplay_engine electric
    }

    public boolean settingBoolean(String key, boolean fallback) {
        return key.equals("carplay_start_session") || fallback;
    }

    /** Iap2Service's static native_lock and native_handle */
    public static Object get(ClassLoader cl, String id, Object o) throws Exception {
        Field f = Class.forName("com.tcc.iap2server.Iap2Service")
                .getDeclaredField(id.equals("iap2.service.native_lock") ? "mLock" : "mHandleIap2");
        f.setAccessible(true);
        return f.get(o);
    }

    /** Iap2Service.onBind, the only method the mod calls */
    public static Object call(ClassLoader cl, String id, Object service, Object[] args) throws Exception {
        return service.getClass().getMethod("onBind", android.content.Intent.class).invoke(service, args);
    }

    /** ev_precondition: automatic battery preconditioning (on by default); the app reads it once, at start */
    static boolean precondition() {
        return on("ev_precondition", true);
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

    /** state/egmp-carplay-ev-routing: the EPP app's Status tab and the libiap2client gate read it */
    void state(String text) {
        File dir = new File(ROOT, "state"), tmp = new File(dir, ".egmp-carplay-ev-routing.tmp");
        try {
            FileOutputStream o = new FileOutputStream(tmp);
            try {
                o.write((text + "\n").getBytes("UTF-8"));
            } finally {
                o.close();
            }
            tmp.setReadable(true, false);
            if (!tmp.renameTo(new File(dir, "egmp-carplay-ev-routing"))) tmp.delete();
        } catch (Exception e) {
            error("state", e);
        }
    }
}
