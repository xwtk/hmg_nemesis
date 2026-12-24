package com.nemesis.manager;

import android.content.Context;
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

    /** "old → new": the arrow drawn, not typed, and the new one in the accent colour. */
    static SpannableStringBuilder join(Context c, String from, String to) {
        SpannableStringBuilder b = new SpannableStringBuilder(from).append('￼');
        b.setSpan(new ArrowSpan(), from.length(), from.length() + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return b.append(Ui.tint(c, to, to, R.color.accent));
    }

    @Override
    public int getSize(Paint p, CharSequence text, int start, int end, Paint.FontMetricsInt fm) {
        if (fm != null) p.getFontMetricsInt(fm);
        return Math.round(p.getTextSize() * 1.4f);
    }

    @Override
    public void draw(Canvas c, CharSequence text, int start, int end, float x, int top, int y, int bottom, Paint p) {
        float em = p.getTextSize();
        p.getTextBounds("0", 0, 1, digit);
        // On whole pixels, and as many of them above the line as below it: else one half of the head is
        // drawn softer than the other and looks squashed.
        int pen = Math.max(2, Math.round(em * 0.14f)), h = Math.round(em * 0.2f), x1 = Math.round(x + em * 0.98f);
        float cy = y + Math.round(digit.exactCenterY() - pen / 2f) + pen / 2f, x0 = x + em * 0.42f;
        Paint.Style style = p.getStyle();
        float width = p.getStrokeWidth();
        Paint.Cap cap = p.getStrokeCap();
        Paint.Join join = p.getStrokeJoin();
        boolean aa = p.isAntiAlias();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(pen);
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
