package com.nemesis.manager;

import android.content.Intent;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.SpannableString;
import android.text.TextPaint;
import android.text.style.MetricAffectingSpan;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;

/** About: where to donate to NEMESIS, as codes for a phone (there is no browser in the car), and the version with its
 *  update check. */
public class AboutActivity extends Page {
    /** The large version number; null when the page could not be shown. */
    private TextView version;
    /** The update the daily check (or Check for updates) downloaded and was not installed yet, and its version. */
    private File ready;
    private String readyVersion;

    /** How long the version is held down for the easter egg. */
    private static final int HOLD_MS = 5000;
    private Bounce bounce;
    private final TapUnlock taps = new TapUnlock();
    private boolean pressed;
    private Toast tapToast;
    private final Runnable held = new Runnable() {
        public void run() {
            taps.reset();
            pressed = false;
            hideTapToast();
            bounce = Bounce.over(AboutActivity.this);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!open(ABOUT, false, getString(R.string.about), 0, R.layout.about_body)) return;
        version = (TextView) findViewById(R.id.about_version);
        version.setText(steps(UpdateRule.shown(Ui.versionName(this))));
        place();
        if (Ui.narrow(this)) {
            // They do not fit on one line under the codes.
            findViewById(R.id.github_url).setVisibility(View.GONE);
            findViewById(R.id.portal_url).setVisibility(View.GONE);
        }
        show();
    }

    /** Each part of v is smaller than the one before it: 1. 18. 1 */
    private CharSequence steps(String v) {
        SpannableString s = new SpannableString(v);
        int foot = foot(version.getPaint(), "1");
        float size = 1;
        for (int i = 0; i < v.length(); i++) {
            boolean dot = v.charAt(i) == '.';
            s.setSpan(new Step(size, dot ? "." : "1", foot), i, i + 1, 0);
            if (dot) size *= 0.75f;
        }
        return s;
    }

    /** How far below the text's line c ends, in px. */
    private static int foot(Paint p, String c) {
        Rect r = new Rect();
        p.getTextBounds(c, 0, 1, r);
        return r.bottom;
    }

    /** A digit or dot of the version at its size, standing on the same foot as the first digit: the clock's font has
     *  its dot lower than its digits, and both below the line that text of different sizes shares. */
    private static final class Step extends MetricAffectingSpan {
        private final float size;
        private final String like;
        private final int foot;

        Step(float size, String like, int foot) {
            this.size = size;
            this.like = like;
            this.foot = foot;
        }

        @Override
        public void updateMeasureState(TextPaint p) {
            p.setTextSize(p.getTextSize() * size);
        }

        @Override
        public void updateDrawState(TextPaint p) {
            updateMeasureState(p);
            p.baselineShift += foot - foot(p, like);
        }
    }

    /** The version is in the font of the unit's clock, which differs by make, as does the room around its digits. By
     *  the digits themselves: the waves start at half their height, and NEMESIS is as far under them everywhere. */
    private void place() {
        Rect digit = new Rect();
        version.getPaint().getTextBounds("0", 0, 1, digit);
        Paint.FontMetricsInt line = version.getPaint().getFontMetricsInt();
        // On this block and not on the waves: LinearLayout ignores a negative margin on a weighted view.
        ((ViewGroup.MarginLayoutParams) findViewById(R.id.about_block).getLayoutParams()).topMargin =
                line.ascent - digit.centerY() - Ui.dp(this, Waves.BELOW);
        ((ViewGroup.MarginLayoutParams) findViewById(R.id.about_name).getLayoutParams()).topMargin =
                getResources().getDimensionPixelSize(R.dimen.about_gap) - (line.descent - digit.bottom);
    }

    /** Again each time: an update popup may have been answered "not now" meanwhile. */
    @Override
    protected void onResume() {
        super.onResume();
        if (version == null) return;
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
        taps.reset();
        pressed = false;
        hideTapToast();
        if (bounce != null) bounce.close();
    }

    @Override
    public void onBackPressed() {
        if (bounce == null || !bounce.close()) super.onBackPressed();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        int what = e.getActionMasked();
        boolean on = onVersion(e);
        if (what == MotionEvent.ACTION_DOWN) {
            handler.removeCallbacks(held);
            pressed = on;
            if (on) handler.postDelayed(held, HOLD_MS);
        } else if (what == MotionEvent.ACTION_MOVE) {
            if (!on) {
                pressed = false;
                handler.removeCallbacks(held);
            }
        } else {
            handler.removeCallbacks(held);
        }
        boolean handled = super.dispatchTouchEvent(e);
        if (what == MotionEvent.ACTION_UP && pressed && on) tap();
        if (what == MotionEvent.ACTION_UP || what == MotionEvent.ACTION_CANCEL) pressed = false;
        return handled;
    }

    /** A tap on the version: the countdown from tap 4, and Developer on tap 10. */
    private void tap() {
        int count = taps.tap(SystemClock.uptimeMillis());
        if (count == 0) {
            hideTapToast();
            startActivity(new Intent(this, DeveloperActivity.class));
            return;
        }
        if (!taps.countdown(count)) return;
        int left = taps.remaining(count);
        showTapToast(getResources().getQuantityString(R.plurals.dev_taps, left, left));
    }

    private void showTapToast(CharSequence text) {
        View v = LayoutInflater.from(this).inflate(R.layout.toast_dev, null);
        ((TextView) v.findViewById(R.id.toast_text)).setText(text);
        hideTapToast();
        tapToast = new Toast(this);
        tapToast.setView(v);
        tapToast.setDuration(Toast.LENGTH_SHORT);
        tapToast.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0, Ui.dp(this, 34));
        tapToast.show();
    }

    private void hideTapToast() {
        if (tapToast == null) return;
        tapToast.cancel();
        tapToast = null;
    }

    private boolean onVersion(MotionEvent e) {
        if (version == null || bounce != null && bounce.getParent() != null) return false;
        Rect r = new Rect();
        return version.getGlobalVisibleRect(r) && r.contains((int) e.getX(), (int) e.getY());
    }

    /** Check for Updates; with an update downloaded, "1.18.0 is ready to install" and Update. */
    private void show() {
        final File f = ready;
        final String v = readyVersion;
        TextView note = (TextView) findViewById(R.id.about_ready);
        note.setVisibility(f == null ? View.GONE : View.VISIBLE);
        if (f != null) note.setText(getString(R.string.update_ready_sum).replace("%s", UpdateRule.shown(v)));
        Btn b = (Btn) findViewById(R.id.btn_update);
        b.setText(f == null ? R.string.check_updates : R.string.update);
        b.look(f == null ? Btn.PLAIN : Btn.MAIN).setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) {
                if (f == null) {
                    ask("update_check");
                    return;
                }
                // The question the daily check asks
                startActivity(new Intent(AboutActivity.this, DialogActivity.class)
                        .putExtra("nemesis_mode", "confirm_online_update")
                        .putExtra("nemesis_path", f.getPath()).putExtra("nemesis_name", v));
            }
        });
    }
}
