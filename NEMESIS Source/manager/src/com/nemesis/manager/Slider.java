package com.nemesis.manager;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/** A bar with a knob that is drawn along it, in a list that scrolls: it follows the finger once that goes sideways, and
 *  a finger that goes up or down scrolls the list. A tap puts the knob there. */
public class Slider extends View {
    interface Moved {
        /** done: the finger is up, this is the one. */
        void to(int place, boolean done);
    }

    private static final int KNOB = 13;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final int track, accent, ground, slop;
    private final float dp;
    private int places = 1, place, was;
    private float downX;
    private boolean drag;
    private Moved moved;

    public Slider(Context c, AttributeSet a) {
        super(c, a);
        track = getResources().getColor(R.color.track);
        accent = getResources().getColor(R.color.accent);
        ground = getResources().getColor(R.color.card_top);
        dp = getResources().getDisplayMetrics().density;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
    }

    /** 0..places; m null: it does not move. */
    void show(int places, int place, Moved m) {
        this.places = Math.max(1, places);
        this.place = Math.max(0, Math.min(this.places, place));
        moved = m;
        invalidate();
    }

    private float left() {
        return (KNOB + 3) * dp;
    }

    private int at(float x) {
        float w = getWidth() - 2 * left();
        return Math.max(0, Math.min(places, Math.round((x - left()) / w * places)));
    }

    private void move(int to, boolean done) {
        if (to == place && !done) return;
        place = to;
        invalidate();
        moved.to(to, done);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (moved == null) return false;
        switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
            downX = e.getX();
            was = place;
            drag = false;
            return true;
        case MotionEvent.ACTION_MOVE:
            if (!drag && Math.abs(e.getX() - downX) > slop) {
                drag = true;
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            if (drag) move(at(e.getX()), false);
            return true;
        case MotionEvent.ACTION_UP:
            move(at(e.getX()), true);
            return true;
        case MotionEvent.ACTION_CANCEL:
            move(was, false);
            return true;
        default:
            return true;
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        float mid = getHeight() / 2f, h = 4 * dp, l = left(), w = getWidth() - 2 * l, x = l + w * place / places;
        p.setStyle(Paint.Style.FILL);
        p.setColor(track);
        r.set(l, mid - h, l + w, mid + h);
        c.drawRoundRect(r, h, h, p);
        p.setColor(accent);
        r.set(l, mid - h, x, mid + h);
        c.drawRoundRect(r, h, h, p);
        p.setColor(ground);
        c.drawCircle(x, mid, (KNOB + 3) * dp, p);
        p.setColor(accent);
        c.drawCircle(x, mid, KNOB * dp, p);
    }
}
