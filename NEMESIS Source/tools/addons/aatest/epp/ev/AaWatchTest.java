package epp.ev;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

/**
 * Aa.Watcher's rule (Android Auto's trip from epp.Nav into Precondition) against a fake car: a charger starts it, a plain stop,
 * an inactive status or a trip older than 60 s stops it. Run: tools/addons/README.md
 */
public class AaWatchTest {
    static int fails;

    static void check(String what, boolean ok) {
        if (!ok) fails++;
        System.out.println((ok ? "ok   " : "FAIL ") + what);
    }

    static class Fake implements Precondition.Car {
        long now = 100000;
        final List<String> calls = new ArrayList<String>();

        public int ready() { return 1; }
        public int setting() { return 2; }
        public int indicator() { return 0; }
        public void route(int km) { calls.add("km " + km); }
        public void time(int min) { calls.add("min " + min); }
        public void station(int a, int b) { calls.add("station " + a + "," + b); }
        public long now() { return now; }
        public void pause(long ms) { now += ms; }
        String take() { String s = calls.toString(); calls.clear(); return s; }
    }

    public static void main(String[] a) throws Exception {
        Fake car = new Fake();
        Precondition p = new Precondition(null, car, new Executor() {
            public void execute(Runnable r) { r.run(); }
        });
        Aa.Watcher w = new Aa.Watcher(null, Class.forName("epp.Nav"), p, null);
        final long up = android.os.SystemClock.uptimeMillis();

        w.step();
        check("nothing heard yet: nothing sent", car.calls.isEmpty() && p.state().equals("off"));

        epp.Nav.status = 1;
        epp.Nav.at = up;
        epp.Nav.meters = 8000;
        epp.Nav.seconds = 600;
        epp.Nav.charger = false;
        w.step();
        check("active, a plain stop: nothing sent", car.calls.isEmpty());

        epp.Nav.charger = true;
        w.step();
        check("a DC charger next: km, min, then the station once: " + car.calls, car.take().equals("[km 8, min 10, station 2,3]"));
        w.step();
        check("the next update does not start again", car.calls.isEmpty());

        epp.Nav.status = 3;
        w.step();
        check("rerouting: still wanted", car.calls.isEmpty() && !p.state().equals("off"));

        epp.Nav.status = 2;
        w.step();
        check("status inactive: stopped: " + car.calls, car.take().equals("[km 2047, min 1023, station 0,0]"));

        epp.Nav.status = 1;
        w.step();
        check("active again: started again", car.take().equals("[km 8, min 10, station 2,3]"));
        epp.Nav.charger = false;
        w.step();
        check("the next stop is not a charger: stopped", car.take().equals("[km 2047, min 1023, station 0,0]"));

        epp.Nav.charger = true;
        w.step();
        car.take();
        epp.Nav.at = up - 61000;
        w.step();
        check("last trip over 60 s old: stopped", car.take().equals("[km 2047, min 1023, station 0,0]"));
        w.step();
        check("and nothing more", car.calls.isEmpty());

        if (fails > 0) {
            System.out.println(fails + " failed");
            System.exit(1);
        }
        System.out.println("all watcher tests passed");
    }
}
