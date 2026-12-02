package hmgapi.hook;

import android.util.Log;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * HMG-API's mod context, as Enhanced Phone Projection runs a mod: same API, settings from the mod's
 * settings.json defaults and EPP's own file, hooks through Points, native patches already in the
 * library files (EPP's LivePatch steps), logged under EPP's tag with the mod's id.
 */
public final class ModContext {
    public final String id;
    public final String version;
    public final File dir;
    volatile JSONObject settings;
    volatile boolean enabled = true;
    final Set<String> requires = new HashSet<String>();
    static final Map<String, Map<String, Object>> published = new ConcurrentHashMap<String, Map<String, Object>>();
    final Map<String, String> declared = new HashMap<String, String>();
    /** the loader of the mod's jar: appPart loads from it */
    ClassLoader modLoader;

    /**
     * Libraries EPP patches in the file, mapped to the stock md5 a mod checks for: the mod's code reads
     * the library it expects (its patch is in the file now, not applied in memory).
     */
    static final Map<String, String> STOCK_ALIAS = new HashMap<String, String>();

    ModContext(String id, String version, File dir, JSONObject settings) {
        this.id = id;
        this.version = version;
        this.dir = dir;
        this.settings = settings;
    }

    public java.lang.reflect.Member hook(ClassLoader cl, String point, MethodHook hook) {
        String mode = declared.get(point);
        if (mode == null) throw new IllegalStateException(id + ": hook point " + point + " isn't declared in mod.json");
        Guard g = new Guard(this, point, mode, hook);
        g.priority = "replace".equals(mode) ? 1 : 0;
        return Points.hook(cl, point, g);
    }

    /** HMG-API's rules: a hook does only what its declared mode allows; the rest is undone. */
    static final class Guard extends MethodHook {
        final ModContext mod;
        final String point, mode;
        final MethodHook inner;
        boolean warned;

        Guard(ModContext mod, String point, String mode, MethodHook inner) {
            this.mod = mod;
            this.point = point;
            this.mode = mode;
            this.inner = inner;
        }

        void warn(String what) {
            if (warned) return;
            warned = true;
            mod.error(what + " on " + point + ", but it declared \"" + mode + "\": undone", null);
        }

        @Override
        protected void beforeHookedMethod(Param p) throws Throwable {
            if (!mod.enabled) return;
            Object[] was = p.args.clone();
            inner.beforeHookedMethod(p);
            if (p.returnEarly && !"replace".equals(mode)) {
                p.reset();
                warn("it skipped the original method");
            }
            if ("observe".equals(mode)) {
                for (int i = 0; i < was.length; i++) {
                    if (p.args[i] != was[i]) {
                        System.arraycopy(was, 0, p.args, 0, was.length);
                        warn("it changed the arguments");
                        break;
                    }
                }
            }
        }

        @Override
        protected void afterHookedMethod(Param p) throws Throwable {
            if (!mod.enabled) return;
            Object r = p.getResult();
            Throwable t = p.getThrowable();
            inner.afterHookedMethod(p);
            if ("observe".equals(mod.declared.get(point)) && (p.getResult() != r || p.getThrowable() != t)) {
                if (t != null) p.setThrowable(t);
                else p.setResult(r);
                warn("it changed the result");
            }
        }
    }

    public Class<?> appPart(LoadedApp app, String className) throws Exception {
        return Class.forName(className, true, modLoader);
    }

    /** The recipe is in the library file already (EPP's LivePatch step), nothing to do in memory. */
    public void nativePatch(LoadedApp app, String lib) {
        log("native patch " + lib + ": in the file (Enhanced Phone Projection)");
    }

    public boolean enabled() {
        return enabled;
    }

    public void publish(String name, Object api) {
        Map<String, Object> m = published.get(id);
        if (m == null) published.put(id, m = new ConcurrentHashMap<String, Object>());
        m.put(name, api);
    }

    public Object use(String modId, String name) {
        Map<String, Object> m = published.get(modId);
        return m == null ? null : m.get(name);
    }

    public Object setting(String key) {
        return settings.opt(key);
    }

    public String settingString(String key, String fallback) {
        Object v = settings.opt(key);
        return v == null || v == JSONObject.NULL ? fallback : String.valueOf(v);
    }

    public boolean settingBoolean(String key, boolean fallback) {
        Object v = settings.opt(key);
        return v instanceof Boolean ? (Boolean) v : fallback;
    }

    public int settingInt(String key, int fallback) {
        Object v = settings.opt(key);
        return v instanceof Number ? ((Number) v).intValue() : fallback;
    }

    public void log(String message) {
        Log.i("EPP", "[" + Runtime.name(id) + "] " + message);
    }

    public void error(String message, Throwable t) {
        Log.e("EPP", "[" + Runtime.name(id) + "] " + message + (t == null ? "" : ": " + Log.getStackTraceString(t)));
    }

    private static final Map<String, String> MD5S = new HashMap<String, String>();

    public static String md5(String path) {
        synchronized (MD5S) {
            if (MD5S.containsKey(path)) return MD5S.get(path);
            String r = null;
            try {
                MessageDigest d = MessageDigest.getInstance("MD5");
                InputStream in = new FileInputStream(path);
                try {
                    byte[] b = new byte[65536];
                    int n;
                    while ((n = in.read(b)) > 0) d.update(b, 0, n);
                } finally {
                    in.close();
                }
                StringBuilder s = new StringBuilder();
                for (byte x : d.digest()) s.append(String.format("%02x", x & 0xff));
                r = s.toString();
                String stock = STOCK_ALIAS.get(r);
                if (stock != null) r = stock;
            } catch (Exception e) {
                r = null;
            }
            MD5S.put(path, r);
            return r;
        }
    }
}
