package com.nemesis.manager;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/** My Packages, the Manager's first page, in two halves. Installed: what is stuck, installs in progress, updates, what
 *  can be rated, and what is installed. Every install, update and uninstall shows here; there are no progress popups.
 *  USB: what a USB drive holds, its updates first. */
public class MainActivity extends Page {
    private static final int INSTALLED = 0, USB = 1;
    private static final int[] TABS = {R.id.tab_installed, R.id.tab_usb};
    /** In "open": View in the popup about a USB drive. */
    private static final String SHOW_USB = "usb_updates";

    private int tab;
    /** What the buttons say: how many are installed, and what waits on a USB drive. -1 before they were first drawn. */
    private int saidCount = -1, saidUsb = -1;
    /** The installed packages that can be rated now, and the list Feedback was told of. */
    private List<Feedback.Pending> toRate = new ArrayList<Feedback.Pending>();
    private static PkgList rated;
    /** The USB side is open and not stopped. Something else may still be in front: see usbShown(). */
    private static volatile boolean usbOpen;
    private String focusId;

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // A new page: it was not this one that was closed
        if (savedInstanceState == null) away(false);
        super.onCreate(savedInstanceState);
        if (!open(PACKAGES, false, getString(R.string.my_packages), R.layout.home_tools, R.layout.list)) return;
        // Told of once, also when Android starts the page again with what it was first opened for
        if (savedInstanceState != null) getIntent().removeExtra("open");
        boolean took = take(getIntent());
        for (int i = 0; i < TABS.length; i++) {
            final int to = i;
            Btn b = (Btn) findViewById(TABS[i]);
            b.ends(i == 0, i == TABS.length - 1);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    tab(to);
                    rebuild();
                }
            });
        }
        tab(tab);
        if (!took) FirstRun.next(this);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", tab);
    }

    @Override
    protected void onRestoreInstanceState(Bundle b) {
        super.onRestoreInstanceState(b);
        if (rows == null) return;
        tab = b.getInt("tab");
        tab(tab);
    }

    @Override
    protected void onStart() {
        super.onStart();
        usbOpen = tab == USB;
    }

    @Override
    protected void onStop() {
        super.onStop();
        usbOpen = false;
    }

    /** The half to show, from its start. */
    private void tab(int to) {
        if (to != tab) list.setSelection(0);
        tab = to;
        usbOpen = started && to == USB;
        for (int i = 0; i < TABS.length; i++) ((Btn) findViewById(TABS[i])).on(i == tab);
    }

    /** The USB side is on screen, at most under a popup of ours. What a drive that goes in brings is seen there: no popup
     *  asks about it too. A page behind another app may not be stopped yet, or ever when that one is see-through, so
     *  Android says what is in front. */
    static boolean usbShown(Context c) {
        if (!usbOpen) return false;
        if (top instanceof MainActivity) return true;
        ActivityManager am = (ActivityManager) c.getSystemService(ACTIVITY_SERVICE);
        for (ActivityManager.RunningTaskInfo t : am.getRunningTasks(2)) {
            String name = t.topActivity.getClassName();
            if (!name.equals(DialogActivity.class.getName())) return name.equals(MainActivity.class.getName());
        }
        return false;
    }

    /** What is on a USB drive, over whatever is on screen. */
    static void openUsb(Context c) {
        c.startActivity(new Intent(c, MainActivity.class).putExtra("open", SHOW_USB).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }

    /** Opened again: for an install's row, a USB drive, a question, or the first-start ones (UpdateService). */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        boolean anew = anew();
        if (!take(intent) && (anew || intent.hasExtra(FirstRun.EXTRA))) FirstRun.next(this);
    }

    /** True when it was closed since it was last seen (quit): it then starts from the top, with nothing left of before. */
    private boolean anew() {
        if (rows == null || !away()) return false;
        away(false);
        wrong.clear();
        note(null, false, false);
        rows.keep(null, 0, 0);
        // Whatever else the page saves is as on a first opening
        onRestoreInstanceState(new Bundle());
        list.setSelection(0);
        return true;
    }

    @Override
    boolean ready() {
        return !Installed.now().shown.isEmpty();
    }

    /** True when it asked something: the first-start questions would take its place, and wait for another time. */
    private boolean take(Intent i) {
        focusId = i.getStringExtra("focus_id");
        i.removeExtra("focus_id");
        if (focusId != null) tab(INSTALLED);
        String open = i.getStringExtra("open");
        i.removeExtra("open");
        if (SHOW_USB.equals(open)) {
            tab(USB);
            return true;
        }
        if (!i.getBooleanExtra("ask_resume", false)) return false;
        i.removeExtra("ask_resume");
        ask("confirm_resume");
        return true;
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
        if (!isFinishing() && ButtonOpen.pending()) handler.postDelayed(refront, 400);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (rows == null) return;
        // Brought back by Android, without being asked for
        if (anew()) FirstRun.next(this);
        // Once per visit, not per poll
        PkgUpdates.check(this);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(refront);
        super.onDestroy();
    }

    @Override
    void poll() {
        super.poll();
        PkgList now = Installed.now();
        // Not while a job may have one of them out for a moment
        if (now != rated && Installed.known() && Unit.jobs.isEmpty()) Feedback.installed(this, (rated = now).ids());
        rebuild();
    }

    /** Services that were given up on, and a tap opens the fix; null when there are none. Safe mode is Page's. */
    private Row stoppedRow() {
        final Health.State s = Unit.health();
        if (s == null || s.kind != Health.SERVICE) return null;
        final int n = s.services.size();
        return Row.banner(Bar.Kind.WARN, n == 1 ? getString(R.string.health_service) : getString(R.string.health_services, n),
                TextUtils.join(", ", s.services)).tap(new Runnable() {
            public void run() {
                if (n > 1) go(SERVICES, null);
                else askHealth(s);
            }
        });
    }

    /** Over the rows that ask for a rating: what that is, a way to turn it off, and an X for good. */
    @Override
    void bars(List<Bar> out) {
        super.bars(out);
        if (toRate.isEmpty() || tab != INSTALLED || Feedback.barClosed(this)) return;
        out.add(new Bar(Bar.Kind.INFO, getString(R.string.feedback_bar)).word(getString(R.string.feedback_bar_word))
                .button(getString(R.string.feedback_turn_off), new Runnable() {
            public void run() {
                ask("confirm_feedback_off");
            }
        }).close(new Runnable() {
            public void run() {
                Feedback.closeBar(MainActivity.this);
                bars();
            }
        }));
    }

    private void rebuild() {
        // No answer from nemesis is an error, not an empty unit: it shows in place of the rows.
        String fault = Installed.fault();
        PkgList have = fault == null ? Installed.now() : PkgList.NONE;
        List<Row> progress = new ArrayList<Row>(), stopped = new ArrayList<Row>(), next = new ArrayList<Row>();
        Jobs.rows(this, have.ids(), progress, stopped);
        Set<String> busy = new HashSet<String>();
        for (List<Row> some : Arrays.asList(progress, stopped))
            for (Row r : some) {
                busy.add(r.key);
                if (have.of(r.key) != null || Catalog.known(r.key) != null) r.tap(page(r.key));
            }
        wrong.keySet().removeAll(busy);
        busy.addAll(Unit.OVER);
        toRate = Feedback.pending(this, have);
        for (Iterator<Feedback.Pending> it = toRate.iterator(); it.hasNext(); ) if (busy.contains(it.next().id)) it.remove();
        bars();
        sayTabs(have.shown.size());
        if (tab == USB) {
            usb(progress, stopped);
            return;
        }
        empty(fault != null && fault.length() > 0 ? fault : fault != null || Installed.known() ? getString(R.string.empty_packages) : null);
        List<Row> ups = new ArrayList<Row>();
        List<StoreList.Entry> newer = new ArrayList<StoreList.Entry>();
        for (PkgList.Pkg p : have.shown) {
            // Without a connection no update is offered.
            StoreList.Entry up = !online || Catalog.noAnswer || p.damaged || busy.contains(p.id) ? null
                    : PkgUpdates.of(p.id, p.version);
            if (up == null) continue;
            // The same version on a USB drive goes in from there, without a download.
            StoreList.Entry here = Stick.copyOf(up);
            if (here != null) {
                here = here.copy();
                here.changelog = up.changelog;
                up = here;
            }
            newer.add(up);
            ups.add(StoreActivity.updateRow(this, up, p.name, p.version).icon(p.favicon).tap(page(p.id)));
        }
        Row attention = stoppedRow();
        if (attention != null) next.add(attention);
        attention(next, stopped);
        if (!progress.isEmpty()) next.add(Row.head(getString(R.string.sec_progress)));
        next.addAll(progress);
        if (!ups.isEmpty()) next.add(StoreActivity.updateHead(this, R.string.sec_updates, newer.size(), newer, true, false));
        next.addAll(ups);
        if (!toRate.isEmpty()) next.add(Row.head(getString(R.string.sec_feedback) + " (" + toRate.size() + ")"));
        for (Feedback.Pending p : toRate) next.add(rateRow(p));
        // With only the installed ones there is nothing to tell them from.
        if (!next.isEmpty() && !have.shown.isEmpty()) next.add(Row.head(installedText(have.shown.size())));
        for (PkgList.Pkg p : have.shown) {
            Row r = new Row(Row.ROW, p.id, p.name, p.shortDesc).icon(p.favicon).tap(page(p.id)).value(p.version, 0);
            // With a job, that one's row says where it stands.
            if (p.damaged && !busy.contains(p.id)) {
                r.summary = getString(R.string.damaged_row);
                r.summaryColor = R.color.warn;
            }
            next.add(r);
        }
        rows.show(next);
        if (focusId == null) return;
        // Once, to the row a caller asked for: its job, its download, or the package
        int at = rows.find(focusId);
        if (at < 0) return;
        list.setSelection(at);
        focusId = null;
    }

    private Row rateRow(final Feedback.Pending p) {
        CharSequence ask = !p.updated ? getString(R.string.feedback_ask)
                : Ui.tint(this, getString(R.string.feedback_ask_updated).replace("%s", p.version), p.version, R.color.accent);
        // Its own key: a caller that asks for the package means the row with its version (focusId).
        return new Row(Row.ROW, "rate/" + p.id, p.name, ask).icon(p.icon).tap(page(p.id))
                .act(Glyph.THUMB_UP, getString(R.string.feedback_up), new Runnable() {
            public void run() {
                rate("feedback_up", p);
            }
        }).act(Glyph.THUMB_DOWN, getString(R.string.feedback_down), new Runnable() {
            public void run() {
                rate("feedback_down", p);
            }
        }).act(Glyph.CLOSE, getString(R.string.feedback_dismiss), new Runnable() {
            public void run() {
                Feedback.dismiss(MainActivity.this, p.id);
                rebuild();
            }
        });
    }

    private void rate(String mode, Feedback.Pending p) {
        startActivity(new Intent(this, DialogActivity.class).putExtra("nemesis_mode", mode).putExtra("nemesis_id", p.id)
                .putExtra("nemesis_name", p.name).putExtra("nemesis_version", p.version));
    }

    private void attention(List<Row> out, List<Row> stopped) {
        if (!stopped.isEmpty()) out.add(Row.head(getString(R.string.sec_attention) + " (" + stopped.size() + ")"));
        out.addAll(stopped);
    }

    /** On the buttons: how many packages are installed, and how many updates and new ones wait on the USB drive. */
    private void sayTabs(int have) {
        int n = Stick.waiting(this, Unit.jobs);
        if (have != saidCount) ((Btn) findViewById(R.id.tab_installed)).setText(installedText(have));
        if (n != saidUsb) ((Btn) findViewById(R.id.tab_usb)).setText(Glyph.badge(this, getString(R.string.tab_usb), n));
        saidCount = have;
        saidUsb = n;
    }

    private String installedText(int n) {
        return getString(R.string.sec_installed) + (n == 0 ? "" : " (" + n + ")");
    }

    /** What waits for the user, the drive's updates, and what else it has. */
    private void usb(List<Row> progress, List<Row> stopped) {
        Stick s = Stick.last();
        List<Row> out = new ArrayList<Row>();
        attention(out, stopped);
        // What is on its way in or out, or waits for a yes: until that is over nothing else is done with it.
        Set<String> busy = Downloads.busy(this, Unit.jobs);
        for (Row r : progress) busy.add(r.key);
        busy.addAll(Unit.OVER);
        List<StoreList.Entry> ups = new ArrayList<StoreList.Entry>(), rest = new ArrayList<StoreList.Entry>();
        // One that is stuck has its row above.
        if (s != null) for (StoreList.Entry e : s.updates) if (!Jobs.stuck(this, e)) ups.add(e);
        if (s != null) for (StoreList.Entry e : s.rows) if (!ups.contains(e) && !Jobs.stuck(this, e)) rest.add(e);
        if (!ups.isEmpty()) out.add(StoreActivity.updateHead(this, R.string.sec_usb_updates, ups.size(), Stick.updates(this, Unit.jobs), true, true));
        for (StoreList.Entry e : ups) out.add(row(s, e, true, progress, busy));
        if (!rest.isEmpty()) out.add(Row.head(getString(ups.isEmpty() ? R.string.on_stick_head : R.string.on_stick_rest)));
        for (StoreList.Entry e : rest) out.add(row(s, e, false, progress, busy));
        empty(s == null || Stick.due() ? null : getText(s.mounted ? R.string.usb_no_packages : R.string.no_usb));
        rows.show(out);
    }

    /** A package on the drive. Several versions of one may be there, each with a row: only the one being installed shows
     *  how far that is. */
    private Row row(final Stick s, final StoreList.Entry e, boolean update, List<Row> progress, Set<String> busy) {
        Runnable page = new Runnable() {
            public void run() {
                startActivity(PackageActivity.intent(MainActivity.this, e, s.root));
            }
        };
        int c = e.isInstalled ? UpdateRule.compare(e.version, e.installed) : 1;
        CharSequence sum = e.version + (e.version.length() > 0 && e.shortDesc.length() > 0 ? ", " : "") + e.shortDesc;
        if (update) sum = StoreActivity.updateText(this, e, e.installed);
        else if (e.isInstalled && c != 0) sum = Ui.tint(this, getString(R.string.stick_version).replace("%i", e.installed)
                .replace("%s", e.version), e.version, c > 0 ? R.color.accent : R.color.sub);
        Row r = new Row(Row.ROW, "usb/" + e.path, e.name, sum).icon(StoreActivity.icon(e)).tap(page);
        for (Row job : progress) {
            if (!Jobs.installs(e, job.key, job.from, job.version)) continue;
            r.acts.addAll(job.acts);
            return StoreActivity.underWay(this, r, job);
        }
        // Its job has just ended: no button until it is known what is installed now.
        if (Unit.OVER.contains(e.id)) return r;
        // Not read, or not for this unit: its page says more.
        if (e.compat == StoreList.UNKNOWN) return r;
        if (e.compat == StoreList.NONE) {
            r.faint = true;
            return r.value(getString(R.string.not_for_unit_short), R.color.warn);
        }
        if (e.isInstalled && (c == 0 || e.locked)) return r.value(getString(R.string.installed_tag), 0);
        boolean older = e.isInstalled && c < 0 && e.version.length() > 0; // a zip without a version is not older
        return r.act(getString(c > 0 && e.isInstalled ? R.string.update : older ? R.string.downgrade : R.string.install),
                Btn.PLAIN, busy.contains(e.id) ? null : new Runnable() {
            public void run() {
                StoreActivity.install(MainActivity.this, e);
            }
        });
    }

    private Runnable page(final String id) {
        return new Runnable() {
            public void run() {
                Jobs.openPackage(MainActivity.this, id);
            }
        };
    }
}
