package com.nemesis.manager;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;

/** The drawer's pull area: a thin window along the edge. A finger that goes down here and moves
 *  into the screen pulls the card after it. Draws only the optional bar. */
final class DrawerStrip extends View {
    interface Puller {
        /** A finger went down: a pull may follow. */
        void down();

        /** It let go without pulling. */
        void up();

        void begin();

        /** d: px from the edge, into the screen. */
        void drag(float d);

        /** v: px/s, into the screen positive. */
        void end(float v);
    }

    private final int color;
    private final Puller puller;
    private final int slop;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bar = new RectF();
    private boolean bottom, pulling, handle;
    private float edgeY, downD, cover;
    private VelocityTracker vt;

    DrawerStrip(Context c, Puller puller) {
        super(c);
        this.puller = puller;
        slop = Ui.dp(c, 6);
        color = getResources().getColor(R.color.pull_bar);
        p.setColor(color);
        setContentDescription(c.getString(R.string.drawer));
    }

    /** A flag onDraw reads, not setWillNotDraw: the window is drawn in software, where the root
     *  view's onDraw runs either way, so the bar showed with the option off. */
    void setHandle(boolean on) {
        if (handle == on) return;
        handle = on;
        invalidate();
    }

    void setEdge(boolean isBottom) {
        bottom = isBottom;
    }

    /** px: how far the card is out of the edge, over this strip. The bar goes in with it and fades
     *  until the card covers the strip, so the open card shows only its own handle; it comes back as the card closes. */
    void setCover(float px) {
        float c = Math.min(px, getHeight());
        if (c == cover) return;
        cover = c;
        if (handle) invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        if (!handle || cover >= getHeight()) return;
        float w = Ui.dp(getContext(), 64), h = Math.min(Ui.dp(getContext(), 4), getHeight() * 0.5f);
        float y = (getHeight() - h) / 2f + (bottom ? -cover : cover);
        bar.set((getWidth() - w) / 2f, y, (getWidth() + w) / 2f, y + h);
        p.setAlpha(Math.round((color >>> 24) * (1 - cover / getHeight())));
        c.drawRoundRect(bar, h / 2, h / 2, p);
    }

    private float in(MotionEvent e) {
        return bottom ? edgeY - e.getRawY() : e.getRawY() - edgeY;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
            pulling = false;
            edgeY = e.getRawY() - e.getY() + (bottom ? getHeight() : 0);
            downD = in(e);
            if (vt != null) vt.recycle();
            vt = VelocityTracker.obtain();
            vt.addMovement(e);
            puller.down();
            return true;
        case MotionEvent.ACTION_MOVE:
            if (vt != null) vt.addMovement(e);
            float d = in(e);
            if (!pulling && d - downD > slop) {
                pulling = true;
                puller.begin();
            }
            if (pulling) puller.drag(d);
            return true;
        case MotionEvent.ACTION_UP:
        case MotionEvent.ACTION_CANCEL:
            float v = 0;
            if (vt != null) {
                vt.addMovement(e);
                vt.computeCurrentVelocity(1000);
                if (e.getActionMasked() == MotionEvent.ACTION_UP) v = bottom ? -vt.getYVelocity() : vt.getYVelocity();
                vt.recycle();
                vt = null;
            }
            if (pulling) puller.end(v);
            else puller.up();
            pulling = false;
            return true;
        default:
            return true;
        }
    }
}
