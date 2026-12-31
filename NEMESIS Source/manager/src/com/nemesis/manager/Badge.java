package com.nemesis.manager;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;

/** How many wait behind a name: a number on a ground of its colour, wider for a longer number. On 8-inch units it lies on
 *  the section's icon, and is full of the colour. */
public class Badge extends View {
    /** Updates, jobs under way, and what needs attention. */
    static final int UPDATE = R.color.accent, JOB = R.color.sub, STUCK = R.color.warn;
    private final boolean full;
    private String text = "";
    private int color = UPDATE;

    public Badge(Context c, AttributeSet a) {
        super(c, a);
        full = Ui.narrow(c);
    }

    void show(int n, int color) {
        setVisibility(n > 0 ? VISIBLE : GONE);
        if (text.equals(String.valueOf(n)) && this.color == color) return;
        text = String.valueOf(n);
        this.color = color;
        requestLayout();
        invalidate();
    }

    private int size() {
        return full ? 20 : 22;
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(Ui.dp(getContext(), width(text, size())), Ui.dp(getContext(), size()));
    }

    @Override
    protected void onDraw(Canvas c) {
        draw(c, text, getWidth() / 2f, getHeight() / 2f, size(), getContext(), color, full);
    }

    /** In dp, for one size high. */
    static int width(String n, int size) {
        return size + (n.length() - 1) * size * 2 / 5;
    }

    /** Around cx, cy. The number is centred by its own outline: a font's line sits higher or lower than its digits. */
    static void draw(Canvas c, String n, float cx, float cy, int size, Context of, int color, boolean full) {
        float dp = of.getResources().getDisplayMetrics().density;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(Math.round(size * 0.64f * dp));
        p.setTypeface(Look.face(of, Look.MEDIUM));
        Rect b = new Rect();
        p.getTextBounds(n, 0, n.length(), b);
        // Text lands on whole pixels, so the ground goes to where the number is.
        int x = Math.round(cx - b.exactCenterX()), y = Math.round(cy - b.exactCenterY());
        cx = x + b.exactCenterX();
        cy = y + b.exactCenterY();
        int ink = of.getResources().getColor(color), w = Math.round(width(n, size) * dp), h = Math.round(size * dp);
        Drawable back = full ? new Look.Bevel(of, Look.ROUND).paint(ink, ink, 0, 0) : Look.tag(of, color);
        int left = Math.round(cx - w / 2f), top = Math.round(cy - h / 2f);
        back.setBounds(left, top, left + w, top + h);
        back.draw(c);
        p.setColor(full ? of.getResources().getColor(R.color.bg) : ink);
        c.drawText(n, x, y, p);
    }
}
