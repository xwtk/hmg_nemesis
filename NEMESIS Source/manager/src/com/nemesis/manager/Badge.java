package com.nemesis.manager;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.widget.TextView;

/** How many wait behind a name: a number in a coloured disc, wider for a longer number. */
public class Badge extends View {
    static final int UPDATE = R.color.badge_update, JOB = R.color.badge_job, STUCK = R.color.badge_stuck;
    private static final int SIZE = 26;
    private String text = "";
    private int color = UPDATE;
    /** The font the theme gives text, as the name beside it has: the car's own on the head unit. */
    private final Typeface face;

    public Badge(Context c, AttributeSet a) {
        super(c, a);
        face = new TextView(c).getTypeface();
    }

    void show(int n, int color) {
        setVisibility(n > 0 ? VISIBLE : GONE);
        if (text.equals(String.valueOf(n)) && this.color == color) return;
        text = String.valueOf(n);
        this.color = color;
        requestLayout();
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(Ui.dp(getContext(), width(text, SIZE)), Ui.dp(getContext(), SIZE));
    }

    @Override
    protected void onDraw(Canvas c) {
        draw(c, text, getWidth() / 2f, getHeight() / 2f, SIZE, getResources(), color, face);
    }

    /** In dp, for a disc size high. */
    static int width(String n, int size) {
        return size + (n.length() - 1) * size * 2 / 5;
    }

    /** Around cx, cy, in face made bold. The number is centred by its own outline: a font's line sits higher or lower than its digits. */
    static void draw(Canvas c, String n, float cx, float cy, int size, Resources res, int color, Typeface face) {
        float dp = res.getDisplayMetrics().density;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(Math.round(size * 0.62f * dp));
        p.setTypeface(Typeface.create(face, Typeface.BOLD));
        Rect b = new Rect();
        p.getTextBounds(n, 0, n.length(), b);
        // Text lands on whole pixels, so the disc goes to where the number is.
        int x = Math.round(cx - b.exactCenterX()), y = Math.round(cy - b.exactCenterY());
        cx = x + b.exactCenterX();
        cy = y + b.exactCenterY();
        float w = width(n, size) * dp / 2, h = size * dp / 2;
        p.setColor(res.getColor(color));
        c.drawRoundRect(new RectF(cx - w, cy - h, cx + w, cy + h), h, h, p);
        // White would be lost on the light one.
        p.setColor(res.getColor(color == STUCK ? R.color.badge_stuck_ink : R.color.badge_ink));
        c.drawText(n, x, y, p);
    }
}
