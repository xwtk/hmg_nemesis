package com.nemesis.installer;

import android.app.Activity;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Process;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/**
 * The Installer screen: a read-only status view. The install itself runs in the root binary
 * (nemesis usb-install), triggered from BootReceiver's misc-service poke; there is no Proceed or
 * Decline. The binary reports through /storage/upgrade/NEMESIS-status (state, detail, boot id,
 * note) and brings this activity back with `am start` if the stock re-scan closes it, or skips that
 * while NEMESIS-front says this screen is in front. This activity only polls the status file and
 * shows it, or says the binary never started.
 */
public class InstallerActivity extends Activity {
    private static final String STATUS = "/storage/upgrade/NEMESIS-status";
    private static final String BOOT_ID = "/proc/sys/kernel/random/boot_id";
    /** This process's pid while the screen is in front. */
    private static final String FRONT = "/storage/upgrade/NEMESIS-front";
    /** No status from the binary this long after the poke: it did not start. */
    private static final long START_MS = 30000;
    private static String boot;
    private static final byte[] buf = new byte[1024];
    private final Handler handler = new Handler();
    private TextView title;
    private TextView detail;
    private TextView note;
    private View spinner;
    private long shownAt;
    private String[] last;
    private String shown;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Prompt.catchCrashes();
        build();
        shownAt = SystemClock.elapsedRealtime();
        Prompt.shown();
    }

    /** Day and night come here (configChanges=uiMode): draw the screen again in the new colours. */
    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        build();
        render(last);
    }

    private void build() {
        setContentView(R.layout.status);
        title = (TextView) findViewById(R.id.status_title);
        detail = (TextView) findViewById(R.id.status_detail);
        note = (TextView) findViewById(R.id.status_note);
        spinner = findViewById(R.id.status_spinner);
        shown = null;
    }

    @Override
    protected void onResume() {
        super.onResume();
        write(FRONT, String.valueOf(Process.myPid()));
        poll.run();
    }

    @Override
    protected void onPause() {
        super.onPause();
        new File(FRONT).delete();
        handler.removeCallbacks(poll);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        Prompt.seen("touch");
        return super.onTouchEvent(e);
    }

    private final Runnable poll = new Runnable() {
        public void run() {
            String[] now = readStatus();
            if (now != null || last == null) last = now; // empty mid-rewrite: keep what was there
            render(last);
            if (SystemClock.elapsedRealtime() - shownAt >= Prompt.SEEN_MS) Prompt.seen("time");
            handler.postDelayed(this, 1000);
        }
    };

    /** state -> heading; a terminal state also hides the spinner. */
    private void render(String[] status) {
        String state = status == null ? "" : status[0];
        String text = status == null ? "" : status[1];
        String under = status == null ? "" : status[2];
        String heading;
        boolean busy = true;
        long since = Prompt.pokedAt() >= 0 ? Prompt.pokedAt() : shownAt;
        if (status == null && SystemClock.elapsedRealtime() - since >= START_MS) {
            heading = getString(R.string.st_problem);
            text = getString(R.string.st_not_started);
            under = getString(R.string.st_not_started_note);
            busy = false;
        } else if ("installed".equals(state)) {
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
        String now = heading + '\n' + text + '\n' + under + '\n' + busy;
        if (now.equals(shown)) return; // a poll with nothing new leaves the views alone
        shown = now;
        title.setText(heading);
        detail.setText(text);
        note.setText(under);
        note.setVisibility(under.isEmpty() ? View.GONE : View.VISIBLE);
        spinner.setVisibility(busy ? View.VISIBLE : View.GONE);
    }

    /** State, detail and note as the binary wrote them this start, or null until it has. */
    private String[] readStatus() {
        String[] lines = read(STATUS).split("\n", 4);
        if (lines[0].trim().isEmpty()) return null;
        String was = lines.length > 2 ? lines[2].trim() : "";
        if (boot == null) boot = read(BOOT_ID).trim();
        if (!was.isEmpty() && !boot.isEmpty() && !was.equals(boot)) return null; // an earlier start's
        return new String[]{lines[0].trim(), lines.length > 1 ? lines[1].trim() : "",
                lines.length > 3 ? lines[3].trim() : ""};
    }

    private static String read(String path) {
        try {
            FileInputStream in = new FileInputStream(path);
            try {
                int n = 0, r;
                while (n < buf.length && (r = in.read(buf, n, buf.length - n)) > 0) n += r;
                return new String(buf, 0, n, "UTF-8");
            } finally {
                in.close();
            }
        } catch (Throwable t) {
            return "";
        }
    }

    /** World-readable, as for the QuickBoot note. */
    private static void write(String path, String text) {
        try {
            FileOutputStream out = new FileOutputStream(path);
            try {
                out.write(text.getBytes("UTF-8"));
            } finally {
                out.close();
            }
            new File(path).setReadable(true, false);
        } catch (Throwable t) {
            // no marker: the binary raises the screen at each step, as before
        }
    }
}
