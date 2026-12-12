package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The services installed packages run, each under its package's name. */
public class ServiceActivity extends Page {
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

    private void reload() {
        new Thread(new Runnable() {
            public void run() {
                final String out = Cli.run("service", "list");
                final List<String[]> services = parse(out);
                final Map<String, String[]> pkgs = new HashMap<String, String[]>();
                for (String[] p : PackageActivity.parseList(Cli.run("pkg-list"))) pkgs.put(p[0], p);
                ui(new Runnable() {
                    public void run() {
                        // Nothing that reads as a service: what the CLI said instead, if anything
                        empty(services.isEmpty() && out != null && out.trim().length() > 0 ? out.trim()
                                : getString(R.string.empty_services));
                        show(services, pkgs);
                    }
                });
            }
        }).start();
    }

    private void show(List<String[]> services, Map<String, String[]> pkgs) {
        List<Row> next = new ArrayList<Row>();
        for (final String[] s : services) {
            final String id = s[0].substring(0, Math.max(0, s[0].indexOf('/')));
            String[] p = pkgs.get(id);
            final String name = p == null ? s[0] : p[1];
            Row r = new Row(Row.ROW, s[0], name, state(this, s, p != null)).icon(p == null ? "" : p[3]);
            if (p != null) {
                r.tap(new Runnable() {
                    public void run() {
                        Jobs.openPackage(ServiceActivity.this, id);
                    }
                });
            }
            next.add(r.act(getString(on(s) ? R.string.stop : R.string.start), Btn.PLAIN, new Runnable() {
                public void run() {
                    toggle(ServiceActivity.this, s, name, new Runnable() {
                        public void run() {
                            reload();
                        }
                    });
                }
            }));
        }
        rows.show(next);
    }

    /** `service list` as {package/service, mode, state, pid}. */
    static List<String[]> parse(String out) {
        List<String[]> list = new ArrayList<String[]>();
        for (String line : (out == null ? "" : out).split("\n")) {
            line = line.trim();
            String[] p = line.split("\\|");
            if (p.length < 3 || line.startsWith("nemesis:")) continue;
            list.add(new String[] {p[0], p[1], p[2], p.length > 3 && !"0".equals(p[3]) ? p[3] : ""});
        }
        return list;
    }

    static boolean on(String[] s) {
        return "running".equals(s[2]);
    }

    /** "Running · PID 812 · name · mode"; the name only where the row does not say it. */
    static CharSequence state(Context c, String[] s, boolean named) {
        String word = on(s) ? c.getString(R.string.running) : "stopped".equals(s[2]) ? c.getString(R.string.stopped)
                : "failed".equals(s[2]) ? c.getString(R.string.failed) : s[2];
        String t = word + (s[3].length() > 0 ? " · PID " + s[3] : "")
                + (named ? " · " + s[0].substring(s[0].indexOf('/') + 1) : "") + (s[1].length() > 0 ? " · " + s[1] : "");
        return Ui.tint(c, t, word, on(s) ? R.color.good : "failed".equals(s[2]) ? R.color.risk : R.color.sub);
    }

    /** Starts s and then runs after; a stop is asked about first, and the page reads the list again on its return. */
    static void toggle(Page p, String[] s, String name, Runnable after) {
        if (!on(s)) {
            p.cli(after, "service", "start", s[0]);
            return;
        }
        p.startActivity(new Intent(p, DialogActivity.class).putExtra("nemesis_mode", "confirm_stop")
                .putExtra("nemesis_id", s[0]).putExtra("nemesis_message",
                        p.getString(R.string.confirm_stop).replace("%s", name)));
    }
}
