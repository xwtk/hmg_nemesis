package com.nemesis.manager;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Makes a launcher stub from the template (../stubs/market): same app with another package name,
 * label and icon, v1-signed with the stub key. Plain Java so tests/stub_apk_check.sh runs it on the PC.
 */
final class StubApk {
    static final String TEMPLATE_PKG = "com.mobis.market";
    static final String TEMPLATE_LABEL = "NEMESIS Manager";
    static final String ICON = "res/drawable/ic_launcher.png";

    private StubApk() {
    }

    /** png null keeps the template's icon. */
    static void make(InputStream template, byte[] pkcs8Key, String pkg, String label, byte[] png,
                     OutputStream out) throws Exception {
        LinkedHashMap<String, byte[]> files = new LinkedHashMap<String, byte[]>();
        byte[] block = null;
        ZipInputStream zin = new ZipInputStream(template);
        for (ZipEntry e; (e = zin.getNextEntry()) != null; ) {
            byte[] b = readAll(zin);
            if (e.getName().startsWith("META-INF/")) {
                if (e.getName().endsWith(".RSA")) block = b;
            } else if (!e.isDirectory()) {
                files.put(e.getName(), b);
            }
        }
        zin.close();
        if (block == null || !files.containsKey("AndroidManifest.xml")) throw new Exception("bad stub template");
        Map<String, String> swap = new LinkedHashMap<String, String>();
        swap.put(TEMPLATE_PKG, pkg);
        swap.put(TEMPLATE_LABEL, label);
        files.put("AndroidManifest.xml", renameStrings(files.get("AndroidManifest.xml"), swap));
        if (png != null) files.put(ICON, png);

        // v1 signature: MANIFEST.MF digests each file, CERT.SF digests MF and each MF section.
        StringBuilder mf = new StringBuilder("Manifest-Version: 1.0\r\nCreated-By: NEMESIS\r\n\r\n");
        StringBuilder sfSections = new StringBuilder();
        for (Map.Entry<String, byte[]> f : files.entrySet()) {
            String sec = "Name: " + f.getKey() + "\r\nSHA1-Digest: " + sha1(f.getValue()) + "\r\n\r\n";
            mf.append(sec);
            sfSections.append("Name: ").append(f.getKey()).append("\r\nSHA1-Digest: ")
                    .append(sha1(sec.getBytes("UTF-8"))).append("\r\n\r\n");
        }
        byte[] mfBytes = mf.toString().getBytes("UTF-8");
        byte[] sf = ("Signature-Version: 1.0\r\nSHA1-Digest-Manifest: " + sha1(mfBytes)
                + "\r\nCreated-By: NEMESIS\r\n\r\n" + sfSections).getBytes("UTF-8");
        resign(block, sf, pkcs8Key);

        ZipOutputStream zout = new ZipOutputStream(out);
        put(zout, "META-INF/MANIFEST.MF", mfBytes);
        put(zout, "META-INF/CERT.SF", sf);
        put(zout, "META-INF/CERT.RSA", block);
        for (Map.Entry<String, byte[]> f : files.entrySet()) put(zout, f.getKey(), f.getValue());
        zout.finish();
    }

    private static final byte[] MD_ATTR = { // OID messageDigest, SET { OCTET STRING (20) }
            0x06, 0x09, 0x2a, (byte) 0x86, 0x48, (byte) 0x86, (byte) 0xf7, 0x0d, 0x01, 0x09, 0x04,
            0x31, 0x16, 0x04, 0x14};
    private static final int SIG_ALG_LEN = 15; // SEQUENCE { sha1WithRSAEncryption, NULL }

    /**
     * The template's PKCS#7 block from jarsigner (same key) ends in
     * [0] signedAttrs, SEQUENCE sigAlg, OCTET STRING signature. Only the messageDigest
     * attribute (SHA-1 of the .SF) and the signature over the attributes change.
     */
    static void resign(byte[] block, byte[] sf, byte[] pkcs8Key) throws Exception {
        Signature s = Signature.getInstance("SHA1withRSA");
        s.initSign(KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(pkcs8Key)));
        int sigLen = 256; // RSA-2048
        int at = block.length - sigLen;
        int end = at - 4 - SIG_ALG_LEN;
        if (end < 0 || block[at - 4] != 0x04 || block[at - 3] != (byte) 0x82
                || (((block[at - 2] & 0xff) << 8) | (block[at - 1] & 0xff)) != sigLen || block[end] != 0x30)
            throw new Exception("stub template signature block not as expected");
        int start = -1;
        for (int i = end - 3; i >= 0 && start < 0; i--) {
            if (block[i] != (byte) 0xa0) continue;
            int l = block[i + 1] & 0xff, h = 2;
            if (l == 0x81) { l = block[i + 2] & 0xff; h = 3; }
            else if (l == 0x82) { l = (block[i + 2] & 0xff) << 8 | (block[i + 3] & 0xff); h = 4; }
            if (i + h + l == end) start = i;
        }
        int md = start < 0 ? -1 : indexOf(block, MD_ATTR, start, end);
        if (md < 0) throw new Exception("stub template has no signed messageDigest");
        System.arraycopy(MessageDigest.getInstance("SHA-1").digest(sf), 0, block, md + MD_ATTR.length, 20);
        byte[] attrs = new byte[end - start];
        System.arraycopy(block, start, attrs, 0, attrs.length);
        attrs[0] = 0x31; // signed as a SET, stored as [0]
        s.update(attrs);
        byte[] sig = s.sign();
        if (sig.length != sigLen) throw new Exception("stub key is not RSA-2048");
        System.arraycopy(sig, 0, block, at, sigLen);
    }

    private static int indexOf(byte[] b, byte[] pat, int from, int to) {
        outer:
        for (int i = from; i + pat.length <= to; i++) {
            for (int j = 0; j < pat.length; j++) if (b[i + j] != pat[j]) continue outer;
            return i;
        }
        return -1;
    }

    /**
     * Binary AndroidManifest: replaces whole strings in the string pool. Other chunks refer to
     * strings by index, so only the pool and the file size change. The pool is rewritten as UTF-16.
     */
    static byte[] renameStrings(byte[] x, Map<String, String> swap) throws Exception {
        if (u16(x, 0) != 0x0003 || u16(x, 8) != 0x0001) throw new Exception("not a binary manifest");
        int pool = 8, poolSize = u32(x, pool + 4);
        int count = u32(x, pool + 8), styles = u32(x, pool + 12), flags = u32(x, pool + 16);
        int start = u32(x, pool + 20);
        if (styles != 0) throw new Exception("manifest string pool has styles");
        boolean utf8 = (flags & 0x100) != 0;
        ArrayList<String> strs = new ArrayList<String>();
        for (int i = 0; i < count; i++) {
            int p = pool + start + u32(x, pool + 28 + 4 * i);
            String v;
            if (utf8) {
                p += (x[p] & 0x80) != 0 ? 2 : 1; // UTF-16 length, unused
                int n = x[p] & 0xff;
                if ((n & 0x80) != 0) n = ((n & 0x7f) << 8) | (x[++p] & 0xff);
                v = new String(x, p + 1, n, "UTF-8");
            } else {
                int n = u16(x, p);
                if ((n & 0x8000) != 0) {
                    n = ((n & 0x7fff) << 16) | u16(x, p + 2);
                    p += 2;
                }
                v = new String(x, p + 2, n * 2, "UTF-16LE");
            }
            strs.add(swap.containsKey(v) ? swap.get(v) : v);
        }
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        int[] offs = new int[count];
        for (int i = 0; i < count; i++) {
            offs[i] = data.size();
            String v = strs.get(i);
            if (v.length() > 0x7fff) {
                w16(data, 0x8000 | (v.length() >>> 16));
                w16(data, v.length() & 0xffff);
            } else {
                w16(data, v.length());
            }
            data.write(v.getBytes("UTF-16LE"));
            w16(data, 0);
        }
        while (data.size() % 4 != 0) data.write(0);
        int newStart = 28 + 4 * count;
        int newSize = newStart + data.size();
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        o.write(x, 0, 8);
        w16(o, 0x0001);
        w16(o, 28);
        w32(o, newSize);
        w32(o, count);
        w32(o, 0);
        w32(o, flags & ~0x100 & ~0x1); // UTF-16, not sorted
        w32(o, newStart);
        w32(o, 0);
        for (int off : offs) w32(o, off);
        data.writeTo(o);
        o.write(x, pool + poolSize, x.length - pool - poolSize);
        byte[] r = o.toByteArray();
        r[4] = (byte) r.length;
        r[5] = (byte) (r.length >>> 8);
        r[6] = (byte) (r.length >>> 16);
        r[7] = (byte) (r.length >>> 24);
        return r;
    }

    private static void put(ZipOutputStream z, String name, byte[] b) throws Exception {
        z.putNextEntry(new ZipEntry(name));
        z.write(b);
        z.closeEntry();
    }

    private static String sha1(byte[] b) throws Exception {
        return Base64Std.encode(MessageDigest.getInstance("SHA-1").digest(b));
    }

    static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        for (int n; (n = in.read(buf)) > 0; ) o.write(buf, 0, n);
        return o.toByteArray();
    }

    private static int u16(byte[] b, int p) {
        return (b[p] & 0xff) | (b[p + 1] & 0xff) << 8;
    }

    private static int u32(byte[] b, int p) {
        return u16(b, p) | u16(b, p + 2) << 16;
    }

    private static void w16(ByteArrayOutputStream o, int v) {
        o.write(v);
        o.write(v >>> 8);
    }

    private static void w32(ByteArrayOutputStream o, int v) {
        w16(o, v);
        w16(o, v >>> 16);
    }

    /** android.util.Base64 is not on the PC, java.util.Base64 is not on KitKat. */
    static final class Base64Std {
        private static final char[] A =
                "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/".toCharArray();

        static String encode(byte[] b) {
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < b.length; i += 3) {
                int n = (b[i] & 0xff) << 16 | (i + 1 < b.length ? (b[i + 1] & 0xff) << 8 : 0)
                        | (i + 2 < b.length ? b[i + 2] & 0xff : 0);
                s.append(A[n >>> 18 & 63]).append(A[n >>> 12 & 63])
                        .append(i + 1 < b.length ? A[n >>> 6 & 63] : '=')
                        .append(i + 2 < b.length ? A[n & 63] : '=');
            }
            return s.toString();
        }
    }
}
