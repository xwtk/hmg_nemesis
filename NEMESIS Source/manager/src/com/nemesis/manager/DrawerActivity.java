package com.nemesis.manager;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Settings › Shortcut drawer ›, also the drawer's gear; "drawer_page" opens Shortcuts, Pull area or
 *  Auto-close. Each change is saved, and the drawer follows it, at once. */
public class DrawerActivity extends Activity {
    private static final String PAGE = "drawer_page";
    private static final int[] EDGES = {R.string.drawer_edge_top, R.string.drawer_edge_bottom};
    private static final int[] AREAS = {R.string.drawer_part_center, R.string.drawer_part_left,
            R.string.drawer_part_right, R.string.drawer_part_full};

    private String page;
    private final ArrayList<TwoLineAdapter.Row> rows = new ArrayList<TwoLineAdapter.Row>();
    private final ArrayList<String> checked = new ArrayList<String>();
    private CheckAdapter checks;
    /** id to its row in the Manager's package list, for those with something to open (Stubs.packages),
     *  after the Manager's own; then the Android apps in /data (DrawerConfig.APP). */
    private Map<String, TwoLineAdapter.Row> pkgs;
    private boolean listing;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        page = getIntent().getStringExtra(PAGE);
        if (!Ui.setLayout(this, R.layout.activity_list)) Ui.fallbackShell(this, true, false, false);
        Ui.bindTitle(this, "shortcuts".equals(page) ? R.string.drawer_shortcuts : "area".equals(page) ? R.string.drawer_area
                : "close".equals(page) ? R.string.drawer_close : R.string.drawer);
        View bar = findViewById(R.id.btn_bar);
        if (bar != null) bar.setVisibility(View.GONE);
        TextView empty = (TextView) findViewById(R.id.empty);
        if (empty != null) empty.setText(R.string.loading);
        ListView lv = (ListView) findViewById(R.id.list);
        if (lv == null) return;
        lv.setEmptyView(empty);
        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                if (pos >= 0 && pos < rows.size()) onRow(rows.get(pos).key);
            }
        });
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        // The drawer's gear (no page) found a subpage left open on top (CLEAR_TOP | SINGLE_TOP): close
        // it, so the drawer's own page under it shows, and Back still leads where it did.
        if (page != null && i.getStringExtra(PAGE) == null) finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        bind();
        // Each time it shows: a package updated or uninstalled while this page was behind another shows as it is now.
        if (listing || "area".equals(page) || "close".equals(page)) return;
        listing = true;
        new Thread(new Runnable() {
            public void run() {
                String out = Cli.run("pkg-list");
                final Set<String> installed = DrawerConfig.installed(out);
                Set<String> open = new HashSet<String>();
                for (String[] p : Stubs.packages(out)) open.add(p[0]);
                final Map<String, TwoLineAdapter.Row> next = new LinkedHashMap<String, TwoLineAdapter.Row>();
                String[] m = DrawerService.manager(DrawerActivity.this);
                next.put(m[0], row(m[1], m[3], m[0], m[2])); // always there, so first
                for (TwoLineAdapter.Row r : PackageActivity.parseList(out)) {
                    if (!open.contains(r.key)) continue;
                    r.title = PackageActivity.unescape(r.title); // as the drawer's tiles
                    next.put(r.key, r);
                }
                // Android apps installed in /data, after the packages; the key is also the icon.
                for (TwoLineAdapter.Row a : AppList.load(DrawerActivity.this, false, true)) {
                    String key = DrawerConfig.APP + a.key;
                    next.put(key, row(a.title, a.summary, key, key));
                }
                runOnUiThread(new Runnable() {
                    public void run() {
                        listing = false;
                        // A failed read (NEMESIS still starting) keeps the rows shown, as the drawer does.
                        if (isFinishing() || installed == null && pkgs != null) return;
                        pkgs = next;
                        bind();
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
                        if (!isFinishing()) bind();
                    }
                });
            }
        }).start();
    }

    private void bind() {
        ListView lv = (ListView) findViewById(R.id.list);
        if (lv == null) return;
        DrawerConfig c = DrawerService.load(this);
        rows.clear();
        checked.clear();
        if ("area".equals(page)) {
            for (String e : DrawerConfig.EDGES)
                for (String a : DrawerConfig.AREAS) {
                    boolean now = e.equals(c.edge) && a.equals(c.area);
                    rows.add(new TwoLineAdapter.Row(areaLabel(e, a), now ? getString(R.string.selected) : "", e + "/" + a, false));
                }
            lv.setAdapter(new TwoLineAdapter(this, rows));
            return;
        }
        if ("close".equals(page)) {
            for (int s : DrawerConfig.CLOSES)
                rows.add(new TwoLineAdapter.Row(closeLabel(s), s == c.close ? getString(R.string.selected) : "",
                        String.valueOf(s), false));
            lv.setAdapter(new TwoLineAdapter(this, rows));
            return;
        }
        if ("shortcuts".equals(page)) {
            if (pkgs == null) return;
            // ticked first, in drawer order (the arrows move them); an uninstalled package was unticked when the
            // list was read, while an Android app since uninstalled stays so it can be unticked
            int shown = 0, place = 0;
            for (String id : c.shortcuts) if (pkgs.containsKey(id)) shown++;
            for (String id : c.shortcuts) {
                TwoLineAdapter.Row p = pkgs.get(id);
                rows.add(p == null ? row(id, getString(R.string.drawer_gone), id, "")
                        : row(p.title, getString(R.string.drawer_place, ++place, shown), id, p.icon));
            }
            for (TwoLineAdapter.Row p : pkgs.values())
                if (!c.shortcuts.contains(p.key)) rows.add(row(p.title, p.summary, p.key, p.icon));
            checked.addAll(c.shortcuts);
        } else {
            rows.add(new TwoLineAdapter.Row(getString(R.string.drawer_shortcuts), names(c), "shortcuts", false));
            rows.add(new TwoLineAdapter.Row(getString(R.string.drawer_area), areaLabel(c.edge, c.area), "area", false));
            rows.add(new TwoLineAdapter.Row(getString(R.string.drawer_handle), getString(R.string.drawer_handle_sum), "handle", false));
            rows.add(new TwoLineAdapter.Row(getString(R.string.drawer_close), closeLabel(c.close), "close", false));
            if (c.handle) checked.add("handle");
        }
        if (checks == null) {
            checks = new CheckAdapter(this, rows, checked, page == null ? Arrays.asList("handle") : null);
            if (page == null) checks.menus = Arrays.asList("shortcuts", "area", "close");
            if ("shortcuts".equals(page)) {
                checks.oneLine = true;
                checks.onMove = new CheckAdapter.OnMove() {
                    public void move(String key, int by) {
                        DrawerConfig m = DrawerService.load(DrawerActivity.this);
                        if (!m.move(key, by)) return;
                        DrawerService.save(DrawerActivity.this, m);
                        bind();
                    }
                };
            }
            lv.setAdapter(checks);
        } else {
            checks.notifyDataSetChanged();
        }
    }

    private void onRow(String key) {
        DrawerConfig c = DrawerService.load(this);
        if ("shortcuts".equals(page)) {
            if (!c.shortcuts.remove(key) && !c.add(key)) {
                Ui.toast(this, getString(R.string.drawer_full, DrawerConfig.MAX));
                return;
            }
        } else if ("area".equals(page)) {
            String[] ea = key.split("/");
            c.edge = ea[0];
            c.area = ea[1];
        } else if ("close".equals(page)) {
            c.close = Integer.parseInt(key);
        } else if ("handle".equals(key)) {
            c.handle = !c.handle;
        } else {
            startActivity(new Intent(this, DrawerActivity.class).putExtra(PAGE, key));
            return;
        }
        DrawerService.save(this, c);
        if ("area".equals(page) || "close".equals(page)) Ui.close(this);
        else bind();
    }

    private String names(DrawerConfig c) {
        if (c.shortcuts.isEmpty()) return getString(R.string.drawer_none, DrawerConfig.MAX);
        StringBuilder sb = new StringBuilder();
        String[] m = DrawerService.manager(this);
        for (String id : c.shortcuts) {
            TwoLineAdapter.Row p = pkgs == null ? null : pkgs.get(id);
            sb.append(sb.length() > 0 ? ", " : "").append(p != null ? p.title : m[0].equals(id) ? m[1] : id);
        }
        return sb.toString();
    }

    private static TwoLineAdapter.Row row(String title, String summary, String key, String icon) {
        TwoLineAdapter.Row r = new TwoLineAdapter.Row(title, summary, key, false);
        r.icon = icon;
        return r;
    }

    private String areaLabel(String edge, String area) {
        return getString(EDGES[Math.max(0, Arrays.asList(DrawerConfig.EDGES).indexOf(edge))]) + ", "
                + getString(AREAS[Math.max(0, Arrays.asList(DrawerConfig.AREAS).indexOf(area))]);
    }

    private String closeLabel(int s) {
        return s == 0 ? getString(R.string.drawer_close_never) : getString(R.string.drawer_close_after, s);
    }
}
