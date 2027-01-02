package com.nemesis.manager;

import android.content.Intent;
import android.os.Bundle;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The services installed packages run, each under its package's name. */
public class ServiceActivity extends Page {
    /** {package/service, mode, state, pid} each, as they were read last: the page opens with them. One can stop by itself,
     *  so they are read again when what they go by has changed, and 5 s after nemesis said something else. */
    private static final Kept<List<String[]>> LIST = new Kept<List<String[]>>(5000) {
        @Override
        String basis() {
            return Watch.services();
        }

        @Override
        List<String[]> ask() {
            Cli.Result r = Cli.exec("service", "list");
            List<String[]> all = parse(r.out);
            // Nothing that reads as a service
            fault = all.isEmpty() ? r.out.trim() : "";
            // One that was just installed is to come with its name
            for (String[] s : all) if (Installed.now().of(pkgOf(s)) == null) {
                Installed.get();
                break;
            }
            return !all.isEmpty() || r.rc == 0 && fault.length() == 0 ? all : null;
        }
    };
    private static volatile String fault = "";
    /** Those that were told to start, until the list has been read after that; and those of them where nemesis is done. */
    private final Set<String> starting = new HashSet<String>(), done = new HashSet<String>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        open(SERVICES, false, getString(R.string.services), 0, R.layout.list);
    }

    @Override
    boolean ready() {
        return LIST.now() != null && !LIST.now().isEmpty();
    }

    /** Also after the stop popup closes. */
    @Override
    protected void onResume() {
        super.onResume();
        if (rows == null) return;
        // The first time there is nothing to show yet: not only at the look, which comes after the page is drawn
        if (LIST.now() == null) due();
        show();
    }

    @Override
    void due() {
        Unit.due(LIST);
    }

    @Override
    void poll() {
        super.poll();
        if (rows == null) return;
        if (!LIST.owed()) {
            starting.removeAll(done);
            done.clear();
        }
        show();
    }

    private void show() {
        // Without an answer from nemesis what was there last stays.
        List<String[]> all = LIST.now();
        // What the CLI said instead of a list, if anything
        empty(LIST.failed() && fault.length() > 0 ? fault : all == null ? null : getString(R.string.empty_services));
        if (all == null) return;
        List<Row> next = new ArrayList<Row>();
        for (final String[] s : all) {
            final String id = pkgOf(s);
            // Uninstalled since: it is gone from the next list
            if (Installed.now().of(id) == null && !LIST.settled()) continue;
            PkgList.Pkg p = Installed.now().shown(id);
            final String name = p == null ? s[0] : p.name;
            if (on(s)) wrong.remove(s[0]);
            Row r = trouble(new Row(Row.ROW, s[0], name, state(s, p != null)).icon(p == null ? "" : p.favicon), s[0]);
            if (p != null) {
                r.tap(new Runnable() {
                    public void run() {
                        Jobs.openPackage(ServiceActivity.this, id);
                    }
                });
            }
            // One that runs once counts as starting until it has ended, and can be stopped before.
            boolean wait = starting.contains(s[0]) && !on(s);
            next.add(r.act(getString(wait ? R.string.starting : on(s) ? R.string.stop : R.string.start), Btn.PLAIN,
                    wait ? null : new Runnable() {
                public void run() {
                    if (on(s)) askStop(s[0], name);
                    else start(s[0]);
                }
            }));
        }
        rows.show(next);
    }

    private void start(final String service) {
        boolean told = cli(service, R.string.start_fail, new Runnable() {
            public void run() {
                LIST.stale();
                done.add(service);
            }
        }, "service", "start", service);
        if (!told) return;
        starting.add(service);
        show();
    }

    private void askStop(String service, String name) {
        startActivity(new Intent(this, DialogActivity.class).putExtra("nemesis_mode", "confirm_stop")
                .putExtra("nemesis_id", service)
                .putExtra("nemesis_message", getString(R.string.confirm_stop).replace("%s", name)));
    }

    private static List<String[]> parse(String out) {
        List<String[]> list = new ArrayList<String[]>();
        for (String line : out.split("\n")) {
            line = line.trim();
            String[] p = line.split("\\|");
            if (p.length < 3 || line.startsWith("nemesis:")) continue;
            list.add(new String[] {p[0], p[1], p[2], p.length > 3 && !"0".equals(p[3]) ? p[3] : ""});
        }
        return list;
    }

    private static String pkgOf(String[] s) {
        return s[0].substring(0, Math.max(0, s[0].indexOf('/')));
    }

    private static boolean on(String[] s) {
        return "running".equals(s[2]);
    }

    /** "Running, PID 812, name, mode"; the name only where the row does not say it. */
    private CharSequence state(String[] s, boolean named) {
        String word = on(s) ? getString(R.string.running) : "stopped".equals(s[2]) ? getString(R.string.stopped)
                : "failed".equals(s[2]) ? getString(R.string.failed) : s[2];
        String t = word + (s[3].length() > 0 ? ", PID " + s[3] : "")
                + (named ? ", " + s[0].substring(s[0].indexOf('/') + 1) : "") + (s[1].length() > 0 ? ", " + s[1] : "");
        return Ui.tint(this, t, word, on(s) ? R.color.good : "failed".equals(s[2]) ? R.color.risk : R.color.sub);
    }
}
