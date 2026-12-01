package com.nemesis.manager;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Package Store. Started by a type=list stick (store_mode=usb) or from the main screen.
 *  Exported through the stick flow, so extras never name a path: the list is read
 *  from the mounted stick with usb-info. A stick with one package shows that one. */
public class StoreActivity extends Activity {
    private static final int GREEN = 0xFF6FBF73;
    private static final int YELLOW = 0xFFE3C565;
    private static final int RED = 0xFFD9685F;
    private static final int PLAIN = 0xFFB6C1C8;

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
    private int loadGen;
    private int resolveGen;
    /** "Retrieving data…" until the stick, the catalog and every row's descriptor are in. */
    private boolean usbLoaded;
    private boolean onlineLoaded;
    private boolean resolving;
    /** Opened by a list stick: its popup goes first, and online being down is no news. */
    /** The stick's one package update check, spent on the first load. */
    private boolean usbLaunchCheck;
    private final RowAdapter adapter = new RowAdapter();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.ensureWatchdog();
        if (!Ui.setLayout(this, R.layout.activity_store)) {
            Ui.close(this);
            return;
        }
        Ui.bindTitle(this, R.string.store);
        usbTab = "usb".equals(getIntent().getStringExtra("store_mode"));
        usbLaunchCheck = usbTab;
        click(R.id.btn_updates, new Runnable() {
            public void run() {
                DialogActivity.openPm(StoreActivity.this, null);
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
        if (findViewById(R.id.search) != null) load();
    }

    private void switchTab(boolean usb) {
        usbTab = usb;
        showRows();
    }

    /** The stick answers at once; the portal may take its whole connect timeout. */
    private void load() {
        final int gen = ++loadGen;
        usbLoaded = false;
        onlineLoaded = false;
        refresh();
        new Thread(new Runnable() {
            public void run() {
                Map<String, String> info = Cli.fields(Cli.run("usb-info"));
                final boolean mounted = "1".equals(info.get("mounted"));
                final String root = info.get("root");
                final List<StoreList.Entry> rows = usbRows(info);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (gen != loadGen || isFinishing()) return;
                        usbLoaded = true;
                        usbMounted = mounted;
                        usbOk = !rows.isEmpty();
                        usbRoot = root;
                        usbRows = rows;
                        if (usbTab && !usbOk) usbTab = false;
                        showRows();
                    }
                });
                List<StoreList.Entry> online = null;
                try {
                    online = Portal.catalog(StoreActivity.this);
                } catch (Throwable t) {
                    CrashLog.note("update.log", "catalog: " + t);
                }
                final List<StoreList.Entry> onlineFinal = online;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (gen != loadGen || isFinishing()) return;
                        onlineLoaded = true;
                        onlineOk = onlineFinal != null;
                        onlineRows = onlineOk ? onlineFinal : new ArrayList<StoreList.Entry>();
                        if (!usbTab) {
                            if (!onlineOk && usbOk) usbTab = true;
                            showRows();
                        } else {
                            refresh();
                        }
                    }
                });
                final int count = PkgUpdates.find(StoreActivity.this).updates.size();
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (gen != loadGen || isFinishing()) return;
                        TextView badge = (TextView) findViewById(R.id.updates_badge);
                        badge.setText(String.valueOf(count));
                        badge.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
                        if (usbLaunchCheck && usbOk && count > 0) PkgUpdates.popup(StoreActivity.this, count);
                        usbLaunchCheck = false;
                    }
                });
            }
        }).start();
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
        resolve(++resolveGen, all, usbTab, usbRoot);
    }

    /** Listing uses only the supply data; compatibility comes from each descriptor. */
    private void resolve(final int gen, final List<StoreList.Entry> rows, final boolean usb,
                         final String root) {
        resolving = true;
        new Thread(new Runnable() {
            public void run() {
                for (int i = 0; i < rows.size() && gen == resolveGen; i++) {
                    StoreList.Entry e = rows.get(i);
                    try {
                        if (usb) resolveUsb(e, root);
                        else resolveOnline(StoreActivity.this, e);
                    } catch (Throwable t) {
                        CrashLog.note("update.log", "descriptor " + e.name + ": " + t);
                    }
                }
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (gen != resolveGen || isFinishing()) return;
                        resolving = false;
                        refresh();
                    }
                });
            }
        }).start();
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
        String verdict = Cli.run("compat-check", d.optString("os", "any"), d.optString("models", "any"), e.depends);
        e.compat = StoreList.compatOf(Cli.fields(verdict).get("compat"));
        e.reasons = StoreList.reasons(verdict);
    }

    private static String or(String v, String d) {
        return v == null ? d : v;
    }

    private void refresh() {
        String q = ((EditText) findViewById(R.id.search)).getText().toString();
        boolean loading = (usbTab ? !usbLoaded : !onlineLoaded) || resolving;
        // While loading the list stays empty, so the empty view shows the spinner instead of a half list.
        shown = loading ? new ArrayList<StoreList.Entry>() : StoreList.view(all, q, showAll, byDate, ascending);
        adapter.notifyDataSetChanged();
        tab(R.id.tab_usb, usbTab);
        tab(R.id.tab_online, !usbTab);
        findViewById(R.id.loading_spin).setVisibility(loading ? View.VISIBLE : View.GONE);
        // Why the tab is empty, in place of the old popup.
        ((TextView) findViewById(R.id.empty_text)).setText(loading ? R.string.store_retrieving : usbTab
                ? (usbMounted ? R.string.usb_no_packages : R.string.no_usb)
                : (onlineOk ? R.string.empty_store : R.string.store_offline));
        ((Button) findViewById(R.id.sort_field)).setText(byDate ? R.string.sort_date : R.string.sort_name);
        ((Button) findViewById(R.id.sort_dir)).setText(ascending ? R.string.sort_asc : R.string.sort_desc);
        Button more = (Button) findViewById(R.id.show_all);
        int hidden = StoreList.hiddenCount(all);
        more.setVisibility(hidden > 0 ? View.VISIBLE : View.GONE);
        more.setText(showAll ? getString(R.string.show_full_only)
                : getString(R.string.show_all).replace("%d", String.valueOf(hidden)));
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
            Icons.set((android.widget.ImageView) v.findViewById(R.id.row_icon), e.favicon);
            v.findViewById(R.id.row_installed_col).setVisibility(e.isInstalled ? View.VISIBLE : View.GONE);
            ((TextView) v.findViewById(R.id.row_installed_ver)).setText(e.installed);
            boolean newer = e.isInstalled && UpdateRule.compare(e.version, e.installed) > 0;
            v.findViewById(R.id.row_update_col).setVisibility(newer ? View.VISIBLE : View.GONE);
            ((TextView) v.findViewById(R.id.row_update_ver)).setText(e.version);
            int shade = StoreList.shade(e);
            t.setTextColor(shade == StoreList.FULL ? GREEN : shade == StoreList.PARTIAL ? YELLOW
                    : shade == StoreList.NONE ? RED : PLAIN);
            s.setText(e.legacy ? getString(R.string.legacy_short) + " • " + e.shortDesc : e.shortDesc);
            return v;
        }
    }
}
