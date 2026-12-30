package com.nemesis.manager;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.TextView;

/** The cards of one of the Store's sections (Rows fills them): one in the middle, those beside it fading away to the
 *  edges. They go round without an end: a finger moves them, and every few seconds they move on by one. */
public class Carousel extends ViewGroup {
    private static final int WAIT_MS = 7000, SLIDE_MS = 1500;
    /** How firmly a card is drawn to its place: nine tenths of the way in about half a second. */
    private static final float PULL = 7;
    /** Of the width, the middle card's; and how much of a card beside it still shows. */
    private static final float WIDE = 0.62f, FAINT = 0.45f;

    /** Where the cards stand. The list may make this view again once it has been scrolled away: Rows keeps this. */
    static final class Place {
        private String ids = "";
        /** Which card is the middle one, with how far it has gone. */
        private float at;
    }

    /** In the middle of the row with the section's name, or after it when it is long: one for each card, the middle one
     *  lit. */
    public static class Dots extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int apart;
        private Carousel of;
        /** Where the name ends. */
        private float from;

        public Dots(Context c, AttributeSet a) {
            super(c, a);
            apart = Ui.dp(c, 16);
        }

        /** name leaves room for the dots of n cards. */
        void beside(TextView name, int n) {
            int pad = name.getPaddingLeft();
            name.setPadding(pad, name.getPaddingTop(), n > 1 ? pad + n * apart : pad, name.getPaddingBottom());
            from = pad + name.getPaint().measureText(name.getText().toString());
        }

        @Override
        protected void onDraw(Canvas c) {
            if (!of.round()) return;
            int n = of.getChildCount(), r = Ui.dp(getContext(), 3), wide = (n - 1) * apart;
            float first = Math.min(Math.max((getWidth() - wide) / 2f, from + apart),
                    getWidth() - getResources().getDimensionPixelSize(R.dimen.page_pad) - wide);
            for (int i = 0; i < n; i++) {
                p.setColor(getResources().getColor(i == of.lit ? R.color.accent : R.color.log_handle));
                // Level with the middle of the name's small letters (row_head.xml)
                c.drawCircle(first + i * apart, getHeight() - Ui.dp(getContext(), 20), r, p);
            }
        }
    }

    private Dots dots;
    private final int gap, top, bottom, slop, flick, ground;
    private final Runnable next = new Runnable() {
        public void run() {
            due = false;
            if (isShown()) slide(Math.round(now.at) + 1, 0);
        }
    };
    private boolean due;
    private Place now = new Place();
    private int step;
    /** The card whose dot is lit: the one nearest to the middle. */
    private int lit;
    private ValueAnimator anim;
    /** Where the finger came down, and where the cards were then. */
    private float x, y, from;
    private boolean pulled;
    /** The finger came down on a card beside the middle one: -1 left, 1 right. */
    private int side;
    private VelocityTracker speed;

    public Carousel(Context c, AttributeSet a) {
        super(c, a);
        gap = getResources().getDimensionPixelSize(R.dimen.pick_margin);
        top = Ui.dp(c, 14);
        bottom = Ui.dp(c, 10);
        flick = Ui.dp(c, 300);
        ground = getResources().getColor(R.color.bg);
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        setWillNotDraw(false); // or the edges do not fade
        setHorizontalFadingEdgeEnabled(true);
    }

    /** The page's colour, for the edges to fade into: without one each takes a layer of its own in every frame. */
    @Override
    public int getSolidColor() {
        return ground;
    }

    @Override
    protected float getLeftFadingEdgeStrength() {
        return round() ? 1 : 0;
    }

    @Override
    protected float getRightFadingEdgeStrength() {
        return round() ? 1 : 0;
    }

    void dots(Dots d) {
        dots = d;
        d.of = this;
    }

    /** The cards are in; ids says which. */
    void show(Place p, String ids) {
        // The list may give this view to another section, also while its cards move.
        if (p != now) {
            stop();
            now = p;
            p.at = Math.round(p.at);
        }
        if (!ids.equals(p.ids)) {
            p.ids = ids;
            stop();
            p.at = 0;
        }
        place(p.at);
        dots.invalidate();
        start();
    }

    private boolean round() {
        return getChildCount() > 1;
    }

    private void start() {
        if (due || anim != null || !round() || !hasWindowFocus()) return;
        due = true;
        postDelayed(next, WAIT_MS);
    }

    private void stop() {
        removeCallbacks(next);
        due = false;
        ValueAnimator a = anim;
        anim = null;
        if (a != null) a.cancel();
    }

    /** On at the finger's speed v, in cards a second, and softly into place, never past it. */
    private void slide(final int to, float v) {
        final float far = now.at - to, push = (v + PULL * far) * far < 0 ? 0 : v + PULL * far;
        final ValueAnimator a = ValueAnimator.ofFloat(0, SLIDE_MS / 1000f);
        anim = a;
        a.setDuration(SLIDE_MS);
        a.setInterpolator(new LinearInterpolator());
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator v) {
                float t = (Float) v.getAnimatedValue();
                if (anim == a) place(to + (far + push * t) * (float) Math.exp(-PULL * t));
            }
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator v) {
                if (anim != a) return;
                anim = null;
                place(turn(to));
                start();
            }
        });
        a.start();
    }

    /** f in 0..number of cards. */
    private float turn(float f) {
        int n = getChildCount();
        return n == 0 ? 0 : (f % n + n) % n;
    }

    /** How many cards from the middle one i is; those to its left are at less than 0. */
    private float off(int i) {
        float d = turn(i - now.at);
        return d > getChildCount() / 2f ? d - getChildCount() : d;
    }

    private void place(float f) {
        now.at = f;
        for (int i = 0; i < getChildCount(); i++) {
            float d = off(i);
            getChildAt(i).setTranslationX(d * step);
            getChildAt(i).setAlpha(1 - (1 - FAINT) * Math.min(1, Math.abs(d)));
        }
        int n = getChildCount(), mid = n == 0 ? 0 : Math.round(turn(f)) % n;
        if (mid != lit) {
            lit = mid;
            dots.invalidate();
        }
        // Which side the second one of dispatchDraw is on
        if (n == 2) invalidate();
    }

    /** Of two cards, the one that is not in the middle stands at both sides of it. */
    @Override
    protected void dispatchDraw(Canvas c) {
        // A card on its way out may draw a pixel past the edge, over the line there, which nothing draws again.
        c.save();
        c.clipRect(1, 0, getWidth() - 1, getHeight());
        super.dispatchDraw(c);
        for (int i = 0; getChildCount() == 2 && i < 2; i++) {
            c.save();
            c.translate(off(i) > 0 ? -2 * step : 2 * step, 0);
            drawChild(c, getChildAt(i), getDrawingTime());
            c.restore();
        }
        c.restore();
    }

    @Override
    protected void onMeasure(int w, int h) {
        w = MeasureSpec.getSize(w);
        int n = getChildCount(), high = 0;
        step = (int) (w * WIDE) + gap;
        setFadingEdgeLength((w - step) / 2);
        int wide = MeasureSpec.makeMeasureSpec(step - gap, MeasureSpec.EXACTLY);
        for (int i = 0; i < n; i++) {
            getChildAt(i).measure(wide, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            high = Math.max(high, getChildAt(i).getMeasuredHeight());
        }
        for (int i = 0; i < n; i++) {
            if (getChildAt(i).getMeasuredHeight() == high) continue;
            getChildAt(i).measure(wide, MeasureSpec.makeMeasureSpec(high, MeasureSpec.EXACTLY));
        }
        setMeasuredDimension(w, top + high + bottom);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int left = (r - l - step + gap) / 2;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            v.layout(left, top, left + v.getMeasuredWidth(), top + v.getMeasuredHeight());
            room(v);
        }
        place(now.at);
    }

    /** A card that its text fills has little left over the line below: the text then moves up, to where the letters
     *  start as high as the icon, and closer together. The card is not higher for it, and the others stay as they are. */
    private void room(View card) {
        View text = card.findViewById(R.id.pick_text);
        TextView sum = (TextView) card.findViewById(R.id.row_summary);
        int left = ((View) text.getParent()).getHeight() - text.getHeight()
                + (sum.getLineCount() < 2 ? sum.getLineHeight() : 0);
        boolean full = left < Ui.dp(getContext(), 14);
        text.setTranslationY(full ? -Ui.dp(getContext(), 3) : 0);
        sum.setTranslationY(full ? -Ui.dp(getContext(), 2) : 0);
    }

    /** Still while a finger is on it, wherever that goes from there. */
    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        int kind = e.getActionMasked();
        if (kind == MotionEvent.ACTION_DOWN) {
            stop();
            speed = VelocityTracker.obtain();
        }
        if (speed != null) speed.addMovement(e);
        super.dispatchTouchEvent(e);
        if (kind == MotionEvent.ACTION_UP || kind == MotionEvent.ACTION_CANCEL) {
            float v = 0;
            if (speed != null) {
                speed.computeCurrentVelocity(1000);
                v = kind == MotionEvent.ACTION_UP && pulled ? speed.getXVelocity() : 0;
                speed.recycle();
                speed = null;
            }
            int to = (int) (v < -flick ? Math.ceil(now.at) : v > flick ? Math.floor(now.at) : Math.round(now.at));
            // A tap on one beside the middle one brings it there.
            if (round()) slide(kind == MotionEvent.ACTION_UP && !pulled ? to + side : to, -v / step);
            pulled = false;
        }
        return true;
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        return pull(e) || side != 0;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        pull(e);
        return true;
    }

    /** The finger has the cards once it has gone sideways; up or down it has the list. */
    private boolean pull(MotionEvent e) {
        int kind = e.getActionMasked();
        if (kind == MotionEvent.ACTION_DOWN) {
            x = e.getX();
            y = e.getY();
            from = now.at;
            pulled = false;
            int edge = (getWidth() - step) / 2;
            side = !round() ? 0 : x < edge ? -1 : x > getWidth() - edge ? 1 : 0;
        } else if (kind == MotionEvent.ACTION_MOVE && round()) {
            float dx = Math.abs(e.getX() - x);
            if (!pulled && dx > slop && dx > Math.abs(e.getY() - y)) {
                pulled = true;
                // Only the way to here is left out: a quick swipe may be this one move.
                x += e.getX() > x ? slop : -slop;
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            if (pulled) place(from - (e.getX() - x) / step);
        }
        return pulled;
    }

    /** Behind a popup or another app they stand still. */
    @Override
    public void onWindowFocusChanged(boolean on) {
        super.onWindowFocusChanged(on);
        if (on) start();
        else if (anim == null) stop();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        start();
    }

    @Override
    protected void onDetachedFromWindow() {
        stop();
        now.at = turn(Math.round(now.at));
        super.onDetachedFromWindow();
    }
}
