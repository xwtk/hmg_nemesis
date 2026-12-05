package epp.ev;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

/** Precondition against a fake car and clock: the start, the keep-alive, the stops and the refusals. Run: README.md */
public class PreconditionTest {
    static int fails;

    static void check(String what, boolean ok) {
        if (!ok) fails++;
        System.out.println((ok ? "ok   " : "FAIL ") + what);
    }

    static class Fake implements Precondition.Car {
        int ready = 1, setting = 2, indicator = 0;
        long now = 100000;
        final List<String> calls = new ArrayList<String>();

        public int ready() { return ready; }
        public int setting() { return setting; }
        public int indicator() { return indicator; }
        public void route(int km) { calls.add("km " + km); }
        public void time(int min) { calls.add("min " + min); }
        public void station(int a, int b) { calls.add("station " + a + "," + b); }
        public long now() { return now; }
        public void pause(long ms) { now += ms; }
        String take() { String s = calls.toString(); calls.clear(); return s; }
    }

    static final Executor NOW = new Executor() {
        public void execute(Runnable r) { r.run(); }
    };

    static void tick(Precondition p, Fake car, long ms) {
        car.now += ms;
        p.tick();
    }

    public static void main(String[] a) {
        Fake car = new Fake();
        Precondition p = new Precondition(null, car, NOW);

        p.update(false, 5000, 300, "t");
        check("no charger next: nothing sent", car.calls.isEmpty() && p.state().equals("off"));

        p.update(true, 24500, 1190, "t");
        check("charger next: km (rounded up), min, then the station once: " + car.calls,
                car.take().equals("[km 25, min 20, station 2,3]") && p.state().equals("waiting"));
        p.update(true, 24000, 1150, "t");
        check("another update does not start again", car.calls.isEmpty());

        tick(p, car, 3000);
        check("3 s later: no keep-alive yet", car.calls.isEmpty());
        tick(p, car, 3000);
        check("5 s on: distance and time only: " + car.calls, car.take().equals("[km 24, min 20]"));
        car.indicator = 1;
        tick(p, car, 5000);
        check("indicator on: active, kept alive without the station event", p.state().equals("active") && car.take().equals("[km 24, min 20]"));
        tick(p, car, 5000);
        car.take();

        p.update(true, 250, 20, "t");
        check("within 300 m: stopped (route 2047, time 1023, station 0,0): " + car.calls,
                car.take().equals("[km 2047, min 1023, station 0,0]") && p.state().equals("off"));
        p.update(true, 200, 10, "t");
        check("and not started again", car.calls.isEmpty());

        // a new route: the car does it by itself
        p.update(false, 1000, 100, "t");
        car.indicator = 1;
        p.update(true, 30000, 1500, "t");
        check("the car is already conditioning: not started", car.calls.isEmpty() && p.state().equals("waiting"));
        car.indicator = 0;
        tick(p, car, 3000);
        check("it stops by itself: the next tick starts", car.take().equals("[km 30, min 25, station 2,3]"));

        // the indicator never comes on
        tick(p, car, 119000);
        car.take();
        tick(p, car, 2000);
        check("indicator not on in 2 min: stopped, timed out: " + p.state(), car.take().contains("station 0,0") && p.state().equals("timed_out"));
        p.update(true, 29000, 1400, "t");
        tick(p, car, 3000);
        check("no retry for the same charger", car.calls.isEmpty());
        p.update(false, 29000, 1400, "t");
        p.update(true, 29000, 1400, "t");
        check("a later non-charger stop lets the next charger try: " + car.calls, car.take().equals("[km 29, min 24, station 2,3]"));

        // the car ends it
        car.indicator = 1;
        tick(p, car, 3000);
        car.indicator = 0;
        tick(p, car, 3000);
        check("the car ended it: stopped, ended", car.take().contains("station 0,0") && p.state().equals("ended"));
        tick(p, car, 5000);
        check("and nothing more", car.calls.isEmpty());

        // refusals
        p.stop("test");
        p.update(false, 1, 1, "t");
        car.ready = 0;
        p.update(true, 20000, 900, "t");
        check("not READY: not started", car.calls.isEmpty());
        car.ready = 1;
        car.setting = 1;
        tick(p, car, 3000);
        check("setting off in the car: not started", car.calls.isEmpty());
        car.setting = -1;
        car.ready = -1;
        car.indicator = -1;
        tick(p, car, 3000);
        check("unreadable values never block: " + car.calls, car.take().equals("[km 20, min 15, station 2,3]"));

        // stop on guidance end, and a long silence
        p.stop("guidance ended");
        check("stop: " + car.calls, car.take().equals("[km 2047, min 1023, station 0,0]"));
        p.stop("again");
        check("a second stop sends nothing", car.calls.isEmpty());
        p.update(true, 20000, 900, "t");
        car.take();
        tick(p, car, Precondition.STALE_MS);
        check("no update for 10 min: stopped", car.take().contains("station 0,0"));

        // clamps
        p.update(false, 1, 1, "t");
        p.update(true, 9000000, 9000000, "t");
        check("km and minutes are clamped: " + car.calls, car.take().equals("[km 2046, min 1022, station 2,3]"));
        System.out.println(fails == 0 ? "all precondition tests passed" : fails + " FAILED");
        if (fails != 0) System.exit(1);
    }
}
