package com.nemesis.manager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Host checks for the home screen's health row (Health). Run by tests/health_logic_test.py. */
public class HealthLogicRun {
    private static int fails;

    private static void check(boolean ok, String what) {
        if (ok) return;
        fails++;
        System.err.println("FAIL: " + what);
    }

    private static Queue.Job job(String action, String state, String id, String name) {
        Queue.Job j = new Queue.Job();
        j.action = action;
        j.state = state;
        j.id = id;
        j.name = name;
        return j;
    }

    public static void main(String[] args) {
        List<String> none = new ArrayList<String>();

        Health.State s = Health.parse("safe=0\n", none);
        check(s != null && s.kind == Health.OK, "safe=0 alone is OK");

        check(Health.parse("ERR Cannot run program", none) == null, "a CLI error hides the row");
        check(Health.parse("", none) == null, "no output hides the row");
        check(Health.parse(null, none) == null, "null hides the row");
        check(Health.parse("safe=x\n", none) == null, "a bad number hides the row");
        check(Health.parse("safe=9\n", none) == null, "an unknown reason hides the row");
        check(Health.parse("service=a/b\n", none) == null, "no safe line hides the row");

        s = Health.parse("safe=2\nlast=enhanced.projection|Enhanced Phone | Projection\nservice=a/b\n",
                Arrays.asList("Map Pack"));
        check(s != null && s.kind == Health.SAFE && s.safe == 2, "safe mode comes first");
        check(s != null && "enhanced.projection".equals(s.lastId), "last id");
        check(s != null && "Enhanced Phone | Projection".equals(s.lastName), "a name keeps its bar");

        s = Health.parse("safe=1\nlast=only.id\n", none);
        check(s != null && s.safe == 1 && "only.id".equals(s.lastName), "a last line without a name shows the id");

        s = Health.parse("safe=0\nservice=a/b\n", Arrays.asList("Map Pack"));
        check(s != null && s.kind == Health.REPAIR && s.repairs.size() == 1, "repair comes before services");

        s = Health.parse("nemesis: note\r\nsafe=0\r\nservice=wireless.projection/keep\r\nservice=x/y\r\nservice=\r\n", none);
        check(s != null && s.kind == Health.SERVICE && s.services.size() == 2, "two failed services");
        check(s != null && "wireless.projection/keep".equals(s.services.get(0)), "service name without CR");

        List<Queue.Job> jobs = new ArrayList<Queue.Job>();
        jobs.add(job("repair", "interrupted", "a.b", "A B"));
        jobs.add(job("repair", "running", "c.d", "C D"));
        jobs.add(job("install", "interrupted", "e.f", "E F"));
        jobs.add(job("repair", "failed", "g.h", ""));
        List<String> r = Health.repairs(jobs);
        check(r.size() == 2 && "A B".equals(r.get(0)) && "g.h".equals(r.get(1)), "repairs: waiting repair jobs only, id when unnamed");

        if (fails > 0) System.exit(1);
        System.out.println("health logic ok");
    }
}
