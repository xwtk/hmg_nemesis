package com.nemesis.manager;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Point;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.WindowManager;

/** A small picture of this very screen, as wide for its height as it is, with a pull area of the drawer on it:
 *  the same third or whole of the edge that DrawerService gives the strip. */
public class AreaPic extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path bar = new Path();
    private final Point screen = new Point();
    private final int ground, line, accent;
    private String edge = "", area = "";
    private boolean on;

    public AreaPic(Context c, AttributeSet a) {
        super(c, a);
        ((WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealSize(screen);
        ground = getResources().getColor(R.color.field);
        line = getResources().getColor(R.color.mark);
        accent = getResources().getColor(R.color.accent);
    }

    /** where is edge/area; on: the one in use. */
    void show(String where, boolean on) {
        int at = where.indexOf('/');
        edge = where.substring(0, at);
        area = where.substring(at + 1);
        this.on = on;
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        h = MeasureSpec.getSize(h);
        setMeasuredDimension(Math.round(h * screen.x / (float) screen.y), h);
    }

    @Override
    protected void onDraw(Canvas c) {
        float dp = getResources().getDisplayMetrics().density, w = getWidth(), h = getHeight(), pen = 1.5f * dp, round = 4 * dp;
        r.set(pen / 2, pen / 2, w - pen / 2, h - pen / 2);
        p.setStyle(Paint.Style.FILL);
        p.setColor(ground);
        c.drawRoundRect(r, round, round, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(pen);
        p.setColor(line);
        c.drawRoundRect(r, round, round, p);

        boolean all = "full".equals(area), left = all || "left".equals(area), right = all || "right".equals(area);
        boolean top = !"bottom".equals(edge);
        float wide = all ? w : w / 3, x = left ? 0 : right ? w - wide : (w - wide) / 2, high = 7 * dp;
        r.set(x, top ? 0 : h - high, x + wide, top ? high : h);
        // Round where it lies in a corner of the screen
        float out = round + pen / 2, tl = top && left ? out : 0, tr = top && right ? out : 0,
                bl = !top && left ? out : 0, br = !top && right ? out : 0;
        bar.reset();
        bar.addRoundRect(r, new float[] {tl, tl, tr, tr, br, br, bl, bl}, Path.Direction.CW);
        p.setStyle(Paint.Style.FILL);
        p.setColor(on ? accent : line);
        c.drawPath(bar, p);
    }
}
