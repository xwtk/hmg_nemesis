package com.nemesis.manager;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** About: the version and its update check, how to support the people who make NEMESIS, and where to read more. */
public class AboutActivity extends Page {
    /** Shown to read, not tapped: there is no browser in the car. */
    static final String WEBSITE = "xwtk.cloud/services/nemesis", SOURCE = "github.com/xwtk/hmg_nemesis";

    /** The update the daily check (or Check for updates) downloaded and was not installed yet, and its version. */
    private File ready;
    private String readyVersion;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (open(ABOUT, false, getString(R.string.about), 0, R.layout.list)) show();
    }

    /** Again each time: an update popup may have been answered "not now" meanwhile. */
    @Override
    protected void onResume() {
        super.onResume();
        if (rows == null) return;
        final int g = gen;
        background(new Runnable() {
            public void run() {
                File zip = UpdateService.ready(AboutActivity.this);
                final String v = zip == null ? null : UpdateService.zipVersion(zip);
                final File f = v == null ? null : zip;
                post(g, new Runnable() {
                    public void run() {
                        if (f == null ? ready == null : f.equals(ready) && v.equals(readyVersion)) return;
                        ready = f;
                        readyVersion = v;
                        show();
                    }
                });
            }
        });
    }

    private void show() {
        List<Row> out = new ArrayList<Row>();
        out.add(version());
        out.add(Row.tall(getString(R.string.support), getString(R.string.support_sum)).more(new Runnable() {
            public void run() {
                startActivity(new Intent(AboutActivity.this, SupportActivity.class));
            }
        }));
        out.add(Row.head(getString(R.string.links)));
        out.add(Row.tall(getString(R.string.website), WEBSITE));
        out.add(Row.tall(getString(R.string.github), SOURCE));
        rows.show(out);
    }

    /** "Version 1.17.4" and Check for updates; with an update downloaded, "1.17.4 -> 1.18.0, ready to install" and Update. */
    private Row version() {
        String have = Ui.versionName(this);
        if (ready == null) return Row.tall(getString(R.string.manager_name), getString(R.string.version_line).replace("%s", have))
                .act(getString(R.string.check_updates), Btn.PLAIN, new Runnable() {
            public void run() {
                ask("update_check");
            }
        });
        SpannableStringBuilder s = ArrowSpan.join(have, readyVersion);
        s.setSpan(new ForegroundColorSpan(getResources().getColor(R.color.accent)), have.length() + 1, s.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.append(", ").append(getString(R.string.update_ready_sum));
        final File f = ready;
        final String v = readyVersion;
        return Row.tall(getString(R.string.manager_name), s).act(getString(R.string.update), Btn.MAIN, new Runnable() {
            public void run() {
                // The question the daily check asks
                startActivity(new Intent(AboutActivity.this, DialogActivity.class)
                        .putExtra("nemesis_mode", "confirm_online_update")
                        .putExtra("nemesis_path", f.getPath()).putExtra("nemesis_name", v));
            }
        });
    }
}
