package com.nemesis.manager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What takes the room on Android's /data and on NEMESIS's own storage, in bytes, from `nemesis storage`: lines of
 *  cache|, nemesis| or package|id|, each with its two numbers. Tested on a PC (StoreLogicRun). */
final class Space {
    /** Which of the two numbers. */
    static final int DATA = 0, OWN = 1;
    long[] cache = new long[2], nemesis = new long[2];
    final Map<String, long[]> packages = new HashMap<String, long[]>();

    private Space() {
    }

    /** null when that is not what nemesis said. */
    static Space parse(String out) {
        Space s = new Space();
        boolean ok = false;
        for (String line : out.split("\n")) {
            String[] p = line.trim().split("\\|");
            long[] n;
            try {
                n = new long[] {Long.parseLong(p[p.length - 2]), Long.parseLong(p[p.length - 1])};
            } catch (RuntimeException e) {
                continue;
            }
            if (p.length == 4 && p[0].equals("package")) s.packages.put(p[1], n);
            else if (p.length == 3 && p[0].equals("cache")) s.cache = n;
            else if (p.length == 3 && p[0].equals("nemesis")) {
                s.nemesis = n;
                ok = true;
            }
        }
        return ok ? s : null;
    }

    /** The packages with something there, the largest first. */
    List<String> largest(final int at) {
        List<String> ids = new ArrayList<String>();
        for (Map.Entry<String, long[]> e : packages.entrySet()) if (e.getValue()[at] > 0) ids.add(e.getKey());
        Collections.sort(ids, new Comparator<String>() {
            public int compare(String a, String b) {
                long x = packages.get(a)[at], y = packages.get(b)[at];
                return x == y ? a.compareTo(b) : x > y ? -1 : 1;
            }
        });
        return ids;
    }

    /** What is neither NEMESIS's nor a package's, of all that is used. */
    long rest(int at, long used) {
        used -= cache[at] + nemesis[at];
        for (long[] n : packages.values()) used -= n[at];
        return Math.max(0, used);
    }

    static String percent(long part, long whole) {
        long p = whole <= 0 ? 0 : Math.round(100.0 * part / whole);
        return p == 0 && part > 0 ? "<1%" : p + "%";
    }
}
