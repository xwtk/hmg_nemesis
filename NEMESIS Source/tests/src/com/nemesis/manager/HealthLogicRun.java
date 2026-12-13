package com.nemesis.manager;

/** Host checks for what the Manager shows of `nemesis health` (Health). Run by tests/health_logic_test.py. */
public class HealthLogicRun {
    private static int fails;

    private static void check(boolean ok, String what) {
        if (ok) return;
        fails++;
        System.err.println("FAIL: " + what);
    }

    public static void main(String[] args) {
        Health.State s = Health.parse("safe=0\n");
        check(s != null && s.kind == Health.OK, "safe=0 alone is OK");

        check(Health.parse("ERR Cannot run program") == null, "a CLI error hides the row");
        check(Health.parse("") == null, "no output hides the row");
        check(Health.parse(null) == null, "null hides the row");
        check(Health.parse("safe=x\n") == null, "a bad number hides the row");
        check(Health.parse("safe=9\n") == null, "an unknown reason hides the row");
        check(Health.parse("service=a/b\n") == null, "no safe line hides the row");

        s = Health.parse("safe=2\nlast=enhanced.projection|Enhanced Phone | Projection\nservice=a/b\n");
        check(s != null && s.kind == Health.SAFE && s.safe == 2, "safe mode comes first");
        check(s != null && "Enhanced Phone | Projection".equals(s.lastName), "a name keeps its bar");

        s = Health.parse("safe=1\nlast=only.id\n");
        check(s != null && s.safe == 1 && "only.id".equals(s.lastName), "a last line without a name shows the id");

        s = Health.parse("nemesis: note\r\nsafe=0\r\nservice=wireless.projection/keep\r\nservice=x/y\r\nservice=\r\n");
        check(s != null && s.kind == Health.SERVICE && s.services.size() == 2, "two failed services");
        check(s != null && "wireless.projection/keep".equals(s.services.get(0)), "service name without CR");

        if (fails > 0) System.exit(1);
        System.out.println("health logic ok");
    }
}
