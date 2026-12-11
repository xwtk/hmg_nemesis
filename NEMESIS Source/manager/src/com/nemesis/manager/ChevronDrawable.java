package com.nemesis.manager;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/** A stroked chevron: pointing down (closed: opens) or up (open: folds away). */
final class ChevronDrawable extends Drawable {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private boolean open;

    ChevronDrawable(int color) {
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    void setOpen(boolean open) {
        if (this.open == open) return;
        this.open = open;
        invalidateSelf();
    }

    @Override
    public void draw(Canvas c) {
        Rect b = getBounds();
        float s = Math.min(b.width(), b.height()), cx = b.exactCenterX(), cy = b.exactCenterY();
        float h = s * 0.22f;
        p.setStrokeWidth(Math.max(1.5f, s * 0.1f));
        path.reset();
        if (open) {
            path.moveTo(cx - h * 1.6f, cy + h * 0.8f);
            path.lineTo(cx, cy - h * 0.8f);
            path.lineTo(cx + h * 1.6f, cy + h * 0.8f);
        } else {
            path.moveTo(cx - h * 1.6f, cy - h * 0.8f);
            path.lineTo(cx, cy + h * 0.8f);
            path.lineTo(cx + h * 1.6f, cy - h * 0.8f);
        }
        c.drawPath(path, p);
    }

    @Override
    public void setAlpha(int a) {
        p.setAlpha(a);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
        p.setColorFilter(cf);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
