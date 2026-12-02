package epp.ultra;

import android.content.Context;

import ioniq6.cpclimate.CpClimate;

/**
 * CarPlay Ultra's entry points in DiPO, called directly by the patched CarPlayService methods (NEMESIS.data). The
 * switch carplay_ultra is read once, in onCreate; off, the other entry points return at once.
 */
public final class Ultra {
    static final String VERSION = "1.2.2";
    private static boolean booted;
    private static volatile Mod mod;

    private Ultra() {}

    /** CarPlayService.onCreate, first */
    public static synchronized void boot(Context c) {
        if (booted || c == null) return;
        booted = true;
        Mod m = new Mod(c);
        if (!Mod.on("carplay_ultra", false)) {
            m.state("off " + System.currentTimeMillis());
            m.log("off (carplay_ultra=0)");
            return;
        }
        m.state("starting " + System.currentTimeMillis());
        try {
            new CpClimate().appLoaded(m, m);
            mod = m;
            m.state("loaded " + VERSION + " " + System.currentTimeMillis());
            m.log(VERSION + " loaded");
        } catch (Throwable t) {
            m.state("failed " + String.valueOf(t).replace('\n', ' '));
            m.error("not loaded", t);
        }
    }

    /** CarPlayService.onSessionStarted, before it returns */
    public static void sessionStarted(Object service) {
        Mod m = mod;
        if (m == null) return;
        try {
            CpClimate.sessionStarted(service, m.classLoader);
        } catch (Throwable t) {
            m.error("session started", t);
        }
    }

    /** CarPlayService.onSessionFinalized, before it returns */
    public static void sessionFinalized() {
        Mod m = mod;
        if (m == null) return;
        try {
            CpClimate.sessionFinalized();
        } catch (Throwable t) {
            m.error("session finalized", t);
        }
    }
}
