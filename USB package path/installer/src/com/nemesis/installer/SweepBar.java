package com.nemesis.installer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

/** A round-ended bar with a light sweeping across it, as in the NEMESIS Manager's popups. */
public class SweepBar extends View {
    private static final long SWEEP_MS = 1400;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final int track, light;

    public SweepBar(Context c, AttributeSet a) {
        super(c, a);
        track = getResources().getColor(R.color.track);
        light = getResources().getColor(R.color.accent);
    }

    @Override
    protected void onDraw(Canvas cv) {
        float w = getWidth(), band = w / 3;
        bar(cv, 0, w, track);
        float x = (SystemClock.uptimeMillis() % SWEEP_MS) / (float) SWEEP_MS * (w + band) - band;
        p.setShader(new LinearGradient(x, 0, x + band, 0,
                new int[] {light & 0xFFFFFF, light, light & 0xFFFFFF}, null, Shader.TileMode.CLAMP));
        bar(cv, Math.max(0, x), Math.min(w, x + band), 0xFF000000);
        p.setShader(null);
        postInvalidateOnAnimation();
    }

    private void bar(Canvas cv, float from, float to, int color) {
        p.setColor(color);
        r.set(from, 0, to, getHeight());
        cv.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
    }
}
