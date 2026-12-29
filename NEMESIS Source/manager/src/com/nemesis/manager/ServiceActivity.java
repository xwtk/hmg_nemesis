package com.nemesis.manager;

import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The services installed packages run, each under its package's name. */
public class ServiceActivity extends Page {
    /** One can stop by itself: the list is read again when what it goes by has changed (basis), 5 s after nemesis
     *  said something else, or when it has not come in 30 s. */
    private static final int AGAIN_MS = 5000, LATE_MS = 30000;
    private long again;
    /** That, as of the last look. Before the first list is asked for: what changes from here on is not missed. */
    private String of = basis();
    /** {package/service, mode, state, pid} each, and their packages by id (Installed.parse). */
    private List<String[]> services = new ArrayList<String[]>();
    private Map<String, String[]> pkgs = new HashMap<String, String[]>();
    /** Those that were told to start, until the list has been read again. */
    private final Set<String> starting = new HashSet<String>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        open(SERVICES, false, getString(R.string.services), 0, R.layout.list);
    }

    /** Also after the stop popup closes. */
    @Override
    protected void onResume() {
        super.onResume();
        if (rows != null) reload();
    }

    /** The services as they run, the list of them, and the packages with their names: one that runs once and ends leaves
     *  nothing but its place on the list. */
    private static String basis() {
        File db = new File("/data/nemesis/services.db");
        return Watch.services() + Queue.moved() + ' ' + db.length() + ' ' + db.lastModified();
    }

    @Override
    void poll() {
        String was = of;
        of = basis();
        if (!of.equals(was)) again = 0;
        super.poll();
        if (rows != null && SystemClock.elapsedRealtime() > again) reload();
    }

    private void reload() {
        final int g = ++gen;
        again = SystemClock.elapsedRealtime() + LATE_MS;
        background(new Runnable() {
            public void run() {
                final String out = Cli.run("service", "list");
                final List<String[]> all = parse(out);
                final Map<String, String[]> by = new HashMap<String, String[]>();
                for (String[] p : Installed.parse(Cli.run("pkg-list"))) by.put(p[0], p);
                post(g, new Runnable() {
                    public void run() {
                        again = all.isEmpty() && out.trim().length() > 0 ? SystemClock.elapsedRealtime() + AGAIN_MS : Long.MAX_VALUE;
                        services = all;
                        pkgs = by;
                        // Nothing that reads as a service: what the CLI said instead, if anything
                        empty(all.isEmpty() && out.trim().length() > 0 ? out.trim() : getString(R.string.empty_services));
                        show();
                    }
                });
            }
        });
    }

    private void show() {
        List<Row> next = new ArrayList<Row>();
        for (final String[] s : services) {
            final String id = s[0].substring(0, Math.max(0, s[0].indexOf('/')));
            String[] p = pkgs.get(id);
            final String name = p == null ? s[0] : p[1];
            if (on(s)) wrong.remove(s[0]);
            Row r = trouble(new Row(Row.ROW, s[0], name, state(s, p != null)).icon(p == null ? "" : p[3]), s[0]);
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
                starting.remove(service);
                reload();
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
