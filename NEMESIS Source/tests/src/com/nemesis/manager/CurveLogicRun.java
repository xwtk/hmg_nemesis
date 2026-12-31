package com.nemesis.manager;

/** Runs Curve on the host (curve_logic_test.py). The numbers are what a browser gives for the same curves. */
public final class CurveLogicRun {
    private static void near(String what, double got, double want) {
        if (Math.abs(got - want) > 0.002) throw new AssertionError(what + ": " + got + ", not " + want);
    }

    public static void main(String[] args) {
        Curve[] all = {Curve.UP, Curve.TONE, Curve.CALM, Curve.AWAY, Curve.SHUT, Curve.LAG, Curve.REACH, Curve.KNOB, Curve.PUSH,
                Curve.SPIN, Curve.FLY, Curve.EASE};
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
        beam();
        System.out.println("OK: curves");
    }

    /** The mockup's own formulas, worked out by hand. */
    private static void beam() {
        near("a line before it starts", Beam.head(0, 0), -0.05);
        near("a line half way", Beam.head(0.5f, 0), 0.65);
        near("the last line is all in", Beam.head(8 / 7f, 0.27f), 1.35);
        near("its end before it starts", Beam.tail(0, 0.27f), -0.02);
        near("its end half way", Beam.tail(0.5f, 0), 0.3925);
        near("the last line is all out", Beam.tail(8 / 7f, 0.27f), 1.08);
        near("behind the tip", Beam.seen(0.5f, 0.6f, -0.02f), 1);
        near("before the tip", Beam.seen(0.62f, 0.6f, -0.02f), 0);
        near("gone already", Beam.seen(0.2f, 1.35f, 0.3f), 0);
        near("at rest there is no light", Beam.lit(1, 1.35f, -0.02f), 0);
        near("light at the tip", Beam.lit(0.6f, 0.6f, -0.02f), 1);
        near("light behind it", Beam.lit(0.47f, 0.6f, -0.02f), 0.2176);
        near("light at the end", Beam.lit(0.3f, 1.35f, 0.3f), 1);
        near("the logo's light", Beam.rim(100, 85), 1);
        near("its tail", Beam.rim(100, 52), 0.55);
        near("before it", Beam.rim(100, 110), 0);
        near("after it", Beam.rim(100, 20), 0);
        near("it comes up", Beam.strength(0), 0);
        near("it is there", Beam.strength(100), 1);
        near("it goes out", Beam.strength(Beam.TURN), 0);
        near("down at the side", Beam.down(90), 0.5);
        near("down at the bottom", Beam.down(180), 1);
        near("down past it", Beam.down(Beam.TURN), 1.4);
    }
}
