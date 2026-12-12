package com.nemesis.manager;

import android.os.Bundle;

import java.util.ArrayList;
import java.util.List;

/** Auto-launch: every launchable app, system apps and Manager included, with a checkbox. */
public class AppsActivity extends Page {
    private List<String[]> apps;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!open(SETTINGS, true, getString(R.string.auto_launch), 0, R.layout.list)) return;
        new Thread(new Runnable() {
            public void run() {
                final List<String[]> next = AppList.load(AppsActivity.this, true, false);
                ui(new Runnable() {
                    public void run() {
                        apps = next;
                        show();
                    }
                });
            }
        }).start();
    }

    private void show() {
        List<String> on = AutoLaunch.load(this);
        List<Row> out = new ArrayList<Row>();
        out.add(Row.note(getString(R.string.auto_launch_note)));
        for (final String[] a : apps) {
            out.add(new Row(Row.ROW, a[0], a[1], "").icon(Icons.APP + a[0]).box(on.contains(a[0])).tap(new Runnable() {
                public void run() {
                    AutoLaunch.toggle(AppsActivity.this, a[0]);
                    show();
                }
            }));
        }
        rows.show(out);
    }
}
