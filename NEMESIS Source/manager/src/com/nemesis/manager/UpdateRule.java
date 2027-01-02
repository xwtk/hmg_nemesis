package com.nemesis.manager;

/** When the 24 h update check and the New Year greeting are due, and how versions compare. No Android. */
final class UpdateRule {
    static final long PERIOD_MS = 24L * 60 * 60 * 1000;
    /** 2016-01-01. The unit reads 2015 until it has real time. */
    static final long CLOCK_SANE_MS = 1451606400000L;

    private UpdateRule() {
    }

    static boolean clockSane(long nowWall) {
        return nowWall >= CLOCK_SANE_MS;
    }

    /** lastWall and lastElapsed are from the last successful check; 0 means none. */
    static boolean due(long nowWall, long lastWall, long nowElapsed, long lastElapsed) {
        if (!clockSane(nowWall)) {
            // Only this boot's own clock can be trusted, and elapsed restarts at boot.
            return lastElapsed == 0 || nowElapsed < lastElapsed
                    || nowElapsed - lastElapsed >= PERIOD_MS;
        }
        return lastWall == 0 || nowWall < lastWall || nowWall - lastWall >= PERIOD_MS;
    }

    /** The greeting: on January 1 (month from 0, as Calendar's), until it was answered in that year. Never before
     *  2027: until the unit has real time, every start is on January 1, 2015. */
    static boolean newYear(int year, int month, int day, int answered) {
        return year >= 2027 && month == 0 && day == 1 && year != answered;
    }

    /** A NEMESIS version as people read it: 1.18 for 1.18.0. */
    static String shown(String v) {
        return v == null ? null : v.replaceFirst("^(\\d+\\.\\d+)\\.0$", "$1");
    }

    /**
     * May Manager use this connection? Only the built-in modem is kept off: any other is welcome, whichever package brings
     * it and whatever its name. iface is what the traffic goes out on, activeType ConnectivityManager's, -1 for none, and
     * modem the interface that Android has for mobile data, or null.
     * The unit can report a hotspot as mobile, so a name known for one goes before what Android says.
     * shortcut: a telematics modem named usb* or eth* would pass. Units so far have rmnet0.
     */
    static boolean networkAllowed(boolean telematics, int activeType, String iface, String modem) {
        if (telematics) return true;
        if (nameIn(iface, SIM_IFACES)) return false;
        if (nameIn(iface, HOTSPOT_IFACES)) return true;
        boolean other = activeType == 1 || activeType == 7 || activeType == 9; // Wi-Fi, Bluetooth, Ethernet
        if (iface == null) return other;
        // On mobile data and no word of its interface: this may be it.
        return !iface.equals(modem) && (other || activeType == -1 || modem != null);
    }

    /** clat is what Android puts on top of a modem that only has IPv6. */
    private static final String[] SIM_IFACES = {
        "rmnet", "ccmni", "pdp", "ppp", "wwan", "qmi", "cdma", "uwbr", "clat"
    };
    private static final String[] HOTSPOT_IFACES = { "wlan", "bnep", "usb", "rndis", "ncm", "eth", "en" };

    private static boolean nameIn(String iface, String[] prefixes) {
        if (iface == null) return false;
        for (int i = 0; i < prefixes.length; i++) {
            if (iface.startsWith(prefixes[i])) return true;
        }
        return false;
    }

    /** Java form of native dep_spec_match: any, >=v, <=v, a-b or an exact version. */
    static boolean specMatch(String spec, String have) {
        if (spec == null || spec.length() == 0 || "any".equals(spec)) return true;
        if (have == null || !have.matches("[0-9]+(\\.[0-9]+)*")) return false;
        if (spec.startsWith(">=")) return compare(have, spec.substring(2)) >= 0;
        if (spec.startsWith("<=")) return compare(have, spec.substring(2)) <= 0;
        int dash = spec.indexOf('-');
        if (dash >= 0) {
            return compare(have, spec.substring(0, dash)) >= 0
                    && compare(have, spec.substring(dash + 1)) <= 0;
        }
        return compare(have, spec) == 0;
    }

    /** Dotted numeric compare, like native ver_cmp. */
    static int compare(String a, String b) {
        String[] x = (a == null ? "" : a.trim()).split("\\.");
        String[] y = (b == null ? "" : b.trim()).split("\\.");
        int n = Math.max(x.length, y.length);
        for (int i = 0; i < n; i++) {
            int p = i < x.length ? number(x[i]) : 0;
            int q = i < y.length ? number(y[i]) : 0;
            if (p != q) return p < q ? -1 : 1;
        }
        return 0;
    }

    private static int number(String s) {
        int v = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') break;
            v = v * 10 + (c - '0');
        }
        return v;
    }
}
