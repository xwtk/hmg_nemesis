package com.nemesis.manager;

/** Where the light is that runs along a line (Lines) or round the logo (Disc), and how bright. The website's numbers.
 *  Tested without Android (tests/curve_logic_test.py). */
final class Beam {
    /** How far a light goes round the logo, in degrees from its top, and how long it is. */
    static final int TURN = 244, LONG = 72;
    /** How much of the way a line's light still shines behind its tip. */
    private static final float SHINE = 0.26f, TIP = 0.012f;

    private Beam() {
    }

    static float clamp(float v) {
        return Math.max(0, Math.min(1, v));
    }

    /** How far a line has run in, in widths of the view, when t of its time is over: from just before the left edge to
     *  well past the right one. late: how much later than the first line it starts. */
    static float head(float t, float late) {
        float q = clamp(t - late * 0.48f);
        return -0.05f + 1.4f * (q * q * (3 - 2 * q) * 0.7f + q * 0.3f);
    }

    /** The same for its end as it runs out; below 0 it has not started. */
    static float tail(float t, float late) {
        float q = clamp(t - late * 0.5f);
        return -0.02f + 1.1f * (q * q * (3 - 2 * q) * 0.5f + q * q * 0.5f);
    }

    /** How much of a line there is at x. */
    static float seen(float x, float head, float tail) {
        return tail >= 0 && x < tail ? 0 : clamp((head + TIP - x) / TIP);
    }

    /** How much light is on it there: most at its two ends. */
    static float lit(float x, float head, float tail) {
        return Math.max(x > head ? 0 : shine(head - x), tail < 0 || x < tail ? 0 : shine(x - tail));
    }

    private static float shine(float away) {
        return (float) Math.pow(clamp(1 - away / SHINE), 2.2);
    }

    /** How bright the logo's edge is `at` degrees from its top, on either side, with the light's front at turn. */
    static float rim(float turn, float at) {
        float d = turn - at;
        if (d <= 0 || d >= LONG) return 0;
        return d < 10 ? d / 10 : d < 20 ? 1 : d < 48 ? 1 - 0.45f * (d - 20) / 28 : 0.55f * (LONG - d) / 24;
    }

    /** It comes up at the top, and goes out after the bottom. */
    static float strength(float turn) {
        return clamp(Math.min(turn / 14, (TURN - turn) / 56));
    }

    /** How far down the logo that front is, in heights of it; after the bottom it goes on. */
    static float down(float turn) {
        return turn < 180 ? (float) (1 - Math.cos(Math.toRadians(turn))) / 2 : 1 + (turn - 180) / 64 * 0.4f;
    }
}
