package com.nemesis.manager;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.widget.AbsListView;
import android.widget.ListAdapter;
import android.widget.ListView;

/** At the right edge of a very long list, in place of its scroll bar: a finger pulls it through the whole list.
 *  Android's own one misses the first pull, and a head unit may have another. */
public class Handle extends View implements AbsListView.OnScrollListener, View.OnTouchListener {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final int wide, high, edge;
    private ListView list;
    /** Shown while the end of the list is not. */
    private View toEnd;
    /** 0: the start of the list, 1: its end. */
    private float at;
    /** How far below the top of the handle the finger holds it. */
    private float grip;
    private boolean held;
    /** A finger is on the list. */
    private boolean touched;
    private int scroll = SCROLL_STATE_IDLE;

    public Handle(Context c, AttributeSet a) {
        super(c, a);
        wide = Ui.dp(c, 10);
        high = Ui.dp(c, 64);
        edge = Ui.dp(c, 4);
    }

    void fill(ListView l, View end) {
        list = l;
        toEnd = end;
        end.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                // Ends a fling
                list.smoothScrollBy(0, 0);
                list.setSelection(list.getCount() - 1);
            }
        });
        l.setOnScrollListener(this);
        l.setOnTouchListener(this);
    }

    /** Nobody is moving the list, with the handle or without. */
    boolean still() {
        return !held && !touched && scroll == SCROLL_STATE_IDLE;
    }

    /** Other rows, null for none yet: onScroll says whether they go on below. */
    void rows(ListAdapter a) {
        toEnd.setVisibility(INVISIBLE);
        list.setAdapter(a);
    }

    void show(boolean on) {
        setVisibility(on ? VISIBLE : GONE);
        list.setVerticalScrollBarEnabled(!on);
    }

    private float room() {
        return getHeight() - high - 2 * edge;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int what = e.getActionMasked();
        if (what == MotionEvent.ACTION_DOWN) {
            grip = e.getY() - edge - at * room();
            // Beside it the finger is for the list.
            if (grip < 0 || grip > high) return false;
            held = true;
            // Ends a fling
            list.smoothScrollBy(0, 0);
        } else if (what == MotionEvent.ACTION_MOVE) {
            at = Math.max(0, Math.min(1, (e.getY() - edge - grip) / room()));
            list.setSelection(at == 1 ? list.getCount() - 1 : (int) (at * (list.getCount() - list.getChildCount())));
        } else if (what == MotionEvent.ACTION_UP || what == MotionEvent.ACTION_CANCEL) {
            held = false;
            Watch.tell();
        }
        invalidate();
        return true;
    }

    @Override
    public void onScroll(AbsListView l, int first, int shown, int all) {
        toEnd.setVisibility(first + shown < all ? VISIBLE : INVISIBLE);
        if (held || all <= shown) return;
        at = first / (float) (all - shown);
        invalidate();
    }

    @Override
    public void onScrollStateChanged(AbsListView l, int state) {
        scroll = state;
        if (still()) Watch.tell();
    }

    @Override
    public boolean onTouch(View l, MotionEvent e) {
        int what = e.getActionMasked();
        touched = what != MotionEvent.ACTION_UP && what != MotionEvent.ACTION_CANCEL;
        if (still()) Watch.tell();
        return false;
    }

    @Override
    protected void onDraw(Canvas cv) {
        float top = edge + at * room();
        r.set(getWidth() - edge - wide, top, getWidth() - edge, top + high);
        p.setColor(getResources().getColor(held ? R.color.accent : R.color.log_handle));
        cv.drawRoundRect(r, wide / 2f, wide / 2f, p);
    }
}
