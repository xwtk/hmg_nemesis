package com.nemesis.manager;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A few names of which one is in use: that one lies on a plate, which goes there. */
public class Seg extends LinearLayout {
    private static final int FIRST_MS = 300, LAST_MS = 380, INK_MS = 200;
    private final Look.Bevel plate;
    private int at = -1;
    /** The plate's sides now, and where they come from. */
    private float left, right, fromLeft, fromRight;
    private Move move;

    public Seg(Context c, AttributeSet a) {
        super(c, a);
        setBackgroundDrawable(new Look.Bevel(c, Look.ROUND)
                .dress(R.color.seg_top, R.color.seg_bottom, R.color.seg_edge_top, R.color.seg_edge_bottom));
        plate = new Look.Bevel(c, Look.ROUND)
                .dress(R.color.plate_top, R.color.plate_bottom, R.color.plate_edge_top, R.color.plate_edge_bottom);
    }

    void pick(int i) {
        if (i == at) return;
        final int was = at;
        at = i;
        fromLeft = left;
        fromRight = right;
        if (move != null) move.stop();
        move = new Move(this, LAST_MS) {
            @Override
            void at(float past) {
                step(was, past);
            }
        };
        // The first one is just there
        move.from(was < 0 || right == 0 ? LAST_MS : 0);
    }

    /** The side that leads is there first. */
    private void step(int was, float past) {
        View v = getChildAt(at);
        float lead = Curve.UP.at(past, 0, FIRST_MS), trail = Curve.LAG.at(past, 0, LAST_MS);
        boolean on = v.getLeft() > fromLeft;
        left = fromLeft + (v.getLeft() - fromLeft) * (on ? trail : lead);
        right = fromRight + (v.getRight() - fromRight) * (on ? lead : trail);
        int ink = getResources().getColor(R.color.ink), sub = getResources().getColor(R.color.sub);
        float k = Curve.TONE.at(past, 0, INK_MS);
        for (int n = 0; n < getChildCount(); n++)
            ((TextView) getChildAt(n)).setTextColor(Look.mix(sub, ink, n == at ? k : n == was ? 1 - k : 0));
        invalidate();
    }

    @Override
    protected void dispatchDraw(Canvas c) {
        View v = getChildAt(Math.max(0, at));
        if (move == null || !move.on()) {
            left = v.getLeft();
            right = v.getRight();
        }
        plate.setBounds(Math.round(left), v.getTop(), Math.round(right), v.getBottom());
        plate.draw(c);
        super.dispatchDraw(c);
    }
}
