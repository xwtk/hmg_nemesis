package com.nemesis.manager;

import android.os.Handler;

/** Before the restart that a package needs: nemesis waits for the answer and restarts the unit. Popups that come meanwhile wait. */
final class CountdownPopup extends Popup {
    private static final int COUNTDOWN_SEC = 15;
    /** A restart that has not come by then was put off: nemesis installs what was queued meanwhile first. */
    private static final int RESTART_MS = 15000;
    private final Handler clock = new Handler();
    private int left = COUNTDOWN_SEC;
    private final Runnable tick = new Runnable() {
        public void run() {
            if (!here()) return;
            left--;
            if (left > 0) show();
            else on.yes();
        }
    };

    CountdownPopup() {
        super(0, R.string.reboot_now);
        no = R.string.later;
    }

    @Override
    String text() {
        return on.getString(R.string.reboot_countdown, left);
    }

    @Override
    void open() {
        super.open();
        clock.postDelayed(tick, 1000);
    }

    private void show() {
        on.say(text());
        clock.postDelayed(tick, 1000);
    }

    @Override
    void yes() {
        clock.removeCallbacks(tick);
        reply("yes");
        on.progress(on.getString(R.string.rebooting));
        clock.postDelayed(new Runnable() {
            public void run() {
                if (!here()) return;
                if (Queue.busy() || on.othersWait()) on.close();
                else on.mayLeave();
            }
        }, RESTART_MS);
    }
}
