package ioniq6.cpclimate;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;

import com.hkmc.micom.VehicleInfoListener;
import com.hkmc.micom.VehicleInfoManager;

/**
 * Video only while parked, decided on the head unit, whatever the phone's app does: the gear must be P and
 * the speed 0. The car's own VehicleInfoManager tells: its listener gets the gear (0 P, 5 D, 6 N, 7 R, 0xff
 * none; DiPO's LocationInfoManager reads it the same way) at once when registered and on every change, and
 * the speed (km/h) as it changes. Anything not known, or not valid, counts as not parked.
 *
 * The video engine asks parked() before it plays or shows anything and every half second while a video is
 * open, and stops it the moment the answer is no.
 */
final class ParkGuard {
    static final int PARK = 0;
    /** at or above this the speed signal is invalid (DiPO's own check) */
    static final int SPEED_INVALID = 0x1ff;

    static volatile int gear = -1, speed = -1;
    static volatile boolean watching;
    static volatile VehicleInfoManager manager;
    static VsChannel.Log out;

    private ParkGuard() {
    }

    /** registers the listener on a thread of its own (the manager answers on the looper it was made on) */
    static void start(final Context context, VsChannel.Log log) {
        out = log;
        if (context == null) {
            log("video: no context for the parked check: video stays off");
            return;
        }
        HandlerThread t = new HandlerThread("cp-climate-park");
        t.setDaemon(true);
        t.start();
        new Handler(t.getLooper()).post(new Runnable() {
            @Override
            public void run() {
                try {
                    VehicleInfoManager m = new VehicleInfoManager(context);
                    m.addListener(new Listener());
                    manager = m;
                    watching = true;
                    log("video: parked check on (gear and speed from the car)");
                } catch (Throwable e) {
                    log("video: parked check unavailable (" + e + "): video stays off");
                }
            }
        });
    }

    static final class Listener extends VehicleInfoListener {
        @Override
        public void onGearStatus(int g) {
            int was = gear;
            gear = g;
            if (was != g) log("video: gear " + gearName(g));
        }

        @Override
        public void onVehicleSpeedChanged(int s) {
            int was = speed;
            speed = s;
            if ((was == 0) != (s == 0)) log("video: speed " + (s == 0 ? "0" : s < 0 || s >= SPEED_INVALID ? "not valid" : "above 0"));
        }
    }

    /** true only with the gear in P and the speed 0, both known */
    static boolean parked() {
        if (!watching) return false;
        int s = speed;
        if (s < 0) s = readSpeed();
        return gear == PARK && s == 0;
    }

    /** the speed asked of the car (when no change has come in yet), or -1 */
    static int readSpeed() {
        VehicleInfoManager m = manager;
        if (m == null) return -1;
        try {
            int s = m.getVehicleSpeed();
            if (s >= 0) speed = s;
            return s;
        } catch (Throwable t) {
            return -1;
        }
    }

    /** why video isn't allowed now, for the log */
    static String why() {
        if (!watching) return "the parked check isn't running";
        int s = speed;
        return "gear " + gearName(gear) + ", speed " + (s < 0 ? "unknown" : s >= SPEED_INVALID ? "not valid" : s == 0 ? "0" : "above 0");
    }

    static String gearName(int g) {
        switch (g) {
            case 0:
                return "P";
            case 5:
                return "D";
            case 6:
                return "N";
            case 7:
                return "R";
            case 0xff:
                return "none";
            case -1:
                return "unknown";
            default:
                return String.valueOf(g);
        }
    }

    static void log(String m) {
        VsChannel.Log o = out;
        if (o != null) o.log(m);
    }
}
