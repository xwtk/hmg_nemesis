package hmgapi.hook;

import android.util.Log;

import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * HMG-API's hook points, for the points EPP's add-on mods use. The add-on's patch to the app calls
 * before() at the start of a hooked method and after() before it returns (or afterOnce() from a later
 * method), so hooks run without a hook engine; field and call points go through reflection as before. The table is the names on this
 * firmware (HMG-API's car map, CEEV CAN 250818).
 */
public final class Points {
    private Points() {}

    static final String TAG = "EPP";

    /** id -> {class, member, kind: m (method, param types after), f (field)} */
    static final Map<String, String[]> TABLE = new HashMap<String, String[]>();

    static {
        String init = "com.tcc.iap2server.Iap2InitInformationMsg", svc = "com.tcc.iap2server.Iap2Service";
        String cp = "com.daudio.app.dipo.telechips.CarPlayService";
        put("iap2.init_info.check_supports_features", init, "checkSupportsFeatures", "m");
        put("iap2.init_info.use_vehicle_information", init, "iAP2UsedVehicelInformation", "f");
        put("iap2.init_info.use_vehicle_status", init, "iAP2UsedVehicleStatus", "f");
        put("iap2.service.get_component", svc, "getComponent", "m");
        put("iap2.service.native_handle", svc, "mHandleIap2", "f");
        put("iap2.service.native_lock", svc, "mLock", "f");
        put("iap2.service.on_bind", svc, "onBind", "m", "android.content.Intent");
        put("iap2.service.on_create", svc, "onCreate", "m");
        put("iap2.service.on_destroy", svc, "onDestroy", "m");
        put("iap2.service.receive_connect", svc, "receiveConnect", "m", "int");
        put("iap2.service.receive_disconnect", svc, "receiveDisconnect", "m", "int");
        put("dipo.carplay.session_started", cp, "onSessionStarted", "m", "int");
        put("dipo.carplay.session_finalized", cp, "onSessionFinalized", "m", "int");
    }

    static void put(String id, String cls, String member, String kind, String... params) {
        String[] e = new String[3 + params.length];
        e[0] = cls;
        e[1] = member;
        e[2] = kind;
        System.arraycopy(params, 0, e, 3, params.length);
        TABLE.put(id, e);
    }

    static final Map<String, List<MethodHook>> HOOKS = new HashMap<String, List<MethodHook>>();
    static final Map<String, Member> MEMBERS = new HashMap<String, Member>();

    public static boolean ready() {
        return true;
    }

    public static boolean has(String id) {
        return TABLE.containsKey(id);
    }

    public static boolean complete(String app) {
        return true;
    }

    static String[] entry(String id) {
        String[] e = TABLE.get(id);
        if (e == null) throw new IllegalArgumentException("no hook point " + id + " in this car's map");
        return e;
    }

    static Class<?> type(String n, ClassLoader cl) throws ClassNotFoundException {
        if ("int".equals(n)) return int.class;
        if ("long".equals(n)) return long.class;
        if ("boolean".equals(n)) return boolean.class;
        return Class.forName(n, false, cl);
    }

    static Member member(ClassLoader cl, String id) {
        synchronized (MEMBERS) {
            Member m = MEMBERS.get(id);
            if (m != null) return m;
            String[] e = entry(id);
            try {
                Class<?> c = Class.forName(e[0], false, cl != null ? cl : Points.class.getClassLoader());
                if ("f".equals(e[2])) {
                    Field f = c.getDeclaredField(e[1]);
                    f.setAccessible(true);
                    m = f;
                } else {
                    Class<?>[] ps = new Class<?>[e.length - 3];
                    for (int i = 3; i < e.length; i++) ps[i - 3] = type(e[i], c.getClassLoader());
                    Method mm = c.getDeclaredMethod(e[1], ps);
                    mm.setAccessible(true);
                    m = mm;
                }
            } catch (Exception x) {
                throw new IllegalArgumentException(id + ": " + x);
            }
            MEMBERS.put(id, m);
            return m;
        }
    }

    public static Field field(ClassLoader cl, String id) {
        return (Field) member(cl, id);
    }

    public static Object get(ClassLoader cl, String id, Object obj) {
        try {
            return field(cl, id).get(obj);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(id + ": " + e);
        }
    }

    public static Object call(ClassLoader cl, String id, Object obj, Object... args) throws Exception {
        return ((Method) member(cl, id)).invoke(obj, args);
    }

    public static Member hook(ClassLoader cl, String id, MethodHook hook) {
        Member m = member(cl, id);
        synchronized (HOOKS) {
            List<MethodHook> l = HOOKS.get(id);
            if (l == null) HOOKS.put(id, l = new ArrayList<MethodHook>());
            int at = l.size();
            while (at > 0 && l.get(at - 1).priority > hook.priority) at--;
            l.add(at, hook);
        }
        return m;
    }

    static List<MethodHook> hooks(String id) {
        synchronized (HOOKS) {
            List<MethodHook> l = HOOKS.get(id);
            return l == null || l.isEmpty() ? null : new ArrayList<MethodHook>(l);
        }
    }

    /**
     * Called first in a hooked method (by the patched app). Null when nothing hooks it: the method
     * then runs as stock. A hook may skip the method only in "replace" mode (none of EPP's mods
     * declares it), so the method always goes on.
     */
    public static MethodHook.Param enter(String id, Object thiz, Object[] args) {
        List<MethodHook> l = hooks(id);
        if (l == null) return null;
        MethodHook.Param p;
        try {
            p = new MethodHook.Param(member(thiz != null ? thiz.getClass().getClassLoader() : null, id), thiz,
                    args != null ? args : new Object[0]);
        } catch (Throwable t) {
            Log.e(TAG, id + ": " + t);
            return null;
        }
        for (MethodHook h : l) {
            try {
                h.beforeHookedMethod(p);
            } catch (Throwable t) {
                Log.e(TAG, id + " before: " + Log.getStackTraceString(t));
            }
        }
        return p;
    }

    /** The patched app's call at the start of a hooked method: the before hooks. */
    public static void before(String id, Object thiz, Object[] args) {
        enter(id, thiz, args);
    }

    /** The patched app's call before a hooked (void) method returns: the after hooks. */
    public static void after(String id, Object thiz, Object[] args) {
        List<MethodHook> l = hooks(id);
        if (l == null) return;
        MethodHook.Param p;
        try {
            p = new MethodHook.Param(member(thiz != null ? thiz.getClass().getClassLoader() : null, id), thiz,
                    args != null ? args : new Object[0]);
        } catch (Throwable t) {
            Log.e(TAG, id + ": " + t);
            return;
        }
        exit(p, id, thiz);
    }

    private static final java.util.Map<Object, Boolean> ONCE = new java.util.WeakHashMap<Object, Boolean>();

    /**
     * The after hooks of id, once per object: an add-on can't edit a method EPP edits, so it calls this
     * from the first methods that run after it (Iap2Service.onBind and onStartCommand run after onCreate).
     */
    public static void afterOnce(String id, Object thiz, Object[] args) {
        synchronized (ONCE) {
            if (thiz == null || ONCE.containsKey(thiz)) return;
            ONCE.put(thiz, Boolean.TRUE);
        }
        after(id, thiz, args);
    }

    /** Called before the hooked method returns (void methods), with what enter() gave. */
    public static void exit(MethodHook.Param p, String id, Object thiz) {
        if (p == null) {
            List<MethodHook> l = hooks(id);
            if (l == null) return;
            p = enter0(id, thiz);
            if (p == null) return;
        }
        List<MethodHook> l = hooks(id);
        if (l == null) return;
        for (MethodHook h : l) {
            try {
                h.afterHookedMethod(p);
            } catch (Throwable t) {
                Log.e(TAG, id + " after: " + Log.getStackTraceString(t));
            }
        }
    }

    /** a Param for an after hook whose method had no hooks yet when it started */
    private static MethodHook.Param enter0(String id, Object thiz) {
        try {
            return new MethodHook.Param(member(thiz != null ? thiz.getClass().getClassLoader() : null, id), thiz, new Object[0]);
        } catch (Throwable t) {
            return null;
        }
    }
}
