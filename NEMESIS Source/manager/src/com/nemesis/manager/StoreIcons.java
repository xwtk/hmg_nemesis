package com.nemesis.manager;

import android.content.Context;

import java.io.File;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** The catalog's package icons, kept in the cache folder and downloaded a few at a time, the one asked for last
 *  first: that is what the list shows now. The URL names the package version, so a new version is a new file. */
final class StoreIcons {
    private static final ExecutorService POOL = new ThreadPoolExecutor(3, 3, 0, TimeUnit.SECONDS,
            new LinkedBlockingDeque<Runnable>() {
        @Override
        public boolean offer(Runnable r) {
            return offerFirst(r);
        }
    });
    private static final Set<String> PENDING = new HashSet<String>();
    private static final Set<String> FAILED = new HashSet<String>();
    /** Run on a download thread after each icon, for whichever screen is showing them now. */
    static volatile Runnable changed;

    private StoreIcons() {
    }

    private static File dir(Context c) {
        return new File(c.getCacheDir(), "store-icons");
    }

    static File file(Context c, String url) {
        try {
            return new File(dir(c), Portal.hex(MessageDigest.getInstance("SHA-1").digest(url.getBytes("UTF-8"))));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    static synchronized int pending() {
        return PENDING.size();
    }

    /** A new catalog: icons that failed may be asked for again, and the files of those no longer in it go. */
    static void fresh(Context c, List<StoreList.Entry> rows) {
        synchronized (StoreIcons.class) {
            FAILED.clear();
            if (!PENDING.isEmpty()) return;
        }
        Set<String> keep = new HashSet<String>();
        for (StoreList.Entry e : rows) keep.add(file(c, e.iconUrl).getName());
        File[] have = dir(c).listFiles();
        if (have != null) for (File f : have) if (!keep.contains(f.getName())) f.delete();
    }

    /** Those that failed may be asked for again. */
    static synchronized void again() {
        FAILED.clear();
    }

    static synchronized void want(final Context app, final String url) {
        if (FAILED.contains(url) || !PENDING.add(url)) return;
        POOL.execute(new Runnable() {
            public void run() {
                boolean ok = false;
                try {
                    File f = file(app, url);
                    Portal.icon(app, url, f);
                    Icons.read(f.getPath());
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
