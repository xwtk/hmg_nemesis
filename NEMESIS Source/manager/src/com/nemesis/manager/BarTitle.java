package com.nemesis.manager;

import android.content.Context;
import android.text.Layout;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.widget.TextView;

/** A page's name in the title bar, on one line. A package's setting is named in full: on two smaller ones if need be. */
public class BarTitle extends TextView {
    private static final int BIG = 26, SMALL = 19;

    private boolean whole;

    public BarTitle(Context c, AttributeSet a) {
        super(c, a);
    }

    void whole(boolean on) {
        if (whole == on) return;
        whole = on;
        setSingleLine(!on);
        if (on) setMaxLines(2);
        else setTextSize(BIG);
    }

    @Override
    protected void onMeasure(int w, int h) {
        if (whole && MeasureSpec.getMode(w) != MeasureSpec.UNSPECIFIED) {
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
