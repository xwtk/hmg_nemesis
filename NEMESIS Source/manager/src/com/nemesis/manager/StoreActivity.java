package com.nemesis.manager;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The Store. Started by a type=list stick (store_mode=usb) or from the main screen.
 *  Exported through the stick flow, so extras never name a path: the list is read
 *  from the mounted stick with usb-info. A stick with one package shows that one. */
public class StoreActivity extends Activity {
    static final int GREEN = 0xFF6FBF73;
    static final int YELLOW = 0xFFE3C565;
    static final int RED = 0xFFD9685F;
    /** dp: a narrower screen is an 8-inch unit's (1280x720 is 853dp wide, 1920x720 is 1280dp). */
    private static final int NARROW_DP = 1000;
    private static final int POLL_MS = 700;

    /** A section heading in the list: Installed (with Update all), Available. */
    private static final class Section {
        CharSequence title;
        /** Installed with packages it can hide: the heading shows Show all or Show less. */
        boolean toggles;
        /** Updates not already downloading or installing: Update all shows for two or more. */
        int updates;
    }

    /** What is happening to a package now: downloading, waiting, installing. pct: -2 no bar, -1 sweep. */
    static final class Work {
        String text = "";
        int pct = -2;
    }

    /** The top bar's short form (onCreate). */
    private boolean narrow;
    private boolean usbTab;
    private boolean usbOk;
    private boolean onlineOk;
    /** The last catalog fetch failed: the refresh button shows No Connection until one works. */
    private boolean offline;
    /** A stick is mounted, with or without packages. */
    private boolean usbMounted;
    private String usbRoot;
    private List<StoreList.Entry> usbRows = new ArrayList<StoreList.Entry>();
    private List<StoreList.Entry> onlineRows = new ArrayList<StoreList.Entry>();
    private List<StoreList.Entry> all = new ArrayList<StoreList.Entry>();
    private List<StoreList.Entry> shown = new ArrayList<StoreList.Entry>();
    /** shown, cut into sections: Section and StoreList.Entry objects. */
    private List<Object> items = new ArrayList<Object>();
    /** id to what is happening to it, from the downloads and the install queue. */
    private Map<String, Work> working = new HashMap<String, Work>();
    private final Handler handler = new Handler();
    private boolean polling;
    private boolean reloadAfter;
    private boolean showAll;
    /** The empty list is offering to show the hidden rows that match (refresh). */
    private boolean emptyOffer;
    /** Newest first, or A to Z. */
    private boolean byDate = true;
    private volatile int loadGen;
    /** A load is running: the refresh icon turns. */
    private boolean busy;
    /** Catalog fetches still asking the portal, whichever load started them (a load that only
     *  redraws from the cache starts none). UI thread only. */
    private int fetches;
    /** A tab shows "Loading…" only until it first has something to say. */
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
        // those and the refresh icon leave the search box little room, so there the tabs and the
        // sort button are 90dp.
        narrow = getResources().getConfiguration().screenWidthDp < NARROW_DP;
        if (narrow) {
            int[] small = {R.id.tab_usb, R.id.tab_online, R.id.sort_field};
            for (int i = 0; i < small.length; i++) {
                View b = findViewById(small[i]);
                ViewGroup.LayoutParams lp = b.getLayoutParams();
                lp.width = Ui.dp(this, 90);
                b.setLayoutParams(lp);
            }
        }
        usbTab = "usb".equals(getIntent().getStringExtra("store_mode"));
        usbLaunchCheck = usbTab;
        click(R.id.btn_refresh, new Runnable() {
            public void run() {
                // Only a fetch already under way makes a tap pointless; a load that only redraws
                // from the cache is replaced by this one.
                if (fetches > 0) return;
                if (!onlineOk) onlineLoaded = false;
                load(true);
            }
        });
        ListView lv = (ListView) findViewById(R.id.list);
        lv.setAdapter(adapter);
        lv.setEmptyView(findViewById(R.id.empty));
        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                if (pos >= items.size()) return;
                Object o = items.get(pos);
                if (o instanceof StoreList.Entry) open((StoreList.Entry) o);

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
        click(R.id.search_clear, new Runnable() {
            public void run() {
                ((EditText) findViewById(R.id.search)).setText("");
            }
        });
        // "No compatible packages found. Tap to show N…": the empty list's own way out.
        click(R.id.empty_text, new Runnable() {
            public void run() {
                if (!emptyOffer) return;
                showAll = true;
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
        polling = true;
        handler.removeCallbacks(poll);
        handler.post(poll);
    }

    @Override
    protected void onPause() {
        polling = false;
        handler.removeCallbacks(poll);
        super.onPause();
    }

    /** Rows of packages on their way in or out show it; one that just finished is read again. */
    private final Runnable poll = new Runnable() {
        public void run() {
            if (!polling || isFinishing()) return;
            Map<String, Work> now = readWorking(StoreActivity.this);
            boolean left = false;
            for (String id : working.keySet()) if (!now.containsKey(id)) left = true;
            boolean changed = !sig(now).equals(sig(working));
            working = now;
            // A load already running may have read pkg-list before the install ended: load again after it.
            if (left && busy) reloadAfter = true;
            if (left && !busy) load(false);
            else if (changed) refresh();
            handler.postDelayed(this, POLL_MS);
        }
    };

    private static String sig(Map<String, Work> m) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Work> e : new java.util.TreeMap<String, Work>(m).entrySet())
            sb.append(e.getKey()).append('\t').append(e.getValue().text).append('\t').append(e.getValue().pct).append('\n');
        return sb.toString();
    }

    /** Packages on their way in or out, by id: the Store's rows and a package's page show them. */
    static Map<String, Work> readWorking(android.content.Context c) {
        Map<String, Work> m = new HashMap<String, Work>();
        try {
            for (Downloads.Item it : Downloads.items(c)) {
                if (it.state != Downloads.DL) continue; // failed or waiting on the user: Package Manager says why
                Work w = new Work();
                if (it.done) {
                    w.text = c.getString(R.string.queued);
                } else if (!it.started) {
                    w.text = c.getString(R.string.waiting_download);
                } else {
                    long cur = it.prog[0], max = it.prog[1];
                    w.pct = max > 0 ? (int) Math.min(100, cur * 100 / max) : -1;
                    String eta = max > 0 ? Eta.download(c, it.group + "-" + it.idx, cur, max) : null;
                    w.text = Eta.join(NowLine.strip(c.getString(R.string.downloading)) + (max > 0 ? " " + w.pct + "%" : ""), eta);
                }
                m.put(it.id, w);
            }
            for (Queue.Job j : Queue.list()) {
                if (!j.active() || "repair".equals(j.action)) continue;
                Work w = new Work();
                boolean un = "uninstall".equals(j.action);
                if ("running".equals(j.state)) {
                    w.pct = NowLine.percent(Queue.firstLine(new File(Queue.SESSION, "ui.progress")));
                    String eta = Eta.job(c, new File(Queue.SESSION), "job:" + j.seq);
                    w.text = Eta.join(NowLine.strip(c.getString(un ? R.string.uninstalling : R.string.installing))
                            + (w.pct >= 0 ? " " + w.pct + "%" : ""), eta);
                } else {
                    w.text = c.getString(un ? R.string.queued_uninstall : R.string.queued);
                }
                m.put(j.id, w);
            }
        } catch (Throwable t) {
            CrashLog.note("update.log", "store status: " + t);
        }
        return m;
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
        final List<StoreList.Entry> from = cache;
        final List<StoreList.Entry> had = from == null ? null : StoreList.copy(from);
        // One fetch at a time: a load started while one runs draws the cache and leaves the
        // answer to it (fetched() redraws), so two can't disagree about being offline.
        final boolean fetch = fetches == 0 && (force || had == null
                || SystemClock.elapsedRealtime() - cachedAt > CACHE_MS);
        if (fetch) fetches++;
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
                boolean ok = false;
                try {
                    stick.start();
                    List<StoreList.Entry> rows = had;
                    if (rows != null) {
                        applyUnit(rows);
                        // So descriptors filled in below are kept, not asked for again; unless a
                        // fetch has put a newer catalog there since this load copied it.
                        synchronized (StoreActivity.class) {
                            if (cache == from) cache = rows;
                        }
                        showOnline(gen, rows);
                    }
                    if (fetch) {
                        try {
                            List<StoreList.Entry> got = Portal.catalog(StoreActivity.this);
                            applyUnit(got);
                            rows = got;
                            synchronized (StoreActivity.class) {
                                cache = got;
                                cachedAt = SystemClock.elapsedRealtime();
                            }
                            ok = true;
                            StoreIcons.retry();
                            showOnline(gen, got);
                        } catch (Throwable t) {
                            CrashLog.note("update.log", "catalog: " + t);
                            if (rows == null) showOnline(gen, null);
                        }
                    }
                    if (rows != null) describe(gen, rows);
                    stick.join();
                } catch (Throwable t) {
                    CrashLog.note("update.log", "store: " + t);
                } finally {
                    // Once per fetch, whatever threw above, so a tap can always retry.
                    if (fetch) fetched(gen, ok);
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

    /** A fetch's answer counts even if a newer load has started since: that one did not ask. */
    private void fetched(final int gen, final boolean ok) {
        runOnUiThread(new Runnable() {
            public void run() {
                fetches--;
                offline = !ok;
                if (isFinishing() || isDestroyed()) return;
                spin();
                // Superseded either way: the newer load didn't fetch while this one ran, so it
                // shows only what was cached then, or nothing on a first open. Draw again (a failed
                // one asks once more, as the current load, which then shows offline).
                if (gen != loadGen) {
                    if (busy) reloadAfter = true;
                    else load(false);
                }
            }
        });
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
        if (reloadAfter) {
            reloadAfter = false;
            load(false);
            return;
        }
        if (!usbTab && !onlineOk && usbOk) usbTab = true;
        List<StoreList.Entry> both = new ArrayList<StoreList.Entry>(usbRows);
        both.addAll(onlineRows);
        int count = StoreList.updates(both).size();
        PkgUpdates.lastCount = count;
        if (usbLaunchCheck && usbOk && count > 0) PkgUpdates.popup(this, count);
        usbLaunchCheck = false;
        showRows();
    }

    private void spin() {
        android.widget.ImageView icon = (android.widget.ImageView) findViewById(R.id.refresh_icon);
        // Offline and not asking the portal: a no-internet icon (signal bars with a warning
        // triangle) in place of the refresh arrow. A load that only redraws from the cache keeps
        // it, so it doesn't flicker.
        boolean warn = offline && fetches == 0;
        if (warn != (icon.getTag() != null)) {
            icon.setTag(warn ? Boolean.TRUE : null);
            icon.clearAnimation();
            if (warn) icon.setImageDrawable(new NoNetDrawable(0xFF8A969B, YELLOW, 0xFF1A1C1D));
            else icon.setImageResource(R.drawable.ic_refresh);
            findViewById(R.id.btn_refresh).setContentDescription(getString(warn ? R.string.no_connection : R.string.refresh));
        }
        if (warn || !busy && fetches == 0 && StoreIcons.pending() == 0) {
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
        shown = StoreList.view(all, q, showAll, byDate, !byDate);
        items = sections(shown, q.trim().length() > 0);
        spin();
        adapter.notifyDataSetChanged();
        tab(R.id.tab_usb, usbTab, R.string.tab_usb, usbLoaded && usbOk ? usbRows.size() : 0);
        // The tabs show only when there is a choice: a stick with packages.
        int tabs = usbOk || usbTab ? View.VISIBLE : View.GONE;
        findViewById(R.id.tab_usb).setVisibility(tabs);
        findViewById(R.id.tab_online).setVisibility(tabs);
        tab(R.id.tab_online, !usbTab, R.string.tab_online, onlineLoaded && onlineOk ? onlineRows.size() : 0);
        findViewById(R.id.search_clear).setVisibility(q.length() > 0 ? View.VISIBLE : View.GONE);
        findViewById(R.id.loading_spin).setVisibility(loading ? View.VISIBLE : View.GONE);
        // Why the tab is empty, in place of the old popup.
        TextView empty = (TextView) findViewById(R.id.empty_text);
        // Nothing compatible matches, but hidden rows do: say so and offer them.
        int held = loading || showAll || !shown.isEmpty() ? 0 : StoreList.view(all, q, true, byDate, !byDate).size();
        emptyOffer = held > 0;
        empty.setClickable(emptyOffer);
        if (emptyOffer) {
            empty.setText(held == 1 ? getString(R.string.empty_hidden_one)
                    : getString(R.string.empty_hidden).replace("%d", String.valueOf(held)));
        } else {
            empty.setText(loading ? R.string.store_retrieving : usbTab
                    ? (usbMounted ? R.string.usb_no_packages : R.string.no_usb)
                    : (onlineOk ? R.string.empty_store : R.string.store_offline));
        }
        ((Button) findViewById(R.id.sort_field)).setText(byDate ? R.string.sort_date : R.string.sort_name);
        Button more = (Button) findViewById(R.id.show_all);
        int hidden = StoreList.hiddenCount(all);
        more.setVisibility(hidden > 0 ? View.VISIBLE : View.GONE);
        // The filter in force, as the sort button beside it shows the order in force.
        more.setText(showAll ? R.string.show_all : R.string.show_full_only);
    }

    private void tab(int id, boolean on, int label, int count) {
        Button b = (Button) findViewById(id);
        b.setTextColor(on ? 0xFFFFFFFF : 0xFF62797F);
        // An 8-inch unit's 90dp tab has no room for the count.
        b.setText(count > 0 && !narrow ? getString(R.string.tab_count).replace("%s", getString(label))
                .replace("%d", String.valueOf(count)) : getString(label));
    }

    /** Installed shows all its packages; folded, only the ones with an update or under way. */
    private boolean installedOpen;

    /** Installed, with the ones that have an update at its top, then Available, each in the
     *  chosen order. Installed folds the rest behind Show all on its heading, except while searching; Available
     *  gets a heading only when Installed is there too. */
    private List<Object> sections(List<StoreList.Entry> rows, boolean searching) {
        List<StoreList.Entry> have = new ArrayList<StoreList.Entry>(), rest = new ArrayList<StoreList.Entry>();
        int ups = 0;
        for (int i = 0; i < rows.size(); i++) {
            StoreList.Entry e = rows.get(i);
            if (StoreList.isUpdate(e)) have.add(ups++, e);
            else (e.isInstalled ? have : rest).add(e);
        }
        Section s = new Section();
        SpannableStringBuilder t = new SpannableStringBuilder(
                getString(R.string.sec_store_installed).replace("%d", String.valueOf(have.size())));
        if (ups > 0) {
            // How many of them have an update, in the accent colour beside the count.
            int at = t.length() + 2;
            t.append("  ").append(ups == 1 ? getString(R.string.updates_available_one)
                    : getString(R.string.updates_available).replace("%d", String.valueOf(ups)));
            t.setSpan(new ForegroundColorSpan(getResources().getColor(R.color.installed_mark)), at, t.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        s.title = t;
        if (ups > 0) {
            // Update all counts what it will take: both tabs, the same rule as PkgUpdates, nothing on its way in.
            List<StoreList.Entry> both = new ArrayList<StoreList.Entry>(usbRows);
            both.addAll(onlineRows);
            List<StoreList.Entry> able = StoreList.updates(both);
            java.util.Set<String> onWay = Downloads.busy(this);
            for (int i = 0; i < able.size(); i++) if (!onWay.contains(able.get(i).id)) s.updates++;
        }
        List<Object> out = new ArrayList<Object>();
        if (!have.isEmpty()) {
            out.add(s);
            s.toggles = !searching && have.size() > ups;
            for (int i = 0; i < have.size(); i++) {
                StoreList.Entry e = have.get(i);
                if (searching || installedOpen || i < ups || working.get(e.id) != null) out.add(e);
            }
        }
        if (!rest.isEmpty()) {
            if (!have.isEmpty()) out.add(section(R.string.sec_store_available));
            out.addAll(rest);
        }
        return out;
    }

    private Section section(int title) {
        Section s = new Section();
        s.title = getString(title);
        return s;
    }

    /** Install or Update from the row. An online row gets its descriptor first, as its page would. */
    private void installFrom(final StoreList.Entry e) {
        if (e.localZip.length() > 0 || e.url.length() > 0) {
            startActivity(StoreDetailActivity.installIntent(this, e));
            return;
        }
        final StoreList.Entry c = e.copy();
        new Thread(new Runnable() {
            public void run() {
                boolean ok;
                try {
                    resolveOnline(StoreActivity.this, c);
                    ok = c.url.length() > 0 && c.compat != StoreList.UNKNOWN;
                } catch (Throwable t) {
                    CrashLog.note("update.log", "descriptor " + c.name + ": " + t);
                    ok = false;
                }
                final boolean good = ok;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isFinishing()) return;
                        if (good) startActivity(StoreDetailActivity.installIntent(StoreActivity.this, c));
                        else open(e);
                    }
                });
            }
        }).start();
    }

    private static String mb(long bytes) {
        return String.format(java.util.Locale.US, bytes < 1048576 ? "%.0f KB" : "%.1f MB",
                bytes < 1048576 ? Math.max(1, bytes / 1024.0) : bytes / 1048576.0);
    }

    /** The coloured words before the description when the unit does not fully match, or null. */
    private String compatLabel(StoreList.Entry e) {
        int shade = StoreList.shade(e);
        if (shade == StoreList.NONE) return getString(R.string.compat_none);
        if (shade != StoreList.PARTIAL) return null;
        return e.legacy && e.compat == StoreList.FULL ? getString(R.string.legacy_short) : getString(R.string.compat_partial);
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
            return items.size();
        }

        public Object getItem(int pos) {
            return items.get(pos);
        }

        public long getItemId(int pos) {
            return pos;
        }

        @Override
        public int getViewTypeCount() {
            return 2;
        }

        @Override
        public int getItemViewType(int pos) {
            Object o = items.get(pos);
            return o instanceof Section ? 0 : 1;
        }

        @Override
        public boolean isEnabled(int pos) {
            return !(items.get(pos) instanceof Section);
        }

        public View getView(int pos, View convert, ViewGroup parent) {
            LayoutInflater inf = LayoutInflater.from(StoreActivity.this);
            Object o = items.get(pos);
            if (o instanceof Section) {
                final Section sec = (Section) o;
                View v = convert != null ? convert : inf.inflate(R.layout.store_header, parent, false);
                ((TextView) v.findViewById(R.id.row_title)).setText(sec.title);
                TextView tog = (TextView) v.findViewById(R.id.row_toggle);
                tog.setVisibility(sec.toggles ? View.VISIBLE : View.GONE);
                if (sec.toggles) {
                    tog.setText(installedOpen ? R.string.installed_less : R.string.installed_more);
                    ChevronDrawable d = new ChevronDrawable(0xFFB6C1C8);
                    int cs = Ui.dp(StoreActivity.this, 22);
                    d.setBounds(0, 0, cs, cs);
                    d.setOpen(installedOpen);
                    tog.setCompoundDrawables(null, null, d, null);
                    tog.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View b) {
                            installedOpen = !installedOpen;
                            refresh();
                        }
                    });
                }
                Button all = (Button) v.findViewById(R.id.row_action);
                all.setVisibility(sec.updates > 1 ? View.VISIBLE : View.GONE);
                all.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View b) {
                        startActivity(DialogActivity.updateAllIntent(StoreActivity.this, sec.updates));
                    }
                });
                return v;
            }
            final StoreList.Entry e = (StoreList.Entry) o;
            View v = convert != null ? convert : inf.inflate(R.layout.store_row, parent, false);
            ((TextView) v.findViewById(R.id.row_title)).setText(e.name);
            Icons.set((android.widget.ImageView) v.findViewById(R.id.row_icon), iconOf(e));

            Work w = working.get(e.id);
            TextView s = (TextView) v.findViewById(R.id.row_summary);
            SweepBar bar = (SweepBar) v.findViewById(R.id.row_bar);
            if (w != null) {
                s.setText(w.text);
                bar.setVisibility(w.pct == -2 ? View.GONE : View.VISIBLE);
                bar.setPct(w.pct);
            } else {
                bar.setVisibility(View.GONE);
                String label = compatLabel(e);
                if (label == null) {
                    s.setText(e.shortDesc);
                } else {
                    SpannableStringBuilder sb = new SpannableStringBuilder(label);
                    sb.setSpan(new ForegroundColorSpan(StoreList.shade(e) == StoreList.NONE ? RED : YELLOW),
                            0, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    if (e.shortDesc.length() > 0) sb.append(" · ").append(e.shortDesc);
                    s.setText(sb);
                }
            }
            s.setVisibility(s.getText().length() > 0 ? View.VISIBLE : View.GONE);

            boolean update = StoreList.isUpdate(e);
            TextView ver = (TextView) v.findViewById(R.id.row_version);
            if (update) {
                // The version it would become stands out from the one installed.
                SpannableStringBuilder vb = ArrowSpan.join(e.installed, e.version);
                vb.setSpan(new ForegroundColorSpan(0xFFDFE6E9), e.installed.length() + 1, vb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                ver.setText(vb);
            } else {
                ver.setText(e.isInstalled ? e.installed : e.version);
            }
            v.findViewById(R.id.row_check).setVisibility(e.isInstalled && !update ? View.VISIBLE : View.GONE);
            TextView size = (TextView) v.findViewById(R.id.row_size);
            size.setText(e.size > 0 ? mb(e.size) : "");
            size.setVisibility(e.size > 0 && !(e.isInstalled && !update) ? View.VISIBLE : View.GONE);

            Button act = (Button) v.findViewById(R.id.row_action);
            boolean can = w == null && !e.locked && e.compat != StoreList.UNKNOWN && e.compat != StoreList.NONE
                    && (update || !e.isInstalled);
            // Install in words; Update as its icon, the row's version arrow already says what to.
            View upd = v.findViewById(R.id.row_update);
            act.setText(R.string.install);
            act.setVisibility(can && !update ? View.VISIBLE : View.GONE);
            upd.setVisibility(can && update ? View.VISIBLE : View.GONE);
            // No button: the version (and the installed check) take its place, centred where it would be.
            android.widget.LinearLayout col = (android.widget.LinearLayout) v.findViewById(R.id.row_ver_col);
            col.setMinimumWidth(Ui.dp(StoreActivity.this, can ? 96 : 138));
            col.setGravity(can ? android.view.Gravity.RIGHT | android.view.Gravity.CENTER_VERTICAL
                    : android.view.Gravity.CENTER);
            View.OnClickListener go = can ? new View.OnClickListener() {
                public void onClick(View b) {
                    installFrom(e);
                }
            } : null;
            act.setOnClickListener(go);
            upd.setOnClickListener(go);
            return v;
        }

    }

    /** A row's icon: the app's own, or the Store's once downloaded (asked for meanwhile). */
    private String iconOf(StoreList.Entry e) {
        String icon = e.favicon;
        if (icon.length() == 0 && e.iconUrl.length() > 0) {
            File f = StoreIcons.file(this, e.iconUrl);
            if (f.isFile()) {
                icon = f.getPath();
            } else {
                StoreIcons.want(getApplicationContext(), e.iconUrl);
                spin();
            }
        }
        // Either source: the details page asks for it by id.
        Icons.remember(e.id, icon);
        return icon;
    }
}
