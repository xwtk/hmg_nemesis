package com.nemesis.manager;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

/** Removes the launcher stubs that test builds of 1.17.3 installed and the release does not: com.mobis.market,
 *  marked MARK, and one PREFIX + hex(id) app per package. */
final class Stubs {
    static final String MARKET = "com.mobis.market";
    static final String PREFIX = "com.nemesis.tile.x";
    private static final String MARK = "nemesis-stub";
    private static final String LAUNCHER = "com.android.launcher3";

    private Stubs() {
    }

    /**
     * Uninstalls the stubs an earlier build left, if any: nothing in Settings can remove them any more.
     * A com.mobis.market that is not ours stays. Cheap when there are none. Off the UI thread.
     */
    static synchronized void removeAll(Context c) {
        try {
            PackageManager pm = c.getPackageManager();
            StringBuilder sh = new StringBuilder();
            for (PackageInfo pi : pm.getInstalledPackages(0))
                if (pi.packageName.startsWith(PREFIX)) sh.append("pm uninstall ").append(pi.packageName).append('\n');
            boolean market = false;
            try {
                market = MARK.equals(pm.getPackageInfo(MARKET, 0).versionName);
            } catch (PackageManager.NameNotFoundException ignored) {
            }
            if (market) {
                sh.append("pm uninstall ").append(MARKET).append('\n');
                // The launcher checks for the market app when it starts.
                sh.append("am force-stop ").append(LAUNCHER).append('\n');
            }
            if (sh.length() == 0) return;
            String out = Cli.run("root", "-c", sh.toString());
            CrashLog.note("launcher.log", "removed launcher stubs: " + out.trim());
        } catch (Throwable t) {
            CrashLog.note("launcher.log", "remove: " + t);
        }
    }
}
