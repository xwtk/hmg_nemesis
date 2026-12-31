package com.nemesis.manager;

import android.os.SystemClock;
import android.view.View;

/** A movement: at() is called for each frame until its time is over. */
abstract class Move implements Runnable {
    /** Longer between two frames, and the unit was busy, with a new page's first picture mostly: the movement goes on
     *  from where it stood, instead of being over before it was seen. */
    private static final int BUSY_MS = 100, FRAME_MS = 16;
    private final View v;
    private final int ms;
    private float past;
    private long last;
    private boolean on;

    Move(View v, int ms) {
        this.v = v;
        this.ms = ms;
    }

    /** past: how many ms of it are over, at most all. */
    abstract void at(float past);

    /** It is over, or was ended. */
    void over() {
    }

    final Move start() {
        return from(0);
    }

    final Move from(float past) {
        this.past = past;
        on = true;
        last = 0;
        if (past >= ms) {
            end();
        } else {
            at(past);
            v.postOnAnimation(this);
        }
        return this;
    }

    public final void run() {
        if (!on) return;
        long now = SystemClock.uptimeMillis();
        if (last != 0) past += now - last > BUSY_MS ? FRAME_MS : now - last;
        last = now;
        if (past >= ms) {
            end();
            return;
        }
        at(past);
        v.postOnAnimation(this);
    }

    /** The same moment again: what moves has been laid out anew. */
    final void again() {
        if (on) at(past);
    }

    /** To its end at once. */
    final void end() {
        if (!on) return;
        stop();
        at(ms);
        over();
    }

    /** It stays where it is. */
    final void stop() {
        on = false;
        v.removeCallbacks(this);
    }

    final boolean on() {
        return on;
    }
}
