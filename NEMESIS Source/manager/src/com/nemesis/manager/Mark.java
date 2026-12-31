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
    private static final int KNOB = 24, IN = 4;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    /** null: a switch. */
    private final Glyph tick;
    private boolean on;

    public Mark(Context c, AttributeSet a) {
        super(c, a);
        tick = "one".equals(getTag()) ? new Glyph(c, Glyph.CHECK, 26, getResources().getColor(R.color.accent), 2.4f) : null;
    }

    void on(boolean v) {
        if (on == v) return;
        on = v;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float dp = getResources().getDisplayMetrics().density, w = getWidth(), h = getHeight();
        if (tick != null) {
            tick.setBounds(0, 0, (int) w, (int) h);
            if (on) tick.draw(c);
            return;
        }
        Resources res = getResources();
        p.setStyle(Paint.Style.FILL);
        p.setColor(res.getColor(on ? R.color.switch_on : R.color.switch_off));
        r.set(0, 0, w, h);
        c.drawRoundRect(r, h / 2, h / 2, p);
        if (on) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp);
            p.setColor(res.getColor(R.color.switch_edge));
            r.inset(dp / 2, dp / 2);
            c.drawRoundRect(r, h / 2, h / 2, p);
            p.setStyle(Paint.Style.FILL);
        }
        p.setColor(res.getColor(on ? R.color.knob_on : R.color.knob_off));
        float half = KNOB * dp / 2;
        c.drawCircle(on ? w - IN * dp - half : IN * dp + half, h / 2, half, p);
    }
}
