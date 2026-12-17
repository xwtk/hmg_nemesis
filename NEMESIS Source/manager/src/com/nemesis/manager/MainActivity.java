package com.nemesis.manager;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final int ACT_STORE = 0;
    private static final int ACT_SETTINGS = 1;
    private static final int ACT_SVC = 2;
    private static final int ACT_LOG = 3;
    private static final int ACT_ENG = 4;
    private static final int ACT_DEALER = 5;
    private static final int ACT_ADB = 6;
    private static final int ACT_WIFI = 7;
    private static final int[] LABELS = {
            R.string.store, R.string.settings, R.string.services,
            R.string.logs, R.string.engineering, R.string.dealer,
            R.string.adb, R.string.wifi,
    };
    private static final int[] ICONS = {
            R.drawable.ic_home_store, R.drawable.ic_home_settings,
            R.drawable.ic_home_services, R.drawable.ic_home_logs, R.drawable.ic_home_engineering,
            R.drawable.ic_home_dealer, R.drawable.ic_home_adb, R.drawable.ic_home_wifi,
    };
    private static final String FLAG_PREFS = "flags";
    private static final String KEY_WIFI_WARNED = "wifi_warned_boot";
    private static final int TILE_CHARS = 26;
    private static final int COLS = 4;
    private static final int ROWS = 2;
    /** dp: the label's drop below Setup's place, clear of the plate (iconCell), and the tile's height with it. */
    private static final int LABEL_GAP = 12, TILE_H = 166 + LABEL_GAP;
    /** dp: the tile image's width, and a label's room either side when its column is narrower. */
    private static final int TILE_W = 204, LABEL_INSET = 10;
    /** sp: the label size, and the least it is made to fit a narrow column. */
    private static final float LABEL_SP = 25, LABEL_MIN_SP = 18;
    private static final String ENG_COMPONENT =
            "com.hkmc.system.app.engineering/.EngineeringModeMainActivity";
    private static final String DEALER_COMPONENT =
            "com.hkmc.system.app.engineering/.DealerModeActivity";

    private static final String WIFI_SETTINGS = "-a android.net.wifi.PICK_WIFI_NETWORK";

    /** Built-in tiles shown: all of LABELS, minus WiFi on a unit without the module. */
    private int builtin = LABELS.length - 1;
    private final Handler handler = new Handler();
    private final ArrayList<TwoLineAdapter.Row> packages = new ArrayList<TwoLineAdapter.Row>();
    /** One adapter for packages, so a reload keeps the list where it is scrolled. */
    private TwoLineAdapter packageList;
    /** User-installed apps shown after the built-in tiles. */
    private ArrayList<TwoLineAdapter.Row> apps = new ArrayList<TwoLineAdapter.Row>();
    /** px: a label's width when its column is narrower than the tile (bindIcons), else 0: the tile's. */
    private int labelW;
    /** sp: the labels' size (bindIcons). */
    private float labelSp = LABEL_SP;
    /** The plain list that stands in for the two columns if the layout fails. */
    private boolean fallback;
    private boolean resumed;
    private final Runnable statusPoll = new Runnable() {
        public void run() {
            if (!resumed) return;
            showStatus();
            handler.postDelayed(this, 1000);
        }
    };
    private final Runnable refront = new Runnable() {
        public void run() {
            // A pause that ended in onResume was our own onNewIntent.
            if (resumed || isFinishing() || !ButtonOpen.take()) return;
            CrashLog.note("press.log", "refront MainActivity");
            Intent i = new Intent(MainActivity.this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            try {
                startActivity(i);
            } catch (Throwable ignored) {
            }
        }
    };

    /** Opened again for the first-start questions (UpdateService) while already running. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null && intent.hasExtra(FirstRun.EXTRA)) FirstRun.next(this);
    }

        /** A tap means the user is here: a later pause is theirs, not Setup's. */
    @Override
    public void onUserInteraction() {
        super.onUserInteraction();
        ButtonOpen.cancel();
    }

    /** Our own popup or screen covering us is not Setup: without this, refront hid the
     *  first-start OTA popup a moment after a button open showed it. */
    @Override
    public void startActivity(Intent intent) {
        ButtonOpen.cancel();
        super.startActivity(intent);
    }

    /** Setup or Navigation covered us right after a button open: come back once. */
    @Override
    protected void onPause() {
        super.onPause();
        resumed = false;
        if (!isFinishing() && ButtonOpen.pending()) handler.postDelayed(refront, 400);
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        if (fallback) return;
        refreshWifiTile();
        reloadPackages();
        reloadApps();
        handler.removeCallbacks(statusPoll);
        handler.post(statusPoll);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(refront);
        handler.removeCallbacks(statusPoll);
        super.onDestroy();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.ensureWatchdog();
        if (hasWifi()) builtin = LABELS.length;
        try {
            if (!Ui.setLayout(this, R.layout.activity_main) || findViewById(R.id.pager) == null) {
                showFallback();
                return;
            }
            Ui.bindTitle(this, R.string.title);
            Ui.showCredit(this);
            bindPackages();
            bindIcons();
            FirstRun.next(this);
        } catch (Throwable t) {
            CrashLog.record(t);
            try {
                showFallback();
            } catch (Throwable ignored) {
            }
        }
    }

    private void showFallback() {
        fallback = true;
        Ui.fallbackShell(this, false, false, false);
        Ui.bindTitle(this, R.string.title);
        Ui.showCredit(this);
        ListView lv = (ListView) findViewById(R.id.list);
        if (lv == null) return;
        ArrayList<TwoLineAdapter.Row> rows = new ArrayList<TwoLineAdapter.Row>();
        for (int i = 0; i < builtin; i++) {
            rows.add(new TwoLineAdapter.Row(getString(LABELS[i]), "", "", false));
        }
        lv.setAdapter(new TwoLineAdapter(this, rows));
        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                onIcon(pos);
            }
        });
    }

    private void bindPackages() {
        ListView lv = (ListView) findViewById(R.id.list);
        lv.setEmptyView(findViewById(R.id.empty));
        findViewById(R.id.pm_status).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                DialogActivity.openPm(MainActivity.this, null);
            }
        });
        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                if (pos < 0 || pos >= packages.size()) return;
                String key = packages.get(pos).key;
                if (key.length() == 0) return;
                Intent i = new Intent(MainActivity.this, PackageActivity.class);
                i.putExtra("nemesis_id", key);
                startActivity(i);
            }
        });
    }

    /** My Packages is Package Manager lite: updates, in progress and interrupted counts. */
    private void showStatus() {
        List<Queue.Job> jobs = Queue.list();
        int active = Queue.count(jobs, true);
        int stopped = Queue.count(jobs, false);
        List<Downloads.Item> dl = Downloads.items(this);
        for (int i = 0; i < dl.size(); i++) {
            Downloads.Item it = dl.get(i);
            if (it.state != Downloads.DL) stopped++;
            else if (!it.done) active++;
        }
        badge(R.id.pm_updates, PkgUpdates.lastCount);
        badge(R.id.pm_progress, active);
        badge(R.id.pm_interrupted, stopped);
    }

    private void badge(int id, int n) {
        TextView t = (TextView) findViewById(id);
        if (t == null) return;
        t.setText(String.valueOf(n));
        t.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
    }

    private void reloadPackages() {
        new Thread(new Runnable() {
            public void run() {
                String out = Cli.run("pkg-list");
                final ArrayList<TwoLineAdapter.Row> next = PackageActivity.parseList(out);
                runOnUiThread(new Runnable() {
                    public void run() {
                        ListView lv = (ListView) findViewById(R.id.list);
                        if (lv == null) return;
                        packages.clear();
                        packages.addAll(next);
                        if (packageList != null) {
                            packageList.notifyDataSetChanged();
                            return;
                        }
                        packageList = new TwoLineAdapter(MainActivity.this, packages, true);
                        lv.setAdapter(packageList);
                    }
                });
                // After the list shows: launcher stubs from a 1.17.3 test build go.
                Stubs.removeAll(getApplicationContext());
            }
        }).start();
    }

    /** Rebuild the grid only when an app was installed or removed. */
    private void reloadApps() {
        new Thread(new Runnable() {
            public void run() {
                final ArrayList<TwoLineAdapter.Row> next = AppList.load(MainActivity.this, false, true);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (keys(next).equals(keys(apps)) || findViewById(R.id.pager) == null) return;
                        apps = next;
                        bindIcons();
                    }
                });
            }
        }).start();
    }

    private static ArrayList<String> keys(ArrayList<TwoLineAdapter.Row> rows) {
        ArrayList<String> k = new ArrayList<String>();
        for (int i = 0; i < rows.size(); i++) k.add(rows.get(i).key);
        return k;
    }

    private void bindIcons() {
        final IconPager pager = (IconPager) findViewById(R.id.pager);
        final LinearLayout dots = (LinearLayout) findViewById(R.id.page_dots);
        pager.clear();
        dots.removeAllViews();
        dots.setVisibility(View.VISIBLE);
        int total = builtin + apps.size();
        // The tiles' pane as activity_main lays it out: two thirds of the screen, beside the package list.
        int pane = (getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 1)) * 2 / 3;
        // Four 204dp tiles fit there on 1920x720; on 1280x720 (8-inch) they don't. Then the pane has
        // three columns, each just wide enough for the labels at full size, and the package list
        // gets the rest of the width.
        int cols = pane >= COLS * Ui.dp(this, TILE_W) ? COLS : COLS - 1;
        int colW = pane / cols;
        if (cols < COLS)
            colW = Math.min(colW, (int) Math.ceil(widestWord(LABEL_SP)) + 2 * Ui.dp(this, LABEL_INSET));
        setPaneWidth(pager, cols < COLS ? cols * colW : 0);
        // A label is as wide as its tile, unless the column is narrower: then it keeps clear of the
        // column's edges and wraps there, at a size where every built-in label's longest word fits.
        labelW = colW >= Ui.dp(this, TILE_W) ? 0 : colW - 2 * Ui.dp(this, LABEL_INSET);
        labelSp = labelW == 0 ? LABEL_SP : fitLabels(labelW);
        int perPage = cols * ROWS;
        int pages = (total + perPage - 1) / perPage;
        for (int pg = 0; pg < pages; pg++) {
            LinearLayout page = new LinearLayout(this);
            page.setOrientation(LinearLayout.VERTICAL);
            page.setGravity(Gravity.CENTER_VERTICAL);
            for (int r = 0; r < ROWS; r++) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                for (int c = 0; c < cols; c++) {
                    int idx = pg * perPage + r * cols + c;
                    View cell = idx < total ? iconCell(idx) : new View(this);
                    row.addView(cell, new LinearLayout.LayoutParams(0,
                            LinearLayout.LayoutParams.MATCH_PARENT, 1));
                }
                // Tile height, not a share of the pane: stretched rows leave a wide gap.
                page.addView(row, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, TILE_H)));
            }
            pager.addPage(page);
        }
        if (pages < 2) {
            dots.setVisibility(View.GONE);
            return;
        }
        for (int i = 0; i < pages; i++) {
            View d = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 12), Ui.dp(this, 12));
            lp.leftMargin = Ui.dp(this, 6);
            lp.rightMargin = Ui.dp(this, 6);
            dots.addView(d, lp);
        }
        showDot(dots, 0);
        pager.setPageListener(new IconPager.PageListener() {
            public void onPage(int page) {
                showDot(dots, page);
            }
        });
    }

    private void showDot(LinearLayout dots, int page) {
        for (int i = 0; i < dots.getChildCount(); i++) {
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(i == page ? 0xFFB6C1C8 : 0xFF3A4347);
            dots.getChildAt(i).setBackgroundDrawable(g);
        }
    }

    /** Stock Setup grid_item geometry: a 66dp icon 34dp from the top and a 25sp white
     *  label of up to two lines. The tile image is 204x166dp, the bitmap's own
     *  306x249px at hdpi; Setup's 186dp squeezes the squircle out of square. Its plate
     *  ends 105dp down, where Setup's label starts (102dp), so the label is lower here
     *  and the tile LABEL_GAP taller, the image kept its own height at the top. */
    private View iconCell(final int idx) {
        LinearLayout slot = new LinearLayout(this);
        slot.setGravity(Gravity.CENTER);
        FrameLayout tile = new FrameLayout(this);
        tile.setBackgroundDrawable(new InsetDrawable(getResources().getDrawable(R.drawable.home_tile),
                0, 0, 0, Ui.dp(this, LABEL_GAP)));
        tile.setPadding(0, 0, 0, 0);
        tile.setClickable(true);
        ImageView icon = new ImageView(this);
        if (idx < builtin) {
            icon.setImageResource(ICONS[idx]);
        } else {
            try {
                icon.setImageDrawable(getPackageManager()
                        .getApplicationIcon(apps.get(idx - builtin).key));
            } catch (Throwable t) {
                icon.setImageDrawable(getPackageManager().getDefaultActivityIcon());
            }
        }
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(
                Ui.dp(this, 66), Ui.dp(this, 66), Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        ip.topMargin = Ui.dp(this, 34);
        tile.addView(icon, ip);
        TextView label = new TextView(this);
        if (idx < builtin) label.setText(LABELS[idx]);
        else label.setText(clipTitle(apps.get(idx - builtin).title));
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setTextSize(labelSp);
        label.setTextColor(0xFFFFFFFF);
        label.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        // Setup uses -10dp line spacing; at 25sp a wrapped "Engineering Menu" then overlaps.
        label.setMaxLines(2);
        // Font padding made two lines taller than the label box, which cut the descenders.
        label.setIncludeFontPadding(false);
        // The unit font's lines are taller than stock; tighten them so line two clears the tile edge.
        label.setLineSpacing(-Ui.dp(this, 3), 1);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                labelW > 0 ? labelW : FrameLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 68),
                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        lp.topMargin = Ui.dp(this, 98 + LABEL_GAP);
        tile.addView(label, lp);
        tile.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                onIcon(idx);
            }
        });
        slot.addView(tile, new LinearLayout.LayoutParams(Ui.dp(this, TILE_W), Ui.dp(this, TILE_H)));
        return slot;
    }

    /** A tile fits two lines of about 14 characters; "Engineering Menu" is 16. */
    private static String clipTitle(String t) {
        return t.length() > TILE_CHARS ? t.substring(0, TILE_CHARS - 1) + "\u2026" : t;
    }

    /** Sets the tiles' pane to w px, the package list taking the rest; 0 keeps activity_main's
     *  two thirds. */
    private void setPaneWidth(View pager, int w) {
        if (!(pager.getParent() instanceof View)) return;
        View pane = (View) pager.getParent();
        if (!(pane.getLayoutParams() instanceof LinearLayout.LayoutParams)) return;
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) pane.getLayoutParams();
        lp.width = w;
        lp.weight = w > 0 ? 0 : 2;
        pane.setLayoutParams(lp);
    }

    /** px: the longest word of the built-in labels at sp, in the unit's own font. Apps' titles
     *  are left out: one long name doesn't shrink every label. */
    private float widestWord(float sp) {
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp,
                getResources().getDisplayMetrics()));
        float widest = 0;
        for (int i = 0; i < builtin; i++)
            for (String word : getString(LABELS[i]).split("\\s+"))
                widest = Math.max(widest, p.measureText(word));
        return widest;
    }

    /** sp: the largest label size, at most LABEL_SP, at which every built-in label's longest
     *  word fits w px, so none breaks mid-word. */
    private float fitLabels(int w) {
        float sp = LABEL_SP;
        while (sp > LABEL_MIN_SP && widestWord(sp) > w) sp--;
        return sp;
    }

    private void onIcon(int idx) {
        if (idx >= builtin) openApp(apps.get(idx - builtin).key);
        else if (idx == ACT_STORE) startActivity(new Intent(this, StoreActivity.class));
        else if (idx == ACT_SETTINGS) startActivity(new Intent(this, SettingsActivity.class));
        else if (idx == ACT_SVC) startActivity(new Intent(this, ServiceActivity.class));
        else if (idx == ACT_LOG) startActivity(new Intent(this, LogActivity.class));
        else if (idx == ACT_ENG) openComponent("-n " + ENG_COMPONENT);
        else if (idx == ACT_DEALER) openComponent("-n " + DEALER_COMPONENT);
        else if (idx == ACT_ADB) startActivity(new Intent(this, AdbActivity.class));
        else if (idx == ACT_WIFI) openWifi();
    }

    /** First press on WiFi while it is off warns that wireless projection needs a reboot afterwards.
     * Shown once per boot: the warning is keyed on the boot token, not a permanent flag. */
    private void openWifi() {
        android.content.SharedPreferences prefs =
                getSharedPreferences(FLAG_PREFS, MODE_PRIVATE);
        String boot = bootToken();
        if (wifiOff() && !boot.equals(prefs.getString(KEY_WIFI_WARNED, ""))) {
            prefs.edit().putString(KEY_WIFI_WARNED, boot).commit();
            Intent i = new Intent(this, DialogActivity.class);
            i.putExtra("nemesis_mode", "wifi_warn");
            startActivity(i);
            return;
        }
        openComponent(WIFI_SETTINGS);
    }

    /** A value that stays fixed within a boot and changes across reboots: the kernel
     * boot_id, falling back to the boot wall-clock if that cannot be read. */
    private String bootToken() {
        try {
            java.io.FileInputStream in = new java.io.FileInputStream("/proc/sys/kernel/random/boot_id");
            try {
                byte[] buf = new byte[64];
                int n = in.read(buf);
                if (n > 0) return new String(buf, 0, n, "UTF-8").trim();
            } finally {
                in.close();
            }
        } catch (Throwable t) {
        }
        return Long.toString(System.currentTimeMillis() - android.os.SystemClock.elapsedRealtime());
    }

    private boolean wifiOff() {
        try {
            android.net.wifi.WifiManager wm = (android.net.wifi.WifiManager) getSystemService(WIFI_SERVICE);
            return wm != null && !wm.isWifiEnabled();
        } catch (Throwable t) {
            return false;
        }
    }

    /** On resume: show the WiFi tile if Wi-Fi turned up since launch (wlan0 came up). Never hides it:
     *  wlan0 goes away when Wi-Fi is turned off, and the tile is how the user turns it back on. */
    private void refreshWifiTile() {
        if (builtin == LABELS.length || !hasWifi()) return;
        builtin = LABELS.length;
        if (findViewById(R.id.pager) != null) bindIcons();
    }

    /** Show WiFi when Android declares any Wi-Fi feature (including stock HMG hotspot/module
     *  features on units that omit android.hardware.wifi.xml) or wlan0 is already up. */
    private boolean hasWifi() {
        android.content.pm.PackageManager pm = getPackageManager();
        return pm.hasSystemFeature("android.hardware.wifi")
                || pm.hasSystemFeature("com.hkmc.software.wifi.module")
                || pm.hasSystemFeature("com.hkmc.software.wifihotspot")
                || new java.io.File("/sys/class/net/wlan0").exists();
    }

    private void openApp(String pkg) {
        try {
            Intent i = AutoLaunch.launchIntent(this, pkg);
            if (i == null) {
                Ui.toast(this, R.string.open_fail);
                return;
            }
            startActivity(i);
        } catch (Throwable t) {
            Ui.toast(this, R.string.open_fail);
        }
    }

    private void openComponent(final String component) {
        new Thread(new Runnable() {
            public void run() {
                // am returns 0 even when there is no such screen; only its text tells.
                Cli.Result r = Cli.exec("root", "-c", "am start " + component);
                if (r.rc == 0 && !("\n" + r.out).contains("\nError: Activity")) return;
                runOnUiThread(new Runnable() {
                    public void run() {
                        Ui.toast(MainActivity.this, R.string.open_fail);
                    }
                });
            }
        }).start();
    }
}
