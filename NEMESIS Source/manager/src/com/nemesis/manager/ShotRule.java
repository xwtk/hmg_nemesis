package com.nemesis.manager;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** When a package's page has screenshots, and how much of one is read. No Android. */
final class ShotRule {
    /** Of one file. What xwtk.Portal makes of a screenshot is less. */
    static final int MAX_BYTES = 2 * 1024 * 1024;
    /** Of one package, as in xwtk.Portal. */
    static final int MOST = 5;
    /** For all the small ones of a page together. One that did not fit would be downloaded again each time it is drawn. */
    static final int SMALL_BYTES = 4 << 20;
    /** For three large ones: the one on the screen and those beside it. */
    static final int LARGE_BYTES = 8 << 20;

    private ShotRule() {
    }

    /** Only where the package would be downloaded from: on a page opened in the Store. Not from My Packages, Services or
     *  Storage, nor for a package on a USB drive, also when the Store has that package. */
    static boolean shown(boolean store, boolean usb) {
        return store && !usb;
    }

    /** What to divide a picture's sides by, so it is not larger than the 10.25-inch screen, or a small one than half of it:
     *  without one of its own that is the large one. */
    static int divide(int width, int height, boolean large) {
        int by = 1, most = large ? 1 : 2;
        while (width / by > 1920 / most || height / by > 720 / most) by *= 2;
        return by;
    }

    /** The one to load before its turn: after `at` the way they go (1, or -1 for back), at an end the other one beside it.
     *  -1 when there is only this one. */
    static int ahead(int at, int way, int count) {
        int i = at + way;
        if (i < 0 || i >= count) i = at - way;
        return i < 0 || i >= count ? -1 : i;
    }

    static byte[] read(InputStream in, int max) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            if (out.size() + n > max) throw new IOException("picture too large");
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }
}
