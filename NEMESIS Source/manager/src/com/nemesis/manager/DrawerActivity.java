package com.nemesis.manager;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Settings › Shortcut drawer ›; "drawer_page" opens its Shortcuts. Each change is
 *  saved, and the drawer follows it, at once. */
public class DrawerActivity extends Page {
    private static final String PAGE = "drawer_page", SHORTCUTS = "shortcuts";
    private static final int[] EDGES = {R.string.drawer_edge_top, R.string.drawer_edge_bottom};
    private static final int[] AREAS = {R.string.drawer_part_left, R.string.drawer_part_center,
            R.string.drawer_part_right, R.string.drawer_part_full};

    private boolean picking;
    /** id to {id, name, icon}, for what there is to open: packages (Installed.withApp), then the
     *  Android apps in /data (DrawerConfig.APP). */
    private Map<String, String[]> pkgs;
    /** As DrawerConfig.offers takes it; read with pkgs. */
    private Map<String, String> twins;
    /** Each one either page's pkgs has had while the Manager runs: a ticked one gone for now keeps its name. Main
     *  thread only. */
    private static final Map<String, String[]> KNOWN = new HashMap<String, String[]>();
    /** A read runs, and another was asked for meanwhile. */
    private boolean listing, again;
    /** NEMESIS gave no list and there is none yet: it is asked again after a while. */
    private static final int RETRY_MS = 5000;
    private final Runnable retry = new Runnable() {
        public void run() {
            read();
        }
    };
    /** What a ticked one that is missing says while NEMESIS has package work queued or running, as of the page's
     *  last look (0: none runs). An update takes a package's Android app away until it has installed the new one,
     *  so the app is Updating meanwhile, not Not installed. */
    private int working;
    private boolean listening;
    /** An Android app installed, uninstalled, enabled or disabled while the page shows: the list as it is now. */
    private final BroadcastReceiver apps = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            read();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        picking = SHORTCUTS.equals(getIntent().getStringExtra(PAGE));
        open(SETTINGS, true, getString(picking ? R.string.drawer_shortcuts : R.string.drawer), 0, R.layout.list);
        working = working(Unit.jobs);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (rows == null) return;
        IntentFilter f = new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);
        f.addDataScheme("package");
        registerReceiver(apps, f);
        listening = true;
        show();
        // Each time it shows: a package updated or uninstalled while this page was behind another shows as it is now.
        read();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (listening) unregisterReceiver(apps);
        listening = false;
        handler.removeCallbacks(retry);
    }

    /** Package work starting relabels a ticked app that is missing; its end reads the list again, which also unticks
     *  what it uninstalled. */
    @Override
    void poll() {
        super.poll();
        int was = working;
        working = working(Unit.jobs);
        if (working == was || rows == null) return;
        if (working != 0) show();
        else read();
    }

    /** Uninstalling while only uninstalls are queued or run, Updating with anything else (an install over an
     *  installed package), 0 with neither. */
    static int working(List<Queue.Job> jobs) {
        int s = 0;
        for (Queue.Job j : jobs) {
            if (!j.active()) continue;
            if (!"uninstall".equals(j.action)) return R.string.updating;
            s = R.string.uninstalling;
        }
        return s;
    }

    /** pkg-list and the Android apps, off the main thread; then the ticked ones uninstalled since are unticked. */
    private void read() {
        if (listing) {
            again = true;
            return;
        }
        listing = true;
        again = false;
        new Thread(new Runnable() {
            public void run() {
                String out = Cli.run("pkg-list");
                final Set<String> installed = DrawerConfig.installed(out);
                final Map<String, String[]> next = new LinkedHashMap<String, String[]>();
                // Android apps installed in /data, after the packages; the key is also the icon.
                List<String[]> found = AppList.load(DrawerActivity.this, false);
                final Map<String, String> same = new HashMap<String, String>();
                for (String[] p : Installed.withApp(out)) {
                    next.put(p[0], p);
                    for (String a : AppList.opened(DrawerActivity.this, p[0], p[1], found)) same.put(DrawerConfig.APP + a, p[0]);
                }
                for (String[] a : found) {
                    String key = DrawerConfig.APP + a[0];
                    next.put(key, new String[] {key, a[1], key});
                }
                ui(new Runnable() {
                    public void run() {
                        listing = false;
                        if (again) read();
                        // A failed read (NEMESIS still starting) keeps the rows shown, as the drawer does.
                        if (installed == null) {
                            if (pkgs == null && listening) handler.postDelayed(retry, RETRY_MS);
                            return;
                        }
                        pkgs = next;
                        twins = same;
                        KNOWN.putAll(next);
                        show();
                    }
                });
                if (installed == null) return;
                final Set<String> gone = DrawerService.uninstalled(DrawerActivity.this,
                        DrawerService.load(DrawerActivity.this).shortcuts, installed);
                if (gone.isEmpty()) return;
                runOnUiThread(new Runnable() {
                    public void run() {
                        DrawerConfig c = DrawerService.load(DrawerActivity.this);
                        if (c.shortcuts.removeAll(gone)) DrawerService.save(DrawerActivity.this, c);
                        if (!isFinishing()) show();
                    }
                });
            }
        }).start();
    }

    private void show() {
        List<Row> out = new ArrayList<Row>();
        DrawerConfig c = DrawerService.load(this);
        if (picking) {
            if (pkgs == null) return;
            shortcuts(c, out);
        } else {
            settings(c, out);
        }
        rows.show(out);
    }

    private void settings(final DrawerConfig c, List<Row> out) {
        out.add(Row.tall(getString(R.string.drawer_on), "").box(c.on).tap(new Runnable() {
            public void run() {
                c.on = !c.on;
                save(c);
            }
        }));
        out.add(Row.tall(getString(R.string.drawer_shortcuts), names(c)).more(new Runnable() {
            public void run() {
                startActivity(new Intent(DrawerActivity.this, DrawerActivity.class).putExtra(PAGE, SHORTCUTS));
            }
        }));
        out.add(Row.tall(getString(R.string.drawer_area), areaLabel(this, c.edge, c.area)).more(choice(ChoiceActivity.AREA)));
        out.add(Row.tall(getString(R.string.drawer_handle), getString(R.string.drawer_handle_sum)).box(c.handle).tap(new Runnable() {
            public void run() {
                c.handle = !c.handle;
                save(c);
            }
        }));
        out.add(Row.tall(getString(R.string.drawer_close), closeLabel(this, c.close)).more(choice(ChoiceActivity.CLOSE)));
    }

    private Runnable choice(final String what) {
        return new Runnable() {
            public void run() {
                ChoiceActivity.open(DrawerActivity.this, what);
            }
        };
    }

    private void save(DrawerConfig c) {
        DrawerService.save(this, c);
        show();
    }

    /** Ticked first, in drawer order (the arrows move them). An uninstalled package or Android app was unticked
     *  when the list was read, and one that cannot be opened now stays so it can be unticked: Updating or
     *  Uninstalling while package work runs, which can have a package's app away for a while. */
    private void shortcuts(DrawerConfig c, List<Row> out) {
        boolean none = c.shortcuts.isEmpty();
        if (none && pkgs.isEmpty()) {
            empty(getString(R.string.drawer_nothing));
            return;
        }
        out.add(Row.note(none ? names(c) : getString(R.string.drawer_note)));
        for (int i = 0; i < c.shortcuts.size(); i++) {
            String id = c.shortcuts.get(i);
            String[] p = pkgs.get(id), k = KNOWN.get(id);
            Row r = p == null ? new Row(Row.ROW, id, k != null ? k[1] : id,
                    getString(working != 0 ? working : R.string.drawer_gone)).icon("")
                    : new Row(Row.ROW, id, p[1], "").icon(p[2]);
            r.act(Glyph.UP, getString(R.string.move_up), i == 0 ? null : move(id, -1));
            r.act(Glyph.DOWN, getString(R.string.move_down), i == c.shortcuts.size() - 1 ? null : move(id, 1));
            out.add(r.box(true).tap(tick(id)));
        }
        boolean head = false, full = c.shortcuts.size() >= DrawerConfig.MAX;
        for (String[] p : pkgs.values()) {
            if (!c.offers(p[0], twins)) continue;
            if (!head && !none) out.add(Row.head(getString(R.string.drawer_not_in)));
            if (!head && full) out.add(Row.note(getString(R.string.drawer_full)));
            head = true;
            Row r = new Row(Row.ROW, p[0], p[1], "").icon(p[2]).box(false);
            r.faint = full;
            out.add(full ? r : r.tap(tick(p[0])));
        }
    }

    private Runnable move(final String id, final int by) {
        return new Runnable() {
            public void run() {
                DrawerConfig c = DrawerService.load(DrawerActivity.this);
                if (c.move(id, by)) save(c);
            }
        };
    }

    private Runnable tick(final String id) {
        return new Runnable() {
            public void run() {
                DrawerConfig c = DrawerService.load(DrawerActivity.this);
                if (c.shortcuts.remove(id) || c.add(id)) save(c);
            }
        };
    }

    private String names(DrawerConfig c) {
        if (c.shortcuts.isEmpty()) return getString(R.string.drawer_none, DrawerConfig.MAX);
        StringBuilder sb = new StringBuilder(getString(R.string.drawer_count, c.shortcuts.size(), DrawerConfig.MAX));
        if (pkgs == null) return sb.toString();
        for (int i = 0; i < c.shortcuts.size(); i++) {
            String[] p = pkgs.get(c.shortcuts.get(i));
            if (p == null) p = KNOWN.get(c.shortcuts.get(i));
            sb.append(i == 0 ? ": " : ", ").append(p != null ? p[1] : c.shortcuts.get(i));
        }
        return sb.toString();
    }

    static String areaLabel(Context c, String edge, String area) {
        return c.getString(EDGES[Math.max(0, Arrays.asList(DrawerConfig.EDGES).indexOf(edge))]) + ", "
                + c.getString(AREAS[Math.max(0, Arrays.asList(DrawerConfig.AREAS).indexOf(area))]);
    }

    static String closeLabel(Context c, int s) {
        return s == 0 ? c.getString(R.string.drawer_close_never) : c.getString(R.string.drawer_close_after, s);
    }
}
