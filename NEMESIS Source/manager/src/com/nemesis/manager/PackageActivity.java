package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.SpannableStringBuilder;
import android.text.format.DateFormat;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

/** One package, installed or not: where it stands and what there is to do with it on the left, what it is on
 *  the right. What it runs is in Services. Read again each time it shows, and when an install or uninstall of it ends. */
public class PackageActivity extends Page {
    /** A package on the stick: the stick's folder and the zip in it. */
    private String root, path;
    /** What is known of the package: what is on the unit, and what there is to have in place of that. */
    private PkgState.Known known;
    /** What the USB drive has for it, when the page was not opened from there: an update, or any copy of a damaged one. */
    private StoreList.Entry stick;
    /** Which zip a page opened from the USB drive is about (Stick.stamp); empty while it is not there. */
    private String own = "";
    /** Why the zip on the USB drive could not be read. */
    private String unread = "";
    /** nemesis gave no answer when the page last looked: it looks again once there is one (poll). */
    private boolean unheard;
    /** Android made this page anew, for day or night say: what it said still counts. */
    private boolean remade;
    /** How its job's row looked last; empty without one. */
    private String jobLooks = "";
    /** What its script printed, or why it did not launch, until that is closed; empty for nothing. */
    private String said = "";
    private boolean saidBad;
    /** Its settings, when it has any. */
    private PkgSettings settings;
    /** Those opened, the last one from the one before it: that one shows in place of the rows. */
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
        String id = or(i.getStringExtra("nemesis_id"), "");
        known = PkgState.Known.of(id, Installed.now().of(id));
        root = i.getStringExtra("store_root");
        path = i.getStringExtra("store_path");
        if (!open(i.getIntExtra("section", PACKAGES), true, or(i.getStringExtra("store_name"), StoreList.nameOf(id)), 0, R.layout.package_body)) return;
        View facts = getLayoutInflater().inflate(R.layout.package_facts, list, false);
        facts.setBackgroundDrawable(new Look.Glow(this, R.color.line));
        list.addFooterView(facts, null, false);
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
                if (s != null) open(s, true);
            }
        }
        if (root != null) own = own();
        online = Unit.online; // as of the last look: what the Store has counts from the start
        if (known.have != null) take(known);
        else known.offer = offer();
        if (known.have != null || known.offer != null) show();
    }

    // ---- what is known of it ----

    /** What is on the unit: pkg-info, its log and its app. Not on the main thread. */
    private PkgState.Known onUnit(String id) {
        PkgState.Known k = new PkgState.Known(id);
        Cli.Result r = id.length() == 0 ? null : Cli.exec("pkg-info", id);
        // Without an answer from nemesis what is known stays: that is no word of the package being gone.
        if (r != null && r.rc != 0 && !r.out.startsWith("missing zip or package")) return known;
        Map<String, String> m = r == null || r.rc != 0 ? null : Cli.fields(r.out);
        if (m == null || !"1".equals(m.get("installed"))) return k;
        k.have = m;
        k.reasons = StoreList.reasons(r.out);
        for (String key : LogActivity.services())
            if (key.startsWith(id + "/") && (k.log == null || written(key) > written(k.log))) k.log = key;
        // An install writes every file anew, so the descriptor's time is when this version went in.
        k.since = new File(dir(id), "NEMESIS.data").lastModified();
        k.app = AppList.of(this, id);
        return k;
    }

    private static File dir(String id) {
        return new File("/data/nemesis/apps", id);
    }

    /** What the USB drive has for it now. */
    private StoreList.Entry onStick() {
        return known.have == null || root != null ? null : Stick.copy(known.id, known.damaged() ? null : known.version());
    }

    /** The row this page was opened with, or what the last look at the Store knows of it. */
    private StoreList.Entry row() {
        Intent i = getIntent();
        if (!i.hasExtra("store_name")) {
            StoreList.Entry up = PkgUpdates.of(known.id, known.have == null ? null : known.have.get("installed-version"));
            return up != null ? up : Catalog.known(known.id);
        }
        StoreList.Entry e = new StoreList.Entry();
        e.id = known.id;
        e.name = i.getStringExtra("store_name");
        e.shortDesc = or(i.getStringExtra("store_short"), "");
        e.version = or(i.getStringExtra("store_version"), "");
        e.published = or(i.getStringExtra("store_published"), "");
        e.changelog = or(i.getStringExtra("store_changelog"), "");
        e.community = i.getBooleanExtra("store_community", false);
        if (path != null) e.path = path;
        return e;
    }

    /** The Store's or the stick's, to be filled in with its details; null when neither is known to have this package. */
    private StoreList.Entry offer() {
        StoreList.Entry e = PkgState.pick(known, row(), stick, online && !Catalog.noAnswer, section == STORE);
        return e == null ? null : e.copy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (rows == null) return;
        if (settings != null && known.have != null) show(); // what was just answered in a popup
        reload();
    }

    private void reload() {
        final int g = ++gen;
        final String id = known.id;
        background(new Runnable() {
            public void run() {
                boolean early = Queue.busy(id);
                final PkgState.Known now = onUnit(id);
                final boolean during = early || Queue.busy(id);
                final PkgSettings had = settings, its = now.whole() && "1".equals(now.have.get("settings")) ? PkgSettings.of(id) : null;
                final Cli.Result list = its != null && had == null ? Cli.exec("setting", "list", id) : null;
                post(g, new Runnable() {
                    public void run() {
                        if (now.have == null && known.have != null && section != STORE && root == null) {
                            // Uninstalled from here: back to the list it was opened from
                            Ui.close(PackageActivity.this);
                            return;
                        }
                        // A job can be over before poll() sees it: what was read during one is read again after it.
                        if (during && jobLooks.length() == 0) jobLooks = "over";
                        unheard = false;
                        if (now == known) unheard();
                        take(now);
                        settings(its, list);
                        show();
                        if (known.offer != null) resolve(g);
                        else if (known.have == null) Ui.close(PackageActivity.this);
                    }
                });
                if (!now.whole()) return;
                // A big package takes a while to add up.
                final long size = sizeOf(dir(id), canonical(dir(id)), g);
                post(g, new Runnable() {
                    public void run() {
                        known.space = size;
                        facts(new PkgState(known));
                    }
                });
            }
        });
    }

    /** now: what is on the unit. What there is to have in place of it stays, unless the USB drive has something else. */
    private void take(PkgState.Known now) {
        now.space = known.space;
        now.offer = known.offer;
        now.details = known.details;
        known = now;
        StoreList.Entry usb = onStick();
        boolean another = !zip(usb).equals(zip(stick));
        stick = usb;
        if (now.offer == null || another) {
            now.offer = offer();
            now.details = PkgState.Details.NONE;
        }
        // Its drive is out: what is on the unit is known without it.
        if (now.whole() && root != null && own.length() == 0) now.offer = null;
        // Without a connection an installed one shows only what is on the unit or the stick.
        if (now.have != null && !online && root == null && now.offer != null && now.offer.localZip.length() == 0)
            now.offer = stick == null ? null : stick.copy();
        if (now.offer == null) {
            now.details = PkgState.Details.NONE;
            return;
        }
        now.offer.isInstalled = now.whole();
        now.offer.installed = now.whole() ? now.version() : "";
        // Once known they stay on screen while they are read again.
        if (now.details != PkgState.Details.KNOWN) now.details = PkgState.Details.LOADING;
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

    /** A USB drive came or went: perhaps with a copy of it, or the one this page is about. */
    @Override
    void stick() {
        String was = own;
        if (root != null) own = own();
        if (rows != null && (root != null ? !own.equals(was) : !zip(onStick()).equals(zip(stick)))) reload();
    }

    private String own() {
        Stick s = Stick.last();
        if (s != null) for (StoreList.Entry e : s.rows) if (e.path.equals(path)) return e.stamp;
        return "";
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
        final StoreList.Entry row = offer(), e = row == null ? known.offer.copy() : row;
        // pkg-info has just been asked for this look.
        final Map<String, String> have = known.have == null ? Collections.<String, String>emptyMap() : known.have;
        background(new Runnable() {
            public void run() {
                boolean bad = false;
                String text = "";
                try {
                    if (root != null) Catalog.resolveUsb(e, root, null);
                    else if (e.localZip.length() == 0) Catalog.resolveOnline(PackageActivity.this, e, have);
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
                        boolean named = known.id.length() == 0 && e.id.length() > 0;
                        // The Store does not answer: what the USB drive has can be had all the same.
                        boolean drive = fail && root == null && stick != null;
                        known.offer = drive ? stick.copy() : e;
                        known.details = fail && !drive ? PkgState.Details.FAILED : PkgState.Details.KNOWN;
                        unread = cause;
                        if (silent(cause)) unheard();
                        // A stick's zip names its package only now.
                        if (named) {
                            known.id = e.id;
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
        if (silent(said)) return said;
        if (said.startsWith("missing zip")) return getString(R.string.stick_no_file).replace("%s", path);
        String wrong = StoreList.invalid(said);
        return wrong == null ? getString(R.string.invalid) : getString(R.string.stick_invalid).replace("%s", wrong);
    }

    /** What is installed is asked for until there is an answer: the last one is from before. */
    private void unheard() {
        unheard = true;
        Installed.KEPT.stale();
    }

    /** nemesis's own word that it did not get to look at all. */
    private static boolean silent(String said) {
        return said.startsWith("nemesis: ");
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
        if (known.offer == null && known.damaged() && online && root == null && (known.offer = offer()) != null) reload();
        if (unheard && Installed.KEPT.settled()) {
            unheard = false;
            reload();
        }
        Row job = job();
        String looks = job == null ? "" : job.looks();
        boolean ended = job == null && (jobLooks.length() > 0 || moved);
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
        String own = known.have == null ? "" : or(known.have.get("favicon"), "");
        Icons.set((ImageView) findViewById(R.id.pkg_icon), own.length() > 0 ? own
                : known.offer != null && known.offer.favicon.length() > 0 ? known.offer.favicon : Icons.forId(known.id));
    }

    private Row job() {
        List<Row> any = new ArrayList<Row>();
        Jobs.rows(this, known.have == null ? Collections.<String>emptySet() : Collections.singleton(known.id), any, any);
        for (Row r : any) if (r.key.equals(known.id) && known.id.length() > 0) return r;
        return null;
    }

    // ---- drawing it ----

    private void show() {
        // The facts under the rows show also when there is no row.
        list.setEmptyView(null);
        findViewById(R.id.empty).setVisibility(View.GONE);
        Row job = job();
        if (settings != null) settings.restart(this);
        List<Row> its = new ArrayList<Row>();
        if (known.whole() && settings != null) settings.rows(this, "", !Queue.busy(known.id), its);
        StoreList.Entry votes = Catalog.known(known.id);
        known.job = job == null ? PkgState.Job.NONE : job.tall ? PkgState.Job.STOPPED
                : cancel(job) == null ? PkgState.Job.RUNS : PkgState.Job.WAITS;
        known.said = said.length() > 0 || saidBad;
        known.settings = !its.isEmpty();
        known.feedback = votes != null && votes.up + votes.down > 0;
        known.shots = store();
        PkgState s = new PkgState(known);

        if (panes.isEmpty()) title(s.name);
        icon();
        Ui.say((TextView) findViewById(R.id.pkg_version), s.newer.length() > 0 ? ArrowSpan.join(this, s.version, s.newer) : s.version);
        pill(R.id.pkg_damaged, s.damaged ? getString(R.string.damaged) : "", R.color.warn);
        fit(s.fit);
        facts(s);
        List<Row> out = new ArrayList<Row>();
        for (PkgState.Part part : s.parts) add(part, s, job, its, votes, out);
        rows.show(out);
        button(R.id.btn_new, s.first, s, job);
        button(R.id.btn_a, s.second, s, job);
        button(R.id.btn_b, s.third, s, job);
        button(R.id.btn_log, s.log, s, job);
        while (!panes.isEmpty() && (settings == null || !last().there())) pop();
        if (!panes.isEmpty()) last().show();
    }

    /** its: its settings' rows. votes: the Store's row, with what people said of it. */
    private void add(PkgState.Part part, PkgState s, Row job, List<Row> its, StoreList.Entry votes, List<Row> out) {
        switch (part) {
            case JOB: out.add(jobRow(job)); break;
            case DAMAGED: out.add(trouble(warning(R.string.damaged_title, damagedText(s)), "restore")); break;
            case SAID: out.add(saidRow()); break;
            case OTHER: out.add(otherVersion(s)); break;
            case WARNING: out.add(misfit(s)); break;
            case FAILED: out.add(failedRow()); break;
            case SETTINGS: out.add(settingsHead()); out.addAll(its); break;
            case AUTO_LAUNCH: out.add(autoLaunch()); break;
            case DETAILS: out.add(Row.head(getString(R.string.details))); break;
            case SHOTS: out.add(shots(s.offer)); break;
            case ABOUT: out.add(Row.tall(getString(R.string.about), s.about)); break;
            case NEWS: out.add(Row.tall(getString(R.string.whats_new), s.news)); break;
            case NEEDS:
                if (!s.needs.isEmpty()) out.add(Row.tall(getString(R.string.needs), packages(s.needs)));
                if (!s.conflicts.isEmpty()) out.add(Row.tall(getString(R.string.conflicts), packages(s.conflicts)));
                break;
            case FEEDBACK: out.add(feedback(votes)); break;
            case LOADING: out.add(Row.load()); break;
        }
    }

    /** What happened to it, and what each button does about it. */
    private String damagedText(PkgState s) {
        String t = getString(s.kept ? R.string.damaged_cut : R.string.damaged_lost);
        if (s.kept) t += " " + getString(R.string.damaged_restore);
        if (s.cure == PkgState.Cure.DRIVE || s.cure == PkgState.Cure.STORE)
            t += " " + getString(s.cure == PkgState.Cure.DRIVE ? R.string.damaged_usb : R.string.damaged_store).replace("%s", s.offer.version);
        else if (!s.kept && s.cure == PkgState.Cure.NONE) t += " " + getString(R.string.damaged_none);
        return t;
    }

    private Row failedRow() {
        return Row.tall(getString(R.string.details_failed), root != null ? unread : getString(R.string.details_failed_sum))
                .act(getString(R.string.retry), Btn.PLAIN, new Runnable() {
            public void run() {
                reload();
            }
        });
    }

    private Row settingsHead() {
        // Faint, not gone, while there is nothing to reset: with a button the head is higher.
        return Row.head(getString(R.string.settings)).act(getString(R.string.reset), Btn.PLAIN,
                Queue.busy(known.id) || !settings.changed() ? null : new Runnable() {
            public void run() {
                settings.askReset(PackageActivity.this, known.name());
            }
        });
    }

    // ---- a setting in place of the rows ----

    private SettingPane last() {
        return panes.get(panes.size() - 1);
    }

    /** What is in the right column under the pane at i: another one, or the rows. */
    private View under(int i) {
        return i == 0 ? (View) list.getParent() : panes.get(i - 1).view;
    }

    void open(PkgSetting s) {
        open(s, false);
    }

    /** again: Android made the page anew. */
    private void open(PkgSetting s, boolean again) {
        ViewGroup body = (ViewGroup) under(0).getParent();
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
        if (panes.isEmpty()) title(known.name());
    }

    /** The rows again: they tell what becomes of what was just pressed. */
    private void home() {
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
        pop();
        show();
    }

    /** Whether its app opens by itself. */
    private Row autoLaunch() {
        final String app = known.app;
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

    /** c: one of StoreList's four. */
    private void fit(int c) {
        pill(R.id.pkg_fit, c == StoreList.UNKNOWN ? "" : c == StoreList.FULL ? Glyph.text(this, Glyph.CHECK, 18, getString(R.string.fits))
                : getString(c == StoreList.NONE ? R.string.not_for_unit_short : Ui.narrow(this) ? R.string.fit_unsure : R.string.legacy_short),
                c == StoreList.FULL ? R.color.good : c == StoreList.NONE ? R.color.risk : R.color.warn);
    }

    /** With less height a smaller icon, so what is under it stays in view over three buttons. */
    @Override
    void alerted(boolean on) {
        View icon = findViewById(R.id.pkg_icon), card = (View) icon.getParent();
        icon.getLayoutParams().width = icon.getLayoutParams().height =
                getResources().getDimensionPixelSize(on ? R.dimen.card_icon_low : R.dimen.card_icon);
        card.setPadding(0, Ui.dp(this, on ? 12 : 22), 0, 0);
        icon.requestLayout();
    }

    /** The last row: its dates, size and id, and the source under them. */
    private void facts(PkgState s) {
        fact(R.id.fact_published, R.string.published, s.published.length() == 0 ? "" : StoreActivity.date(this, s.published));
        fact(R.id.fact_size, R.string.size, s.size > 0 ? Jobs.mb(s.size) : s.loading ? "…" : "");
        // Before 2016 the clock was not set.
        fact(R.id.fact_installed, R.string.installed_tag, s.in && UpdateRule.clockSane(known.since)
                ? DateFormat.getMediumDateFormat(this).format(new Date(known.since)) : "");
        // A long id may go on after a dot.
        fact(R.id.fact_id, R.string.package_id, known.id.replace(".", ".\u200b"));
        StoreList.Entry e = s.offer;
        String from = e == null ? "" : Uri.decode(e.repository).replaceFirst("^https?://(www\\.)?", "").replaceFirst("/+$", "");
        if (e != null && e.community) from = from.length() > 0 ? from + ", community package" : getString(R.string.community);
        Ui.say((TextView) findViewById(R.id.pkg_source), from);
    }

    private void fact(int res, int name, String value) {
        View v = findViewById(res);
        v.setVisibility(value.length() > 0 ? View.VISIBLE : View.GONE);
        ((TextView) v.findViewById(R.id.fact_name)).setText(name);
        ((TextView) v.findViewById(R.id.fact_value)).setText(value);
    }

    /** The job's row, without the icon and name this page already shows. */
    private Row jobRow(Row job) {
        Row r = Row.tall(getString(job.tall ? R.string.sec_attention : R.string.sec_progress), job.summary);
        r.summaryColor = job.summaryColor;
        r.dots = job.dots;
        r.pct = job.pct;
        r.value = job.value;
        // Cancel is a button on the left; what a stopped one needs stays in the row.
        if (job.tall) for (Row.Act a : job.acts) r.acts.add(a);
        return r;
    }

    /** The Store or the stick has another version than the one installed: what it brings. Its button is on the left. */
    private Row otherVersion(PkgState s) {
        boolean stick = s.offer.localZip.length() > 0, newer = s.newer.length() > 0;
        return Row.tall(getString(stick ? newer ? R.string.on_stick : R.string.on_stick_older
                : newer ? R.string.whats_new_in : R.string.in_store_older)
                .replace("%s", s.offer.version), s.offer.changelog);
    }

    /** It does not fit this unit, or not for sure. The reasons are the text the car itself compared. */
    private Row misfit(PkgState s) {
        if (s.tooNew) return warning(R.string.row_too_new, getString(R.string.too_new_note));
        String why = !s.unsaid ? s.reasons : getString(R.string.legacy_warning) + (s.reasons.length() > 0 ? "\n" + s.reasons : "");
        return warning(s.unfit ? R.string.not_for_unit : R.string.legacy_short, why.length() > 0 ? why : getString(R.string.risk_note));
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

    /** One line each, with the versions that will do. */
    private String packages(List<String[]> those) {
        StringBuilder sb = new StringBuilder();
        for (String[] one : those) {
            String spec = spec(one[1]);
            sb.append(sb.length() > 0 ? "\n" : "").append(one[0]).append(spec.length() > 0 ? " (" + spec + ")" : "");
        }
        return sb.toString();
    }

    /** What people said about it in the Store: thumbs up and down, then what went wrong. */
    private Row feedback(StoreList.Entry e) {
        SpannableStringBuilder s = new SpannableStringBuilder(StoreActivity.votes(this, e, 22));
        for (int i = 0; i < e.why.length; i++) if (e.why[i] > 0) s.append("\n")
                .append(getString(FeedbackPopup.words(FeedbackRule.REASONS[i]))).append(": ").append(StoreList.count(e.why[i]));
        return Row.tall(getString(R.string.feedback_store), s);
    }

    /** A depends spec in words (the Packages wiki page): ">=1.2" is "1.2 or newer". */
    private String spec(String s) {
        if ("any".equals(s)) return "";
        if (s.startsWith(">=")) return getString(R.string.spec_newer).replace("%s", s.substring(2));
        if (s.startsWith("<=")) return getString(R.string.spec_older).replace("%s", s.substring(2));
        int dash = s.indexOf('-');
        return dash > 0 ? getString(R.string.spec_range, s.substring(0, dash), s.substring(dash + 1)) : s;
    }

    // ---- the buttons ----

    private void button(int res, final PkgState.Button b, final PkgState s, final Row job) {
        Btn v = (Btn) findViewById(res);
        v.setVisibility(b == null ? View.GONE : View.VISIBLE);
        if (b == null) return;
        v.setText(label(b.act, s));
        v.look(b.act == PkgState.Act.ANYWAY ? Btn.RISK : b.main ? Btn.MAIN : Btn.PLAIN).usable(b.on);
        v.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (b.on) press(b.act, s, job);
            }
        });
    }

    private CharSequence label(PkgState.Act act, PkgState s) {
        switch (act) {
            case INSTALL: return Glyph.text(this, Glyph.GET, 22, getString(R.string.install));
            case REINSTALL: return Glyph.text(this, Glyph.GET, 22, getString(R.string.reinstall));
            case ANYWAY: return getString(R.string.install_anyway);
            case UPDATE: return getString(R.string.update);
            case DOWNGRADE: return getString(R.string.downgrade_to).replace("%s", s.offer.version);
            case RESTORE: return (getString(R.string.restore) + " " + or(known.have.get("kept-version"), "")).trim();
            case LAUNCH: return getString(R.string.launch);
            case UNINSTALL: return getString(R.string.uninstall);
            case CANCEL: return getString(R.string.cancel);
            case BUSY: return getString(R.string.sec_progress);
            default: return getString(Ui.narrow(this) ? R.string.log : R.string.view_log);
        }
    }

    private void press(PkgState.Act act, PkgState s, Row job) {
        switch (act) {
            case RESTORE:
                cli("restore", R.string.restore_fail, new Runnable() {
                    public void run() {
                        reload(); // it may be back already
                    }
                }, "queue", "restore", known.id);
                break;
            case LAUNCH: launch(known.id, known.name()); break;
            case UNINSTALL: uninstall(); break;
            case CANCEL: cancel(job).run(); break;
            case LOG: go(LOGS, known.log); break;
            default: install(s.offer);
        }
    }

    /** Takes back a job that waits; null when it cannot be: it runs. */
    private static Runnable cancel(Row job) {
        Runnable r = null;
        for (Row.Act a : job.acts) if (a.glyph != null) r = a.run;
        return r;
    }

    private void install(StoreList.Entry e) {
        home();
        startActivity(installIntent(this, e));
    }

    /** The question before an install or update. An incompatible package gets the risk one, and one that
     *  nemesis would only refuse a note that says so. */
    static Intent installIntent(Context c, StoreList.Entry e) {
        Intent i = InstallPopup.intent(c, e);
        if (e.tooNew) return i.putExtra("nemesis_mode", "too_new");
        boolean risk = e.compat == StoreList.NONE;
        if (risk) i.putExtra("nemesis_risk", true);
        i.putExtra("nemesis_note", note(c, e));
        return i.putExtra("nemesis_mode", risk ? "confirm_risk" : again(e) ? "confirm_store_reinstall" : older(e) ? "confirm_store_downgrade"
                : e.isInstalled ? "confirm_store_update" : "confirm_store_install");
    }

    /** The version that is installed already, or any one over a damaged package, whose button says Reinstall. */
    private static boolean again(StoreList.Entry e) {
        PkgList.Pkg p = Installed.now().of(e.id);
        return p != null && p.damaged || same(e);
    }

    private static boolean same(StoreList.Entry e) {
        return e.isInstalled && e.version.length() > 0 && e.installed.length() > 0 && UpdateRule.compare(e.version, e.installed) == 0;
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
                    : c.getString(same(e) ? R.string.reinstalled_same : older(e) ? R.string.reinstalled_older : R.string.reinstalled)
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
        i.putExtra("nemesis_id", known.id);
        i.putExtra("nemesis_message", getString(known.damaged() ? R.string.confirm_uninstall_damaged : R.string.confirm_uninstall)
                .replace("%s", known.name()));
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
