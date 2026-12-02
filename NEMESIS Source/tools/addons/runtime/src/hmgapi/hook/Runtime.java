package hmgapi.hook;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Iterator;

import dalvik.system.DexClassLoader;

/**
 * An EPP add-on's mod runtime (EPP's ADDONS.md): the add-on's patch to the app calls start() once with
 * "<mod id>:<switch key>". While the switch is on in /data/local/epp/settings (default: the add-on's
 * switch file), it loads the mod from /data/local/epp/mods/<id>/ (mod.json, its jar, settings.json
 * defaults, owner settings in settings.owner.json), the way HMG-API did: zygoteInit, then appLoaded.
 * It reports in /data/local/epp/state/<id>. A mod that fails stays off and the app runs stock.
 */
public final class Runtime {
    private Runtime() {}

    static final String TAG = "EPP";
    static final String ROOT = "/data/local/epp";
    private static boolean started;

    /** what the logs call a mod: cp-climate is CarPlay Ultra (its id stays for its folder and state file) */
    /** the add-on's label for the logs: name= in its switch file (CarPlay Ultra for cp-climate), else the id */
    private static volatile String label;

    static String name(String id) {
        String l = label;
        return l != null ? l : id;
    }

    static String switchName(String key) {
        String s = read(new File(ROOT + "/switches", key));
        if (s != null)
            for (String l : s.split("\n"))
                if (l.trim().startsWith("name=")) return l.trim().substring(5).trim();
        return null;
    }

    /** spec: "<mod id>:<switch key>" */
    public static void start(Context c, String spec) {
        synchronized (Runtime.class) {
            if (started || c == null || spec == null) return;
            started = true;
        }
        int colon = spec.indexOf(':');
        String id = colon < 0 ? spec : spec.substring(0, colon), key = colon < 0 ? spec : spec.substring(colon + 1);
        label = switchName(key);
        nativeAliases();
        if (!setting(key, switchDefault(key))) {
            state(id, "off " + System.currentTimeMillis());
            Log.i(TAG, name(id) + ": off (" + key + "=0)");
            return;
        }
        // the mod's native patch follows this file: on only once the Java side is in
        state(id, "starting " + System.currentTimeMillis());
        try {
            String v = load(c, id);
            state(id, "loaded " + v + " " + System.currentTimeMillis());
        } catch (Throwable t) {
            state(id, "failed " + String.valueOf(t).replace('\n', ' '));
            Log.e(TAG, name(id) + " not loaded: " + Log.getStackTraceString(t));
        }
    }

    /**
     * The libraries the add-ons patched at install (bin/lp-recipe), on whatever build this is:
     * /data/local/epp/native/<library> says "patched <md5 now> <md5 before>". A mod that checks its
     * library's md5 sees the one it was made for (the patch is in the file now, not applied in memory).
     */
    static void nativeAliases() {
        File[] f = new File(ROOT, "native").listFiles();
        if (f == null) return;
        for (File x : f) {
            String s = read(x);
            if (s == null) continue;
            String[] w = s.trim().split("\\s+");
            if (w.length >= 3 && w[0].equals("patched")) ModContext.STOCK_ALIAS.put(w[1], w[2]);
        }
    }

    /** default=1 in the add-on's switch file (/data/local/epp/switches/<key>) */
    static boolean switchDefault(String key) {
        String s = read(new File(ROOT + "/switches", key));
        if (s != null)
            for (String l : s.split("\n"))
                if (l.trim().startsWith("default=")) return l.trim().endsWith("=1");
        return false;
    }

    /**
     * /data/local/epp/state/<name>: what this process has (the mod's native patch and the EPP app's
     * Status read it). The folder belongs to system (EPP's postinstall); written whole, then renamed.
     */
    static void state(String name, String text) {
        try {
            File dir = new File(ROOT, "state"), tmp = new File(dir, "." + name + ".tmp");
            java.io.FileOutputStream out = new java.io.FileOutputStream(tmp);
            try {
                out.write((text + "\n").getBytes("UTF-8"));
            } finally {
                out.close();
            }
            tmp.setReadable(true, false);
            if (!tmp.renameTo(new File(dir, name))) tmp.delete();
        } catch (Exception e) {
            Log.w(TAG, "state " + name + ": " + e);
        }
    }

    /** /data/local/epp/settings: key=0|1 lines; def when the key isn't there */
    public static boolean setting(String key, boolean def) {
        String s = read(new File(ROOT, "settings"));
        if (s == null) return def;
        for (String l : s.split("\n")) {
            l = l.trim();
            if (l.startsWith(key + "=")) return l.endsWith("=1");
        }
        return def;
    }

    /** Loads mod id; returns its version. */
    static String load(Context c, String id) throws Throwable {
        File dir = new File(ROOT + "/mods/" + id);
        JSONObject mod = new JSONObject(read(new File(dir, "mod.json")));
        JSONObject hooks = mod.optJSONObject("hooks");
        String jar = hooks != null ? hooks.optString("jar", "hooks.jar") : "hooks.jar";
        JSONObject settings = new JSONObject();
        String defs = read(new File(dir, "settings.json"));
        if (defs != null) {
            JSONArray a = new JSONObject(defs).optJSONArray("settings");
            for (int i = 0; a != null && i < a.length(); i++) {
                JSONObject s = a.getJSONObject(i);
                if (s.has("key") && s.has("default")) settings.put(s.getString("key"), s.get("default"));
            }
        }
        String own = read(new File(dir, "settings.owner.json"));
        if (own != null) {
            JSONObject o = new JSONObject(own);
            for (Iterator<?> k = o.keys(); k.hasNext(); ) {
                String key = (String) k.next();
                settings.put(key, o.get(key));
            }
        }
        ModContext ctx = new ModContext(id, mod.optString("version", ""), dir, settings);
        JSONObject points = hooks != null ? hooks.optJSONObject("points") : null;
        if (points != null)
            for (Iterator<?> k = points.keys(); k.hasNext(); ) {
                String p = (String) k.next();
                ctx.declared.put(p, points.getString(p));
            }
        JSONArray req = mod.optJSONArray("requires");
        for (int i = 0; req != null && i < req.length(); i++) ctx.requires.add(req.getString(i));
        File opt = c.getDir("epp-dex", Context.MODE_PRIVATE);
        DexClassLoader cl = new DexClassLoader(new File(dir, jar).getPath(), opt.getPath(), null, Runtime.class.getClassLoader());
        ctx.modLoader = cl;
        ModEntry e = (ModEntry) cl.loadClass(hooks.getString("entry")).newInstance();
        String pkg = c.getPackageName();
        LoadedApp app = new LoadedApp(pkg, pkg, c.getClassLoader(), c.getApplicationContext() != null ? c.getApplicationContext() : c);
        e.zygoteInit(ctx);
        e.appLoaded(ctx, app);
        Log.i(TAG, name(id) + " " + ctx.version + " loaded in " + pkg);
        return ctx.version;
    }

    static String read(File f) {
        try {
            InputStream in = new FileInputStream(f);
            try {
                ByteArrayOutputStream b = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
                return b.toString("UTF-8");
            } finally {
                in.close();
            }
        } catch (Exception e) {
            return null;
        }
    }
}
