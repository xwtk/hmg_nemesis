package com.nemesis.epp;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * EPP's settings and logs. /data/nemesis/epp/settings holds one key=0|1 per line, readable by every
 * app the feature packages and add-ons patch, written as root through `nemesis root -c`. Which keys
 * there are comes from /data/nemesis/epp/switches (each installed feature package's and add-on's). The
 * logger service writes /data/nemesis/epp/logs.
 */
final class Epp {
    static final String DIR = "/data/nemesis/epp";
    static final String SETTINGS = DIR + "/settings";
    static final String LOGS = DIR + "/logs";
    static final String NEMESIS = "/system/xbin/nemesis";
    static final String SERVICE = "enhanced.projection/logger";
    static final String STATE = DIR + "/state";
    static final String STATUS_TOOL = "/data/nemesis/apps/enhanced.projection/bin/epp-status.sh";
    static final String LOGGER = "/data/nemesis/apps/enhanced.projection/svc/logger.sh";

    static final String SWITCHES = DIR + "/switches";
    static final String LOGGING = "logging";

    /**
     * A switch a feature package or an add-on registered: /data/nemesis/epp/switches/<key>, key=value lines (ADDONS.md).
     * The app shows one row per file; the setting itself is <key>=0|1 in the settings file.
     */
    static final class Switch implements Comparable<Switch> {
        String key, name, summary, pkg = "", applies = "restart", state, loadsIn, status, logTags = "", logMatch;
        boolean def;

        /** EPP's own switches come first, then the add-ons by name */
        boolean own() {
            return "enhanced.projection".equals(pkg);
        }

        public int compareTo(Switch o) {
            if (own() != o.own()) return own() ? -1 : 1;
            return name.compareToIgnoreCase(o.name);
        }
    }

    /** the switches registered now (in preview, a sample of the three EPP knows) */
    static List<Switch> switches(Context c) {
        List<Switch> out = new ArrayList<Switch>();
        if (preview()) {
            out.add(sw("tbt", "Turn-by-Turn Navigation Projection", "Directions from CarPlay and Android Auto on the cluster and the HUD.",
                    "1", "projection.turn-by-turn", "restart", null, null, null, null));
            out.add(sw("ev_routing", "EV Routing", "Battery level, range and charging stops in Apple Maps.",
                    "1", "projection.ev-routing", "restart", "egmp-carplay-ev-routing", "Iap2", "CarPlayEV", null));
            out.add(sw("carplay_ultra", "CarPlay Ultra", "Climate controls, the vehicle panel and themes in CarPlay. Needs iOS 26 or later."
                    + "\nBased on LIVI by Lasse Heitgres (https://github.com/f-io/LIVI)",
                    "1", "projection.carplay-ultra", "restart", "cp-climate", "DiPO", null, "CarPlay Ultra"));
        } else {
            File[] f = new File(SWITCHES).listFiles();
            if (f != null)
                for (File x : f) {
                    Switch w = parse(x.getName(), readText(x));
                    if (w != null) out.add(w);
                }
        }
        Collections.sort(out);
        return out;
    }

    private static Switch sw(String key, String name, String sum, String def, String pkg, String applies, String state,
            String loadsIn, String tags, String match) {
        Switch w = new Switch();
        w.key = key;
        w.name = name;
        w.summary = sum;
        w.def = "1".equals(def);
        w.pkg = pkg;
        w.applies = applies;
        w.state = state;
        w.loadsIn = loadsIn;
        w.logTags = tags == null ? "" : tags;
        w.logMatch = match;
        return w;
    }

    /** a switch file; null when it has no usable key or name */
    static Switch parse(String key, String text) {
        if (!key.matches("[a-z0-9_]+") || LOGGING.equals(key)) return null;
        Switch w = new Switch();
        w.key = key;
        String credit = null;
        for (String l : text.split("\n")) {
            int eq = l.indexOf('=');
            if (eq <= 0 || l.trim().startsWith("#")) continue;
            String k = l.substring(0, eq).trim(), v = l.substring(eq + 1).trim();
            if (k.equals("name")) w.name = v;
            else if (k.equals("summary")) w.summary = v;
            else if (k.equals("default")) w.def = "1".equals(v);
            else if (k.equals("package")) w.pkg = v;
            else if (k.equals("applies")) w.applies = v;
            else if (k.equals("state")) w.state = v.length() == 0 ? null : v;
            else if (k.equals("loads-in")) w.loadsIn = v.length() == 0 ? null : v;
            else if (k.equals("status")) w.status = v.length() == 0 ? null : v;
            else if (k.equals("log-tags")) w.logTags = v;
            else if (k.equals("log-match")) w.logMatch = v.length() == 0 ? null : v;
            else if (k.equals("credit")) credit = v.length() == 0 ? null : v;
        }
        if (w.name == null || w.name.length() == 0) return null;
        if (w.summary == null) w.summary = "";
        if (credit != null) w.summary = w.summary.length() == 0 ? credit : w.summary + "\n" + credit;
        return w;
    }

    private Epp() {}

    /** Without NEMESIS (a phone or emulator) the screen still works, on a copy in the app's own folder. */
    static boolean preview() {
        return !new File(NEMESIS).isFile();
    }

    static File settingsFile(Context c) {
        return preview() ? new File(c.getFilesDir(), "settings") : new File(SETTINGS);
    }

    static File logsDir(Context c) {
        return preview() ? new File(c.getFilesDir(), "logs") : new File(LOGS);
    }

    /**
     * The settings: each switch's default, then what the file says. Keys of switches not registered now
     * (an add-on removed, or not installed yet) are kept, so its setting comes back with it.
     */
    static Map<String, Boolean> read(Context c, List<Switch> sw) {
        Map<String, Boolean> m = new LinkedHashMap<String, Boolean>();
        m.put(LOGGING, false);
        for (Switch w : sw) m.put(w.key, w.def);
        String text = readText(settingsFile(c));
        for (String l : text.split("\n")) {
            int eq = l.indexOf('=');
            String k = eq > 0 ? l.substring(0, eq).trim() : "";
            if (k.matches("[a-z0-9_]+")) m.put(k, "1".equals(l.substring(eq + 1).trim()));
        }
        return m;
    }

    /** Saves every key (so the file always has all of them, each switch's default included). True when saved. */
    static boolean write(Context c, Map<String, Boolean> m) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Boolean> e : m.entrySet()) sb.append(e.getKey()).append('=').append(e.getValue() ? "1" : "0").append('\n');
        if (preview()) {
            try {
                File f = settingsFile(c);
                f.getParentFile().mkdirs();
                FileOutputStream out = new FileOutputStream(f);
                out.write(sb.toString().getBytes("UTF-8"));
                out.close();
                return true;
            } catch (Exception e) {
                return false;
            }
        }
        // the unit's shell has no printf: one echo per line, then an atomic rename
        StringBuilder cmd = new StringBuilder("mkdir -p " + DIR + " && chmod 755 " + DIR + " && rm -f " + SETTINGS + ".tmp");
        for (Map.Entry<String, Boolean> e : m.entrySet())
            cmd.append(" && echo ").append(e.getKey()).append('=').append(e.getValue() ? "1" : "0").append(" >> ").append(SETTINGS).append(".tmp");
        cmd.append(" && chmod 644 ").append(SETTINGS).append(".tmp && mv ").append(SETTINGS).append(".tmp ").append(SETTINGS);
        return root(cmd.toString()) == 0;
    }

    /** The logger service follows the switch at once (it reads the switch when it starts). */
    static boolean setLogging(boolean on) {
        if (preview()) return true;
        return on ? root(NEMESIS + " service start " + SERVICE) == 0 : stopLogger();
    }

    /** NEMESIS stops the logger's shell; its logcat pipes go with logger.sh stop */
    static boolean stopLogger() {
        return root(NEMESIS + " service stop " + SERVICE + "; sh " + LOGGER + " stop") == 0;
    }

    /** Restarts the head unit, as NEMESIS's own Reboot does. */
    static void reboot() {
        if (!preview()) root(NEMESIS + " reboot");
    }

    static int root(String cmd) {
        try {
            Process p = new ProcessBuilder(NEMESIS, "root", "-c", cmd).redirectErrorStream(true).start();
            drain(p.getInputStream());
            return p.waitFor();
        } catch (Exception e) {
            return 1;
        }
    }

    /** Runs cmd as root and returns what it printed, or null. */
    static String rootOut(String cmd) {
        try {
            Process p = new ProcessBuilder(NEMESIS, "root", "-c", cmd).redirectErrorStream(true).start();
            String out = drain(p.getInputStream());
            p.waitFor();
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    /** /data/nemesis/epp/state/<name> (what Iap2 and DiPO have loaded), trimmed, or null. */
    static String state(String name) {
        String t = readText(new File(STATE, name)).trim();
        return t.length() == 0 ? null : t;
    }

    static String md5(String path) {
        try {
            java.security.MessageDigest d = java.security.MessageDigest.getInstance("MD5");
            InputStream in = new FileInputStream(path);
            try {
                byte[] b = new byte[65536];
                int n;
                while ((n = in.read(b)) > 0) d.update(b, 0, n);
            } finally {
                in.close();
            }
            StringBuilder sb = new StringBuilder();
            for (byte x : d.digest()) sb.append(String.format("%02x", x & 0xff));
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    static String drain(InputStream in) throws java.io.IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
        in.close();
        return b.toString("UTF-8");
    }

    static String readText(File f) {
        try {
            FileInputStream in = new FileInputStream(f);
            return drain(in);
        } catch (Exception e) {
            return "";
        }
    }

    /** USB drive the head unit mounted, or null. */
    static File usb() {
        File u = new File("/storage/usb0");
        String mounts = readText(new File("/proc/mounts"));
        return u.isDirectory() && (mounts.contains(" /storage/usb0 ") || mounts.contains(" /mnt/media_rw/usb0 ")) ? u : null;
    }

    /** Copies the logs to EPP-logs-<stamp> on the USB drive. Returns that folder's name, or null. */
    static String export(Context c, String stamp) {
        File usb = usb();
        if (usb == null) return null;
        String name = "EPP-logs-" + stamp, dst = usb.getPath() + "/" + name;
        String cmd = "mkdir -p " + dst + " && for f in " + logsDir(c).getPath() + "/*; do [ -f \"$f\" ] && cp \"$f\" " + dst + "/ ; done; sync";
        return root(cmd) == 0 && new File(dst).isDirectory() ? name : null;
    }

    /** Deletes the logs; a running logger starts a fresh file. */
    static boolean deleteLogs(Context c, boolean loggingOn) {
        if (preview()) {
            File[] f = logsDir(c).listFiles();
            if (f != null) for (File x : f) x.delete();
            return true;
        }
        if (loggingOn) stopLogger();
        int r = root("rm -f " + LOGS + "/seg-* " + LOGS + "/seq");
        if (loggingOn) root(NEMESIS + " service start " + SERVICE);
        return r == 0;
    }
}
