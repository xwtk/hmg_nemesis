package com.nemesis.manager;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ReplacementSpan;

/** A drawn right arrow, centred on the digits beside it (a font's "→" sits low or high). */
final class ArrowSpan extends ReplacementSpan {
    private final Rect digit = new Rect();
    private final Path head = new Path();

    /** "old → new": the arrow drawn, not typed. */
    static SpannableStringBuilder join(String from, String to) {
        SpannableStringBuilder b = new SpannableStringBuilder(from).append('￼');
        b.setSpan(new ArrowSpan(), from.length(), from.length() + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return b.append(to);
    }

    @Override
    public int getSize(Paint p, CharSequence text, int start, int end, Paint.FontMetricsInt fm) {
        if (fm != null) p.getFontMetricsInt(fm);
        return Math.round(p.getTextSize() * 1.6f);
    }

    @Override
    public void draw(Canvas c, CharSequence text, int start, int end, float x, int top, int y, int bottom, Paint p) {
        float em = p.getTextSize();
        p.getTextBounds("0", 0, 1, digit);
        float cy = y + (digit.top + digit.bottom) / 2f;
        float x0 = x + em * 0.42f, x1 = x + em * 1.18f, h = em * 0.29f;
        Paint.Style style = p.getStyle();
        float width = p.getStrokeWidth();
        Paint.Cap cap = p.getStrokeCap();
        Paint.Join join = p.getStrokeJoin();
        boolean aa = p.isAntiAlias();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f, em * 0.105f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setAntiAlias(true);
        head.reset();
        head.moveTo(x0, cy);
        head.lineTo(x1, cy);
        head.moveTo(x1 - h, cy - h);
        head.lineTo(x1, cy);
        head.lineTo(x1 - h, cy + h);
        c.drawPath(head, p);
        p.setStyle(style);
        p.setStrokeWidth(width);
        p.setStrokeCap(cap);
        p.setStrokeJoin(join);
        p.setAntiAlias(aa);
    }
}
