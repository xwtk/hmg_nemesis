package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.PorterDuff;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Package favicons (metadata 1.2). One that does not fill its square stands on a plate, as the head unit's
 *  own home icons do; no favicon, or one that will not decode, is a generic sign on that plate. */
final class Icons {
    /** Enough for a package's page (108dp); a list draws the same bitmap smaller. */
    private static final int EDGE = 162;
    /** Kept in memory: about 80 pictures, a Store's worth. */
    private static final int CACHE_BYTES = 8 << 20;
    /** Installed packages. An update moves one's folder to .<id>.old until the new version is all in. */
    private static final String APPS = "/data/nemesis/apps/";

    /** A decoded file, good while the file keeps its time and size: an update writes its favicon anew. */
    private static final class Pic {
        final String stamp;
        /** null: it does not decode. */
        final Bitmap bitmap;

        Pic(String stamp, Bitmap bitmap) {
            this.stamp = stamp;
            this.bitmap = bitmap;
        }
    }

    private static final LruCache<String, Pic> BY_PATH = new LruCache<String, Pic>(CACHE_BYTES) {
        @Override
        protected int sizeOf(String path, Pic p) {
            return p.bitmap == null ? 1 : p.bitmap.getByteCount();
        }
    };
    private static final Map<String, String> BY_ID = new HashMap<String, String>();
    /** Android apps' icons as they were last, as many as the drawer holds. */
    private static final LruCache<String, Drawable.ConstantState> OF_APP =
            new LruCache<String, Drawable.ConstantState>(DrawerConfig.MAX);

    /** The views whose picture is on its way, and what it is. For the main thread. */
    private static final Map<ImageView, String> WAITING = new WeakHashMap<ImageView, String>();

    private Icons() {
    }

    /** Pictures have come in: each goes where it is missing. */
    static void came() {
        for (Map.Entry<ImageView, String> e : new HashMap<ImageView, String>(WAITING).entrySet()) set(e.getKey(), e.getValue());
    }

    /** "app:" and a package name, in place of a favicon path: that app's own icon. */
    static final String APP = "app:";
    /** "res:" and a drawable's number: one of the Manager's own. */
    static final String RES = "res:";
    /** "url:" and an address: the catalog's icon, fetched when a row first needs it. */
    static final String URL = "url:";

    static void set(ImageView v, String path) {
        Context c = v.getContext();
        WAITING.remove(v);
        Drawable d = null;
        Bitmap b = null;
        boolean plate = true;
        if (path != null && path.startsWith(URL)) {
            String url = path.substring(URL.length());
            File f = StoreIcons.file(c, url);
            path = f.getPath();
            if (!f.isFile()) {
                StoreIcons.want(c.getApplicationContext(), url);
                WAITING.put(v, URL + url);
                path = "";
            }
        }
        if (path != null && path.startsWith(APP)) {
            try {
                d = ofApp(c.getPackageManager(), path.substring(APP.length()));
                if (d instanceof BitmapDrawable) b = ((BitmapDrawable) d).getBitmap();
            } catch (Throwable ignored) {
            }
        } else if (path != null && path.startsWith(RES)) {
            d = c.getResources().getDrawable(Integer.parseInt(path.substring(RES.length())));
            plate = false;
        } else if (path != null && path.length() > 0) {
            b = read(path);
            if (b != null) {
                d = new BitmapDrawable(c.getResources(), b);
                d.setFilterBitmap(true);
            }
        }
        int size = v.getLayoutParams().width, pad = 0;
        if (d == null) {
            pad = size * 24 / 100;
            // At the size it is shown: scaled up it would be soft.
            int dp = Math.round((size - 2 * pad) / c.getResources().getDisplayMetrics().density);
            d = new Glyph(c, Glyph.APP, dp, c.getResources().getColor(R.color.sub), 1.8f);
        } else if (b != null && fills(b)) {
            plate = false;
        } else if (plate) {
            pad = size * 3 / 100;
        }
        v.setBackgroundDrawable(plate ? Look.plate(c) : null);
        v.setPadding(pad, pad, pad, pad);
        v.setImageDrawable(d);
    }

    /** A see-through colour over the icon, in its own shape. Until the next set(). */
    static void cover(ImageView v, int color) {
        for (Drawable d : new Drawable[] {v.getBackground(), v.getDrawable()})
            if (d != null) d.mutate().setColorFilter(color, PorterDuff.Mode.SRC_ATOP);
    }

    /** An Android app's icon; while an update has the app away, as it was last. */
    private static Drawable ofApp(PackageManager pm, String pkg) {
        try {
            Drawable d = iconOf(pm, pkg);
            if (d != null && d.getConstantState() != null) OF_APP.put(pkg, d.getConstantState());
            return d;
        } catch (PackageManager.NameNotFoundException away) {
            Drawable.ConstantState s = OF_APP.get(pkg);
            return s == null ? null : s.newDrawable();
        }
    }

    /** The app's icon, or its first screen's; null when it brought none, where Android would answer with its own. */
    private static Drawable iconOf(PackageManager pm, String pkg) throws PackageManager.NameNotFoundException {
        ApplicationInfo a = pm.getApplicationInfo(pkg, 0);
        int icon = a.icon;
        if (icon == 0) {
            Intent first = pm.getLaunchIntentForPackage(pkg);
            if (first != null) icon = pm.getActivityInfo(first.getComponent(), 0).icon;
        }
        return icon == 0 ? null : pm.getDrawable(pkg, icon, a);
    }

    /** Opaque near the middle of each side: the picture has a background of its own. */
    private static boolean fills(Bitmap b) {
        int w = b.getWidth(), h = b.getHeight(), x = w * 6 / 100, y = h * 6 / 100;
        return solid(b, x, h / 2) && solid(b, w - 1 - x, h / 2) && solid(b, w / 2, y) && solid(b, w / 2, h - 1 - y);
    }

    private static boolean solid(Bitmap b, int x, int y) {
        return b.getPixel(x, y) >>> 24 > 200;
    }

    /** Queue jobs only know the id: the favicon last seen for it. */
    static synchronized void remember(String id, String path) {
        if (id != null && id.length() > 0 && path != null && path.length() > 0) BY_ID.put(id, path);
    }

    static synchronized String forId(String id) {
        String p = BY_ID.get(id);
        return p == null ? "" : p;
    }

    /** Reads the pictures a list is about to show, those that are on the unit. Off the main thread. */
    static void warm(Context c, List<StoreList.Entry> rows) {
        for (StoreList.Entry e : rows) {
            String path = e.favicon.length() > 0 ? e.favicon : e.iconUrl.length() > 0 ? StoreIcons.file(c, e.iconUrl).getPath() : "";
            if (path.length() > 0 && new File(path).isFile()) read(path);
        }
    }

    /** The picture in a file, or null; from any thread, so a list's are read before it shows them. */
    static Bitmap read(String path) {
        File f = new File(path);
        if (!f.exists()) {
            String m = moved(path);
            if (m != null && new File(m).exists()) f = new File(path = m);
        }
        String stamp = f.lastModified() + "/" + f.length();
        Pic had = BY_PATH.get(path);
        if (had != null && had.stamp.equals(stamp)) return had.bitmap;
        Bitmap b = null;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, o);
            int s = 1;
            while (o.outWidth / (s * 2) >= EDGE && o.outHeight / (s * 2) >= EDGE) s *= 2;
            o.inJustDecodeBounds = false;
            o.inSampleSize = s;
            b = BitmapFactory.decodeFile(path, o);
            if (b != null && b.getWidth() > EDGE && b.getHeight() > EDGE) {
                int w = b.getWidth(), h = b.getHeight(), min = Math.min(w, h);
                b = Bitmap.createScaledBitmap(b, w * EDGE / min, h * EDGE / min, true);
            }
        } catch (Throwable t) {
            b = null;
        }
        BY_PATH.put(path, new Pic(stamp, b));
        return b;
    }

    /** Where a package's picture is while an update moves it: in the version kept aside until the new one is in,
     *  then in the new one. null when it is not in a package's folder. */
    private static String moved(String path) {
        int slash = path.startsWith(APPS) ? path.indexOf('/', APPS.length()) : -1;
        if (slash < 0) return null;
        String dir = path.substring(APPS.length(), slash), rest = path.substring(slash);
        if (dir.startsWith(".") && dir.endsWith(".old")) return APPS + dir.substring(1, dir.length() - 4) + rest;
        String kept = APPS + "." + dir + ".old";
        return new File(kept).isDirectory() ? kept + rest : null;
    }
}
