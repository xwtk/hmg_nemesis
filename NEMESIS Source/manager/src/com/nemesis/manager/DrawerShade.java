package com.nemesis.manager;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.text.TextUtils;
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
    /** MainActivity.iconCell at three quarters (153x125 dp, PLATE_H), and 13 dp more below the plate
     *  behind the icon, so the label clears it. TRIM dp of the image's empty top are cut off, so the
     *  plates sit closer under the title. */
    static final int TILE_W = 153, PLATE_H = 125, TRIM = 10, TILE_H = 138 - TRIM;
    private static final int CARD_MIN_DP = 560, CARD_MAX_DP = 1000;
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
        gear.setBackgroundResource(R.drawable.co_bt_title);
        gear.setClickable(true);
        gear.setContentDescription(c.getString(R.string.settings));
        ImageView cog = new ImageView(c);
        cog.setImageResource(R.drawable.ic_home_settings);
        cog.setScaleType(ImageView.ScaleType.FIT_CENTER);
        gear.addView(cog, new LayoutParams(Ui.dp(c, 30), Ui.dp(c, 30), Gravity.CENTER));
        gear.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                host.settings();
            }
        });
        // co_bt_title's own 2:1, so its corners stay round
        top.addView(gear, new LayoutParams(Ui.dp(c, 92), Ui.dp(c, 46), Gravity.RIGHT | Gravity.CENTER_VERTICAL));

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
        // The gear's 46 dp and a dp each side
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
        for (String[] p : pkgs) row.addView(tile(p), new LinearLayout.LayoutParams(Ui.dp(c, TILE_W), Ui.dp(c, TILE_H)));
        empty.setText(emptyText);
        empty.setVisibility(pkgs.isEmpty() ? VISIBLE : GONE);
        row.setVisibility(pkgs.isEmpty() ? GONE : VISIBLE);
        int w = Math.max(CARD_MIN_DP, Math.min(CARD_MAX_DP, pkgs.size() * TILE_W + 32));
        LayoutParams lp = (LayoutParams) card.getLayoutParams();
        lp.width = Ui.dp(c, w);
        lp.gravity = (bottom ? Gravity.BOTTOM : Gravity.TOP)
                | ("left".equals(area) ? Gravity.LEFT : "right".equals(area) ? Gravity.RIGHT : Gravity.CENTER_HORIZONTAL);
        lp.leftMargin = "left".equals(area) ? Ui.dp(c, 24) : 0;
        lp.rightMargin = "right".equals(area) ? Ui.dp(c, 24) : 0;
        card.setLayoutParams(lp);
        setPull(pull);
    }

    private View tile(final String[] p) {
        Context c = getContext();
        FrameLayout t = new FrameLayout(c);
        // The home tile's image (its plate ends 79 dp down it) PLATE_H high, so the plate stays square, from
        // TRIM above the tile (empty there, so nothing is lost); pressed still lights it. The inset is not
        // padding: that would clip the label's foot.
        t.setBackgroundDrawable(new InsetDrawable(c.getResources().getDrawable(R.drawable.home_tile),
                0, -Ui.dp(c, TRIM), 0, Ui.dp(c, TILE_H + TRIM - PLATE_H)));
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
        label.setTextSize(19);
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
