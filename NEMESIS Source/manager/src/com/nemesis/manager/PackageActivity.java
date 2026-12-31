package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.SpannableStringBuilder;
import android.text.format.DateFormat;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

/** One package, installed or not: what it is, where it stands and what there is to do with it, then rows for what needs
 *  a word or can be set, and under them what there is to read. What it runs is in Services. Read again each time it
 *  shows, and when an install or uninstall of it ends. */
public class PackageActivity extends Page {
    private String id;
    /** A package on the stick: the stick's folder and the zip in it. */
    private String root, path;
    /** The Store's or the stick's row; null when neither is known to have this package. */
    private StoreList.Entry entry;
    /** What the USB drive has for it, when the page was not opened from there: an update, or any copy of a damaged one. */
    private StoreList.Entry stick;
    /** pkg-info of the installed one; null when it is not installed. */
    private Map<String, String> have;
    /** Why the installed one does not quite fit this unit. */
    private String why = "";
    /** Its log, the last written one when it has several. */
    private String log;
    /** Its Android app, when it has one that opens by itself. */
    private String app;
    /** When this version was installed, and what its folder holds; 0 until that is added up. */
    private long since, space;
    /** The Store or the stick has an older version than the installed one. */
    private boolean older;
    private boolean wasInstalled, loading, failed;
    /** Why the zip on the USB drive could not be read. */
    private String unread = "";
    /** Android made this page anew, for day or night say: what it said still counts. */
    private boolean remade;
    /** entry has its details: they stay on screen while they are read again. */
    private boolean known;
    /** How its job's row looked last; empty without one. */
    private String jobLooks = "";
    /** What its script printed, or why it did not launch, until that is closed; empty for nothing. */
    private String said = "";
    private boolean saidBad;
    private boolean hadJob;
    /** The texts on screen (read). */
    private String texts = "";
    /** Its settings, when it has any. */
    private PkgSettings settings;
    /** Those opened, the last one from the one before it: that one shows in place of the page. */
    private final List<SettingPane> panes = new ArrayList<SettingPane>();

    /** The page of a Store row or a stick's: one with its zip set. */
    static Intent intent(Page from, StoreList.Entry e, String root) {
        Intent i = new Intent(from, PackageActivity.class);
        i.putExtra("nemesis_id", e.id);
        i.putExtra("section", from.section);
        i.putExtra("store_name", e.name);
        i.putExtra("store_short", e.shortDesc);
        i.putExtra("store_version", e.version);
        i.putExtra("store_published", e.published);
        i.putExtra("store_changelog", e.changelog);
        i.putExtra("store_community", e.community);
        if (root != null && e.path.length() > 0) {
            i.putExtra("store_root", root);
            i.putExtra("store_path", e.path);
        }
        return i;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent i = getIntent();
        id = or(i.getStringExtra("nemesis_id"), "");
        root = i.getStringExtra("store_root");
        path = i.getStringExtra("store_path");
        if (!open(i.getIntExtra("section", PACKAGES), true, getString(R.string.details), 0, R.layout.list)) return;
        list.addHeaderView(getLayoutInflater().inflate(R.layout.package_body, list, false), null, false);
        list.addFooterView(foot(), null, false);
        if (id.length() == 0 && root == null) {
            Ui.close(this);
            return;
        }
        remade = savedInstanceState != null;
        if (store()) Shots.open(this, id);
        if (remade) {
            said = savedInstanceState.getString("said", "");
            saidBad = savedInstanceState.getBoolean("said_bad");
            for (String key : savedInstanceState.getStringArrayList("panes")) {
                settings = PkgSettings.of(id);
                PkgSetting s = settings.find(key);
                if (s != null) open(s);
            }
        }
        entry = fresh();
        if (entry != null) show();
    }

    /** Under the rows: the texts, and the facts beside them, or under them on a narrow screen. */
    private View foot() {
        LinearLayout foot = (LinearLayout) getLayoutInflater().inflate(R.layout.package_facts, list, false);
        LinearLayout facts = (LinearLayout) foot.findViewById(R.id.facts);
        facts.setBackgroundDrawable(Look.card(this, 18));
        // Not a drawable in res: Android 4.4 would keep the colour of the night for the day.
        GradientDrawable line = new GradientDrawable();
        line.setColor(getResources().getColor(R.color.line));
        line.setSize(0, Ui.dp(this, 1));
        facts.setDividerDrawable(line);
        if (Ui.narrow(this)) {
            foot.setOrientation(LinearLayout.VERTICAL);
            for (int i = 0; i < 2; i++) foot.getChildAt(i).setLayoutParams(
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        return foot;
    }

    /** The row this page was opened with, or what the last look at the Store or the stick knows of it. */
    private StoreList.Entry fresh() {
        Intent i = getIntent();
        StoreList.Entry e;
        if (i.hasExtra("store_name")) {
            e = new StoreList.Entry();
            e.id = id;
            e.name = i.getStringExtra("store_name");
            e.shortDesc = or(i.getStringExtra("store_short"), "");
            e.version = or(i.getStringExtra("store_version"), "");
            e.published = or(i.getStringExtra("store_published"), "");
            e.changelog = or(i.getStringExtra("store_changelog"), "");
            e.community = i.getBooleanExtra("store_community", false);
            if (path != null) e.path = path;
        } else {
            e = PkgUpdates.of(id, have == null ? null : have.get("installed-version"));
            if (e == null) e = Catalog.known(id);
        }
        if (stick != null && !storeFirst(e)) e = stick;
        return e == null ? null : e.copy();
    }

    /** Whether e, the Store's, goes before what the USB drive has. As new as that, the drive saves the download; but a
     *  page opened from an update in the Store is about that one. */
    private boolean storeFirst(StoreList.Entry e) {
        if (e == null || !online || Catalog.noAnswer) return false;
        return UpdateRule.compare(stick.version, e.version) < 0
                || section == STORE && !damaged() && UpdateRule.compare(e.version, or(have.get("installed-version"), "")) > 0;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (rows == null) return;
        if (settings != null && have != null) show(); // what was just answered in a popup
        reload();
    }

    private void reload() {
        final int g = ++gen;
        loading = true;
        failed = false;
        background(new Runnable() {
            public void run() {
                boolean early = Queue.busy(id);
                final Cli.Result r = id.length() == 0 ? null : Cli.exec("pkg-info", id);
                final boolean during = early || Queue.busy(id);
                final Map<String, String> m = r == null ? null : Cli.fields(r.out);
                final boolean in = m != null && r.rc == 0 && "1".equals(m.get("installed")), whole = in && Catalog.whole(m);
                String last = null;
                if (in) for (String key : LogActivity.services())
                    if (key.startsWith(id + "/") && (last == null || written(key) > written(last))) last = key;
                final String newest = last;
                // An install writes every file anew, so the descriptor's time is when this version went in.
                final File dir = new File("/data/nemesis/apps", id);
                final long at = in ? new File(dir, "NEMESIS.data").lastModified() : 0;
                final String android = in ? AppList.of(PackageActivity.this, id) : null;
                final PkgSettings had = settings, its = whole && "1".equals(m.get("settings")) ? PkgSettings.of(id) : null;
                final Cli.Result list = its != null && had == null ? Cli.exec("setting", "list", id) : null;
                post(g, new Runnable() {
                    public void run() {
                        if (!in && wasInstalled && section != STORE && root == null) {
                            // Uninstalled from here: back to the list it was opened from
                            Ui.close(PackageActivity.this);
                            return;
                        }
                        wasInstalled |= in;
                        // A job can be over before poll() sees it: what was read during one is read again after it.
                        hadJob |= during;
                        have = in ? m : null;
                        why = in ? StoreList.reasons(r.out) : "";
                        log = newest;
                        app = android;
                        since = at;
                        settings(its, list);
                        StoreList.Entry usb = onStick();
                        boolean moved = !zip(usb).equals(zip(stick));
                        stick = usb;
                        if (entry == null || moved) {
                            entry = fresh();
                            known = false;
                        }
                        if (entry != null) {
                            entry.isInstalled = whole;
                            entry.installed = whole ? or(m.get("installed-version"), "") : "";
                        }
                        // Without a connection an installed one shows only what is on the unit or the stick.
                        if (in && !online && root == null && entry != null && entry.localZip.length() == 0)
                            entry = stick == null ? null : stick.copy();
                        known &= entry != null;
                        loading = entry != null && !known;
                        show();
                        if (entry != null) resolve(g);
                        else if (!in) Ui.close(PackageActivity.this);
                    }
                });
                if (!whole) return;
                // A big package takes a while to add up.
                final long size = sizeOf(dir, canonical(dir), g);
                post(g, new Runnable() {
                    public void run() {
                        space = size;
                        facts(entry, true);
                    }
                });
            }
        });
    }

    /** first: they were just read, for the page's first look. */
    private void settings(PkgSettings its, Cli.Result first) {
        settings = its;
        if (its == null) return;
        if (first != null) {
            if (!remade) its.opened();
            its.take(first);
        }
        if (resumed) its.resume(new Runnable() {
            public void run() {
                if (settings != null && settings.gone) reload();
                else show();
            }
        });
    }

    @Override
    protected void onPause() {
        if (settings != null) settings.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        Shots.close(this, isChangingConfigurations());
        super.onDestroy();
    }

    private StoreList.Entry onStick() {
        return have == null || root != null ? null : Stick.copy(id, damaged() ? null : or(have.get("installed-version"), ""));
    }

    /** A USB drive came or went, perhaps with a copy of it. */
    @Override
    void stick() {
        if (rows != null && !zip(onStick()).equals(zip(stick))) reload();
    }

    /** Tells one zip from another, also under the same name. */
    private static String zip(StoreList.Entry e) {
        return e == null ? "" : e.localZip + e.stamp;
    }

    private static long written(String log) {
        return LogActivity.file(log).lastModified();
    }

    /** What dir holds, as far as this app can see into it. Links are not followed: there a file's canonical path is
     *  not the one it has in dir. Ends early when the page has loaded again since g. */
    private long sizeOf(File dir, String path, int g) {
        long n = 0;
        File[] in = dir.listFiles();
        if (in != null) for (File f : in) {
            if (g != gen) break;
            String own = path + "/" + f.getName();
            if (own.equals(canonical(f))) n += f.isDirectory() ? sizeOf(f, own, g) : f.length();
        }
        return n;
    }

    private static String canonical(File f) {
        try {
            return f.getCanonicalPath();
        } catch (IOException e) {
            return "";
        }
    }

    /** What the portal or the zip says of it. */
    private void resolve(final int g) {
        final StoreList.Entry row = fresh(), e = row == null ? entry.copy() : row;
        background(new Runnable() {
            public void run() {
                boolean bad = false;
                String text = "";
                try {
                    if (root != null) Catalog.resolveUsb(e, root, null);
                    else if (e.localZip.length() == 0) Catalog.resolveOnline(PackageActivity.this, e);
                } catch (Throwable t) {
                    bad = true;
                    CrashLog.note("update.log", "descriptor " + e.name + ": " + t);
                    if (root != null) text = unread(or(t.getMessage(), ""));
                }
                Shots.again();
                final boolean fail = bad;
                final String cause = text;
                post(g, new Runnable() {
                    public void run() {
                        boolean named = id.length() == 0 && e.id.length() > 0;
                        // The Store does not answer: what the USB drive has can be had all the same.
                        boolean drive = fail && root == null && stick != null;
                        entry = drive ? stick.copy() : e;
                        loading = false;
                        failed = fail && !drive;
                        unread = cause;
                        known = !failed;
                        // A stick's zip names its package only now.
                        if (named) {
                            id = e.id;
                            reload();
                        } else {
                            show();
                            // Screenshots that came in behind another page, or may be asked for again
                            if (e.shots.length > 0) rows.redraw();
                        }
                    }
                });
            }
        });
    }

    /** said: pkg-info's reason. */
    private String unread(String said) {
        if (Stick.mounts().length() == 0) return getString(R.string.stick_out);
        if (said.startsWith("missing zip")) return getString(R.string.stick_no_file).replace("%s", path);
        String wrong = StoreList.invalid(said);
        return wrong == null ? getString(R.string.invalid) : getString(R.string.stick_invalid).replace("%s", wrong);
    }

    @Override
    void connection() {
        super.connection();
        if (rows != null) reload();
    }

    /** Its download or job comes and goes on its own. */
    @Override
    void poll() {
        super.poll();
        if (rows == null) return;
        if (settings != null) settings.poll();
        // The Store's list came in after this page did, and has what repairs a damaged one.
        if (entry == null && damaged() && online && root == null && (entry = fresh()) != null) reload();
        Row job = job();
        String looks = job == null ? "" : job.looks();
        boolean ended = job == null && (hadJob || moved);
        hadJob = job != null;
        if (!ended && looks.equals(jobLooks)) return;
        jobLooks = looks;
        if (ended) reload();
        else show();
    }

    @Override
    void icons() {
        super.icons();
        icon();
        for (SettingPane s : panes) s.redraw();
    }

    /** The installed one's own icon, else the Store's or the stick's. */
    private void icon() {
        String own = have == null ? "" : or(have.get("favicon"), "");
        Icons.set((ImageView) findViewById(R.id.pkg_icon), own.length() > 0 ? own
                : entry != null && entry.favicon.length() > 0 ? entry.favicon : Icons.forId(id));
    }

    private Row job() {
        List<Row> any = new ArrayList<Row>();
        Jobs.rows(this, have == null ? Collections.<String>emptySet() : Collections.singleton(id), any, any);
        for (Row r : any) if (r.key.equals(id) && id.length() > 0) return r;
        return null;
    }

    /** Installed, but its files are missing or cannot be read: there is only its name. */
    private boolean damaged() {
        return have != null && !Catalog.whole(have);
    }

    /** The version from before a stopped update is still on the unit. */
    private boolean kept() {
        return damaged() && "1".equals(have.get("kept"));
    }

    /** What happened to it, and what each button does about it. */
    private String damagedText(StoreList.Entry e) {
        String s = getString(kept() ? R.string.damaged_cut : R.string.damaged_lost);
        if (kept()) s += " " + getString(R.string.damaged_restore);
        if (e != null && !failed && e.version.length() > 0 && (e.compat == StoreList.FULL || e.compat == StoreList.PARTIAL))
            s += " " + getString(e.localZip.length() > 0 ? R.string.damaged_usb : R.string.damaged_store).replace("%s", e.version);
        else if (!kept()) s += " " + getString(R.string.damaged_none);
        return s;
    }

    private void show() {
        // What is over and under the rows shows also when there is no row.
        list.setEmptyView(null);
        findViewById(R.id.empty).setVisibility(View.GONE);
        StoreList.Entry e = entry, listed = Catalog.known(id);
        // A damaged one shows as what the Store or the stick has to repair it with.
        boolean in = have != null && !damaged();
        Row job = job();
        boolean damaged = damaged() && job == null;
        String ver = in ? or(have.get("installed-version"), or(have.get("package-version"), "")) : e == null ? "" : e.version;
        icon();
        text(R.id.pkg_name, have != null ? or(have.get("name"), id) : e == null ? id : e.name);
        String brief = in ? StoreList.unescape(or(have.get("short-desc"), "")) : e == null ? "" : e.shortDesc;
        Ui.say((TextView) findViewById(R.id.pkg_short), brief);
        Ui.say((TextView) findViewById(R.id.pkg_stands), stands(listed));
        int newer = e == null || !in || loading || failed ? 0 : StoreList.against(e, ver);
        fact(R.id.fact_version, R.string.version, damaged ? "" : newer > 0 ? ArrowSpan.join(this, ver, e.version) : ver);
        pill(R.id.pkg_damaged, damaged ? getString(R.string.damaged) : "", R.color.warn);
        Boolean ours = null;
        if (listed != null) ours = !listed.community;
        else if (e != null && e.community) ours = false;
        Look.tags(list, ours, listed != null && listed.livepatch);
        fit(e, in);
        older = newer < 0;
        facts(e, in);

        List<Row> out = new ArrayList<Row>(), read = new ArrayList<Row>();
        if (job != null && job.tall) out.add(jobRow(job));
        if (damaged) out.add(trouble(warning(R.string.damaged_title, damagedText(e)), "restore"));
        if (said.length() > 0 || saidBad) out.add(saidRow());
        boolean other = job == null && newer != 0;
        if (other && (newer < 0 || e.localZip.length() > 0)) out.add(otherVersion(e, newer > 0));
        else if (newer > 0 && e.localZip.length() == 0 && e.changelog.length() > 0) read.add(otherVersion(e, true));
        if (in && !other) warnings(StoreList.compatOf(have.get("compat")), StoreList.isLegacy(have.get("version")), why, out);
        else if (e != null && !loading) warnings(e.compat, e.legacy, e.reasons, out);
        if (failed) {
            out.add(Row.tall(getString(R.string.details_failed),
                    root != null ? unread : getString(R.string.details_failed_sum))
                    .act(getString(R.string.retry), Btn.PLAIN, new Runnable() {
                public void run() {
                    reload();
                }
            }));
        }
        if (settings != null) settings.restart(this);
        Row launch = autoLaunch();
        boolean usable = !Queue.busy(id);
        List<Row> its = new ArrayList<Row>();
        if (in && settings != null) settings.rows(this, "", usable, its);
        if (!its.isEmpty()) {
            // Faint, not gone, while there is nothing to reset: with a button the head is higher.
            out.add(Row.head(getString(R.string.settings)).act(getString(R.string.reset), Btn.PLAIN,
                    !usable || !settings.changed() ? null : new Runnable() {
                public void run() {
                    settings.askReset(PackageActivity.this, or(have.get("name"), id));
                }
            }));
            out.addAll(its);
        }
        if (launch != null) out.add(launch);
        if (e != null && e.shots.length > 0 && store()) out.add(shots(e));
        if (loading && e != null) out.add(Row.load());
        String about = in ? StoreList.unescape(or(have.get("detailed-desc"), "")) : e == null ? "" : e.detailedDesc;
        if (about.length() > 0) read.add(Row.tall(getString(R.string.about), about));
        String news = in ? StoreList.unescape(or(have.get("changelog"), "")) : e == null ? "" : e.changelog;
        // An update tells its own.
        if (news.length() > 0 && newer <= 0) read.add(Row.tall(getString(R.string.whats_new), news));
        depends(in ? have.get("depends") : e == null ? null : e.depends, read);
        feedback(listed, read);
        read(read);
        rows.show(out);
        progress(job);
        buttons(e, in, job, newer);
        while (!panes.isEmpty() && (settings == null || !last().there())) pop();
        if (!panes.isEmpty()) last().show();
    }

    /** How popular it is in the Store, and how old: "1.9k downloads • Updated Dec 30, 2026". */
    private String stands(StoreList.Entry e) {
        if (e == null || root != null) return "";
        String n = StoreActivity.downloads(this, e);
        if (e.published.length() == 0) return n;
        return n + (n.length() > 0 ? " • " : "") + getString(R.string.updated_on).replace("%s", StoreActivity.date(this, e.published));
    }

    /** The texts, each a title and what is under it. */
    private void read(List<Row> all) {
        StringBuilder now = new StringBuilder();
        for (Row r : all) now.append(r.looks());
        if (now.toString().equals(texts)) return;
        texts = now.toString();
        ViewGroup box = (ViewGroup) findViewById(R.id.pkg_texts);
        box.removeAllViews();
        for (Row r : all) {
            View v = getLayoutInflater().inflate(R.layout.package_text, box, false);
            ((TextView) v.findViewById(R.id.text_head)).setText(r.title);
            ((TextView) v.findViewById(R.id.text_body)).setText(r.summary);
            box.addView(v);
        }
    }

    /** A job under way, in the place of the buttons. One that waits for the user is a row (jobRow). */
    private void progress(Row job) {
        boolean on = job != null && !job.tall;
        findViewById(R.id.pkg_job).setVisibility(on ? View.VISIBLE : View.GONE);
        if (!on) return;
        TextView says = (TextView) findViewById(R.id.pkg_job_says);
        says.setText(job.summary);
        says.setTextColor(getResources().getColor(job.summaryColor == 0 ? R.color.soft : job.summaryColor));
        findViewById(R.id.pkg_job_far).setVisibility(job.pct == -2 ? View.GONE : View.VISIBLE);
        if (job.pct != -2) ((SweepBar) findViewById(R.id.pkg_job_bar)).setPct(job.pct);
        text(R.id.pkg_job_value, job.value);
    }

    // ---- a setting in place of the page ----

    private SettingPane last() {
        return panes.get(panes.size() - 1);
    }

    /** What is under the pane at i: another one, or the page. */
    private View under(int i) {
        return i == 0 ? (View) list.getParent() : panes.get(i - 1).view;
    }

    void open(PkgSetting s) {
        ViewGroup body = (ViewGroup) under(0).getParent();
        boolean again = remade && have == null;
        if (!again) turn(Stage.FURTHER, true);
        under(panes.size()).setVisibility(View.GONE);
        panes.add(new SettingPane(this, settings, s, body, again));
        body.addView(last().view);
        openedAt = SystemClock.uptimeMillis();
        last().show();
        last().opened();
    }

    private void pop() {
        SettingPane s = last();
        s.closed();
        ((ViewGroup) s.view.getParent()).removeView(s.view);
        panes.remove(s);
        under(panes.size()).setVisibility(View.VISIBLE);
        if (panes.isEmpty()) title(getString(R.string.details));
    }

    /** The page again: it tells what becomes of what was just pressed. */
    private void home() {
        if (!panes.isEmpty()) turn(Stage.BACK, true);
        while (!panes.isEmpty()) pop();
    }

    boolean shows(SettingPane s) {
        return !isFinishing() && !isDestroyed() && !panes.isEmpty() && last() == s;
    }

    /** s is done with. */
    void close(SettingPane s) {
        if (shows(s)) onBackPressed();
    }

    /** From a setting to where it was opened. */
    @Override
    public void onBackPressed() {
        if (panes.isEmpty()) {
            super.onBackPressed();
            return;
        }
        turn(Stage.BACK, true);
        pop();
        show();
    }

    /** Whether its app opens by itself, or null when it has none. */
    private Row autoLaunch() {
        if (app == null) return null;
        return Row.tall(getString(R.string.auto_launch), getString(R.string.auto_launch_sum))
                .box(AutoLaunch.load(this).contains(app)).tap(new Runnable() {
            public void run() {
                AutoLaunch.toggle(PackageActivity.this, app);
                show();
            }
        });
    }

    private void pill(int res, CharSequence text, int color) {
        Look.pill((TextView) findViewById(res), text, color);
    }

    /** How the package fits this unit: the installed one's own word, else the Store's or the stick's. */
    private void fit(StoreList.Entry e, boolean in) {
        int c = in ? StoreList.compatOf(have.get("compat")) : e == null || loading ? StoreList.UNKNOWN : e.compat;
        if (c == StoreList.FULL && (in ? StoreList.isLegacy(have.get("version")) : e.legacy)) c = StoreList.PARTIAL;
        pill(R.id.pkg_fit, c == StoreList.UNKNOWN ? "" : getString(c == StoreList.FULL ? R.string.fits
                : c == StoreList.NONE ? R.string.not_for_unit : R.string.legacy_short), c == StoreList.FULL ? R.color.good : R.color.warn);
    }

    /** Its dates, size, id and source. The version over them is show()'s. */
    private void facts(StoreList.Entry e, boolean in) {
        long size = in ? space : e == null ? 0 : e.size;
        // An older version's date is not the installed one's.
        fact(R.id.fact_published, R.string.published, e == null || older || e.published.length() == 0 ? ""
                : StoreActivity.date(this, e.published));
        fact(R.id.fact_size, R.string.size, size > 0 ? Jobs.mb(size) : loading ? "…" : "");
        // Before 2016 the clock was not set.
        fact(R.id.fact_installed, R.string.installed_tag, in && UpdateRule.clockSane(since)
                ? DateFormat.getMediumDateFormat(this).format(new Date(since)) : "");
        // A long id may go on after a dot.
        fact(R.id.fact_id, R.string.package_id, id.replace(".", ".\u200b"));
        fact(R.id.fact_source, R.string.source, e == null ? ""
                : Uri.decode(e.repository).replaceFirst("^https?://(www\\.)?", "").replaceFirst("/+$", ""));
    }

    private void fact(int res, int name, CharSequence value) {
        View v = findViewById(res);
        v.setVisibility(value.length() > 0 ? View.VISIBLE : View.GONE);
        ((TextView) v.findViewById(R.id.fact_name)).setText(name);
        ((TextView) v.findViewById(R.id.fact_value)).setText(value);
    }

    /** The row of a job that waits for the user, without the icon and name this page already shows. */
    private Row jobRow(Row job) {
        Row r = Row.tall(getString(R.string.sec_attention), job.summary);
        r.summaryColor = job.summaryColor;
        r.acts.addAll(job.acts);
        return r;
    }

    /** The Store or the stick has another version than the one installed: what it brings. Its button is with the others. */
    private Row otherVersion(StoreList.Entry e, boolean newer) {
        boolean stick = e.localZip.length() > 0;
        return Row.tall(getString(stick ? newer ? R.string.on_stick : R.string.on_stick_older
                : newer ? R.string.whats_new_in : R.string.in_store_older)
                .replace("%s", e.version), e.changelog);
    }

    /** It is the text the car itself compared. */
    private void warnings(int compat, boolean legacy, String why, List<Row> out) {
        if (compat == StoreList.FULL) why = "";
        if (legacy) why = getString(R.string.legacy_warning) + (why.length() > 0 ? "\n" + why : "");
        if (compat != StoreList.NONE && why.length() == 0) return;
        out.add(warning(compat == StoreList.NONE ? R.string.not_for_unit : R.string.legacy_short,
                why.length() > 0 ? why : getString(R.string.risk_note)));
    }

    private Row warning(int title, String text) {
        Row r = Row.tall(getString(title), text);
        r.titleColor = R.color.warn;
        r.warn = true;
        return r;
    }

    /** Opened from the Store: then it has the package's screenshots. */
    private boolean store() {
        return ShotRule.shown(section == STORE, root != null);
    }

    private Row shots(final StoreList.Entry e) {
        Row r = new Row(Row.SHOTS, "", getString(R.string.screenshots), "");
        r.wide = e.wideShots;
        r.cards = new Row[e.shots.length];
        for (int i = 0; i < r.cards.length; i++) {
            final int at = i;
            r.cards[i] = new Row(Row.ROW, e.smallShots[i], getString(R.string.screenshot_n).replace("%s", String.valueOf(i + 1)), "").tap(new Runnable() {
                public void run() {
                    startActivity(ShotActivity.intent(PackageActivity.this, e, at));
                }
            });
        }
        return r;
    }

    /** depends=: what it needs, then what it cannot be installed with. */
    private void depends(String depends, List<Row> out) {
        StringBuilder needs = new StringBuilder(), bad = new StringBuilder();
        for (String item : or(depends, "").split(",")) {
            item = item.trim();
            boolean not = item.startsWith("!");
            if (not) item = item.substring(1).trim();
            if (item.length() == 0) continue;
            int at = item.indexOf('@');
            String spec = at < 0 ? "" : spec(item.substring(at + 1).trim());
            StringBuilder to = not ? bad : needs;
            to.append(to.length() > 0 ? "\n" : "").append(StoreList.nameOf((at < 0 ? item : item.substring(0, at)).trim()))
                    .append(spec.length() > 0 ? " (" + spec + ")" : "");
        }
        if (needs.length() > 0) out.add(Row.tall(getString(R.string.needs), needs));
        if (bad.length() > 0) out.add(Row.tall(getString(R.string.conflicts), bad));
    }

    /** What people said about it in the Store: thumbs up and down, then what went wrong. e: the Store's, null for none. */
    private void feedback(StoreList.Entry e, List<Row> out) {
        if (e == null || e.up + e.down == 0) return;
        SpannableStringBuilder s = new SpannableStringBuilder(StoreActivity.votes(this, e, 22));
        for (int i = 0; i < e.why.length; i++) if (e.why[i] > 0) s.append("\n")
                .append(getString(DialogActivity.reasonLabel(FeedbackRule.REASONS[i]))).append(": ").append(StoreList.count(e.why[i]));
        out.add(Row.tall(getString(R.string.feedback_store), s));
    }

    /** A depends spec in words (the Packages wiki page): ">=1.2" is "1.2 or newer". */
    private String spec(String s) {
        if ("any".equals(s)) return "";
        if (s.startsWith(">=")) return getString(R.string.spec_newer).replace("%s", s.substring(2));
        if (s.startsWith("<=")) return getString(R.string.spec_older).replace("%s", s.substring(2));
        int dash = s.indexOf('-');
        return dash > 0 ? getString(R.string.spec_range, s.substring(0, dash), s.substring(dash + 1)) : s;
    }

    /** newer: e is an update of the installed one (1), an older version (-1), or no other at all (0). */
    private void buttons(final StoreList.Entry e, boolean in, Row job, int newer) {
        CharSequence tn = null, ta = null, tb = null;
        int ln = Btn.PLAIN, la = Btn.MAIN;
        Runnable a = null, b = null, get = new Runnable() {
            public void run() {
                install(e);
            }
        }, n = get;
        if (job != null) {
            // One that runs already has none: it cannot be called back.
            if (!job.tall) for (Row.Act x : job.acts) if (x.glyph != null) {
                tb = getString(R.string.cancel);
                b = x.run;
            }
        } else if (in) {
            if (newer != 0) tn = newer > 0 ? getString(R.string.update) : getString(R.string.downgrade_to).replace("%s", e.version);
            if (Arrays.asList(or(have.get("type"), "").split("[,\\s]+")).contains("application")) {
                ta = getString(R.string.launch);
                la = Btn.PLAIN;
                a = new Runnable() {
                    public void run() {
                        launch(id, or(have.get("name"), id));
                    }
                };
            }
        } else if (e != null && !loading && !failed && e.compat != StoreList.UNKNOWN) {
            boolean risk = e.compat == StoreList.NONE;
            ta = risk ? getString(R.string.install_anyway) : installText();
            la = risk ? Btn.RISK : Btn.MAIN;
            a = get;
        } else if (e != null && loading) {
            // Faint until it is known whether it fits this unit
            ta = installText();
        }
        if (job == null && kept()) {
            // Reinstall, when there is something to do it with, goes before it.
            tn = ta;
            ln = la;
            n = a;
            ta = (getString(R.string.restore) + " " + or(have.get("kept-version"), "")).trim();
            la = tn == null ? Btn.MAIN : Btn.PLAIN;
            a = new Runnable() {
                public void run() {
                    cli("restore", R.string.restore_fail, new Runnable() {
                        public void run() {
                            reload(); // it may be back already
                        }
                    }, "queue", "restore", id);
                }
            };
        }
        if (job == null && have != null && !"1".equals(have.get("locked"))) {
            tb = getString(R.string.uninstall);
            b = new Runnable() {
                public void run() {
                    uninstall();
                }
            };
        }
        button(R.id.btn_new, tn, ln, n);
        button(R.id.btn_a, ta, la, a);
        button(R.id.btn_b, tb, Btn.PLAIN, b);
        button(R.id.btn_log, log == null ? null : getString(Ui.narrow(this) ? R.string.log : R.string.view_log), Btn.PLAIN,
                new Runnable() {
            public void run() {
                go(LOGS, log);
            }
        });
    }

    private CharSequence installText() {
        return Glyph.after(this, getString(damaged() ? R.string.reinstall : R.string.install), Glyph.GET, 20);
    }

    private void button(int res, CharSequence text, int look, final Runnable r) {
        Btn v = (Btn) findViewById(res);
        v.setVisibility(text == null ? View.GONE : View.VISIBLE);
        if (text == null) return;
        v.setText(text);
        v.look(look).usable(r != null);
        v.setOnClickListener(new View.OnClickListener() {
            public void onClick(View b) {
                if (r != null) r.run();
            }
        });
    }

    private void install(StoreList.Entry e) {
        home();
        startActivity(installIntent(this, e));
    }

    /** The question before an install or update. An incompatible package gets the risk one. */
    static Intent installIntent(Context c, StoreList.Entry e) {
        Intent i = DialogActivity.storeIntent(c, e);
        boolean risk = e.compat == StoreList.NONE;
        if (risk) i.putExtra("nemesis_risk", true);
        i.putExtra("nemesis_note", note(c, e));
        return i.putExtra("nemesis_mode", risk ? "confirm_risk" : older(e) ? "confirm_store_downgrade"
                : e.isInstalled ? "confirm_store_update" : "confirm_store_install");
    }

    /** The Store or the stick has an older version than the one installed. A zip without a version is not older. */
    static boolean older(StoreList.Entry e) {
        return e.isInstalled && e.version.length() > 0 && e.installed.length() > 0
                && UpdateRule.compare(e.version, e.installed) < 0;
    }

    /** Under that question: the size and what it holds, or what the update changes. */
    private static String note(Context c, StoreList.Entry e) {
        if (e.isInstalled) {
            // A zip without a version says nothing of one.
            String s = e.version.length() == 0 || e.installed.length() == 0 ? ""
                    : c.getString(older(e) ? R.string.reinstalled_older : R.string.reinstalled)
                    .replace("%i", e.installed).replace("%s", e.version);
            String log = e.changelog.length() > 0 ? c.getString(R.string.changelog_line).replace("%s", e.changelog) : "";
            return s.length() > 0 && log.length() > 0 ? s + "\n" + log : s + log;
        }
        String s = e.size > 0 ? Jobs.mb(e.size) : "";
        if (e.holds.length() > 0) s += (s.length() > 0 ? ", " : "") + e.holds;
        return e.legacy ? s + (s.length() > 0 ? "\n" : "") + c.getString(R.string.legacy_warning) : s;
    }

    private void uninstall() {
        home();
        Intent i = new Intent(this, DialogActivity.class);
        i.putExtra("nemesis_mode", "confirm_uninstall");
        i.putExtra("nemesis_id", id);
        i.putExtra("nemesis_message", getString(damaged() ? R.string.confirm_uninstall_damaged : R.string.confirm_uninstall)
                .replace("%s", or(have.get("name"), id)));
        startActivity(i);
    }

    /** In a row of its own, on screen also when the list was scrolled. */
    @Override
    void said(String name, String text, boolean bad) {
        boolean had = said.length() > 0 || saidBad;
        said = text;
        saidBad = bad;
        if (bad || text.length() > 0) home();
        if (had || bad || text.length() > 0) show();
        if (bad || text.length() > 0) list.setSelection(0);
    }

    private Row saidRow() {
        Row r = Row.tall(saidBad ? getString(R.string.launch_fail).replace("\"%s\"", getString(R.string.this_package))
                : getString(R.string.script_said), said);
        if (saidBad) r.titleColor = R.color.warn;
        return r.act(Glyph.CLOSE, getString(R.string.close), new Runnable() {
            public void run() {
                said("", "", false);
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("said", said);
        out.putBoolean("said_bad", saidBad);
        ArrayList<String> open = new ArrayList<String>();
        for (SettingPane s : panes) open.add(s.key);
        out.putStringArrayList("panes", open);
    }

    private static String or(String v, String d) {
        return v == null || v.length() == 0 ? d : v;
    }
}
