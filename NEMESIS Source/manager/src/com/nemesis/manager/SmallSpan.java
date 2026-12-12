package com.nemesis.manager;

import android.content.Context;
import android.graphics.Rect;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.MetricAffectingSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;

/** Small, quiet text after big text, level with the middle of the big letters instead of their foot. */
final class SmallSpan extends MetricAffectingSpan {
    private final float size;
    private final int color;
    private final Rect big = new Rect(), small = new Rect();

    private SmallSpan(Context c, int sp) {
        size = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, c.getResources().getDisplayMetrics());
        color = c.getResources().getColor(R.color.sub);
    }

    /** name in bold, then more in sp letters; more may be "". */
    static Spannable after(Context c, String name, String more, int sp) {
        SpannableString s = new SpannableString(more.length() == 0 ? name : name + "  " + more);
        s.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 0, name.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (more.length() > 0) s.setSpan(new SmallSpan(c, sp), name.length(), s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    @Override
    public void updateMeasureState(TextPaint p) {
        p.getTextBounds("0", 0, 1, big);
        p.setTextSize(size);
        p.getTextBounds("0", 0, 1, small);
        p.baselineShift += Math.round((big.top - small.top) / 2f);
    }

    @Override
    public void updateDrawState(TextPaint p) {
        updateMeasureState(p);
        p.setColor(color);
    }
}
