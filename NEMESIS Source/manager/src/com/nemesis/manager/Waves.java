package com.nemesis.manager;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/** The lines behind the version in About: they start together at the left edge, at half the height of its digits, and
 *  spread out to the top right. */
public class Waves extends View {
    /** How far the view goes on under where the lines start, in dp (AboutActivity.place). */
    static final int BELOW = 10;
    /** The points below lie along a level line; the whole is turned up by this. The turn takes some starts left of the
     *  others: IN, in dp, has them all in view. */
    private static final int ANGLE = 45, IN = 5;
    /** How far under the start each line is, at even steps from its left end to its right, in
     *  ten-thousandths of its length. */
    private static final int[][] LINES = {
            {-200, -660, -1028, -1287, -1445, -1530, -1575, -1606, -1644, -1713, -1830, -2007, -2250, -2554, -2911, -3309, -3735, -4182, -4642, -5114, -5593},
            {-50, -355, -612, -795, -890, -896, -833, -733, -634, -570, -561, -615, -724, -876, -1059, -1266, -1491, -1728, -1971, -2219, -2467},
            {40, -135, -271, -350, -359, -302, -196, -71, 50, 151, 230, 290, 334, 360, 363, 338, 276, 174, 29, -150, -354},
            {120, 66, 35, 41, 90, 184, 322, 499, 706, 930, 1156, 1370, 1558, 1713, 1834, 1926, 1995, 2043, 2073, 2084, 2082},
            {180, 255, 337, 436, 565, 738, 966, 1251, 1580, 1929, 2269, 2578, 2847, 3079, 3286, 3477, 3661, 3843, 4023, 4204, 4385}};
    /** How strong each line is at the same steps, in percent. */
    private static final int[][] LIGHT = {
            {0, 27, 18, 27, 27, 36, 36, 36, 45, 45, 53, 62, 71, 89, 94, 98, 98, 98, 98, 98, 98},
            {0, 80, 71, 62, 53, 53, 62, 62, 71, 71, 71, 71, 62, 53, 45, 45, 36, 27, 27, 27, 18},
            {0, 27, 27, 27, 27, 27, 27, 45, 62, 71, 80, 89, 89, 98, 98, 98, 89, 80, 62, 36, 27},
            {0, 27, 27, 27, 27, 27, 27, 27, 27, 36, 53, 62, 71, 80, 80, 89, 89, 98, 98, 100, 100},
            {0, 45, 45, 53, 53, 62, 71, 62, 53, 45, 36, 36, 27, 27, 27, 27, 27, 27, 27, 27, 27}};

    private final Path[] paths = new Path[LINES.length];
    private final Paint[] paints = new Paint[LINES.length];
    private float dp;
    private boolean level;

    public Waves(Context c, AttributeSet a) {
        super(c, a);
    }

    /** Behind a whole screen: from the middle of the left edge to the right one, not turned. Before the first layout. */
    void level() {
        level = true;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        dp = getResources().getDisplayMetrics().density;
        // Longer than the view is wide, so the lines run out of it at the top and the right; a narrow column needs more
        // of that to show the same bends.
        float all = level ? w : Math.max(w * 1.2f, 345 * dp);
        // Drawn from a 16:9 picture: on a wider screen flatter, so that as much of them is seen
        float tall = level ? h * 16 / 9f : all;
        int ink = getResources().getColor(R.color.wave) & 0xFFFFFF;
        for (int i = 0; i < LINES.length; i++) {
            paths[i] = path(LINES[i], all / (LINES[i].length - 1), tall / 10000);
            int[] colors = new int[LIGHT[i].length];
            for (int s = 0; s < colors.length; s++) colors[s] = LIGHT[i][s] * 255 / 100 << 24 | ink;
            Paint p = paints[i] = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f * dp);
            p.setShader(new LinearGradient(0, 0, all, 0, colors, null, Shader.TileMode.CLAMP));
        }
    }

    /** A smooth curve through the points: at each one it runs as from the point before to the one after. After the last
     *  it goes straight on, past the view's edge. */
    private static Path path(int[] at, float step, float size) {
        Path p = new Path();
        p.moveTo(0, at[0] * size);
        int last = at.length - 1;
        for (int i = 0; i < last; i++) {
            p.cubicTo((i + 1 / 3f) * step, (at[i] + slope(at, i) / 3) * size,
                    (i + 2 / 3f) * step, (at[i + 1] - slope(at, i + 1) / 3) * size, (i + 1) * step, at[i + 1] * size);
        }
        p.lineTo((last + 10) * step, (at[last] + 10 * slope(at, last)) * size);
        return p;
    }

    /** At point i, for one step. */
    private static float slope(int[] at, int i) {
        int a = Math.max(0, i - 1), b = Math.min(at.length - 1, i + 1);
        return (at[b] - at[a]) / (float) (b - a);
    }

    @Override
    protected void onDraw(Canvas c) {
        if (level) {
            c.translate(0, getHeight() / 2f);
        } else {
            c.translate(IN * dp, getHeight() - BELOW * dp);
            c.rotate(-ANGLE);
        }
        for (int i = 0; i < paths.length; i++) if (paths[i] != null) c.drawPath(paths[i], paints[i]);
    }
}
