package com.nemesis.manager;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

/** A bar: filled to its percent when known, gliding there, otherwise a light sweeping across it. */
public class SweepBar extends View {
    private static final long SWEEP_MS = 1400;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final int track, fill;
    private Glide glide = new Glide();

    /** A percent and the way there: as long as the one before it lasted, so a steady job moves steadily. */
    static final class Glide {
        private static final long MIN_MS = 300, MAX_MS = 3000;
        /** 0..100, or -1 for unknown. */
        private int pct = -1;
        private float from;
        private long start, ms;

        /** False when nothing changed. The first percent and a lower one show at once. */
        boolean set(int v) {
            if (v == pct) return false;
            long now = SystemClock.uptimeMillis();
            boolean on = pct >= 0 && v > pct;
            from = on ? at(now) : v;
            ms = on ? Math.max(MIN_MS, Math.min(MAX_MS, now - start)) : 0;
            start = now;
            pct = v;
            return true;
        }

        private float at(long now) {
            return now - start >= ms ? pct : from + (pct - from) * (now - start) / ms;
        }
    }

    public SweepBar(Context c, AttributeSet a) {
        super(c, a);
        track = getResources().getColor(R.color.track);
        fill = getResources().getColor(R.color.accent);
    }

    void setPct(int v) {
        if (glide.set(v)) invalidate();
    }

    /** g: of what the bar is about, as a list hands its views from one row to another. */
    void show(Glide g) {
        glide = g;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        bar(cv, 0, w, h, track);
        if (glide.pct >= 0) {
            float at = glide.at(SystemClock.uptimeMillis());
            if (at > 0) bar(cv, 0, w * Math.min(at, 100) / 100f, h, fill);
            // Drawn again when it has moved by a pixel: the unit is busy with the job.
            if (at < glide.pct) postInvalidateDelayed((long) (100 * glide.ms / (w * (glide.pct - glide.from))));
            return;
        }
        float band = w / 3f;
        float x = (SystemClock.uptimeMillis() % SWEEP_MS) / (float) SWEEP_MS * (w + band) - band;
        p.setShader(new LinearGradient(x, 0, x + band, 0,
                new int[] {fill & 0xFFFFFF, fill, fill & 0xFFFFFF}, null, Shader.TileMode.CLAMP));
        bar(cv, Math.max(0, x), Math.min(w, x + band), h, 0xFF000000);
        p.setShader(null);
        postInvalidateOnAnimation();
    }

    private void bar(Canvas cv, float from, float to, int h, int color) {
        p.setColor(color);
        r.set(from, 0, to, h);
        // As thin as it is round at first
        float round = Math.min(h, to - from) / 2;
        cv.drawRoundRect(r, round, round, p);
    }
}
