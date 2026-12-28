package com.nemesis.manager;

import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.StatFs;
import android.view.View;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Read-only System status: version, LivePatch, health, storage and connections, with Copy to USB. */
public class DevStatusActivity extends Page {
    /** What the background read found; null until the first one is done. */
    private Snapshot snap;
    private Btn copyBtn;
    /** The rows as plain text, for Copy to USB. */
    private String statusText = "";

    private static final class Snapshot {
        final long minutes;
        final String bootId;
        final Health.State health;
        final boolean wrapper;
        final int mounted, farmed;
        final boolean wifi, adbUsb, adbTcp;
        final long free;
        final int packages, services;
        final boolean usb;

        Snapshot(long minutes, String bootId, Health.State health, boolean wrapper, int mounted, int farmed,
                 boolean wifi, boolean adbUsb, boolean adbTcp, long free, int packages, int services, boolean usb) {
            this.minutes = minutes;
            this.bootId = bootId;
            this.health = health;
            this.wrapper = wrapper;
            this.mounted = mounted;
            this.farmed = farmed;
            this.wifi = wifi;
            this.adbUsb = adbUsb;
            this.adbTcp = adbTcp;
            this.free = free;
            this.packages = packages;
            this.services = services;
            this.usb = usb;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!open(getIntent().getIntExtra(DeveloperActivity.SECTION, ABOUT), true,
                getString(R.string.dev_status), R.layout.dev_status_tools, R.layout.list)) return;
        copyBtn = (Btn) findViewById(R.id.btn_copy);
        copyBtn.setText(Glyph.text(this, Glyph.USB, 22, getString(R.string.copy_usb)));
        copyBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                copy();
            }
        });
        copyBtn.usable(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (rows == null) return;
        load();
    }

    private void load() {
        final int g = ++gen;
        background(new Runnable() {
            public void run() {
                long minutes = 0;
                String up = Queue.firstLine(new File("/proc/uptime"));
                if (up != null) {
                    String[] parts = up.trim().split("\\s+");
                    try {
                        minutes = (long) (Double.parseDouble(parts[0]) / 60.0);
                    } catch (NumberFormatException ignored) {
                    }
                }
                String bid = Queue.firstLine(new File("/proc/sys/kernel/random/boot_id"));
                String id = bid == null ? "" : bid.replace("-", "");
                if (id.length() > 8) id = id.substring(0, 8);

                Health.State health = Health.parse(Cli.run("health"));

                String lp = Cli.run("livepatch", "status");
                boolean wrapper = false;
                int mounted = 0, farmed = 0;
                for (String line : lp.split("\n")) {
                    String t = line.trim();
                    if (t.startsWith("wrapper=")) {
                        String v = t.substring("wrapper=".length()).trim();
                        int sp = v.indexOf(' ');
                        wrapper = "1".equals(sp < 0 ? v : v.substring(0, sp));
                    } else if (t.endsWith(" mounted")) {
                        mounted++;
                    } else if (t.endsWith(" farmed")) {
                        farmed++;
                    }
                }

                Map<String, String> af = Cli.fields(Cli.run("adb", "status"));
                boolean wifi = false;
                try {
                    WifiManager wm = (WifiManager) getSystemService(WIFI_SERVICE);
                    wifi = wm != null && wm.isWifiEnabled();
                } catch (Throwable ignored) {
                }

                long free = 0;
                try {
                    free = new StatFs("/data").getAvailableBytes();
                } catch (Throwable ignored) {
                }

                int packages = Installed.parse(Cli.run("pkg-list")).size();
                int services = 0;
                for (String line : Cli.run("service", "list").split("\n")) {
                    if (line.trim().length() > 0) services++;
                }
                boolean usb = StoreActivity.mounts().trim().length() > 0;

                final Snapshot s = new Snapshot(minutes, id, health, wrapper, mounted, farmed, wifi,
                        "on".equals(af.get("usb")), "on".equals(af.get("tcp")), free, packages, services, usb);
                post(g, new Runnable() {
                    public void run() {
                        snap = s;
                        copyBtn.usable(true);
                        show();
                    }
                });
            }
        });
    }

    private void show() {
        List<Row> out = new ArrayList<Row>();
        StringBuilder sb = new StringBuilder();
        if (snap != null) {
            Snapshot s = snap;
            addHead(out, sb, getString(R.string.title));
            add(out, sb, getString(R.string.dev_version), Ui.versionName(this));
            int mins = (int) Math.min(s.minutes, Integer.MAX_VALUE);
            add(out, sb, getString(R.string.dev_boot_row),
                    getResources().getQuantityString(R.plurals.dev_boot, mins, mins, s.bootId));
            add(out, sb, getString(R.string.dev_health_row), healthText(s.health));

            addHead(out, sb, getString(R.string.livepatch));
            add(out, sb, getString(R.string.dev_wrapper), getString(s.wrapper ? R.string.dev_installed : R.string.dev_missing));
            add(out, sb, getString(R.string.dev_outputs_row), getString(R.string.dev_outputs, s.mounted, s.farmed));

            addHead(out, sb, getString(R.string.sec_system));
            add(out, sb, getString(R.string.dev_connections_row), getString(R.string.dev_connections,
                    onOff(s.wifi), onOff(s.adbUsb), onOff(s.adbTcp)));
            add(out, sb, getString(R.string.storage), getString(R.string.dev_storage_format, Jobs.mb(s.free)));
            add(out, sb, getString(R.string.dev_packages_row), getString(R.string.dev_packages, s.packages, s.services));
            add(out, sb, getString(R.string.dev_usb_row),
                    getString(s.usb ? R.string.dev_usb_connected : R.string.dev_usb_none));
        }
        statusText = sb.toString();
        rows.show(out);
    }

    private String healthText(Health.State h) {
        if (h == null) return getString(R.string.dev_unknown);
        if (h.safe > 0) return getString(R.string.dev_health_safe);
        if (!h.services.isEmpty())
            return getString(R.string.health_services).replace("%d", String.valueOf(h.services.size()));
        return getString(R.string.dev_health_ok);
    }

    private String onOff(boolean on) {
        return getString(on ? R.string.dev_on : R.string.dev_off);
    }

    private static void addHead(List<Row> out, StringBuilder sb, String title) {
        out.add(Row.head(title));
        sb.append(title).append('\n');
    }

    private static void add(List<Row> out, StringBuilder sb, String title, String value) {
        out.add(new Row(Row.ROW, "", title, "").value(value, 0));
        sb.append(title).append(": ").append(value).append('\n');
    }

    private void copy() {
        if (statusText == null || statusText.length() == 0) return;
        final String body = statusText;
        copyBtn.usable(false);
        note(null, false, true);
        background(new Runnable() {
            public void run() {
                int fault = 0;
                if (StoreActivity.mounts().trim().length() == 0) {
                    fault = R.string.no_usb;
                } else {
                    try {
                        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
                        File dest = new File("/storage/usb0", "NEMESIS-status-" + stamp + ".txt");
                        FileOutputStream out = new FileOutputStream(dest);
                        try {
                            out.write(body.getBytes("UTF-8"));
                            out.getFD().sync();
                        } finally {
                            out.close();
                        }
                        Cli.run("root", "-c", "sync");
                    } catch (Throwable t) {
                        fault = R.string.dev_status_fail;
                    }
                }
                final int f = fault;
                ui(new Runnable() {
                    public void run() {
                        copyBtn.usable(true);
                        note(getString(f == 0 ? R.string.dev_status_copied : f), f != 0, false);
                    }
                });
            }
        });
    }
}
