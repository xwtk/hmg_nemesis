package com.nemesis.manager;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ReplacementSpan;

/** A round patch of a colour, in a row's text on the right. */
final class Swatch extends ReplacementSpan {
    private static final int SIZE = 30;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;

    private Swatch(Context c, int color) {
        dp = c.getResources().getDisplayMetrics().density;
        fill.setColor(color);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(1.5f * dp);
        edge.setColor(c.getResources().getColor(R.color.mark));
    }

    /** color: "#rrggbb". */
    static CharSequence text(Context c, String color) {
        SpannableString s = new SpannableString(color);
        s.setSpan(new Swatch(c, Color.parseColor(color)), 0, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    @Override
    public int getSize(Paint p, CharSequence t, int start, int end, Paint.FontMetricsInt fm) {
        if (fm != null) {
            fm.ascent = fm.top = Math.round(-SIZE * dp);
            fm.descent = fm.bottom = 0;
        }
        return Math.round(SIZE * dp);
    }

    @Override
    public void draw(Canvas c, CharSequence t, int start, int end, float x, int top, int y, int bottom, Paint p) {
        float r = SIZE * dp / 2;
        c.drawCircle(x + r, y - r, r - dp, fill);
        c.drawCircle(x + r, y - r, r - dp, edge);
    }
}
