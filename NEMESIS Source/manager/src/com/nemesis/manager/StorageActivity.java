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
    private static final String OWN = "/data/nemesis/storage";

    /** What the page shows, all of one moment: a size from before and the free space from after do not add up. */
    private static final class State {
        /** By Space's numbers: {all, free} */
        final long[][] room = {room("/data"), room(OWN)};
        final boolean own = Queue.read(new File("/proc/mounts"), 65536).contains(" " + OWN + " ");
        /** null while it loads, or when nemesis said something else */
        Space space;
        String fault = "";
        /** By id, as Installed.parse has them */
        final Map<String, String[]> pkgs = new HashMap<String, String[]>();

        /** Free as an app sees it: without the part that is kept for root. */
        private static long[] room(String path) {
            try {
                StatFs s = new StatFs(path);
                return new long[] {s.getTotalBytes(), s.getAvailableBytes()};
            } catch (IllegalArgumentException e) {
                return new long[2]; // not there
            }
        }
    }

    /** The last one, so the page opens with it; only the room, for the cards, until the first report is in. */
    private static State now;
    /** A report is being made, and was asked for again meanwhile. */
    private static boolean busy, again;
    private int picked = Space.OWN;
    /** What was installed when the last report was asked for. */
    private PkgList have;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (saved != null) picked = saved.getInt("picked");
        if (!open(STORAGE, false, getString(R.string.storage), R.layout.storage_tools, R.layout.list)) return;
        findViewById(R.id.btn_clear).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(StorageActivity.this, DialogActivity.class)
                        .putExtra("nemesis_mode", "confirm_clear_cache").putExtra("nemesis_message",
                                getString(R.string.confirm_clear_cache).replace("%s", Jobs.mb(now.space.cache[Space.DATA]))));
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("picked", picked);
    }

    @Override
    boolean ready() {
        return now != null;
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
    void poll() {
        super.poll();
        // Something was installed or uninstalled, and is over
        if (Installed.now() != have) reload();
        button();
    }

    /** Not while something is installed: its download can be in the cache. */
    private void button() {
        ((Btn) findViewById(R.id.btn_clear)).usable(now.space != null && now.space.cache[Space.DATA] > 0
                && Jobs.ids(this, false).isEmpty());
    }

    /** One at a time, and once more after it when asked meanwhile. What stands stays until then, and the answer is
     *  kept also when the page is gone by the time it comes. */
    private void reload() {
        have = Installed.now();
        again = busy;
        if (busy) return;
        busy = true;
        background(new Runnable() {
            public void run() {
                State s = null;
                try {
                    String said = Cli.run("storage");
                    List<String[]> have = Installed.parse(Cli.run("pkg-list"));
                    s = new State();
                    s.space = Space.parse(said);
                    if (s.space == null) s.fault = (getString(R.string.result_fail) + " " + Queue.lastLine(said)).trim();
                    for (String[] p : have) s.pkgs.put(p[0], p);
                } finally {
                    done(s);
                }
            }
        });
    }

    private void done(final State s) {
        runOnUiThread(new Runnable() {
            public void run() {
                busy = false;
                if (s != null) now = s;
                if (!(top instanceof StorageActivity)) return; // it asks when it is back
                StorageActivity page = (StorageActivity) top;
                page.show();
                if (again) page.reload();
            }
        });
    }

    private void show() {
        if (now == null) now = new State();
        int at = now.own ? picked : Space.DATA;
        List<Row> out = new ArrayList<Row>();
        Row both = new Row(Row.SPACE, "", "", "");
        Row data = card(Space.DATA, R.string.storage_android, "/data", at);
        both.cards = now.own ? new Row[] {card(Space.OWN, R.string.app_name, "/oem_data", at), data} : new Row[] {data};
        out.add(both);
        if (!now.own) out.add(Row.note(getString(R.string.storage_off)));
        if (now.space != null) parts(out, at);
        else out.add(now.fault.length() == 0 ? Row.load() : Row.note(now.fault));
        rows.show(out);
        button();
    }

    private Row card(final int at, int name, String path, int shown) {
        long[] room = now.room[at];
        Row r = new Row(Row.SPACE, path, getString(name),
                getString(R.string.storage_used, Jobs.mb(room[0] - room[1]), Jobs.mb(room[1]))).value(path, 0);
        r.pct = room[0] == 0 ? 0 : (int) Math.round(100.0 * (room[0] - room[1]) / room[0]);
        r.radio = at == shown;
        return r.tap(new Runnable() {
            public void run() {
                picked = at;
                show();
            }
        });
    }

    private void parts(List<Row> out, int at) {
        Space space = now.space;
        long[] room = now.room[at];
        List<String> ids = space.largest(at);
        if (!ids.isEmpty()) out.add(Row.head(getString(R.string.storage_packages)));
        for (final String id : ids) {
            String[] p = now.pkgs.get(id);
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
