package com.nemesis.epp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

/**
 * EPP's app, opened by NEMESIS's Launch button. Settings: the features on the left, logging on the
 * right. Status: what is really in (StatusPane). Logs: a viewer (LogPane).
 */
public class MainActivity extends Activity {
    static final int SETTINGS = 0, STATUS = 1, LOGS = 2;
    private Map<String, Boolean> settings;
    private java.util.List<Epp.Switch> switches;
    private volatile boolean busy;
    private StatusPane status;
    private LogPane logs;
    private int tab = -1;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);
        findViewById(R.id.btn_close).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.warning).setVisibility(Epp.preview() ? View.VISIBLE : View.GONE);
        ((Button) findViewById(R.id.btn_export)).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                exportLogs();
            }
        });
        ((Button) findViewById(R.id.btn_delete)).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                deleteLogs();
            }
        });
        status = new StatusPane(this);
        logs = new LogPane(this);
        findViewById(R.id.btn_refresh).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                status.refresh();
            }
        });
        tabButton(R.id.tab_settings, SETTINGS);
        tabButton(R.id.tab_status, STATUS);
        tabButton(R.id.tab_logs, LOGS);
        if (Epp.preview()) previewLog();
    }

    private void tabButton(int id, final int which) {
        findViewById(id).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showTab(which);
            }
        });
    }

    /** the tab last open (kept for the next time, this viewer only) */
    private int savedTab() {
        try {
            return getSharedPreferences("ui", MODE_PRIVATE).getInt("tab", SETTINGS);
        } catch (Exception e) {
            return SETTINGS;
        }
    }

    void showTab(int which) {
        tab = which;
        try {
            getSharedPreferences("ui", MODE_PRIVATE).edit().putInt("tab", which).apply();
        } catch (Exception e) {
            // not kept then
        }
        findViewById(R.id.tab_settings).setSelected(which == SETTINGS);
        findViewById(R.id.tab_status).setSelected(which == STATUS);
        findViewById(R.id.tab_logs).setSelected(which == LOGS);
        findViewById(R.id.pane_settings).setVisibility(which == SETTINGS ? View.VISIBLE : View.GONE);
        findViewById(R.id.pane_status).setVisibility(which == STATUS ? View.VISIBLE : View.GONE);
        findViewById(R.id.pane_logs).setVisibility(which == LOGS ? View.VISIBLE : View.GONE);
        if (which == STATUS) status.refresh();
        logs.show(which == LOGS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        logs.show(false);
    }

    /** a short sample segment, so the Logs tab has something to show on an emulator */
    private void previewLog() {
        File dir = Epp.logsDir(this);
        File[] have = dir.listFiles();
        if (have != null && have.length > 0) return;
        dir.mkdirs();
        String[] l = {
                "11-29 21:32:06.500  1127  1127 I PhoneProjection: [ WirelessPhoneProjectionService ] onWiFiConnectivityAP return",
                "11-29 21:32:10.420  1246  1246 I EPP     : egmp-carplay-ev-routing 0.4.3-ioniq6.15.1 loaded in com.tcc.iap2server",
                "11-29 21:32:10.430  1246  1246 I EPP     : [egmp-carplay-ev-routing] CarPlayEV semantic listener registered",
                "11-29 21:32:10.480  1246  1290 D Iap2Service: onSendConnected result 1, mDeviceSerial C4:16:8F:40:68:05",
                "11-29 21:32:11.390  1219  1219 I CarPlay_: [ b ] IAP2Listener.connected()",
                "11-29 21:32:11.600  1219  1219 I EPP     : CarPlay Ultra 1.2.2 loaded in com.daudio.app.dipo",
                "11-29 21:32:12.480  1219  1219 I TccCarPlay:  [TccCarPlay] TccCarPlay_Start()",
                "11-29 21:32:12.700  1187  1187 W GalReceiver: no Android Auto phone",
                "11-29 21:32:13.100  1219  2201 E TccCarPlay:  [AirPlay] ### sample error line",
                "11-29 21:32:13.900  1219  2201 I TccCarPlay:  CarPlay Ultra: SETUP reply: enabledFeatures [vehicleStateProtocol]",
                "11-29 21:32:14.010  1219  2201 I TccCarPlay:  [TccCarPlayCBSession] CarPlaySessionStarted!!!",
                "11-29 21:32:14.020  1106  1106 I NemWifiAp: access point up (projection)"};
        try {
            java.io.FileOutputStream out = new java.io.FileOutputStream(new File(dir, "seg-000001.log"));
            for (String x : l) out.write((x + "\n").getBytes("UTF-8"));
            out.close();
        } catch (Exception e) {
            // no sample then
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        switches = Epp.switches(this);
        settings = Epp.read(this, switches);
        LinearLayout f = (LinearLayout) findViewById(R.id.features), l = (LinearLayout) findViewById(R.id.logging);
        f.removeAllViews();
        l.removeAllViews();
        // one per installed feature package and add-on (/data/nemesis/epp/switches)
        for (Epp.Switch w : switches) addRow(f, w.key, w.name, w.summary, w.applies);
        if (switches.isEmpty()) {
            TextView none = (TextView) LayoutInflater.from(this).inflate(R.layout.row_note, f, false);
            none.setText(R.string.no_switches);
            f.addView(none);
        }
        addRow(l, Epp.LOGGING, getString(R.string.logging_switch), getString(R.string.logging_sum), "now");
        showLogStatus();
        showTab(tab < 0 ? savedTab() : tab);
    }

    private void addRow(LinearLayout into, final String key, final String title, String sum, final String applies) {
        View row = LayoutInflater.from(this).inflate(R.layout.row_toggle, into, false);
        ((TextView) row.findViewById(R.id.row_title)).setText(title);
        ((TextView) row.findViewById(R.id.row_summary)).setText(sum);
        final ImageView check = (ImageView) row.findViewById(R.id.row_check);
        check.setImageResource(settings.get(key) ? R.drawable.ic_checkbox_on : R.drawable.ic_checkbox_off);
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (!busy) toggle(key, title, applies, check);
            }
        });
        into.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void toggle(final String key, final String title, final String applies, final ImageView check) {
        busy = true;
        final boolean want = !settings.get(key);
        check.setImageResource(want ? R.drawable.ic_checkbox_on : R.drawable.ic_checkbox_off);
        new Thread(new Runnable() {
            public void run() {
                settings.put(key, want);
                boolean ok = Epp.write(MainActivity.this, settings);
                if (ok && Epp.LOGGING.equals(key)) ok = Epp.setLogging(want);
                final boolean saved = ok;
                runOnUiThread(new Runnable() {
                    public void run() {
                        busy = false;
                        if (!saved) {
                            settings.put(key, !want);
                            check.setImageResource(!want ? R.drawable.ic_checkbox_on : R.drawable.ic_checkbox_off);
                            toast(getString(R.string.failed));
                            return;
                        }
                        showLogStatus();
                        if ("now".equals(applies)) toast(getString(R.string.applied));
                        else if ("connect".equals(applies)) toast(getString(R.string.applies_connect));
                        else askRestart(title);
                    }
                });
            }
        }).start();
    }

    /** A switch is read once, when the app it changes starts: offer the restart now. */
    private void askRestart(String title) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.restart_title)
                .setMessage(getString(R.string.restart_msg, title))
                .setPositiveButton(R.string.restart_now, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        new Thread(new Runnable() {
                            public void run() {
                                Epp.reboot();
                            }
                        }).start();
                    }
                })
                .setNegativeButton(R.string.later, null)
                .show();
    }

    private void showLogStatus() {
        File[] files = Epp.logsDir(this).listFiles();
        long size = 0, newest = 0;
        int n = 0;
        if (files != null)
            for (File x : files) {
                if (!x.getName().startsWith("seg-")) continue;
                n++;
                size += x.length();
                newest = Math.max(newest, x.lastModified());
            }
        TextView t = (TextView) findViewById(R.id.log_status);
        t.setText(n == 0 ? getString(R.string.logs_none)
                : getResources().getQuantityString(R.plurals.logs_size, n, mb(size), n,
                        new SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(new Date(newest))));
        findViewById(R.id.btn_export).setEnabled(n > 0);
        findViewById(R.id.btn_delete).setEnabled(n > 0);
    }

    private void exportLogs() {
        if (busy) return;
        busy = true;
        new Thread(new Runnable() {
            public void run() {
                final boolean usb = Epp.usb() != null;
                final String name = usb ? Epp.export(MainActivity.this,
                        new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date())) : null;
                runOnUiThread(new Runnable() {
                    public void run() {
                        busy = false;
                        toast(!usb ? getString(R.string.no_usb)
                                : name == null ? getString(R.string.export_failed) : getString(R.string.exported, name));
                    }
                });
            }
        }).start();
    }

    private void deleteLogs() {
        if (busy) return;
        busy = true;
        new Thread(new Runnable() {
            public void run() {
                Epp.deleteLogs(MainActivity.this, settings.get(Epp.LOGGING));
                runOnUiThread(new Runnable() {
                    public void run() {
                        busy = false;
                        toast(getString(R.string.deleted));
                        showLogStatus();
                    }
                });
            }
        }).start();
    }

    private static String mb(long bytes) {
        return bytes < 1048576 ? (bytes / 1024) + " KB" : String.format(Locale.US, "%.1f MB", bytes / 1048576.0);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }
}
