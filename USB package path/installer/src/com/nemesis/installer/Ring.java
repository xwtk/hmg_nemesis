package com.nemesis.installer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

/** The NEMESIS Manager's turning ring: the track all round, an accent quarter going round it.
 *  Drawn once; the view itself turns, about 20 steps a second and only while it can be seen,
 *  which costs about what KitKat's own spinner does (a frame every vsync cost three times that). */
public class Ring extends View {
    private static final long TURN_MS = 1500;
    /** At least this long between steps: every third frame at 60 Hz. */
    private static final long STEP_MS = 40;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF ring = new RectF();
    private final int track, light;

    private final Runnable step = new Runnable() {
        public void run() {
            setRotation(SystemClock.uptimeMillis() % TURN_MS * 360f / TURN_MS);
            postOnAnimationDelayed(this, STEP_MS);
        }
    };

    public Ring(Context c, AttributeSet a) {
        super(c, a);
        track = getResources().getColor(R.color.track);
        light = getResources().getColor(R.color.accent);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(6 * getResources().getDisplayMetrics().density);
        p.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected void onDraw(Canvas cv) {
        float pen = p.getStrokeWidth() / 2;
        ring.set(pen, pen, getWidth() - pen, getHeight() - pen);
        p.setColor(track);
        cv.drawOval(ring, p);
        p.setColor(light);
        cv.drawArc(ring, -90, 90, false, p);
    }

    private void spin(boolean on) {
        removeCallbacks(step);
        if (on) postOnAnimation(step);
    }

    private boolean seen() {
        return isShown() && getWindowVisibility() == VISIBLE;
    }

    @Override
    protected void onVisibilityChanged(View v, int visibility) {
        super.onVisibilityChanged(v, visibility);
        spin(seen());
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        spin(seen());
    }

    @Override
    protected void onDetachedFromWindow() {
        spin(false);
        super.onDetachedFromWindow();
    }
}
