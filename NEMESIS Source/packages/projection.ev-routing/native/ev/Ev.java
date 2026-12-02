package epp.ev;

import android.content.Context;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.WeakHashMap;

import org.egmp.carplay.ev.app.AppProvider;
import org.egmp.carplay.ev.app.NativeBridge;

/**
 * EV Routing's entry points in Iap2ServerApp, called directly by the patched methods (NEMESIS.data). The switch
 * ev_routing is read once, when the app starts (Iap2SvcManager.onCreate); off, every entry point returns at once.
 */
public final class Ev {
    static final String VERSION = "0.4.3-ioniq6.15.1";
    private static final Map<Object, Boolean> STARTED = new WeakHashMap<Object, Boolean>();
    private static boolean booted;
    private static volatile Mod mod;

    private Ev() {}

    /** Iap2SvcManager.onCreate, first */
    public static synchronized void boot(Context c) {
        if (booted || c == null) return;
        booted = true;
        Mod m = new Mod(c);
        if (!Mod.on("ev_routing", true)) {
            m.state("off " + System.currentTimeMillis());
            m.log("off (ev_routing=0)");
            return;
        }
        m.state("starting " + System.currentTimeMillis());
        try {
            enableGroups();
            mod = m;
            m.state("loaded " + VERSION + " " + System.currentTimeMillis());
            m.log(VERSION + " loaded");
        } catch (Throwable t) {
            fail(m, t);
        }
    }

    /** Iap2InitInformationMsg.writeToParcel and updateEaNativeScenario, first: they run after checkSupportsFeatures */
    public static void groups() {
        Mod m = mod;
        if (m == null) return;
        try {
            enableGroups();
        } catch (Throwable t) {
            m.error("vehicle groups", t);
        }
    }

    /** Iap2Service.onBind and onStartCommand, first (they run after onCreate): once per service */
    public static void created(Object service) {
        Mod m = mod;
        if (m == null) return;
        synchronized (STARTED) { // before AppProvider.start, which calls onBind itself
            if (STARTED.put(service, Boolean.TRUE) != null) return;
        }
        try {
            NativeBridge.load("/system/lib/libcarplayev.so");
            AppProvider.start(m, m, service, Profile.JSON);
        } catch (Throwable t) {
            fail(m, t);
        }
    }

    /** Iap2Service.onDestroy, first */
    public static void destroyed() {
        Mod m = mod;
        if (m == null) return;
        try {
            AppProvider.stop();
        } catch (Throwable t) {
            m.error("stop", t);
        }
    }

    /** the vehicle information and vehicle status groups in the iAP2 identification */
    private static void enableGroups() throws Exception {
        Class<?> c = Class.forName("com.tcc.iap2server.Iap2InitInformationMsg");
        for (String n : new String[]{"iAP2UsedVehicelInformation", "iAP2UsedVehicleStatus"}) {
            Field f = c.getDeclaredField(n);
            f.setAccessible(true);
            f.setInt(null, 1);
        }
    }

    private static void fail(Mod m, Throwable t) {
        m.state("failed " + String.valueOf(t).replace('\n', ' '));
        m.error("not loaded", t);
    }
}
