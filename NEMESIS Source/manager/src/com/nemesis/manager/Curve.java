package com.nemesis.manager;

/** How a movement goes over its time: the website's curves, CSS's cubic-bezier, which Android 4.4 does not have. Tested
 *  without Android (tests/curve_logic_test.py). */
class Curve {
    /** Comes in fast and settles; the same, softer; slow at both ends; leaves slowly, and slower still; stays behind. */
    static final Curve UP = new Curve(.22, 1, .36, 1), TONE = new Curve(.33, 1, .68, 1), CALM = new Curve(.37, 0, .63, 1),
            AWAY = new Curve(.32, 0, .67, 0), SHUT = new Curve(.64, 0, .78, 0), LAG = new Curve(.45, 0, .15, 1),
            REACH = new Curve(.22, .7, .2, 1), KNOB = new Curve(.2, .8, .2, 1);
    /** A light's round; the logo's way to its corner; CSS's plain ease. */
    static final Curve SPIN = new Curve(.45, .05, .4, 1), FLY = new Curve(.6, 0, .12, 1), EASE = new Curve(.25, .1, .25, 1);
    /** A page that pushes the other one out: nearly all of the way in the middle of its time. */
    static final Curve PUSH = new Curve(0, 0, 1, 1) {
        @Override
        double of(double t) {
            return t < 0.5 ? Math.pow(2, 20 * t - 10) / 2 : 1 - Math.pow(2, 10 - 20 * t) / 2;
        }
    };
    private final double x1, y1, x2, y2;

    private Curve(double x1, double y1, double x2, double y2) {
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x2;
        this.y2 = y2;
    }

    /** How far it is, 0 to 1, when `past` ms are over of a movement of `ms` that starts after `wait`. */
    final float at(float past, float wait, float ms) {
        float t = (past - wait) / ms;
        return t <= 0 ? 0 : t >= 1 ? 1 : (float) of(t);
    }

    double of(double t) {
        double lo = 0, hi = 1;
        for (int i = 0; i < 20; i++) {
            double mid = (lo + hi) / 2;
            if (bezier(x1, x2, mid) < t) lo = mid;
            else hi = mid;
        }
        return bezier(y1, y2, hi);
    }

    private static double bezier(double a, double b, double s) {
        double r = 1 - s;
        return 3 * r * r * s * a + 3 * r * s * s * b + s * s * s;
    }
}
