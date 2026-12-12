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

/** A round-ended bar: filled to pct when known, otherwise a light sweeping across it. */
public class SweepBar extends View {
    private static final long SWEEP_MS = 1400;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final int track, fill;
    /** 0..100, or -1 for unknown. */
    private int pct = -1;

    public SweepBar(Context c, AttributeSet a) {
        super(c, a);
        track = getResources().getColor(R.color.track);
        fill = getResources().getColor(R.color.accent);
    }

    void setPct(int v) {
        if (v == pct) return;
        pct = v;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        bar(cv, 0, w, h, track);
        if (pct >= 0) {
            if (pct > 0) bar(cv, 0, Math.max(h, w * Math.min(pct, 100) / 100f), h, fill);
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
        cv.drawRoundRect(r, h / 2f, h / 2f, p);
    }
}
