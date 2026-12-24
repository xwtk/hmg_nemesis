package com.nemesis.manager;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

/** An easter egg: NEMESIS turns and bounces around over the page until it is tapped, on the word or beside it
 *  (AboutActivity opens it). */
final class Bounce extends FrameLayout {
    /** dp a second, not the same both ways, so the word does not keep to one line; and degrees a second. */
    private static final int ACROSS = 230, DOWN = 170, TURN = 18;
    private final TextView word;
    private final float across, down;
    /** Where the word's middle is, from the screen's, and where it is going. */
    private float x, y, dx, dy;
    private long last;
    private final Runnable step = new Runnable() {
        public void run() {
            long now = SystemClock.uptimeMillis();
            move(last == 0 ? 0 : Math.min(now - last, 100) / 1000f);
            last = now;
            postOnAnimation(this);
        }
    };

    private Bounce(Activity a) {
        super(a);
        dx = across = Ui.dp(a, ACROSS);
        dy = down = Ui.dp(a, DOWN);
        setBackgroundColor(0xB3000000);
        word = new TextView(a);
        word.setText(R.string.title);
        word.setTextColor(Color.WHITE);
        word.setTextSize(TypedValue.COMPLEX_UNIT_SP, 64);
        word.setTypeface(Typeface.create(word.getTypeface(), Typeface.BOLD));
        word.setIncludeFontPadding(false);
        addView(word, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                close();
            }
        });
    }

    /** Over the whole screen of a, title bar and sections too. */
    static Bounce over(Activity a) {
        Bounce b = new Bounce(a);
        a.addContentView(b, new ViewGroup.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        return b;
    }

    /** False when it was closed already. */
    boolean close() {
        ViewGroup in = (ViewGroup) getParent();
        if (in == null) return false;
        in.removeView(this);
        return true;
    }

    /** s seconds on. The room it has changes as it turns: it is wide when level and tall when upright. */
    private void move(float s) {
        float turn = (word.getRotation() + TURN * s) % 360;
        double sin = Math.abs(Math.sin(Math.toRadians(turn))), cos = Math.abs(Math.cos(Math.toRadians(turn)));
        int w = word.getWidth(), h = word.getHeight();
        float roomX = (float) Math.max(0, (getWidth() - w * cos - h * sin) / 2);
        float roomY = (float) Math.max(0, (getHeight() - w * sin - h * cos) / 2);
        x += dx * s;
        y += dy * s;
        if (Math.abs(x) > roomX) {
            dx = x > 0 ? -across : across;
            x = x > 0 ? roomX : -roomX;
        }
        if (Math.abs(y) > roomY) {
            dy = y > 0 ? -down : down;
            y = y > 0 ? roomY : -roomY;
        }
        word.setRotation(turn);
        word.setTranslationX(x);
        word.setTranslationY(y);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        postOnAnimation(step);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(step);
        super.onDetachedFromWindow();
    }
}
