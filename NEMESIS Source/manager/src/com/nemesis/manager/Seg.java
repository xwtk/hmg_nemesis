package com.nemesis.manager;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A few names of which one is in use: that one lies on a plate. */
public class Seg extends LinearLayout {
    private final Look.Bevel plate;
    private int at;

    public Seg(Context c, AttributeSet a) {
        super(c, a);
        setBackgroundDrawable(new Look.Bevel(c, Look.ROUND)
                .dress(R.color.seg_top, R.color.seg_bottom, R.color.seg_edge_top, R.color.seg_edge_bottom));
        plate = new Look.Bevel(c, Look.ROUND)
                .dress(R.color.plate_top, R.color.plate_bottom, R.color.plate_edge_top, R.color.plate_edge_bottom);
    }

    void pick(int i) {
        at = i;
        for (int n = 0; n < getChildCount(); n++)
            ((TextView) getChildAt(n)).setTextColor(getResources().getColor(n == i ? R.color.ink : R.color.sub));
        invalidate();
    }

    @Override
    protected void dispatchDraw(Canvas c) {
        View v = getChildAt(at);
        plate.setBounds(v.getLeft(), v.getTop(), v.getRight(), v.getBottom());
        plate.draw(c);
        super.dispatchDraw(c);
    }
}
