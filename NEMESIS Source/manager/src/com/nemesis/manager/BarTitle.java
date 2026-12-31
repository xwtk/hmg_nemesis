package com.nemesis.manager;

import android.content.Context;
import android.text.Layout;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.widget.TextView;

/** A page's name in the title bar, on one line. A package's setting is named in full: on two smaller ones if need be. */
public class BarTitle extends TextView {
    private final float big, small;
    private boolean whole;

    public BarTitle(Context c, AttributeSet a) {
        super(c, a);
        big = getTextSize();
        small = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 19, getResources().getDisplayMetrics());
        setTypeface(Look.face(c, Look.LIGHT));
    }

    void whole(boolean on) {
        if (whole == on) return;
        whole = on;
        setSingleLine(!on);
        if (on) setMaxLines(2);
        else setTextSize(TypedValue.COMPLEX_UNIT_PX, big);
    }

    @Override
    protected void onMeasure(int w, int h) {
        if (whole && MeasureSpec.getMode(w) != MeasureSpec.UNSPECIFIED) {
            TextPaint p = new TextPaint(getPaint());
            p.setTextSize(big);
            float size = Layout.getDesiredWidth(getText(), p) <= MeasureSpec.getSize(w) ? big : small;
            if (size != getTextSize()) setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        }
        super.onMeasure(w, h);
    }
}
