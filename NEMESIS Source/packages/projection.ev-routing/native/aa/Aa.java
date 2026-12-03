package epp.ev;

import android.content.Context;

import com.google.android.projection.protocol.SensorSource;

import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Arrays;

import org.egmp.carplay.ev.app.VehicleSource;

/**
 * EV Routing's entry points in HKMC_GPM (Android Auto), called first in SensorSource.init and shutdown. The same
 * VehicleSource, profile and learning as CarPlay's; the message differs (AaModel), and the scale is the faster roads' one. The head unit says it is
 * electric, offers the energy model sensor and sends the model while the phone is connected. All of it needs
 * bin/livepatch's kind aa in libautoreceiver_infobank: without its marker nothing is announced.
 */
public final class Aa {
    static final int SENSOR_ENERGY_MODEL = 23, FUEL_ELECTRIC = 10, CONNECTOR_J1772 = 1, CONNECTOR_CCS1 = 4;
    static final String LIB = "/system/lib/libautoreceiver_infobank.so";
    /** what livepatch leaves in the library (livepatch_addons.c AA_MARKER) */
    static final byte[] MARKER = {'e', 'p', 'p', 'a', 'a', 'e', 'v', '1'};
    static final long FIRST_MS = 10000, POLL_MS = 5000, REPEAT_MS = 60000;
    private static Boolean ready;
    private static Sender sender;

    private Aa() {}

    public static int[] sensors(int[] s) {
        if (s == null || !ready()) return s;
        for (int x : s) if (x == SENSOR_ENERGY_MODEL) return s;
        int[] r = Arrays.copyOf(s, s.length + 1);
        r[s.length] = SENSOR_ENERGY_MODEL;
        return r;
    }

    public static int[] fuels(int[] f) {
        return ready() ? new int[]{FUEL_ELECTRIC} : f;
    }

    public static int[] connectors(int[] c) {
        return ready() ? new int[]{CONNECTOR_J1772, CONNECTOR_CCS1} : c;
    }

    /** SensorSource.init */
    public static synchronized void started(Object source) {
        if (!ready()) return;
        if (sender != null) sender.end();
        sender = new Sender((SensorSource) source);
        sender.start();
    }

    /** SensorSource.shutdown: returns once no send is running, as the native object goes next */
    public static synchronized void stopped(Object source) {
        if (sender == null || sender.source != source) return;
        sender.end();
        sender = null;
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
                VehicleSource v = new VehicleSource(c, Profile.JSON);
                m.log("Android Auto: consumption scale " + v.roadScale + (v.roadScale == 1 ? " (profile; learning on faster roads)" : " (learned on faster roads)"));
                byte[] last = null;
                long at = 0;
                while (!over()) {
                    try {
                        VehicleSource.Snapshot s = v.poll();
                        if (s.note != null) m.log("Android Auto: " + s.note);
                        // without a live reading nothing is sent: Maps keeps the last model
                        if (s.values[7] == 1 && s.values[2] > 0) {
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
