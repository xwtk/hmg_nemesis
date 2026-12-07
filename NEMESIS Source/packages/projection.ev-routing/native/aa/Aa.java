package epp.ev;

import android.content.Context;
import android.os.SystemClock;

import com.google.android.projection.protocol.SensorSource;

import java.io.FileInputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.Arrays;

import org.egmp.carplay.ev.app.VehicleSource;

/**
 * EV Routing's entry points in HKMC_GPM (Android Auto), called first in SensorSource.init and shutdown. The same
 * VehicleSource, profile and learning as CarPlay's; the message differs (AaModel), and the scale is the faster roads' one. The head unit gives the car's
 * fuel types and charge ports (epp.ev.Car), and for an EV or plug-in hybrid offers the energy model sensor and sends the
 * model while the phone is connected. All of it needs
 * bin/livepatch's kind aa in libautoreceiver_infobank: without its marker nothing is announced.
 *
 * Automatic battery preconditioning (Precondition, shared with CarPlay) reads what projection.turn-by-turn's epp.Nav holds,
 * by reflection: the trip to the next stop, whether that stop is a DC fast charger (the receiver sets a units bit from Google
 * Maps' NavigationState), and the navigation status. Without Turn-by-Turn (no epp.Nav in this app) it is simply unavailable.
 * It needs ev_routing and ev_precondition on; not the energy model's library patch.
 */
public final class Aa {
    static final int SENSOR_ENERGY_MODEL = 23;
    static final String LIB = "/system/lib/libautoreceiver_infobank.so";
    /** what livepatch leaves in the library (livepatch_addons.c AA_MARKER) */
    static final byte[] MARKER = {'e', 'p', 'p', 'a', 'a', 'e', 'v', '1'};
    static final long FIRST_MS = 10000, POLL_MS = 5000, REPEAT_MS = 60000;
    /** the nav watcher's period, and how long a trip stays good: Google Maps sends one about every second */
    static final long NAV_MS = 3000, TRIP_STALE_MS = 60000;
    static final int STATUS_INACTIVE = 2;
    private static Boolean ready;
    private static Sender sender;
    private static Watcher watcher;
    private static Precondition precondition;

    private Aa() {}

    /** the energy model sensor, for a car that plugs in and gave its battery's capacity */
    public static int[] sensors(int[] s) {
        if (s == null || !ready() || !model()) return s;
        for (int x : s) if (x == SENSOR_ENERGY_MODEL) return s;
        int[] r = Arrays.copyOf(s, s.length + 1);
        r[s.length] = SENSOR_ENERGY_MODEL;
        return r;
    }

    /** the car's fuel types (its engine type); the head unit's own answer if the car didn't say */
    public static int[] fuels(int[] f) {
        int[] r = ready() ? car().fuels() : null;
        return r != null ? r : f;
    }

    /** the charge ports of a car that plugs in, for the head unit's market; the head unit's own answer otherwise */
    public static int[] connectors(int[] c) {
        int[] r = ready() ? car().connectors() : null;
        return r != null ? r : c;
    }

    private static Car car() {
        try {
            return Car.get(app());
        } catch (Exception e) {
            return new Car(Car.UNKNOWN, "", -1, "");
        }
    }

    private static boolean model() {
        Car c = car();
        return c.plugs() && c.capacityWh > 0;
    }

    /** SensorSource.init */
    public static synchronized void started(Object source) {
        startWatcher(source);
        if (!ready()) return;
        if (sender != null) sender.end();
        sender = new Sender((SensorSource) source);
        sender.start();
    }

    /** SensorSource.shutdown: returns once no send is running, as the native object goes next */
    public static synchronized void stopped(Object source) {
        if (watcher != null && watcher.source == source) {
            watcher.end();
            watcher = null;
            if (precondition != null) {
                precondition.stop("Android Auto ended");
                precondition.close();
            }
        }
        if (sender == null || sender.source != source) return;
        sender.end();
        sender = null;
    }

    private static void startWatcher(Object source) {
        if (watcher != null) {
            watcher.end();
            watcher = null;
        }
        try {
            Mod m = new Mod(app());
            if (!Mod.on("ev_routing", true) || !Mod.precondition()) return;
            Class<?> nav = null;
            try {
                nav = Class.forName("epp.Nav");
            } catch (ClassNotFoundException e) {
                m.log("Android Auto: battery preconditioning isn't available (it needs Turn-by-Turn)");
                return;
            }
            if (precondition == null) precondition = Precondition.create(m);
            watcher = new Watcher(source, nav, precondition, m);
            watcher.start();
            m.log("Android Auto: battery preconditioning is on");
        } catch (Throwable t) {
            android.util.Log.e("EPP", "[EV Routing] Android Auto: preconditioning is off", t);
        }
    }

    /** read once per process: the switch, and the patch in the library */
    static synchronized boolean ready() {
        if (ready == null) {
            boolean r = false;
            try {
                Mod m = new Mod(app());
                if (!Mod.on("ev_routing", true)) m.log("Android Auto: off (ev_routing=0)");
                else if (!patched(LIB)) m.log("Android Auto: off (the receiver library isn't patched)");
                else r = true;
            } catch (Throwable t) {
                android.util.Log.e("EPP", "[EV Routing] Android Auto: off", t);
            }
            ready = r;
        }
        return ready;
    }

    static boolean patched(String lib) throws Exception {
        InputStream in = new FileInputStream(lib);
        try {
            byte[] b = new byte[65536];
            int n, k = 0;
            while ((n = in.read(b)) > 0)
                for (int i = 0; i < n; i++) {
                    if (b[i] == MARKER[k]) k++;
                    else k = b[i] == MARKER[0] ? 1 : 0;
                    if (k == MARKER.length) return true;
                }
            return false;
        } finally {
            in.close();
        }
    }

    static Context app() throws Exception {
        return (Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
    }

    /** every NAV_MS: the phone's trip into Precondition, or a stop when guidance is over or the trip is old */
    static final class Watcher extends Thread {
        final Object source;
        private final Field meters, seconds, charger, status, at;
        private final Precondition pre;
        private final Mod mod;
        private volatile boolean ended;

        Watcher(Object source, Class<?> nav, Precondition pre, Mod mod) throws NoSuchFieldException {
            super("AndroidAutoEVPrecondition");
            this.source = source;
            this.pre = pre;
            this.mod = mod;
            meters = nav.getField("meters");
            seconds = nav.getField("seconds");
            charger = nav.getField("charger");
            status = nav.getField("status");
            at = nav.getField("at");
            setDaemon(true);
        }

        void end() {
            ended = true;
            interrupt();
        }

        @Override
        public void run() {
            try {
                while (!ended) {
                    try {
                        step();
                    } catch (Exception e) {
                        if (e instanceof InterruptedException) throw (InterruptedException) e;
                        mod.error("Android Auto: preconditioning (will retry)", e);
                    }
                    Thread.sleep(NAV_MS);
                }
            } catch (InterruptedException e) {
                // the session ended
            } catch (Throwable t) {
                android.util.Log.e("EPP", "[EV Routing] Android Auto: preconditioning stopped", t);
            }
        }

        void step() throws Exception {
            long last = at.getLong(null);
            if (status.getInt(null) == STATUS_INACTIVE) {
                pre.stop("Android Auto navigation is not guiding");
            } else if (last == 0 || SystemClock.uptimeMillis() - last > TRIP_STALE_MS) {
                pre.stop("no trip from Android Auto for " + TRIP_STALE_MS / 1000 + " s");
            } else {
                pre.update(charger.getBoolean(null), meters.getInt(null), seconds.getInt(null), "aa");
                pre.tick();
            }
        }
    }

    static final class Sender extends Thread {
        final SensorSource source;
        private boolean ended;

        Sender(SensorSource s) {
            super("AndroidAutoEV");
            source = s;
            setDaemon(true);
        }

        void end() {
            synchronized (this) { // send() holds it around the native call
                ended = true;
            }
            interrupt();
        }

        private synchronized boolean over() {
            return ended;
        }

        private synchronized boolean send(byte[] frame) {
            if (ended) return false;
            source.reportDiagnosticsData(frame);
            return true;
        }

        @Override
        public void run() {
            try {
                Context c = app();
                Mod m = new Mod(c);
                Thread.sleep(FIRST_MS);
                Car car = Car.get(c);
                m.log("Android Auto: car " + car);
                String profile = Profile.forCar(car);
                if (profile == null) {
                    m.log("Android Auto: no energy model (" + (car.plugs() ? "the car didn't give its battery's capacity" : "not an EV or plug-in hybrid") + ")");
                    return;
                }
                VehicleSource v = new VehicleSource(c, profile);
                m.log("Android Auto: consumption scale " + v.roadScale + (v.roadScale == 1 ? " (profile; learning on faster roads)" : " (learned on faster roads)"));
                byte[] last = null;
                long at = 0;
                while (!over()) {
                    try {
                        VehicleSource.Snapshot s = v.poll();
                        if (s.note != null) m.log("Android Auto: " + s.note);
                        // without a live reading nothing is sent: Maps keeps the last model (0 % is a reading)
                        if (s.values[7] == 1) {
                            byte[] f = AaModel.frame(s, v.roadWhPerM);
                            long now = System.nanoTime() / 1000000;
                            if (!Arrays.equals(f, last) || now - at >= REPEAT_MS) {
                                if (!send(f)) return;
                                last = f;
                                at = now;
                                m.log("Android Auto: energy model sent, " + f.length + " B, soc_e3=" + s.values[3] + " current_wh="
                                        + s.values[2] + " max_wh=" + s.values[1] + " auxiliary_w=" + s.auxiliaryW);
                            }
                        }
                    } catch (Exception e) {
                        if (e instanceof InterruptedException) throw (InterruptedException) e;
                        m.error("Android Auto: send (will retry)", e);
                    }
                    Thread.sleep(POLL_MS);
                }
            } catch (InterruptedException e) {
                // the session ended
            } catch (Throwable t) {
                android.util.Log.e("EPP", "[EV Routing] Android Auto: stopped", t);
            }
        }
    }
}
