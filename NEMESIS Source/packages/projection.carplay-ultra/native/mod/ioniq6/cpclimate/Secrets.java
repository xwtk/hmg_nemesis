package ioniq6.cpclimate;

import java.io.File;

/**
 * The session's secrets that the native hooks leave in DiPO's private folder for the Java side: the stream keys
 * from the SETUP (cpc-vs-N.key) and the phone's proxy parameters (cpc-video-proxy.bplist: its key and password)
 * with the video parameters. All are written 0600 (DiPO only). The video engine reads the proxy's once and deletes
 * it; the rest go when the session ends and at each start of DiPO, so nothing outlives its session on disk.
 */
final class Secrets {
    static final String[] FILES = { "cpc-vs-0.key", "cpc-vs-1.key", "cpc-vs-2.key", "cpc-vs-3.key",
            "cpc-video-proxy.bplist", "cpc-video-params.bplist" };
    /** at a session's end, files younger than this are the next session's (its SETUP can come first) and stay */
    static final long KEEP_NEWER_MS = 10000;

    private Secrets() {
    }

    /** deletes the files older than keepNewerMs (0: all of them); logs how many went */
    static void clear(File dir, long keepNewerMs, VsChannel.Log out) {
        long now = System.currentTimeMillis();
        int gone = 0, kept = 0;
        for (String name : FILES) {
            File f = new File(dir, name);
            if (!f.exists()) continue;
            if (keepNewerMs > 0 && now - f.lastModified() < keepNewerMs) {
                kept++;
                continue;
            }
            if (f.delete()) gone++;
        }
        if (out != null && (gone > 0 || kept > 0)) {
            out.log("session keys: " + gone + " file(s) deleted" + (kept > 0 ? ", " + kept + " of the new session kept" : ""));
        }
    }
}
