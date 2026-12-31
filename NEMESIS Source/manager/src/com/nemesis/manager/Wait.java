package com.nemesis.manager;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.TextView;

/** Stands where there are no rows: a turning ring over "Loading…", or a line that says why there is nothing. */
public class Wait extends TextView {
    private static final long TURN_MS = 1000;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF ring = new RectF();
    private final int size, gap, top;
    private int track, light;
    private boolean loading, bare, disc;

    public Wait(Context c, AttributeSet a) {
        super(c, a);
        track = getResources().getColor(R.color.track);
        light = getResources().getColor(R.color.accent);
        size = Ui.dp(c, 36);
        gap = Ui.dp(c, 14);
        top = getPaddingTop();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Ui.dp(c, 4));
        p.setStrokeCap(Paint.Cap.ROUND);
        setGravity(Gravity.CENTER);
        setTypeface(Look.face(c, Look.REGULAR));
        say(null);
    }

    /** While it loads there is only the ring: where several stand side by side. disc: on a dark disc, over a picture. */
    void bare(boolean disc) {
        bare = true;
        this.disc = disc;
        if (disc) {
            track = getResources().getColor(R.color.shot_note);
            light = getResources().getColor(R.color.shot_ink);
        }
        loading = false;
        say(null);
    }

    /** null: still loading. */
    void say(CharSequence text) {
        // Asked for at every poll, also while the list has rows: a new text is a layout of the whole page.
        if (text == null ? loading : !loading && TextUtils.equals(text, getText())) return;
        loading = text == null;
        // Room for the ring over the line
        setPadding(getPaddingLeft(), top + (loading && !bare ? size + gap : 0), getPaddingRight(), getPaddingBottom());
        setText(!loading ? text : bare ? "" : getResources().getText(R.string.loading));
    }

    @Override
    protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        if (!loading) return;
        float pen = p.getStrokeWidth() / 2, x = (getWidth() - size) / 2f, y = bare ? (getHeight() - size) / 2f : getTotalPaddingTop() - gap - size;
        ring.set(x + pen, y + pen, x + size - pen, y + size - pen);
        p.setColor(track);
        if (disc) {
            p.setStyle(Paint.Style.FILL);
            cv.drawCircle(ring.centerX(), ring.centerY(), size * 0.8f, p);
            p.setStyle(Paint.Style.STROKE);
        } else {
            cv.drawOval(ring, p);
        }
        p.setColor(light);
        cv.drawArc(ring, SystemClock.uptimeMillis() % TURN_MS * 360f / TURN_MS, 90, false, p);
        postInvalidateOnAnimation((int) x - 1, (int) y - 1, (int) x + size + 2, (int) y + size + 2);
    }
}
