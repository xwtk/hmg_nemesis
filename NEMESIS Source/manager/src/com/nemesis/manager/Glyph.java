package com.nemesis.manager;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ReplacementSpan;

/**
 * The Manager's line icons, drawn on a 24x24 grid: sharp at any size and in any colour. As an image
 * (this class) or inside a text (text()), where an icon takes the text's own colour.
 *
 * A shape is a list of commands: M x y, L x y (more points may follow), Z closes, O cx cy r is a
 * circle, A cx cy r start sweep an arc in degrees, R left top right bottom a rectangle, C x y x y x y a curve
 * with its two control points first.
 */
final class Glyph extends Drawable {
    /** The sections, in their order (Page.NAMES). */
    static final String[] SECTIONS = {
            "M 12 3.5 L 20 7.8 20 16.2 12 20.5 4 16.2 4 7.8 Z M 4.2 7.9 L 12 12.2 19.8 7.9 M 12 12.2 L 12 20.4",
            "M 5.5 8.5 L 18.5 8.5 17.5 20 6.5 20 Z M 8.8 11 L 8.8 7.2 A 12 7.2 3.2 180 180 M 15.2 7.2 L 15.2 11",
            "M 3 12 L 7.2 12 9.8 5 14.2 19 16.8 12 21 12",
            "M 5 6.5 C 5 4.8 8.1 3.5 12 3.5 C 15.9 3.5 19 4.8 19 6.5 C 19 8.2 15.9 9.5 12 9.5 C 8.1 9.5 5 8.2 5 6.5 Z"
                    + " M 5 6.5 L 5 17.5 C 5 19.2 8.1 20.5 12 20.5 C 15.9 20.5 19 19.2 19 17.5 L 19 6.5"
                    + " M 5 12 C 5 13.7 8.1 15 12 15 C 15.9 15 19 13.7 19 12",
            "M 5 6.5 L 19 6.5 M 5 12 L 19 12 M 5 17.5 L 13 17.5",
            "M 4 7.5 L 13 7.5 M 18 7.5 L 20 7.5 O 15.5 7.5 2.5 M 4 16.5 L 6 16.5 M 11 16.5 L 20 16.5 O 8.5 16.5 2.5",
            "M 8.5 7 L 3.5 12 8.5 17 M 15.5 7 L 20.5 12 15.5 17 M 13.5 4.5 L 10.5 19.5",
            "O 12 12 8.5 M 12 11 L 12 16.5 M 12 7.5 L 12 7.8"};
    static final String INFO = SECTIONS[Page.ABOUT];
    static final String RETURN = "M 19 12 L 5 12 M 11 6 L 5 12 11 18";
    static final String BACK = "M 15 4.5 L 7.5 12 15 19.5";
    static final String NEXT = "M 9 4.5 L 16.5 12 9 19.5";
    static final String MORE = "M 9.5 6 L 15.5 12 9.5 18";
    static final String UP = "M 6 14.5 L 12 8.5 18 14.5";
    static final String DOWN = "M 6 9.5 L 12 15.5 18 9.5";
    static final String END = "M 12 4.5 L 12 19 M 5.5 12.5 L 12 19 18.5 12.5";
    static final String CLOSE = "M 6.5 6.5 L 17.5 17.5 M 17.5 6.5 L 6.5 17.5";
    static final String LESS = "M 5.5 12 L 18.5 12";
    static final String PLUS = LESS + " M 12 5.5 L 12 18.5";
    static final String CHECK = "M 5 12.5 L 9.5 17 19 7.5";
    static final String SEARCH = "O 10.5 10.5 6 M 15 15 L 20 20";
    static final String GET = "M 12 4 L 12 15 M 7.5 10.5 L 12 15 16.5 10.5 M 5 20 L 19 20";
    static final String REFRESH = "A 12 12 7.5 0 315 M 19.5 4 L 19.5 8.5 15 8.5";
    static final String SORT = "M 7.5 4.5 L 7.5 19.5 M 4.5 16.5 L 7.5 19.5 10.5 16.5"
            + " M 13.5 6.5 L 20 6.5 M 13.5 11.5 L 18 11.5 M 13.5 16.5 L 16 16.5";
    static final String MENU = "M 4 6.5 L 20 6.5 M 4 12 L 20 12 M 4 17.5 L 20 17.5";
    static final String WARN = "M 12 3.5 L 21.5 20 2.5 20 Z M 12 10 L 12 14.5 M 12 17.2 L 12 17.5";
    static final String USB = "M 12 18.7 L 12 4.5 M 9.6 7 L 12 4.5 14.4 7 M 12 15.5 L 7.5 12.9 7.5 10.4"
            + " M 12 12.5 L 16.5 9.9 16.5 8.1 O 12 20 1.3 R 6.4 8.2 8.6 10.4 O 16.5 7 1.1";
    static final String APP = "R 4 4 10 10 R 14 4 20 10 R 4 14 10 20 R 14 14 20 20";
    static final String THUMB_UP = "R 3.5 10.5 7.5 20 M 7.5 11 L 11 4 12.8 4 13.7 5.3 12.8 9.5 19 9.5 20.5 11.3 19 18.6"
            + " 17.3 20 7.5 20";
    static final String THUMB_DOWN = "R 3.5 4 7.5 13.5 M 7.5 13 L 11 20 12.8 20 13.7 18.7 12.8 14.5 19 14.5 20.5 12.7"
            + " 19 5.4 17.3 4 7.5 4";
    static final String GEAR = gear();

    private final Path path;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int size;

    /** size in dp, of the whole grid. */
    Glyph(Context c, String shape, int size, int color, float stroke) {
        this.size = Ui.dp(c, size);
        path = parse(shape, this.size);
        pen(paint, stroke * this.size / 24);
        paint.setColor(color);
    }

    /** shape, size dp wide, before t; t may be "". */
    static CharSequence text(Context c, String shape, int size, CharSequence t) {
        return mix(c, shape, size, t, true);
    }

    /** The same, after t. */
    static CharSequence after(Context c, CharSequence t, String shape, int size) {
        return mix(c, shape, size, t, false);
    }

    private static CharSequence mix(Context c, String shape, int size, CharSequence t, boolean first) {
        // t may hold another icon already
        SpannableStringBuilder s = new SpannableStringBuilder(t).insert(first ? 0 : t.length(), "\u00a0");
        int at = first ? 0 : t.length();
        s.setSpan(new InText(c, shape, size, t.length() == 0 ? 0 : first ? 1 : -1), at, at + 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    /** t, and how many wait there, as on the sections. */
    static CharSequence badge(Context c, String t, int n) {
        if (n == 0) return t;
        SpannableString s = new SpannableString(t + " ");
        s.setSpan(new Count(c, String.valueOf(n)), t.length(), t.length() + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    private static void pen(Paint p, float width) {
        p.setStrokeWidth(width);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    /** At its final size: KitKat's GPU path would blur one that the canvas scales up. */
    private static Path parse(String shape, int px) {
        Path p = new Path();
        String[] t = shape.split(" ");
        char cmd = 0;
        for (int i = 0; i < t.length; ) {
            if (Character.isLetter(t[i].charAt(0))) {
                cmd = t[i++].charAt(0);
                if (cmd == 'Z') {
                    p.close();
                    continue;
                }
            }
            float a = f(t[i++]), b = f(t[i++]);
            if (cmd == 'M') p.moveTo(a, b);
            else if (cmd == 'L') p.lineTo(a, b);
            else if (cmd == 'O') p.addCircle(a, b, f(t[i++]), Path.Direction.CW);
            else if (cmd == 'R') p.addRoundRect(new RectF(a, b, f(t[i++]), f(t[i++])), 1, 1, Path.Direction.CW);
            else if (cmd == 'C') p.cubicTo(a, b, f(t[i++]), f(t[i++]), f(t[i++]), f(t[i++]));
            else if (cmd == 'A') {
                float r = f(t[i++]), start = f(t[i++]), sweep = f(t[i++]);
                p.addArc(new RectF(a - r, b - r, a + r, b + r), start, sweep);
            }
        }
        Matrix m = new Matrix();
        m.setScale(px / 24f, px / 24f);
        p.transform(m);
        return p;
    }

    private static float f(String s) {
        return Float.parseFloat(s);
    }

    /** Eight teeth around a hub. */
    private static String gear() {
        StringBuilder sb = new StringBuilder();
        double step = Math.PI / 4;
        double[][] tooth = {{7, -0.3}, {9.2, -0.16}, {9.2, 0.16}, {7, 0.3}};
        for (int k = 0; k < 8; k++)
            for (double[] p : tooth) {
                double a = k * step - Math.PI / 2 + p[1] * step;
                sb.append(sb.length() == 0 ? "M " : sb.indexOf("L") < 0 ? " L " : " ")
                        .append((float) (12 + p[0] * Math.cos(a))).append(' ').append((float) (12 + p[0] * Math.sin(a)));
            }
        return sb.append(" Z O 12 12 3").toString();
    }

    void color(int c) {
        paint.setColor(c);
        invalidateSelf();
    }

    @Override
    public void draw(Canvas c) {
        Rect b = getBounds();
        c.save();
        c.translate(b.exactCenterX() - size / 2f, b.exactCenterY() - size / 2f);
        c.drawPath(path, paint);
        c.restore();
    }

    @Override
    public int getIntrinsicWidth() {
        return size;
    }

    @Override
    public int getIntrinsicHeight() {
        return size;
    }

    @Override
    public void setAlpha(int a) {
        paint.setAlpha(a);
    }

    @Override
    public void setColorFilter(ColorFilter f) {
        paint.setColorFilter(f);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    private static final class Count extends ReplacementSpan {
        private static final int SIZE = 22;
        private final String text;
        private final Context of;
        private final float dp;

        Count(Context c, String text) {
            this.text = text;
            of = c;
            dp = c.getResources().getDisplayMetrics().density;
        }

        @Override
        public int getSize(Paint p, CharSequence t, int start, int end, Paint.FontMetricsInt fm) {
            if (fm != null) p.getFontMetricsInt(fm);
            return Math.round((8 + Badge.width(text, SIZE)) * dp);
        }

        @Override
        public void draw(Canvas c, CharSequence t, int start, int end, float x, int top, int y, int bottom, Paint p) {
            // Level with the capitals beside it
            Rect cap = new Rect();
            p.getTextBounds("H", 0, 1, cap);
            Badge.draw(c, text, x + (8 + Badge.width(text, SIZE) / 2f) * dp, y + cap.exactCenterY(), SIZE, of, Badge.UPDATE, false);
        }
    }

    private static final class InText extends ReplacementSpan {
        private final Path path;
        private final int size, gap;
        /** 1: the text follows, -1: it comes first, 0: there is none. */
        private final int side;

        InText(Context c, String shape, int size, int side) {
            this.size = Ui.dp(c, size);
            path = parse(shape, this.size);
            this.side = side;
            gap = side == 0 ? 0 : Ui.dp(c, 8);
        }

        @Override
        public int getSize(Paint p, CharSequence t, int start, int end, Paint.FontMetricsInt fm) {
            if (fm != null) p.getFontMetricsInt(fm);
            return size + gap;
        }

        @Override
        public void draw(Canvas c, CharSequence t, int start, int end, float x, int top, int y, int bottom, Paint p) {
            Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
            pen(line, size / 12f);
            line.setColor(p.getColor());
            Paint.FontMetrics fm = p.getFontMetrics();
            c.save();
            c.translate(x + (side < 0 ? gap : 0), y + (fm.ascent + fm.descent) / 2 - size / 2f);
            c.drawPath(path, line);
            c.restore();
        }
    }
}
