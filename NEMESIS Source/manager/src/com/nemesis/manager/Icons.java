package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/** Package favicons (metadata 1.2). One that does not fill its square stands on a plate, as the head unit's
 *  own home icons do; no favicon, or one that will not decode, is a generic sign on that plate. */
final class Icons {
    /** Enough for a package's page (108dp); a list draws the same bitmap smaller. */
    private static final int EDGE = 162;
    // By path while the file keeps its time and size: an update writes its favicon anew, so its new one shows.
    private static final Map<String, Bitmap> BY_PATH = new HashMap<String, Bitmap>();
    private static final Map<String, String> STAMP = new HashMap<String, String>();
    private static final Map<String, String> BY_ID = new HashMap<String, String>();

    private Icons() {
    }

    /** "app:" and a package name, in place of a favicon path: that app's own icon. */
    static final String APP = "app:";
    /** "res:" and a drawable's number: one of the Manager's own. */
    static final String RES = "res:";
    /** "url:" and an address: the catalog's icon, fetched when a row first needs it. */
    static final String URL = "url:";

    static void set(ImageView v, String path) {
        Context c = v.getContext();
        Drawable d = null;
        Bitmap b = null;
        boolean plate = true;
        if (path != null && path.startsWith(URL)) {
            String url = path.substring(URL.length());
            File f = StoreIcons.file(c, url);
            path = f.getPath();
            if (!f.isFile()) {
                StoreIcons.want(c.getApplicationContext(), url);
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
            b = ((BitmapDrawable) c.getResources().getDrawable(Integer.parseInt(path.substring(RES.length())))).getBitmap();
            plate = false;
            // Made for the old home screen: without their wide margin they are as big as the other icons.
            int in = b.getWidth() / 10;
            d = new BitmapDrawable(c.getResources(), Bitmap.createBitmap(b, in, in, b.getWidth() - 2 * in, b.getHeight() - 2 * in));
        } else if (path != null && path.length() > 0) {
            b = get(path);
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

    /** The app's icon, or its first screen's; null when it brought none, where Android would answer with its own. */
    private static Drawable ofApp(PackageManager pm, String pkg) throws PackageManager.NameNotFoundException {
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

    private static synchronized Bitmap get(String path) {
        File f = new File(path);
        String stamp = f.lastModified() + "/" + f.length();
        if (stamp.equals(STAMP.get(path))) return BY_PATH.get(path);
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
        } catch (Throwable t) {
            b = null;
        }
        BY_PATH.put(path, b);
        STAMP.put(path, stamp);
        return b;
    }
}
