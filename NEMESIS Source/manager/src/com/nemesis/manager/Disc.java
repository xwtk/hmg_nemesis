package com.nemesis.manager;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.view.View;

/** NEMESIS's logo beside its name: the dark disc with the pill across it, the same by day and by night. Sizes are in
 *  hundredths of its width, as in the website's drawing. A light goes round it while something is looked for; in the
 *  opening it lies in the dark until that light has come down both its sides. The light reaches a little past the view:
 *  what it is in must not clip it. */
public class Disc extends View {
    private static final int ROUND_MS = 1640;
    private static final int BARE = 0, GLANCE = 1, TOLD = 2;
    /** Every so many degrees the light on the edge has a colour of its own. */
    private static final int DEGREES = 5;
    /** That light is drawn as rings, one in the other: how wide, and how strong in 255. Together they fade as on the
     *  website, 3% more with each of the wide ones, so that no ring's edge is seen. */
    private static final float[] RINGS = {11.2f, 10, 8.8f, 7.6f, 6.4f, 5.2f, 4, 2.2f};
    private static final int[] RING_LIGHT = {8, 8, 8, 8, 9, 9, 9, 255};
    private final Paint disc = new Paint(Paint.ANTI_ALIAS_FLAG), shade = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG), pill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint light = new Paint(Paint.ANTI_ALIAS_FLAG), dark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final int[] edge = new int[360 / DEGREES + 1];
    private int beam = 0xFFFFFFFF, ground;
    private int cover = BARE;
    /** Where the lights on the edge are (Beam); where the one along the pill is, from the middle, and how bright. */
    private float turn, along, bright;
    private Move going;
    private boolean looking;

    public Disc(Context c, AttributeSet a) {
        super(c, a);
        ring.setStyle(Paint.Style.STROKE);
        ring.setColor(0xFF4A4A4A);
        pill.setStrokeCap(Paint.Cap.ROUND);
        light.setStyle(Paint.Style.STROKE);
    }

    /** For the opening, on a page of the colour ground, with a light of the colour beam. */
    Disc dark(int ground, int beam) {
        this.ground = ground;
        this.beam = beam;
        return this;
    }

    /** The light goes round for as long as this is on, and its last round to the end. */
    void look(boolean on) {
        looking = on;
        if (on && (going == null || !going.on())) again();
    }

    private void again() {
        going = new Move(this, ROUND_MS) {
            @Override
            void at(float past) {
                round(past / ROUND_MS, BARE);
            }

            @Override
            void over() {
                if (looking) again();
            }
        };
        going.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        looking = false;
        if (going != null) going.stop();
    }

    /** The opening before it is uncovered: the light gives a glance of it. */
    void glance(float past) {
        round(past / ROUND_MS, GLANCE);
    }

    /** One round, 0 to 1: up the pill, and down both sides. */
    private void round(float part, int cover) {
        turn = Beam.TURN * Curve.SPIN.at(part, 0, 0.72f);
        along = 0.88f * Curve.SPIN.at(part, 0, 0.6f) - 0.44f;
        bright = Beam.clamp(Math.min(part, 0.6f - part) / 0.1f);
        redraw(cover);
    }

    /** The light comes down once more, 0 to 1, and what it has passed is out of the dark. */
    void tell(float part) {
        turn = Beam.TURN * (0.5f - 0.5f * (float) Math.cos(Math.PI * Beam.clamp(part)));
        float s = Beam.clamp((turn - 25) / 125);
        along = 0.44f - 0.88f * s;
        bright = Beam.clamp(Math.min(s, 1 - s) * 7);
        redraw(part < 1 ? TOLD : BARE);
    }

    private void redraw(int cover) {
        this.cover = cover;
        invalidate();
        // The light goes past this view's edge
        if (getParent() != null) ((View) getParent()).invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        float k = w / 100f;
        disc.setShader(new LinearGradient(0, 0, 0, w, new int[] {0xFF595959, 0xFF2B2B2B, 0xFF141414}, new float[] {0, 0.55f, 1},
                Shader.TileMode.CLAMP));
        shade.setShader(new RadialGradient(50 * k, 42 * k, 60 * k, new int[] {0, 0, 0x8C000000}, new float[] {0, 0.62f, 1},
                Shader.TileMode.CLAMP));
        ring.setStrokeWidth(Math.max(1, k));
        pill.setShader(new LinearGradient(27 * k, 73 * k, 73 * k, 27 * k, 0xFF5A5A5A, 0xFF8B8B8B, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas c) {
        float k = getWidth() / 100f, mid = 50 * k;
        c.drawCircle(mid, mid, 49 * k, disc);
        c.drawCircle(mid, mid, 49 * k, shade);
        c.drawCircle(mid, mid, 48.5f * k, ring);
        Shader light = pill.getShader();
        pill.setShader(null);
        pill.setColor(0x52000000);
        pill.setStrokeWidth(18 * k);
        c.drawLine(34 * k, 69.6f * k, 68.3f * k, 33.9f * k, pill);
        pill.setColor(0xFF000000);
        pill.setShader(light);
        pill.setStrokeWidth(16.6f * k);
        c.drawLine(32.7f * k, 67.8f * k, 67 * k, 32.1f * k, pill);
        if (cover != BARE) {
            dark.setShader(cover == GLANCE ? spot(k) : fallen(k));
            c.drawCircle(mid, mid, 51 * k, dark);
        }
        edge(c, k);
        pill(c, k);
    }

    private int faint(int color, float a) {
        return color & 0xFFFFFF | Math.round(255 * a) << 24;
    }

    /** The dark, thinner where the light along the pill is. */
    private Shader spot(float k) {
        float to = along / 0.44f * 85.7f * k;
        return new RadialGradient(50 * k + to, 50 * k - to, 153 * k,
                new int[] {faint(ground, 0.3f), faint(ground, 0.6f), faint(ground, 0.94f)}, new float[] {0, 0.09f, 0.23f},
                Shader.TileMode.CLAMP);
    }

    /** The dark, under the lights that come down. */
    private Shader fallen(float k) {
        float y = Beam.down(turn);
        return new LinearGradient(0, ((y - 0.304f) * 102 - 1) * k, 0, ((y + 0.056f) * 102 - 1) * k, faint(ground, 0),
                faint(ground, 0.94f), Shader.TileMode.CLAMP);
    }

    private void edge(Canvas c, float k) {
        float strength = Beam.strength(turn);
        if (strength == 0) return;
        for (int i = 0; i < edge.length; i++) {
            // Android counts from the right, the light from the top, down both sides
            int at = (i * DEGREES + 90) % 360;
            edge[i] = faint(beam, strength * Beam.rim(turn, at > 180 ? 360 - at : at));
        }
        light.setShader(new SweepGradient(50 * k, 50 * k, edge, null));
        for (int i = 0; i < RINGS.length; i++) {
            light.setStrokeWidth(RINGS[i] * k);
            light.setAlpha(RING_LIGHT[i]);
            c.drawCircle(50 * k, 50 * k, 48.8f * k, light);
        }
    }

    private void pill(Canvas c, float k) {
        if (bright == 0) return;
        float x = 49.85f * k, y = 49.95f * k, all = 141.4f * k;
        light.setShader(new LinearGradient(x + (along - 0.14f) * all, 0, x + (along + 0.08f) * all, 0,
                new int[] {faint(beam, 0), faint(beam, 0.5f), beam, beam, faint(beam, 0)},
                new float[] {0, 0.273f, 0.636f, 0.773f, 1}, Shader.TileMode.CLAMP));
        oval.set(x - 33 * k, y - 8.3f * k, x + 33 * k, y + 8.3f * k);
        c.save();
        c.rotate(-46.1f, x, y);
        light.setStrokeWidth(3.6f * k);
        light.setAlpha(Math.round(56 * bright));
        c.drawRoundRect(oval, 8.3f * k, 8.3f * k, light);
        light.setStrokeWidth(k);
        light.setAlpha(Math.round(255 * bright));
        c.drawRoundRect(oval, 8.3f * k, 8.3f * k, light);
        c.restore();
    }
}
