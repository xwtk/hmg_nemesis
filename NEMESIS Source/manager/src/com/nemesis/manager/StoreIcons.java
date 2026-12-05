package com.nemesis.manager;

import android.content.Context;

import java.io.File;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The catalog's package icons, kept in the cache folder and downloaded a few at a time.
 *  The URL names the package version, so a new version is a new file. */
final class StoreIcons {
    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    private static final Set<String> PENDING = new HashSet<String>();
    private static final Set<String> FAILED = new HashSet<String>();
    /** Run on a download thread after each icon, for whichever screen is showing them now. */
    static volatile Runnable changed;

    private StoreIcons() {
    }

    static File file(Context c, String url) {
        try {
            return new File(new File(c.getCacheDir(), "store-icons"),
                    Portal.hex(MessageDigest.getInstance("SHA-1").digest(url.getBytes("UTF-8"))));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    static synchronized int pending() {
        return PENDING.size();
    }

    /** A failed icon is not asked for again until this. */
    static synchronized void retry() {
        FAILED.clear();
    }

    static synchronized void want(final Context app, final String url) {
        if (FAILED.contains(url) || !PENDING.add(url)) return;
        POOL.execute(new Runnable() {
            public void run() {
                boolean ok = false;
                try {
                    Portal.icon(app, url, file(app, url));
                    ok = true;
                } catch (Throwable t) {
                    CrashLog.note("update.log", "icon " + url + ": " + t);
                }
                synchronized (StoreIcons.class) {
                    PENDING.remove(url);
                    if (!ok) FAILED.add(url);
                }
                Runnable r = changed;
                if (r != null) r.run();
            }
        });
    }
}
