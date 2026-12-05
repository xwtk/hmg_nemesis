package android.os;

/** The uptime clock on a PC, for AaWatchTest only: never packaged. */
public final class SystemClock {
    public static long uptimeMillis() {
        return System.nanoTime() / 1000000L;
    }

    public static long elapsedRealtime() {
        return uptimeMillis();
    }
}
