package com.nemesis.manager;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/** The website's five lines, from the middle of the left edge to the right one. They run in and out from the left, each
 *  with a light of its own colour at its tip. */
public class Lines extends View {
    /** The drawing is this wide; the view's middle is its 0. Points are STEP apart from START on, lights LIGHT_STEP. */
    private static final float SIZE = 3840;
    private static final int START = -20, STEP = 80, LIGHT_STEP = 160, COLORS = 128;
    private static final int ENTER_MS = 2100, LEAVE_MS = 760;
    private static final int[][] POINTS = {
            {-82, -182, -281, -366, -437, -495, -543, -580, -608, -628, -642, -651, -656, -658, -659, -658, -658, -658, -659, -661, -666, -675, -687, -703, -724, -749, -780, -816, -857, -902, -952, -1004, -1059, -1115, -1173, -1231, -1289, -1348, -1407, -1466, -1526, -1585, -1645, -1704, -1763, -1823, -1882, -1941, -2001, -2060},
            {-42, -107, -177, -242, -298, -347, -390, -425, -452, -471, -482, -485, -480, -469, -452, -431, -407, -382, -357, -334, -313, -295, -283, -275, -273, -275, -283, -295, -312, -332, -355, -380, -407, -436, -465, -496, -528, -560, -593, -627, -661, -695, -730, -765, -800, -835, -870, -906, -941, -976},
            {-12, -53, -98, -137, -170, -197, -218, -233, -242, -245, -242, -233, -218, -200, -177, -153, -127, -101, -76, -52, -30, -10, 7, 22, 36, 47, 58, 68, 77, 85, 93, 100, 106, 111, 114, 116, 115, 111, 105, 95, 82, 66, 46, 24, -2, -30, -61, -93, -126, -160},
            {8, -8, -26, -42, -53, -61, -65, -66, -64, -58, -49, -36, -19, 1, 25, 52, 83, 116, 152, 190, 230, 271, 312, 354, 395, 435, 473, 509, 543, 575, 603, 629, 651, 672, 690, 705, 719, 732, 743, 753, 761, 768, 774, 778, 782, 784, 786, 786, 787, 786},
            {30, 40, 52, 63, 76, 89, 104, 120, 138, 157, 180, 206, 236, 270, 308, 352, 400, 453, 509, 568, 629, 689, 749, 806, 859, 908, 951, 989, 1022, 1049, 1073, 1093, 1111, 1128, 1143, 1157, 1171, 1184, 1197, 1209, 1221, 1233, 1245, 1257, 1269, 1281, 1293, 1306, 1318, 1330}};
    /** How strong each line is, in percent. */
    private static final int[][] LIGHT = {
            {27, 27, 27, 27, 27, 36, 36, 36, 36, 45, 45, 45, 53, 62, 71, 80, 65, 50, 35, 20, 5, 0, 0, 0, 0},
            {80, 80, 71, 62, 62, 53, 53, 62, 62, 71, 71, 71, 71, 71, 62, 62, 53, 45, 45, 36, 27, 27, 27, 27, 27},
            {27, 27, 27, 27, 27, 27, 27, 27, 36, 53, 62, 71, 80, 89, 89, 98, 98, 98, 98, 89, 80, 71, 53, 36, 36},
            {18, 18, 27, 27, 27, 27, 27, 27, 27, 27, 36, 45, 53, 62, 71, 71, 80, 80, 89, 89, 98, 98, 98, 100, 100},
            {27, 36, 45, 45, 53, 53, 62, 71, 62, 62, 53, 45, 36, 36, 27, 27, 21, 16, 10, 5, 0, 0, 0, 0, 0}};
    /** The light at its tip; 0: wave_light. */
    private static final int[] TIPS = {0x8EE460, 0x6894FF, 0xFF8F42, 0, 0x2EC6FF};
    /** Which one starts how much later. */
    private static final float[] LATE = {0.1f, 0.2f, 0, 0.27f, 0.15f};

    private final Path[] paths = new Path[POINTS.length];
    private final Paint[] glows = new Paint[POINTS.length];
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[] colors = new int[COLORS + 1];
    private final float dp, glow;
    private final int ink, white;
    /** Behind a page: faint where its words are. */
    private boolean quiet;
    /** How much of the time to run in, and of that to run out, is over. */
    private float in = 2, out;
    private Move going;

    public Lines(Context c, AttributeSet a) {
        super(c, a);
        dp = getResources().getDisplayMetrics().density;
        glow = 34 * dp;
        ink = getResources().getColor(R.color.wave);
        white = getResources().getColor(R.color.wave_light);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth((Ui.narrow(c) ? 2 : 2.6f) * dp);
        for (int i = 0; i < glows.length; i++) {
            int t = tip(i) & 0xFFFFFF;
            glows[i] = new Paint();
            glows[i].setShader(new RadialGradient(0, 0, glow, new int[] {t | 0x80000000, t | 0x29000000, t},
                    new float[] {0, 0.3f, 1}, Shader.TileMode.CLAMP));
        }
    }

    private int tip(int i) {
        return TIPS[i] == 0 ? white : TIPS[i] | 0xFF000000;
    }

    /** All there, behind a page. */
    static Lines behind(Activity a) {
        Lines l = new Lines(a, null);
        l.quiet = true;
        ((ViewGroup) a.findViewById(android.R.id.content)).addView(l, 0,
                new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        return l;
    }

    /** Behind the page that took the place of one with lines: they run out. */
    static void leave(Activity a) {
        final Lines l = behind(a);
        // The last one starts later than the first
        new Move(l, LEAVE_MS * 8 / 7) {
            @Override
            void at(float past) {
                l.show(2, past / LEAVE_MS);
            }

            @Override
            void over() {
                ViewGroup in = (ViewGroup) l.getParent();
                if (in != null) in.removeView(l);
            }
        }.start();
    }

    void enter() {
        // About may be left and come back to before they were all in
        if (going != null) going.stop();
        going = new Move(this, ENTER_MS * 8 / 7) {
            @Override
            void at(float past) {
                show(past / ENTER_MS, 0);
            }
        }.start();
    }

    /** Past 1 for the lines that start later. */
    void show(float in, float out) {
        this.in = in;
        this.out = out;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        float k = w / SIZE, room = 40 * dp;
        for (int i = 0; i < paths.length; i++) {
            int[] at = POINTS[i];
            Path p = paths[i] = new Path();
            p.moveTo(START * k, at[0] * k);
            // Only as far as it is seen: Android 4.4 keeps a picture of the whole path
            for (int j = 0; j < at.length - 1 && Math.abs(at[j]) * k < h / 2f + room; j++) {
                float x = START + j * STEP;
                p.cubicTo((x + STEP / 3f) * k, (at[j] + slope(at, j) / 3) * k, (x + STEP * 2 / 3f) * k,
                        (at[j + 1] - slope(at, j + 1) / 3) * k, (x + STEP) * k, at[j + 1] * k);
            }
        }
    }

    /** At point j, for one step: as from the point before to the one after. */
    private static float slope(int[] at, int j) {
        int a = Math.max(0, j - 1), b = Math.min(at.length - 1, j + 1);
        return (at[b] - at[a]) / (float) (b - a);
    }

    /** What an array has at `at`, between two of its numbers too. */
    private static float of(int[] all, float at) {
        int j = Math.max(0, Math.min(all.length - 2, (int) at));
        return all[j] + (all[j + 1] - all[j]) * (at - j);
    }

    private float seen(float x) {
        return quiet ? 0.16f + 0.84f * Beam.clamp((x - 0.44f) / 0.26f) : 1;
    }

    @Override
    protected void onDraw(Canvas c) {
        c.translate(0, getHeight() / 2f);
        int w = getWidth();
        for (int i = 0; i < paths.length; i++) {
            float head = Beam.head(in, LATE[i]), tail = Beam.tail(out, LATE[i]);
            if (head <= -0.02f || tail > 1.05f) continue;
            for (int s = 0; s <= COLORS; s++) {
                float x = s / (float) COLORS, a = of(LIGHT[i], x * SIZE / LIGHT_STEP) / 100, lit = Beam.lit(x, head, tail);
                float all = Math.min(1, a * 0.8f + lit * 0.8f * Math.min(1, a / 0.2f)) * Beam.seen(x, head, tail) * seen(x);
                colors[s] = Look.mix(ink, tip(i), lit * 0.9f) & 0xFFFFFF | Math.round(255 * all) << 24;
            }
            line.setShader(new LinearGradient(0, 0, w, 0, colors, null, Shader.TileMode.CLAMP));
            c.drawPath(paths[i], line);
            glow(c, i, head);
            glow(c, i, tail);
        }
    }

    private void glow(Canvas c, int i, float x) {
        if (x <= 0 || x >= 1.05f) return;
        float y = of(POINTS[i], (x * SIZE - START) / STEP) * getWidth() / SIZE;
        glows[i].setAlpha(Math.round(255 * seen(x)));
        c.save();
        c.translate(x * getWidth(), y);
        c.drawCircle(0, 0, glow, glows[i]);
        c.restore();
    }
}
