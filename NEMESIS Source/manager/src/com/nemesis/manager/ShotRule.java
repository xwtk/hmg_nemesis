package com.nemesis.manager;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** When a package's page has screenshots, and how much of one is read. No Android. */
final class ShotRule {
    /** Of one file. What xwtk.Portal makes of a screenshot is less. */
    static final int MAX_BYTES = 2 * 1024 * 1024;

    private ShotRule() {
    }

    /** Only where the package would be downloaded from: on a page opened in the Store. Not from My Packages, Services or
     *  Storage, nor for a package on a USB drive, also when the Store has that package. */
    static boolean shown(boolean store, boolean usb) {
        return store && !usb;
    }

    /** What to divide a picture's sides by, so it is not larger than the 10.25-inch screen. */
    static int divide(int width, int height) {
        int by = 1;
        while (width / by > 1920 || height / by > 720) by *= 2;
        return by;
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
