package com.nemesis.manager;

import android.graphics.Color;
import android.os.SystemClock;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;

/** Dots after a step under way, one more every half second (".", "..", "..."), so a long step shows the screen
 *  is not stuck. Those not shown yet are there but clear: the text keeps its width. */
final class Dots {
    private static final int MS = 500;

    private Dots() {
    }

    /** How many show now, 1 to 3: the clock's, so every screen moves them together. Whoever shows them looks again for
     *  the next one. */
    static int now() {
        long t = SystemClock.uptimeMillis();
        Watch.again(MS - t % MS);
        return (int) (t / MS % 3) + 1;
    }

    /** text without the dots or ellipsis it ends in, and three dots of which shown show. */
    static CharSequence after(CharSequence text, int shown) {
        String s = text.toString().trim();
        while (s.endsWith(".") || s.endsWith("\u2026")) s = s.substring(0, s.length() - 1).trim();
        SpannableStringBuilder b = new SpannableStringBuilder(s).append("...");
        if (shown < 3) b.setSpan(new ForegroundColorSpan(Color.TRANSPARENT), s.length() + shown, b.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return b;
    }
}
