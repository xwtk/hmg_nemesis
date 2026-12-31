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

/** Advanced › Services: those installed packages run, each under its package's name. My Packages opens it too, when
 *  some of them were stopped. */
public class ServiceActivity extends Page {
    /** One can stop by itself: the list is read again when what it goes by has changed (basis), 5 s after nemesis
     *  said something else, or when it has not come in 30 s. */
    private static final int AGAIN_MS = 5000, LATE_MS = 30000;
    private long again;
    /** That, as of the last look. Before the first list is asked for: what changes from here on is not missed. */
    private String of = basis();
    /** {package/service, mode, state, pid} each, and their packages by id (Installed.parse): as they were read last, so
     *  the page opens with them. */
    private static List<String[]> services = new ArrayList<String[]>();
    private static Map<String, String[]> pkgs = new HashMap<String, String[]>();
    /** The services' packages pkg-list named when pkgs was read, and the time and size of packages.db: it is read again
     *  when one of them changes, not every time. */
    private static Set<String> pkgsFor = new HashSet<String>();
    private static String pkgsAt = "";
    /** Those that were told to start, until the list has been read again. */
    private final Set<String> starting = new HashSet<String>();

    static void open(Page from) {
        from.startActivity(new Intent(from, ServiceActivity.class).putExtra("section", from.section));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        open(getIntent().getIntExtra("section", TOOLS), true, getString(R.string.services), 0, R.layout.list);
    }

    @Override
    boolean ready() {
        return !services.isEmpty();
    }

    /** Also after the stop popup closes. */
    @Override
    protected void onResume() {
        super.onResume();
        if (rows == null) return;
        show();
        reload(true);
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
        if (rows != null && SystemClock.elapsedRealtime() > again) reload(false);
    }

    /** names: read the packages' names again even if nothing says that they changed. */
    private void reload(boolean names) {
        final int g = ++gen;
        final Map<String, String[]> had = names ? null : pkgs;
        final Set<String> hadFor = pkgsFor;
        final String hadAt = pkgsAt;
        again = SystemClock.elapsedRealtime() + LATE_MS;
        background(new Runnable() {
            public void run() {
                final String out = Cli.run("service", "list");
                final List<String[]> all = parse(out);
                final Set<String> ids = new HashSet<String>();
                for (String[] s : all) ids.add(pkgOf(s[0]));
                Map<String, String[]> by = had;
                Set<String> got = ids;
                File db = new File("/data/nemesis/packages.db");
                final String at = db.lastModified() + " " + db.length();
                if (by == null || !ids.equals(hadFor) || !at.equals(hadAt)) {
                    String list = Cli.run("pkg-list");
                    by = new HashMap<String, String[]>();
                    for (String[] p : Installed.parse(list)) by.put(p[0], p);
                    // A package pkg-list did not list (it failed, or the record comes after the services) is read next time
                    got = new HashSet<String>(ids);
                    got.retainAll(listed(list));
                }
                final Map<String, String[]> named = by;
                final Set<String> namedFor = got;
                post(g, new Runnable() {
                    public void run() {
                        again = all.isEmpty() && out.trim().length() > 0 ? SystemClock.elapsedRealtime() + AGAIN_MS : Long.MAX_VALUE;
                        services = all;
                        pkgs = named;
                        pkgsFor = namedFor;
                        pkgsAt = at;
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
            final String id = pkgOf(s[0]);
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
                reload(false);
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

    /** Every package pkg-list names, core ones too (Installed.parse leaves those out). */
    private static Set<String> listed(String pkgList) {
        Set<String> ids = new HashSet<String>();
        for (String line : pkgList.split("\n")) {
            String[] p = line.trim().split("\\|", -1);
            if (p.length >= 3 && p[0].length() > 0 && !line.startsWith("nemesis:")) ids.add(p[0]);
        }
        return ids;
    }

    private static String pkgOf(String service) {
        return service.substring(0, Math.max(0, service.indexOf('/')));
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
