package com.nemesis.manager;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.widget.ScrollView;

/** The sections on the left. A finger that slides a little while it taps still taps: Android takes a slide of 8 dp for
 *  scrolling, a millimeter and a half on these screens. */
public class Rail extends ScrollView {
    private final int slop;
    private float y;

    public Rail(Context c, AttributeSet a) {
        super(c, a);
        slop = Ui.dp(c, 24);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) y = e.getY();
        if (e.getActionMasked() == MotionEvent.ACTION_MOVE && Math.abs(e.getY() - y) < slop) return false;
        return super.onInterceptTouchEvent(e);
    }
}
