package com.nemesis.manager;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class DialogActivity extends Activity {
    private String mode;
    private String sessionDir;
    private String targetId;
    private boolean usb;
    private boolean progressing;
    private boolean confirm;
    /** Set while this popup is one of FirstRun's questions, or the note that ends it. */
    private String firstKey;
    /** Longest status line that fits on one line of the card. */
    private static final int STATUS_MAX = 48;
    /** While true, poll the hooks' live status/progress files written to sessionDir. */
    private boolean tracking;
    private String progressBase = "";
    private android.os.Handler uiPoll;
    private final Runnable pollTask = new Runnable() {
        public void run() {
            if (!tracking || isFinishing()) return;
            renderJobUi();
            if (uiPoll != null) uiPoll.postDelayed(this, 400);
        }
    };
    /** Set when this popup runs the job itself rather than answering the USB handler. */
    private String localPath;
    private String targetName;
    /** Steps of a Store job waiting for the user's yes. */
    private List<StoreList.Entry> pending;
    /** Update all: one download group per package, dependencies first in each. */
    private List<List<StoreList.Entry>> pendingGroups;
    private boolean storeRisk;
    private static final int COUNTDOWN_SEC = 15;
    private int countdown;
    private final Runnable tick = new Runnable() {
        public void run() {
            if (!"reboot_countdown".equals(mode) || !confirm || isFinishing()) return;
            if (--countdown <= 0) {
                onYes();
                return;
            }
            showCountdown();
            uiPoll.postDelayed(this, 1000);
        }
    };
    /** Background checks stay quiet while this popup is on screen. */
    static volatile boolean visible;

    /** Install or update `e`. The caller adds nemesis_mode. */
    static Intent storeIntent(Context c, StoreList.Entry e) {
        Intent i = new Intent(c, DialogActivity.class);
        i.putExtra("nemesis_name", e.name);
        i.putExtra("nemesis_id", e.id);
        i.putExtra("nemesis_depends", e.depends);
        i.putExtra("nemesis_version", e.version);
        if (e.localZip.length() > 0) {
            i.putExtra("nemesis_path", e.localZip);
        } else {
            i.putExtra("nemesis_url", e.url);
            i.putExtra("nemesis_sha256", e.sha256);
            i.putExtra("nemesis_size", e.size);
        }
        if (e.isInstalled) i.putExtra("nemesis_replace", e.id);
        return i;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Ui.setLayout(this, R.layout.dialog_alert)) {
            Ui.fallbackDialog(this);
        }
        bindBand();
        sizeAsPopup();
        bind(getIntent());
    }

    @Override
    protected void onResume() {
        super.onResume();
        visible = true;
        sizeAsPopup();
    }

    @Override
    protected void onPause() {
        super.onPause();
        visible = false;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (uiPoll != null) {
            uiPoll.removeCallbacks(pollTask);
            uiPoll.removeCallbacks(tick);
        }
    }

    /** Dimmed full window with a centered card. A floating dialog window is
     *  drawn by this head unit as a panel that rises from the bottom. */
    private void sizeAsPopup() {
        Window w = getWindow();
        if (w == null) return;
        w.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT);
        WindowManager.LayoutParams lp = w.getAttributes();
        lp.gravity = Gravity.CENTER;
        lp.width = WindowManager.LayoutParams.MATCH_PARENT;
        lp.height = WindowManager.LayoutParams.MATCH_PARENT;
        lp.dimAmount = 0;
        w.setAttributes(lp);
        View card = findViewById(R.id.popup_card);
        if (card == null || card.getLayoutParams() == null) return;
        DisplayMetrics dm = getResources().getDisplayMetrics();
        // 90% of the screen, at most 590dp: about what a 1920x720 unit's card has always been. A
        // 1280x720 (8-inch) unit is just as tall, so with the same card it wraps the same lines and
        // the message fits there too. Only a screen under 655dp wide gets a narrower card.
        int width = (int) (dm.widthPixels * 0.9f);
        int cap = Ui.dp(this, 590);
        if (width > cap) width = cap;
        if (width < 1) width = cap;
        card.setMinimumWidth(0);
        card.setMinimumHeight(0);
        card.getLayoutParams().width = width;
        card.getLayoutParams().height = WindowManager.LayoutParams.WRAP_CONTENT;
        card.requestLayout();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // A popup is already up, and may be mid-job: Package Manager still shows the count.
        if ("pkg_updates".equals(intent.getStringExtra("nemesis_mode"))) return;
        setIntent(intent);
        bind(intent);
    }

    /** Fades out. This window is a task of its own (taskAffinity, so it can show over any app), and
     *  the system's task-switch animation would blank the screen behind it and slide the card away.
     *  What is behind gets no animation: it is already showing through the popup. */
    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(0, R.anim.popup_fade_out);
    }

    /** Ui.close's fallback when finish is refused: the same fade. */
    @Override
    public boolean moveTaskToBack(boolean nonRoot) {
        boolean moved = super.moveTaskToBack(nonRoot);
        overridePendingTransition(0, R.anim.popup_fade_out);
        return moved;
    }

    @Override
    public void onBackPressed() {
        if (progressing) return;
        if (confirm && firstKey != null) {
            firstRunNo();
            return;
        }
        if (confirm) writeReply("no");
        else writeReply("ok");
        closeAndContinue();
    }

    /** Declining a first-start question: remember it, and say where to change it later. */
    private void firstRunNo() {
        FirstRun.answer(this, firstKey, "no");
        Intent i = new Intent(getIntent());
        i.putExtra("nemesis_mode", "first_run_note");
        i.putExtra("nemesis_message", getString(R.string.first_run_note));
        bind(i);
    }

    /** Closes; after a first-start question's note, the next question follows. */
    private void closeAndContinue() {
        String key = confirm ? null : firstKey;
        Ui.close(this);
        if (key != null) FirstRun.next(this);
    }

    private void bind(Intent intent) {
        mode = intent.getStringExtra("nemesis_mode");
        if (mode == null) mode = "invalid";
        usb = intent.hasExtra("session_dir");
        sessionDir = intent.getStringExtra("session_dir");
        if (sessionDir == null) sessionDir = "/data/nemesis/usb-session";
        targetId = intent.getStringExtra("nemesis_id");
        firstKey = intent.getStringExtra(FirstRun.EXTRA);
        localPath = intent.getStringExtra("nemesis_path");
        String name = intent.getStringExtra("nemesis_name");
        targetName = name;
        String custom = intent.getStringExtra("nemesis_message");
        if (findViewById(R.id.message) == null || findViewById(R.id.button1) == null) {
            Ui.fallbackDialog(this);
            bindBand();
        }
        final TextView yes = (TextView) findViewById(R.id.button1);
        final TextView no = (TextView) findViewById(R.id.button2);
        if (yes == null || no == null) return;
        progressing = false;
        confirm = false;
        stopTracking();
        showChrome(true);
        if ("progress".equals(mode)) {
            showProgress(custom != null ? custom : getString(R.string.working));
            return;
        }
        if ("wipe_run".equals(mode)) {
            runWipe();
            return;
        }
        if ("update_check".equals(mode)) {
            showProgress(getString(R.string.checking_updates));
            runUpdateCheck();
            return;
        }
        if ("store_online".equals(mode)) {
            onStoreYes();
            return;
        }
        if ("install_blocked".equals(mode)) {
            // The handler has given up on this zip; from here this popup does the work.
            writeReply("ok");
            intent.removeExtra("session_dir");
            usb = false;
            onStoreYes();
            return;
        }
        if ("confirm_update_all".equals(mode)) {
            int count = intent.getIntExtra("nemesis_count", 0);
            say(count == 1 ? getString(R.string.update_all_one)
                    : getString(R.string.update_all_many).replace("%d", String.valueOf(count)));
            confirm = true;
        } else if ("pkg_updates".equals(mode)) {
            int count = intent.getIntExtra("nemesis_count", 0);
            say(count == 1 ? getString(R.string.pkg_updates_one)
                    : getString(R.string.pkg_updates_many).replace("%d", String.valueOf(count)));
            confirm = true;
        } else if ("confirm_modem".equals(mode)) {
            say(R.string.confirm_modem);
            confirm = true;
        } else if ("confirm_deps".equals(mode)) {
            say(custom);
            confirm = true;
        } else if ("confirm_online_update".equals(mode)) {
            say(R.string.update_ready);
            confirm = true;
        } else if ("confirm_store_install".equals(mode)) {
            say(about(R.string.confirm_store_install, name) + note(intent));
            confirm = true;
        } else if ("confirm_store_update".equals(mode) || "confirm_reinstall".equals(mode) || "update".equals(mode)) {
            // confirm_reinstall and update are the USB handler's questions: the handler does the work.
            say(about(R.string.confirm_store_update, name) + note(intent));
            confirm = true;
        } else if ("confirm_syswrite".equals(mode)) {
            // A download has no handler waiting, so the question names its package.
            say(about(R.string.confirm_store_install, usb ? null : name) + "\n\n" + getString(R.string.syswrite_note));
            confirm = true;
        } else if ("confirm_execute".equals(mode)) {
            say(R.string.confirm_execute);
            confirm = true;
        } else if ("confirm_install".equals(mode)) {
            say(name != null && name.length() > 0 ? getString(R.string.confirm_install_named).replace("%s", name)
                    : getString(R.string.confirm_install));
            confirm = true;
        } else if ("confirm_risk".equals(mode) || "confirm_update_risk".equals(mode)) {
            say(getString(R.string.confirm_risk) + "\n\n" + getString(R.string.risk_note));
            confirm = true;
        } else if ("confirm_update".equals(mode)) {
            say(getString(R.string.confirm_update).replace("%s", name != null ? name : ""));
            confirm = true;
        } else if ("up_to_date".equals(mode)) {
            say(R.string.up_to_date);
        } else if ("uninstall_first".equals(mode)) {
            say(name != null && name.length() > 0 ? getString(R.string.uninstall_first).replace("%s", name)
                    : getString(R.string.uninstall_first_noname));
        } else if ("confirm_open".equals(mode)) {
            say(R.string.confirm_open);
            confirm = true;
        } else if ("confirm_reboot".equals(mode)) {
            // Downloads alone are not interrupted by a restart: they start again after it.
            say(Queue.count(Queue.list(), true) > 0 ? R.string.reboot_busy : R.string.reboot_q);
            confirm = true;
        } else if ("reboot_countdown".equals(mode)) {
            confirm = true;
            countdown = COUNTDOWN_SEC;
            showCountdown();
            if (uiPoll == null) uiPoll = new android.os.Handler();
            uiPoll.removeCallbacks(tick);
            uiPoll.postDelayed(tick, 1000);
        } else if ("confirm_resume".equals(mode)) {
            boolean unclean = false;
            List<Queue.Job> jobs = Queue.list();
            for (int k = 0; k < jobs.size(); k++) {
                if ("interrupted".equals(jobs.get(k).state) && jobs.get(k).unclean) unclean = true;
            }
            say(unclean ? R.string.confirm_resume_unclean : R.string.confirm_resume);
            confirm = true;
        } else if ("wipe".equals(mode)) {
            say(R.string.wipe_q);
            confirm = true;
        } else if ("wipe2".equals(mode)) {
            say(R.string.wipe_q2);
            confirm = true;
        } else if ("confirm_uninstall".equals(mode)) {
            say(custom != null ? custom : about(R.string.confirm_uninstall, null));
            confirm = true;
        } else if ("confirm_stop".equals(mode)) {
            say(custom != null ? custom : about(R.string.confirm_stop, null));
            confirm = true;
        } else if ("confirm_clear_log".equals(mode)) {
            say(custom != null ? custom : getString(R.string.confirm_clear_log).replace("\"%s\" ", ""));
            confirm = true;
        } else if ("confirm_ota_block".equals(mode)) {
            say(R.string.confirm_block_ota);
            confirm = true;
        } else if ("confirm_selinux_off".equals(mode)) {
            say(R.string.confirm_disable_selinux);
            confirm = true;
        } else if ("confirm_adb_usb".equals(mode)) {
            say(R.string.confirm_adb_usb);
            confirm = true;
        } else if ("confirm_adb_tcp".equals(mode)) {
            say(R.string.confirm_adb_tcp);
            confirm = true;
        } else if ("wifi_warn".equals(mode)) {
            say(R.string.wifi_warn);
            confirm = true;
        } else if ("health_safe".equals(mode) || "health_service".equals(mode)) {
            String text = custom != null ? custom : "";
            // As confirm_reboot: Restart here cuts off an install or uninstall that is running.
            if ("health_safe".equals(mode) && Queue.count(Queue.list(), true) > 0)
                text += getString(R.string.reboot_busy).substring(getString(R.string.reboot_q).length());
            say(text);
            confirm = true;
        } else if ("first_run_note".equals(mode)) {
            say(custom);
        } else if ("invalid".equals(mode)) {
            say(custom != null ? custom : getString(R.string.invalid));
        } else if ("forbidden".equals(mode)) {
            say(R.string.forbidden);
        } else if ("result_ok".equals(mode)) {
            say(custom != null ? custom : getString(R.string.result_ok));
            clearUiFiles();
        } else {
            String base = custom != null ? custom : getString(R.string.result_fail);
            String err = readUiFile("ui.error");
            say(err != null && err.length() > 0 ? base + "\n" + err : base);
            clearUiFiles();
        }
        if (confirm) {
            label(yes, no);
            yes.setVisibility(View.VISIBLE);
            yes.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    onYes();
                }
            });
            no.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (firstKey != null) {
                        firstRunNo();
                        return;
                    }
                    if (!usb && "confirm_syswrite".equals(mode))
                        Downloads.drop(DialogActivity.this, getIntent().getLongExtra("nemesis_group", 0));
                    writeReply("no");
                    Ui.close(DialogActivity.this);
                }
            });
        } else {
            yes.setVisibility(View.GONE);
            no.setText(R.string.ok);
            if (no instanceof Btn) ((Btn) no).look(Btn.MAIN);
            no.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    writeReply("ok");
                    closeAndContinue();
                }
            });
        }
        wireClose();
    }

    /** What the buttons do, in a word. The first-start questions are answered: those stay yes or no. */
    private void label(TextView yes, TextView no) {
        int text = R.string.resume, look = Btn.MAIN, other = R.string.cancel;
        if (firstKey != null) {
            text = R.string.yes;
            other = R.string.no;
        } else if ("pkg_updates".equals(mode)) {
            text = R.string.view;
            other = R.string.not_now;
        } else if ("reboot_countdown".equals(mode)) {
            text = R.string.reboot_now;
            other = R.string.later;
        } else if ("confirm_store_install".equals(mode) || "confirm_install".equals(mode) || "confirm_deps".equals(mode)
                || "confirm_syswrite".equals(mode)) {
            text = R.string.install;
        } else if ("confirm_store_update".equals(mode) || "confirm_reinstall".equals(mode) || "update".equals(mode)
                || "confirm_update".equals(mode) || "confirm_online_update".equals(mode) || "confirm_update_all".equals(mode)) {
            text = R.string.update;
        } else if ("confirm_execute".equals(mode)) {
            text = R.string.run;
        } else if ("confirm_open".equals(mode)) {
            text = R.string.launch;
        } else if ("wifi_warn".equals(mode)) {
            text = R.string.open;
        } else if ("confirm_reboot".equals(mode) || "health_safe".equals(mode)) {
            text = R.string.reboot;
        } else if ("health_service".equals(mode)) {
            text = R.string.start;
        } else if ("confirm_stop".equals(mode)) {
            text = R.string.stop;
        } else if ("confirm_adb_usb".equals(mode) || "confirm_adb_tcp".equals(mode)) {
            text = R.string.turn_on;
        } else if ("confirm_uninstall".equals(mode)) {
            text = R.string.uninstall;
            look = Btn.RISK;
        } else if ("confirm_clear_log".equals(mode)) {
            text = R.string.clear_log;
            look = Btn.RISK;
        } else if ("wipe2".equals(mode)) {
            text = R.string.wipe_short;
            look = Btn.RISK;
        } else if ("wipe".equals(mode)) {
            look = Btn.RISK;
        } else if ("confirm_risk".equals(mode) || "confirm_update_risk".equals(mode)) {
            text = R.string.install_anyway;
            look = Btn.RISK;
        }
        yes.setText(text);
        no.setText(other);
        if (yes instanceof Btn) ((Btn) yes).look(look);
        if (no instanceof Btn) ((Btn) no).look(Btn.PLAIN);
    }

    private void bindBand() {
        ((TextView) findViewById(R.id.title_bar_text)).setText(R.string.title);
        View close = findViewById(R.id.btn_close);
        if (close instanceof ImageView) Ui.closeButton((ImageView) close, 42);
    }

    private void say(int res) {
        say(getString(res));
    }

    /** The question, and smaller under it whatever follows its first blank line. */
    private void say(String text) {
        TextView msg = (TextView) findViewById(R.id.message), more = (TextView) findViewById(R.id.detail);
        if (text == null) text = "";
        int end = more == null ? -1 : text.indexOf("\n\n");
        if (msg != null) msg.setText(end < 0 ? text : text.substring(0, end));
        if (more == null) return;
        more.setText(end < 0 ? "" : text.substring(end + 2));
        more.setVisibility(end < 0 ? View.GONE : View.VISIBLE);
    }

    /** A question about one package; a stick's may have no name. */
    private String about(int res, String name) {
        return name != null && name.length() > 0 ? getString(res).replace("%s", name)
                : getString(res).replace("\"%s\"", getString(R.string.this_package));
    }

    /** What the page knew of the package: its size, or what is new. */
    private static String note(Intent i) {
        String note = i.getStringExtra("nemesis_note");
        return note == null || note.length() == 0 ? "" : "\n\n" + note;
    }

    private void showCountdown() {
        say(getString(R.string.reboot_countdown, countdown));
    }

    /** After a yes: asked from a page of the Manager, that page stays; else My Packages opens on id's row. */
    private void done(String id, String queued) {
        if (!getIntent().getBooleanExtra(Page.STAY, false)) openPm(this, id);
        else if (queued != null) Ui.toast(this, getString(R.string.is_queued).replace("%s", queued));
        Ui.close(this);
    }

    /** Opens My Packages on `id`'s row; installs show their progress there. */
    static void openPm(Context c, String id) {
        Intent i = new Intent(c, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (id != null) i.putExtra("focus_id", id);
        c.startActivity(i);
    }

    private void runReboot() {
        new Thread(new Runnable() {
            public void run() {
                // nemesis reboot syncs, and outside a job it is a real reboot.
                if (Cli.runRc("reboot") == 0) return;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isFinishing()) return;
                        Intent i = new Intent(getIntent());
                        i.putExtra("nemesis_mode", "result_fail");
                        // The question that led here (health_safe) is not the failure's text.
                        i.removeExtra("nemesis_message");
                        bind(i);
                    }
                });
            }
        }).start();
    }

    private void onYes() {
        if ("reboot_countdown".equals(mode)) {
            // nemesis is waiting on the reply and does the reboot.
            writeReply("yes");
            showProgress(getString(R.string.rebooting));
            return;
        }
        if ("confirm_resume".equals(mode)) {
            new Thread(new Runnable() {
                public void run() {
                    Cli.exec("queue", "resume", "all");
                }
            }).start();
            Downloads.resumeAll(this);
            done(null, null);
            return;
        }
        if ("confirm_reboot".equals(mode)) {
            showProgress(getString(R.string.rebooting));
            runReboot();
            return;
        }
        if ("health_safe".equals(mode)) {
            // Safe mode that was turned on stays until it is turned off; the other kinds end with the boot.
            final boolean off = getIntent().getIntExtra("health_safe", 0) == 1;
            showProgress(getString(R.string.rebooting));
            new Thread(new Runnable() {
                public void run() {
                    if (off) Cli.runRc("livepatch", "safe", "off");
                    runReboot();
                }
            }).start();
            return;
        }
        if ("health_service".equals(mode)) {
            if (targetId == null) {
                Ui.close(this);
                return;
            }
            runHostToggle(new String[] { "service", "start", targetId }, true);
            return;
        }
        if ("wipe".equals(mode)) {
            Intent i = new Intent(getIntent());
            i.putExtra("nemesis_mode", "wipe2");
            setIntent(i);
            bind(i);
            return;
        }
        if ("wipe2".equals(mode)) {
            runWipe();
            return;
        }
        if ("confirm_uninstall".equals(mode)) {
            showProgress(getString(R.string.working));
            runUninstall();
            return;
        }
        if ("confirm_stop".equals(mode)) {
            showProgress(getString(R.string.working));
            runStop();
            return;
        }
        if ("confirm_clear_log".equals(mode)) {
            showProgress(getString(R.string.working));
            runClearLog();
            return;
        }
        if ("confirm_online_update".equals(mode) || (localPath != null && "confirm_update".equals(mode))) {
            showJobProgress(getString(R.string.updating));
            runUpdate(localPath, false);
            return;
        }
        if ("confirm_update_risk".equals(mode)) {
            showJobProgress(getString(R.string.updating));
            runUpdate(localPath, true);
            return;
        }
        if ("pkg_updates".equals(mode)) {
            StoreActivity.openAll(this);
            Ui.close(this);
            return;
        }
        if ("confirm_modem".equals(mode)) {
            Portal.setUseTelematics(this, true);
            Ui.close(this);
            return;
        }
        if ("confirm_ota_block".equals(mode)) {
            FirstRun.answer(this, "ota", "yes");
            runHostToggle(new String[] { "ota-block", "on" }, true);
            return;
        }
        if ("confirm_selinux_off".equals(mode)) {
            FirstRun.answer(this, "selinux", "yes");
            runHostToggle(new String[] { "selinux", "off" }, true);
            return;
        }
        if ("confirm_adb_usb".equals(mode)) {
            runHostToggle(new String[] { "adb", "usb-on" }, false);
            return;
        }
        if ("confirm_adb_tcp".equals(mode)) {
            runHostToggle(new String[] { "adb", "tcp-on" }, false);
            return;
        }
        if ("wifi_warn".equals(mode)) {
            new Thread(new Runnable() {
                public void run() {
                    Cli.runRc("root", "-c", "am start -a android.net.wifi.PICK_WIFI_NETWORK");
                }
            }).start();
            Ui.close(this);
            return;
        }
        if (!usb && "confirm_syswrite".equals(mode)) {
            long group = getIntent().getLongExtra("nemesis_group", 0);
            Downloads.allow(this, group);
            done(targetId, null);
            return;
        }
        if ("confirm_update_all".equals(mode)) {
            onUpdateAll();
            return;
        }
        if ("confirm_deps".equals(mode)) {
            if (pendingGroups != null) runGroups(pendingGroups, null);
            else runJob(pending);
            return;
        }
        // A stick's confirm_risk is the handler's question: it does the install.
        if ("confirm_store_install".equals(mode) || (!usb && "confirm_risk".equals(mode))
                || "confirm_store_update".equals(mode)) {
            onStoreYes();
            return;
        }
        writeReply("yes");
        // A stick's package goes to the queue; the handler opens Package Manager on it.
        if ("confirm_install".equals(mode) || "confirm_reinstall".equals(mode) || "update".equals(mode)) {
            Ui.close(this);
            return;
        }
        // What is left from the stick is a NEMESIS update, which the handler runs.
        if ("confirm_risk".equals(mode) || "confirm_update".equals(mode)) {
            showJobProgress(getString(R.string.updating));
            return;
        }
        if ("confirm_open".equals(mode)) {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
        }
        Ui.close(this);
    }

    /** Show another mode in this same popup. */
    private void go(String nextMode, String message) {
        if (isFinishing()) return;
        Intent i = new Intent(getIntent());
        i.putExtra("nemesis_mode", nextMode);
        if (message != null) i.putExtra("nemesis_message", message);
        else i.removeExtra("nemesis_message");
        setIntent(i);
        bind(i);
    }

    private void goOnUi(final String nextMode, final String message, final String path,
                        final String name) {
        runOnUiThread(new Runnable() {
            public void run() {
                if (isFinishing()) return;
                Intent i = getIntent();
                if (path != null) i.putExtra("nemesis_path", path);
                if (name != null) i.putExtra("nemesis_name", name);
                go(nextMode, message);
            }
        });
    }

    /** Settings: the stick's update first, then the portal. */
    private void runUpdateCheck() {
        new Thread(new Runnable() {
            public void run() {
                String current = Ui.versionName(DialogActivity.this);
                Cli.Result usbInfo = Cli.exec("usb-info");
                java.util.Map<String, String> info = Cli.fields(usbInfo.out);
                String zip = info.get("path");
                if (usbInfo.rc == 0 && "update".equals(info.get("type")) && zip != null) {
                    java.util.Map<String, String> meta = Cli.fields(Cli.run("pkg-info", zip));
                    String v = meta.get("package-version");
                    if (v == null || !"nemesis.core".equals(meta.get("id"))) {
                        goOnUi("invalid", null, null, null);
                    } else if (UpdateRule.compare(v, current) <= 0) {
                        goOnUi("up_to_date", null, null, null);
                    } else {
                        goOnUi("confirm_update", null, zip, v);
                    }
                    return;
                }
                try {
                    java.io.File f = UpdateService.fetch(DialogActivity.this, new Runnable() {
                        public void run() {
                            goOnUi("progress", getString(R.string.downloading), null, null);
                        }
                    });
                    if (f == null) {
                        goOnUi("up_to_date", null, null, null);
                        return;
                    }
                    goOnUi("confirm_online_update", null, f.getPath(), UpdateService.zipVersion(f));
                } catch (Throwable t) {
                    CrashLog.note("update.log", "check failed: " + t);
                    goOnUi("result_fail", getString(R.string.update_offline), null, null);
                }
            }
        }).start();
    }

    private void runUpdate(final String path, final boolean risk) {
        new Thread(new Runnable() {
            public void run() {
                final Cli.Result r = path == null ? new Cli.Result(1, "")
                        : risk ? Cli.exec("update", "--accept-risk", path) : Cli.exec("update", path);
                if (r.rc == 20) {
                    goOnUi("confirm_update_risk", null, null, null);
                } else if (r.rc == 0) {
                    /* nemesis reboots the unit; this text shows until then. */
                    runOnUiThread(new Runnable() {
                        public void run() {
                            showProgress(getString(R.string.update_rebooting));
                        }
                    });
                } else if (r.rc == 9) {
                    goOnUi("up_to_date", null, null, null);
                } else {
                    CrashLog.note("update.log", "update rc=" + r.rc + " " + r.out);
                    goOnUi("result_fail", null, null, null);
                }
            }
        }).start();
    }

    /** Works out what the package needs before anything is downloaded or changed. */
    private void onStoreYes() {
        storeRisk = "confirm_risk".equals(mode) || getIntent().getBooleanExtra("nemesis_risk", false);
        final StoreList.Entry main = new StoreList.Entry();
        main.id = targetId != null ? targetId : "";
        main.name = targetName != null ? targetName : "";
        main.url = getIntent().getStringExtra("nemesis_url");
        main.sha256 = getIntent().getStringExtra("nemesis_sha256");
        main.size = getIntent().getLongExtra("nemesis_size", -1);
        main.localZip = localPath != null ? localPath : "";
        main.isInstalled = getIntent().hasExtra("nemesis_replace");
        main.depends = getIntent().getStringExtra("nemesis_depends");
        String ver = getIntent().getStringExtra("nemesis_version");
        main.version = ver != null ? ver : "";
        showProgress(getString(R.string.working));
        new Thread(new Runnable() {
            public void run() {
                try {
                    planStore(main);
                } catch (Throwable t) {
                    // An uncaught error here left the popup on "Please wait" with nothing happening.
                    CrashLog.note("update.log", "store plan " + main.id + ": " + t);
                    goOnUi("result_fail", null, null, null);
                }
            }
        }).start();
    }

    private void planStore(StoreList.Entry main) {
        if (main.localZip.length() > 0) {
            Cli.Result info = Cli.exec("pkg-info", main.localZip);
            Map<String, String> m = Cli.fields(info.out);
            if (m.get("id") != null) main.id = m.get("id");
            if (main.name.length() == 0 && m.get("name") != null) main.name = m.get("name");
            main.depends = m.get("depends");
            main.version = m.get("package-version") != null ? m.get("package-version") : "";
            main.isInstalled = "1".equals(m.get("installed"));
            String clash = blockedMessage(info.out, main.name);
            if (clash != null) {
                goOnUi("result_fail", clash, null, null);
                return;
            }
        }
        String banned = blacklisted(main);
        if (banned != null) {
            goOnUi("result_fail", banned, null, null);
            return;
        }
        DepPlan plan = DepPlan.of(main.id, main.depends, PkgUpdates.source(this));
        // Already downloading or queued from an earlier request: it installs first (Downloads.flush).
        java.util.Set<String> busy = Downloads.busy(this);
        for (int k = plan.steps.size() - 1; k >= 0; k--) if (busy.contains(plan.steps.get(k).id)) plan.steps.remove(k);
        for (int k = 0; k < plan.steps.size(); k++) {
            banned = blacklisted(plan.steps.get(k));
            if (banned != null) {
                goOnUi("result_fail", banned, null, null);
                return;
            }
        }
        if (!plan.conflicts.isEmpty()) {
            List<String> names = new ArrayList<String>();
            for (int k = 0; k < plan.conflicts.size(); k++) {
                String n = Cli.fields(Cli.run("pkg-info", plan.conflicts.get(k))).get("name");
                names.add(n != null ? n : plan.conflicts.get(k));
            }
            goOnUi("result_fail", named(R.string.install_conflict, main.name, bullets(names)), null, null);
            return;
        }
        if (!plan.missing.isEmpty()) {
            goOnUi("result_fail", named(R.string.deps_unmet, main.name, bullets(plan.missing)), null, null);
            return;
        }
        final List<StoreList.Entry> queue = new ArrayList<StoreList.Entry>(plan.steps);
        queue.add(main);
        if (plan.steps.isEmpty()) {
            // runJob shows the progress text, which only the UI thread may do.
            runOnUiThread(new Runnable() {
                public void run() {
                    runJob(queue);
                }
            });
            return;
        }
        List<String> lines = new ArrayList<String>();
        for (int k = 0; k < plan.steps.size(); k++) {
            StoreList.Entry e = plan.steps.get(k);
            String line = (e.name + " " + e.version).trim();
            if (e.isInstalled) line += getString(R.string.deps_update_from).replace("%s", e.installed);
            lines.add(line);
        }
        final String ask = named(R.string.confirm_deps, main.name, bullets(lines));
        runOnUiThread(new Runnable() {
            public void run() {
                pending = queue;
                pendingGroups = null;
                go("confirm_deps", ask);
            }
        });
    }

    private String named(int res, String name, String list) {
        return getString(res).replace("%n", name).replace("%s", list);
    }

    private static String bullets(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < items.size(); k++) sb.append("\n• ").append(items.get(k));
        return sb.toString();
    }

    /** NEMESIS's message when e's version is on its blacklist (nemesis blacklist), else null.
     *  No version known yet: the install checks the zip's own and refuses it (exit 27). */
    private static String blacklisted(StoreList.Entry e) {
        if (e.version == null || e.version.length() == 0) return null;
        Cli.Result r = Cli.exec("blacklist", e.id, e.version, e.name.length() > 0 ? e.name : e.id);
        String msg = r.out == null ? "" : r.out.trim();
        return r.rc == 1 && msg.length() > 0 ? msg : null;
    }

    /** The user-facing reason in install or pkg-info output, or null if it has none. */
    private String blockedMessage(String out, String name) {
        String conflicts = namesAfter(out, "conflict ");
        if (conflicts != null) return named(R.string.install_conflict, name, conflicts);
        String dependents = namesAfter(out, "dependent ");
        return dependents == null ? null : named(R.string.update_blocked, name, dependents);
    }

    /** The Store's Update all: every update found now, each planned as one Update press would be.
     *  A package that cannot be updated (conflict, missing need, blacklisted) is left out and named. */
    static Intent updateAllIntent(Context c, int count) {
        Intent i = new Intent(c, DialogActivity.class);
        i.putExtra("nemesis_mode", "confirm_update_all");
        i.putExtra("nemesis_count", count);
        return i;
    }

    private void onUpdateAll() {
        showProgress(getString(R.string.working));
        new Thread(new Runnable() {
            public void run() {
                try {
                    planUpdateAll();
                } catch (Throwable t) {
                    CrashLog.note("update.log", "update all: " + t);
                    goOnUi("result_fail", null, null, null);
                }
            }
        }).start();
    }

    private void planUpdateAll() {
        List<StoreList.Entry> updates = PkgUpdates.find(this).updates;
        int busyCount = 0;
        java.util.Set<String> claimed = Downloads.busy(this);
        final List<List<StoreList.Entry>> groups = new ArrayList<List<StoreList.Entry>>();
        List<String> skipped = new ArrayList<String>();
        List<String> extra = new ArrayList<String>();
        for (int n = 0; n < updates.size(); n++) {
            StoreList.Entry main = updates.get(n);
            if (claimed.contains(main.id)) {
                busyCount++;
                continue;
            }
            // A stick's zip: installed packages may not take this version (Update would say so).
            if (main.localZip.length() > 0
                    && blockedMessage(Cli.exec("pkg-info", main.localZip).out, main.name) != null) {
                skipped.add(main.name);
                continue;
            }
            if (blacklisted(main) != null) {
                skipped.add(main.name);
                continue;
            }
            DepPlan plan = DepPlan.of(main.id, main.depends, PkgUpdates.source(this));
            boolean bad = !plan.conflicts.isEmpty() || !plan.missing.isEmpty();
            for (int k = plan.steps.size() - 1; k >= 0 && !bad; k--) {
                StoreList.Entry d = plan.steps.get(k);
                if (claimed.contains(d.id) || d.id.equals(main.id)) plan.steps.remove(k);
                else if (blacklisted(d) != null) bad = true;
            }
            if (bad) {
                skipped.add(main.name);
                continue;
            }
            List<StoreList.Entry> g = new ArrayList<StoreList.Entry>(plan.steps);
            g.add(main);
            for (int k = 0; k < g.size(); k++) claimed.add(g.get(k).id);
            for (int k = 0; k < plan.steps.size(); k++) {
                StoreList.Entry d = plan.steps.get(k);
                String line = (d.name + " " + d.version).trim();
                if (d.isInstalled) line += getString(R.string.deps_update_from).replace("%s", d.installed);
                extra.add(line);
            }
            groups.add(g);
        }
        if (groups.isEmpty()) {
            goOnUi("result_fail", skipped.isEmpty() ? getString(busyCount > 0 ? R.string.update_all_busy : R.string.updates_empty)
                    : getString(R.string.update_all_none).replace("%s", bullets(skipped)), null, null);
            return;
        }
        final String left = skipped.isEmpty() ? null
                : getString(R.string.update_all_skipped).replace("%s", bullets(skipped));
        if (extra.isEmpty()) {
            runOnUiThread(new Runnable() {
                public void run() {
                    runGroups(groups, left);
                }
            });
            return;
        }
        final String ask = getString(R.string.update_all_deps).replace("%s", bullets(extra))
                + (left != null ? "\n\n" + left : "");
        runOnUiThread(new Runnable() {
            public void run() {
                pendingGroups = groups;
                go("confirm_deps", ask);
            }
        });
    }

    /** left: what to say of the ones that are not updated, or null. */
    private void runGroups(List<List<StoreList.Entry>> groups, String left) {
        int n = groups.size();
        for (int k = 0; k < n; k++) Downloads.start(this, groups.get(k), false);
        Ui.toast(this, getResources().getQuantityString(R.plurals.updates_queued, n, n) + (left != null ? "\n" + left : ""));
        done(null, null);
    }

    /** Dependencies first, the package last: downloads hand each zip to the queue in that order. */
    private void runJob(List<StoreList.Entry> queue) {
        Downloads.start(this, queue, storeRisk);
        StoreList.Entry last = queue.get(queue.size() - 1);
        done(last.id, last.name);
    }

    /** Through the queue, so it waits for any install and its reboot request is held. */
    private void runUninstall() {
        final String id = targetId;
        // From a damaged package's row: dropping its repair uninstalls it, and the row goes with it.
        final String repair = getIntent().getStringExtra("nemesis_seq");
        new Thread(new Runnable() {
            public void run() {
                final Cli.Result r = id == null ? new Cli.Result(1, "") : repair != null
                        ? Cli.exec("queue", "delete", repair) : Cli.exec("queue", "uninstall", id);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isFinishing()) return;
                        if (r.rc == 0) {
                            done(id, null);
                            return;
                        }
                        Intent i = new Intent(getIntent());
                        i.putExtra("nemesis_mode", "result_fail");
                        i.removeExtra("nemesis_message");
                        bind(i);
                    }
                });
            }
        }).start();
    }

    private void runStop() {
        final String name = targetId;
        new Thread(new Runnable() {
            public void run() {
                final int rc = name == null ? 1 : Cli.runRc("service", "stop", name);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isFinishing()) return;
                        // The page behind shows it stopped.
                        if (rc == 0) Ui.close(DialogActivity.this);
                        else go("result_fail", null);
                    }
                });
            }
        }).start();
    }

    private void runClearLog() {
        final String key = targetId;
        new Thread(new Runnable() {
            public void run() {
                final boolean ok = LogActivity.clear(key);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isFinishing()) return;
                        if (ok) Ui.close(DialogActivity.this);
                        else go("result_fail", null);
                    }
                });
            }
        }).start();
    }

    /** Runs one `nemesis <args>` and closes. With showResult a failure says why, and a first-start
     *  question ends on its note. */
    private void runHostToggle(final String[] args, final boolean showResult) {
        showProgress(getString(R.string.working));
        new Thread(new Runnable() {
            public void run() {
                final Cli.Result r = Cli.exec(args);
                final int rc = r.rc;
                final String why = Queue.lastLine(r.out);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isFinishing()) return;
                        if (!showResult || rc == 0 && firstKey == null) {
                            Ui.close(DialogActivity.this);
                            return;
                        }
                        Intent i = new Intent(getIntent());
                        i.putExtra("nemesis_mode", rc == 0 ? "result_ok" : "result_fail");
                        i.removeExtra("nemesis_message");
                        // nemesis says why on its last line (e.g. the kernel cannot switch SELinux).
                        if (rc != 0 && why.length() > 0)
                            i.putExtra("nemesis_message", getString(R.string.result_fail) + "\n" + why);
                        // A first-start question ends on the same note either way.
                        if (rc == 0 && i.hasExtra(FirstRun.EXTRA))
                            i.putExtra("nemesis_message",
                                    getString(R.string.result_ok) + "\n\n" + getString(R.string.first_run_note));
                        bind(i);
                    }
                });
            }
        }).start();
    }

    private void runWipe() {
        showProgress(getString(R.string.wiping) + "\n\n" + getString(R.string.working));
        new Thread(new Runnable() {
            public void run() {
                final Cli.Result r = Cli.exec(new Cli.Lines() {
                    public void line(String s) {
                        final String step = wipeStep(s);
                        if (step == null) return;
                        runOnUiThread(new Runnable() {
                            public void run() {
                                if (!isFinishing()) showProgress(getString(R.string.wiping) + "\n\n" + step);
                            }
                        });
                    }
                }, "wipe", "--confirm");
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isFinishing()) return;
                        Intent i = new Intent(getIntent());
                        if (r.rc == 0) {
                            /* nemesis reboots the unit; this text shows until then. */
                            showProgress(getString(R.string.wipe_rebooting));
                            return;
                        }
                        String blocked = blockedName(r.out);
                        i.putExtra("nemesis_mode", "result_fail");
                        if (r.rc == 3 && blocked != null)
                            i.putExtra("nemesis_message",
                                    getString(R.string.wipe_blocked).replace("%s", blocked));
                        else
                            i.removeExtra("nemesis_message");
                        bind(i);
                    }
                });
            }
        }).start();
    }

    /** Names from the "<prefix><id>|<name>" lines of native output, one per line. */
    static String namesAfter(String out, String prefix) {
        if (out == null) return null;
        StringBuilder sb = new StringBuilder();
        String[] lines = out.split("\n");
        for (int k = 0; k < lines.length; k++) {
            String ln = lines[k].trim();
            if (!ln.startsWith(prefix)) continue;
            String rest = ln.substring(prefix.length());
            int bar = rest.indexOf('|');
            String name = bar < 0 ? rest : rest.substring(bar + 1);
            if (name.length() == 0) name = rest.substring(0, bar);
            sb.append("\n\u2022 ").append(name);
        }
        return sb.length() > 0 ? sb.toString() : null;
    }

    /** Progress text for a "wipe step ..." line of nemesis wipe, else null. */
    private String wipeStep(String ln) {
        ln = ln.trim();
        if (ln.startsWith("wipe step uninstall ")) {
            String rest = ln.substring("wipe step uninstall ".length());
            int bar = rest.indexOf('|');
            String name = bar < 0 ? rest : rest.substring(bar + 1);
            if (name.length() == 0) name = rest.substring(0, bar);
            return getString(R.string.wipe_step_uninstall).replace("%s", name);
        }
        if (ln.equals("wipe step restore")) return getString(R.string.wipe_step_restore);
        if (ln.equals("wipe step remove")) return getString(R.string.wipe_step_remove);
        return null;
    }

    /** "wipe blocked <id>|<name>" from nemesis wipe. */
    static String blockedName(String out) {
        if (out == null) return null;
        String[] lines = out.split("\n");
        for (int k = 0; k < lines.length; k++) {
            String ln = lines[k].trim();
            if (!ln.startsWith("wipe blocked ")) continue;
            String rest = ln.substring("wipe blocked ".length());
            int bar = rest.indexOf('|');
            if (bar < 0) return rest;
            String name = rest.substring(bar + 1);
            return name.length() > 0 ? name : rest.substring(0, bar);
        }
        return null;
    }

    private void showProgress(String text) {
        progressing = true;
        confirm = false;
        stopTracking();
        say(text);
        showChrome(false);
        SweepBar bar = (SweepBar) findViewById(R.id.progress_bar);
        if (bar == null) return;
        bar.setPct(-1);
        bar.setVisibility(View.VISIBLE);
    }

    /** A long-running install/uninstall/update: show the base line and poll the
     *  hooks' live status and progress until the next bind replaces this view. */
    private void showJobProgress(String base) {
        progressBase = base != null ? base : "";
        // Drop any leftovers from a previous job so stale status never flashes;
        // the native also clears at job start, this just wins the race.
        clearUiFiles();
        showProgress(progressBase);
        tracking = true;
        if (uiPoll == null) uiPoll = new android.os.Handler();
        uiPoll.removeCallbacks(pollTask);
        uiPoll.post(pollTask);
    }

    /** Delete the hooks' live UI files so no stale status/error leaks into a later popup. */
    private void clearUiFiles() {
        new File(sessionDir, "ui.status").delete();
        new File(sessionDir, "ui.progress").delete();
        new File(sessionDir, "ui.eta").delete();
        new File(sessionDir, "ui.error").delete();
    }

    private void stopTracking() {
        tracking = false;
        if (uiPoll != null) uiPoll.removeCallbacks(pollTask);
        View count = findViewById(R.id.progress_count);
        View bar = findViewById(R.id.progress_bar);
        if (count != null) count.setVisibility(View.GONE);
        if (bar != null) bar.setVisibility(View.GONE);
    }

    private void renderJobUi() {
        String status = readUiFile("ui.status");
        if (status != null && status.length() > STATUS_MAX) status = status.substring(0, STATUS_MAX) + "…";
        say(status != null && status.length() > 0 ? progressBase + "\n\n" + status : progressBase);
        applyProgress(readUiFile("ui.progress"));
    }

    /** Percent or count when the hooks give one, else the bar keeps sweeping. */
    private void applyProgress(String line) {
        TextView count = (TextView) findViewById(R.id.progress_count);
        SweepBar bar = (SweepBar) findViewById(R.id.progress_bar);
        if (count == null || bar == null) return;
        int[] at = Jobs.progress(line);
        bar.setPct(at == null ? -1 : at[0]);
        count.setText(at == null ? "" : Eta.join(at[2] == 0 ? at[0] + "%" : at[1] + "/" + at[2],
                Eta.job(this, new File(sessionDir), "dialog:" + progressBase)));
        count.setVisibility(at == null ? View.GONE : View.VISIBLE);
    }

    /** First line of a hook UI file in sessionDir, or null. */
    private String readUiFile(String name) {
        try {
            java.io.FileInputStream in = new java.io.FileInputStream(new File(sessionDir, name));
            try {
                byte[] buf = new byte[1024];
                int n = in.read(buf);
                if (n <= 0) return null;
                String s = new String(buf, 0, n, "UTF-8");
                int nl = s.indexOf('\n');
                if (nl >= 0) s = s.substring(0, nl);
                return s.trim();
            } finally {
                in.close();
            }
        } catch (Throwable t) {
            return null;
        }
    }

    private void showChrome(boolean show) {
        int vis = show ? View.VISIBLE : View.GONE;
        View bar = findViewById(R.id.btn_bar);
        if (bar != null) bar.setVisibility(vis);
        View close = findViewById(R.id.btn_close);
        if (close != null) close.setVisibility(vis);
        View foot = findViewById(R.id.popup_foot);
        if (foot != null) foot.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    private void wireClose() {
        View c = findViewById(R.id.btn_close);
        if (c == null) return;
        c.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (progressing) return;
                if (confirm) writeReply("no");
                else writeReply("ok");
                Ui.close(DialogActivity.this);
            }
        });
    }

    private void writeReply(String value) {
        if (!usb) return;
        File dir = new File(sessionDir);
        dir.mkdirs();
        dir.setReadable(true, false);
        dir.setWritable(true, false);
        dir.setExecutable(true, false);
        writeOne(new File(dir, "reply"), value);
        // The countdown has its own session; the USB handler must not read its answer.
        if (!"reboot_countdown".equals(mode)) writeOne(new File("/data/nemesis/usb-session/reply"), value);
    }

    private void writeOne(File f, String value) {
        try {
            File parent = f.getParentFile();
            if (parent != null) {
                parent.mkdirs();
                parent.setWritable(true, false);
                parent.setExecutable(true, false);
            }
            FileOutputStream fos = new FileOutputStream(f);
            fos.write((value + "\n").getBytes("UTF-8"));
            fos.close();
            f.setReadable(true, false);
            f.setWritable(true, false);
        } catch (Exception ignored) {
        }
    }
}
