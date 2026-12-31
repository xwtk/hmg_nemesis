package com.nemesis.manager;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.StateListDrawable;
import android.graphics.drawable.shapes.OvalShape;
import android.widget.TextView;

import java.nio.ByteBuffer;

/** The Manager's surfaces, drawn instead of shipped as images: the colours come from the day or night
 *  resources, and nothing with an edge is stretched. */
final class Look {
    private static final int MENU_ROUND = 8;

    private Look() {
    }

    static Bevel button(Context c) {
        return new Bevel(c, R.color.btn_top, R.color.btn_bottom, R.color.btn_edge, 6);
    }

    /** Behind the X that closes: nothing or, with ring, a faint circle; and a round light while it is pressed. */
    static Drawable close(Context c, boolean ring) {
        StateListDrawable d = new StateListDrawable();
        d.addState(new int[] {android.R.attr.state_pressed}, disc(c, R.color.press));
        d.addState(new int[0], new ColorDrawable(0));
        return ring ? new LayerDrawable(new Drawable[] {disc(c, R.color.row_press), d}) : d;
    }

    private static Drawable disc(Context c, int color) {
        ShapeDrawable s = new ShapeDrawable(new OvalShape());
        s.getPaint().setColor(c.getResources().getColor(color));
        return s;
    }

    /** Behind an icon that has no picture of its own: corners 22% of its width. */
    static Bevel plate(Context c) {
        return new Bevel(c, R.color.plate_top, R.color.plate_bottom, R.color.plate_edge, -22);
    }

    /** A Featured package, a pull area of the drawer or a storage: square corners. */
    static Bevel card(Context c) {
        return new Bevel(c, R.color.card_top, R.color.card_bottom, R.color.card_edge, 0);
    }

    /** A word or two on a ground of its own colour; "" for none. */
    static void pill(TextView t, CharSequence text, int color) {
        int c = t.getResources().getColor(color);
        t.setBackgroundColor(c & 0xFFFFFF | 0x26000000);
        t.setTextColor(c);
        Ui.say(t, text);
    }

    static Bevel menu(Context c) {
        return new Bevel(c, R.color.menu_top, R.color.menu_bottom, R.color.menu_edge, MENU_ROUND);
    }

    /** A raised surface: a top to bottom gradient, an edge, and a light line under the top edge. Or one of
     *  a switch: rounded off toward its foot, which is in shade; the one in use is tinted and framed. */
    static final class Bevel extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path outer = new Path(), inner = new Path(), frame = new Path();
        private final RectF r = new RectF();
        private final int top, bottom, light, press, tint, line, accent;
        private final int[] keyFill;
        private final float dp, radius, edgeW;
        private Shader fill, keyShade;
        private boolean left = true, right = true, key, pressed, chosen;
        private int edge, shadow;

        Bevel(Context c, int top, int bottom, int edge, float radiusDp) {
            Resources res = c.getResources();
            this.top = res.getColor(top);
            this.bottom = res.getColor(bottom);
            this.edge = res.getColor(edge);
            light = res.getColor(R.color.btn_light);
            press = res.getColor(R.color.press);
            tint = res.getColor(R.color.key_tint);
            line = res.getColor(R.color.key_line);
            accent = res.getColor(R.color.accent);
            keyFill = new int[] {res.getColor(R.color.key_top), res.getColor(R.color.key_mid), res.getColor(R.color.key_low),
                    res.getColor(R.color.key_foot)};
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

        /** For one over a picture: a shadow, which a light one shows, and an edge for a dark one. Android 4.4 draws the
         *  shadow only in a software layer. */
        void standOut(int shadow, int edge) {
            this.shadow = shadow;
            this.edge = edge;
        }

        /** One of a switch, in use or not. */
        void key(boolean v) {
            if (key && chosen == v) return;
            key = true;
            chosen = v;
            invalidateSelf();
        }

        /** The one in use, of cards to pick from: framed. */
        void chosen(boolean v) {
            if (chosen == v) return;
            chosen = v;
            invalidateSelf();
        }

        @Override
        protected void onBoundsChange(Rect b) {
            shape(outer, b, 0);
            shape(inner, b, edgeW);
            // Two outlines, filled between: a stroke of this width would come out blurred
            shape(frame, b, 2 * dp);
            frame.addPath(outer);
            frame.setFillType(Path.FillType.EVEN_ODD);
            fill = new LinearGradient(0, b.top, 0, b.bottom, top, bottom, Shader.TileMode.CLAMP);
            keyShade = new LinearGradient(0, b.top, 0, b.bottom, keyFill, new float[] {0, 0.5f, 0.8f, 1}, Shader.TileMode.CLAMP);
        }

        private void shape(Path path, Rect b, float in) {
            // Joined to its neighbour: the edge between them is drawn once, by the left one. A frame is whole.
            r.set(b.left + (left || path == frame ? in : 0), b.top + in, b.right - in, b.bottom - in);
            float rad = radius < 0 ? -radius * b.width() : radius;
            rad = Math.max(0, Math.min(rad, Math.min(b.width(), b.height()) / 2f) - in);
            float l = left ? rad : 0, t = right ? rad : 0;
            path.reset();
            path.addRoundRect(r, new float[] {l, l, t, t, t, t, l, l}, Path.Direction.CW);
        }

        @Override
        public void draw(Canvas c) {
            Rect b = getBounds();
            boolean on = key && chosen;
            p.setShader(null);
            if ((edge >>> 24) != 0 && !on) {
                p.setColor(edge);
                if (shadow != 0) p.setShadowLayer(9 * dp, 0, 2 * dp, shadow);
                c.drawPath(outer, p);
                p.clearShadowLayer();
            }
            p.setColor(0xFF000000);
            p.setShader(key ? keyShade : fill);
            c.drawPath(on ? outer : inner, p);
            p.setShader(null);
            if (on) {
                p.setColor(tint);
                c.drawPath(outer, p);
                p.setColor(line);
                c.drawPath(frame, p);
            } else {
                band(c, b.top, b.top + edgeW + dp, light);
            }
            if (pressed) band(c, b.top, b.bottom, press);
            if (key || !chosen) return;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2 * dp);
            p.setColor(accent);
            c.drawRect(b.left + dp, b.top + dp, b.right - dp, b.bottom - dp, p);
            p.setStyle(Paint.Style.FILL);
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

    /** Behind a row or a section's name: a plain highlight while it is pressed, a soft light from its foot while
     *  it is selected, and the line that ends it, which fades out at both ends under the selected one. */
    static final class Glow extends Drawable {
        /** The light's shape, the same for all: stretched to each one's size and drawn in its colour. */
        private static Bitmap light;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), foot = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF r = new RectF();
        private final Resources res;
        private final int line, under, press;
        private final float dp;
        private float round;
        private int ground;
        private boolean on, pressed, first, last;

        /** line: a colour resource, 0 for none. */
        Glow(Context c, int line) {
            res = c.getResources();
            glow.setColor(res.getColor(R.color.glow));
            under = res.getColor(R.color.section_line);
            press = res.getColor(R.color.row_press);
            this.line = line == 0 ? 0 : res.getColor(line);
            dp = res.getDisplayMetrics().density;
        }

        void on(boolean v) {
            if (on == v) return;
            on = v;
            invalidateSelf();
        }

        /** Of a menu: the highlight of its first and last keeps to the menu's round corners. */
        Glow in(boolean first, boolean last) {
            this.first = first;
            this.last = last;
            round = MENU_ROUND * dp;
            return this;
        }

        /** A colour resource behind it all, 0 for none. */
        void ground(int color) {
            int now = color == 0 ? 0 : res.getColor(color);
            if (ground == now) return;
            ground = now;
            invalidateSelf();
        }

        /** Strongest along the middle of the foot, and eased to nothing at the top and both sides. */
        private static Bitmap light() {
            if (light != null) return light;
            int w = 128, h = 48;
            byte[] a = new byte[w * h];
            for (int y = 0; y < h; y++)
                for (int x = 0; x < w; x++)
                    a[y * w + x] = (byte) Math.round(255 * ease(y / (h - 1f)) * ease(Math.min(x, w - 1 - x) / (w * 0.46f)));
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8);
            b.copyPixelsFromBuffer(ByteBuffer.wrap(a));
            return light = b;
        }

        private static float ease(float t) {
            return t >= 1 ? 1 : t * t * (3 - 2 * t);
        }

        @Override
        protected void onBoundsChange(Rect b) {
            if (b.isEmpty()) return;
            int none = under & 0xFFFFFF;
            foot.setShader(new LinearGradient(b.left + 8 * dp, 0, b.right - 8 * dp, 0, new int[] {none, under, under, none},
                    new float[] {0, 0.2f, 0.8f, 1}, Shader.TileMode.CLAMP));
        }

        @Override
        public void draw(Canvas c) {
            Rect b = getBounds();
            if (ground != 0) {
                p.setColor(ground);
                c.drawRect(b, p);
            }
            if (on) c.drawBitmap(light(), null, b, glow);
            if (pressed) {
                p.setColor(press);
                c.save();
                c.clipRect(b);
                r.set(b.left, first ? b.top : b.top - round, b.right, last ? b.bottom : b.bottom + round);
                c.drawRoundRect(r, round, round, p);
                c.restore();
            }
            if (on) {
                c.drawRect(b.left + 8 * dp, b.bottom - 2 * dp, b.right - 8 * dp, b.bottom, foot);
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
