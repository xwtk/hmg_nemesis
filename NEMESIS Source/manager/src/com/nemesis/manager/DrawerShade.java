package com.nemesis.manager;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** The drawer's window: the dimmed screen and a card of home tiles that slides out of the edge.
 *  "pull" is how far the card is out, 0 to height(). */
final class DrawerShade extends FrameLayout {
    interface Host {
        void open(String id);

        void settings();

        void closed();

        void opened();

        void touched();

        /** The card moved: px out of the edge. */
        void pulled(float px);
    }

    private static final int CARD = 0xF51A1D1E, LINE = 0xFF3A4347, MUTED = 0xFF62797F;
    /** The gear: a shade darker than the card, flat, its cog the grey of the Manager's glyphs
     *  (co_btn_close_nor, ic_refresh); pressed, blue with a black cog as co_btn_close_push. */
    private static final int GEAR = 0xFF15181A, GEAR_PUSH = 0xFF44A3BE, GLYPH = 0xFFB6C1C8;
    /** MainActivity.iconCell at three quarters (153x125 dp, PLATE_H), and 13 dp more below the plate
     *  behind the icon, so the label clears it. TRIM dp of the image's empty top are cut off, so the
     *  plates sit closer under the title. */
    static final int TILE_W = 153, PLATE_H = 125, TRIM = 10, TILE_H = 138 - TRIM;
    private static final int CARD_MIN_DP = 560, CARD_MAX_DP = 1000;
    /** dp a card keeps from the screen's side: in the left or right area, and when it is as wide as the
     *  screen allows. */
    private static final int SIDE = 24;
    /** sp: a label in a TILE_W column, and the least it is made to fit a narrower one. */
    private static final float LABEL_SP = 19, LABEL_MIN_SP = 14;
    private static final float FLING_DP = 500;
    private static final float SCRIM = 0.55f;

    private final Host host;
    private final View scrim;
    private final LinearLayout card;
    private final FrameLayout top;
    private final LinearLayout row;
    private final TextView empty;
    private final View handle;
    private final GradientDrawable bg;
    private final int slop;
    private final float density;
    private boolean bottom;
    private float pull;
    private ValueAnimator anim;
    private boolean dragging, down;
    private float downY, startPull;
    private VelocityTracker vt;

    DrawerShade(Context c, Host h) {
        super(c);
        host = h;
        density = c.getResources().getDisplayMetrics().density;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        // Without an offscreen layer per frame for its alpha: it is the whole screen.
        scrim = new View(c) {
            @Override
            public boolean hasOverlappingRendering() {
                return false;
            }
        };
        scrim.setBackgroundColor(Color.BLACK);
        scrim.setAlpha(0f);
        addView(scrim, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setStroke(Math.max(1, (int) density), LINE);
        card.setBackgroundDrawable(bg);
        card.setClickable(true);

        top = new FrameLayout(c);
        TextView title = new TextView(c);
        title.setText(R.string.title);
        title.setTextColor(MUTED);
        title.setTextSize(20);
        // bold in the theme's own font, as the Manager's title bar (textStyle bold)
        title.setTypeface(android.graphics.Typeface.create(title.getTypeface(), android.graphics.Typeface.BOLD));
        title.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        title.setPadding(Ui.dp(c, 8), 0, 0, 0);
        top.addView(title, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        FrameLayout gear = new FrameLayout(c);
        // A tile's plate wide (52 dp) and 40 dp high, at the right of a 68x48 dp touch area
        gear.setBackgroundDrawable(new InsetDrawable(pressed(round(c, GEAR_PUSH), round(c, GEAR)),
                Ui.dp(c, 16), Ui.dp(c, 4), 0, Ui.dp(c, 4)));
        gear.setClickable(true);
        gear.setContentDescription(c.getString(R.string.settings));
        // The home tile's cog in the glyph's one color, not its own blue. On the view: KitKat's
        // StateListDrawable clears its images' own color filters.
        ImageView cog = new ImageView(c) {
            @Override
            protected void drawableStateChanged() {
                super.drawableStateChanged();
                setColorFilter(pressedIn(getDrawableState()) ? Color.BLACK : GLYPH, PorterDuff.Mode.SRC_IN);
            }
        };
        cog.setImageResource(R.drawable.ic_home_settings);
        cog.setColorFilter(GLYPH, PorterDuff.Mode.SRC_IN);
        cog.setScaleType(ImageView.ScaleType.FIT_CENTER);
        cog.setDuplicateParentStateEnabled(true);
        LayoutParams cl = new LayoutParams(Ui.dp(c, 30), Ui.dp(c, 30), Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        cl.rightMargin = Ui.dp(c, 11);
        gear.addView(cog, cl);
        gear.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                host.settings();
            }
        });
        top.addView(gear, new LayoutParams(Ui.dp(c, 68), Ui.dp(c, 48), Gravity.RIGHT | Gravity.CENTER_VERTICAL));

        row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);

        empty = new TextView(c);
        empty.setText(R.string.loading);
        empty.setTextColor(MUTED);
        empty.setTextSize(20);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(Ui.dp(c, 16), Ui.dp(c, 24), Ui.dp(c, 16), Ui.dp(c, 28));

        handle = new View(c);
        GradientDrawable hd = new GradientDrawable();
        hd.setColor(LINE);
        hd.setCornerRadius(Ui.dp(c, 3));
        handle.setBackgroundDrawable(hd);

        arrange();
        addView(card, new LayoutParams(Ui.dp(c, CARD_MIN_DP), LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        setPull(0);
    }

    /** The handle on the side away from the edge, and the corners rounded there. */
    private void arrange() {
        Context c = getContext();
        card.removeAllViews();
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(Ui.dp(c, 56), Ui.dp(c, 5));
        hl.gravity = Gravity.CENTER_HORIZONTAL;
        if (bottom) {
            hl.bottomMargin = Ui.dp(c, 2);
            card.addView(handle, hl);
        }
        // The gear's 48 dp
        card.addView(top, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(c, 48)));
        card.addView(row, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        card.addView(empty, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        if (!bottom) {
            hl.topMargin = Ui.dp(c, 6);
            card.addView(handle, hl);
        }
        float r = Ui.dp(c, 8);
        bg.setCornerRadii(bottom ? new float[] {r, r, r, r, 0, 0, 0, 0} : new float[] {0, 0, 0, 0, r, r, r, r});
        if (bottom) card.setPadding(Ui.dp(c, 16), Ui.dp(c, 8), Ui.dp(c, 16), Ui.dp(c, 6));
        else card.setPadding(Ui.dp(c, 16), Ui.dp(c, 6), Ui.dp(c, 16), Ui.dp(c, 10));
    }

    /** on while pressed, else off. */
    private static Drawable pressed(Drawable on, Drawable off) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[] {android.R.attr.state_pressed}, on);
        s.addState(new int[0], off);
        return s;
    }

    /** The card's corners. */
    private static Drawable round(Context c, int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(Ui.dp(c, 8));
        return d;
    }

    private static boolean pressedIn(int[] state) {
        for (int s : state) if (s == android.R.attr.state_pressed) return true;
        return false;
    }

    boolean bottom() {
        return bottom;
    }

    /** pkgs as Stubs.packages gives them; with none, the card says emptyText. */
    void fill(List<String[]> pkgs, int emptyText, String area, boolean isBottom) {
        Context c = getContext();
        if (isBottom != bottom) {
            bottom = isBottom;
            arrange();
        }
        row.removeAllViews();
        // Six tiles are wider than an 8-inch unit's screen (853 dp): there the columns narrow to fit, and
        // the labels shrink until they wrap as on a wide screen. The plates keep their size.
        float screen = c.getResources().getDisplayMetrics().widthPixels / density;
        int tileW = pkgs.isEmpty() ? TILE_W : Math.min(TILE_W, (int) ((screen - 2 * SIDE - 32) / pkgs.size()));
        float labelSp = tileW < TILE_W ? fitLabels(pkgs, tileW) : LABEL_SP;
        for (String[] p : pkgs) {
            row.addView(tile(p, tileW, labelSp), new LinearLayout.LayoutParams(Ui.dp(c, tileW), Ui.dp(c, TILE_H)));
        }
        empty.setText(emptyText);
        empty.setVisibility(pkgs.isEmpty() ? VISIBLE : GONE);
        row.setVisibility(pkgs.isEmpty() ? GONE : VISIBLE);
        int w = Math.max(CARD_MIN_DP, Math.min(CARD_MAX_DP, pkgs.size() * tileW + 32));
        LayoutParams lp = (LayoutParams) card.getLayoutParams();
        lp.width = Ui.dp(c, w);
        lp.gravity = (bottom ? Gravity.BOTTOM : Gravity.TOP)
                | ("left".equals(area) ? Gravity.LEFT : "right".equals(area) ? Gravity.RIGHT : Gravity.CENTER_HORIZONTAL);
        lp.leftMargin = "left".equals(area) ? Ui.dp(c, SIDE) : 0;
        lp.rightMargin = "right".equals(area) ? Ui.dp(c, SIDE) : 0;
        card.setLayoutParams(lp);
        setPull(pull);
    }

    /** sp: the largest, down to LABEL_MIN_SP, at which no label takes more lines in a w dp column than in a
     *  TILE_W one at LABEL_SP, so none loses a word it shows on a wide screen. A label longer than its two
     *  lines there is cut off there too, so it is left out: it would take every label down to the least. */
    private float fitLabels(List<String[]> pkgs, int w) {
        TextPaint tp = new TextPaint(new TextView(getContext()).getPaint());
        float sp = LABEL_SP;
        for (; sp > LABEL_MIN_SP; sp -= 0.5f) {
            boolean fits = true;
            for (String[] p : pkgs) {
                int wide = lines(tp, p[1], LABEL_SP, TILE_W);
                if (wide <= 2 && lines(tp, p[1], sp, w) > wide) fits = false;
            }
            if (fits) break;
        }
        return sp;
    }

    /** text's lines as a tile's label: sp, in a w dp column less its 4 dp each side. */
    private int lines(TextPaint tp, String text, float sp, int w) {
        Context c = getContext();
        tp.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, c.getResources().getDisplayMetrics()));
        int px = Ui.dp(c, w) - 2 * Ui.dp(c, 4);
        return new StaticLayout(text, tp, Math.max(1, px), Layout.Alignment.ALIGN_NORMAL, 1, 0, false).getLineCount();
    }

    /** A tile w dp wide, its label labelSp. */
    private View tile(final String[] p, int w, float labelSp) {
        Context c = getContext();
        FrameLayout t = new FrameLayout(c);
        // The home tile's image (its plate ends 79 dp down it) PLATE_H high, so the plate stays square, from
        // TRIM above the tile (empty there, so nothing is lost); pressed still lights it. The inset is not
        // padding: that would clip the label's foot. In a narrower column the image stays TILE_W wide, its
        // empty sides cut off, so the plate keeps its size.
        int cut = Ui.dp(c, TILE_W) - Ui.dp(c, w);
        t.setBackgroundDrawable(new InsetDrawable(c.getResources().getDrawable(R.drawable.home_tile),
                -cut / 2, -Ui.dp(c, TRIM), cut / 2 - cut, Ui.dp(c, TILE_H + TRIM - PLATE_H)));
        t.setPadding(0, 0, 0, 0);
        t.setClickable(true);
        t.setContentDescription(p[1]);
        ImageView icon = new ImageView(c);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Icons.set(icon, p[2]);
        LayoutParams ip = new LayoutParams(Ui.dp(c, 50), Ui.dp(c, 50), Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        ip.topMargin = Ui.dp(c, 25 - TRIM);
        t.addView(icon, ip);
        TextView label = new TextView(c);
        label.setText(p[1]);
        label.setTextSize(labelSp);
        label.setTextColor(Color.WHITE);
        label.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        label.setMaxLines(2);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setIncludeFontPadding(false);
        label.setLineSpacing(-Ui.dp(c, 2), 1);
        label.setPadding(Ui.dp(c, 4), 0, Ui.dp(c, 4), 0);
        // 8 dp below the plate, with the home label's room for two lines (51 dp) to the tile's foot.
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, Ui.dp(c, TILE_H + TRIM - 87), Gravity.TOP);
        lp.topMargin = Ui.dp(c, 87 - TRIM);
        t.addView(label, lp);
        t.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                host.open(p[0]);
            }
        });
        return t;
    }

    /** Before the first layout, a guess. */
    float height() {
        int h = card.getHeight();
        return h > 0 ? h : 200 * density;
    }

    private void setPull(float p) {
        float h = height();
        pull = Math.max(0, Math.min(h, p));
        card.setTranslationY(bottom ? h - pull : pull - h);
        scrim.setAlpha(SCRIM * pull / h);
        host.pulled(pull);
    }

    void dragTo(float d) {
        stop();
        setPull(d);
    }

    void release(float v) {
        settle(decide(v));
    }

    private boolean decide(float v) {
        float fling = FLING_DP * density;
        if (v > fling) return true;
        if (v < -fling) return false;
        return pull > height() * 0.4f;
    }

    void closeNow() {
        settle(false);
    }

    /** No animation: the screen went off, the system closed its dialogs, or the edge changed. */
    void snapClosed() {
        stop();
        setPull(0);
        host.closed();
    }

    private void stop() {
        if (anim == null) return;
        ValueAnimator a = anim;
        anim = null;
        a.cancel();
    }

    private void settle(final boolean open) {
        stop();
        float to = open ? height() : 0;
        float dist = Math.abs(to - pull);
        if (dist < 1) {
            setPull(to);
            if (open) host.opened();
            else host.closed();
            return;
        }
        final ValueAnimator a = ValueAnimator.ofFloat(pull, to);
        a.setDuration((long) Math.max(110, Math.min(260, 260 * dist / height())));
        a.setInterpolator(new DecelerateInterpolator(1.6f));
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator v) {
                if (anim == a) setPull((Float) v.getAnimatedValue());
            }
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator x) {
                if (anim != a) return;
                anim = null;
                if (open) host.opened();
                else host.closed();
            }
        });
        anim = a;
        a.start();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getActionMasked() != MotionEvent.ACTION_MOVE) host.touched();
        return super.dispatchTouchEvent(e);
    }

    private boolean onCard(MotionEvent e) {
        float y = e.getY(), t = card.getTranslationY();
        boolean inY = bottom ? y >= card.getTop() + t : y <= card.getBottom() + t;
        return inY && e.getX() >= card.getLeft() && e.getX() <= card.getRight();
    }

    /** Away from the edge positive. */
    private float out(MotionEvent e) {
        float dy = e.getRawY() - downY;
        return bottom ? -dy : dy;
    }

    /** A push back toward the edge moves the card, over a tile too; taps go on to the tiles. */
    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
            begin(e);
            return !onCard(e);
        case MotionEvent.ACTION_MOVE:
            track(e);
            if (!dragging && out(e) < -slop) startDrag(e);
            return dragging;
        default:
            return false;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
            begin(e);
            return true;
        case MotionEvent.ACTION_MOVE:
            track(e);
            if (!dragging && Math.abs(out(e)) > slop) startDrag(e);
            if (dragging) setPull(startPull + out(e));
            return true;
        case MotionEvent.ACTION_UP:
            track(e);
            if (dragging && vt != null) {
                vt.computeCurrentVelocity(1000);
                float v = vt.getYVelocity();
                settle(decide(bottom ? -v : v));
            } else if (down && !onCard(e)) {
                closeNow();
            }
            end();
            return true;
        case MotionEvent.ACTION_CANCEL:
            if (dragging) settle(pull > height() * 0.5f);
            end();
            return true;
        default:
            return true;
        }
    }

    private void startDrag(MotionEvent e) {
        stop();
        dragging = true;
        startPull = pull;
        downY = e.getRawY();
    }

    private void begin(MotionEvent e) {
        down = true;
        dragging = false;
        downY = e.getRawY();
        if (vt != null) vt.recycle();
        vt = VelocityTracker.obtain();
        vt.addMovement(e);
    }

    private void track(MotionEvent e) {
        if (vt != null) vt.addMovement(e);
    }

    private void end() {
        down = false;
        dragging = false;
        if (vt != null) {
            vt.recycle();
            vt = null;
        }
    }
}
