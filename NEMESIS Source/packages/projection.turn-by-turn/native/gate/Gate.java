package epp;

import java.io.BufferedReader;
import java.io.FileReader;

/**
 * Turn-by-Turn Navigation Projection's switch, in each app it patches (DiPO, GPM, Navi). Read once, the first
 * time the app's process asks: a change takes effect at the next head unit start (the EPP app says so).
 * /data/nemesis/epp/settings holds key=0|1 lines; a missing file or key means on.
 */
public final class Gate {
    private static final boolean TBT = read("tbt");

    private Gate() {}

    public static boolean tbt() {
        return TBT;
    }

    private static boolean read(String key) {
        BufferedReader r = null;
        try {
            r = new BufferedReader(new FileReader("/data/nemesis/epp/settings"));
            for (String l; (l = r.readLine()) != null;)
                if (l.startsWith(key + "="))
                    return !l.substring(key.length() + 1).trim().equals("0");
        } catch (Exception e) {
            // no file yet, or unreadable: the default
        } finally {
            if (r != null)
                try {
                    r.close();
                } catch (Exception e) {
                }
        }
        return true;
    }
}
