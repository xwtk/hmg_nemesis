package com.nemesis.manager;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.InputFilter;
import android.text.InputType;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.util.SparseArray;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Every question, note and progress card that shows over the Manager or over any other app. "nemesis_mode"
 * says which one: bind() puts it on the card, label() names its buttons and onYes() is what a yes does.
 * An answer may lead to the next one on the same card (go). With a "session_dir" it is the USB handler that
 * asks, and it waits for the answer in a file there (writeReply).
 */
public class DialogActivity extends Activity {
    /** Extra: this one comes after a popup that is open, not in its place. */
    static final String WAITS = "nemesis_waits";
    /** Extra: when the popup came. The USB handler waits a minute for its answer; this leaves room for
     *  the popup's own start. */
    private static final String ASKED = "nemesis_asked";
    private static final long HANDLER_WAITS_MS = 45000;
    /** The questions about one package, whose nemesis_id is that package's. */
    private static final List<String> ABOUT_ONE = Arrays.asList("confirm_store_install", "confirm_store_update",
            "confirm_store_downgrade", "confirm_install", "confirm_reinstall", "confirm_risk", "confirm_syswrite", "confirm_try",
            "confirm_uninstall");
    private String mode;
    private String sessionDir;
    private String targetId;
    private boolean usb;
    /** The version asked about is older than the installed one. */
    private boolean downgrade;
    private boolean confirm;
    private boolean progressing;
    /** A feedback card button was pressed: a second tap in the same card does nothing. */
    private boolean answered;
    /** Nothing has been changed yet: what is in progress may be left, as a slow connection can hold it up. */
    private boolean leave;
    /** Goes up when another question takes this one's place. What the old one was doing goes on without the
     *  card (ui), and shows its result after the new one (end). */
    private volatile int turn;
    /** Set while this popup is one of FirstRun's questions, or the note that ends it. */
    private String firstKey;
    /** Longest status line that fits on one line of the card. */
    private static final int STATUS_MAX = 48;
    /** While true, show the hooks' live status/progress files written to sessionDir. */
    private boolean tracking;
    private String progressBase = "";
    /** What was asked of the portal, stopped when the user leaves; NEMESIS's own update on its way, and
     *  whether the card shows it now. */
    private Portal.Fetch fetch;
    private boolean fetching;
    private android.os.Handler uiPoll;
    private final Watch.Eye eye = new Watch.Eye() {
        public void look() {
            if (!tracking || isFinishing()) return;
            if (fetching) renderDownload();
            else renderJobUi();
        }
    };
    /** Set when this popup runs the job itself rather than answering the USB handler. */
    private String localPath;
    private String targetName;
    /** Installs that wait for the user's yes to what else goes in, by the number in their question (PLAN). */
    private static final SparseArray<InstallPlan> PLANS = new SparseArray<InstallPlan>();
    private static final String PLAN = "nemesis_plan";
    private static int plans;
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
    /** Popups that follow the open one: those that can wait, and any that come while a restart counts down. */
    private final List<Intent> waiting = new ArrayList<Intent>();
    /** A restart that has not come by then was put off: nemesis installs what was queued meanwhile first. */
    private static final int RESTART_MS = 15000;
    private final Runnable noRestart = new Runnable() {
        public void run() {
            if (!"reboot_countdown".equals(mode) || !progressing) return;
            if (Queue.busy() || !waiting.isEmpty()) close();
            else mayLeave();
        }
    };
    /** Background checks stay quiet while this popup is on screen. */
    static volatile boolean visible;
    private static final int GROW_MS = 350, SHRINK_MS = 175;
    /** It has just been opened. */
    private boolean growing;
    /** Not null once it closes: only after this Android is told (finish). */
    private Move shrink;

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
        if (listed(getIntent())) {
            mode = "";
            Ui.close(this);
            return;
        }
        if (!Ui.setLayout(this, R.layout.dialog_alert)) {
            Ui.fallbackDialog(this);
        }
        bindBand();
        sizeAsPopup();
        stamp(getIntent());
        bind(getIntent());
        if (findViewById(R.id.popup_card) == null) return;
        growing = true;
        new Move(findViewById(R.id.popup_card), GROW_MS) {
            @Override
            void at(float past) {
                if (shrink == null) size(Curve.TONE.at(past, 0, GROW_MS));
            }
        }.start();
    }

    /** How much of the card is there, 0 to 1: it is four fifths of its size at first, and see-through like the veil. */
    private void size(float far) {
        View card = findViewById(R.id.popup_card);
        card.setScaleX(0.8f + 0.2f * far);
        card.setScaleY(0.8f + 0.2f * far);
        card.setAlpha(far);
        card.setLayerType(far < 1 ? View.LAYER_TYPE_HARDWARE : View.LAYER_TYPE_NONE, null);
        ((View) card.getParent()).getBackground().mutate().setAlpha(Math.round(255 * far));
    }

    /** While it shrinks it is closed for everyone but Android. */
    @Override
    public boolean isFinishing() {
        return shrink != null || super.isFinishing();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        return shrink != null || super.dispatchTouchEvent(e);
    }

    /** What is opened from a popup that closes is in front of it, as ever. */
    @Override
    public void startActivity(Intent i) {
        if (shrink != null) shrink.end();
        super.startActivity(i);
    }

    /** As Page's. */
    @Override
    public View onCreateView(String name, Context c, AttributeSet a) {
        View v = Look.text(name, c, a);
        return v != null ? v : super.onCreateView(name, c, a);
    }

    /** The USB handler asks about a package that the USB side of My Packages, on screen now, lists with its button: no
     *  need for a popup too. The handler takes no answer for a no, once the drive is out or its minute is over. */
    private boolean listed(Intent i) {
        String m = i.getStringExtra("nemesis_mode");
        if (!"confirm_install".equals(m) && !"confirm_reinstall".equals(m) || !MainActivity.usbShown(this)) return false;
        Stick.arrived();
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        visible = true;
        AutoLaunch.stir();
        sizeAsPopup();
        // It comes by itself, without Android's way of changing to another task
        if (growing) overridePendingTransition(0, 0);
        growing = false;
    }

    @Override
    protected void onPause() {
        super.onPause();
        visible = false;
        if (shrink != null) shrink.end();
    }

    /** Not in onPause: by now a popup that follows this one is up. */
    @Override
    protected void onStop() {
        super.onStop();
        AutoLaunch.stir();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Watch.close(eye);
        if (uiPoll != null) {
            uiPoll.removeCallbacks(tick);
            uiPoll.removeCallbacks(noRestart);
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
        // 90% of the screen, at most 540dp. A 1280x720 (8-inch) unit is as tall as a 1920x720 one, so with the
        // same card it wraps the same lines and the message fits there too.
        int width = (int) (dm.widthPixels * 0.9f);
        int cap = Ui.dp(this, 540);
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
        stamp(intent);
        if (shrink != null && !super.isFinishing()) {
            // Android would not finish it (Ui.close), and it was put behind everything: it is back
            shrink = null;
            size(1);
        }
        if (isFinishing()) {
            // It came while this popup was closing, which would take it along.
            show(this, intent);
            return;
        }
        // A popup is already up, and may be mid-job: My Packages still shows the count. Only an older count makes way,
        // or the question about the USB drive before this one.
        String next = intent.getStringExtra("nemesis_mode");
        boolean drive = ofDrive(intent), older = "pkg_updates".equals(mode) || drive && confirm && ofDrive(getIntent());
        // Instead of the drive before it. The USB handler's own popup is about the one that is in now, too.
        if (drive || intent.hasExtra("session_dir") && !"reboot_countdown".equals(next))
            for (int i = waiting.size() - 1; i >= 0; i--) if (ofDrive(waiting.get(i))) waiting.remove(i);
        if ((drive || "pkg_updates".equals(next)) && !older) {
            if (!drive) return;
            // Nothing else tells of a drive that went in: after this one.
            intent.putExtra(WAITS, true);
        }
        boolean counting = "reboot_countdown".equals(mode) && (confirm || progressing) && !"reboot_countdown".equals(next);
        if (counting || (mode.length() > 0 && intent.getBooleanExtra(WAITS, false))) {
            waiting.add(intent);
            return;
        }
        // An install that only lacks a yes asks again after the one that takes its place.
        if (confirm && !usb && ("confirm_syswrite".equals(mode) || "confirm_deps".equals(mode)))
            waiting.add(0, getIntent().putExtra(WAITS, true));
        turn++;
        fetch = null;
        setIntent(intent);
        bind(intent);
    }

    /** The card shrinks, and then it is closed; one that is not in front any more only fades out. This window is a task of
     *  its own (taskAffinity, so it can show over any app), and the system's task-switch animation would blank the screen
     *  behind it and slide the card away. What is behind gets no animation: it is already showing through the popup. */
    @Override
    public void finish() {
        if (shrink == null && visible && findViewById(R.id.popup_card) != null) {
            shrink = new Move(findViewById(R.id.popup_card), SHRINK_MS) {
                @Override
                void at(float past) {
                    size(1 - Curve.SHUT.at(past, 0, SHRINK_MS));
                }

                @Override
                void over() {
                    Ui.close(DialogActivity.this);
                }
            }.start();
            return;
        }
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
        if (shrink != null) return;
        if (progressing) {
            leave();
            return;
        }
        if (confirm && firstKey != null) {
            firstRunNo();
            return;
        }
        if (confirm) writeReply("no");
        else writeReply("ok");
        closeAndContinue();
    }

    /** Closes what is in progress, when it may be left. */
    private void leave() {
        if (!leave) return;
        if (fetch != null) fetch.end(true);
        close();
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
        close();
        if (key != null) FirstRun.next(this);
    }

    private static void stamp(Intent i) {
        if (!i.hasExtra(ASKED)) i.putExtra(ASKED, SystemClock.elapsedRealtime());
    }

    /** Opens a popup in front. Asked for by an activity that is no longer on top (openPm came before),
     *  Android 4.4 leaves it behind the page: the app asks. */
    static void show(Context c, Intent popup) {
        popup.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.getApplicationContext().startActivity(popup);
    }

    /** Done with this question: the next one that waits, or none. Every way out of a popup comes through here. */
    private void close() {
        if (usb || ofDrive(getIntent())) AutoLaunch.drive(false);
        PLANS.remove(getIntent().getIntExtra(PLAN, 0));
        mode = "";
        confirm = progressing = false;
        turn++;
        while (!waiting.isEmpty() && ofDrive(waiting.get(0)) && StickService.over(this)) waiting.remove(0);
        if (waiting.isEmpty()) Ui.close(this);
        else show(this, waiting.remove(0));
    }

    /** Whether i is StickService's question about a USB drive that went in. */
    private static boolean ofDrive(Intent i) {
        String m = i.getStringExtra("nemesis_mode");
        return i.getBooleanExtra("nemesis_usb", false) && ("pkg_updates".equals(m) || "confirm_store_install".equals(m)
                || "confirm_store_update".equals(m));
    }

    /** The icon of the package a question is about; none for null, or where the Manager has not seen it. */
    private void who(String id) {
        ImageView v = (ImageView) findViewById(R.id.who);
        if (v == null) return;
        String icon = id == null ? "" : Icons.forId(id);
        v.setVisibility(icon.length() > 0 ? View.VISIBLE : View.GONE);
        if (icon.length() > 0) Icons.set(v, icon);
    }

    private void bind(Intent intent) {
        who(null);
        mode =intent.getStringExtra("nemesis_mode");
        if (mode == null) mode = "invalid";
        usb = intent.hasExtra("session_dir");
        downgrade = "confirm_store_downgrade".equals(mode) || "confirm_reinstall".equals(mode) && replaced(intent) < 0;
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
        // Over the Manager's own pages it is plain who asks
        findViewById(R.id.title_bar_text).setVisibility(intent.getBooleanExtra(Page.STAY, false) ? View.GONE : View.VISIBLE);
        // Set for thumbs, which have no text
        yes.setContentDescription(null);
        progressing = false;
        confirm = false;
        stopTracking();
        showChrome(true);
        View third = findViewById(R.id.button3);
        if (third != null) third.setVisibility(View.GONE);
        View choices = findViewById(R.id.feedback_choices);
        if (choices != null) choices.setVisibility(View.GONE);
        View customBox = findViewById(R.id.feedback_custom);
        if (customBox != null) customBox.setVisibility(View.GONE);
        if ("feedback_prompt".equals(mode) || "feedback_down".equals(mode) || "feedback_custom".equals(mode)) {
            bindFeedback(intent, yes, no);
            return;
        }
        if ("update_check".equals(mode)) {
            runUpdateCheck();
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
        if ("pkg_updates".equals(mode)) {
            int count = intent.getIntExtra("nemesis_count", 0);
            boolean usb = intent.getBooleanExtra("nemesis_usb", false), fresh = intent.getBooleanExtra("nemesis_new", false);
            int one = fresh ? R.string.usb_new_one : usb ? R.string.usb_updates_one : R.string.pkg_updates_one;
            int many = fresh ? R.string.usb_new_many : usb ? R.string.usb_updates_many : R.string.pkg_updates_many;
            say(count == 1 ? getString(one) : getString(many).replace("%d", String.valueOf(count)));
            confirm = true;
        } else if ("confirm_modem".equals(mode)) {
            say(R.string.confirm_modem);
            confirm = true;
        } else if ("feedback_up".equals(mode)) {
            say(about(R.string.feedback_confirm_up, name));
            confirm = true;
        } else if ("confirm_feedback_off".equals(mode)) {
            say(R.string.confirm_feedback_off);
            confirm = true;
        } else if ("confirm_deps".equals(mode) || "confirm_update_all".equals(mode) || "confirm_clear_cache".equals(mode)
                || "confirm_setting".equals(mode) || "confirm_settings_reset".equals(mode)) {
            say(custom);
            confirm = true;
        } else if ("confirm_online_update".equals(mode)) {
            say(core(R.string.update_ready, name));
            confirm = true;
        } else if ("confirm_store_install".equals(mode)) {
            say(ofDrive(intent) ? found(name, note(intent)) : about(R.string.confirm_store_install, name) + note(intent));
            confirm = true;
        } else if ("confirm_store_update".equals(mode) || "confirm_store_downgrade".equals(mode)
                || "confirm_reinstall".equals(mode)) {
            // confirm_reinstall is the USB handler's question: the handler does the work.
            say(about(downgrade ? R.string.confirm_store_downgrade : R.string.confirm_store_update, name) + note(intent)
                    + versions(intent));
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
            say(R.string.confirm_risk);
            confirm = true;
        } else if ("confirm_try".equals(mode)) {
            say(about(R.string.confirm_try, name));
            confirm = true;
        } else if ("confirm_update".equals(mode)) {
            say(core(R.string.confirm_update, name));
            confirm = true;
        } else if ("up_to_date".equals(mode)) {
            say(R.string.up_to_date);
        } else if ("confirm_reboot".equals(mode)) {
            // Downloads alone are not interrupted by a restart: they start again after it.
            say((custom != null ? custom : getString(R.string.reboot_q)) + cutsOff());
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
            for (Queue.Job j : Queue.list()) unclean |= "interrupted".equals(j.state) && j.unclean;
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
            say((custom != null ? custom : "") + ("health_safe".equals(mode) ? cutsOff() : ""));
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
        who(ABOUT_ONE.contains(mode) ? targetId : null);
        if (confirm) {
            label(yes, no);
            yes.setVisibility(View.VISIBLE);
            yes.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (confirm) onYes(); // not a second tap while it closes
                }
            });
            no.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (!confirm) return;
                    if (firstKey != null) {
                        firstRunNo();
                        return;
                    }
                    if (!usb && "confirm_syswrite".equals(mode))
                        Downloads.drop(DialogActivity.this, getIntent().getLongExtra("nemesis_group", 0));
                    writeReply("no");
                    close();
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
        } else if (downgrade) {
            text = R.string.downgrade;
        } else if ("confirm_store_update".equals(mode) || "confirm_reinstall".equals(mode) || "confirm_update".equals(mode)
                || "confirm_online_update".equals(mode) || "confirm_update_all".equals(mode)) {
            text = R.string.update;
        } else if ("confirm_execute".equals(mode)) {
            text = R.string.run;
        } else if ("wifi_warn".equals(mode)) {
            text = R.string.open;
        } else if ("confirm_reboot".equals(mode)) {
            text = R.string.reboot;
        } else if ("health_safe".equals(mode)) {
            text = R.string.health_safe_restart;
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
        } else if ("confirm_clear_cache".equals(mode)) {
            text = R.string.clear_cache;
        } else if ("feedback_up".equals(mode)) {
            text = R.string.feedback_send;
        } else if ("confirm_feedback_off".equals(mode)) {
            text = R.string.feedback_turn_off;
            look = Btn.RISK;
        } else if ("wipe2".equals(mode)) {
            text = R.string.wipe_short;
            look = Btn.RISK;
        } else if ("wipe".equals(mode)) {
            look = Btn.RISK;
        } else if ("confirm_risk".equals(mode) || "confirm_update_risk".equals(mode)) {
            text = R.string.install_anyway;
            look = Btn.RISK;
        } else if ("confirm_try".equals(mode)) {
            text = R.string.try_anyway;
            look = Btn.RISK;
        }
        if ("confirm_settings_reset".equals(mode)) text = R.string.reset;
        yes.setText(text);
        if ("confirm_setting".equals(mode)) yes.setText(getIntent().getStringExtra("setting_button"));
        no.setText(other);
        if (yes instanceof Btn) ((Btn) yes).look(look);
        if (no instanceof Btn) ((Btn) no).look(Btn.PLAIN);
    }

    private void bindBand() {
        ((TextView) findViewById(R.id.title_bar_text)).setText(R.string.title);
        View card = findViewById(R.id.popup_card);
        if (card != null) card.setBackgroundDrawable(Look.popup(this, 26));
        View close = findViewById(R.id.btn_close);
        if (close == null) return;
        Ui.closeButton((ImageView) close, 44);
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (progressing) {
                    leave();
                    return;
                }
                writeReply(confirm ? "no" : "ok");
                close();
            }
        });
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

    /** The question about the only package on a USB drive. A note takes the place of the line that it fits this unit. */
    private String found(String name, String note) {
        String s = getString(R.string.confirm_install_named);
        int end = s.indexOf("\n\n");
        return ((note.length() == 0 || end < 0 ? s : s.substring(0, end)) + note).replace("%s", name);
    }

    /** A text about NEMESIS's update to version v; it leaves the version out when that is not known. */
    private String core(int res, String v) {
        return v != null && v.length() > 0 ? getString(res).replace("%s", UpdateRule.shown(v))
                : getString(res).replace(" to %s", "").replace(" %s", "");
    }

    /** What the page knew of the package: its size, or what is new. */
    private static String note(Intent i) {
        String note = i.getStringExtra("nemesis_note");
        return note == null || note.length() == 0 ? "" : "\n\n" + note;
    }

    /** The USB handler's drive version against the installed one: below 0 when older, 0 when either is not known. */
    private static int replaced(Intent i) {
        String v = i.getStringExtra("nemesis_version"), have = i.getStringExtra("nemesis_installed");
        return v == null || have == null || v.length() == 0 || have.length() == 0 ? 0 : UpdateRule.compare(v, have);
    }

    /** Under the USB handler's question: which version replaces which. A page's question says so in its note. */
    private String versions(Intent i) {
        if (!"confirm_reinstall".equals(mode) || replaced(i) == 0) return "";
        return "\n\n" + getString(replaced(i) < 0 ? R.string.reinstalled_older : R.string.reinstalled)
                .replace("%i", i.getStringExtra("nemesis_installed")).replace("%s", i.getStringExtra("nemesis_version"));
    }

    private void showCountdown() {
        say(getString(R.string.reboot_countdown, countdown));
    }

    /** After a yes: asked from a page of the Manager, that page stays; else My Packages opens on id's row. */
    private void done(String id) {
        if (!getIntent().getBooleanExtra(Page.STAY, false)) openPm(this, id);
        close();
    }

    /** Opens My Packages on `id`'s row; installs show their progress there. */
    static void openPm(Context c, String id) {
        Intent i = new Intent(c, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (id != null) i.putExtra("focus_id", id);
        c.startActivity(i);
    }

    private interface After {
        void ended(Cli.Result r);
    }

    /** `nemesis args`, then after on the main thread; with another question on the card, only a failure shows. */
    private void run(After after, String... args) {
        runYes(null, after, args);
    }

    /** run, for a yes to the first-start question key (null: none). It is stored as soon as the command has worked,
     *  also when another popup has taken this one's place meanwhile. */
    private void runYes(final String key, final After after, final String... args) {
        final int t = turn;
        final Intent from = getIntent();
        Page.background(new Runnable() {
            public void run() {
                final Cli.Result r = Cli.exec(args);
                if (r.rc == 0) FirstRun.answer(getApplicationContext(), key, "yes");
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (here(t)) after.ended(r);
                        else if (r.rc != 0) end(t, from, "result_fail", why(r));
                    }
                });
            }
        });
    }

    /** This popup is still up, and no other question has taken its place since turn t. */
    private boolean here(int t) {
        return t == turn && !isFinishing() && !isDestroyed();
    }

    /** On the main thread, if this popup is still the one of turn t. */
    private void ui(final int t, final Runnable r) {
        runOnUiThread(new Runnable() {
            public void run() {
                if (here(t)) r.run();
            }
        });
    }

    /** Under a question about a restart: it cuts off an install or uninstall that is running. */
    private String cutsOff() {
        return Queue.busy() ? getString(R.string.reboot_busy).substring(getString(R.string.reboot_q).length()) : "";
    }

    /** Out of safe mode, and the restart at once: until then what LivePatch changes stays off, with nothing to say so. */
    private void safeOff() {
        showProgress(getString(R.string.rebooting));
        run(new After() {
            public void ended(Cli.Result r) {
                Watch.tell();
                if (r.rc == 0) runReboot();
                else go("result_fail", why(r));
            }
        }, "livepatch", "safe", "off");
    }

    private void runReboot() {
        run(new After() {
            public void ended(Cli.Result r) {
                // nemesis reboot syncs, and outside a job it is a real reboot.
                if (r.rc != 0) go("result_fail", null);
            }
        }, "reboot");
    }

    private void onYes() {
        if (usb || ofDrive(getIntent())) AutoLaunch.drive(true);
        if ("reboot_countdown".equals(mode)) {
            // nemesis is waiting on the reply and does the reboot.
            writeReply("yes");
            showProgress(getString(R.string.rebooting));
            uiPoll.postDelayed(noRestart, RESTART_MS);
            return;
        }
        if ("confirm_resume".equals(mode)) {
            Page.background(new Runnable() {
                public void run() {
                    Cli.exec("queue", "resume", "all");
                }
            });
            Downloads.resumeAll(this);
            done(null);
            return;
        }
        if ("confirm_setting".equals(mode) || "confirm_settings_reset".equals(mode)) {
            PkgSettings s = PkgSettings.of(targetId);
            if ("confirm_setting".equals(mode)) s.press(getIntent().getStringExtra("setting_key"));
            else s.reset();
            close();
            return;
        }
        if ("health_safe".equals(mode)) {
            safeOff();
            return;
        }
        if ("confirm_reboot".equals(mode)) {
            showProgress(getString(R.string.rebooting));
            runReboot();
            return;
        }
        if ("health_service".equals(mode)) {
            if (targetId == null) {
                close();
                return;
            }
            runHostToggle("service", "start", targetId);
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
        // The USB handler's confirm_update names its zip too, but it waits for the answer and runs the update (below).
        if ("confirm_online_update".equals(mode) || (!usb && localPath != null && "confirm_update".equals(mode))) {
            showJobProgress(core(R.string.update_running, targetName));
            runUpdate(localPath, false);
            return;
        }
        if ("confirm_update_risk".equals(mode)) {
            showJobProgress(core(R.string.update_running, targetName));
            runUpdate(localPath, true);
            return;
        }
        if ("pkg_updates".equals(mode)) {
            if (getIntent().getBooleanExtra("nemesis_usb", false)) MainActivity.openUsb(this);
            else StoreActivity.openUpdates(this);
            close();
            return;
        }
        if ("confirm_modem".equals(mode)) {
            Portal.setUseTelematics(this, true);
            close();
            return;
        }
        if ("feedback_up".equals(mode)) {
            Feedback.up(this, Feedback.of(targetId, targetName, getIntent().getStringExtra("nemesis_version")));
            close();
            return;
        }
        if ("confirm_feedback_off".equals(mode)) {
            Feedback.setEnabled(this, false);
            close();
            return;
        }
        if ("confirm_ota_block".equals(mode)) {
            runFirstRunYes("ota", "ota-block", "on");
            return;
        }
        if ("confirm_selinux_off".equals(mode)) {
            runFirstRunYes("selinux", "selinux", "off");
            return;
        }
        if ("confirm_try".equals(mode)) {
            runHostToggle("queue", "resume", getIntent().getStringExtra("nemesis_seq"), "--try-anyway");
            return;
        }
        if ("confirm_clear_cache".equals(mode)) {
            runHostToggle("storage", "clear-cache");
            return;
        }
        if ("confirm_adb_usb".equals(mode)) {
            runHostToggle("adb", "usb-on");
            return;
        }
        if ("confirm_adb_tcp".equals(mode)) {
            runHostToggle("adb", "tcp-on");
            return;
        }
        if ("wifi_warn".equals(mode)) {
            Page.background(new Runnable() {
                public void run() {
                    Cli.runRc("root", "-c", "am start -a android.net.wifi.PICK_WIFI_NETWORK");
                }
            });
            close();
            return;
        }
        if (!usb && "confirm_syswrite".equals(mode)) {
            long group = getIntent().getLongExtra("nemesis_group", 0);
            Downloads.allow(this, group);
            done(targetId);
            return;
        }
        if ("confirm_update_all".equals(mode)) {
            final boolean usb = getIntent().getBooleanExtra("nemesis_usb", false);
            final String[] named = getIntent().getStringArrayExtra("nemesis_ids");
            final String[] versions = getIntent().getStringArrayExtra("nemesis_versions");
            final boolean[] drive = getIntent().getBooleanArrayExtra("nemesis_drive");
            plan(new Planner() {
                public InstallPlan make(Context app) {
                    return InstallPlan.all(app, usb, named, versions, drive);
                }
            });
            return;
        }
        if ("confirm_deps".equals(mode)) {
            InstallPlan p = PLANS.get(getIntent().getIntExtra(PLAN, 0));
            if (p != null) carryOut(turn, getIntent(), p);
            else close();
            return;
        }
        // A stick's confirm_risk is the handler's question: it does the install.
        if ("confirm_store_install".equals(mode) || (!usb && "confirm_risk".equals(mode))
                || "confirm_store_update".equals(mode) || "confirm_store_downgrade".equals(mode)) {
            onStoreYes();
            return;
        }
        // What is left from the stick is a NEMESIS update, which the handler runs. Once it has stopped
        // waiting, or the drive is out, this popup runs it, and the no keeps the handler from running it too.
        boolean update = "confirm_risk".equals(mode) || "confirm_update".equals(mode);
        if (update && (SystemClock.elapsedRealtime() - getIntent().getLongExtra(ASKED, 0) > HANDLER_WAITS_MS
                || localPath == null || !new File(localPath).exists())) {
            writeReply("no");
            getIntent().removeExtra("session_dir");
            usb = false;
            showJobProgress(core(R.string.update_running, targetName));
            runUpdate(localPath, "confirm_risk".equals(mode));
            return;
        }
        writeReply("yes");
        // A stick's package goes to the queue; the handler opens Package Manager on it.
        if ("confirm_install".equals(mode) || "confirm_reinstall".equals(mode)) {
            close();
            return;
        }
        if (update) {
            showJobProgress(core(R.string.update_running, targetName));
            return;
        }
        close();
    }

    /** Feedback questions: after an uninstall, or from My Packages. Closing one sends nothing. */
    private void bindFeedback(final Intent intent, final TextView yes, final TextView no) {
        answered = false;
        final String name = intent.getStringExtra("nemesis_name");
        final Feedback.Pending p = Feedback.of(intent.getStringExtra("nemesis_id"), name,
                intent.getStringExtra("nemesis_version"));
        final Btn third = (Btn) findViewById(R.id.button3);
        final View bar = findViewById(R.id.btn_bar);
        if ("feedback_prompt".equals(mode)) {
            say(about(R.string.feedback_uninstalled, name));
            if (bar != null) bar.setVisibility(View.VISIBLE);
            yes.setVisibility(View.VISIBLE);
            no.setVisibility(View.VISIBLE);
            thumb(yes, Glyph.THUMB_UP, R.string.feedback_up);
            no.setText(R.string.feedback_skip);
            btnLook(yes, Btn.PLAIN);
            btnLook(no, Btn.PLAIN);
            yes.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (answered) return;
                    answered = true;
                    Feedback.up(DialogActivity.this, p);
                    close();
                }
            });
            no.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (answered) return;
                    answered = true;
                    close();
                }
            });
            if (third == null) return;
            third.setVisibility(View.VISIBLE);
            thumb(third, Glyph.THUMB_DOWN, R.string.feedback_down);
            btnLook(third, Btn.PLAIN);
            third.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (answered) return;
                    answered = true;
                    go("feedback_down", null);
                }
            });
            return;
        }
        final LinearLayout choices = (LinearLayout) findViewById(R.id.feedback_choices);
        if ("feedback_down".equals(mode)) {
            say(about(R.string.feedback_what_wrong, name));
            if (bar != null) bar.setVisibility(View.GONE);
            yes.setOnClickListener(null);
            no.setOnClickListener(null);
            if (third != null) third.setOnClickListener(null);
            if (choices == null) {
                close();
                return;
            }
            choices.removeAllViews();
            choices.setVisibility(View.VISIBLE);
            for (int i = 0; i < FeedbackRule.REASONS.length; i += 2) {
                LinearLayout row = choiceRow(choices);
                row.addView(choice(row, getString(reasonLabel(FeedbackRule.REASONS[i])),
                        downRun(p, FeedbackRule.REASONS[i], false), false));
                row.addView(choice(row, getString(reasonLabel(FeedbackRule.REASONS[i + 1])),
                        downRun(p, FeedbackRule.REASONS[i + 1], false), true));
            }
            LinearLayout row = choiceRow(choices);
            row.addView(choice(row, getString(R.string.feedback_write_own), downRun(p, "", true), false));
            row.addView(choice(row, getString(R.string.feedback_skip), downRun(p, "", false), true));
            return;
        }
        // feedback_custom
        say(about(R.string.feedback_what_wrong, name));
        if (bar != null) bar.setVisibility(View.VISIBLE);
        if (third != null) third.setVisibility(View.GONE);
        final View customBox = findViewById(R.id.feedback_custom);
        final EditText field = (EditText) findViewById(R.id.feedback_text);
        if (customBox == null || field == null) {
            close();
            return;
        }
        customBox.setVisibility(View.VISIBLE);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        field.setFilters(new InputFilter[] {SettingPane.atMost(FeedbackRule.MAX_CUSTOM)});
        field.setHint(R.string.feedback_own_hint);
        field.setText("");
        yes.setVisibility(View.VISIBLE);
        no.setVisibility(View.VISIBLE);
        yes.setText(R.string.feedback_send);
        no.setText(R.string.feedback_back);
        btnLook(yes, Btn.MAIN);
        btnLook(no, Btn.PLAIN);
        yes.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (answered) return;
                answered = true;
                Feedback.down(DialogActivity.this, p, "", field.getText().toString().trim());
                close();
            }
        });
        no.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (answered) return;
                answered = true;
                go("feedback_down", null);
            }
        });
    }

    private LinearLayout choiceRow(LinearLayout parent) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        parent.addView(row);
        return row;
    }

    private Runnable downRun(final Feedback.Pending p, final String reason, final boolean custom) {
        return new Runnable() {
            public void run() {
                if (answered) return;
                answered = true;
                if (custom) {
                    go("feedback_custom", null);
                    return;
                }
                Feedback.down(DialogActivity.this, p, reason, "");
                close();
            }
        };
    }

    private Btn choice(LinearLayout row, CharSequence text, final Runnable run, boolean second) {
        Btn b = (Btn) getLayoutInflater().inflate(R.layout.feedback_choice, row, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 46), 1f);
        lp.topMargin = Ui.dp(this, 6);
        if (second) lp.leftMargin = Ui.dp(this, 10);
        b.setLayoutParams(lp);
        b.setText(text);
        b.look(Btn.PLAIN);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                run.run();
            }
        });
        return b;
    }

    static int reasonLabel(String reason) {
        if ("not_working".equals(reason)) return R.string.feedback_reason_not_working;
        if ("crashed".equals(reason)) return R.string.feedback_reason_crashed;
        if ("hard_to_use".equals(reason)) return R.string.feedback_reason_hard_to_use;
        return R.string.feedback_reason_unit_issues;
    }

    private void thumb(TextView v, String glyph, int says) {
        v.setText(Glyph.text(this, glyph, 28, ""));
        v.setContentDescription(getString(says));
    }

    private static void btnLook(TextView v, int look) {
        if (v instanceof Btn) ((Btn) v).look(look);
    }

    /** Show another mode in this same popup. */
    private void go(String nextMode, String message) {
        if (!isFinishing()) end(turn, getIntent(), nextMode, message);
    }

    /** What popup `from` of turn t leads to: on the same card, or after the one that has taken its place. */
    private void end(int t, Intent from, String nextMode, String message) {
        Intent i = new Intent(from);
        i.putExtra("nemesis_mode", nextMode);
        if (message != null) i.putExtra("nemesis_message", message);
        else i.removeExtra("nemesis_message");
        if (here(t)) {
            setIntent(i);
            bind(i);
        } else {
            show(this, i.putExtra(WAITS, true));
        }
    }

    /** Settings: the stick's update first, then the portal. */
    private void runUpdateCheck() {
        waitForPortal(R.string.checking_updates);
        final int t = turn;
        final Intent from = getIntent();
        final Portal.Fetch mine = fetch;
        Page.background(new Runnable() {
            /** path and name, when given, are the NEMESIS update it found. */
            private void found(final String nextMode, final String message, final String path, final String name) {
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (mine.stop) return; // the user closed this popup
                        if (path != null) from.putExtra("nemesis_path", path);
                        if (name != null) from.putExtra("nemesis_name", name);
                        end(t, from, nextMode, message);
                    }
                });
            }

            public void run() {
                String current = Ui.versionName(DialogActivity.this);
                Cli.Result usbInfo = Cli.exec("usb-info");
                Map<String, String> info = Cli.fields(usbInfo.out);
                String zip = info.get("path");
                if (usbInfo.rc == 0 && "update".equals(info.get("type")) && zip != null) {
                    Map<String, String> meta = Cli.fields(Cli.run("pkg-info", zip));
                    String v = meta.get("package-version");
                    int newer = v == null ? 0 : UpdateRule.compare(v, current);
                    if (v == null || !"nemesis.core".equals(meta.get("id"))) {
                        found("invalid", null, null, null);
                    } else if (newer < 0 || newer == 0 && !"1".equals(info.get("unfinished"))) {
                        found("up_to_date", null, null, null);
                    } else {
                        found("confirm_update", null, zip, v);
                    }
                    return;
                }
                try {
                    File f = UpdateService.fetch(getApplicationContext(), new Runnable() {
                        public void run() {
                            ui(t, new Runnable() {
                                public void run() {
                                    showDownload();
                                }
                            });
                        }
                    }, mine);
                    if (f == null) found("up_to_date", null, null, null);
                    else found("confirm_online_update", null, f.getPath(), UpdateService.zipVersion(f));
                } catch (Portal.Cancelled e) {
                    // The user closed this popup.
                } catch (Throwable e) {
                    CrashLog.note("update.log", "check failed: " + e);
                    found("result_fail", getString(Portal.connected(DialogActivity.this) ? R.string.update_no_answer
                            : R.string.update_offline), null, null);
                }
            }
        });
    }

    private void runUpdate(String path, boolean risk) {
        if (path == null) {
            go("result_fail", null);
            return;
        }
        After after = new After() {
            public void ended(Cli.Result r) {
                if (r.rc == 20) {
                    go("confirm_update_risk", null);
                } else if (r.rc == 0) {
                    // nemesis reboots the unit; this text shows until then.
                    showProgress(getString(R.string.update_rebooting));
                } else if (r.rc == 9) {
                    go("up_to_date", null);
                } else {
                    CrashLog.note("update.log", "update rc=" + r.rc + " " + r.out);
                    go("result_fail", null);
                }
            }
        };
        if (risk) run(after, "update", "--accept-risk", path);
        else run(after, "update", path);
    }

    /** Works out what the package needs before anything is downloaded or changed. */
    private void onStoreYes() {
        final boolean risk = "confirm_risk".equals(mode) || getIntent().getBooleanExtra("nemesis_risk", false);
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
        plan(new Planner() {
            public InstallPlan make(Context app) {
                return InstallPlan.one(app, main, risk);
            }
        });
    }

    /** Update All's question: which packages, from and to which version. Only those are updated, each from where its
     *  row has it: the Store, or a USB drive. usb: they are the drive's own updates, not the Store's. */
    static Intent updateAllIntent(Context c, List<StoreList.Entry> ups, boolean usb) {
        List<String> lines = new ArrayList<String>();
        String[] ids = new String[ups.size()], versions = new String[ids.length];
        boolean[] drive = new boolean[ids.length];
        for (int k = 0; k < ids.length; k++) {
            StoreList.Entry e = ups.get(k);
            lines.add(InstallPlan.named(c, R.string.update_line, e.name, e.version).replace("%i", e.installed));
            ids[k] = e.id;
            versions[k] = e.version;
            drive[k] = e.localZip.length() > 0;
        }
        Intent i = new Intent(c, DialogActivity.class);
        i.putExtra("nemesis_mode", "confirm_update_all");
        i.putExtra("nemesis_ids", ids);
        i.putExtra("nemesis_versions", versions);
        i.putExtra("nemesis_drive", drive);
        i.putExtra("nemesis_usb", usb);
        i.putExtra("nemesis_message", c.getString(R.string.confirm_update_all).replace("%d", String.valueOf(ups.size()))
                + "\n" + InstallPlan.bullets(lines));
        return i;
    }

    private interface Planner {
        InstallPlan make(Context app);
    }

    /** Makes the plan, which may ask the portal, then carries it out or asks about it. */
    private void plan(final Planner planner) {
        waitForPortal(R.string.working);
        final int t = turn;
        final Intent from = getIntent();
        final Portal.Fetch mine = fetch;
        Page.background(new Runnable() {
            public void run() {
                InstallPlan p;
                try {
                    p = planner.make(getApplicationContext());
                } catch (Throwable e) {
                    CrashLog.note("update.log", "install plan: " + e);
                    p = InstallPlan.refused(null);
                }
                final InstallPlan made = p;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (mine.stop) return; // the user closed this popup
                        if (made.groups.isEmpty()) {
                            end(t, from, "result_fail", made.refused);
                        } else if (made.ask != null) {
                            PLANS.put(++plans, made);
                            end(t, from.putExtra(PLAN, plans), "confirm_deps", made.ask);
                        } else {
                            carryOut(t, from, made);
                        }
                    }
                });
            }
        });
    }

    /** Its downloads hand each zip to the queue, dependencies first. t, from: as in end. */
    private void carryOut(int t, Intent from, InstallPlan p) {
        int n = p.groups.size();
        if (p.left != null && p.ask == null) {
            end(t, from, "result_ok", getResources().getQuantityString(R.plurals.updates_queued, n, n) + "\n\n" + p.left);
        } else if (here(t)) {
            List<StoreList.Entry> g = p.groups.get(0);
            done(p.all ? null : g.get(g.size() - 1).id);
        }
        // After that: Android drops a warning that Downloads sends to a popup closing behind a page.
        for (List<StoreList.Entry> g : p.groups) Downloads.start(this, g, p.risk);
    }

    /** Through the queue, so it waits for any install and its reboot request is held. */
    private void runUninstall() {
        if (targetId == null) {
            go("result_fail", null);
            return;
        }
        // From a damaged package's row: dropping its repair uninstalls it, and the row goes with it.
        final String repair = getIntent().getStringExtra("nemesis_seq");
        final String id = targetId;
        final String name = targetName != null ? targetName : "";
        final int t = turn;
        final Intent from = getIntent();
        final String[] args = repair != null ? new String[] {"queue", "delete", repair}
                : new String[] {"queue", "uninstall", id};
        Page.background(new Runnable() {
            public void run() {
                // Before the package goes, so it can still be reviewed.
                final Feedback.Pending pre = Feedback.uninstallPrompt(getApplicationContext(), id, name);
                final Cli.Result r = Cli.exec(args);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (!here(t)) {
                            if (r.rc != 0) end(t, from, "result_fail", why(r));
                            return;
                        }
                        if (r.rc != 0) {
                            go("result_fail", why(r));
                            return;
                        }
                        if (pre != null) {
                            Intent i = new Intent(from);
                            i.putExtra("nemesis_mode", "feedback_prompt");
                            i.putExtra("nemesis_id", pre.id);
                            i.putExtra("nemesis_name", pre.name);
                            i.putExtra("nemesis_version", pre.version);
                            setIntent(i);
                            bind(i);
                        } else {
                            done(id);
                        }
                    }
                });
            }
        });
    }

    private void runStop() {
        if (targetId == null) {
            go("result_fail", null);
            return;
        }
        run(new After() {
            public void ended(Cli.Result r) {
                // The page behind shows it stopped.
                if (r.rc == 0) close();
                else go("result_fail", why(r));
            }
        }, "service", "stop", targetId);
    }

    private void runClearLog() {
        final String key = targetId;
        final int t = turn;
        final Intent from = getIntent();
        Page.background(new Runnable() {
            public void run() {
                final boolean ok = LogActivity.clear(key);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (!ok) end(t, from, "result_fail", null);
                        else if (here(t)) close();
                    }
                });
            }
        });
    }

    /** Runs one `nemesis <args>` and closes. A failure says why, and a first-start question ends on its note. */
    private void runHostToggle(String... args) {
        runFirstRunYes(null, args);
    }

    /** runHostToggle for a yes to the first-start question key, from the question or from Settings. It is the answer
     *  only when the command worked: after a failure the question is still open. */
    private void runFirstRunYes(String key, String... args) {
        if (key != null) FirstRun.tried(key);
        showProgress(getString(R.string.working));
        runYes(key, new After() {
            public void ended(Cli.Result r) {
                if (r.rc != 0) go("result_fail", why(r));
                else if (firstKey == null) close();
                else go("result_ok", getString(R.string.result_ok) + "\n\n" + getString(R.string.first_run_note));
            }
        }, args);
    }

    /** nemesis says why on its last line (e.g. the kernel cannot switch SELinux). */
    private String why(Cli.Result r) {
        return (getString(R.string.result_fail) + "\n" + Queue.lastLine(r.out)).trim();
    }

    private void runWipe() {
        showProgress(getString(R.string.wiping) + "\n\n" + getString(R.string.working));
        final int t = turn;
        final Intent from = getIntent();
        Page.background(new Runnable() {
            public void run() {
                final Cli.Result r = Cli.exec(new Cli.Lines() {
                    public void line(String s) {
                        final String step = wipeStep(s);
                        if (step != null) ui(t, new Runnable() {
                            public void run() {
                                showProgress(getString(R.string.wiping) + "\n\n" + step);
                            }
                        });
                    }
                }, "wipe", "--confirm");
                // All it printed: why a package would not go
                if (r.rc != 0) CrashLog.note("update.log", "wipe rc=" + r.rc + " " + r.out);
                runOnUiThread(new Runnable() {
                    public void run() {
                        List<String> blocked = InstallPlan.names(r.out, "wipe blocked ");
                        if (r.rc != 0) end(t, from, "result_fail", r.rc != 3 || blocked.isEmpty() ? null
                                : getString(R.string.wipe_blocked).replace("%s", blocked.get(0)));
                        // nemesis reboots the unit; this text shows until then.
                        else if (here(t)) showProgress(getString(R.string.wipe_rebooting));
                    }
                });
            }
        });
    }

    /** Progress text for a "wipe step ..." line of nemesis wipe, else null. */
    private String wipeStep(String ln) {
        ln = ln.trim();
        if (ln.startsWith("wipe step uninstall ")) {
            return getString(R.string.wipe_step_uninstall).replace("%s",
                    InstallPlan.nameIn(ln.substring("wipe step uninstall ".length())));
        }
        if (ln.equals("wipe step restore")) return getString(R.string.wipe_step_restore);
        if (ln.equals("wipe step remove")) return getString(R.string.wipe_step_remove);
        return null;
    }

    private void showProgress(String text) {
        progressing = true;
        leave = false;
        confirm = false;
        stopTracking();
        say(text);
        showChrome(false);
        SweepBar bar = (SweepBar) findViewById(R.id.progress_bar);
        if (bar == null) return;
        bar.setPct(-1);
        bar.setVisibility(View.VISIBLE);
    }

    /** After showProgress: the X and Back may close it. */
    private void mayLeave() {
        leave = true;
        View close = findViewById(R.id.btn_close);
        if (close != null) close.setVisibility(View.VISIBLE);
    }

    /** Progress of something that asks the portal, which can take long: it may be left (fetch.end). */
    private void waitForPortal(int text) {
        fetch = new Portal.Fetch();
        showProgress(getString(text));
        mayLeave();
    }

    /** NEMESIS's update on its way. */
    private void showDownload() {
        showProgress(core(R.string.update_downloading, fetch.version));
        mayLeave();
        fetching = true;
        track();
    }

    private void renderDownload() {
        long cur = fetch.got, max = fetch.size;
        TextView count = (TextView) findViewById(R.id.progress_count);
        if (count == null || cur == 0) return;
        ((SweepBar) findViewById(R.id.progress_bar)).setPct(max > 0 ? (int) Math.min(100, cur * 100 / max) : -1);
        count.setText(max > 0 ? Jobs.mb(cur) + " of " + Jobs.mb(max) : Jobs.mb(cur));
        count.setVisibility(View.VISIBLE);
    }

    /** A long-running install/uninstall/update: show the base line and the
     *  hooks' live status and progress until the next bind replaces this view. */
    private void showJobProgress(String base) {
        progressBase = base != null ? base : "";
        // Drop any leftovers from a previous job so stale status never flashes;
        // the native also clears at job start, this just wins the race.
        clearUiFiles();
        showProgress(progressBase);
        track();
    }

    private void track() {
        tracking = true;
        Watch.open(this, eye);
    }

    /** Delete the hooks' live UI files so no stale status/error leaks into a later popup.
     *  While the queue works they are the running job's. */
    private void clearUiFiles() {
        if (Queue.busy()) return;
        new File(sessionDir, "ui.status").delete();
        new File(sessionDir, "ui.progress").delete();
        new File(sessionDir, "ui.error").delete();
    }

    private void stopTracking() {
        tracking = false;
        fetching = false;
        Watch.close(eye);
        View count = findViewById(R.id.progress_count);
        View bar = findViewById(R.id.progress_bar);
        if (count != null) count.setVisibility(View.GONE);
        if (bar != null) bar.setVisibility(View.GONE);
    }

    private void renderJobUi() {
        String status = readUiFile("ui.status");
        if (status != null && status.length() > STATUS_MAX) status = status.substring(0, STATUS_MAX) + "…";
        boolean step = status != null && status.length() > 0;
        say(step ? progressBase + "\n\n" + status : progressBase);
        // The step under way, or the line it goes under while there is none, ends in moving dots
        TextView last = (TextView) findViewById(step ? R.id.detail : R.id.message);
        if (last != null && last.getText().length() > 0) last.setText(Dots.after(last.getText(), Dots.now()));
        applyProgress(readUiFile("ui.progress"));
    }

    /** Percent or count when the hooks give one, else the bar keeps sweeping. */
    private void applyProgress(String line) {
        TextView count = (TextView) findViewById(R.id.progress_count);
        SweepBar bar = (SweepBar) findViewById(R.id.progress_bar);
        if (count == null || bar == null) return;
        int[] at = Jobs.progress(line);
        bar.setPct(at == null ? -1 : at[0]);
        count.setText(at == null ? "" : at[2] == 0 ? at[0] + "%" : at[1] + "/" + at[2]);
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
        // Only where no button puts it off: a first-start question's No is an answer
        View close = findViewById(R.id.btn_close);
        if (close != null) close.setVisibility(show && firstKey != null ? View.VISIBLE : View.GONE);
        View foot = findViewById(R.id.popup_foot);
        if (foot != null) foot.setVisibility(show ? View.GONE : View.VISIBLE);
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
