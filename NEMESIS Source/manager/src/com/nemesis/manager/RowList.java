package com.nemesis.manager;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.widget.ListView;

/** The list Rows fills. KitKat cancels a press when its list is drawn again, and here progress does that twice a
 *  second: what comes while a finger is down waits until the tap has counted. */
public class RowList extends ListView {
    /** The list itself counts a tap on a row a moment after the finger is up. */
    private static final int TAP_MS = 120;
    private Rows rows;
    private final Runnable release = new Runnable() {
        public void run() {
            rows.hold(false);
        }
    };

    public RowList(Context c, AttributeSet a) {
        super(c, a);
    }

    void fill(Rows r) {
        rows = r;
        r.list = this;
        setAdapter(r);
        setOnItemClickListener(r);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        int what = e.getActionMasked();
        if (what == MotionEvent.ACTION_DOWN && rows != null) {
            removeCallbacks(release);
            rows.hold(true);
        }
        boolean took = super.dispatchTouchEvent(e);
        if ((what == MotionEvent.ACTION_UP || what == MotionEvent.ACTION_CANCEL) && rows != null) postDelayed(release, TAP_MS);
        return took;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (rows != null) release.run();
    }
}
