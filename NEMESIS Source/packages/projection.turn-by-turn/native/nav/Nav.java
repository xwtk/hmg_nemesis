package epp;

import android.os.SystemClock;

/**
 * Google Maps' trip as GPM's GalConnectionSession$4 hears it (Android Auto), for projection.ev-routing's epp.ev.Aa to read by
 * reflection. A plain holder: onNextTurnDistance calls trip() for each trip distance (units bit 0x100: meters and seconds to the
 * next stop), onStatus calls status(). projection.carplay-aa's receiver patch sets units bit 0x10000 while that stop is a DC
 * fast charger (above 50 kW).
 */
public final class Nav {
    public static final int CHARGER_BIT = 0x10000;

    /** last trip distance to the next stop, -1 before the first */
    public static volatile int meters = -1;
    public static volatile int seconds = -1;
    public static volatile int units;
    public static volatile boolean charger;
    /** last navigation status: 1 active, 2 inactive, 3 rerouting, 0 before the first */
    public static volatile int status;
    /** SystemClock.uptimeMillis() of the last trip(), 0 before the first */
    public static volatile long at;

    private Nav() {}

    public static void trip(int m, int s, int u) {
        meters = m;
        seconds = s;
        units = u;
        charger = (u & CHARGER_BIT) != 0;
        at = SystemClock.uptimeMillis();
    }

    public static void status(int s) {
        status = s;
    }
}
