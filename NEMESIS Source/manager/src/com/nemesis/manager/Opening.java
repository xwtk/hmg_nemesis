package com.nemesis.manager;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import java.util.ArrayList;
import java.util.List;

/** How the Manager opens, over its first page: the lines run in while a light goes round the dark logo, then comes down
 *  both its sides and uncovers it. The lines run out, the logo goes to its corner, and the page rises. */
final class Opening extends FrameLayout {
    /** When each part starts, and how long it takes. The light hurries to the end of its round before it comes down. */
    private static final int LOGO_MS = 240, IN_AT = 120, IN_MS = 1700, HURRY_AT = 800, TELL_AT = 950, TELL_MS = 860,
            OUT_AT = 1410, OUT_MS = 820, SHADE_MS = 620, FLY_MS = 760, RISE_AT = OUT_AT + 160, RISE_MS = 720, EACH_MS = 28;
    private static final float HURRY = 2.6f;
    private final Disc logo, corner;
    private final Lines lines;
    private final ColorDrawable shade;
    /** The sections and the page, which rise one after the other. */
    private final List<View> parts = new ArrayList<View>();
    private final int[] from = new int[2], to = new int[2];
    private final Move move;

    private Opening(Activity a, final Runnable after) {
        super(a);
        int ground = getResources().getColor(R.color.bg), size = Ui.dp(a, 124);
        setClipChildren(false);
        shade = new ColorDrawable(ground);
        setBackgroundDrawable(shade);
        lines = new Lines(a, null);
        addView(lines, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        logo = new Disc(a, null).dark(ground, getResources().getColor(R.color.beam));
        addView(logo, new LayoutParams(size, size, Gravity.CENTER));
        corner = (Disc) a.findViewById(R.id.logo);
        ViewGroup rail = (ViewGroup) a.findViewById(R.id.rail);
        for (int i = 0; i < rail.getChildCount(); i++) parts.add(rail.getChildAt(i));
        parts.add(a.findViewById(R.id.page_body));
        for (View v : parts) v.setLayerType(LAYER_TYPE_HARDWARE, null);
        move = new Move(this, RISE_AT + (parts.size() - 1) * EACH_MS + RISE_MS) {
            @Override
            void at(float past) {
                step(past);
            }

            @Override
            void over() {
                for (View v : parts) v.setLayerType(LAYER_TYPE_NONE, null);
                ((ViewGroup) getParent()).removeView(Opening.this);
                after.run();
            }
        };
    }

    /** Over the whole screen of a, title bar and sections too. after: once it is over, or was ended. */
    static Opening over(Activity a, Runnable after) {
        Opening o = new Opening(a, after);
        a.addContentView(o, new ViewGroup.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        o.move.start();
        return o;
    }

    /** What is under it is there at once. */
    void end() {
        move.end();
    }

    private void step(float past) {
        lines.show((past - IN_AT) / IN_MS, (past - OUT_AT) / OUT_MS);
        lines.setAlpha(1 - Beam.clamp(((past - OUT_AT) / OUT_MS - 0.3f) / 0.7f));
        shade.setAlpha(Math.round(255 * (1 - Curve.EASE.at(past, OUT_AT, SHADE_MS))));
        logo.setAlpha(Curve.EASE.at(past, 0, LOGO_MS));
        if (past < TELL_AT) logo.glance(past + Math.max(0, past - HURRY_AT) * (HURRY - 1));
        else logo.tell((past - TELL_AT) / TELL_MS);
        fly(past);
        for (int i = 0; i < parts.size(); i++) {
            float t = Curve.UP.at(past, RISE_AT + i * EACH_MS, RISE_MS);
            parts.get(i).setAlpha(t);
            parts.get(i).setTranslationY(26 * getResources().getDisplayMetrics().density * (1 - t));
        }
    }

    /** To the logo in the corner, whose place it takes until it is there. */
    private void fly(float past) {
        boolean there = past >= OUT_AT + FLY_MS;
        corner.setVisibility(there ? VISIBLE : INVISIBLE);
        logo.setVisibility(there ? INVISIBLE : VISIBLE);
        float t = Curve.FLY.at(past, OUT_AT, FLY_MS);
        if (t == 0 || there || getWidth() == 0) return;
        getLocationInWindow(from);
        corner.getLocationInWindow(to);
        logo.setTranslationX((to[0] - from[0] + (corner.getWidth() - getWidth()) / 2f) * t);
        logo.setTranslationY((to[1] - from[1] + (corner.getHeight() - getHeight()) / 2f) * t);
        float size = 1 + (corner.getWidth() / (float) logo.getWidth() - 1) * t;
        logo.setScaleX(size);
        logo.setScaleY(size);
    }
}
