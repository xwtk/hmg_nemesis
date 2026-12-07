package epp.ev;

import android.content.Context;
import android.os.Parcel;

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
    private static volatile Precondition precondition;   // null: ev_precondition is off
    private static volatile boolean armed;   // libiap2session hands the phone's charging stop to libcarplayev.so (livepatch applied)
    private static final Object NONE = new Object();
    // the last RouteGuidanceUpdate values (what 0x78 carried), as the phone sends only what changed
    private static int guidance = -1, meters = -1, seconds = -1;
    private static int rgSeen = -1;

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
            if (Mod.precondition()) precondition = Precondition.create(m);
            else m.log("automatic preconditioning off (ev_precondition=0)");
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
        Car car = Car.get(service);
        if (car.known()) start(m, service, car);
        else waitForCar(m, service);
    }

    /** the car's HSCAN service can come up after Iap2ServerApp: asks every 2 s for 2 min, then starts on the main thread */
    private static void waitForCar(final Mod m, final Object service) {
        m.log("CarPlayEV waiting for the car's engine type");
        new Thread("CarPlayEVCar") {
            @Override
            public void run() {
                Car car = null;
                for (int i = 0; i < 60; i++) {
                    try {
                        Thread.sleep(2000);
                    } catch (InterruptedException e) {
                        return;
                    }
                    car = Car.get(service);
                    if (car.known()) break;
                }
                final Car got = car;
                new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        Ev.start(m, service, got);
                    }
                });
            }
        }.start();
    }

    private static void start(Mod m, Object service, Car car) {
        try {
            m.log("CarPlayEV car " + car);
            String profile = Profile.forCar(car);
            if (profile == null) {
                m.log("CarPlayEV off: " + (car.plugs() ? "the car didn't give its battery's capacity" : "not an EV or plug-in hybrid"));
                return;
            }
            NativeBridge.load("/system/lib/libcarplayev.so");
            String[] ports = car.carplayConnectors();
            m.log("CarPlayEV ports: " + Car.portName(ports[0]) + " + " + Car.portName(ports[1]) + " (market " + (car.market.length() > 0 ? car.market : "unknown") + ")");
            AppProvider.start(m, m, service, profile);
            if (precondition != null) {
                int rc = NativeBridge.precondition(1);
                armed = rc == 0;
                m.log("CarPlayEV automatic preconditioning " + (armed ? "on" : "not armed: " + rc + " (bin/livepatch not applied?)"));
            }
        } catch (Throwable t) {
            fail(m, t);
        }
    }

    /** Iap2Service.onDestroy, first */
    public static void destroyed() {
        Mod m = mod;
        if (m == null) return;
        try {
            rgStop("service destroyed");
            AppProvider.stop();
        } catch (Throwable t) {
            m.error("stop", t);
        }
    }

    /** Automatic battery preconditioning for the shared controller: null while ev_routing or ev_precondition is off */
    public static Precondition precondition() {
        return precondition;
    }

    /**
     * Iap2Service$2.Iap2SvcStartRouteGuidanceUpdate, before the item count is written: what the count is with void parameters
     * 4 (supportsTimeZoneOffset) and 5 (supportsPreconditioning) for every valid component. Without 5 the phone sends no
     * charging stop. total is the stock count: one item per valid component, and the same for each of 1 and 2 asked for.
     */
    public static int rgCount(int total, boolean sourceName, boolean sourceSupport) {
        if (!armed) return total;
        int per = 1 + (sourceName ? 1 : 0) + (sourceSupport ? 1 : 0);
        return total + 2 * (total / per);
    }

    /** the same method, for each valid component, after parameters 3 and 1: the two items rgCount counted */
    public static void rgParams(Parcel data) {
        if (!armed) return;
        for (int id = 4; id <= 5; id++) {
            data.writeInt(id);
            data.writeInt(0xc);   // void, as 1 and 2
            data.writeInt(1);
        }
    }

    /** Iap2HandleNoti.sendEventToNotiHandler, first: 0x78 is RouteGuidanceUpdate, its parcel the parameters the stock parser knows */
    public static void noti(int what, int arg1, int arg2, Object obj) {
        Precondition p = precondition;
        if (p == null || what != 0x78 || !(obj instanceof Parcel)) return;
        try {
            Parcel parcel = (Parcel) obj;
            long[] v = {Long.MIN_VALUE, Long.MIN_VALUE, Long.MIN_VALUE};   // state (1), time (6), distance (7)
            int at = parcel.dataPosition();
            try {
                parcel.setDataPosition(0);
                items(parcel, v, true);
            } finally {
                parcel.setDataPosition(at);
            }
            synchronized (NONE) {
                if (v[0] != Long.MIN_VALUE) guidance = (int) v[0];
                if (v[1] != Long.MIN_VALUE) seconds = cap(v[1]);
                if (v[2] != Long.MIN_VALUE) meters = cap(v[2]);
                // 1 active; 0 not active and 2 arrived end it; loading, locating and rerouting (3-6) leave it as it is
                if (guidance == 0 || guidance == 2) {
                    p.stop("guidance state " + guidance);
                    clearNext();
                    return;
                }
                if (guidance != 1) return;
                int[] rg = NativeBridge.rgEv();   // {change count, stop type (-1 none), DC, max W, arrival Wh}
                if (rg != null && rg.length >= 5) {
                    if (rg[0] != rgSeen) {
                        rgSeen = rg[0];
                        Mod m = mod;
                        if (m != null) m.log("CarPlayEV next stop: type " + rg[1] + (rg[2] == 1 ? " DC" : "") + " " + rg[3] + " W, arrival " + rg[4] + " Wh");
                    }
                    p.update(rg[1] >= 2 && rg[2] == 1, meters, seconds, "carplay");
                }
            }
        } catch (Throwable t) {
            Mod m = mod;
            if (m != null) m.error("CarPlayEV route guidance update", t);
        }
    }

    /** Iap2SvcStopRouteGuidanceUpdate, first; the phone leaving and the service ending call it too */
    public static void rgStop(String why) {
        Precondition p = precondition;
        if (p == null) return;
        p.stop(why);
        synchronized (NONE) {
            clearNext();
        }
    }

    public static void rgStopped() {
        rgStop("route guidance stopped");
    }

    /** an int for a long, below 2^31 (the porter reads a literal 0x7f...... as a resource id, so not Integer.MAX_VALUE) */
    private static int cap(long v) {
        return v > 2000000000L ? 2000000000 : (int) v;
    }

    private static void clearNext() {
        guidance = meters = seconds = -1;
        rgSeen = -1;
        try {
            NativeBridge.rgClear();
        } catch (Throwable t) {
            // the library has none to clear
        }
    }

    /**
     * The parcel Iap2Service writes for a notification: the item count, then for each item its id, type and count and the
     * values (types 0 1 2 4 5 6 8 9: ints; 3 7: longs; 10: strings; 11 12: none; 13: a group, whose items follow the same way).
     * v takes the guidance state (1), the time remaining (6) and the distance remaining (7), from the top level.
     */
    static void items(Parcel p, long[] v, boolean top) {
        int n = p.readInt();
        for (int i = 0; i < n; i++) {
            int id = p.readInt(), type = p.readInt(), cnt = p.readInt();
            long last = 0;
            for (int k = 0; k < cnt && type != 11 && type != 12 && type != 13; k++) {
                if (type == 3 || type == 7) last = p.readLong();
                else if (type == 10) p.readString();
                else last = p.readInt();
            }
            if (type == 13) items(p, v, false);
            if (top && type != 10 && type != 11 && type != 12 && type != 13) {
                if (id == 1) v[0] = last;
                else if (id == 6) v[1] = last;
                else if (id == 7) v[2] = last;
            }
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
