package com.nemesis.manager;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.View;

/** NEMESIS's version, as large as about_version: each number is smaller than the one before it, the dots are all the same.
 *  The view ends at the foot of its digits. Drawn, because Android 4.4 cannot move a text's letters closer together. */
public class Version extends View {
    private static final float STEP = 0.75f, DOT = 0.5625f, CLOSER = 0.06f;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect digit = new Rect();
    private String text = "";
    private float size;

    public Version(Context c, AttributeSet a) {
        super(c, a);
        p.setTypeface(Look.face(c, Look.LIGHT));
        p.setColor(getResources().getColor(R.color.ink));
    }

    void say(String v) {
        text = v;
        setContentDescription(v);
        requestLayout();
        invalidate();
    }

    /** Draws it on c, unless that is null; how wide it is. */
    private float run(Canvas c) {
        float x = 0, number = size;
        for (int i = 0; i < text.length(); i++) {
            boolean dot = text.charAt(i) == '.';
            p.setTextSize(dot ? DOT * size : number);
            if (dot) x += 0.05f * DOT * size;
            if (c != null) c.drawText(text, i, i + 1, x, digit.height(), p);
            x += p.measureText(text, i, i + 1) + (dot ? 0.03f * DOT : 0) * size - CLOSER * size;
            if (dot) number *= STEP;
        }
        return x + CLOSER * size;
    }

    @Override
    protected void onMeasure(int w, int h) {
        int room = MeasureSpec.getSize(w);
        size = getResources().getDimension(R.dimen.about_version);
        float wide = run(null);
        // A long one, of a test build for one
        if (wide > room) size *= room / wide;
        p.setTextSize(size);
        p.getTextBounds("1", 0, 1, digit);
        // The round ones reach a little under the line
        setMeasuredDimension(room, digit.height() + Math.round(size * 0.02f));
    }

    @Override
    protected void onDraw(Canvas c) {
        run(c);
    }
}
