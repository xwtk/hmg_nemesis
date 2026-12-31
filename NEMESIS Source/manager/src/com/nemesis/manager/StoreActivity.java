package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** The Store: the updates in it, the sections set up in the portal, and all packages. What is on a USB drive is in My
 *  Packages. */
public class StoreActivity extends Page {
    /** By StoreList's orders; the last two are there while the catalog counts downloads. */
    private static final int[] SORTS = {R.string.sort_new, R.string.sort_old, R.string.sort_az, R.string.sort_za,
            R.string.sort_most, R.string.sort_fewest};

    /** So many packages are in the list at first, and come in with each Show More, as on the website. */
    private static final int STEP = 18;

    private int sort, most = STEP;
    private boolean compatible = true;
    /** The sections, by id, that show all their rows. */
    private final Set<String> whole = new HashSet<String>();
    private boolean onlineOk;
    private List<StoreList.Entry> onlineRows = new ArrayList<StoreList.Entry>();
    /** Catalog.takenAt of those. */
    private long shownAt;
    /** Packages on their way in or out, by id: their rows in My Packages, or null for one that waits for an answer. */
    private Map<String, Row> work = new HashMap<String, Row>();
    private String workSig = "";
    /** The sections on screen: they can come in after the packages. */
    private List<StoreList.Section> made;
    /** Where the list of all packages begins: the row of its buttons. */
    private int listAt;
    /** A load is running: the refresh icon turns. */
    private boolean busy;
    /** Loads asking the portal now. */
    private int fetches;
    /** "Loading…" shows only until there is first something to say. */
    private boolean onlineLoaded;
    /** The package whose details are on their way for the question about it: its button says so (install). */
    private static String asking;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (!open(STORE, false, getString(R.string.store), R.layout.store_tools, R.layout.list)) return;
        if (saved != null) {
            sort = saved.getInt("sort");
            compatible = saved.getBoolean("compatible", true);
        }
        StoreIcons.again();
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

    /** The updates, first in the Store, over whatever is on screen. */
    static void openUpdates(Context c) {
        c.startActivity(new Intent(c, StoreActivity.class).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        top();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("sort", sort);
        out.putInt("most", most);
        out.putBoolean("compatible", compatible);
        out.putStringArrayList("whole", new ArrayList<String>(whole));
    }

    /** Not in onCreate: the search field gets its text back here, which starts the list anew (top). */
    @Override
    protected void onRestoreInstanceState(Bundle saved) {
        super.onRestoreInstanceState(saved);
        most = saved.getInt("most", STEP);
        if (saved.getStringArrayList("whole") != null) whole.addAll(saved.getStringArrayList("whole"));
    }

    @Override
    boolean ready() {
        return Catalog.any();
    }

    /** Back from an install or uninstall popup too: installed state changed. */
    @Override
    protected void onResume() {
        super.onResume();
        if (rows == null) return;
        load(false);
    }

    /** Only the pictures: the whole list drawn again for every few that come in would make it stutter. */
    @Override
    void icons() {
        Icons.came();
        spin();
    }

    @Override
    void connection() {
        if (rows == null) return;
        if (online) {
            StoreIcons.again();
            load(false);
        } else {
            show();
        }
    }

    @Override
    void askAgain() {
        if (rows != null && fetches == 0) load(false);
    }

    /** An install that came or went changes its row; one that ended, what is installed. */
    @Override
    void poll() {
        super.poll();
        if (rows == null) return;
        if (!offline()) Catalog.findMissing(getApplicationContext());
        spin();
        // Someone else has got a list meanwhile, like the count of the updates: also when this page was told there is none
        if (!busy && Catalog.takenAt() != shownAt) load(false);
        Set<String> have = new HashSet<String>();
        for (StoreList.Entry e : onlineRows) if (e.isInstalled) have.add(e.id);
        List<Row> under = new ArrayList<Row>();
        Jobs.rows(this, have, under, new ArrayList<Row>());
        Map<String, Row> next = new HashMap<String, Row>();
        StringBuilder sig = new StringBuilder();
        for (String id : Downloads.busy(this, jobs)) next.put(id, null);
        for (Row r : under) {
            next.put(r.key, r);
            sig.append(r.looks());
        }
        wrong.keySet().removeAll(next.keySet());
        sig.append(next.keySet()).append(asking).append(wrong);
        if (!moved && made == Catalog.sections && sig.toString().equals(workSig)) return;
        boolean ended = moved || !next.keySet().containsAll(work.keySet());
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
        shownAt = hadAt;
        if (had != null && !onlineOk) {
            onlineLoaded = true;
            onlineOk = true;
            onlineRows = had;
        }
        show();
        background(new Runnable() {
            public void run() {
                try {
                    List<StoreList.Entry> rows = had == null ? null : StoreList.copy(had);
                    if (rows != null) {
                        Catalog.applyUnit(StoreActivity.this, rows);
                        Catalog.keep(rows, hadAt);
                        showOnline(g, rows, hadAt);
                    }
                    if (ask) {
                        try {
                            List<StoreList.Entry> got = Catalog.fetch(getApplicationContext(), force);
                            long at = Catalog.takenAt();
                            Catalog.applyUnit(StoreActivity.this, got);
                            Catalog.keep(got, at);
                            showOnline(g, got, at);
                            rows = got;
                        } catch (Throwable t) {
                            CrashLog.note("update.log", "catalog: " + t);
                            if (rows == null) showOnline(g, null, hadAt);
                        }
                    }
                    if (rows != null) {
                        describe(g, rows);
                        Icons.warm(StoreActivity.this, rows);
                    }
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

    /** null: the portal could not be reached and there is nothing cached. */
    private void showOnline(int g, final List<StoreList.Entry> rows, final long at) {
        post(g, new Runnable() {
            public void run() {
                onlineLoaded = true;
                onlineOk = rows != null;
                onlineRows = onlineOk ? rows : new ArrayList<StoreList.Entry>();
                shownAt = at;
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
        // Also when something went wrong: it does not say "Loading…" for good.
        onlineLoaded = true;
        PkgUpdates.saw(updates());
        show();
        Icons.came();
    }

    private List<StoreList.Entry> updates() {
        return offline() ? new ArrayList<StoreList.Entry>() : StoreList.updates(onlineRows);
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
        most = STEP;
        whole.clear();
        show();
        list.setSelection(0);
    }

    private void show() {
        String q = ((EditText) findViewById(R.id.search)).getText().toString().trim();
        findViewById(R.id.search_clear).setVisibility(q.length() > 0 ? View.VISIBLE : View.GONE);
        List<StoreList.Entry> ups = updates();
        // Sections that come in late go in over the packages: one who scrolled down to those keeps their place
        int first = list.getFirstVisiblePosition(), was = listAt;
        boolean keep = made == null && Catalog.sections != null && !rows.held() && q.length() == 0 && first > 0 && first >= was - 1
                && list.getChildCount() > 0;
        int y = keep ? list.getChildAt(0).getTop() - list.getListPaddingTop() : 0;
        if (!rows.held()) made = Catalog.sections;
        empty(!onlineLoaded ? null : getText(q.length() > 0 ? R.string.store_no_match : R.string.empty_store));
        List<Row> out = new ArrayList<Row>();
        // Out of reach it says only that: no list from before.
        if (offline() && (onlineLoaded || !online)) out.add(offlineRow());
        else online(out, ups, q);
        rows.show(out);
        if (keep) list.setSelectionFromTop(first + listAt - was, y);
        spin();
    }

    /** No connection, or one that the Store does not answer on: then it is asked again now and then (askAgain). */
    private Row offlineRow() {
        int why = Catalog.why;
        Row r = Row.banner(Bar.Kind.WARN, getString(R.string.store_offline), getString(!online ? R.string.store_offline_sum
                : why == LinkRule.DATE ? R.string.store_date : why == LinkRule.NO_NET ? R.string.store_no_net : R.string.store_silent));
        return !online ? r : r.act(getString(R.string.retry), Btn.PLAIN, fetches > 0 ? null : new Runnable() {
            public void run() {
                load(true);
            }
        });
    }

    /** The updates, then the sections set up in the portal, and all packages. A search leaves only the updates and the
     *  packages that match. */
    private void online(List<Row> out, List<StoreList.Entry> ups, String q) {
        boolean all = q.length() == 0;
        List<StoreList.Entry> now = new ArrayList<StoreList.Entry>(), left = new ArrayList<StoreList.Entry>();
        for (StoreList.Entry e : ups) {
            if (!StoreList.matches(e, q)) continue;
            now.add(e);
            if (!work.containsKey(e.id)) left.add(e);
        }
        // Update All takes every update there is, so it is not over a search's few.
        if (!now.isEmpty()) out.add(updateHead(this, R.string.sec_updates, now.size(), left, all, false));
        for (StoreList.Entry e : now) {
            Row r = updateRow(this, e, e.name, e.installed).icon(icon(e)).tap(page(e));
            out.add(r);
            // One under way keeps its place, and shows how far it is.
            if (left.contains(e)) continue;
            r.acts.clear();
            underWay(r);
        }
        // As on the website, a package can be in several of them, and is in the list below as well.
        if (all && made != null) for (StoreList.Section s : made) {
            if (s.rows()) section(out, s.id, s.title, StoreList.of(s, onlineRows), s.list);
            else cards(out, s.id, s.title, StoreList.of(s, onlineRows), s.list, "numbers".equals(s.view));
        }
        List<StoreList.Entry> some = StoreList.view(onlineRows, q, !compatible, sort);
        int held = some.isEmpty() && compatible ? StoreList.view(onlineRows, q, true, sort).size() : 0;
        if (some.isEmpty() && held == 0) return;
        if (all) {
            // Without anything above, the whole list is one and needs no name.
            if (!out.isEmpty()) out.add(Row.head(getString(R.string.all_packages)));
            listAt = out.size();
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
        int n = Math.min(most, some.size());
        for (StoreList.Entry e : some.subList(0, n)) out.add(plain(e));
        if (n == some.size()) return;
        out.add(more(n, some.size(), new Runnable() {
            public void run() {
                most += STEP;
                show();
            }
        }));
    }

    /** Under the first n of a list of all. */
    private Row more(int n, int all, Runnable tap) {
        return new Row(Row.ROW, "", "", "").value(getString(R.string.shown_of).replace("%a", String.valueOf(n))
                .replace("%b", String.valueOf(all)), 0).act(getString(R.string.show_more), Btn.PLAIN, tap);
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
                                most = STEP;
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
                most = STEP;
                show();
            }
        };
    }

    /** A package of the catalog. A tap opens its page: nothing is installed from here. */
    private Row row(StoreList.Entry e) {
        return new Row(Row.ROW, e.id, e.name, e.shortDesc).icon(icon(e)).tap(page(e));
    }

    /** A section as cards. key: its own on the page. kind: what it lists (StoreList.Section.list). */
    private void cards(List<Row> out, String key, String title, List<StoreList.Entry> some, String kind, boolean numbers) {
        if (some.isEmpty()) return;
        Row r = new Row(Row.PICK, key, title, "");
        r.cards = new Row[some.size()];
        for (int i = 0; i < r.cards.length; i++) {
            r.cards[i] = card(some.get(i), kind);
            if (numbers) r.cards[i].place = i + 1;
        }
        out.add(r);
    }

    private Row card(StoreList.Entry e, String kind) {
        Row r = row(e);
        r.ours = !e.community;
        r.livepatch = e.livepatch;
        if (work.containsKey(e.id)) return underWay(r);
        r.votes = votes(this, e, 18);
        boolean isNew = "new".equals(kind);
        // Where it is about news, which version and since when; else how popular it is.
        String n = isNew || "updated".equals(kind) ? e.version + ", " + date(this, isNew ? e.added : e.published)
                : e.downloads == 0 ? "" : getResources().getQuantityString(R.plurals.downloads,
                (int) Math.min(e.downloads, Integer.MAX_VALUE), StoreList.count(e.downloads));
        return r.value(!e.isInstalled ? n : n.length() == 0 ? getString(R.string.installed_tag)
                : getString(R.string.downloads_installed).replace("%s", n), 0);
    }

    /** A section as rows, each with a button: the first few, and all with Show More. key, kind: as for cards. */
    private void section(List<Row> out, final String key, String head, List<StoreList.Entry> some, String kind) {
        if (!some.isEmpty()) out.add(Row.head(head));
        int n = whole.contains(key) ? some.size() : StoreList.first(some.size());
        for (final StoreList.Entry e : some.subList(0, n)) {
            Row r = row(e);
            if ("updated".equals(kind) && e.changelog.length() > 0) r.summary = e.changelog;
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
        if (n < some.size()) out.add(more(n, some.size(), new Runnable() {
            public void run() {
                whole.add(key);
                show();
            }
        }));
    }

    /** Over the n updates, here and in My Packages: how many, and one button for all that are left to press when
     *  that is two or more. title: what they are. usb: the USB drive's own, not the Store's. */
    static Row updateHead(final Page p, int title, int n, final List<StoreList.Entry> left, boolean all, final boolean usb) {
        Row head = Row.head(p.getString(title) + " (" + n + ")");
        return left.size() < 2 || !all ? head : head.act(p.getString(R.string.update_all), Btn.PLAIN, new Runnable() {
            public void run() {
                p.startActivity(DialogActivity.updateAllIntent(p, left, usb));
            }
        });
    }

    /** "4.0.0 -> 4.1.0, what changed", the arrow drawn. */
    static CharSequence updateText(Context c, StoreList.Entry e, String have) {
        SpannableStringBuilder s = ArrowSpan.join(c, have, e.version);
        return e.changelog.length() > 0 ? s.append(", ").append(e.changelog) : s;
    }

    /** That, and its Update button. */
    static Row updateRow(final Page p, final StoreList.Entry e, String name, String have) {
        Row r = new Row(Row.ROW, e.id, name, updateText(p, e, have));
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
                .icon(icon(e)).tap(page(e));
        if (work.containsKey(e.id)) return underWay(r);
        r.faint = not;
        if (not && !e.isInstalled) return r.value(getString(R.string.not_for_unit_short), R.color.warn);
        String stands = e.isInstalled ? getString(R.string.installed_tag) : e.version;
        CharSequence votes = Ui.narrow(this) ? "" : votes(this, e, 20);
        return r.value(votes.length() == 0 ? stands : TextUtils.concat(votes, "      ", stands), 0);
    }

    /** Thumbs up and down with their numbers, the icons size dp wide; "" for a package without feedback. */
    static CharSequence votes(Context c, StoreList.Entry e, int size) {
        return e.up + e.down == 0 ? "" : TextUtils.concat(Glyph.text(c, Glyph.THUMB_UP, size, StoreList.count(e.up)), "   ",
                Glyph.text(c, Glyph.THUMB_DOWN, size, StoreList.count(e.down)));
    }

    /** What is happening to the package now, in place of its summary. */
    private Row underWay(Row r) {
        return underWay(this, r, work.get(r.key));
    }

    /** job: its row in My Packages, or null for one that waits for an answer. */
    static Row underWay(Context c, Row r, Row job) {
        if (job == null) return r.value(c.getString(R.string.waiting_confirm), R.color.accent);
        r.summary = job.summary;
        r.dots = job.dots;
        r.pct = job.pct;
        return r.value(job.value, 0);
    }

    private Runnable page(final StoreList.Entry e) {
        return new Runnable() {
            public void run() {
                hideKeyboard();
                startActivity(PackageActivity.intent(StoreActivity.this, e, null));
            }
        };
    }

    /** A favicon from the installed package or the USB drive, else the catalog's. */
    static String icon(StoreList.Entry e) {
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
