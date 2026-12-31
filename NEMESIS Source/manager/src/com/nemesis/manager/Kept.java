package com.nemesis.manager;

/** An answer of nemesis, kept for all who show it, and asked for again only when what it goes by has changed. An older
 *  answer never takes the place of a newer one. No Android here. */
abstract class Kept<T> {
    /** One that has not come by then is not waited for any more. */
    static final long LATE_MS = 30000;
    /** After no answer the next look asks again when this has passed. */
    private final long againMs;
    private volatile T now;
    /** basis() from before the last asking; null when it is to be asked for again whatever that says. */
    private volatile String by;
    /** The last asking brought no answer. */
    private volatile boolean failed;
    private volatile boolean asking, claimed;
    private volatile long askedAt;
    /** Askings are numbered: the last one, and the one that by and now are from. */
    private int last, told;
    private int stales;

    Kept(long againMs) {
        this.againMs = againMs;
    }

    /** What the answer goes by. Cheap: the main thread asks too. */
    abstract String basis();

    /** Asks nemesis; null for no answer. Not on the main thread. */
    abstract T ask();

    /** A closer look than basis(), for get(): whether now still holds. */
    boolean holds() {
        return true;
    }

    long clock() {
        return System.nanoTime() / 1000000;
    }

    /** The last answer there was; null before the first. */
    final T now() {
        return now;
    }

    final boolean failed() {
        return failed;
    }

    /** To be asked for again, whatever basis() says; also when one is on its way, which may have missed the reason. */
    final synchronized void stale() {
        stales++;
        by = null;
    }

    /** Told so, or without an answer the last time. */
    final boolean owed() {
        return by == null || failed;
    }

    /** now is what nemesis would say: nothing newer is due, or on its way. */
    final boolean settled() {
        return !claimed && !asking && same();
    }

    private boolean same() {
        String s = by;
        return s != null && !failed && s.equals(basis());
    }

    /** For a look on the main thread: in how many ms get() is due, 0 for now; -1 when it is not, or is on its way. */
    final long left() {
        if (claimed || asking && clock() - askedAt < LATE_MS || same()) return -1;
        // Unless that has changed since
        return failed && basis().equals(by) ? Math.max(0, askedAt + againMs - clock()) : 0;
    }

    /** get() is about to be called on another thread. */
    final void claim() {
        claimed = true;
    }

    /** The answer as of now; null when there is none this time. One is asked for at a time: who comes meanwhile takes that
     *  one, unless something has changed since. Not on the main thread. */
    final T get() {
        boolean waited = false;
        while (true) {
            int turn, n;
            String goes = null;
            synchronized (this) {
                claimed = false;
                try {
                    for (long left; asking && (left = askedAt + LATE_MS - clock()) > 0; waited = true) wait(left);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return null;
                }
                if (waited && failed && by != null) return null;
                n = stales;
                if (!same()) {
                    goes = basis();
                    last++;
                    asking = true;
                    askedAt = clock();
                }
                turn = last;
            }
            if (goes != null) return ask(turn, n, goes);
            if (holds()) return now;
            synchronized (this) {
                if (turn == last) by = null;
            }
        }
    }

    private T ask(int turn, int n, String goes) {
        T got = null;
        try {
            got = ask();
        } finally {
            synchronized (this) {
                if (turn == last) asking = false;
                if (turn > told) {
                    told = turn;
                    failed = got == null;
                    if (got != null) now = got;
                    by = n == stales ? goes : null;
                }
                notifyAll();
            }
        }
        return got == null ? null : now;
    }
}
