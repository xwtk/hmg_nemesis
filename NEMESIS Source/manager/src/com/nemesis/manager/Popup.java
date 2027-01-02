package com.nemesis.manager;

import android.content.Intent;

import java.io.File;
import java.io.FileOutputStream;

/**
 * One kind of popup: its words, the names of its buttons and what they do. Popups.of knows every kind, and DialogActivity is
 * the card it shows on. An answer may lead to the next popup (next). Another one may take its place while it works on
 * something: that goes on without the card (here), and only what has to be said comes up after the other one.
 */
class Popup {
    DialogActivity on;
    /** What opened it, with all that it knows. */
    Intent ask;
    String id, name;
    /** Its words, for when whoever opened it brought none of its own (nemesis_message). */
    final int text;
    /** The name of the yes button and its Btn look. 0: it asks nothing, there is only an OK. */
    final int yes, look;
    int no = R.string.cancel;
    /** The first-start question (FirstRun) that is answered once a yes has worked. */
    String answers;
    /** What it asks of the portal: it ends when the user leaves. */
    Portal.Fetch fetch;

    /** A note. */
    Popup(int text) {
        this(text, 0);
    }

    Popup(int text, int yes) {
        this(text, yes, Btn.MAIN);
    }

    Popup(int text, int yes, int look) {
        this.text = text;
        this.yes = yes;
        this.look = look;
    }

    /** Its words; what follows the first blank line shows smaller. */
    String text() {
        String own = ask.getStringExtra("nemesis_message");
        return own != null ? own : text == 0 ? "" : about(text, name);
    }

    /** What the yes button does, in a word. */
    String label() {
        return on.getString(yes);
    }

    /** Puts it on the card. One that needs no answer begins its work here. */
    void open() {
        on.say(text());
        if (yes == 0) {
            on.button(R.id.button1, null, look);
            on.button(R.id.button2, on.getString(R.string.ok), Btn.MAIN);
            return;
        }
        // The first-start questions are answered: those stay yes or no.
        boolean first = first() != null;
        on.button(R.id.button1, first ? on.getString(R.string.yes) : label(), look);
        on.button(R.id.button2, on.getString(first ? R.string.no : no), Btn.PLAIN);
        // With the drive out a yes could do nothing any more.
        if (ofDrive()) on.live(new Watch.Eye() {
            public void look() {
                if (here() && Stick.mounts().length() == 0) on.close();
            }
        });
    }

    /** The first button. Without anything else to do it is the answer to the USB handler, which does the work. */
    void yes() {
        reply("yes");
        on.close();
    }

    /** The second button: Cancel, or a note's OK. */
    void no() {
        back();
    }

    /** The third button, where there is one. */
    void third() {
    }

    /** The Back key. A no to a first-start question is remembered, and it says where to change that later; after that note
     *  the next question follows. */
    void back() {
        String first = first();
        if (yes != 0 && first != null) {
            FirstRun.answer(on, first, "no");
            next("first_run_note", on.getString(R.string.first_run_note));
            return;
        }
        leave();
        if (first != null) FirstRun.next(on);
    }

    /** Closed without an answer. */
    void leave() {
        reply(yes != 0 ? "no" : "ok");
        on.close();
    }

    /** It asks about something on a USB drive. */
    private boolean ofDrive() {
        String zip = ask.getStringExtra("nemesis_path");
        return ask.getBooleanExtra("nemesis_usb", false)
                || zip != null && (zip.startsWith("/storage/usb") || zip.startsWith("/mnt/media_rw/usb"));
    }

    /** It is off the card for good, answered or not. */
    void closed() {
    }

    /** It only lacks a yes: it comes back after a popup that takes its place. */
    boolean comesBack() {
        return yes != 0 && DialogActivity.fromDrive(ask);
    }

    /** The first-start question that it is, or that it follows; null: none. */
    private String first() {
        return ask.getStringExtra(FirstRun.EXTRA);
    }

    /** A text about one package; it may have no name. */
    final String about(int res, String name) {
        return name != null && name.length() > 0 ? on.getString(res).replace("%s", name)
                : on.getString(res).replace("\"%s\"", on.getString(R.string.this_package));
    }

    /** Whether it is still on the card. */
    final boolean here() {
        return on.popup == this && !on.isFinishing() && !on.isDestroyed();
    }

    /** What it leads to: on the same card, or after the popup that has taken its place. words: null for that kind's own. */
    final void next(String mode, String words) {
        Intent i = new Intent(ask).putExtra("nemesis_mode", mode).putExtra("nemesis_message", words);
        if (words == null) i.removeExtra("nemesis_message");
        if (here()) on.bind(i);
        else DialogActivity.show(on, i.putExtra(DialogActivity.WAITS, true));
    }

    /** `nemesis args`, then ended() on the main thread. When it is no longer on the card then, only a failure shows. */
    final void run(final String... args) {
        Page.background(new Runnable() {
            public void run() {
                final Cli.Result r = exec(args);
                // Also when another popup has taken this one's place
                if (r.rc == 0) FirstRun.answer(on.getApplicationContext(), answers, "yes");
                on.runOnUiThread(new Runnable() {
                    public void run() {
                        if (here()) ended(r);
                        else if (r.rc != 0) next("result_fail", why(r));
                    }
                });
            }
        });
    }

    /** What run runs. Not on the main thread. */
    Cli.Result exec(String... args) {
        return Cli.exec(args);
    }

    /** A failure says why, a first-start question ends on its note, and any other yes that worked just closes. */
    void ended(Cli.Result r) {
        if (r.rc != 0) next("result_fail", why(r));
        else if (first() == null) on.close();
        else next("result_ok", on.getString(R.string.result_ok) + "\n\n" + on.getString(R.string.first_run_note));
    }

    /** nemesis says why on its last line (e.g. the kernel cannot switch SELinux). */
    String why(Cli.Result r) {
        return (on.getString(R.string.result_fail) + "\n" + Queue.lastLine(r.out)).trim();
    }

    /** nemesis asks (the USB handler, or before a restart) and waits for the answer. */
    final boolean asked() {
        return ask.hasExtra("session_dir");
    }

    /** The answer, for whoever waits for it. */
    final void reply(String answer) {
        if (asked()) reply(ask, answer);
    }

    static void reply(Intent ask, String answer) {
        try {
            FileOutputStream out = new FileOutputStream(new File(ask.getStringExtra("session_dir"), "reply"));
            out.write((answer + "\n").getBytes("UTF-8"));
            out.close();
        } catch (Exception ignored) {
        }
    }

    private String session() {
        return asked() ? ask.getStringExtra("session_dir") : Queue.SESSION;
    }

    /** What the hooks tell of the work: ui.status, ui.progress, ui.error. */
    final String ui(String what) {
        return Queue.firstLine(new File(session(), "ui." + what));
    }

    /** Nothing old of that shows in a later popup. While the queue works it is the running job's. */
    final void clearUi() {
        if (Queue.busy()) return;
        for (String what : new String[] {"status", "progress", "error"}) new File(session(), "ui." + what).delete();
    }
}
