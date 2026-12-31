package com.nemesis.manager;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * The card on which every question, note and progress shows, over the Manager or any other app, and the popups that wait for
 * their turn on it. "nemesis_mode" says which one it is: what that says and what its buttons do is a Popup (Popups.of).
 * With a "session_dir" it is nemesis that asks (the USB handler), and waits for the answer in a file there.
 */
public class DialogActivity extends Activity {
    /** Extra: this one comes after a popup that is open, not in its place. */
    static final String WAITS = "nemesis_waits";
    /** Extra: when the popup came. */
    static final String ASKED = "nemesis_asked";
    /** What is on the card; null once that is closed. */
    Popup popup;
    /** It works on something: there are no buttons. mayLeave: not even that holds the user, as nothing has been changed yet, and a slow
     *  connection can hold it up. */
    private boolean progressing, mayLeave;
    /** Looks at how far that is, until something else is on the card. */
    private Watch.Eye live;
    /** Popups that follow the open one: those that can wait, and any that come while a restart counts down. */
    private final List<Intent> waiting = new ArrayList<Intent>();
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
        if (listed(getIntent())) {
            Ui.close(this);
            return;
        }
        if (!Ui.setLayout(this, R.layout.dialog_alert)) Ui.fallbackDialog(this);
        wire();
        sizeAsPopup();
        stamp(getIntent());
        bind(getIntent());
    }

    /** The USB handler asks about a package that the USB side of My Packages, on screen now, lists with its button: no
     *  need for a popup too, and the handler can stop waiting. */
    private boolean listed(Intent i) {
        if (!is(i, "confirm_install") && !is(i, "confirm_reinstall") || !MainActivity.usbShown(this)) return false;
        Stick.arrived();
        Popup.reply(i, "manager");
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        visible = true;
        AutoLaunch.stir();
        sizeAsPopup();
    }

    @Override
    protected void onPause() {
        super.onPause();
        visible = false;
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
        still();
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
        stamp(intent);
        if (isFinishing()) {
            // It came while this popup was closing, which would take it along.
            show(this, intent);
            return;
        }
        // A popup is already up, and may be mid-job: My Packages still shows the count. Only an older count makes way,
        // or the question about the USB drive before this one.
        boolean count = is(intent, "pkg_updates"), restart = is(intent, "reboot_countdown");
        boolean drive = ofDrive(intent), older = shows("pkg_updates") || drive && asking() && ofDrive(getIntent());
        // Instead of the drive before it: the answer to that one would now be taken for this one's.
        if (fromDrive(intent)) for (int i = waiting.size() - 1; i >= 0; i--) if (fromDrive(waiting.get(i))) waiting.remove(i);
        if ((drive || count) && !older) {
            if (!drive) return;
            // Nothing else tells of a drive that went in: after this one.
            intent.putExtra(WAITS, true);
        }
        if (shows("reboot_countdown") && !restart || popup != null && intent.getBooleanExtra(WAITS, false)) {
            waiting.add(intent);
            return;
        }
        // What only lacks a yes asks again after the one that takes its place, but for a drive before this one.
        if (asking() && popup.comesBack() && !(fromDrive(getIntent()) && fromDrive(intent))) waiting.add(0, getIntent().putExtra(WAITS, true));
        bind(intent);
    }

    private static boolean is(Intent i, String mode) {
        return mode.equals(i.getStringExtra("nemesis_mode"));
    }

    private boolean shows(String mode) {
        return popup != null && is(getIntent(), mode);
    }

    /** A question is on the card, and not answered yet. */
    private boolean asking() {
        return popup != null && popup.yes != 0 && !progressing;
    }

    boolean othersWait() {
        return !waiting.isEmpty();
    }

    /** Whether i is StickService's question about a USB drive that went in: about its packages, or its only one. */
    private static boolean ofDrive(Intent i) {
        String kind = String.valueOf(i.getStringExtra("nemesis_mode"));
        return i.getBooleanExtra("nemesis_usb", false) && (kind.equals("pkg_updates") || kind.startsWith("confirm_store_"));
    }

    /** Whether i is about the USB drive that is in: StickService's question, or the USB handler's popup. */
    static boolean fromDrive(Intent i) {
        return ofDrive(i) || i.hasExtra("session_dir") && !is(i, "reboot_countdown");
    }

    /** A question that waited is over: its drive is out again, or no longer has anything to ask about. */
    private boolean over(Intent i) {
        return ofDrive(i) ? StickService.over(this) : fromDrive(i) && Popups.of(i).yes != 0 && Stick.mounts().length() == 0;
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

    /** Puts the popup that i asks for on the card. */
    void bind(Intent i) {
        setIntent(i);
        if (findViewById(R.id.message) == null || findViewById(R.id.button1) == null) {
            Ui.fallbackDialog(this);
            wire();
        }
        progressing = false;
        still();
        showChrome(true);
        for (int part : new int[] {R.id.button3, R.id.feedback_choices, R.id.feedback_custom}) showPart(part, false);
        popup = Popups.of(i);
        popup.on = this;
        popup.ask = i;
        popup.id = i.getStringExtra("nemesis_id");
        popup.name = i.getStringExtra("nemesis_name");
        popup.open();
    }

    /** The title, and what the X and the buttons do for any popup. A second tap while it works or closes does nothing. */
    private void wire() {
        ((TextView) findViewById(R.id.title_bar_text)).setText(R.string.title);
        View.OnClickListener tap = new View.OnClickListener() {
            public void onClick(View v) {
                if (v.getId() == R.id.btn_close) leave(false);
                else if (popup == null || progressing) return;
                else if (v.getId() == R.id.button1) yes();
                else if (v.getId() == R.id.button2) popup.no();
                else popup.third();
            }
        };
        for (int button : new int[] {R.id.btn_close, R.id.button1, R.id.button2, R.id.button3}) {
            View v = findViewById(button);
            if (v != null) v.setOnClickListener(tap);
        }
        ImageView close = (ImageView) findViewById(R.id.btn_close);
        if (close != null) Ui.closeButton(close, 42, false);
    }

    void yes() {
        if (ofNemesis()) AutoLaunch.drive(true);
        popup.yes();
    }

    /** The USB handler's or StickService's: packages that start by themselves wait for these. */
    private boolean ofNemesis() {
        return getIntent().hasExtra("session_dir") || ofDrive(getIntent());
    }

    @Override
    public void onBackPressed() {
        leave(true);
    }

    /** The X, or the Back key: what is in progress goes only when it may be left. */
    private void leave(boolean back) {
        if (popup == null) {
            close();
        } else if (progressing) {
            if (!mayLeave) return;
            if (popup.fetch != null) popup.fetch.end(true);
            close();
        } else if (back) {
            popup.back();
        } else {
            popup.leave();
        }
    }

    /** Done with this question: the next one that waits, or none. Every way out of a popup comes through here. */
    void close() {
        if (ofNemesis()) AutoLaunch.drive(false);
        if (popup != null) popup.closed();
        popup = null;
        progressing = false;
        while (!waiting.isEmpty() && over(waiting.get(0))) waiting.remove(0);
        if (waiting.isEmpty()) Ui.close(this);
        else show(this, waiting.remove(0));
    }

    /** After a yes: asked from a page of the Manager, that page stays; else My Packages opens on id's row. */
    void done(String id) {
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

    /** The text, and smaller under it whatever follows its first blank line. */
    void say(String text) {
        TextView msg = (TextView) findViewById(R.id.message), more = (TextView) findViewById(R.id.detail);
        int end = more == null ? -1 : text.indexOf("\n\n");
        msg.setText(end < 0 ? text : text.substring(0, end));
        if (more != null) Ui.say(more, end < 0 ? "" : text.substring(end + 2));
    }

    /** Names a button; null: it is not there. look: Btn's. */
    TextView button(int id, CharSequence text, int look) {
        TextView b = (TextView) findViewById(id);
        if (b == null) return null;
        b.setText(text);
        b.setContentDescription(null);
        b.setVisibility(text == null ? View.GONE : View.VISIBLE);
        if (b instanceof Btn) ((Btn) b).look(look);
        return b;
    }

    /** It works on something: text, and a bar that sweeps until bar() knows more. */
    void progress(String text) {
        progressing = true;
        mayLeave = false;
        still();
        say(text);
        showChrome(false);
        bar(-1, "");
        showPart(R.id.progress_bar, true);
    }

    /** After progress: the X and Back may close it. */
    void mayLeave() {
        mayLeave = true;
        showPart(R.id.btn_close, true);
    }

    /** Progress of something that asks the portal, which can take long: it may be left. */
    Portal.Fetch waitForPortal(int text) {
        progress(getString(text));
        mayLeave();
        return new Portal.Fetch();
    }

    /** After progress: eye looks at how far it is and says so with bar(). */
    void live(Watch.Eye eye) {
        live = eye;
        Watch.open(this, eye);
    }

    /** pct: -1 while it is not known. */
    void bar(int pct, String count) {
        TextView t = (TextView) findViewById(R.id.progress_count);
        if (t == null) return;
        ((SweepBar) findViewById(R.id.progress_bar)).setPct(pct);
        Ui.say(t, count);
    }

    private void still() {
        Watch.close(live);
        live = null;
        showPart(R.id.progress_count, false);
        showPart(R.id.progress_bar, false);
    }

    private void showChrome(boolean show) {
        showPart(R.id.btn_bar, show);
        showPart(R.id.btn_close, show);
        showPart(R.id.popup_foot, !show);
    }

    private void showPart(int id, boolean show) {
        View v = findViewById(id);
        if (v != null) v.setVisibility(show ? View.VISIBLE : View.GONE);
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

    static int reasonLabel(String reason) {
        if ("not_working".equals(reason)) return R.string.feedback_reason_not_working;
        if ("crashed".equals(reason)) return R.string.feedback_reason_crashed;
        if ("hard_to_use".equals(reason)) return R.string.feedback_reason_hard_to_use;
        return R.string.feedback_reason_unit_issues;
    }
}
