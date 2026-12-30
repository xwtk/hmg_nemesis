package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The settings of one package (`nemesis setting`): what they are, what is being saved, and the rows that show them. All
 *  pages of a package share it, so what is chosen on one shows at once on the one under it. Used on the main thread. */
final class PkgSettings {
    private static final File DIR = new File("/data/nemesis/settings");
    private static final Map<String, PkgSettings> ALL = new HashMap<String, PkgSettings>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    /** Saving takes longer than this: the row says so. The package's own script may take a while. */
    private static final int SLOW_MS = 700;

    /** After a change was saved, or refused. */
    interface After {
        /** refused: why it was not saved, or null. False: nobody is there any more to read that. */
        boolean ended(String refused);
    }

    private static final class Change {
        final String key;
        String value;
        String[] args;
        After after;

        Change(String key, String value, After after, String... args) {
            this.key = key;
            this.value = value;
            this.after = after;
            this.args = args;
        }
    }

    final String id;
    /** null until they were read. */
    List<PkgSetting> list;
    /** What went wrong with a setting, and what its button's script printed, until it is changed or pressed again. */
    private final Map<String, String> wrong = new HashMap<String, String>(), said = new HashMap<String, String>();
    /** Values that are not saved yet, and buttons at work (their value is ""), by key. */
    private final Map<String, String> going = new LinkedHashMap<String, String>();
    private final Map<String, Long> since = new HashMap<String, Long>();
    /** Changed while the Manager is open: their rows say when that counts. */
    private final Set<String> touched = new HashSet<String>();
    private final LinkedList<Change> todo = new LinkedList<Change>();
    private boolean working, loading;
    /** Goes up with each change: a list that was asked for before it is out of date. */
    private int turn;
    /** One of our own popups was over its page, so nobody else can have changed them meanwhile. */
    boolean stay;
    /** The values file as of the last list: the package may write it too. */
    private String file = "";
    private Runnable view;
    /** The package has been uninstalled. */
    boolean gone;

    private PkgSettings(String id) {
        this.id = id;
    }

    static PkgSettings of(String id) {
        PkgSettings s = ALL.get(id);
        if (s == null) ALL.put(id, s = new PkgSettings(id));
        return s;
    }

    /** Its page is no longer the one on top. */
    void pause() {
        view = null;
    }

    /** Its page is opened anew: what was said on the last visit is over. */
    void opened() {
        wrong.clear();
        said.clear();
        touched.clear();
        stay = false;
    }

    PkgSetting find(String key) {
        if (list != null) for (PkgSetting s : list) if (s.key.equals(key)) return s;
        return null;
    }

    /** The value it has, or is about to have. */
    String value(PkgSetting s) {
        String v = going.get(s.key);
        return v == null ? s.get("value") : v;
    }

    // ---- reading ----

    /** fresh: the package is asked first, when it keeps its values itself as well. */
    void load(final boolean fresh) {
        if (loading) return;
        loading = true;
        final int before = turn;
        Page.background(new Runnable() {
            public void run() {
                final String text = text();
                final Cli.Result r = fresh ? Cli.exec("setting", "list", "--read", id) : Cli.exec("setting", "list", id);
                MAIN.post(new Runnable() {
                    public void run() {
                        loading = false;
                        if (before == turn) take(r, text);
                        else if (!working) load(false);
                        tell();
                    }
                });
            }
        });
    }

    /** Its page shows again. The package may have been opened from it, and has settings of its own there. */
    void resume(Runnable r) {
        view = r;
        load(!stay);
        stay = false;
    }

    /** What nemesis said to `setting list`. */
    void take(Cli.Result r) {
        take(r, "");
    }

    private String text() {
        File f = new File(DIR, id);
        return Queue.read(f, (int) f.length());
    }

    private void take(Cli.Result r, String text) {
        file = text;
        // It may be on its way out, or its update just moves the folder: what is known stays
        if (r.rc == 0) list = PkgSetting.parse(r.out);
        gone = r.rc != 0 && r.out.contains("package not installed");
        if (gone) list = new ArrayList<PkgSetting>();
    }

    private void tell() {
        if (view != null) view.run();
    }

    /** With each look of a page that shows them. */
    void poll() {
        if (!going.isEmpty()) tell(); // for the dots
        if (list != null && !loading && !working && !text().equals(file)) load(false);
    }

    // ---- changing ----

    void set(PkgSetting s, String value, After after) {
        if (after == null && value.equals(value(s))) return;
        touched.add(s.key);
        // The last of several quick ones is what counts, but not across a reset.
        Change same = null;
        for (Change c : todo) same = c.key.equals(s.key) ? c : c.key.length() == 0 ? null : same;
        if (same == null) {
            run(new Change(s.key, value, after, "setting", "set", id, s.key, value));
            return;
        }
        same.value = value;
        same.args[4] = value;
        same.after = after;
        start(s.key, value);
    }

    /** Its script may take a minute: nothing waits for it. */
    void press(String key) {
        turn++;
        start(key, "");
        go(new Change(key, "", null, "setting", "run", id, key));
    }

    /** Its key is "". */
    void reset() {
        wrong.clear();
        run(new Change("", "", null, "setting", "reset", id));
    }

    private void start(String key, String value) {
        wrong.remove(key);
        said.remove(key);
        going.put(key, value);
        since.put(key, SystemClock.uptimeMillis());
        tell();
    }

    private void run(Change c) {
        turn++;
        todo.add(c);
        start(c.key, c.value);
        if (!working) next();
    }

    /** One after another: nemesis would only make them wait for each other. */
    private void next() {
        Change c = todo.poll();
        working = c != null;
        if (c != null) go(c);
    }

    private void go(final Change c) {
        Page.background(new Runnable() {
            public void run() {
                final Cli.Result r = Cli.exec(c.args);
                final String text = text();
                final Cli.Result now = Cli.exec("setting", "list", id);
                if (r.rc != 0) CrashLog.note("update.log", "setting " + id + " " + c.key + " rc=" + r.rc + " " + r.out);
                MAIN.post(new Runnable() {
                    public void run() {
                        ended(c, r, now, text);
                    }
                });
            }
        });
    }

    private void ended(Change c, Cli.Result r, Cli.Result now, String text) {
        boolean again = false;
        for (Change t : todo) again |= t.key.equals(c.key);
        if (!again) going.remove(c.key);
        turn++;
        take(now, text);
        String line = Queue.lastLine(r.out);
        boolean button = "run".equals(c.args[1]);
        // 2: saved, but the package could not apply it
        boolean refused = r.rc != 0 && (r.rc != 2 || button), seen = c.after != null && c.after.ended(refused ? line : null);
        if (r.rc != 0 && c.key.length() == 0 && !refused) said.put("", line); // they were reset all the same
        else if (r.rc != 0 && !(refused && seen)) wrong.put(c.key, line);
        else if (button && !"ok".equals(line)) said.put(c.key, line);
        if (!button) next();
        tell();
    }

    // ---- showing ----

    /** There is something to reset, and that is not under way. */
    boolean changed() {
        if (list != null && !going.containsKey("")) for (PkgSetting s : list) if (s.get("changed").length() > 0) return true;
        return false;
    }

    /** The title bar's button, while something waits for a restart: a row for it would move the one just tapped. */
    void restart(final Page p) {
        boolean pending = false;
        if (list != null) for (PkgSetting s : list) pending |= s.get("pending").length() > 0;
        Btn b = (Btn) p.findViewById(R.id.btn_restart);
        b.setVisibility(pending ? View.VISIBLE : View.GONE);
        b.look(Btn.MAIN).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                p.ask("confirm_reboot");
            }
        });
    }

    /** Something shows on that page. */
    boolean any(String page) {
        for (PkgSetting s : list) if (s.get("page").equals(page) && !s.is("heading")) return true;
        return false;
    }

    /** Those on the package's own page (""), or on one of its pages. usable: not while the package itself changes. */
    void rows(PackageActivity p, String page, boolean usable, List<Row> out) {
        if (list == null) return;
        if (wrong.containsKey("") || said.containsKey("")) {
            boolean fail = wrong.containsKey("");
            Row r = Row.tall(p.getString(fail ? R.string.settings_reset_fail : R.string.settings_reset_done), (fail ? wrong : said).get(""));
            r.titleColor = R.color.warn;
            r.warn = true;
            out.add(r);
        }
        for (PkgSetting s : list) {
            if (!s.get("page").equals(page) || (s.is("page") && !any(s.key))) continue;
            if (s.is("heading")) {
                Row head = Row.head(s.title());
                head.whole = true;
                out.add(head);
                continue;
            }
            Row r = row(p, s, usable);
            if (!usable) {
                r.faint = true;
                r.tap = null;
            }
            out.add(r);
        }
    }

    private Row row(final PackageActivity p, final PkgSetting s, boolean usable) {
        final String value = value(s), about = s.get("summary");
        Row r;
        if (s.is("checkbox")) {
            r = new Row(Row.ROW, s.key, s.title(), about).box("1".equals(value)).tap(new Runnable() {
                public void run() {
                    set(s, "1".equals(value(s)) ? "0" : "1", null);
                }
            });
        } else if (s.is("slider")) {
            r = new Row(Row.SLIDE, s.key, s.title(), "");
            r.slide = new Row.Slide(s.places(), s.place(value), usable) {
                String says(int at) {
                    return s.unit(s.at(at));
                }

                void set(int at) {
                    PkgSettings.this.set(s, s.at(at), null);
                }
            };
        } else if (s.is("button")) {
            String text = s.get("button"), done = said.get(s.key);
            r = new Row(Row.ROW, s.key, s.title(), done == null ? about : done).act(text.length() > 0 ? text : p.getString(R.string.run),
                    Btn.PLAIN, !usable || going.containsKey(s.key) ? null : new Runnable() {
                public void run() {
                    ask(p, s);
                }
            });
        } else if (s.is("info")) {
            r = new Row(Row.ROW, s.key, s.title(), value.length() > 0 ? value : about);
        } else {
            r = new Row(Row.ROW, s.key, s.title(), s.is("page") ? about : s.says(p, value)).more(new Runnable() {
                public void run() {
                    p.open(s);
                }
            });
            if (s.is("color")) r.value = Swatch.text(p, value);
        }
        r.tall = r.whole = true;
        when(p, s, r);
        String bad = wrong.get(s.key);
        if (slow(s.key)) {
            r.dots = Dots.now();
            r.summary = Dots.after(p.getString(R.string.applying), r.dots);
        } else if (bad != null) {
            r.summary = bad;
            r.summaryColor = R.color.warn;
        }
        if (r.slide != null) {
            r.under = r.summary;
            r.summary = about;
        }
        return r;
    }

    /** It is being saved, and that takes a while. */
    boolean slow(String key) {
        if (!going.containsKey(key)) return false;
        long left = since.get(key) + SLOW_MS - SystemClock.uptimeMillis();
        if (left >= 0) Watch.again(left + 1);
        return left < 0;
    }

    /** Under one that was changed and does not count yet: when it does. */
    private void when(Context c, PkgSetting s, Row r) {
        boolean restart = "restart".equals(s.get("applies"));
        String when = s.when(c);
        if (when.length() == 0 || (restart ? s.get("pending").length() == 0 : !touched.contains(s.key))) return;
        r.summary = r.summary.length() > 0 ? r.summary + "\n" + when : when;
    }

    private void ask(Page p, PkgSetting s) {
        if (s.get("confirm").length() == 0) {
            press(s.key);
            return;
        }
        String text = s.get("button");
        stay = true;
        p.startActivity(new Intent(p, DialogActivity.class).putExtra("nemesis_mode", "confirm_setting")
                .putExtra("nemesis_id", id).putExtra("nemesis_message", s.get("confirm")).putExtra("setting_key", s.key)
                .putExtra("setting_button", text.length() > 0 ? text : p.getString(R.string.run)));
    }

    /** The question before all of them go back. */
    void askReset(Page p, String name) {
        stay = true;
        p.startActivity(new Intent(p, DialogActivity.class).putExtra("nemesis_mode", "confirm_settings_reset")
                .putExtra("nemesis_id", id).putExtra("nemesis_message", p.getString(R.string.settings_reset_q).replace("%s", name)));
    }

    /** What to say in a setting's own pane of what went wrong with it, or null. */
    String wrong(String key) {
        return wrong.get(key);
    }
}
