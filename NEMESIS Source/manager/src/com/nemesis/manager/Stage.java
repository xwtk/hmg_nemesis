package com.nemesis.manager;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ListView;

import java.util.ArrayList;
import java.util.List;

/** Where one page takes another's place. The one that goes is a picture by then (Page.leave), the one that comes is this
 *  view's only child. Further in and back they slide past each other; with android:tag="head", the title bar, the old one
 *  steps aside and fades before the new one comes. Another section fades in over the old one. */
public class Stage extends FrameLayout {
    static final int FURTHER = 1, BACK = -1, ACROSS = 0;
    private static final int SLIDE_MS = 500, STEP_MS = 200, OUT_MS = 380, IN_MS = 540, RISE_MS = 760, WAIT_MS = 110, EACH_MS = 45,
            LAST = 5;
    private final boolean head;
    private final float dp;
    private final Paint p = new Paint(), fade = new Paint();
    /** What comes in one after the other: the rows of a list, or all in one. */
    private final List<View> parts = new ArrayList<View>();
    private final int[] at = new int[2];
    private Move move;
    private Bitmap gone;
    /** Its top on the screen, where it was, and how far it has gone sideways. */
    private int top;
    private float x;
    private int way;
    private ListView list;
    /** How wide the soft edge beside the sections is now. */
    private float soft;

    public Stage(Context c, AttributeSet a) {
        super(c, a);
        head = "head".equals(getTag());
        dp = getResources().getDisplayMetrics().density;
        fade.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
    }

    /** gone: of what was here, top on the screen. list: whose rows come in one by one, or null. */
    void go(Bitmap gone, int top, int way, ListView list) {
        end();
        this.gone = gone;
        this.top = top;
        this.way = way;
        this.list = list;
        int ms = way != ACROSS ? head ? 2 * STEP_MS : SLIDE_MS : WAIT_MS + RISE_MS + (head ? 0 : LAST * EACH_MS);
        gather();
        move = new Move(this, ms) {
            @Override
            void at(float past) {
                step(past);
            }

            @Override
            void over() {
                rest();
            }
        };
        move.start();
    }

    boolean moving() {
        return move != null && move.on();
    }

    void end() {
        if (move != null) move.end();
    }

    /** As one picture while it moves, which the unit does not have to draw again for every frame. */
    private void part(View v) {
        if (parts.contains(v)) return;
        parts.add(v);
        v.setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    private void step(float past) {
        float old;
        x = 0;
        View now = getChildAt(0);
        soft = 0;
        if (way == ACROSS) {
            old = 1 - Curve.CALM.at(past, 0, OUT_MS);
            for (int i = 0; i < parts.size(); i++) {
                float wait = WAIT_MS + Math.min(i, LAST) * EACH_MS;
                parts.get(i).setAlpha(Curve.CALM.at(past, wait, IN_MS));
                parts.get(i).setTranslationY((head ? 9 : 14) * dp * (1 - Curve.UP.at(past, wait, RISE_MS)));
            }
        } else if (head) {
            float out = Curve.AWAY.at(past, 0, STEP_MS), in = Curve.TONE.at(past, STEP_MS, STEP_MS);
            old = 1 - out;
            x = -way * 30 * dp * out;
            now.setAlpha(in);
            now.setTranslationX(way * 30 * dp * (1 - in));
        } else {
            float t = Curve.PUSH.at(past, 0, SLIDE_MS), of = past / SLIDE_MS;
            old = 1;
            x = -way * getWidth() * t;
            now.setTranslationX(way * getWidth() * (1 - t));
            soft = 72 * dp * Math.max(0, Math.min(1, Math.min((of - 0.3f) / 0.15f, (0.78f - of) / 0.18f)));
        }
        p.setAlpha(Math.round(255 * old));
        invalidate();
    }

    private void rest() {
        for (View v : parts) {
            v.setAlpha(1);
            v.setTranslationX(0);
            v.setTranslationY(0);
            v.setLayerType(LAYER_TYPE_NONE, null);
        }
        parts.clear();
        gone = null;
        list = null;
        soft = 0;
        invalidate();
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (!moving()) return;
        gather(); // a page may get its rows only now
        move.again();
    }

    private void gather() {
        View all = getChildAt(0);
        if (getWidth() == 0 || parts.contains(all)) return;
        int rows = way != ACROSS || list == null ? 0 : list.getChildCount();
        for (int i = 0; i < rows; i++) part(list.getChildAt(i));
        if (parts.isEmpty()) part(all);
    }

    @Override
    protected void dispatchDraw(Canvas c) {
        super.dispatchDraw(c);
        if (gone == null) return;
        getLocationInWindow(at);
        if (p.getAlpha() > 0) c.drawBitmap(gone, x, top - at[1], p);
        if (soft >= 1) soften(c);
    }

    /** What is behind the page comes through at that edge. */
    private void soften(Canvas c) {
        Drawable ground = getRootView().getBackground();
        if (ground == null) return;
        int n = c.saveLayer(0, 0, soft, getHeight(), null, Canvas.ALL_SAVE_FLAG);
        c.translate(-at[0], -at[1]);
        ground.draw(c);
        c.translate(at[0], at[1]);
        fade.setShader(new LinearGradient(0, 0, soft, 0, 0xFF000000, 0, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, soft, getHeight(), fade);
        c.restoreToCount(n);
    }
}
