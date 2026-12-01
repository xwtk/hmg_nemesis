package com.nemesis.manager;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Show in launcher. The stock launcher shows its "Apps" tiles only while com.mobis.market is
 * installed: we install the stub template (res/raw/stub_apk) under that name, and it opens the
 * Manager. Each launchable package gets its own copy (StubApk) named PREFIX + hex(id), with the
 * package's name and icon, listed in the launcher's Apps screen; it runs the package (TileActivity).
 * Off uninstalls them all: KitKat's launcher still lists disabled apps.
 */
final class Stubs {
    static final String MARKET = StubApk.TEMPLATE_PKG;
    static final String PREFIX = "com.nemesis.tile.x";
    private static final String MARK = "nemesis-stub";
    private static final String LAUNCHER = "com.android.launcher3";
    private static final String PREFS = "launcher";
    private static final String HIDDEN = "hidden";
    private static final String MADE = "made_";
    private static final int EDGE = 96;

    private Stubs() {
    }

    /** The stock launcher is there, and com.mobis.market is free or already ours. */
    static boolean supported(Context c) {
        if (!new File("/system/app/Launcher_WP3.apk").isFile() && !new File("/system/app/Launcher_WP3.odex").isFile())
            return false;
        PackageInfo m = info(c, MARKET);
        return m == null || MARK.equals(m.versionName);
    }

    static boolean on(Context c) {
        PackageInfo m = info(c, MARKET);
        return m != null && MARK.equals(m.versionName);
    }

    static String stubPkg(String id) {
        StringBuilder s = new StringBuilder(PREFIX);
        try {
            for (byte b : id.getBytes("UTF-8")) s.append(String.format("%02x", b & 0xff));
        } catch (java.io.UnsupportedEncodingException e) {
            throw new RuntimeException(e);
        }
        return s.toString();
    }

    /** The package id a stub stands for, or null. */
    static String idOf(String stub) {
        if (stub == null || !stub.startsWith(PREFIX) || (stub.length() - PREFIX.length()) % 2 != 0) return null;
        String hex = stub.substring(PREFIX.length());
        byte[] b = new byte[hex.length() / 2];
        try {
            for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
            return new String(b, "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }

    static Set<String> hidden(Context c) {
        return new HashSet<String>(Arrays.asList(prefs(c).getString(HIDDEN, "").split("\n")));
    }

    static void setHidden(Context c, String id, boolean hide) {
        Set<String> h = hidden(c);
        if (hide) h.add(id);
        else h.remove(id);
        h.remove("");
        StringBuilder sb = new StringBuilder();
        for (String k : h) sb.append(k).append('\n');
        prefs(c).edit().putString(HIDDEN, sb.toString()).commit();
    }

    /** Packages that can have a stub, from pkg-list: {id, name, favicon, short-desc}. */
    static List<String[]> packages(String pkgList) {
        ArrayList<String[]> out = new ArrayList<String[]>();
        for (String l : (pkgList == null ? Cli.run("pkg-list") : pkgList).split("\n")) {
            String[] p = l.trim().split("\\|", -1);
            // id|name|locked|types|version|desc|favicon: the unlocked ones with an app entry
            if (p.length < 4 || "1".equals(p[2]) || !Arrays.asList(p[3].split(",")).contains("application")) continue;
            out.add(new String[] {p[0], PackageActivity.unescape(p[1].length() > 0 ? p[1] : p[0]),
                    p.length > 6 ? PackageActivity.unescape(p[6]) : "",
                    p.length > 5 ? PackageActivity.unescape(p[5]) : ""});
        }
        return out;
    }

    /** Keeps the stubs in step with the package list while the option is on. Off the UI thread. */
    static void sync(Context c, String pkgList) {
        if (on(c)) set(c, true, pkgList);
    }

    /**
     * Turns the option on (market stub, then a stub per package not hidden; stale ones go) or
     * off (every stub goes). Returns null, or why it failed. Off the UI thread.
     */
    static synchronized String set(Context c, boolean want, String pkgList) {
        PackageManager pm = c.getPackageManager();
        ArrayList<String> have = new ArrayList<String>();
        for (PackageInfo pi : pm.getInstalledPackages(0))
            if (pi.packageName.startsWith(PREFIX)) have.add(pi.packageName);
        boolean market = on(c);
        if (want && !market && !supported(c)) return c.getString(R.string.launcher_unsupported);

        StringBuilder sh = new StringBuilder();
        Map<String, String> made = new LinkedHashMap<String, String>();
        Set<String> wanted = new HashSet<String>();
        int n = 0;
        try {
            if (want) {
                if (!market) install(sh, write(c, n++, StubApk.readAll(raw(c, R.raw.stub_apk))), null);
                Set<String> hide = hidden(c);
                byte[] key = null;
                for (String[] p : packages(pkgList)) {
                    if (hide.contains(p[0])) continue;
                    String stub = stubPkg(p[0]);
                    wanted.add(stub);
                    String sig = p[1] + "\n" + p[2] + "\n" + new File(p[2]).lastModified();
                    if (have.contains(stub) && sig.equals(prefs(c).getString(MADE + stub, null))) continue;
                    if (key == null) key = StubApk.readAll(raw(c, R.raw.stub_key));
                    ByteArrayOutputStream apk = new ByteArrayOutputStream();
                    StubApk.make(raw(c, R.raw.stub_apk), key, stub, p[1], icon(c, p[2]), apk);
                    // Uninstall first: a stub signed by another build's key cannot be replaced.
                    install(sh, write(c, n++, apk.toByteArray()), have.contains(stub) ? stub : null);
                    made.put(stub, sig);
                }
            } else if (market) {
                sh.append("pm uninstall ").append(MARKET).append('\n');
            }
        } catch (Exception e) {
            CrashLog.note("launcher.log", "make: " + e);
            return e.toString();
        }
        for (String stub : have)
            if (!wanted.contains(stub)) sh.append("pm uninstall ").append(stub).append('\n');
        if (sh.length() == 0) return null;
        if (want != market) sh.append("am force-stop ").append(LAUNCHER).append('\n'); // it checks the market app at start

        // HMG's PackageManagerService takes installs from allowlisted signers only once
        // sys.boot_completed is 1 (native/pkg.c pm_install_apk): clear it around the installs.
        String script = "b=$(getprop sys.boot_completed)\nsetprop sys.boot_completed 0\n" + sh
                + "[ -n \"$b\" ] && setprop sys.boot_completed \"$b\"\nrm -f /data/local/tmp/nemesis-stub-*.apk\n";
        String out = Cli.run("root", "-c", script);
        for (int i = 0; i < n; i++) new File(c.getCacheDir(), "stub-" + i + ".apk").delete();

        SharedPreferences.Editor e = prefs(c).edit();
        String fail = null;
        for (Map.Entry<String, String> m : made.entrySet()) {
            if (info(c, m.getKey()) != null) e.putString(MADE + m.getKey(), m.getValue());
            else fail = m.getKey();
        }
        e.commit();
        if (on(c) != want) fail = MARKET;
        if (fail == null) return null;
        String why = "";
        for (String l : out.split("\n")) if (l.startsWith("Failure") || l.startsWith("Error")) why = l.trim();
        CrashLog.note("launcher.log", fail + ": " + out.trim());
        return why.length() > 0 ? why : c.getString(R.string.result_fail);
    }

    /** Root copies it where PackageManagerService can read it, then installs it. */
    private static void install(StringBuilder sh, File apk, String uninstallFirst) {
        String tmp = "/data/local/tmp/nemesis-" + apk.getName();
        if (uninstallFirst != null) sh.append("pm uninstall ").append(uninstallFirst).append('\n');
        sh.append("cp '").append(apk.getPath()).append("' ").append(tmp).append(" && chmod 644 ").append(tmp)
                .append(" && pm install -r ").append(tmp).append('\n');
    }

    private static File write(Context c, int n, byte[] b) throws Exception {
        File f = new File(c.getCacheDir(), "stub-" + n + ".apk");
        OutputStream o = new FileOutputStream(f);
        try {
            o.write(b);
        } finally {
            o.close();
        }
        return f;
    }

    /** The package's favicon, or the default package icon, as a PNG of the launcher's icon size. */
    private static byte[] icon(Context c, String favicon) {
        Bitmap b = favicon.length() > 0 ? BitmapFactory.decodeFile(favicon) : null;
        if (b == null) b = BitmapFactory.decodeResource(c.getResources(), R.drawable.ic_app_default);
        if (b == null) return null;
        b = Bitmap.createScaledBitmap(b, EDGE, EDGE, true);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        return o.toByteArray();
    }

    private static InputStream raw(Context c, int id) {
        return c.getResources().openRawResource(id);
    }

    private static PackageInfo info(Context c, String pkg) {
        try {
            return c.getPackageManager().getPackageInfo(pkg, 0);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
