package com.nemesis.manager;

/** Runs Curve on the host (curve_logic_test.py). The numbers are what a browser gives for the same curves. */
public final class CurveLogicRun {
    private static void near(String what, double got, double want) {
        if (Math.abs(got - want) > 0.002) throw new AssertionError(what + ": " + got + ", not " + want);
    }

    public static void main(String[] args) {
        Curve[] all = {Curve.UP, Curve.TONE, Curve.CALM, Curve.AWAY, Curve.SHUT, Curve.LAG, Curve.REACH, Curve.KNOB, Curve.PUSH};
        for (Curve c : all) {
            near("start", c.at(0, 0, 200), 0);
            near("before its time", c.at(50, 100, 200), 0);
            near("end", c.at(300, 100, 200), 1);
            near("after its time", c.at(9999, 100, 200), 1);
            float last = 0;
            for (int ms = 0; ms <= 200; ms++) {
                float at = c.at(ms, 0, 200);
                if (at < last - 1e-4 || at > 1) throw new AssertionError("goes back at " + ms + ": " + at + " after " + last);
                last = at;
            }
        }
        near("calm is even", Curve.CALM.of(0.5), 0.5);
        near("calm's halves", Curve.CALM.of(0.2) + Curve.CALM.of(0.8), 1);
        // motion.css's --push, of which each 40th is written out
        near("push 10/40", Curve.PUSH.of(0.25), 0.0156);
        near("push 16/40", Curve.PUSH.of(0.4), 0.125);
        near("push 20/40", Curve.PUSH.of(0.5), 0.5);
        near("push 24/40", Curve.PUSH.of(0.6), 0.875);
        // bezier(.33,1,.68,1) at s = .5: x = 3/8 * (.33 + .68) + 1/8, y = 7/8
        near("tone", Curve.TONE.of(0.50375), 0.875);
        near("shut", Curve.SHUT.of(0.6575), 0.125);
        System.out.println("OK: curves");
    }
}
