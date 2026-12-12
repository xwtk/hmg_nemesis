package com.nemesis.manager;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/** A checkbox, or with android:tag="one" the round mark of a list where one is chosen. The row takes the tap. */
public class Mark extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Glyph tick;
    private final boolean one;
    private final int plain, accent;
    private boolean on;

    public Mark(Context c, AttributeSet a) {
        super(c, a);
        one = "one".equals(getTag());
        plain = getResources().getColor(R.color.mark);
        accent = getResources().getColor(R.color.accent);
        tick = new Glyph(c, Glyph.CHECK, 22, plain, 3);
    }

    void on(boolean v) {
        if (on == v) return;
        on = v;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float dp = getResources().getDisplayMetrics().density, w = getWidth(), h = getHeight(), line = 2.5f * dp;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(line);
        p.setColor(one && on ? accent : plain);
        r.set(line / 2, line / 2, w - line / 2, h - line / 2);
        if (one) c.drawOval(r, p);
        else c.drawRoundRect(r, 4 * dp, 4 * dp, p);
        if (!on) return;
        if (one) {
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(w / 2, h / 2, 7 * dp, p);
        } else {
            tick.setBounds(0, 0, (int) w, (int) h);
            tick.draw(c);
        }
    }
}
