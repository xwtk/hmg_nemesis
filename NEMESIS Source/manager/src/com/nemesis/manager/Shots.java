package com.nemesis.manager;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.LruCache;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** A package's screenshots from the Store: small in a row of its page, large in ShotActivity. They are only ever in
 *  memory, downloads too: nothing of them is written to the unit's storage, and they go when the page does. */
final class Shots {
    private static final LruCache<String, Bitmap> SMALL = cache(ShotRule.SMALL_BYTES), LARGE = cache(ShotRule.LARGE_BYTES);
    /** Two at a time, the one asked for last first: that is what shows now. */
    private static final ThreadPoolExecutor POOL = new ThreadPoolExecutor(2, 2, 10, TimeUnit.SECONDS,
            new LinkedBlockingDeque<Runnable>() {
        @Override
        public boolean offer(Runnable r) {
            return offerFirst(r);
        }
    });
    /** On their way, by address, and whether it is a large one. One that is no longer here is not kept when it comes. */
    private static final Map<String, Boolean> PENDING = new HashMap<String, Boolean>();
    private static final Set<String> FAILED = new HashSet<String>();
    /** The page they are for, and its package. */
    private static Object page;
    private static String id;

    static {
        POOL.allowCoreThreadTimeOut(true);
    }

    private Shots() {
    }

    private static LruCache<String, Bitmap> cache(int bytes) {
        return new LruCache<String, Bitmap>(bytes) {
            @Override
            protected int sizeOf(String url, Bitmap b) {
                return b.getByteCount();
            }
        };
    }

    /** The page of a package opens. Android can make it anew, for day or night say: then they are still here. */
    static synchronized void open(Object by, String of) {
        if (!of.equals(id)) clear();
        page = by;
        id = of;
    }

    /** It closed, for good unless anew. Another one may have opened before Android says so. */
    static synchronized void close(Object by, boolean anew) {
        if (by != page) return;
        page = null;
        if (anew) return;
        id = null;
        clear();
    }

    private static void clear() {
        POOL.getQueue().clear();
        PENDING.clear();
        FAILED.clear();
        SMALL.evictAll();
        LARGE.evictAll();
    }

    /** No longer on the whole screen. */
    static synchronized void small() {
        PENDING.values().removeAll(Collections.singleton(true));
        LARGE.evictAll();
    }

    /** Those that failed may be asked for again. */
    static synchronized void again() {
        FAILED.clear();
    }

    /** The picture at url, or null while it is not there: StoreIcons.changed says when to ask again. */
    static Bitmap get(Context c, String url, boolean large) {
        Bitmap b = (large ? LARGE : SMALL).get(url);
        if (b == null) want(c.getApplicationContext(), url, large);
        return b;
    }

    /** Whether the large one is there. It is not asked for. */
    static boolean ready(String url) {
        return LARGE.get(url) != null;
    }

    static synchronized boolean failed(String url) {
        return FAILED.contains(url);
    }

    private static synchronized void want(final Context app, final String url, final boolean large) {
        if (id == null || FAILED.contains(url) || PENDING.containsKey(url)) return;
        PENDING.put(url, large);
        POOL.execute(new Runnable() {
            public void run() {
                if (!waits(url)) return;
                Bitmap b = null;
                try {
                    b = read(Portal.picture(app, url), large);
                } catch (Throwable t) {
                    CrashLog.note("update.log", "screenshot " + url + ": " + t);
                }
                synchronized (Shots.class) {
                    if (PENDING.remove(url) == null) return;
                    if (b == null) FAILED.add(url);
                    else (large ? LARGE : SMALL).put(url, b);
                }
                Runnable r = StoreIcons.changed;
                if (r != null) r.run();
            }
        });
    }

    private static synchronized boolean waits(String url) {
        return PENDING.containsKey(url);
    }

    private static Bitmap read(byte[] file, boolean large) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(file, 0, file.length, o);
        o.inSampleSize = ShotRule.divide(o.outWidth, o.outHeight, large);
        o.inJustDecodeBounds = false;
        o.inPreferredConfig = Bitmap.Config.RGB_565; // half the memory
        o.inDither = true;
        Bitmap b = BitmapFactory.decodeByteArray(file, 0, file.length, o);
        if (b == null) throw new IOException("not a picture");
        if (b.getConfig() == Bitmap.Config.RGB_565) return b;
        // One with transparency, as Android's own screenshots are, is read whole all the same: too large for the caches
        Bitmap half = Bitmap.createBitmap(b.getWidth(), b.getHeight(), Bitmap.Config.RGB_565);
        new Canvas(half).drawBitmap(b, 0, 0, new Paint(Paint.DITHER_FLAG));
        b.recycle();
        return half;
    }
}
