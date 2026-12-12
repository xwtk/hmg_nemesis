package com.nemesis.manager;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** The Manager's surfaces, drawn instead of shipped as images: the colours come from the day or night
 *  resources, and nothing is stretched. */
final class Look {
    private Look() {
    }

    static Bevel button(Context c) {
        return new Bevel(c, R.color.btn_top, R.color.btn_bottom, R.color.btn_edge, 6);
    }

    /** The round close button, its ring 2dp. */
    static Bevel close(Context c) {
        Bevel b = new Bevel(c, R.color.close_top, R.color.close_bottom, R.color.close_edge, 100);
        b.edgeW = Ui.dp(c, 2);
        return b;
    }

    /** Behind an icon that has no picture of its own: corners 22% of its width. */
    static Bevel plate(Context c) {
        return new Bevel(c, R.color.plate_top, R.color.plate_bottom, R.color.plate_edge, -22);
    }

    /** The Store's big pick: square corners. */
    static Bevel card(Context c) {
        return new Bevel(c, R.color.card_top, R.color.card_bottom, R.color.card_edge, 0);
    }

    static Bevel menu(Context c) {
        return new Bevel(c, R.color.menu_top, R.color.menu_bottom, R.color.menu_edge, 8);
    }

    /** A raised surface: a top to bottom gradient, an edge, and a light line under the top edge. Or the same
     *  one sunk in: darker, in the shadow of its top edge, and lit along its foot. */
    static final class Bevel extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path outer = new Path(), inner = new Path();
        private final RectF r = new RectF();
        private final int top, bottom, edge, light, press, sunkTop, sunkBottom, shade;
        private final float dp, radius;
        private float edgeW;
        private Shader fill, sunkFill;
        private boolean left = true, right = true, sunk, pressed;

        Bevel(Context c, int top, int bottom, int edge, float radiusDp) {
            Resources res = c.getResources();
            this.top = res.getColor(top);
            this.bottom = res.getColor(bottom);
            this.edge = res.getColor(edge);
            light = res.getColor(R.color.btn_light);
            press = res.getColor(R.color.press);
            sunkTop = res.getColor(R.color.sunk_top);
            sunkBottom = res.getColor(R.color.sunk_bottom);
            shade = res.getColor(R.color.sunk_shade);
            dp = res.getDisplayMetrics().density;
            radius = radiusDp < 0 ? radiusDp / 100 : radiusDp * dp;
            edgeW = dp;
        }

        /** Buttons side by side share one shape: only its ends are rounded. */
        Bevel ends(boolean l, boolean rt) {
            left = l;
            right = rt;
            onBoundsChange(getBounds());
            return this;
        }

        void sunk(boolean v) {
            if (sunk == v) return;
            sunk = v;
            invalidateSelf();
        }

        @Override
        protected void onBoundsChange(Rect b) {
            shape(outer, b, 0);
            shape(inner, b, edgeW);
            fill = new LinearGradient(0, b.top, 0, b.bottom, top, bottom, Shader.TileMode.CLAMP);
            sunkFill = new LinearGradient(0, b.top, 0, b.bottom, sunkTop, sunkBottom, Shader.TileMode.CLAMP);
        }

        private void shape(Path path, Rect b, float in) {
            // Joined to its neighbour: the edge between them is drawn once, by the left one.
            r.set(b.left + (left ? in : 0), b.top + in, b.right - in, b.bottom - in);
            float rad = radius < 0 ? -radius * b.width() : radius;
            rad = Math.max(0, Math.min(rad, Math.min(b.width(), b.height()) / 2f) - in);
            float l = left ? rad : 0, t = right ? rad : 0;
            path.reset();
            path.addRoundRect(r, new float[] {l, l, t, t, t, t, l, l}, Path.Direction.CW);
        }

        @Override
        public void draw(Canvas c) {
            Rect b = getBounds();
            p.setShader(null);
            if ((edge >>> 24) != 0) {
                p.setColor(edge);
                c.drawPath(outer, p);
            }
            p.setColor(0xFF000000);
            p.setShader(sunk ? sunkFill : fill);
            c.drawPath(inner, p);
            p.setShader(null);
            if (sunk) {
                for (int i = 1; i <= 3; i++) band(c, b.top, b.top + edgeW + i * dp, shade);
                band(c, b.bottom - edgeW - dp, b.bottom, light);
            } else {
                band(c, b.top, b.top + edgeW + dp, light);
            }
            if (pressed) band(c, b.top, b.bottom, press);
        }

        /** Part of the button in one colour. Its corners stay smooth, which clipping to the shape would not give. */
        private void band(Canvas c, float from, float to, int color) {
            c.save();
            c.clipRect(getBounds().left, from, getBounds().right, to);
            p.setColor(color);
            c.drawPath(inner, p);
            c.restore();
        }

        @Override
        public boolean isStateful() {
            return true;
        }

        @Override
        protected boolean onStateChange(int[] state) {
            boolean now = has(state, android.R.attr.state_pressed);
            if (now == pressed) return false;
            pressed = now;
            invalidateSelf();
            return true;
        }

        @Override
        public void setAlpha(int a) {
            p.setAlpha(a);
        }

        @Override
        public void setColorFilter(ColorFilter f) {
            p.setColorFilter(f);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** Behind a row or a section's name: a light from its foot while it is pressed or selected, and the
     *  line that ends it. */
    static final class Glow extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int color, line, accent, warn;
        private final float dp;
        private boolean on, pressed, banner;

        /** line: a colour resource, 0 for none. */
        Glow(Context c, int line) {
            Resources res = c.getResources();
            color = res.getColor(R.color.glow);
            accent = res.getColor(R.color.accent);
            warn = res.getColor(R.color.warn_ground);
            this.line = line == 0 ? 0 : res.getColor(line);
            dp = res.getDisplayMetrics().density;
        }

        void on(boolean v) {
            if (on == v) return;
            on = v;
            invalidateSelf();
        }

        void banner(boolean v) {
            if (banner == v) return;
            banner = v;
            invalidateSelf();
        }

        @Override
        protected void onBoundsChange(Rect b) {
            if (b.isEmpty()) return;
            // Sized to end just inside the sides and the top, not with a stop: KitKat's GPU path ignores one here.
            RadialGradient g = new RadialGradient(0, 0, 1, color, color & 0xFFFFFF, Shader.TileMode.CLAMP);
            Matrix m = new Matrix();
            m.setScale(b.width() * 0.45f, b.height() * 0.94f);
            m.postTranslate(b.exactCenterX(), b.bottom);
            g.setLocalMatrix(m);
            glow.setShader(g);
        }

        @Override
        public void draw(Canvas c) {
            Rect b = getBounds();
            if (banner) {
                p.setColor(warn);
                c.drawRect(b, p);
            }
            if (on || pressed) c.drawRect(b, glow);
            if (on) {
                p.setColor(accent);
                c.drawRect(b.left + 12 * dp, b.bottom - 2 * dp, b.right - 12 * dp, b.bottom, p);
            } else if (line != 0) {
                p.setColor(line);
                c.drawRect(b.left, b.bottom - Math.max(1, (int) dp), b.right, b.bottom, p);
            }
        }

        @Override
        public boolean isStateful() {
            return true;
        }

        @Override
        protected boolean onStateChange(int[] state) {
            boolean now = has(state, android.R.attr.state_pressed);
            if (now == pressed) return false;
            pressed = now;
            invalidateSelf();
            return true;
        }

        @Override
        public void setAlpha(int a) {
        }

        @Override
        public void setColorFilter(ColorFilter f) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    private static boolean has(int[] state, int want) {
        for (int s : state) if (s == want) return true;
        return false;
    }
}
