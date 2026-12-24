package com.nemesis.installer;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;

/**
 * The Installer screen: a read-only status view. The install itself runs in the root binary
 * (nemesis usb-install), triggered from BootReceiver's misc-service poke; there is no Proceed or
 * Decline. The binary reports through /storage/upgrade/NEMESIS-status (two lines: state, detail)
 * and brings this activity back with `am start` if the stock re-scan closes it. This activity only
 * polls that file and shows it.
 */
public class InstallerActivity extends Activity {
    private static final String STATUS = "/storage/upgrade/NEMESIS-status";
    private final Handler handler = new Handler();
    private TextView title;
    private TextView detail;
    private ProgressBar spinner;
    private long shownAt;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Prompt.catchCrashes();
        setContentView(R.layout.status);
        title = (TextView) findViewById(R.id.status_title);
        detail = (TextView) findViewById(R.id.status_detail);
        spinner = (ProgressBar) findViewById(R.id.status_spinner);
        shownAt = SystemClock.elapsedRealtime();
        Prompt.shown();
    }

    @Override
    protected void onResume() {
        super.onResume();
        poll.run();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(poll);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        Prompt.seen("touch");
        return super.onTouchEvent(e);
    }

    private final Runnable poll = new Runnable() {
        public void run() {
            render(readStatus());
            if (SystemClock.elapsedRealtime() - shownAt >= Prompt.SEEN_MS) Prompt.seen("time");
            handler.postDelayed(this, 1000);
        }
    };

    /** state -> heading; a terminal state also hides the spinner. */
    private void render(String[] status) {
        String state = status == null ? "" : status[0];
        String text = status == null ? "" : status[1];
        String heading;
        boolean busy = true;
        if ("installed".equals(state)) {
            heading = getString(R.string.st_done);
            busy = false;
        } else if ("already".equals(state)) {
            heading = getString(R.string.st_already);
            busy = false;
        } else if ("failed".equals(state) || "nostick".equals(state)) {
            heading = getString(R.string.st_problem);
            busy = false;
        } else if ("waiting".equals(state)) {
            heading = getString(R.string.st_waiting);
        } else {
            heading = getString(R.string.st_working); // starting, copying, installing, or no file yet
        }
        title.setText(heading);
        detail.setText(text);
        spinner.setVisibility(busy ? View.VISIBLE : View.GONE);
    }

    /** The two lines the binary wrote, or null until it has written any. */
    private String[] readStatus() {
        File f = new File(STATUS);
        if (!f.isFile()) return null;
        try {
            byte[] b = new byte[(int) f.length()];
            FileInputStream in = new FileInputStream(f);
            try {
                int n = 0, r;
                while (n < b.length && (r = in.read(b, n, b.length - n)) >= 0) n += r;
            } finally {
                in.close();
            }
            String[] lines = new String(b, "UTF-8").split("\n", 2);
            String state = lines.length > 0 ? lines[0].trim() : "";
            String text = lines.length > 1 ? lines[1].trim() : "";
            return new String[]{state, text};
        } catch (Throwable t) {
            return null;
        }
    }
}
