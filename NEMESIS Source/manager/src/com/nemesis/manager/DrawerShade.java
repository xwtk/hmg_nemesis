package com.nemesis.manager;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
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
import java.util.Set;

/** The drawer's window: the dimmed screen and a card of home tiles that slides out of the edge.
 *  "pull" is how far the card is out, 0 to height(). */
final class DrawerShade extends FrameLayout {
    interface Host {
        void open(String id);

        void closed();

        void opened();

        void touched();

        /** The card moved: px out of the edge. */
        void pulled(float px);
    }

    /** dp: the narrowest card. The tiles' sizes are dimens, as the 8-inch units have less room. */
    private static final int CARD_DP = 580;
    /** dp a card keeps from the screen's side in the left or right area. */
    private static final int SIDE = 24;
    private static final float FLING_DP = 500;
    private static final float SCRIM = 0.55f;

    private final Host host;
    private final View scrim;
    private final LinearLayout card;
    private final FrameLayout top;
    private final LinearLayout row;
    private final Wait empty;
    private final View handle;
    private final GradientDrawable bg;
    private final int slop;
    private final float density;
    /** px: a tile's column, and what the card keeps free at its sides. */
    private final int tileW, pad;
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
        tileW = px(R.dimen.tile_w);
        pad = px(R.dimen.drawer_pad);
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

        int brand = c.getResources().getColor(R.color.brand);
        card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        bg = new GradientDrawable();
        bg.setColor(c.getResources().getColor(R.color.drawer));
        bg.setStroke(Math.max(1, (int) density), c.getResources().getColor(R.color.drawer_edge));
        card.setBackgroundDrawable(bg);
        card.setClickable(true);

        top = new FrameLayout(c);
        TextView title = new TextView(c);
        title.setText(R.string.title);
        title.setTextColor(brand);
        title.setTextSize(20);
        // bold in the theme's own font, as the Manager's title bar (textStyle bold)
        title.setTypeface(android.graphics.Typeface.create(title.getTypeface(), android.graphics.Typeface.BOLD));
        title.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        title.setPadding(Ui.dp(c, 10), 0, 0, 0);
        top.addView(title, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        // All of the bar's height takes the button's tap, and some room before it.
        FrameLayout touch = new FrameLayout(c);
        touch.setClickable(true);
        touch.setContentDescription(c.getString(R.string.manager_name));
        Btn gear = new Btn(c, null);
        gear.setText(Glyph.text(c, Glyph.GEAR, 24, c.getString(R.string.sec_manager)));
        // Quieter than the shortcuts
        gear.setTextColor(c.getResources().getColor(R.color.sub));
        gear.setTextSize(18);
        gear.setSingleLine();
        gear.setGravity(Gravity.CENTER);
        gear.setPadding(Ui.dp(c, 14), 0, Ui.dp(c, 16), 0);
        gear.setIncludeFontPadding(false);
        gear.setDuplicateParentStateEnabled(true);
        touch.setPadding(Ui.dp(c, 20), 0, 0, 0);
        touch.addView(gear, new LayoutParams(LayoutParams.WRAP_CONTENT, Ui.dp(c, 46), Gravity.RIGHT | Gravity.CENTER_VERTICAL));
        touch.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                host.open(DrawerConfig.APP + getContext().getPackageName());
            }
        });
        top.addView(touch, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT, Gravity.RIGHT));

        row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_HORIZONTAL);

        empty = new Wait(c, null);
        empty.setTextColor(c.getResources().getColor(R.color.sub));
        empty.setTextSize(19);

        handle = new View(c);
        GradientDrawable hd = new GradientDrawable();
        hd.setColor(brand);
        hd.setCornerRadius(Ui.dp(c, 3));
        handle.setBackgroundDrawable(hd);

        arrange();
        addView(card, new LayoutParams(Ui.dp(c, CARD_DP), LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        setPull(0);
    }

    private int px(int dimen) {
        return getResources().getDimensionPixelSize(dimen);
    }

    /** The handle on the side away from the edge, and the corners rounded there. */
    private void arrange() {
        Context c = getContext();
        card.removeAllViews();
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(Ui.dp(c, 56), Ui.dp(c, 5));
        hl.gravity = Gravity.CENTER_HORIZONTAL;
        if (bottom) card.addView(handle, hl);
        card.addView(top, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, px(R.dimen.drawer_top)));
        card.addView(row, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(getContext(), 16), Ui.dp(getContext(), 14), Ui.dp(getContext(), 16), Ui.dp(getContext(), 18));
        card.addView(empty, lp);
        if (!bottom) {
            hl.topMargin = Ui.dp(c, 10);
            card.addView(handle, hl);
        }
        float r = Ui.dp(c, 10);
        bg.setCornerRadii(bottom ? new float[] {r, r, r, r, 0, 0, 0, 0} : new float[] {0, 0, 0, 0, r, r, r, r});
        int end = Ui.dp(c, 5);
        card.setPadding(pad, bottom ? end : 0, pad, bottom ? Ui.dp(c, 10) : end);
    }

    boolean bottom() {
        return bottom;
    }

    /** pkgs as Installed.withApp gives them; with none, the card says so, or that they are loading. Those in busy cannot
     *  be opened for now. */
    void fill(List<String[]> pkgs, Set<String> busy, boolean loading, String area, boolean isBottom) {
        Context c = getContext();
        if (isBottom != bottom) {
            bottom = isBottom;
            arrange();
        }
        row.removeAllViews();
        // As high as the longest name needs
        for (String[] p : pkgs) row.addView(tile(p, busy.contains(p[0])), new LinearLayout.LayoutParams(tileW, LinearLayout.LayoutParams.MATCH_PARENT));
        empty.say(loading ? null : c.getString(R.string.drawer_empty));
        empty.setVisibility(pkgs.isEmpty() ? VISIBLE : GONE);
        row.setVisibility(pkgs.isEmpty() ? GONE : VISIBLE);
        LayoutParams lp = (LayoutParams) card.getLayoutParams();
        lp.width = Math.max(Ui.dp(c, CARD_DP), pkgs.size() * tileW + 2 * pad);
        lp.gravity = (bottom ? Gravity.BOTTOM : Gravity.TOP)
                | ("left".equals(area) ? Gravity.LEFT : "right".equals(area) ? Gravity.RIGHT : Gravity.CENTER_HORIZONTAL);
        lp.leftMargin = "left".equals(area) ? Ui.dp(c, SIDE) : 0;
        lp.rightMargin = "right".equals(area) ? Ui.dp(c, SIDE) : 0;
        card.setLayoutParams(lp);
        setPull(pull);
    }

    /** busy: grey, with the ring that turns where the Manager waits, and it takes no tap. */
    private View tile(final String[] p, boolean busy) {
        Context c = getContext();
        LinearLayout t = new LinearLayout(c);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setBackgroundDrawable(new Look.Glow(c, 0));
        t.setPadding(Ui.dp(c, 6), Ui.dp(c, 10), Ui.dp(c, 6), Ui.dp(c, 12));
        t.setContentDescription(p[1]);
        int size = px(R.dimen.tile_icon);
        FrameLayout pic = new FrameLayout(c);
        ImageView icon = new ImageView(c);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        pic.addView(icon, new LayoutParams(size, size));
        Icons.set(icon, p[2]);
        if (busy) {
            Icons.cover(icon, c.getResources().getColor(R.color.tile_busy));
            Wait ring = new Wait(c, null);
            ring.bare(false);
            pic.addView(ring, new LayoutParams(size, size));
        }
        t.addView(pic, new LinearLayout.LayoutParams(size, size));
        TextView label = new TextView(c);
        label.setText(p[1]);
        label.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(R.dimen.tile_text));
        label.setTextColor(c.getResources().getColor(R.color.ink));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        label.setMaxLines(2);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setIncludeFontPadding(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(c, 10);
        t.addView(label, lp);
        if (busy) return t;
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
