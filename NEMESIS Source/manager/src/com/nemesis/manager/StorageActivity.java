package com.nemesis.manager;

import android.content.Intent;
import android.os.Bundle;
import android.os.StatFs;
import android.view.View;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** How full NEMESIS's storage and Android's are, and what takes the room on the one that is picked. */
public class StorageActivity extends Page {
    /** By Space's numbers. */
    private static final String[] AT = {"/data", "/data/nemesis/storage"};
    /** What was found last, so the page opens with it, and the packages by id (Installed.parse). */
    private static Space space;
    private static Map<String, String[]> pkgs = new HashMap<String, String[]>();
    /** What nemesis said instead, or null. */
    private String fault;
    private int picked = Space.OWN;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (saved != null) picked = saved.getInt("picked");
        if (!open(STORAGE, false, getString(R.string.storage), R.layout.storage_tools, R.layout.list)) return;
        findViewById(R.id.btn_clear).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(StorageActivity.this, DialogActivity.class)
                        .putExtra("nemesis_mode", "confirm_clear_cache").putExtra("nemesis_message",
                                getString(R.string.confirm_clear_cache).replace("%s", Jobs.mb(space.cache[Space.DATA]))));
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("picked", picked);
    }

    /** Also after the question, and back from a package's page. */
    @Override
    protected void onResume() {
        super.onResume();
        if (rows == null) return;
        show();
        reload();
    }

    @Override
    void jobEnded() {
        super.jobEnded();
        reload();
    }

    /** Not while something is installed: its download can be in the cache. */
    @Override
    void poll() {
        super.poll();
        ((Btn) findViewById(R.id.btn_clear)).usable(space != null && space.cache[Space.DATA] > 0 && Jobs.count(this)[0] == 0);
    }

    private void reload() {
        final int g = ++gen;
        background(new Runnable() {
            public void run() {
                final String out = Cli.run("storage");
                final Space found = Space.parse(out);
                final Map<String, String[]> by = new HashMap<String, String[]>();
                for (String[] p : Installed.parse(Cli.run("pkg-list"))) by.put(p[0], p);
                post(g, new Runnable() {
                    public void run() {
                        fault = found == null ? (getString(R.string.result_fail) + " " + Queue.lastLine(out)).trim() : null;
                        space = found;
                        pkgs = by;
                        show();
                    }
                });
            }
        });
    }

    private void show() {
        boolean own = Queue.read(new File("/proc/mounts"), 65536).contains(" " + AT[Space.OWN] + " ");
        int at = own ? picked : Space.DATA;
        List<Row> out = new ArrayList<Row>();
        Row both = new Row(Row.SPACE, "", "", "");
        Row data = card(Space.DATA, R.string.storage_android, "/data", at);
        both.cards = own ? new Row[] {card(Space.OWN, R.string.app_name, "/oem_data", at), data} : new Row[] {data};
        out.add(both);
        if (!own) out.add(Row.note(getString(R.string.storage_off)));
        if (space == null) out.add(fault == null ? Row.load() : Row.note(fault));
        else parts(out, at);
        rows.show(out);
    }

    private Row card(final int at, int name, String path, int now) {
        long[] room = room(at);
        Row r = new Row(Row.SPACE, path, getString(name),
                getString(R.string.storage_used, Jobs.mb(room[0] - room[1]), Jobs.mb(room[1]))).value(path, 0);
        r.pct = room[0] == 0 ? 0 : (int) Math.round(100.0 * (room[0] - room[1]) / room[0]);
        r.radio = at == now;
        return r.tap(new Runnable() {
            public void run() {
                picked = at;
                show();
            }
        });
    }

    /** {all, free}, free as an app sees it: without the part that is kept for root. */
    private static long[] room(int at) {
        try {
            StatFs s = new StatFs(AT[at]);
            return new long[] {s.getTotalBytes(), s.getAvailableBytes()};
        } catch (IllegalArgumentException e) {
            return new long[2]; // not there
        }
    }

    private void parts(List<Row> out, int at) {
        long[] room = room(at);
        List<String> ids = space.largest(at);
        if (!ids.isEmpty()) out.add(Row.head(getString(R.string.storage_packages)));
        for (final String id : ids) {
            String[] p = pkgs.get(id);
            out.add(part(id, p == null ? id : p[1], "", space.packages.get(id)[at], room[0]).icon(p == null ? "" : p[3])
                    .more(new Runnable() {
                public void run() {
                    Jobs.openPackage(StorageActivity.this, id);
                }
            }));
        }
        out.add(Row.head(getString(R.string.storage_other)));
        out.add(part("", getString(R.string.app_name), getString(R.string.storage_nemesis_sum), space.nemesis[at], room[0]));
        if (at == Space.DATA) out.add(part("", getString(R.string.storage_cache), getString(R.string.storage_cache_sum),
                space.cache[at], room[0]));
        out.add(part("", getString(at == Space.DATA ? R.string.storage_rest_android : R.string.storage_rest), "",
                space.rest(at, room[0] - room[1]), room[0]));
    }

    /** "212.4 MB, 7%" */
    private static Row part(String key, String name, String summary, long bytes, long all) {
        return new Row(Row.ROW, key, name, summary).value(Jobs.mb(bytes) + ", " + Space.percent(bytes, all), 0);
    }
}
