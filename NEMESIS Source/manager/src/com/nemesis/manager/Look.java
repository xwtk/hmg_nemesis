package com.nemesis.manager;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.AttributeSet;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

/** The Manager's surfaces and its font. The surfaces are drawn instead of shipped as images: the colours come from the
 *  day or night resources, and nothing with an edge is stretched. All are round rectangles, which Android 4.4 draws
 *  without keeping a picture of each, as it does for any other path. */
final class Look {
    static final int LIGHT = 0, REGULAR = 1, MEDIUM = 2, BOLD = 3;
    private static final String[] FILES = {"light", "regular", "medium", "bold"};
    private static final Typeface[] FACES = new Typeface[FILES.length];
    /** Corners, in dp. ROUND: half the height. */
    static final int ROUND = -1, CARD = 22, MENU_ITEM = 14;

    private Look() {
    }

    /** The website's font. What it has no letter for, Korean say, comes from the unit's own. */
    static Typeface face(Context c, int weight) {
        if (FACES[weight] == null) {
            try {
                FACES[weight] = Typeface.createFromAsset(c.getAssets(), "geologica-" + FILES[weight] + ".ttf");
            } catch (RuntimeException e) {
                CrashLog.record(e);
                FACES[weight] = weight == BOLD ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT;
            }
        }
        return FACES[weight];
    }

    /** For Activity.onCreateView: a layout's texts in that font, by their textStyle, or fontFamily sans-serif-light. Any
     *  other fontFamily stands. null for all else. */
    static View text(String name, Context c, AttributeSet a) {
        TextView t = "TextView".equals(name) ? new TextView(c, a) : "EditText".equals(name) ? new EditText(c, a) : null;
        if (t == null) return null;
        String family = a.getAttributeValue("http://schemas.android.com/apk/res/android", "fontFamily");
        boolean light = "sans-serif-light".equals(family);
        if (family == null || light) {
            Typeface had = t.getTypeface();
            t.setTypeface(face(c, light ? LIGHT : had != null && had.isBold() ? BOLD : REGULAR));
        }
        return t;
    }

    /** Behind an icon that has no picture of its own: corners 27% of its width. */
    static Bevel plate(Context c, int width) {
        return new Bevel(c, Math.round(width * 0.27f / c.getResources().getDisplayMetrics().density))
                .dress(R.color.icon_top, R.color.icon_bottom, R.color.icon_edge_top, R.color.icon_edge_bottom);
    }

    /** What stands on the page: rows that belong together, a card of the Store, a pull area of the drawer, a storage. */
    static Bevel card(Context c) {
        return card(c, CARD);
    }

    static Bevel card(Context c, int radius) {
        return new Bevel(c, radius).dress(R.color.card_top, R.color.card_bottom, R.color.card_edge_top, R.color.card_edge_bottom);
    }

    static Bevel popup(Context c, int radius) {
        return new Bevel(c, radius).dress(R.color.popup_top, R.color.popup_bottom, R.color.popup_edge, R.color.popup_edge);
    }

    /** Nothing, and a light while it is pressed: a menu's line, a tile of the drawer, a name of a switch, the X. */
    static Drawable touch(Context c, int radius) {
        GradientDrawable on = new GradientDrawable();
        on.setColor(c.getResources().getColor(R.color.row_press));
        on.setCornerRadius(radius * c.getResources().getDisplayMetrics().density);
        StateListDrawable d = new StateListDrawable();
        d.addState(new int[] {android.R.attr.state_pressed}, on);
        d.addState(new int[0], new ColorDrawable(0));
        return d;
    }

    /** A word or two on a ground of its own colour; "" for none. */
    static void pill(TextView t, CharSequence text, int color) {
        Context c = t.getContext();
        t.setBackgroundDrawable(tag(c, color));
        t.setTextColor(c.getResources().getColor(color));
        t.setTypeface(face(c, MEDIUM));
        Ui.say(t, text);
    }

    /** The two tags of a package in the Store, in `in`. ours: null when it is not known whose it is. */
    static void tags(View in, Boolean ours, boolean livepatch) {
        Context c = in.getContext();
        boolean own = Boolean.TRUE.equals(ours);
        pill((TextView) in.findViewById(R.id.tag_ours), ours == null ? "" : c.getString(own ? R.string.app_name : R.string.community),
                own ? R.color.ours : R.color.sub);
        pill((TextView) in.findViewById(R.id.tag_livepatch), livepatch ? c.getString(R.string.livepatch) : "", R.color.livepatch);
    }

    /** That ground: the colour itself, see-through; by day a light plate with an edge of it. */
    static Bevel tag(Context c, int color) {
        Resources r = c.getResources();
        int ink = r.getColor(color) & 0xFFFFFF, top = r.getColor(R.color.tag_top);
        boolean plate = top >>> 24 != 0;
        Bevel b = new Bevel(c, ROUND);
        b.paint(plate ? top : ink | 0x24000000, plate ? r.getColor(R.color.tag_bottom) : ink | 0x24000000,
                plate ? ink | 0x33000000 : 0, plate ? ink | 0x61000000 : 0);
        return b;
    }

    private static Shader down(Rect b, int top, int bottom) {
        return new LinearGradient(0, b.top, 0, b.bottom, top, bottom, Shader.TileMode.CLAMP);
    }

    /** From a, at k 0, to b, at 1. */
    static int mix(int a, int b, float k) {
        int c = 0;
        for (int s = 0; s < 32; s += 8) c |= Math.round((a >>> s & 255) * (1 - k) + (b >>> s & 255) * k) << s;
        return c;
    }

    /** What never changes its look but while it is pressed. */
    private abstract static class Surface extends Drawable {
        final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), edge = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        final float dp;
        boolean pressed;

        Surface(Context c) {
            dp = c.getResources().getDisplayMetrics().density;
            edge.setStyle(Paint.Style.STROKE);
            edge.setStrokeWidth(dp);
        }

        @Override
        public boolean isStateful() {
            return true;
        }

        @Override
        protected boolean onStateChange(int[] state) {
            boolean now = false;
            for (int s : state) now |= s == android.R.attr.state_pressed;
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

    /** A surface: a top to bottom gradient and an outline that is one too. A list's rows are each a piece of one card. */
    static final class Bevel extends Surface {
        private final Resources res;
        private final float radius;
        private final int press, rowPress, line, accent;
        private int top, bottom, edgeTop, edgeBottom, shadow, side, below, pad;
        private boolean row, first = true, last = true, chosen;

        /** radius in dp, or ROUND. */
        Bevel(Context c, int radius) {
            super(c);
            res = c.getResources();
            this.radius = radius * dp;
            press = res.getColor(R.color.press);
            rowPress = res.getColor(R.color.row_press);
            line = res.getColor(R.color.line);
            accent = res.getColor(R.color.accent);
        }

        /** Colour resources. */
        Bevel dress(int top, int bottom, int edgeTop, int edgeBottom) {
            return paint(res.getColor(top), res.getColor(bottom), res.getColor(edgeTop), res.getColor(edgeBottom));
        }

        Bevel paint(int top, int bottom, int edgeTop, int edgeBottom) {
            if (top == this.top && bottom == this.bottom && edgeTop == this.edgeTop && edgeBottom == this.edgeBottom) return this;
            this.top = top;
            this.bottom = bottom;
            this.edgeTop = edgeTop;
            this.edgeBottom = edgeBottom;
            onBoundsChange(getBounds());
            invalidateSelf();
            return this;
        }

        /** Of a list, whose rows are as wide as it is: px free at both sides and under it. */
        Bevel room(int side, int below) {
            row = true;
            this.side = side;
            this.below = below;
            onBoundsChange(getBounds());
            return this;
        }

        /** Whether the card starts and ends with this row: only there it has corners. */
        Bevel part(boolean first, boolean last) {
            if (this.first == first && this.last == last) return this;
            this.first = first;
            this.last = last;
            onBoundsChange(getBounds());
            invalidateSelf();
            return this;
        }

        /** A window behind it keeps px free inside it. */
        Bevel padding(int px) {
            pad = px;
            return this;
        }

        @Override
        public boolean getPadding(Rect p) {
            p.set(pad, pad, pad, pad);
            return pad > 0;
        }

        /** For one over a picture: a shadow. Android 4.4 draws it only in a software layer. */
        void standOut(int shadow) {
            this.shadow = shadow;
        }

        /** The one in use, of cards to pick from: framed. */
        void chosen(boolean v) {
            if (chosen == v) return;
            chosen = v;
            invalidateSelf();
        }

        @Override
        protected void onBoundsChange(Rect b) {
            if (b.isEmpty()) return;
            int mid = mix(top, bottom, 0.5f), a = first ? top : mid, z = last ? bottom : mid;
            fill.setShader(down(b, a, z));
            mid = mix(edgeTop, edgeBottom, 0.5f);
            a = first ? edgeTop : mid;
            z = last ? edgeBottom : mid;
            edge.setShader((a | z) >>> 24 == 0 ? null : down(b, a, z));
        }

        @Override
        public void draw(Canvas c) {
            Rect b = getBounds();
            boolean piece = !first || !last;
            float in = dp / 2, over = CARD * 2 * dp, foot = b.bottom - below;
            r.set(b.left + side, first ? b.top : b.top - over, b.right - side, last ? foot : foot + over);
            float round = Math.min(radius < 0 ? r.height() : radius, Math.min(r.width(), r.height()) / 2);
            if (piece) {
                c.save();
                c.clipRect(b);
            }
            if (shadow != 0) fill.setShadowLayer(9 * dp, 0, 2 * dp, shadow);
            c.drawRoundRect(r, round, round, fill);
            if (pressed) tint(c, round, row ? rowPress : press);
            r.inset(in, in);
            if (chosen || edge.getShader() != null) {
                Shader had = edge.getShader();
                if (chosen) {
                    edge.setShader(null);
                    edge.setColor(accent);
                    edge.setStrokeWidth(1.5f * dp);
                }
                c.drawRoundRect(r, round - in, round - in, edge);
                if (chosen) {
                    edge.setShader(had);
                    edge.setColor(0xFF000000);
                    edge.setStrokeWidth(dp);
                }
            }
            if (!first) {
                Shader had = fill.getShader();
                fill.setShader(null);
                fill.setColor(line);
                c.drawRect(b.left + side + 18 * dp, b.top, b.right - side - 18 * dp, b.top + dp, fill);
                fill.setColor(0xFF000000);
                fill.setShader(had);
            }
            if (piece) c.restore();
        }

        private void tint(Canvas c, float round, int color) {
            Shader had = fill.getShader();
            fill.clearShadowLayer();
            fill.setShader(null);
            fill.setColor(color);
            c.drawRoundRect(r, round, round, fill);
            fill.setColor(0xFF000000);
            fill.setShader(had);
        }
    }

    /** Behind a section's name. The selected one: a capsule lit from its left end, whose light and outline are gone
     *  before its right one. */
    static final class Lit extends Surface {
        /** Where its light ends once it has spread, in widths of the capsule, and how long its soft end is. */
        private static final float FULL = 1.34f, SOFT = 0.34f;
        private static final float[] STOPS = {0, 0.2f, 0.4f, 0.58f, 0.8f, 1};
        private final int[] ground, outline;
        private final int spot, press;
        private final Paint pool = new Paint(Paint.ANTI_ALIAS_FLAG);
        /** How bright it is, how far the light has spread, and how bright the outline is, each 0 to 1. */
        private float on, reach, rim;

        Lit(Context c) {
            super(c);
            Resources res = c.getResources();
            int far = res.getColor(R.color.lit_far), end = res.getColor(R.color.lit_edge_far);
            ground = new int[] {res.getColor(R.color.lit), far, far & 0xFFFFFF};
            outline = new int[] {res.getColor(R.color.lit_edge), res.getColor(R.color.lit_edge_near), end, end & 0xFFFFFF};
            spot = res.getColor(R.color.lit_spot);
            press = res.getColor(R.color.row_press);
        }

        /** False when it looks like that already. */
        boolean on(float on, float reach, float rim) {
            if (on == this.on && reach == this.reach && rim == this.rim) return false;
            this.on = on;
            this.reach = reach;
            this.rim = rim;
            spread();
            invalidateSelf();
            return true;
        }

        /** The ground's colours, each as far as the light has come to it. */
        private void spread() {
            if (r.isEmpty()) return;
            int[] now = new int[STOPS.length];
            for (int i = 0; i < now.length; i++) {
                float at = STOPS[i], seen = Math.max(0, Math.min(1, (reach * FULL - at) / SOFT));
                int c = at < 0.58f ? mix(ground[0], ground[1], at / 0.58f) : mix(ground[1], ground[2], (at - 0.58f) / 0.42f);
                now[i] = mix(c & 0xFFFFFF, c, seen);
            }
            fill.setShader(new LinearGradient(r.left, 0, r.right, 0, now, STOPS, Shader.TileMode.CLAMP));
        }

        @Override
        protected void onBoundsChange(Rect b) {
            if (b.isEmpty()) return;
            r.set(b.left + 7 * dp, b.top + 2 * dp, b.right - 8 * dp, b.bottom - 2 * dp);
            spread();
            edge.setShader(new LinearGradient(r.left, 0, r.right, 0, outline, new float[] {0, 0.18f, 0.5f, 0.83f}, Shader.TileMode.CLAMP));
            pool.setShader(oval(r.left + 24 * dp, r.centerY(), 82 * dp, 54 * dp, spot));
        }

        @Override
        public void draw(Canvas c) {
            float round = r.height() / 2, in = dp / 2;
            if (on > 0 || rim > 0) {
                int a = Math.round(255 * on);
                fill.setAlpha(a);
                c.drawRoundRect(r, round, round, fill);
                fill.setAlpha(255);
                pool.setAlpha(Math.round(a * Math.min(1, reach * 2)));
                c.drawRoundRect(r, round, round, pool);
                edge.setAlpha(Math.round(255 * rim));
                r.inset(in, in);
                c.drawRoundRect(r, round - in, round - in, edge);
                r.inset(-in, -in);
            } else if (pressed) {
                Shader had = fill.getShader();
                fill.setShader(null);
                fill.setColor(press);
                c.drawRoundRect(r, round, round, fill);
                fill.setColor(0xFF000000);
                fill.setShader(had);
            }
        }
    }

    /** color in the middle, and gone at rx, ry from it. */
    private static Shader oval(float x, float y, float rx, float ry, int color) {
        Shader s = new RadialGradient(0, 0, 1, color, color & 0xFFFFFF, Shader.TileMode.CLAMP);
        Matrix m = new Matrix();
        m.setScale(rx, ry);
        m.postTranslate(x, y);
        s.setLocalMatrix(m);
        return s;
    }

    /** Behind a whole page: its colour, and a light that falls on it from over the right half. */
    static final class Ground extends Drawable {
        private final Paint p = new Paint(Paint.DITHER_FLAG);
        private final int color, glow;
        private final float dp;

        Ground(Context c) {
            color = c.getResources().getColor(R.color.bg);
            glow = c.getResources().getColor(R.color.glow);
            dp = c.getResources().getDisplayMetrics().density;
        }

        @Override
        protected void onBoundsChange(Rect b) {
            if (!b.isEmpty()) p.setShader(oval(b.left + b.width() * 0.66f, b.top - 136 * dp, b.width() * 0.6f, 400 * dp, glow));
        }

        @Override
        public void draw(Canvas c) {
            Rect b = getBounds();
            c.drawColor(color);
            c.drawRect(b.left, b.top, b.right, b.top + 264 * dp, p);
        }

        @Override
        public void setAlpha(int a) {
        }

        @Override
        public void setColorFilter(ColorFilter f) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }
}
