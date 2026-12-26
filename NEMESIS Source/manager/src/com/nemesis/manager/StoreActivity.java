package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.view.KeyEvent;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.LinearInterpolator;
import android.view.animation.RotateAnimation;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** The Store: online the updates, what is featured, new and recently updated, and the rest, and what a USB stick
 *  holds. Started by a type=list stick (store_mode=usb) or from the Manager. Exported through the stick flow, so
 *  extras never name a path: the list is read from the mounted stick with usb-info. A stick with one
 *  package shows that one. */
public class StoreActivity extends Page {
    private static final int ONLINE = 0, USB = 1;
    private static final int[] TABS = {R.id.tab_online, R.id.tab_usb};
    /** For openUpdates, in "open". */
    private static final String OPEN_ONLINE = "online";
    /** By StoreList's orders; the last two are there while the catalog counts downloads. */
    private static final int[] SORTS = {R.string.sort_new, R.string.sort_old, R.string.sort_az, R.string.sort_za,
            R.string.sort_most, R.string.sort_fewest};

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
    /** A load is running: the refresh icon turns. */
    private boolean busy;
    /** Loads asking the portal now. */
    private int fetches;
    /** A tab shows "Loading…" only until it first has something to say. */
    private boolean usbLoaded;
    private boolean onlineLoaded;
    /** The stick's one package update check, spent on the first load. */
    private boolean usbLaunchCheck;
    private boolean firstLoad = true;
    /** The mounted sticks, from the last look. */
    private String mounts;
    private int polls;
    /** The package whose details are on their way for the question about it: its button says so (install). */
    private static String asking;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (!open(STORE, false, getString(R.string.store), R.layout.store_tools, R.layout.list)) return;
        if (saved != null) {
            tab = saved.getInt("tab");
            sort = saved.getInt("sort");
            compatible = saved.getBoolean("compatible", true);
        } else {
            take(getIntent());
        }
        bindTools();
    }

    private void bindTools() {
        final EditText search = (EditText) findViewById(R.id.search);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            public void afterTextChanged(Editable s) {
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
        } else if (OPEN_ONLINE.equals(i.getStringExtra("open"))) {
            tab = ONLINE;
            firstLoad = true;
        }
    }

    /** The updates, first on the Online tab, over whatever is on screen. */
    static void openUpdates(Context c) {
        c.startActivity(new Intent(c, StoreActivity.class).putExtra("open", OPEN_ONLINE).addFlags(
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
        mounts = mounts();
        load(false);
    }

    @Override
    void icons() {
        super.icons();
        spin();
    }

    @Override
    void connection() {
        if (rows == null) return;
        if (online) load(false);
        else show();
    }

    @Override
    void askAgain() {
        if (rows != null && fetches == 0) load(false);
    }

    /** The mounted USB drives; empty without one. */
    static String mounts() {
        StringBuilder sb = new StringBuilder();
        for (String line : Queue.read(new File("/proc/mounts"), 65536).split("\n"))
            if (line.contains("/usb")) sb.append(line).append('\n');
        return sb.toString();
    }

    /** An install that came or went changes its row; one that ended, what is installed. */
    @Override
    void poll() {
        super.poll();
        if (rows == null) return;
        spin();
        // Every other second: did a stick come or go?
        String now = ++polls % 4 == 0 ? mounts() : mounts;
        if (!now.equals(mounts)) {
            mounts = now;
            load(false);
        }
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
        wrong.keySet().removeAll(next.keySet());
        sig.append(next.keySet()).append(asking).append(wrong);
        if (sig.toString().equals(workSig)) return;
        boolean ended = !next.keySet().containsAll(work.keySet());
        work = next;
        workSig = sig.toString();
        if (ended) load(false);
        else show();
    }

    /** Shows what is already known at once. The portal is asked only when there is no
     *  catalog yet, the cached one is old, it gave no answer last time, or the user presses refresh. */
    private void load(boolean refresh) {
        final boolean force = refresh || Catalog.noAnswer;
        if (refresh) wrong.clear();
        final int g = ++gen;
        busy = true;
        final List<StoreList.Entry> had = Catalog.last();
        final long hadAt = Catalog.takenAt();
        final boolean ask = force || Catalog.old();
        if (ask) fetches++;
        final boolean firstUsb = !usbLoaded;
        if (had != null && !onlineLoaded) {
            onlineLoaded = true;
            onlineOk = true;
            onlineRows = had;
        }
        show();
        background(new Runnable() {
            public void run() {
                Thread stick = new Thread(new Runnable() {
                    public void run() {
                        try {
                            loadStick(g, firstUsb);
                        } catch (Throwable t) {
                            CrashLog.note("update.log", "stick: " + t);
                        }
                    }
                });
                try {
                    stick.start();
                    List<StoreList.Entry> rows = had == null ? null : StoreList.copy(had);
                    if (rows != null) {
                        Catalog.applyUnit(StoreActivity.this, rows);
                        Catalog.keep(rows, hadAt);
                        showOnline(g, rows);
                    }
                    if (ask) {
                        try {
                            List<StoreList.Entry> got = Catalog.fetch(getApplicationContext(), force);
                            long at = Catalog.takenAt();
                            Catalog.applyUnit(StoreActivity.this, got);
                            Catalog.keep(got, at);
                            showOnline(g, got);
                            rows = got;
                        } catch (Throwable t) {
                            CrashLog.note("update.log", "catalog: " + t);
                            if (rows == null) showOnline(g, null);
                        }
                    }
                    if (rows != null) {
                        describe(g, rows);
                        Icons.warm(StoreActivity.this, rows);
                    }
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
                    post(g, new Runnable() {
                        public void run() {
                            loaded();
                        }
                    });
                }
            }
        });
    }

    /** The stick: its list first, then what each zip says. */
    private void loadStick(int g, boolean first) {
        Map<String, String> info = Cli.fields(Cli.run("usb-info"));
        boolean mounted = "1".equals(info.get("mounted"));
        String root = info.get("root");
        List<StoreList.Entry> rows = Catalog.usbRows(info);
        // A single-package stick has no names until its zip is read.
        if (first && "list".equals(info.get("type"))) showStick(g, mounted, root, StoreList.copy(rows));
        for (int i = 0; i < rows.size() && g == gen; i++) {
            try {
                Catalog.resolveUsb(rows.get(i), root);
            } catch (Throwable t) {
                // Damaged, or pulled out just now: its page says so.
                if (rows.get(i).name.length() == 0) rows.get(i).name = rows.get(i).path;
                CrashLog.note("update.log", "descriptor " + rows.get(i).name + ": " + t);
            }
        }
        showStick(g, mounted, root, rows);
    }

    private void showStick(int g, final boolean mounted, final String root, final List<StoreList.Entry> rows) {
        post(g, new Runnable() {
            public void run() {
                usbLoaded = true;
                usbMounted = mounted;
                usbOk = !rows.isEmpty();
                usbRoot = root;
                usbRows = rows;
                // Opened for a stick that has nothing after all
                if (usbLaunchCheck && tab == USB && !usbOk) tab = ONLINE;
                show();
            }
        });
    }

    /** null: the portal could not be reached and there is nothing cached. */
    private void showOnline(int g, final List<StoreList.Entry> rows) {
        post(g, new Runnable() {
            public void run() {
                onlineLoaded = true;
                onlineOk = rows != null;
                onlineRows = onlineOk ? rows : new ArrayList<StoreList.Entry>();
                show();
            }
        });
    }

    /** A server whose catalog has no "depends": each verdict needs that package's own
     *  descriptor, filled in while the list is already up. */
    private void describe(int g, List<StoreList.Entry> rows) {
        int failures = 0;
        for (int i = 0; i < rows.size() && failures < 3 && g == gen; i++) {
            StoreList.Entry e = rows.get(i);
            if (!e.needsDescriptor) continue;
            try {
                Catalog.resolveOnline(this, e);
                failures = 0;
            } catch (Throwable t) {
                failures++;
                CrashLog.note("update.log", "descriptor " + e.name + ": " + t);
            }
            post(g, new Runnable() {
                public void run() {
                    show();
                }
            });
        }
    }

    private void loaded() {
        busy = false;
        // Also when something went wrong: no tab says "Loading…" for good.
        usbLoaded = onlineLoaded = true;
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
        return !online || Catalog.noAnswer || onlineLoaded && !onlineOk;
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

    /** The catalog's "2026-11-30 13:20" as the unit writes dates. */
    static String date(Context c, String published) {
        String day = published.substring(0, Math.min(10, published.length()));
        try {
            return DateFormat.getMediumDateFormat(c).format(new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(day));
        } catch (java.text.ParseException e) {
            return day;
        }
    }

    /** Another list: from its start. */
    private void top() {
        show();
        list.setSelection(0);
    }

    private void show() {
        String q = ((EditText) findViewById(R.id.search)).getText().toString().trim();
        findViewById(R.id.search_clear).setVisibility(q.length() > 0 ? View.VISIBLE : View.GONE);
        List<StoreList.Entry> ups = updates();
        // Out of reach, the Online tab says only that: no list from before.
        boolean none = offline() && (onlineLoaded || !online);
        tabs(none ? 0 : ups.size());
        sayEmpty(q.length() > 0);
        List<Row> out = new ArrayList<Row>();
        if (tab == USB) stick(out, q);
        else if (none) out.add(offlineRow());
        else online(out, ups, q);
        rows.show(out);
        spin();
    }

    /** Why the tab has nothing to show. */
    private void sayEmpty(boolean searching) {
        if (tab == USB ? !usbLoaded : !onlineLoaded) empty(null);
        else if (tab == USB) empty(getText(usbOk ? R.string.store_no_match : usbMounted ? R.string.usb_no_packages : R.string.no_usb));
        else empty(getText(searching ? R.string.store_no_match : R.string.empty_store));
    }

    /** No connection, or one that the Store does not answer on: then it is asked again now and then (askAgain). */
    private Row offlineRow() {
        Row r = Row.banner(getString(R.string.store_offline), getString(online ? R.string.store_silent : R.string.store_offline_sum));
        return !online ? r : r.act(getString(R.string.retry), Btn.PLAIN, fetches > 0 ? null : new Runnable() {
            public void run() {
                load(true);
            }
        });
    }

    private void tabs(int updates) {
        for (int i = 0; i < TABS.length; i++) ((Btn) findViewById(TABS[i])).on(i == tab);
        ((Btn) findViewById(R.id.tab_online)).setText(Glyph.badge(this, getString(R.string.tab_online), updates));
    }

    /** The updates, then what is featured, new and recently updated, and the rest, each package once. A search leaves
     *  only the updates and the packages that match. */
    private void online(List<Row> out, List<StoreList.Entry> ups, String q) {
        boolean all = q.length() == 0;
        Set<String> shown = new HashSet<String>();
        List<StoreList.Entry> now = new ArrayList<StoreList.Entry>(), left = new ArrayList<StoreList.Entry>();
        for (StoreList.Entry e : ups) {
            if (!StoreList.matches(e, q)) continue;
            now.add(e);
            shown.add(e.id);
            if (!work.containsKey(e.id)) left.add(e);
        }
        // Update All takes every update there is, so it is not over a search's few.
        if (!now.isEmpty()) out.add(updateHead(this, now.size(), left, all));
        for (StoreList.Entry e : now) {
            Row r = updateRow(this, e, e.name, e.installed).icon(icon(e)).tap(page(e, usbRoot));
            out.add(r);
            // One under way keeps its place, and shows how far it is.
            if (left.contains(e)) continue;
            r.acts.clear();
            underWay(r);
        }
        if (all) {
            featured(out, shown);
            section(out, R.string.sec_new, StoreList.newest(onlineRows, shown), shown);
            section(out, R.string.sec_updated, StoreList.updated(onlineRows, shown), shown);
        }
        // What a search finds has the updates in it too.
        List<StoreList.Entry> some = rest(q, !compatible, all ? shown : Collections.<String>emptySet());
        int held = some.isEmpty() && compatible ? rest(q, true, shown).size() : 0;
        if (some.isEmpty() && held == 0) return;
        if (all) {
            // Without anything above, the whole list is one and needs no name.
            if (!out.isEmpty()) out.add(Row.head(getString(R.string.browse)));
            out.add(bar());
        } else {
            out.add(0, bar());
        }
        if (held > 0) {
            out.add(Row.tall(getString(R.string.empty_hidden),
                    getResources().getQuantityString(R.plurals.empty_hidden_sum, held, held)).tap(filter(false)));
            return;
        }
        if (!all) out.add(Row.head(getString(R.string.matching).replace("%s", q) + " (" + some.size() + ")"));
        for (StoreList.Entry e : some) out.add(plain(e));
    }

    private List<StoreList.Entry> rest(String q, boolean every, Set<String> shown) {
        return StoreList.without(StoreList.view(onlineRows, q, every, sort), shown);
    }

    /** The order and the filter of the packages under it. */
    private Row bar() {
        int hidden = StoreList.hiddenCount(onlineRows);
        String note = compatible ? hidden == 0 ? "" : getString(R.string.hidden).replace("%d", String.valueOf(hidden))
                : getString(R.string.showing_all);
        if (!Ui.narrow(this) && Catalog.checkedAt > 0) {
            note += (note.length() > 0 ? ", " : "") + getString(R.string.checked_at)
                    .replace("%s", DateFormat.getTimeFormat(this).format(new Date(Catalog.checkedAt)));
        }
        return new Row(Row.BAR, "", "", "").box(compatible).value(note, 0)
                .act(Glyph.text(this, Glyph.SORT, 22, Glyph.after(this, getString(SORTS[sort]), Glyph.DOWN, 20)), Btn.PLAIN,
                        new Runnable() {
                    public void run() {
                        String[] names = new String[StoreList.counted(onlineRows) ? SORTS.length : StoreList.MOST];
                        for (int i = 0; i < names.length; i++) names[i] = getString(SORTS[i]);
                        Ui.menu(findViewById(R.id.btn_sort), names, sort, 260, new Ui.Pick() {
                            public void at(int i) {
                                sort = i;
                                show();
                            }
                        });
                    }
                }).act(getString(R.string.compatible_only), Btn.PLAIN, filter(!compatible));
    }

    private Runnable filter(final boolean on) {
        return new Runnable() {
            public void run() {
                compatible = on;
                show();
            }
        };
    }

    /** A package of the catalog. A tap opens its page: nothing is installed from here. */
    private Row row(StoreList.Entry e) {
        return new Row(Row.ROW, e.id, e.name, e.shortDesc).icon(icon(e)).tap(page(e, null));
    }

    private void featured(List<Row> out, Set<String> shown) {
        List<StoreList.Entry> some = StoreList.featured(onlineRows, shown);
        if (some.isEmpty()) return;
        Row r = new Row(Row.PICK, "", getString(R.string.featured), "");
        r.cards = new Row[some.size()];
        for (int i = 0; i < r.cards.length; i++) {
            r.cards[i] = card(some.get(i));
            shown.add(some.get(i).id);
        }
        out.add(r);
    }

    private Row card(StoreList.Entry e) {
        Row r = row(e);
        r.ours = !e.community;
        r.livepatch = e.livepatch;
        if (work.containsKey(e.id)) return underWay(r);
        String n = e.downloads == 0 ? "" : getResources().getQuantityString(R.plurals.downloads,
                (int) Math.min(e.downloads, Integer.MAX_VALUE), StoreList.count(e.downloads));
        return r.value(!e.isInstalled ? n : n.length() == 0 ? getString(R.string.installed_tag)
                : getString(R.string.downloads_installed).replace("%s", n), 0);
    }

    /** New or Recently updated: a few packages, each with a button. */
    private void section(List<Row> out, int head, List<StoreList.Entry> some, Set<String> shown) {
        if (!some.isEmpty()) out.add(Row.head(getString(head)));
        for (final StoreList.Entry e : some) {
            shown.add(e.id);
            Row r = row(e);
            out.add(r);
            if (work.containsKey(e.id)) {
                underWay(r);
            } else if (!e.isInstalled) {
                r.act(getString(R.string.learn_more), Btn.PLAIN, r.tap);
            } else {
                // One without an app or anything else to launch opens its page.
                r.act(getString(R.string.open), Btn.PLAIN, !e.opens ? r.tap : new Runnable() {
                    public void run() {
                        launch(e.id, e.name);
                    }
                });
            }
        }
    }

    /** Over the n updates, here and in My Packages: how many, and one button for all that are left to press when
     *  that is two or more. */
    static Row updateHead(final Page p, int n, final List<StoreList.Entry> left, boolean all) {
        Row head = Row.head(p.getString(R.string.sec_updates) + " (" + n + ")");
        return left.size() < 2 || !all ? head : head.act(p.getString(R.string.update_all), Btn.PLAIN, new Runnable() {
            public void run() {
                p.startActivity(DialogActivity.updateAllIntent(p, left));
            }
        });
    }

    /** "4.0.0 -> 4.1.0, what changed", the arrow drawn, and its Update button. */
    static Row updateRow(final Page p, final StoreList.Entry e, String name, String have) {
        SpannableStringBuilder s = ArrowSpan.join(p, have, e.version);
        if (e.changelog.length() > 0) s.append(", ").append(e.changelog);
        Row r = new Row(Row.ROW, e.id, name, s);
        boolean again = p.wrong.containsKey(e.id);
        return e.id.equals(asking) ? r.act(p.getString(R.string.loading), Btn.PLAIN, null)
                : p.trouble(r, e.id).act(p.getString(again ? R.string.retry : R.string.update), Btn.PLAIN, new Runnable() {
            public void run() {
                install(p, e);
            }
        });
    }

    /** A row of the list: nothing to press on it, only where the package stands. */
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
        r.dots = job.dots;
        r.pct = job.pct;
        return r.value(job.value, 0);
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
            else act(r, e);
            out.add(r);
        }
    }

    /** The one button of a stick's row: what there is to do with the package now. */
    private Row act(Row r, final StoreList.Entry e) {
        if (work.containsKey(e.id)) return underWay(r);
        if (e.isInstalled && e.locked) return r.act(getString(R.string.installed_tag), Btn.PLAIN, null);
        if (e.id.equals(asking)) return r.act(getString(R.string.loading), Btn.PLAIN, null);
        return trouble(r, e.id).act(getString(wrong.containsKey(e.id) ? R.string.retry
                : StoreList.isUpdate(e) ? R.string.update : PackageActivity.older(e) ? R.string.downgrade : R.string.install),
                Btn.PLAIN, new Runnable() {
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

    /** The question before an install. A catalog row has no address until its descriptor is read; while that
     *  takes time another package may be pressed, and the last one counts. When it cannot be read the row says so. */
    static void install(final Page p, final StoreList.Entry row) {
        if (row.localZip.length() > 0) {
            p.startActivity(PackageActivity.installIntent(p, row));
            return;
        }
        if (row.id.equals(asking)) return;
        asking = row.id;
        p.wrong.remove(row.id);
        p.poll(); // the button says so now
        final StoreList.Entry e = row.copy();
        background(new Runnable() {
            public void run() {
                boolean got = false;
                try {
                    Catalog.resolveOnline(p, e);
                    got = true;
                } catch (Throwable t) {
                    CrashLog.note("update.log", "descriptor " + e.name + ": " + t);
                }
                final boolean ok = got;
                p.handler.post(new Runnable() {
                    public void run() {
                        if (!e.id.equals(asking)) return;
                        asking = null;
                        // Not over another page or popup the user has gone to meanwhile
                        Page on = Page.top;
                        if (on == null || on.getClass() != p.getClass()) return;
                        if (!ok) on.wrong.put(e.id, on.getString(R.string.details_failed) + ". " + on.getString(R.string.details_failed_sum));
                        on.poll();
                        if (ok) on.startActivity(PackageActivity.installIntent(on, e));
                    }
                });
            }
        });
    }
}
