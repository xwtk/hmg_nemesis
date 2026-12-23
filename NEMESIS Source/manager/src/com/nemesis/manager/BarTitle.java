package com.nemesis.manager;

import android.content.Context;
import android.text.Layout;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.widget.TextView;

/** A page's name in the title bar: on one line, or on two smaller ones when it is too long for that. */
public class BarTitle extends TextView {
    private static final int BIG = 26, SMALL = 19;

    public BarTitle(Context c, AttributeSet a) {
        super(c, a);
    }

    @Override
    protected void onMeasure(int w, int h) {
        if (MeasureSpec.getMode(w) != MeasureSpec.UNSPECIFIED) {
            TextPaint p = new TextPaint(getPaint());
            p.setTextSize(sp(BIG));
            float size = sp(Layout.getDesiredWidth(getText(), p) <= MeasureSpec.getSize(w) ? BIG : SMALL);
            if (size != getTextSize()) setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        }
        super.onMeasure(w, h);
    }

    private float sp(int v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }
}
