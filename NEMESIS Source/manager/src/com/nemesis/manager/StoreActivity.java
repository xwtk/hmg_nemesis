package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.text.style.ForegroundColorSpan;
import android.view.KeyEvent;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.LinearInterpolator;
import android.view.animation.RotateAnimation;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** The Store: what is featured, the whole catalog with the updates first, and what a USB stick holds.
 *  Started by a type=list stick (store_mode=usb) or from the Manager. Exported through the stick flow, so
 *  extras never name a path: the list is read from the mounted stick with usb-info. A stick with one
 *  package shows that one. */
public class StoreActivity extends Page {
    private static final int FEATURED = 0, ALL = 1, USB = 2;
    private static final int[] TABS = {R.id.tab_featured, R.id.tab_all, R.id.tab_usb};
    /** For openAll, in "open". */
    private static final String OPEN_ALL = "all";
    /** How many of the featured ones have a big card. */
    private static final int BIG = 2;
    /** Newest, oldest, A to Z, Z to A. */
    private static final int[] SORTS = {R.string.sort_new, R.string.sort_old, R.string.sort_az, R.string.sort_za};

    private int tab;
    private int sort;
    private boolean compatible = true;
    private boolean usbOk;
    private boolean onlineOk;
    /** A stick is mounted, with or without packages. */
    private boolean usbMounted;
    private String usbRoot;
    private List<StoreList.Entry> usbRows = new ArrayList<StoreList.Entry>();
    private List<StoreList.Entry> onlineRows = new ArrayList<StoreList.Entry>();
    /** Packages on their way in or out, by id: their rows in My Packages, or null for one that waits for an answer. */
    private Map<String, Row> work = new HashMap<String, Row>();
    private String workSig = "";
    private volatile int loadGen;
    /** A load is running: the refresh icon turns. */
    private boolean busy;
    /** Loads asking the portal now. */
    private int fetches;
    /** The portal gave no answer when it was last asked. */
    static volatile boolean noAnswer;
    /** A tab shows "Loading…" only until it first has something to say. */
    private boolean usbLoaded;
    private boolean onlineLoaded;
    /** The stick's one package update check, spent on the first load. */
    private boolean usbLaunchCheck;
    private boolean firstLoad = true;
    private final Runnable iconIn = new Runnable() {
        public void run() {
            ui(new Runnable() {
                public void run() {
                    rows.notifyDataSetChanged();
                    spin();
                }
            });
        }
    };

    /** The last catalog, kept for the life of the process. */
    private static volatile List<StoreList.Entry> cache;
    private static volatile long cachedAt;
    /** The same moment on the clock on the wall. */
    private static volatile long checkedAt;
    private static final long CACHE_MS = 30 * 60 * 1000;
    private static final Object FETCH = new Object();

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (!open(STORE, false, getString(R.string.store), R.layout.store_tools, R.layout.store_body)) return;
        if (saved != null) {
            tab = saved.getInt("tab");
            sort = saved.getInt("sort");
            compatible = saved.getBoolean("compatible", true);
        } else {
            take(getIntent());
        }
        bindTools();
        click(R.id.btn_sort, new Runnable() {
            public void run() {
                String[] names = new String[SORTS.length];
                for (int i = 0; i < names.length; i++) names[i] = getString(SORTS[i]);
                Ui.menu(findViewById(R.id.btn_sort), names, sort, 260, new Ui.Pick() {
                    public void at(int i) {
                        sort = i;
                        top();
                    }
                });
            }
        });
        click(R.id.btn_compat, new Runnable() {
            public void run() {
                compatible = !compatible;
                show();
            }
        });
    }

    private void bindTools() {
        final EditText search = (EditText) findViewById(R.id.search);
        search.setHint(Ui.narrow(this) ? R.string.search_hint_short : R.string.search_hint);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            public void afterTextChanged(Editable s) {
                // Nothing to search among the featured ones
                if (tab == FEATURED && s.length() > 0) tab = ALL;
                top();
            }
        });
        search.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int action, KeyEvent e) {
                hideKeyboard();
                return true;
            }
        });
        int sub = getResources().getColor(R.color.field_hint);
        ((ImageView) findViewById(R.id.search_icon)).setImageDrawable(new Glyph(this, Glyph.SEARCH, 24, sub, 2));
        ((ImageView) findViewById(R.id.search_clear)).setImageDrawable(new Glyph(this, Glyph.CLOSE, 22, sub, 2.2f));
        click(R.id.search_clear, new Runnable() {
            public void run() {
                search.setText("");
            }
        });
        for (int i = 0; i < TABS.length; i++) {
            final int to = i;
            Btn b = (Btn) findViewById(TABS[i]);
            b.setVisibility(View.VISIBLE);
            b.ends(i == 0, i == TABS.length - 1);
            click(TABS[i], new Runnable() {
                public void run() {
                    tab = to;
                    hideKeyboard();
                    top();
                }
            });
        }
        refreshIcon(false);
        click(R.id.btn_refresh, new Runnable() {
            public void run() {
                // A load that only redraws what is known does not make the tap pointless.
                if (fetches > 0) return;
                if (!onlineOk) onlineLoaded = false;
                load(true);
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

    private void hideKeyboard() {
        View search = findViewById(R.id.search);
        search.clearFocus();
        ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(), 0);
    }

    private void take(Intent i) {
        if ("usb".equals(i.getStringExtra("store_mode"))) {
            tab = USB;
            usbLaunchCheck = true;
        } else if (OPEN_ALL.equals(i.getStringExtra("open"))) {
            tab = ALL;
            firstLoad = true;
        }
    }

    /** The All tab, its updates first, over whatever is on screen. */
    static void openAll(Context c) {
        c.startActivity(new Intent(c, StoreActivity.class).putExtra("open", OPEN_ALL).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        take(i);
        top();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", tab);
        out.putInt("sort", sort);
        out.putBoolean("compatible", compatible);
    }

    /** Back from an install or uninstall popup too: installed state changed. */
    @Override
    protected void onResume() {
        super.onResume();
        if (rows == null) return;
        StoreIcons.changed = iconIn;
        load(false);
    }

    @Override
    protected void onDestroy() {
        loadGen++;
        if (StoreIcons.changed == iconIn) StoreIcons.changed = null;
        super.onDestroy();
    }

    @Override
    void connection() {
        if (rows == null) return;
        if (online) load(false);
        else show();
    }

    /** An install that came or went changes its row; one that ended, what is installed. */
    @Override
    void poll() {
        super.poll();
        if (rows == null) return;
        spin();
        Set<String> have = new HashSet<String>();
        for (StoreList.Entry e : onlineRows) if (e.isInstalled) have.add(e.id);
        List<Row> under = new ArrayList<Row>();
        Jobs.rows(this, have, under, new ArrayList<Row>());
        Map<String, Row> next = new HashMap<String, Row>();
        StringBuilder sig = new StringBuilder();
        for (String id : Downloads.busy(this)) next.put(id, null);
        for (Row r : under) {
            next.put(r.key, r);
            sig.append(r.looks());
        }
        sig.append(next.keySet());
        if (sig.toString().equals(workSig)) return;
        boolean ended = !next.keySet().containsAll(work.keySet());
        work = next;
        workSig = sig.toString();
        if (ended) load(false);
        else show();
    }

    /** The portal's list, or the last one while it is recent. force: one asked for after now. */
    private static List<StoreList.Entry> fetch(Context c, boolean force) throws Exception {
        long asked = SystemClock.elapsedRealtime();
        // One at a time: whoever waited here takes what the other one got.
        synchronized (FETCH) {
            long age = asked - cachedAt;
            if (cache != null && (force ? age < 0 : age < CACHE_MS)) return cache;
            List<StoreList.Entry> got;
            try {
                got = Portal.catalog(c);
            } catch (Exception e) {
                noAnswer = true;
                throw e;
            }
            noAnswer = false;
            cache = got;
            cachedAt = SystemClock.elapsedRealtime();
            checkedAt = System.currentTimeMillis();
            StoreIcons.retry();
            return got;
        }
    }

    /** The catalog's rows, for the caller to change. Not on the main thread. */
    static List<StoreList.Entry> catalog(Context c) throws Exception {
        return StoreList.copy(fetch(c, false));
    }

    /** id's row in the last catalog, or null. */
    static StoreList.Entry known(String id) {
        List<StoreList.Entry> all = cache;
        if (all != null) for (StoreList.Entry e : all) if (e.id.equals(id)) return e;
        return null;
    }

    /** Shows what is already known at once. The portal is asked only when there is no
     *  catalog yet, the cached one is old, it gave no answer last time, or the user presses refresh. */
    private void load(boolean refresh) {
        final boolean force = refresh || noAnswer;
        final int gen = ++loadGen;
        busy = true;
        final List<StoreList.Entry> had = cache == null ? null : StoreList.copy(cache);
        final long hadAt = cachedAt;
        final boolean ask = force || had == null || SystemClock.elapsedRealtime() - cachedAt > CACHE_MS;
        if (ask) fetches++;
        final boolean firstUsb = !usbLoaded;
        if (had != null && !onlineLoaded) {
            onlineLoaded = true;
            onlineOk = true;
            onlineRows = StoreList.copy(had);
        }
        show();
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
                        if (cachedAt == hadAt) cache = rows;
                        showOnline(gen, rows);
                    }
                    if (ask) {
                        try {
                            rows = StoreList.copy(fetch(StoreActivity.this, force));
                            applyUnit(rows);
                            cache = rows;
                            showOnline(gen, rows);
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
                    // Also when a newer load has taken over: that one may not have asked.
                    if (ask) ui(new Runnable() {
                        public void run() {
                            fetches--;
                            show();
                        }
                    });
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
        ui(new Runnable() {
            public void run() {
                if (gen == loadGen) r.run();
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

    private void showStick(int gen, final boolean mounted, final String root, final List<StoreList.Entry> rows) {
        post(gen, new Runnable() {
            public void run() {
                usbLoaded = true;
                usbMounted = mounted;
                usbOk = !rows.isEmpty();
                usbRoot = root;
                usbRows = rows;
                // Opened for a stick that has nothing after all
                if (usbLaunchCheck && tab == USB && !usbOk) tab = FEATURED;
                show();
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
                show();
            }
        });
    }

    /** What this unit has installed and can run, for all rows in two kinds of call. */
    private void applyUnit(List<StoreList.Entry> rows) {
        String list = Cli.run("pkg-list");
        // Also has Icons know the installed ones' pictures, for a stick's rows
        PackageActivity.parseList(list);
        StoreList.applyInstalled(rows, list);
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
                    show();
                }
            });
        }
    }

    private void loaded() {
        busy = false;
        // Out of reach of the portal, but with a stick: its packages
        if (firstLoad && tab != USB && offline() && usbOk) tab = USB;
        firstLoad = false;
        List<StoreList.Entry> ups = updates();
        PkgUpdates.saw(ups);
        if (usbLaunchCheck && usbOk && !ups.isEmpty()) PkgUpdates.popup(this, ups.size());
        usbLaunchCheck = false;
        show();
    }

    private List<StoreList.Entry> updates() {
        List<StoreList.Entry> both = new ArrayList<StoreList.Entry>(usbRows);
        if (!offline()) both.addAll(onlineRows);
        return StoreList.updates(both);
    }

    private void spin() {
        View icon = findViewById(R.id.refresh_icon);
        boolean none = offline() && fetches == 0;
        if (none != (icon.getTag() != null)) refreshIcon(none);
        if (none || !busy && fetches == 0 && StoreIcons.pending() == 0) {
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

    private boolean offline() {
        return !online || noAnswer || onlineLoaded && !onlineOk;
    }

    /** The refresh sign, or while the portal cannot be reached one that says so. */
    private void refreshIcon(boolean none) {
        ImageView icon = (ImageView) findViewById(R.id.refresh_icon);
        Resources r = getResources();
        icon.setTag(none ? Boolean.TRUE : null);
        icon.setImageDrawable(none ? new NoNetDrawable(Ui.dp(this, 26), r.getColor(R.color.sub), r.getColor(R.color.warn),
                r.getColor(R.color.btn_bottom))
                : new Glyph(this, Glyph.REFRESH, 24, r.getColor(R.color.ink), 2));
        findViewById(R.id.btn_refresh).setContentDescription(getString(none ? R.string.no_connection : R.string.refresh));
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
        e.size = new File(e.localZip).length();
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
        e.community = d.optBoolean("community", e.community);
        e.repository = d.isNull("repository") ? "" : d.optString("repository", "");
        e.holds = holds(ctx.getResources(), count(d.optJSONArray("apps")), count(d.optJSONArray("services")));
        String verdict = Cli.run("compat-check", e.os, e.models, e.depends);
        e.compat = StoreList.compatOf(Cli.fields(verdict).get("compat"));
        e.reasons = StoreList.reasons(verdict);
        e.needsDescriptor = false;
    }

    private static int count(JSONArray a) {
        return a == null ? 0 : a.length();
    }

    private static String holds(Resources r, int apps, int services) {
        String a = apps == 0 ? "" : r.getQuantityString(R.plurals.apps, apps, apps);
        String s = services == 0 ? "" : r.getQuantityString(R.plurals.services, services, services);
        return a + (a.length() > 0 && s.length() > 0 ? ", " : "") + s;
    }

    private static String or(String v, String d) {
        return v == null ? d : v;
    }

    /** The catalog's "2026-11-30 13:20" as the unit writes dates. */
    static String date(Context c, String published) {
        String day = published.substring(0, Math.min(10, published.length()));
        try {
            return DateFormat.getMediumDateFormat(c).format(new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(day));
        } catch (java.text.ParseException e) {
            return day;
        }
    }

    /** Another list, or another order: from its start. */
    private void top() {
        show();
        list.setSelection(0);
    }

    private void show() {
        String q = ((EditText) findViewById(R.id.search)).getText().toString().trim();
        findViewById(R.id.search_clear).setVisibility(q.length() > 0 ? View.VISIBLE : View.GONE);
        List<StoreList.Entry> ups = updates();
        // Out of reach, the catalog's two tabs say only that: no list from before.
        boolean none = offline() && (onlineLoaded || !online);
        tabs(none ? 0 : ups.size(), none);
        boolean loading = tab == USB ? !usbLoaded : !onlineLoaded;
        // Why the tab is empty
        empty(getText(loading ? R.string.store_retrieving : tab == USB
                ? (!usbOk ? (usbMounted ? R.string.usb_no_packages : R.string.no_usb) : R.string.store_no_match)
                : q.length() > 0 ? R.string.store_no_match : R.string.empty_store));
        List<Row> out = new ArrayList<Row>();
        if (tab == USB) stick(out, q);
        else if (none) out.add(Row.banner(getString(R.string.store_offline), getString(R.string.store_offline_sum)));
        else if (tab == FEATURED) featured(out);
        else all(out, ups, q);
        rows.show(out);
        spin();
    }

    private void tabs(int updates, boolean none) {
        for (int i = 0; i < TABS.length; i++) ((Btn) findViewById(TABS[i])).on(i == tab);
        ((Btn) findViewById(R.id.tab_all)).setText(Glyph.badge(this, getString(R.string.tab_all), updates));
        int bar = tab == ALL && onlineOk && !none ? View.VISIBLE : View.GONE;
        findViewById(R.id.sort_bar).setVisibility(bar);
        findViewById(R.id.sort_line).setVisibility(bar);
        ((Btn) findViewById(R.id.btn_sort)).setText(Glyph.text(this, Glyph.SORT, 22,
                Glyph.after(this, getString(SORTS[sort]), Glyph.DOWN, 20)));
        ((Mark) findViewById(R.id.compat_box)).on(compatible);
        int hidden = StoreList.hiddenCount(onlineRows);
        String note = compatible ? hidden == 0 ? "" : getString(R.string.hidden).replace("%d", String.valueOf(hidden))
                : getString(R.string.showing_all);
        if (!Ui.narrow(this) && checkedAt > 0) {
            note += (note.length() > 0 ? ", " : "") + getString(R.string.checked_at)
                    .replace("%s", DateFormat.getTimeFormat(this).format(new Date(checkedAt)));
        }
        ((TextView) findViewById(R.id.sort_note)).setText(note);
    }

    /** The first two big, the others as rows under them. */
    private void featured(List<Row> out) {
        List<StoreList.Entry> some = StoreList.featured(onlineRows);
        if (some.isEmpty()) return;
        Row big = new Row(Row.PICK, "", "", "");
        big.cards = new Row[Math.min(BIG, some.size())];
        out.add(big);
        for (int i = 0; i < some.size(); i++) {
            StoreList.Entry e = some.get(i);
            if (i == BIG) out.add(Row.head(getString(R.string.also_featured)));
            Row r = new Row(Row.ROW, e.id, e.name, e.shortDesc).icon(icon(e)).tap(page(e, null));
            if (i < BIG) big.cards[i] = act(r.value(e.version, 0), e, true);
            else out.add(act(r, e, false));
        }
    }

    private void all(List<Row> out, List<StoreList.Entry> ups, String q) {
        List<StoreList.Entry> now = new ArrayList<StoreList.Entry>();
        for (StoreList.Entry e : ups) if (StoreList.matches(e, q) && !work.containsKey(e.id)) now.add(e);
        // Update All takes every update there is, so it is not over a search's few.
        if (!now.isEmpty()) out.add(updateHead(this, now.size(), q.length() == 0));
        for (StoreList.Entry e : now) out.add(updateRow(this, e, e.name, e.installed).icon(icon(e)).tap(page(e, usbRoot)));
        List<StoreList.Entry> some = StoreList.view(onlineRows, q, !compatible, sort < 2, sort == 1 || sort == 2);
        if (some.isEmpty()) {
            int held = compatible && now.isEmpty() ? StoreList.view(onlineRows, q, true, true, false).size() : 0;
            if (held > 0) out.add(Row.tall(getString(R.string.empty_hidden),
                    getResources().getQuantityString(R.plurals.empty_hidden_sum, held, held)).tap(new Runnable() {
                public void run() {
                    compatible = false;
                    show();
                }
            }));
            return;
        }
        // Without updates above, the whole list is one and needs no name.
        if (q.length() > 0) out.add(Row.head(getString(R.string.matching).replace("%s", q) + " (" + some.size() + ")"));
        else if (!now.isEmpty()) out.add(Row.head(getString(R.string.all_packages)));
        for (StoreList.Entry e : some) out.add(plain(e));
    }

    /** Over the updates, here and in My Packages: how many, and from two on one button for them all. */
    static Row updateHead(final Page p, final int count, boolean all) {
        Row head = Row.head(p.getString(R.string.sec_updates) + " (" + count + ")");
        return count < 2 || !all ? head : head.act(p.getString(R.string.update_all), Btn.MAIN, new Runnable() {
            public void run() {
                p.startActivity(DialogActivity.updateAllIntent(p, count));
            }
        });
    }

    /** "4.0.0 -> 4.1.0, what changed", the arrow drawn, and its Update button. */
    static Row updateRow(final Page p, final StoreList.Entry e, String name, String have) {
        SpannableStringBuilder s = ArrowSpan.join(have, e.version);
        s.setSpan(new ForegroundColorSpan(p.getResources().getColor(R.color.accent)), have.length() + 1, s.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (e.changelog.length() > 0) s.append(", ").append(e.changelog);
        return new Row(Row.ROW, e.id, name, s).act(p.getString(R.string.update), Btn.MAIN, new Runnable() {
            public void run() {
                install(p, e);
            }
        });
    }

    /** A row of the whole list: nothing to press on it, only where the package stands. */
    private Row plain(StoreList.Entry e) {
        boolean not = e.compat == StoreList.NONE, maybe = StoreList.shade(e) == StoreList.PARTIAL;
        Row r = new Row(Row.ROW, e.id, e.name, maybe ? getString(R.string.legacy_short) + ", " + e.shortDesc : e.shortDesc)
                .icon(icon(e)).tap(page(e, null));
        if (work.containsKey(e.id)) return underWay(r);
        r.faint = not;
        if (e.isInstalled) return r.value(getString(R.string.installed_tag), 0);
        return r.value(not ? getString(R.string.not_for_unit_short) : e.version, not ? R.color.warn : 0);
    }

    /** What is happening to the package now, in place of its summary. */
    private Row underWay(Row r) {
        Row job = work.get(r.key);
        if (job == null) return r.value(getString(R.string.waiting_confirm), R.color.accent);
        r.summary = job.summary;
        r.pct = job.pct;
        return r.value(job.value, R.color.accent);
    }

    private void stick(List<Row> out, String q) {
        List<StoreList.Entry> some = new ArrayList<StoreList.Entry>();
        for (StoreList.Entry e : usbRows) if (StoreList.matches(e, q)) some.add(e);
        if (!some.isEmpty()) out.add(Row.head(getString(R.string.on_stick_head)));
        for (StoreList.Entry e : some) {
            // Not read yet: only its name is known.
            if (e.compat == StoreList.UNKNOWN || e.compat == StoreList.NONE) {
                Row r = plain(e);
                out.add(r.tap(page(e, usbRoot)));
                continue;
            }
            int c = e.isInstalled ? UpdateRule.compare(e.version, e.installed) : 1;
            CharSequence s = e.version + (e.shortDesc.length() > 0 ? ", " + e.shortDesc : "");
            if (e.isInstalled && c != 0) {
                s = Ui.tint(this, getString(R.string.stick_version).replace("%i", e.installed).replace("%s", e.version),
                        e.version, c > 0 ? R.color.accent : R.color.sub);
            }
            Row r = new Row(Row.ROW, e.id.length() > 0 ? e.id : e.path, e.name, s).icon(icon(e)).tap(page(e, usbRoot));
            if (c == 0) r.value(getString(R.string.installed_tag), 0);
            else act(r, e, false);
            out.add(r);
        }
    }

    /** The row's one button: what there is to do with the package now. */
    private Row act(Row r, final StoreList.Entry e, boolean big) {
        boolean newer = StoreList.isUpdate(e);
        if (work.containsKey(e.id)) return big ? r.act(getString(R.string.in_queue), Btn.PLAIN, null) : underWay(r);
        if (e.isInstalled && !newer && (e.localZip.length() == 0 || e.locked)) {
            return !e.opens ? r.act(getString(R.string.installed_tag), Btn.PLAIN, null)
                    : r.act(getString(R.string.launch), Btn.PLAIN, new Runnable() {
                public void run() {
                    PackageActivity.launch(StoreActivity.this, e.id);
                }
            });
        }
        String t = getString(newer ? R.string.update : R.string.install);
        return r.act(big && !newer ? Glyph.text(this, Glyph.GET, 22, t) : t, big || newer ? Btn.MAIN : Btn.PLAIN, new Runnable() {
            public void run() {
                install(StoreActivity.this, e);
            }
        });
    }

    private Runnable page(final StoreList.Entry e, final String root) {
        return new Runnable() {
            public void run() {
                hideKeyboard();
                startActivity(PackageActivity.intent(StoreActivity.this, e, root));
            }
        };
    }

    /** A favicon from the installed package or the stick, else the catalog's. */
    private static String icon(StoreList.Entry e) {
        String icon = e.favicon.length() > 0 || e.iconUrl.length() == 0 ? e.favicon : Icons.URL + e.iconUrl;
        if (icon.length() == 0) return Icons.forId(e.id);
        // Either source: the package's page and its install ask for it by id.
        Icons.remember(e.id, icon);
        return icon;
    }

    private static volatile boolean asking;

    /** The question before an install. A catalog row has no address until its descriptor is read. */
    static void install(final Page p, final StoreList.Entry row) {
        if (asking) return;
        if (row.localZip.length() > 0) {
            p.startActivity(PackageActivity.installIntent(p, row));
            return;
        }
        asking = true;
        final StoreList.Entry e = row.copy();
        new Thread(new Runnable() {
            public void run() {
                boolean got = false;
                try {
                    resolveOnline(p, e);
                    got = true;
                } catch (Throwable t) {
                    CrashLog.note("update.log", "descriptor " + e.name + ": " + t);
                }
                asking = false;
                final boolean ok = got;
                p.ui(new Runnable() {
                    public void run() {
                        if (ok) p.startActivity(PackageActivity.installIntent(p, e));
                        else Ui.toast(p, R.string.details_failed_sum);
                    }
                });
            }
        }).start();
    }
}
