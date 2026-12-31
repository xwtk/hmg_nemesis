package com.nemesis.manager;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

/** Its children side by side, the next line taking those that do not fit. android:tag is the gap between them in dp, 6
 *  without one. */
public class Pills extends ViewGroup {
    private final int gap;

    public Pills(Context c, AttributeSet a) {
        super(c, a);
        gap = Ui.dp(c, getTag() == null ? 6 : Integer.parseInt(getTag().toString()));
    }

    @Override
    protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() != GONE) v.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST),
                    getChildMeasureSpec(h, 0, v.getLayoutParams().height));
        }
        setMeasuredDimension(width, lines(width, false));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        lines(r - l, true);
    }

    /** How high the lines are together; place: puts the children there too. */
    private int lines(int width, boolean place) {
        int y = 0, n = getChildCount();
        for (int i = 0; i < n; ) {
            int from = i, x = -gap, high = 0;
            for (; i < n; i++) {
                View v = getChildAt(i);
                if (v.getVisibility() == GONE) continue;
                if (x > 0 && x + gap + v.getMeasuredWidth() > width) break;
                x += gap + v.getMeasuredWidth();
                high = Math.max(high, v.getMeasuredHeight());
            }
            if (high == 0) break;
            if (y > 0) y += gap;
            if (place) {
                x = 0;
                for (int k = from; k < i; k++) {
                    View v = getChildAt(k);
                    if (v.getVisibility() == GONE) continue;
                    v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
                    x += gap + v.getMeasuredWidth();
                }
            }
            y += high;
        }
        return y;
    }
}
