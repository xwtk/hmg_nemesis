package com.nemesis.manager;

import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.MotionEvent;
import android.view.View;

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

    /** How long the version is held down for the easter egg. */
    private static final int HOLD_MS = 5000;
    private Bounce bounce;
    private final Runnable held = new Runnable() {
        public void run() {
            bounce = Bounce.over(AboutActivity.this);
        }
    };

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

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(held);
        if (bounce != null) bounce.close();
    }

    @Override
    public void onBackPressed() {
        if (bounce == null || !bounce.close()) super.onBackPressed();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        int what = e.getActionMasked();
        if (what == MotionEvent.ACTION_DOWN && onVersion(e)) handler.postDelayed(held, HOLD_MS);
        else if (what != MotionEvent.ACTION_MOVE || !onVersion(e)) handler.removeCallbacks(held);
        return super.dispatchTouchEvent(e);
    }

    /** On the first row's text, not on its button. */
    private boolean onVersion(MotionEvent e) {
        if (bounce != null && bounce.getParent() != null) return false;
        if (list == null || list.getChildCount() == 0 || list.getFirstVisiblePosition() != 0) return false;
        Rect r = new Rect();
        View text = (View) list.getChildAt(0).findViewById(R.id.row_title).getParent();
        return text.getGlobalVisibleRect(r) && r.contains((int) e.getX(), (int) e.getY());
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
