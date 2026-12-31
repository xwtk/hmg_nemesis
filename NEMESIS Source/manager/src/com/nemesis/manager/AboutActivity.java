package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

import java.io.File;

/** About: the version with its update check, over the lines, and the way to Donate. */
public class AboutActivity extends Page {
    /** The large version number; null when the page could not be shown. */
    private Version version;
    private Lines lines;
    /** The update the daily check (or Check for Updates) downloaded and was not installed yet, and its version. */
    private File ready;
    private String readyVersion;
    /** An update is looked for; and what the last look said. */
    private boolean checking;
    private String said = "";

    /** How long the version is held down for the easter egg. */
    private static final int HOLD_MS = 5000;
    private Bounce bounce;
    private final Runnable held = new Runnable() {
        public void run() {
            bounce = Bounce.over(AboutActivity.this);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!open(ABOUT, false, getString(R.string.about), 0, R.layout.about_body)) return;
        lines = Lines.behind(this);
        version = (Version) findViewById(R.id.about_version);
        version.say(UpdateRule.shown(Ui.versionName(this)));
        findViewById(R.id.btn_donate).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(AboutActivity.this, DonateActivity.class));
            }
        });
        show();
    }

    @Override
    void came() {
        lines.enter();
    }

    /** Again each time: an update popup may have been answered "not now" meanwhile. */
    @Override
    protected void onResume() {
        super.onResume();
        if (version == null) return;
        final int g = gen;
        background(new Runnable() {
            public void run() {
                File zip = UpdateService.ready(AboutActivity.this);
                final String v = zip == null ? null : UpdateService.zipVersion(zip);
                final File f = v == null ? null : zip;
                post(g, new Runnable() {
                    public void run() {
                        if (f == null ? ready == null : f.equals(ready) && v.equals(readyVersion)) return;
                        ready = f;
                        readyVersion = v;
                        show();
                    }
                });
            }
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(held);
        if (bounce != null) bounce.close();
    }

    @Override
    public void onBackPressed() {
        if (bounce == null || !bounce.close()) super.onBackPressed();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        int what = e.getActionMasked();
        if (what == MotionEvent.ACTION_DOWN && onVersion(e)) handler.postDelayed(held, HOLD_MS);
        else if (what != MotionEvent.ACTION_MOVE || !onVersion(e)) handler.removeCallbacks(held);
        return super.dispatchTouchEvent(e);
    }

    private boolean onVersion(MotionEvent e) {
        if (version == null || bounce != null && bounce.getParent() != null) return false;
        Rect r = new Rect();
        return version.getGlobalVisibleRect(r) && r.contains((int) e.getX(), (int) e.getY());
    }

    /** Check for Updates; with an update downloaded, "1.18.0 is ready to install" and Update. */
    private void show() {
        final File f = ready;
        final String v = readyVersion;
        ((TextView) findViewById(R.id.about_note)).setText(checking ? getString(R.string.checking_updates) : f == null ? said
                : getString(R.string.update_ready_sum).replace("%s", UpdateRule.shown(v)));
        Btn b = (Btn) findViewById(R.id.btn_update);
        b.setText(f == null ? R.string.check_updates : R.string.update);
        b.usable(!checking);
        b.look(Btn.MAIN).setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) {
                if (f == null) {
                    check();
                    return;
                }
                // The question the daily check asks
                startActivity(new Intent(AboutActivity.this, DialogActivity.class)
                        .putExtra("nemesis_mode", "confirm_online_update")
                        .putExtra("nemesis_path", f.getPath()).putExtra("nemesis_name", v));
            }
        });
    }

    /** The light goes round the logo meanwhile. That there is nothing is said here; the popup is for an update, which it
     *  downloads, and for why it cannot be told. */
    private void check() {
        checking = true;
        show();
        ((Disc) findViewById(R.id.logo)).look(true);
        final Context app = getApplicationContext();
        background(new Runnable() {
            public void run() {
                Intent ask = new Intent(app, DialogActivity.class).putExtra("nemesis_mode", "update_check");
                try {
                    // One on a USB drive goes before the portal's
                    if (!"update".equals(Cli.fields(Cli.run("usb-info")).get("type")) && UpdateService.none(app)) ask = null;
                } catch (Throwable t) {
                    CrashLog.note("update.log", "check failed: " + t);
                    ask.putExtra("nemesis_mode", "result_fail").putExtra("nemesis_message",
                            app.getString(Portal.connected(app) ? R.string.update_no_answer : R.string.update_offline));
                }
                final Intent popup = ask;
                ui(new Runnable() {
                    public void run() {
                        checking = false;
                        said = popup == null ? getString(R.string.up_to_date) : "";
                        ((Disc) findViewById(R.id.logo)).look(false);
                        show();
                        // Not over what the user has gone on to
                        if (popup != null && resumed) startActivity(popup);
                    }
                });
            }
        });
    }
}
