package com.nemesis.manager;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.TextUtils;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** My Packages, the Manager's first page: installs in progress, interrupted or failed ones, updates, and
 *  what is installed. Every install, update and uninstall shows here; there are no progress popups. */
public class MainActivity extends Page {
    private List<String[]> installed = new ArrayList<String[]>();
    /** id to installed version, from pkg-list. */
    private Map<String, String> versions = new HashMap<String, String>();
    /** pkg-list has answered. */
    private boolean listed;
    private String jobSig;
    private String focusId;
    /** What `nemesis health` said last; null until it has, or when it did not answer. */
    private Health.State health;
    private long healthAt;
    private boolean healthBusy;
    private static final long HEALTH_MS = 30000;
    /** There is a connection: without one no update is offered. */
    private boolean online;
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
        super.onCreate(savedInstanceState);
        if (!open(PACKAGES, false, getString(R.string.my_packages), 0, R.layout.list)) return;
        take(getIntent());
        FirstRun.next(this);
    }

    /** Opened again: for an install's row, for a question, or for the first-start ones (UpdateService). */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        take(intent);
        if (intent.hasExtra(FirstRun.EXTRA)) FirstRun.next(this);
    }

    private void take(Intent i) {
        focusId = i.getStringExtra("focus_id");
        i.removeExtra("focus_id");
        if (!i.getBooleanExtra("ask_resume", false)) return;
        i.removeExtra("ask_resume");
        ask("confirm_resume");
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
        jobSig = null;
        healthAt = 0;
        online = Portal.connected(this);
        findUpdates();
    }

    /** Asks the portal: once per visit and when the connection comes back, not per poll. */
    private void findUpdates() {
        new Thread(new Runnable() {
            public void run() {
                PkgUpdates.find(MainActivity.this);
            }
        }).start();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(refront);
        super.onDestroy();
    }

    /** pkg-list again whenever a job came or went. */
    private void loadInstalled() {
        new Thread(new Runnable() {
            public void run() {
                final String out = Cli.run("pkg-list");
                final List<String[]> next = PackageActivity.parseList(out);
                final Map<String, String> vers = StoreList.parseInstalled(out);
                ui(new Runnable() {
                    public void run() {
                        installed = next;
                        versions = vers;
                        PkgUpdates.recount(vers);
                        listed = true;
                        // No rows at all is an error from the CLI, not an empty unit: show it.
                        empty(vers.isEmpty() && out.trim().length() > 0 ? out.trim() : getString(R.string.empty_packages));
                        rebuild();
                    }
                });
                // After the list shows: launcher stubs from a 1.17.3 test build go.
                Stubs.removeAll(getApplicationContext());
            }
        }).start();
    }

    @Override
    void poll() {
        super.poll();
        StringBuilder sig = new StringBuilder();
        for (Queue.Job j : Queue.list()) sig.append(j.seq).append(j.state).append(',');
        if (!sig.toString().equals(jobSig)) {
            jobSig = sig.toString();
            loadInstalled();
        }
        boolean now = Portal.connected(this);
        if (now && !online) findUpdates();
        online = now;
        if (healthAt == 0 || SystemClock.elapsedRealtime() - healthAt >= HEALTH_MS) loadHealth();
        rebuild();
    }

    /** Off the main thread; the row keeps its last answer meanwhile. */
    private void loadHealth() {
        if (healthBusy) return;
        healthBusy = true;
        healthAt = SystemClock.elapsedRealtime();
        new Thread(new Runnable() {
            public void run() {
                // No repairs: those have rows of their own under Interrupted.
                final Health.State s = Health.parse(Cli.run("health"), null);
                ui(new Runnable() {
                    public void run() {
                        healthBusy = false;
                        health = s;
                        rebuild();
                    }
                });
            }
        }).start();
    }

    /** What needs attention first, and a tap opens its fix; null when all is well. */
    private Row healthRow() {
        final Health.State s = health;
        if (s == null || s.kind == Health.OK) return null;
        boolean safe = s.kind == Health.SAFE;
        final int n = s.services.size();
        Row r = safe ? Row.banner(getString(R.string.health_safe), getString(R.string.health_safe_sum))
                : Row.banner(n == 1 ? getString(R.string.health_service) : getString(R.string.health_services, n),
                        TextUtils.join(", ", s.services));
        return r.tap(new Runnable() {
            public void run() {
                if (s.kind == Health.SERVICE && n > 1) go(SERVICES, null);
                else askHealth(s);
            }
        });
    }

    private void askHealth(Health.State s) {
        Intent ask = new Intent(this, DialogActivity.class);
        if (s.kind == Health.SERVICE) {
            String name = s.services.get(0);
            ask.putExtra("nemesis_mode", "health_service");
            ask.putExtra("nemesis_id", name);
            ask.putExtra("nemesis_message", getString(R.string.health_service_q).replace("%s", name));
        } else {
            String text = getString(s.safe == 1 ? R.string.health_safe_manual
                    : s.safe == 3 ? R.string.health_safe_restarts : R.string.health_safe_boot);
            if (s.safe != 1 && s.lastName.length() > 0)
                text += "\n\n" + getString(R.string.health_safe_last).replace("%s", s.lastName);
            ask.putExtra("nemesis_mode", "health_safe");
            ask.putExtra("health_safe", s.safe);
            ask.putExtra("nemesis_message", text);
        }
        startActivity(ask);
    }

    /** "My Packages" and how many are loaded: installed, and not cut off or damaged. Safe mode has its own row. */
    private void showCount(int loaded) {
        boolean safe = health != null && health.kind == Health.SAFE;
        ((TextView) findViewById(R.id.title_bar_text)).setTypeface(Typeface.DEFAULT);
        title(SmallSpan.after(this, getString(R.string.my_packages), loaded == 0 || safe ? ""
                : getResources().getQuantityString(R.plurals.loaded, loaded, loaded), 18));
    }

    private void rebuild() {
        List<Row> progress = new ArrayList<Row>(), stopped = new ArrayList<Row>(), next = new ArrayList<Row>();
        Jobs.rows(this, versions.keySet(), progress, stopped);
        Set<String> busy = new HashSet<String>(), halted = new HashSet<String>();
        // A refused or failed update leaves the old version loaded.
        for (Queue.Job j : Queue.list())
            if (!j.active() && ("repair".equals(j.action) || "interrupted".equals(j.state))) halted.add(j.id);
        for (List<Row> some : java.util.Arrays.asList(progress, stopped))
            for (Row r : some) {
                busy.add(r.key);
                if (versions.containsKey(r.key) || StoreActivity.known(r.key) != null) r.tap(page(r.key));
            }
        int loaded = 0;
        List<Row> ups = new ArrayList<Row>();
        for (String[] p : installed) {
            if (!halted.contains(p[0])) loaded++;
            StoreList.Entry up = !online || StoreActivity.noAnswer || busy.contains(p[0]) ? null
                    : PkgUpdates.of(p[0], versions.get(p[0]));
            if (up != null) ups.add(StoreActivity.updateRow(this, up, p[1], versions.get(p[0])).icon(p[3]).tap(page(p[0])));
        }
        showCount(loaded);
        Row attention = healthRow();
        if (attention != null) next.add(attention);
        if (!progress.isEmpty()) next.add(Row.head(getString(R.string.sec_progress)));
        next.addAll(progress);
        if (!stopped.isEmpty()) next.add(Row.head(getString(R.string.sec_interrupted)));
        next.addAll(stopped);
        if (!ups.isEmpty()) next.add(StoreActivity.updateHead(this, ups.size(), true));
        next.addAll(ups);
        // With only the installed ones there is nothing to tell them from.
        if (!next.isEmpty() && !installed.isEmpty())
            next.add(Row.head(getString(R.string.sec_installed) + " (" + installed.size() + ")"));
        for (String[] p : installed) {
            String have = versions.get(p[0]);
            next.add(new Row(Row.ROW, p[0], p[1], p[2]).icon(p[3]).tap(page(p[0])).value(have == null ? "" : have, 0));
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
