package com.nemesis.manager;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** My Packages, the Manager's first page: what is stuck, installs in progress, updates, and
 *  what is installed. Every install, update and uninstall shows here; there are no progress popups. */
public class MainActivity extends Page {
    private List<String[]> installed = new ArrayList<String[]>();
    /** id to installed version, from pkg-list. */
    private Map<String, String> versions = new HashMap<String, String>();
    /** pkg-list has answered. */
    private boolean listed;
    private String jobSig;
    private String focusId;
    /** The CLI gave no list: it is asked again after a while. */
    private static final int AGAIN_MS = 5000;
    private final Runnable again = new Runnable() {
        public void run() {
            jobSig = null;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // What was installed last time, until pkg-list has answered
        String last = Installed.last(this);
        installed = Installed.parse(last);
        versions = StoreList.parseInstalled(last);
        // Android ended the app while it was closed
        if (savedInstanceState != null) away |= savedInstanceState.getBoolean("away");
        super.onCreate(savedInstanceState);
        if (!open(PACKAGES, false, getString(R.string.my_packages), R.layout.home_tools, R.layout.list)) return;
        if (!take(getIntent())) FirstRun.next(this);
    }

    /** Opened again: for an install's row, for a question, or for the first-start ones (UpdateService). */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        boolean anew = anew();
        if (!take(intent) && (anew || intent.hasExtra(FirstRun.EXTRA))) FirstRun.next(this);
    }

    /** True when it was closed since it was last seen (quit): it then starts from the top, with nothing left of before. */
    private boolean anew() {
        if (!away || rows == null) return false;
        away = false;
        wrong.clear();
        note(null, false, false);
        rows.keep(null, 0, 0);
        list.setSelection(0);
        return true;
    }

    /** What was saved of a page that was closed since is not for the one that takes its place. */
    @Override
    protected void onRestoreInstanceState(Bundle b) {
        if (!away) super.onRestoreInstanceState(b);
    }

    @Override
    boolean ready() {
        return !installed.isEmpty();
    }

    /** True when it asked something: the first-start questions would take its place, and wait for another time. */
    private boolean take(Intent i) {
        focusId = i.getStringExtra("focus_id");
        i.removeExtra("focus_id");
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
        jobSig = null;
        healthAt = 0;
        // Once per visit, not per poll
        findUpdates();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(refront);
        handler.removeCallbacks(again);
        super.onDestroy();
    }

    /** pkg-list again whenever a job came or went. */
    private void loadInstalled() {
        final int g = ++gen;
        background(new Runnable() {
            public void run() {
                final String out = Cli.run("pkg-list");
                final List<String[]> next = Installed.parse(out);
                final Map<String, String> vers = StoreList.parseInstalled(out);
                if (!vers.isEmpty()) Installed.keep(MainActivity.this, out);
                post(g, new Runnable() {
                    public void run() {
                        installed = next;
                        versions = vers;
                        PkgUpdates.recount(vers);
                        listed = true;
                        // No rows at all is an error from the CLI, not an empty unit: show it.
                        boolean failed = vers.isEmpty() && out.trim().length() > 0;
                        empty(failed ? out.trim() : getString(R.string.empty_packages));
                        rebuild();
                        if (failed) handler.postDelayed(again, AGAIN_MS);
                    }
                });
            }
        });
    }

    /** loadInstalled counts them. */
    @Override
    void jobEnded() {
    }

    @Override
    void poll() {
        super.poll();
        StringBuilder sig = new StringBuilder();
        for (Queue.Job j : jobs) sig.append(j.seq).append(j.state).append(',');
        if (!sig.toString().equals(jobSig)) {
            jobSig = sig.toString();
            loadInstalled();
        }
        rebuild();
    }

    /** Services that were given up on, and a tap opens the fix; null when there are none. Safe mode is Page's. */
    private Row stoppedRow() {
        final Health.State s = health;
        if (s == null || s.kind != Health.SERVICE) return null;
        final int n = s.services.size();
        return Row.banner(n == 1 ? getString(R.string.health_service) : getString(R.string.health_services, n),
                TextUtils.join(", ", s.services)).tap(new Runnable() {
            public void run() {
                if (n > 1) go(SERVICES, null);
                else askHealth(s);
            }
        });
    }

    private void rebuild() {
        List<Row> progress = new ArrayList<Row>(), stopped = new ArrayList<Row>(), next = new ArrayList<Row>();
        Jobs.rows(this, versions.keySet(), progress, stopped);
        Set<String> busy = new HashSet<String>();
        for (List<Row> some : Arrays.asList(progress, stopped))
            for (Row r : some) {
                busy.add(r.key);
                if (versions.containsKey(r.key) || Catalog.known(r.key) != null) r.tap(page(r.key));
            }
        wrong.keySet().removeAll(busy);
        int n = installed.size();
        text(R.id.count, n == 0 ? "" : getResources().getQuantityString(R.plurals.packages, n, n));
        List<Row> ups = new ArrayList<Row>();
        List<StoreList.Entry> newer = new ArrayList<StoreList.Entry>();
        for (String[] p : installed) {
            boolean damaged = p[4].length() > 0;
            // Without a connection no update is offered.
            StoreList.Entry up = !online || Catalog.noAnswer || damaged || busy.contains(p[0]) ? null
                    : PkgUpdates.of(p[0], versions.get(p[0]));
            if (up == null) continue;
            newer.add(up);
            ups.add(StoreActivity.updateRow(this, up, p[1], versions.get(p[0])).icon(p[3]).tap(page(p[0])));
        }
        Row attention = stoppedRow();
        if (attention != null) next.add(attention);
        if (!stopped.isEmpty()) next.add(Row.head(getString(R.string.sec_attention) + " (" + stopped.size() + ")"));
        next.addAll(stopped);
        if (!progress.isEmpty()) next.add(Row.head(getString(R.string.sec_progress)));
        next.addAll(progress);
        if (!ups.isEmpty()) next.add(StoreActivity.updateHead(this, newer.size(), newer, true));
        next.addAll(ups);
        // With only the installed ones there is nothing to tell them from.
        if (!next.isEmpty() && !installed.isEmpty())
            next.add(Row.head(getString(R.string.sec_installed) + " (" + installed.size() + ")"));
        for (String[] p : installed) {
            String have = versions.get(p[0]);
            Row r = new Row(Row.ROW, p[0], p[1], p[2]).icon(p[3]).tap(page(p[0])).value(have == null ? "" : have, 0);
            // With a job, that one's row says where it stands.
            if (p[4].length() > 0 && !busy.contains(p[0])) {
                r.summary = getString(R.string.damaged_row);
                r.summaryColor = R.color.warn;
            }
            next.add(r);
        }
        if (listed || !next.isEmpty()) rows.show(next);
        if (focusId == null) return;
        // Once, to the row a caller asked for: its job, its download, or the package
        int at = rows.find(focusId);
        if (at < 0) return;
        list.setSelection(at);
        focusId = null;
    }

    private Runnable page(final String id) {
        return new Runnable() {
            public void run() {
                Jobs.openPackage(MainActivity.this, id);
            }
        };
    }
}
