package com.nemesis.manager;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Set;

/** Show in launcher ›: which packages get a launcher stub. Applied on leaving. */
public class LauncherItemsActivity extends Activity {
    private ArrayList<TwoLineAdapter.Row> rows = new ArrayList<TwoLineAdapter.Row>();
    private final ArrayList<String> checked = new ArrayList<String>();
    private CheckAdapter checks;
    private boolean dirty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Ui.setLayout(this, R.layout.activity_list)) {
            Ui.fallbackShell(this, true, false, false);
        }
        Ui.bindTitle(this, R.string.show_in_launcher);
        View bar = findViewById(R.id.btn_bar);
        if (bar != null) bar.setVisibility(View.GONE);
        TextView empty = (TextView) findViewById(R.id.empty);
        if (empty != null) empty.setText(R.string.loading);
        final ListView lv = (ListView) findViewById(R.id.list);
        if (lv == null) return;
        lv.setEmptyView(empty);
        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                if (pos >= 0 && pos < rows.size()) onRow(rows.get(pos).key);
            }
        });
        new Thread(new Runnable() {
            public void run() {
                Set<String> hidden = Stubs.hidden(LauncherItemsActivity.this);
                final ArrayList<TwoLineAdapter.Row> next = new ArrayList<TwoLineAdapter.Row>();
                final ArrayList<String> on = new ArrayList<String>();
                for (String[] p : Stubs.packages(null)) {
                    next.add(new TwoLineAdapter.Row(p[1], p[3], p[0], false));
                    if (!hidden.contains(p[0])) on.add(p[0]);
                }
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isFinishing()) return;
                        rows = next;
                        checked.clear();
                        checked.addAll(on);
                        checks = new CheckAdapter(LauncherItemsActivity.this, rows, checked, null);
                        lv.setAdapter(checks);
                        TextView e = (TextView) findViewById(R.id.empty);
                        if (e != null) e.setText(R.string.launcher_no_packages);
                    }
                });
            }
        }).start();
    }

    private void onRow(String id) {
        boolean hide = checked.remove(id);
        if (!hide) checked.add(id);
        Stubs.setHidden(this, id, hide);
        if (checks != null) checks.notifyDataSetChanged();
        dirty = true;
    }

    /** Once on leaving: installs and uninstalls the changed stubs. */
    @Override
    protected void onPause() {
        super.onPause();
        if (!dirty) return;
        dirty = false;
        final android.content.Context app = getApplicationContext();
        new Thread(new Runnable() {
            public void run() {
                Stubs.sync(app, null);
            }
        }).start();
    }
}
