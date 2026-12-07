package com.nemesis.manager;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.LinearInterpolator;
import android.view.animation.RotateAnimation;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Package Store. Started by a type=list stick (store_mode=usb) or from the main screen.
 *  Exported through the stick flow, so extras never name a path: the list is read
 *  from the mounted stick with usb-info. A stick with one package shows that one. */
public class StoreActivity extends Activity {
    static final int GREEN = 0xFF6FBF73;
    static final int YELLOW = 0xFFE3C565;
    static final int RED = 0xFFD9685F;
    private static final int PLAIN = 0xFFB6C1C8;
    /** dp: a narrower screen is an 8-inch unit's (1280x720 is 853dp wide, 1920x720 is 1280dp). */
    private static final int NARROW_DP = 1000;

    /** The top bar's short form (onCreate). */
    private boolean narrow;
    private boolean usbTab;
    private boolean usbOk;
    private boolean onlineOk;
    /** A stick is mounted, with or without packages. */
    private boolean usbMounted;
    private String usbRoot;
    private List<StoreList.Entry> usbRows = new ArrayList<StoreList.Entry>();
    private List<StoreList.Entry> onlineRows = new ArrayList<StoreList.Entry>();
    private List<StoreList.Entry> all = new ArrayList<StoreList.Entry>();
    private List<StoreList.Entry> shown = new ArrayList<StoreList.Entry>();
    private boolean showAll;
    private boolean byDate = true;
    private boolean ascending;
    private volatile int loadGen;
    /** A load is running: the refresh icon turns. */
    private boolean busy;
    /** A tab shows "Retrieving data…" only until it first has something to say. */
    private boolean usbLoaded;
    private boolean onlineLoaded;
    /** The stick's one package update check, spent on the first load. */
    private boolean usbLaunchCheck;
    private final RowAdapter adapter = new RowAdapter();
    private final Runnable iconIn = new Runnable() {
        public void run() {
            runOnUiThread(new Runnable() {
                public void run() {
                    if (isFinishing()) return;
                    adapter.notifyDataSetChanged();
                    spin();
                }
            });
        }
    };

    /** The last catalog, kept for the life of the process. */
    private static volatile List<StoreList.Entry> cache;
    private static volatile long cachedAt;
    private static final long CACHE_MS = 30 * 60 * 1000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.ensureWatchdog();
        if (!Ui.setLayout(this, R.layout.activity_store)) {
            Ui.close(this);
            return;
        }
        Ui.bindTitle(this, R.string.store);
        // A text button is never narrower than its 138dp background picture. On an 8-inch unit
        // five of those and the two icons fill the bar before the search box gets any room and
        // push Downloads off the end, so there the tabs and the sort buttons are 90dp, and
        // Show all and the sort order have short labels (refresh).
        narrow = getResources().getConfiguration().screenWidthDp < NARROW_DP;
        if (narrow) {
            int[] small = {R.id.tab_usb, R.id.tab_online, R.id.sort_field, R.id.sort_dir};
            for (int i = 0; i < small.length; i++) {
                View b = findViewById(small[i]);
                ViewGroup.LayoutParams lp = b.getLayoutParams();
                lp.width = Ui.dp(this, 90);
                b.setLayoutParams(lp);
            }
        }
        usbTab = "usb".equals(getIntent().getStringExtra("store_mode"));
        usbLaunchCheck = usbTab;
        click(R.id.btn_updates, new Runnable() {
            public void run() {
                DialogActivity.openPm(StoreActivity.this, null);
            }
        });
        click(R.id.btn_refresh, new Runnable() {
            public void run() {
                if (busy) return;
                if (!onlineOk) onlineLoaded = false;
                load(true);
            }
        });
        ListView lv = (ListView) findViewById(R.id.list);
        lv.setAdapter(adapter);
        lv.setEmptyView(findViewById(R.id.empty));
        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                if (pos < shown.size()) open(shown.get(pos));
            }
        });
        click(R.id.tab_usb, new Runnable() {
            public void run() {
                switchTab(true);
            }
        });
        click(R.id.tab_online, new Runnable() {
            public void run() {
                switchTab(false);
            }
        });
        click(R.id.sort_field, new Runnable() {
            public void run() {
                byDate = !byDate;
                refresh();
            }
        });
        click(R.id.sort_dir, new Runnable() {
            public void run() {
                ascending = !ascending;
                refresh();
            }
        });
        click(R.id.show_all, new Runnable() {
            public void run() {
                showAll = !showAll;
                refresh();
            }
        });
        ((EditText) findViewById(R.id.search)).addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            public void afterTextChanged(Editable s) {
                refresh();
            }
        });
    }

    private void click(int id, final Runnable r) {
        findViewById(id).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                r.run();
            }
        });
    }

    /** Back from an install or uninstall popup too: installed state changed. */
    @Override
    protected void onResume() {
        super.onResume();
        if (findViewById(R.id.search) == null) return;
        StoreIcons.changed = iconIn;
        load(false);
    }

    @Override
    protected void onDestroy() {
        loadGen++;
        if (StoreIcons.changed == iconIn) StoreIcons.changed = null;
        super.onDestroy();
    }

    private void switchTab(boolean usb) {
        usbTab = usb;
        showRows();
    }

    /** Shows what is already known at once. The portal is asked only when there is no
     *  catalog yet, the cached one is old, or the user presses refresh. */
    private void load(final boolean force) {
        final int gen = ++loadGen;
        busy = true;
        final List<StoreList.Entry> had = cache == null ? null : StoreList.copy(cache);
        final boolean fetch = force || had == null
                || SystemClock.elapsedRealtime() - cachedAt > CACHE_MS;
        final boolean firstUsb = !usbLoaded;
        if (had != null && !onlineLoaded) {
            onlineLoaded = true;
            onlineOk = true;
            onlineRows = StoreList.copy(had);
        }
        showRows();
        new Thread(new Runnable() {
            public void run() {
                Thread stick = new Thread(new Runnable() {
                    public void run() {
                        loadStick(gen, firstUsb);
                    }
                });
                try {
                    stick.start();
                    List<StoreList.Entry> rows = had;
                    if (rows != null) {
                        applyUnit(rows);
                        // So descriptors filled in below are kept, not asked for again.
                        cache = rows;
                        showOnline(gen, rows);
                    }
                    if (fetch) {
                        try {
                            List<StoreList.Entry> got = Portal.catalog(StoreActivity.this);
                            applyUnit(got);
                            rows = got;
                            cache = got;
                            cachedAt = SystemClock.elapsedRealtime();
                            StoreIcons.retry();
                            showOnline(gen, got);
                        } catch (Throwable t) {
                            CrashLog.note("update.log", "catalog: " + t);
                            if (rows == null) showOnline(gen, null);
                            else if (force) post(gen, new Runnable() {
                                public void run() {
                                    Ui.toast(StoreActivity.this, R.string.store_refresh_failed);
                                }
                            });
                        }
                    }
                    if (rows != null) describe(gen, rows);
                    stick.join();
                } catch (Throwable t) {
                    CrashLog.note("update.log", "store: " + t);
                } finally {
                    // Whatever happened above, the animation ends.
                    post(gen, new Runnable() {
                        public void run() {
                            loaded();
                        }
                    });
                }
            }
        }).start();
    }

    /** On the UI thread, and only while this load is still the current one. */
    private void post(final int gen, final Runnable r) {
        runOnUiThread(new Runnable() {
            public void run() {
                if (gen == loadGen && !isFinishing()) r.run();
            }
        });
    }

    /** The stick: its list first, then what each zip says. */
    private void loadStick(int gen, boolean first) {
        Map<String, String> info = Cli.fields(Cli.run("usb-info"));
        boolean mounted = "1".equals(info.get("mounted"));
        String root = info.get("root");
        List<StoreList.Entry> rows = usbRows(info);
        // A single-package stick has no names until its zip is read.
        if (first && "list".equals(info.get("type"))) showStick(gen, mounted, root, StoreList.copy(rows));
        for (int i = 0; i < rows.size() && gen == loadGen; i++) {
            try {
                resolveUsb(rows.get(i), root);
            } catch (Throwable t) {
                CrashLog.note("update.log", "descriptor " + rows.get(i).name + ": " + t);
            }
        }
        showStick(gen, mounted, root, rows);
    }

    private void showStick(int gen, final boolean mounted, final String root,
                           final List<StoreList.Entry> rows) {
        post(gen, new Runnable() {
            public void run() {
                usbLoaded = true;
                usbMounted = mounted;
                usbOk = !rows.isEmpty();
                usbRoot = root;
                usbRows = rows;
                if (usbTab && !usbOk) usbTab = false;
                showRows();
            }
        });
    }

    /** null: the portal could not be reached and there is nothing cached. */
    private void showOnline(int gen, final List<StoreList.Entry> rows) {
        post(gen, new Runnable() {
            public void run() {
                onlineLoaded = true;
                onlineOk = rows != null;
                onlineRows = onlineOk ? rows : new ArrayList<StoreList.Entry>();
                showRows();
            }
        });
    }

    /** What this unit has installed and can run, for all rows in two kinds of call. */
    private void applyUnit(List<StoreList.Entry> rows) {
        StoreList.applyInstalled(rows, Cli.run("pkg-list"));
        List<StoreList.Entry> known = new ArrayList<StoreList.Entry>();
        for (int i = 0; i < rows.size(); i++) {
            if (!rows.get(i).needsDescriptor) known.add(rows.get(i));
        }
        if (known.isEmpty()) return;
        // One file per call: the online list and the stick's may be checked at the same time.
        File f = new File(getCacheDir(), "compat-" + Thread.currentThread().getId() + ".txt");
        try {
            FileOutputStream out = new FileOutputStream(f);
            try {
                out.write(StoreList.batchText(known).getBytes("UTF-8"));
            } finally {
                out.close();
            }
            f.setReadable(true, false);
            Cli.Result r = Cli.exec("compat-batch", "-f", f.getPath());
            if (r.rc != 0) CrashLog.note("update.log", "compat-batch rc=" + r.rc + " " + Queue.lastLine(r.out));
            StoreList.applyVerdicts(known, r.out);
        } catch (Throwable t) {
            CrashLog.note("update.log", "compat-batch: " + t);
        } finally {
            f.delete();
        }
    }

    /** A server whose catalog has no "depends": each verdict needs that package's own
     *  descriptor, filled in while the list is already up. */
    private void describe(int gen, List<StoreList.Entry> rows) {
        int failures = 0;
        for (int i = 0; i < rows.size() && failures < 3 && gen == loadGen; i++) {
            StoreList.Entry e = rows.get(i);
            if (!e.needsDescriptor) continue;
            try {
                resolveOnline(this, e);
                failures = 0;
            } catch (Throwable t) {
                failures++;
                CrashLog.note("update.log", "descriptor " + e.name + ": " + t);
            }
            post(gen, new Runnable() {
                public void run() {
                    refresh();
                }
            });
        }
    }

    private void loaded() {
        busy = false;
        if (!usbTab && !onlineOk && usbOk) usbTab = true;
        List<StoreList.Entry> both = new ArrayList<StoreList.Entry>(usbRows);
        both.addAll(onlineRows);
        int count = StoreList.updates(both).size();
        PkgUpdates.lastCount = count;
        TextView badge = (TextView) findViewById(R.id.updates_badge);
        badge.setText(String.valueOf(count));
        badge.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
        if (usbLaunchCheck && usbOk && count > 0) PkgUpdates.popup(this, count);
        usbLaunchCheck = false;
        showRows();
    }

    private void spin() {
        View icon = findViewById(R.id.refresh_icon);
        if (!busy && StoreIcons.pending() == 0) {
            icon.clearAnimation();
        } else if (icon.getAnimation() == null) {
            RotateAnimation turn = new RotateAnimation(0, 360,
                    Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
            turn.setDuration(900);
            turn.setInterpolator(new LinearInterpolator());
            turn.setRepeatCount(Animation.INFINITE);
            icon.startAnimation(turn);
        }
    }

    /** A list stick's rows, or the one package of a single-package stick. */
    static List<StoreList.Entry> usbRows(Map<String, String> info) {
        String type = info.get("type");
        if ("list".equals(type)) return StoreList.parseList(Cli.run("usb-info", "--list"));
        List<StoreList.Entry> one = new ArrayList<StoreList.Entry>();
        String root = info.get("root"), path = info.get("path");
        if (type == null || !type.contains("install") || root == null || path == null
                || !path.startsWith(root + "/")) return one;
        StoreList.Entry e = new StoreList.Entry();
        e.path = path.substring(root.length() + 1);
        one.add(e);
        return one;
    }

    private void showRows() {
        all = usbTab ? usbRows : onlineRows;
        refresh();
    }

    static void resolveUsb(StoreList.Entry e, String root) {
        e.localZip = root + "/" + e.path;
        Cli.Result r = Cli.exec("pkg-info", e.localZip);
        if (r.rc != 0) {
            e.compat = StoreList.NONE;
            return;
        }
        Map<String, String> m = Cli.fields(r.out);
        e.id = or(m.get("id"), "");
        e.version = or(m.get("package-version"), "");
        e.isInstalled = "1".equals(m.get("installed"));
        e.installed = or(m.get("installed-version"), "");
        e.locked = "1".equals(m.get("locked"));
        e.compat = StoreList.compatOf(m.get("compat"));
        e.legacy = StoreList.isLegacy(m.get("version"));
        e.detailedDesc = PackageActivity.unescape(or(m.get("detailed-desc"), ""));
        e.changelog = PackageActivity.unescape(or(m.get("changelog"), ""));
        e.depends = or(m.get("depends"), "");
        e.reasons = StoreList.reasons(r.out);
        // A single-package stick has no list to name it: the zip does.
        if (e.name.length() == 0) e.name = or(m.get("name"), e.id);
        if (e.shortDesc.length() == 0) e.shortDesc = PackageActivity.unescape(or(m.get("short-desc"), ""));
        e.favicon = or(m.get("favicon"), "");
        Icons.remember(e.id, e.favicon);
    }

    static void resolveOnline(Context ctx, StoreList.Entry e) throws Exception {
        // Local state first: an installed package can still be removed when the portal is out of reach.
        Map<String, String> m = Cli.fields(Cli.run("pkg-info", e.id));
        e.isInstalled = "1".equals(m.get("installed"));
        e.installed = or(m.get("installed-version"), "");
        e.locked = "1".equals(m.get("locked"));
        // The installed copy's own text, for when the portal cannot be reached.
        if (e.isInstalled) e.detailedDesc = PackageActivity.unescape(or(m.get("detailed-desc"), ""));
        JSONObject d = Portal.descriptor(ctx, e.id);
        e.version = d.optString("package-version", "");
        e.url = d.optString("url", "");
        e.sha256 = d.optString("sha256", "");
        e.size = d.optLong("size", -1);
        e.legacy = StoreList.isLegacy(d.optString("descriptor", ""));
        String more = d.optString("detailed-desc", "");
        if (more.length() > 0) e.detailedDesc = more;
        e.changelog = d.optString("changelog", "");
        e.depends = d.optString("depends", "");
        if (e.name.length() == 0) e.name = d.optString("name", e.id);
        e.os = d.optString("os", "any");
        e.models = d.optString("models", "any");
        String verdict = Cli.run("compat-check", e.os, e.models, e.depends);
        e.compat = StoreList.compatOf(Cli.fields(verdict).get("compat"));
        e.reasons = StoreList.reasons(verdict);
        e.needsDescriptor = false;
    }

    private static String or(String v, String d) {
        return v == null ? d : v;
    }

    private void refresh() {
        String q = ((EditText) findViewById(R.id.search)).getText().toString();
        boolean loading = usbTab ? !usbLoaded : !onlineLoaded;
        shown = StoreList.view(all, q, showAll, byDate, ascending);
        spin();
        adapter.notifyDataSetChanged();
        tab(R.id.tab_usb, usbTab);
        tab(R.id.tab_online, !usbTab);
        findViewById(R.id.loading_spin).setVisibility(loading ? View.VISIBLE : View.GONE);
        // Why the tab is empty, in place of the old popup.
        ((TextView) findViewById(R.id.empty_text)).setText(loading ? R.string.store_retrieving : usbTab
                ? (usbMounted ? R.string.usb_no_packages : R.string.no_usb)
                : (onlineOk ? R.string.empty_store : R.string.store_offline));
        ((Button) findViewById(R.id.sort_field)).setText(byDate ? R.string.sort_date : R.string.sort_name);
        ((Button) findViewById(R.id.sort_dir)).setText(narrow ? (ascending ? R.string.sort_asc_short : R.string.sort_desc_short)
                : ascending ? R.string.sort_asc : R.string.sort_desc);
        Button more = (Button) findViewById(R.id.show_all);
        int hidden = StoreList.hiddenCount(all);
        more.setVisibility(hidden > 0 ? View.VISIBLE : View.GONE);
        more.setText(showAll ? getString(narrow ? R.string.show_full_only_short : R.string.show_full_only)
                : getString(narrow ? R.string.show_all_short : R.string.show_all).replace("%d", String.valueOf(hidden)));
    }

    private void tab(int id, boolean on) {
        ((Button) findViewById(id)).setTextColor(on ? 0xFFFFFFFF : 0xFF62797F);
    }

    private void open(StoreList.Entry e) {
        Intent i = new Intent(this, StoreDetailActivity.class);
        i.putExtra("store_id", e.id);
        i.putExtra("store_name", e.name);
        i.putExtra("store_short", e.shortDesc);
        i.putExtra("store_published", e.published);
        i.putExtra("store_changelog", e.changelog);
        i.putExtra("store_version", e.version);
        if (usbTab) {
            i.putExtra("store_root", usbRoot);
            i.putExtra("store_path", e.path);
        }
        startActivity(i);
    }

    /** The details page for a resolved row, from outside the Store: a stick row has its zip set. */
    static Intent detailIntent(Context c, StoreList.Entry e) {
        Intent i = new Intent(c, StoreDetailActivity.class);
        i.putExtra("store_id", e.id);
        i.putExtra("store_name", e.name);
        i.putExtra("store_short", e.shortDesc);
        i.putExtra("store_published", e.published);
        i.putExtra("store_changelog", e.changelog);
        i.putExtra("store_version", e.version);
        String tail = "/" + e.path;
        if (e.localZip.length() > tail.length() && e.localZip.endsWith(tail)) {
            i.putExtra("store_root", e.localZip.substring(0, e.localZip.length() - tail.length()));
            i.putExtra("store_path", e.path);
        }
        return i;
    }

    private final class RowAdapter extends BaseAdapter {
        public int getCount() {
            return shown.size();
        }

        public Object getItem(int pos) {
            return shown.get(pos);
        }

        public long getItemId(int pos) {
            return pos;
        }

        public View getView(int pos, View convert, ViewGroup parent) {
            View v = convert != null ? convert
                    : LayoutInflater.from(StoreActivity.this).inflate(R.layout.store_row, parent, false);
            StoreList.Entry e = shown.get(pos);
            TextView t = (TextView) v.findViewById(R.id.row_title);
            TextView s = (TextView) v.findViewById(R.id.row_summary);
            t.setText(e.name);
            String icon = e.favicon;
            if (icon.length() == 0 && e.iconUrl.length() > 0) {
                File f = StoreIcons.file(StoreActivity.this, e.iconUrl);
                if (f.isFile()) {
                    icon = f.getPath();
                } else {
                    StoreIcons.want(getApplicationContext(), e.iconUrl);
                    spin();
                }
            }
            // Either source: the details page asks for it by id.
            Icons.remember(e.id, icon);
            Icons.set((android.widget.ImageView) v.findViewById(R.id.row_icon), icon);
            v.findViewById(R.id.row_installed_col).setVisibility(e.isInstalled ? View.VISIBLE : View.GONE);
            ((TextView) v.findViewById(R.id.row_installed_ver)).setText(e.installed);
            boolean newer = e.isInstalled && UpdateRule.compare(e.version, e.installed) > 0;
            v.findViewById(R.id.row_update_col).setVisibility(newer ? View.VISIBLE : View.GONE);
            ((TextView) v.findViewById(R.id.row_update_ver)).setText(e.version);
            TextView ver = (TextView) v.findViewById(R.id.row_version);
            ver.setText(e.version);
            ver.setVisibility(!e.isInstalled && e.version.length() > 0 ? View.VISIBLE : View.GONE);
            int shade = StoreList.shade(e);
            t.setTextColor(shade == StoreList.FULL ? GREEN : shade == StoreList.PARTIAL ? YELLOW
                    : shade == StoreList.NONE ? RED : PLAIN);
            s.setText(e.legacy ? getString(R.string.legacy_short) + " • " + e.shortDesc : e.shortDesc);
            return v;
        }
    }
}
