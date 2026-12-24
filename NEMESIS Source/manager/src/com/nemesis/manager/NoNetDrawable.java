package com.nemesis.manager;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** No internet: dimmed signal bars with a small warning triangle at their lower right. */
final class NoNetDrawable extends Drawable {
    private final Paint bars = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint warn = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cut = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tri = new Path();
    private final RectF r = new RectF();
    private final int size;

    /** size in px. cutColor: the button behind, drawn round the triangle so it stands clear of the bars. */
    NoNetDrawable(int size, int barColor, int warnColor, int cutColor) {
        this.size = size;
        bars.setColor(barColor);
        warn.setColor(warnColor);
        warn.setStyle(Paint.Style.FILL_AND_STROKE);
        warn.setStrokeJoin(Paint.Join.ROUND);
        cut.setColor(cutColor);
        cut.setStyle(Paint.Style.FILL_AND_STROKE);
        cut.setStrokeJoin(Paint.Join.ROUND);
        mark.setColor(cutColor);
        mark.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    public int getIntrinsicWidth() {
        return size;
    }

    @Override
    public int getIntrinsicHeight() {
        return size;
    }

    @Override
    public void draw(Canvas c) {
        Rect b = getBounds();
        float s = Math.min(b.width(), b.height());
        float left = b.exactCenterX() - s / 2f, top = b.exactCenterY() - s / 2f, bottom = top + s * 0.92f;
        // Four bars rising left to right.
        float w = s * 0.14f, gap = s * 0.07f, rad = s * 0.03f;
        for (int i = 0; i < 4; i++) {
            float x = left + s * 0.04f + i * (w + gap);
            r.set(x, bottom - s * (0.28f + i * 0.2f), x + w, bottom);
            c.drawRoundRect(r, rad, rad, bars);
        }
        // The triangle, its corners rounded by a round-joined stroke, over a cut-out ring.
        float t = s * 0.5f, cx = left + s - t / 2f, ty = bottom - t * 0.87f, j = s * 0.035f;
        tri.reset();
        tri.moveTo(cx, ty + j);
        tri.lineTo(cx + t / 2f - j, bottom - j * 0.6f);
        tri.lineTo(cx - t / 2f + j, bottom - j * 0.6f);
        tri.close();
        cut.setStrokeWidth(j * 2 + s * 0.12f);
        c.drawPath(tri, cut);
        warn.setStrokeWidth(j * 2);
        c.drawPath(tri, warn);
        mark.setStrokeWidth(t * 0.11f);
        float y0 = ty + t * 0.33f, y1 = ty + t * 0.55f;
        c.drawLine(cx, y0, cx, y1, mark);
        c.drawPoint(cx, ty + t * 0.7f, mark);
    }

    @Override
    public void setAlpha(int a) {
        bars.setAlpha(a);
        warn.setAlpha(a);
        cut.setAlpha(a);
        mark.setAlpha(a);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
        bars.setColorFilter(cf);
        warn.setColorFilter(cf);
        cut.setColorFilter(cf);
        mark.setColorFilter(cf);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
