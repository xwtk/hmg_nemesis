package com.nemesis.manager;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/** On or off, or with android:tag="one" the tick at the one that is chosen of a list. The row takes the tap. */
public class Mark extends View {
    private static final int KNOB = 24, IN = 4, SWITCH_MS = 140, TICK_MS = 180;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    /** null: a switch. */
    private final Glyph tick;
    private boolean on;
    /** What it is of: a list hands its views from one row to another. */
    private String of = "";
    /** How far on it looks, 0 to 1. */
    private float far;
    private Move move;

    public Mark(Context c, AttributeSet a) {
        super(c, a);
        tick = "one".equals(getTag()) ? new Glyph(c, Glyph.CHECK, 26, getResources().getColor(R.color.accent), 2.4f) : null;
    }

    void show(boolean v, String of) {
        boolean same = of.equals(this.of);
        if (same && on == v) return;
        this.of = of;
        on = v;
        if (move != null) move.stop();
        final float from = far;
        final int to = v ? 1 : 0, ms = tick == null ? SWITCH_MS : TICK_MS;
        move = new Move(this, ms) {
            @Override
            void at(float past) {
                far = from + (to - from) * (tick == null ? Curve.KNOB : Curve.TONE).at(past, 0, ms);
                invalidate();
            }
        };
        move.from(same ? 0 : ms);
    }

    @Override
    protected void onDraw(Canvas c) {
        float dp = getResources().getDisplayMetrics().density, w = getWidth(), h = getHeight();
        if (tick != null) {
            tick.setBounds(0, 0, (int) w, (int) h);
            c.save();
            c.clipRect(0, 0, w * far, h);
            tick.draw(c);
            c.restore();
            return;
        }
        Resources res = getResources();
        p.setStyle(Paint.Style.FILL);
        p.setColor(Look.mix(res.getColor(R.color.switch_off), res.getColor(R.color.switch_on), far));
        r.set(0, 0, w, h);
        c.drawRoundRect(r, h / 2, h / 2, p);
        if (far > 0) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp);
            int edge = res.getColor(R.color.switch_edge);
            p.setColor(Look.mix(edge & 0xFFFFFF, edge, far));
            r.inset(dp / 2, dp / 2);
            c.drawRoundRect(r, h / 2, h / 2, p);
            p.setStyle(Paint.Style.FILL);
        }
        p.setColor(Look.mix(res.getColor(R.color.knob_off), res.getColor(R.color.knob_on), far));
        float half = KNOB * dp / 2, side = IN * dp + half;
        c.drawCircle(side + (w - 2 * side) * far, h / 2, half, p);
    }
}
