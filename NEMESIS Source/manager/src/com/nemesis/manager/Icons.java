package com.nemesis.manager;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/** Package favicons (metadata 1.2). No favicon, or one that will not decode, shows the
 *  generic app icon. */
final class Icons {
    private static final int EDGE = 96;
    // By path while the file keeps its time and size: an update writes its favicon anew, so its new one shows.
    private static final Map<String, Bitmap> BY_PATH = new HashMap<String, Bitmap>();
    private static final Map<String, String> STAMP = new HashMap<String, String>();
    private static final Map<String, String> BY_ID = new HashMap<String, String>();

    private Icons() {
    }

    /** "app:" and a package name, in place of a favicon path: that app's own icon, as on the home grid. */
    static final String APP = "app:";

    static void set(ImageView v, String path) {
        if (path != null && path.startsWith(APP)) {
            try {
                v.setImageDrawable(v.getContext().getPackageManager().getApplicationIcon(path.substring(APP.length())));
            } catch (Throwable t) {
                v.setImageResource(R.drawable.ic_app_default);
            }
            return;
        }
        Bitmap b = path == null || path.length() == 0 ? null : get(path);
        if (b != null) v.setImageBitmap(b);
        else v.setImageResource(R.drawable.ic_app_default);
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
