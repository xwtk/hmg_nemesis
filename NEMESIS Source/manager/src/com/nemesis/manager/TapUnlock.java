package com.nemesis.manager;

/** Counts taps on About's version: NEED inside GAP_MS open the hidden Developer screen. Host-tested. */
final class TapUnlock {
    static final int NEED = 10;
    static final long GAP_MS = 2000;
    static final int COUNTDOWN_FROM = 4;
    private int count;
    private long last;

    /** Counts a tap at now; returns the new count, or 0 when NEED is reached and the count starts over. */
    int tap(long now) {
        if (count > 0 && (now < last || now - last > GAP_MS)) count = 0;
        last = now;
        count++;
        if (count >= NEED) {
            reset();
            return 0;
        }
        return count;
    }

    /** True from the tap COUNTDOWN_FROM on, while more taps are still needed. */
    boolean countdown(int count) {
        return count >= COUNTDOWN_FROM && count < NEED;
    }

    /** How many more taps are needed after count. */
    int remaining(int count) {
        return NEED - count;
    }

    void reset() {
        count = 0;
        last = 0;
    }
}
