package com.nemesis.manager;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

/** One of a package's screenshots, in the row of its page or on the whole screen: a turning ring until it is there, and a
 *  line that says so when it cannot be loaded. */
final class ShotView extends FrameLayout {
    private final ImageView pic;
    private final Wait wait;

    /** whole: on the whole screen, where the ring may turn over the small one. */
    ShotView(Context c, boolean whole) {
        super(c);
        pic = new ImageView(c);
        addView(pic);
        wait = new Wait(c, null);
        wait.setTextColor(c.getResources().getColor(whole ? R.color.shot_ink : R.color.sub));
        wait.setTextSize(whole ? 20 : 16);
        wait.bare(whole);
        addView(wait);
    }

    /** large: the one to show, with the small one in its place until then; null for only the small one. */
    void show(String small, String large) {
        Bitmap b = large == null ? null : Shots.get(getContext(), large, true);
        boolean there = b != null;
        if (b == null) b = Shots.get(getContext(), small, false);
        if (large == null) there = b != null;
        pic.setImageBitmap(b);
        boolean failed = !there && Shots.failed(large == null ? small : large);
        wait.setVisibility(there || failed && b != null ? View.GONE : View.VISIBLE);
        wait.say(failed ? getResources().getText(R.string.screenshot_failed) : null);
    }
}
