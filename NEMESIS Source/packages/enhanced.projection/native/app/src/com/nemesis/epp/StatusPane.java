package com.nemesis.epp;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.net.wifi.WifiManager;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Status tab: each registered switch (each feature package's and add-on's, /data/nemesis/epp/switches) next
 * to what is really in: the mod its runtime reports in /data/nemesis/epp/state, and the rows its own
 * status tool prints. Then the system around it (CarPlay session, processes, patches, services,
 * packages). Collected off the UI thread; what needs root comes from the package's bin/epp-status.sh.
 */
final class StatusPane {
    static final int OK = 0, WARN = 1, BAD = 2, OFF = 3;

    /** one row: label, value, level */
    static final class Row {
        final String label, value;
        final int level;

        Row(String label, String value, int level) {
            this.label = label;
            this.value = value;
            this.level = level;
        }
    }

    /** everything the tab shows, gathered at once */
    static final class Snapshot {
        Map<String, Boolean> settings;
        List<Epp.Switch> switches;
        final Map<String, String> state = new HashMap<String, String>();
        /** what each switch's status tool said, by key */
        final Map<String, List<Row>> extra = new HashMap<String, List<Row>>();
        final Map<String, String> pkg = new HashMap<String, String>();
        final Map<String, String> lp = new HashMap<String, String>();
        final Map<String, String> svc = new HashMap<String, String>();
        final Map<String, Integer> pids = new HashMap<String, Integer>();
        Boolean apUp;
        String wifiProp, btProp, appVersion;
        boolean rootOk;
        long logBytes;
        int logFiles;
    }

    private final Activity a;
    private volatile boolean loading;

    StatusPane(Activity a) {
        this.a = a;
    }

    void refresh() {
        if (loading) return;
        loading = true;
        ((TextView) a.findViewById(R.id.status_updated)).setText(R.string.checking);
        new Thread(new Runnable() {
            public void run() {
                final Snapshot s = Epp.preview() ? preview(a) : collect(a);
                a.runOnUiThread(new Runnable() {
                    public void run() {
                        loading = false;
                        show(s);
                    }
                });
            }
        }).start();
    }

    static Snapshot collect(Context c) {
        Snapshot s = new Snapshot();
        s.switches = Epp.switches(c);
        s.settings = Epp.read(c, s.switches);
        List<String> names = new ArrayList<String>(java.util.Arrays.asList("carplay"));
        for (Epp.Switch w : s.switches) if (w.state != null) names.add(w.state);
        for (String n : names) {
            String v = Epp.state(n);
            if (v != null) s.state.put(n, v);
        }
        String out = Epp.rootOut(Epp.STATUS_TOOL);
        s.rootOk = out != null && out.contains("end ");
        if (out != null) parseTool(s, out);
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            for (ActivityManager.RunningAppProcessInfo p : am.getRunningAppProcesses()) s.pids.put(p.processName, p.pid);
        } catch (Exception e) {
            // not shown then
        }
        try {
            WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            s.apUp = (Boolean) WifiManager.class.getMethod("isWifiApEnabled").invoke(wm);
        } catch (Exception e) {
            s.apUp = null;
        }
        s.wifiProp = prop("persist.sys.iap2.wifi");
        s.btProp = prop("persist.sys.iap2.btconnection");
        logs(s, Epp.logsDir(c));
        s.appVersion = version(c);
        return s;
    }

    static void parseTool(Snapshot s, String out) {
        for (String l : out.split("\n")) {
            String[] w = l.trim().split("\\s+");
            if (w.length >= 3 && "pkg".equals(w[0])) s.pkg.put(w[1], w[2]);
            else if (w.length >= 3 && "lp".equals(w[0])) s.lp.put(w[1].substring(w[1].lastIndexOf('/') + 1), w[2]);
            else if (w.length >= 3 && "svc".equals(w[0])) s.svc.put(w[1], w[2]);
            else if (w.length >= 4 && "sw".equals(w[0])) { // sw <key> <ok|warn|bad|off> <Label>|<value>
                String rest = l.trim().split("\\s+", 4)[3];
                int bar = rest.indexOf('|');
                if (bar <= 0) continue;
                List<Row> r = s.extra.get(w[1]);
                if (r == null) s.extra.put(w[1], r = new ArrayList<Row>());
                r.add(new Row(rest.substring(0, bar).trim(), rest.substring(bar + 1).trim(), level(w[2])));
            }
        }
    }

    static void logs(Snapshot s, File dir) {
        File[] f = dir.listFiles();
        if (f != null)
            for (File x : f)
                if (x.getName().startsWith("seg-")) {
                    s.logFiles++;
                    s.logBytes += x.length();
                }
    }

    static int level(String x) {
        return "ok".equals(x) ? OK : "warn".equals(x) ? WARN : "bad".equals(x) ? BAD : OFF;
    }

    static int num(String x) {
        try {
            return Integer.parseInt(x);
        } catch (Exception e) {
            return -1;
        }
    }

    static String prop(String k) {
        try {
            return (String) Class.forName("android.os.SystemProperties").getMethod("get", String.class).invoke(null, k);
        } catch (Exception e) {
            return null;
        }
    }

    static String version(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    /** A believable snapshot for the emulator (no NEMESIS): everything on and in, a session up. */
    static Snapshot preview(Context c) {
        Snapshot s = new Snapshot();
        s.switches = Epp.switches(c);
        s.settings = Epp.read(c, s.switches);
        long now = System.currentTimeMillis();
        boolean ultra = Boolean.TRUE.equals(s.settings.get("carplay_ultra"));
        s.state.put("egmp-carplay-ev-routing", "loaded 0.4.3-ioniq6.15.1 " + (now - 600000));
        s.state.put("cp-climate", ultra ? "loaded 1.2.2 " + (now - 600000) : "off");
        parseTool(s, "pkg enhanced.projection 3.1.3\npkg wireless.projection 2.0.4\npkg carplay.ev-routing 1.0.0\n"
                + "pkg carplay.ultra 1.0.0\nsvc enhanced.projection/logger running\nsvc wireless.projection/fw running\n"
                + "svc carplay.ultra/fw running\n"
                + "sw ev_routing ok Native Patch|In and active.\n"
                + (ultra ? "sw carplay_ultra ok Native Patch|In and active.\nsw carplay_ultra ok Hotspot Ports|Open (7130-7132, 7134-7135).\n"
                        : "sw carplay_ultra off Native Patch|In, inactive while the mod is off.\nsw carplay_ultra off Hotspot Ports|Closed.\n")
                + "end 0\n");
        for (String t : new String[]{"HKMC_DiPO.odex", "Iap2ServerApp.odex", "Bluetooth.odex", "PhoneProjection.odex",
                "HKMC_GPM.odex", "HKMC_Navi_ExSL.odex", "libCarPlayCore.so", "libiap2session.so", "libiap2client.so"})
            s.lp.put(t, t.endsWith(".odex") ? "mounted" : "farmed");
        s.rootOk = true;
        s.pids.put("com.tcc.iap2server", 1419);
        s.pids.put("com.daudio.app.dipo", 1374);
        s.pids.put("com.daudio.app.phoneprojection", 1261);
        s.pids.put("com.google.android.projection.sink", 1187);
        s.apUp = true;
        s.wifiProp = "t";
        s.btProp = "t";
        logs(s, Epp.logsDir(c));
        s.appVersion = version(c);
        return s;
    }

    // ---- what the rows say ----

    private String t(int id) {
        return a.getString(id);
    }

    void show(Snapshot s) {
        LinearLayout f = (LinearLayout) a.findViewById(R.id.status_features), y = (LinearLayout) a.findViewById(R.id.status_system);
        f.removeAllViews();
        y.removeAllViews();
        List<Row> r = new ArrayList<Row>();
        for (Epp.Switch w : s.switches) {
            boolean on = Boolean.TRUE.equals(s.settings.get(w.key));
            section(f, w.name);
            r.clear();
            r.add(new Row(t(R.string.st_switch), on ? "On" : "Off", on ? OK : OFF));
            if (w.state != null) r.add(mod(s, w.state, on, a.getString(R.string.st_mod, w.loadsIn != null ? w.loadsIn : "Its App"),
                    w.loadsIn != null ? w.loadsIn : "The app"));
            List<Row> x = s.extra.get(w.key);
            if (x != null) r.addAll(x);
            rows(f, r);
        }
        boolean logging = Boolean.TRUE.equals(s.settings.get(Epp.LOGGING));

        section(f, t(R.string.logging));
        r.clear();
        r.add(new Row(t(R.string.st_switch), logging ? "On" : "Off", logging ? OK : OFF));
        String lsvc = s.svc.get("enhanced.projection/logger");
        if (lsvc != null) r.add(new Row(t(R.string.st_service), cap(lsvc) + ".", "running".equals(lsvc) ? OK : WARN));
        r.add(new Row(t(R.string.st_logs), s.logFiles == 0 ? "None recorded."
                : String.format(Locale.US, s.logFiles == 1 ? "%s in %d file." : "%s in %d files.", mb(s.logBytes), s.logFiles), OFF));
        rows(f, r);

        // ---- system ----
        section(y, t(R.string.st_carplay));
        r.clear();
        String cp = s.state.get("carplay");
        if (cp != null && cp.startsWith("connected")) r.add(new Row(t(R.string.st_session), "Connected since " + when(cp) + ".", OK));
        else if (cp != null) r.add(new Row(t(R.string.st_session), "Not connected" + (when(cp) != null ? " (last ended " + when(cp) + ")." : "."), OFF));
        if (s.apUp != null) r.add(new Row(t(R.string.st_projection_ap), s.apUp ? "Up." : "Down.", s.apUp ? OK : WARN));
        r.add(proc(s, "Iap2", "com.tcc.iap2server"));
        r.add(proc(s, "DiPO", "com.daudio.app.dipo"));
        r.add(proc(s, "PhoneProjection", "com.daudio.app.phoneprojection"));
        r.add(proc(s, "Android Auto", "com.google.android.projection.sink"));
        rows(y, r);

        section(y, t(R.string.st_patches));
        r.clear();
        if (!s.rootOk) r.add(new Row(t(R.string.st_patches), "Couldn't ask NEMESIS.", BAD));
        else {
            int in = 0, pending = 0;
            StringBuilder later = new StringBuilder();
            for (Map.Entry<String, String> e : new java.util.TreeMap<String, String>(s.lp).entrySet()) {
                String tg = e.getKey(), st = e.getValue();
                if ("mounted".equals(st) || "farmed".equals(st)) in++;
                else {
                    pending++;
                    later.append(later.length() > 0 ? ", " : "").append(tg);
                }
            }
            r.add(new Row("In Use", in + " of " + (in + pending) + ".", pending == 0 && in > 0 ? OK : in == 0 ? BAD : WARN));
            if (pending > 0) r.add(new Row("After Restart", later + ".", WARN));
        }
        rows(y, r);

        section(y, t(R.string.st_services));
        r.clear();
        for (Map.Entry<String, String> e : new java.util.TreeMap<String, String>(s.svc).entrySet()) {
            String n = e.getKey(), st = e.getValue();
            if (n.equals("enhanced.projection/logger")) continue; // under Logging
            r.add(new Row(serviceName(s, n), cap(st) + ".", "running".equals(st) ? OK : WARN));
        }
        if (r.isEmpty()) r.add(new Row(t(R.string.st_services), s.rootOk ? "None registered." : "Couldn't ask NEMESIS.", WARN));
        rows(y, r);

        section(y, t(R.string.st_packages));
        r.clear();
        r.add(new Row("EPP", (s.pkg.containsKey("enhanced.projection") ? s.pkg.get("enhanced.projection") : "?")
                + " (app " + s.appVersion + ")", OK));
        String wp = s.pkg.get("wireless.projection");
        r.add(new Row("Wireless Features", wp == null || "-".equals(wp) ? "Not installed." : wp, wp == null || "-".equals(wp) ? BAD : OK));
        java.util.Set<String> shown = new java.util.HashSet<String>();
        // the feature packages without a switch of their own
        for (String[] p : new String[][]{{"projection.carplay-aa", "Wireless CarPlay and Improved Android Auto"},
                {"projection.wifi-recovery", "Phone Projection after Wi-Fi Use"}}) {
            String v = s.pkg.get(p[0]);
            boolean none = v == null || "-".equals(v);
            r.add(new Row(p[1], none ? "Not installed." : v, none ? BAD : OK));
            shown.add(p[0]);
        }
        for (Epp.Switch w : s.switches)
            if (!w.own() && shown.add(w.pkg)) {
                String v = s.pkg.get(w.pkg);
                r.add(new Row(w.name, v == null || "-".equals(v) ? "?" : v, OK));
            }
        boolean props = "t".equals(s.wifiProp) && "t".equals(s.btProp);
        r.add(new Row(t(R.string.st_iap2_props), props ? "Wireless CarPlay on." : "wifi=" + s.wifiProp + ", bt=" + s.btProp, props ? OK : WARN));
        rows(y, r);

        ((TextView) a.findViewById(R.id.status_updated)).setText(a.getString(R.string.updated,
                new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date())));
    }

    static boolean loaded(Snapshot s, String mod) {
        String v = s.state.get(mod);
        return v != null && v.startsWith("loaded");
    }

    /** the mod's state against its switch: they differ until the app restarts */
    Row mod(Snapshot s, String id, boolean on, String label, String app) {
        String v = s.state.get(id);
        if (v == null) return new Row(label, on ? app + " hasn't loaded it yet. Restart the head unit if it doesn't." : "Not loaded.", on ? WARN : OFF);
        if (v.startsWith("loaded")) {
            String[] w = v.split(" ");
            String ver = w.length > 1 ? w[1] : "";
            return on ? new Row(label, "Loaded " + ver + " (" + when(v) + ").", OK)
                    : new Row(label, "Loaded " + ver + ". Off after the head unit restarts.", WARN);
        }
        if (v.startsWith("failed")) return new Row(label, "Failed to load: " + v.substring(6).trim(), BAD);
        if (v.startsWith("starting")) return new Row(label, "Loading, or stopped while loading.", WARN);
        return on ? new Row(label, "Not loaded. On after the head unit restarts.", WARN) : new Row(label, "Not loaded.", OFF);
    }

    Row proc(Snapshot s, String name, String process) {
        Integer pid = s.pids.get(process);
        return pid == null ? new Row(name, "Not running.", OFF) : new Row(name, "Running.", OK);
    }

    /** a service's label: its package's name (EPP, Wireless Features or the add-on's), then the service */
    static String serviceName(Snapshot s, String n) {
        int sl = n.indexOf('/');
        String p = sl < 0 ? n : n.substring(0, sl), svc = sl < 0 ? "" : n.substring(sl + 1);
        String who = "enhanced.projection".equals(p) ? "EPP" : "wireless.projection".equals(p) ? "Wireless Features" : p;
        for (Epp.Switch w : s.switches) if (w.pkg.equals(p)) who = w.name;
        return who + ("fw".equals(svc) ? " Firewall" : " " + cap(svc));
    }

    /** the time a state line ends with (ms), as HH:mm, or null */
    static String when(String v) {
        String[] w = v.split(" ");
        try {
            long ms = Long.parseLong(w[w.length - 1]);
            return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(ms));
        } catch (Exception e) {
            return null;
        }
    }

    static String cap(String s) {
        return s.length() == 0 ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    static String mb(long b) {
        return b < 1048576 ? (b / 1024) + " KB" : String.format(Locale.US, "%.1f MB", b / 1048576.0);
    }

    private void section(LinearLayout into, String title) {
        TextView v = new TextView(a, null, 0);
        v.setTextAppearance(a, 0);
        v.setText(title);
        v.setTextSize(24);
        v.setTextColor(a.getResources().getColor(R.color.text_title_bar));
        float d = a.getResources().getDisplayMetrics().density;
        v.setPadding((int) (22 * d), (int) (14 * d), (int) (22 * d), (int) (2 * d));
        into.addView(v);
    }

    private void rows(LinearLayout into, List<Row> rows) {
        LayoutInflater li = LayoutInflater.from(a);
        for (Row r : rows) {
            View v = li.inflate(R.layout.row_status, into, false);
            ((TextView) v.findViewById(R.id.st_label)).setText(r.label);
            ((TextView) v.findViewById(R.id.st_value)).setText(r.value);
            ((ImageView) v.findViewById(R.id.st_dot)).setImageResource(
                    r.level == OK ? R.drawable.dot_ok : r.level == WARN ? R.drawable.dot_warn : r.level == BAD ? R.drawable.dot_bad : R.drawable.dot_off);
            into.addView(v);
        }
    }
}
