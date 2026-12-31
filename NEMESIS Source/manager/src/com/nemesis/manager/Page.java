package com.nemesis.manager;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A screen of the Manager: the title bar, the sections down the left, and the page's own content. My
 * Packages is at the bottom of the stack, with at most one other section over it and that one's pages on
 * top. Close, at the far left, leaves the whole Manager, and My Packages stays ready out of sight (quit); the
 * button before a page's title goes back one page.
 */
abstract class Page extends Activity {
    static final int PACKAGES = 0, STORE = 1, SERVICES = 2, STORAGE = 3, LOGS = 4, SETTINGS = 5, TOOLS = 6, ABOUT = 7;
    private static final int[] NAMES = {R.string.my_packages, R.string.store, R.string.services, R.string.storage,
            R.string.logs, R.string.settings, R.string.advanced, R.string.about};
    private static final Class<?>[] SCREENS = {MainActivity.class, StoreActivity.class, ServiceActivity.class,
            StorageActivity.class, LogActivity.class, SettingsActivity.class, ToolsActivity.class, AboutActivity.class};
    /** How far the sections were scrolled on the last page, so the next one shows them the same. */
    private static int railY;
    /** The section that is lit, the one before it, and for how many ms: the next page goes on from there. */
    private static int litNow = -1, litWas = -1;
    private static float litFor;
    private static final int LIT_MS = 980;
    private Move light;
    /** What the page that goes showed, for the one that takes its place; null once that has it. */
    private static Shot out;
    /** A page that has not come by then comes without a movement. */
    private static final int SHOT_MS = 3000;
    /** After opening a page or a popup: a quick second tap would open it twice. */
    private static final int DEAF_MS = 400;
    /** The longest that hold() keeps anything waiting. */
    private static final int HOLD_MS = 1000;
    /** Given to a popup asked from a page: after a yes that page stays, its job shows on it or in My Packages. */
    static final String STAY = "nemesis_stay";
    /** The pages alive now, oldest first. */
    private static final List<Page> PAGES = new ArrayList<Page>();
    /** nemesis gave no answer: it is asked again after this. */
    private static final int HEALTH_MS = 30000, STICK_MS = 2000;
    /** What `nemesis health` said last, for every page; null until it has, or when it did not answer. */
    static volatile Health.State health;
    private static volatile boolean healthBusy;
    /** When it was asked last, 0 to ask again now; and what it went by then. */
    static long healthAt;
    private static String healthOf;
    /** What it goes by now (Watch.services). */
    private static String services = "";
    /** When the USB drive was last asked for what is on it. */
    private static long stickAt;
    /** PkgUpdates.find is running, and was asked for again meanwhile. */
    private static boolean finding, findAgain;
    /** Commands of cli() that have not ended. */
    private static final Set<String> RUNNING = new HashSet<String>();
    /** Packages whose job is over while what is installed has not been read again: no update of theirs waits. */
    static final Set<String> OVER = new HashSet<String>();

    final Handler handler = new Handler();
    /** The page's list, when it has one. */
    Rows rows;
    RowList list;
    boolean resumed;
    /** The page on screen, or null: the same one is a new object after a change between day and night. */
    static Page top;
    /** See away(). */
    private static boolean away;
    /** What background() was given while a page's first picture is still to come, or null (hold). */
    private static List<Runnable> held;
    private final Runnable drawn = new Runnable() {
        public void run() {
            handler.removeCallbacks(this);
            List<Runnable> now;
            synchronized (Page.class) {
                now = held;
                held = null;
            }
            if (now != null) for (Runnable r : now) background(r);
        }
    };
    /** There is a connection, as of the last look. */
    boolean online;
    /** The install queue, as of the last look. */
    List<Queue.Job> jobs = new ArrayList<Queue.Job>();
    /** Something went in or out since the look before, also in a job too short for either to see. */
    boolean moved;
    /** What told so, as of a look without a job; null before the first. */
    private String movedBy;
    /** What went wrong with the button of a row, by the row's key, until that is pressed again (trouble). */
    final HashMap<String, String> wrong = new HashMap<String, String>();
    /** Goes up with each load of the page: what an older one still brings is dropped (post). */
    volatile int gen;
    int section;
    /** Opened from its section, not from the sections on the left. */
    private boolean sub;
    /** What was just opened is not for a second tap in the same place. */
    long openedAt;
    private boolean deaf;
    /** On a download thread, for each icon that came in; a list is drawn again for several at a time. */
    private final Runnable iconIn = new Runnable() {
        public void run() {
            if (drawing) return;
            drawing = true;
            handler.postDelayed(draw, 200);
        }
    };
    private volatile boolean drawing;
    /** The note on screen, or null. */
    private CharSequence noted;
    private boolean notedBad, notedPassing;
    /** The bars on screen, as text. */
    private String barred = "";
    static final int FOLD_MS = 200;
    private Move folding;
    private final Runnable draw = new Runnable() {
        public void run() {
            drawing = false;
            if (rows != null) icons();
        }
    };
    private final Watch.Eye eye = new Watch.Eye() {
        public void look() {
            if (resumed) poll();
        }
    };

    /** Puts the page on screen: title and layouts are resources, tools goes beside the title (0: nothing).
     *  False when the head unit cannot show it; the page is then closing. */
    boolean open(int section, boolean sub, CharSequence title, int tools, int body) {
        this.section = section;
        this.sub = sub;
        Ui.ensureWatchdog();
        CrashLog.install(this);
        try {
            getWindow().setBackgroundDrawable(new Look.Ground(this));
            setContentView(R.layout.page);
            ViewGroup beside = (ViewGroup) findViewById(R.id.title_bar_tools);
            if (tools != 0) getLayoutInflater().inflate(tools, beside);
            getLayoutInflater().inflate(body, (ViewGroup) findViewById(R.id.page_body));
            PAGES.add(this);
            jobs = Queue.list();
            bindBar(title, tools != 0);
            bindRail();
            bars();
        } catch (Throwable t) {
            CrashLog.record(t);
            Ui.close(this);
            return false;
        }
        list = (RowList) findViewById(R.id.list);
        if (list != null) {
            rows = new Rows(this);
            list.fill(rows);
            list.setEmptyView(findViewById(R.id.empty));
        }
        return true;
    }

    /** The layouts' texts are in the Manager's font. */
    @Override
    public View onCreateView(String name, Context c, AttributeSet a) {
        View v = Look.text(name, c, a);
        return v != null ? v : super.onCreateView(name, c, a);
    }

    private void bindBar(CharSequence title, boolean tools) {
        findViewById(R.id.brand).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                go(PACKAGES, null);
            }
        });
        Btn back = (Btn) findViewById(R.id.btn_back);
        back.setVisibility(sub ? View.VISIBLE : View.GONE);
        back.setText(Glyph.text(this, Glyph.RETURN, 22, ""));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                onBackPressed();
            }
        });
        TextView t = (TextView) findViewById(R.id.title_bar_text);
        t.setText(title);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) t.getLayoutParams();
        if (sub) lp.leftMargin = Ui.dp(this, 14);
        if (!tools) {
            // Nothing beside it: a long name gets the whole bar.
            lp.width = 0;
            lp.weight = 1;
            findViewById(R.id.title_bar_tools).setVisibility(View.GONE);
        }
        ImageView close = (ImageView) findViewById(R.id.btn_close);
        Ui.closeButton(close, 42);
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                quit();
            }
        });
    }

    private void bindRail() {
        final LinearLayout rail = (LinearLayout) findViewById(R.id.rail);
        final ScrollView scroll = (ScrollView) findViewById(R.id.rail_scroll);
        for (int i = 0; i < NAMES.length; i++) {
            final int to = i;
            View v = getLayoutInflater().inflate(R.layout.rail_item, rail, false);
            TextView name = (TextView) v.findViewById(R.id.rail_name);
            name.setText(NAMES[i]);
            if (Ui.narrow(this)) {
                // On the icon: beside the longest name there is no room.
                FrameLayout.LayoutParams at = (FrameLayout.LayoutParams) v.findViewById(R.id.rail_badge).getLayoutParams();
                at.gravity = Gravity.LEFT | Gravity.TOP;
                at.leftMargin = Ui.dp(this, 28);
                at.topMargin = Ui.dp(this, 3);
            }
            ((ImageView) v.findViewById(R.id.rail_icon)).setImageDrawable(new Glyph(this, Glyph.SECTIONS[i], 19,
                    getResources().getColor(R.color.sub), 1.7f));
            v.setBackgroundDrawable(new Look.Lit(this));
            v.setOnClickListener(new View.OnClickListener() {
                public void onClick(View b) {
                    go(to, null);
                }
            });
            rail.addView(v);
        }
        lit(section);
        // Where the last page had them, with this page's section in full; before the first frame, so they do not jump.
        scroll.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            public boolean onPreDraw() {
                scroll.getViewTreeObserver().removeOnPreDrawListener(this);
                View at = rail.getChildAt(section);
                scroll.scrollTo(0, Math.max(Math.min(railY, at.getTop()), at.getBottom() - scroll.getHeight()));
                return true;
            }
        });
    }

    /** Lights up a section on the left: the light sinks back at the last one while it gathers at this one and spreads. */
    private void lit(int at) {
        if (findViewById(R.id.rail) == null) return;
        if (at != litNow) {
            litWas = litNow;
            litNow = at;
            litFor = litWas < 0 ? LIT_MS : 0;
        }
        if (light != null) light.stop();
        light = new Move(findViewById(R.id.rail), LIT_MS) {
            @Override
            void at(float past) {
                litFor = past;
                light(past);
            }
        };
        light.from(litFor);
    }

    private void light(float past) {
        ViewGroup rail = (ViewGroup) findViewById(R.id.rail);
        int sub = getResources().getColor(R.color.sub);
        for (int i = 0; i < rail.getChildCount(); i++) {
            View v = rail.getChildAt(i);
            boolean now = i == litNow;
            float gone = i == litWas ? 1 - Curve.CALM.at(past, 0, 620) : 0, k = now ? Curve.CALM.at(past, 0, 520) : gone;
            if (!((Look.Lit) v.getBackground()).on(k, now ? Curve.REACH.at(past, 0, LIT_MS) : 1,
                    now ? Curve.CALM.at(past, 130, 620) : gone)) continue;
            ((TextView) v.findViewById(R.id.rail_name)).setTextColor(Look.mix(sub, getResources().getColor(R.color.ink), k));
            ((Glyph) ((ImageView) v.findViewById(R.id.rail_icon)).getDrawable())
                    .color(Look.mix(sub, getResources().getColor(R.color.lit_icon), k));
        }
    }

    /** A picture of what a page shows. */
    private static final class Shot {
        final Page from;
        final int way, top;
        final Bitmap body, head;

        Shot(Page from, int way) {
            this.from = from;
            this.way = way;
            // With the bars over it: the next page may not have them
            View all = (View) from.findViewById(R.id.stage).getParent();
            int[] at = new int[2];
            all.getLocationInWindow(at);
            top = at[1];
            body = of(all);
            head = of(from.findViewById(R.id.head));
        }

        private static Bitmap of(View v) {
            Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
            v.draw(new Canvas(b));
            return b;
        }
    }

    /** Before another page takes this one's place, or another half of it; way: as Stage's. */
    private void leave(int way) {
        View body = findViewById(R.id.stage);
        if (out != null && out.from == this || top != this || body == null || body.getWidth() == 0) return;
        still();
        try {
            out = new Shot(this, way);
        } catch (OutOfMemoryError e) {
            CrashLog.record(e);
            return;
        }
        final Shot mine = out;
        handler.postDelayed(new Runnable() {
            public void run() {
                if (out == mine) out = null;
            }
        }, SHOT_MS);
    }

    /** This page, or this half of it, comes in where that one was. */
    private void come(boolean title) {
        Shot s = out;
        out = null;
        if (s == null) return;
        ((Stage) findViewById(R.id.stage)).go(s.body, s.top, s.way, list);
        if (title) ((Stage) findViewById(R.id.head)).go(s.head, 0, s.way, null);
        if (s.from == this) return;
        if (s.from instanceof AboutActivity) Lines.leave(this);
        came();
    }

    /** This page came in where another one was. */
    void came() {
    }

    /** What this page shows in place of what it shows now, which slides away; to be called just before it changes. title:
     *  that changes too. */
    final void turn(int way, boolean title) {
        leave(way);
        come(title);
    }

    /** Something moves already. */
    final boolean moving() {
        Stage s = (Stage) findViewById(R.id.stage);
        return s != null && s.moving();
    }

    private void still() {
        for (int id : new int[] {R.id.stage, R.id.head}) if (findViewById(id) != null) ((Stage) findViewById(id)).end();
    }

    /** What the page says over its content, the first on top. The note comes under these. Every look asks again. */
    void bars(List<Bar> out) {
        if (health == null || health.kind != Health.SAFE) return;
        out.add(new Bar(Bar.Kind.WARN, getString(R.string.health_safe_bar)).word(getString(R.string.health_safe))
                .tap(new Runnable() {
            public void run() {
                if (health != null) askHealth(health);
            }
        }));
    }

    /** Draws them, when one came, went or says something else. */
    final void bars() {
        ViewGroup box = (ViewGroup) findViewById(R.id.bars);
        if (box == null) return;
        List<Bar> all = new ArrayList<Bar>();
        bars(all);
        if (noted != null) all.add(new Bar(notedBad ? Bar.Kind.WARN : Bar.Kind.INFO, noted).close(new Runnable() {
            public void run() {
                note(null, false, false);
            }
        }));
        StringBuilder now = new StringBuilder();
        for (Bar b : all) now.append(b.looks());
        if (now.toString().equals(barred)) return;
        barred = now.toString();
        int had = box.getChildCount();
        final int high = box.getHeight();
        box.removeAllViews();
        for (Bar b : all) box.addView(b.view(box));
        if (had != all.size() && resumed && !moving()) fold(box, high);
    }

    /** One came or went: the page follows it down or up from where it was, `high` px under the first. */
    private void fold(final View box, final int high) {
        final View body = findViewById(R.id.stage);
        if (body.getHeight() == 0) return;
        if (folding != null) folding.end();
        final Move mine = folding = new Move(body, FOLD_MS) {
            @Override
            void at(float past) {
                float t = Curve.PUSH.at(past, 0, FOLD_MS);
                body.setTranslationY((high - box.getHeight()) * (1 - t));
                box.setAlpha(high == 0 ? t : 1);
            }
        };
        body.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            public boolean onPreDraw() {
                body.getViewTreeObserver().removeOnPreDrawListener(this);
                if (folding == mine) mine.start();
                return true;
            }
        });
    }

    /** A bar with an X, for what has no button or row of its own to show on; null takes it away. passing: it is not
     *  brought back when the page is made again. */
    void note(CharSequence text, boolean bad, boolean passing) {
        noted = text;
        notedBad = bad;
        notedPassing = passing;
        bars();
    }

    /** r, with what went wrong with its button in place of its summary. */
    Row trouble(Row r, String key) {
        String s = wrong.get(key);
        if (s == null) return r;
        r.summary = s;
        r.summaryColor = R.color.warn;
        r.tall = true;
        return r;
    }

    /** The package's launch entry, and said when there is something to tell of it. */
    void launch(final String id, final String name) {
        said(name, "", false);
        final Context app = getApplicationContext();
        background(new Runnable() {
            public void run() {
                final Cli.Result r = Cli.launch(app, id);
                if (r.rc != 0 || r.out.length() > 0) ui(new Runnable() {
                    public void run() {
                        said(name, r.out, r.rc != 0);
                    }
                });
            }
        });
    }

    /** What name's script printed, or why it did not launch; "" and no fault: nothing, as it is launched again. */
    void said(String name, String text, boolean bad) {
        if (bad) text = because(getString(R.string.launch_fail).replace("%s", name), text);
        else if (text.length() > 0) text = name + ": " + text;
        note(text.length() > 0 ? text : null, bad, false);
    }

    /** "Couldn't do it: why", or without a why only that. */
    private static String because(String what, String why) {
        return why.length() == 0 ? what : what.substring(0, what.length() - 1) + ": " + why;
    }

    /** The last answer stands meanwhile. */
    private static void loadHealth() {
        if (healthBusy) return;
        healthBusy = true;
        healthAt = SystemClock.elapsedRealtime();
        healthOf = services;
        background(new Runnable() {
            public void run() {
                try {
                    health = Health.parse(Cli.run("health"));
                } finally {
                    healthBusy = false;
                }
            }
        });
    }

    /** The popup for what is wrong: leave safe mode, or start the stopped service again. */
    void askHealth(Health.State s) {
        Intent ask = new Intent(this, DialogActivity.class);
        if (s.kind == Health.SERVICE) {
            String name = s.services.get(0);
            ask.putExtra("nemesis_mode", "health_service");
            ask.putExtra("nemesis_id", name);
            ask.putExtra("nemesis_message", getString(R.string.health_service_q).replace("%s", name));
        } else {
            String text = getString(R.string.health_safe_q);
            // Turned on by hand needs no reason.
            if (s.safe != 1) text += "\n\n" + getString(s.safe == 3 ? R.string.health_safe_restarts : R.string.health_safe_boot);
            if (s.safe != 1 && s.lastName.length() > 0)
                text += "\n\n" + getString(R.string.health_safe_last).replace("%s", s.lastName);
            ask.putExtra("nemesis_mode", "health_safe");
            ask.putExtra("nemesis_message", text);
        }
        startActivity(ask);
    }

    /** Over a section's name: what is stuck, installs and downloads under way, or updates to be had. */
    private void badge(int section, int n, int color) {
        ViewGroup rail = (ViewGroup) findViewById(R.id.rail);
        if (rail == null) return;
        ((Badge) rail.getChildAt(section).findViewById(R.id.rail_badge)).show(n, color);
    }

    /** Looks at all that can change by itself while the page shows, each time Watch says so: whatever else calls for
     *  another look has to tell it. */
    void poll() {
        boolean was = online;
        online = Portal.connected(this);
        if (online != was) connection();
        if (online) Feedback.sync(this);
        long now = SystemClock.elapsedRealtime();
        services = Watch.services();
        if (healthAt == 0 || !services.equals(healthOf) || health == null && now - healthAt >= HEALTH_MS) loadHealth();
        bars();
        List<Queue.Job> had = jobs;
        jobs = Queue.list();
        moved = moved();
        if (over(had) | moved) jobEnded();
        // Did a USB drive come or go? One that gives no answer is asked again after a while.
        if (!Stick.same() && !Stick.reading) {
            if (now - stickAt >= STICK_MS) look();
            else Watch.again(STICK_MS - (now - stickAt));
        }
        badges();
        if (online && !finding && Catalog.silent()) askAgain();
    }

    /** Whether anything was installed or uninstalled since. What a job under way does is told of when it is over. */
    private boolean moved() {
        for (Queue.Job j : jobs) if (j.active()) return false;
        String was = movedBy;
        movedBy = Queue.moved();
        return was != null && !was.equals(movedBy);
    }

    /** Whether one of these jobs is gone from the queue. */
    private boolean over(List<Queue.Job> had) {
        // The numbers start over when the queue is empty.
        Set<String> now = new HashSet<String>();
        for (Queue.Job j : jobs) now.add(j.seq + j.id);
        boolean any = false;
        for (Queue.Job j : had) {
            if (now.contains(j.seq + j.id)) continue;
            OVER.add(j.id);
            any = true;
        }
        return any;
    }

    final void badges() {
        // One number: what is stuck goes before what is under way, and that before what a USB drive has.
        int stuck = Jobs.ids(this, true).size(), now = Jobs.ids(this, false).size();
        if (stuck > 0) badge(PACKAGES, stuck, Badge.STUCK);
        else if (now > 0) badge(PACKAGES, now, Badge.JOB);
        else badge(PACKAGES, usbWaiting(), Badge.UPDATE);
        // It is for what the user has yet to start: not for one that is under way, or stuck.
        List<String> busy = Jobs.ids(this, false);
        busy.addAll(Jobs.ids(this, true));
        busy.addAll(OVER);
        int n = 0;
        // Nothing to be had while the Store is out of reach
        if (online && !Catalog.noAnswer) for (StoreList.Entry e : PkgUpdates.left) if (!busy.contains(e.id)) n++;
        badge(STORE, n, Badge.UPDATE);
    }

    /** The updates on a USB drive that wait for the user. With another version of one stuck, the drive's can still be
     *  installed; with the drive's own stuck, that has Retry. */
    final List<StoreList.Entry> usbUpdates() {
        return usbUpdates(this, jobs);
    }

    static List<StoreList.Entry> usbUpdates(Context c, List<Queue.Job> jobs) {
        Stick s = Stick.last();
        return s == null ? new ArrayList<StoreList.Entry>() : waiting(c, jobs, s.updates);
    }

    /** How many packages on a USB drive wait for the user: its updates, and those that are not installed yet. */
    final int usbWaiting() {
        Stick s = Stick.last();
        return s == null ? 0 : usbUpdates().size() + StoreList.fresh(waiting(this, jobs, s.rows), new HashSet<String>());
    }

    /** Those of from, a USB drive's rows, that are not under way or stuck. */
    private static List<StoreList.Entry> waiting(Context c, List<Queue.Job> jobs, List<StoreList.Entry> from) {
        List<StoreList.Entry> out = new ArrayList<StoreList.Entry>();
        if (from.isEmpty()) return out;
        Set<String> busy = Downloads.busy(c, jobs);
        busy.addAll(Jobs.ids(c, jobs, false));
        busy.addAll(OVER);
        for (StoreList.Entry e : from) if (!busy.contains(e.id) && !Jobs.stuck(c, jobs, e)) out.add(e);
        return out;
    }

    /** Reads the USB drive when it is not the one from before. */
    private void look() {
        stickAt = SystemClock.elapsedRealtime();
        background(new Runnable() {
            public void run() {
                Stick.read();
                ui(new Runnable() {
                    public void run() {
                        badges(); // before a popup covers them
                        stick();
                    }
                });
            }
        });
    }

    /** What is on the USB drive is known (Stick.last): when the page came to the front, and when one came or went. */
    void stick() {
    }

    /** An install or uninstall is done: the updates are counted again, for the badges. */
    void jobEnded() {
        final List<String> over = new ArrayList<String>(OVER);
        background(new Runnable() {
            public void run() {
                int n = PkgUpdates.ask();
                PkgUpdates.recount(n, Cli.run("pkg-list"));
                counted(over);
            }
        });
    }

    /** The updates were counted again since the jobs of these ended. From any thread. */
    final void counted(final List<String> over) {
        handler.post(new Runnable() {
            public void run() {
                OVER.removeAll(over);
                if (resumed) recounted();
            }
        });
    }

    void recounted() {
        badges();
    }

    /** Icons from the Store came in. */
    void icons() {
        rows.redraw();
    }

    /** There is a connection, but the portal has not answered for a while. */
    void askAgain() {
        findUpdates();
    }

    /** The connection came or went. */
    void connection() {
        if (online) findUpdates();
    }

    /** Asks the portal, for the badge and the rows in My Packages. One at a time, and once more after it when
     *  asked meanwhile. */
    void findUpdates() {
        findAgain = finding;
        if (finding) return;
        finding = true;
        final Context app = getApplicationContext();
        background(new Runnable() {
            public void run() {
                try {
                    PkgUpdates.find(app);
                } finally {
                    handler.post(new Runnable() {
                        public void run() {
                            finding = false;
                            if (findAgain) findUpdates();
                        }
                    });
                }
            }
        });
    }

    void title(CharSequence t) {
        title(t, false);
    }

    /** whole: on two smaller lines when it is too long for one. */
    void title(CharSequence t, boolean whole) {
        ((BarTitle) findViewById(R.id.title_bar_text)).whole(whole);
        text(R.id.title_bar_text, t);
    }

    /** Each look says it again: only a new one is drawn. */
    void text(int id, CharSequence t) {
        TextView v = (TextView) findViewById(id);
        if (!TextUtils.equals(v.getText(), t)) v.setText(t);
    }

    /** What the list says while it has no rows; null: it is loading, as at first. */
    void empty(CharSequence t) {
        ((Wait) findViewById(R.id.empty)).say(t);
    }

    /** Another section, or this one's own list; with extra, its page is told "open". Every other page goes. */
    void go(int to, String extra) {
        if (to == section && !sub && extra == null) return;
        leave(to == section ? Stage.BACK : Stage.ACROSS);
        // The tap shows at once: the page it opens is not on screen until all of it is drawn
        lit(to);
        Class<?> want = SCREENS[to];
        Intent i = new Intent(this, want).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (extra != null) i.putExtra("open", extra);
        startActivity(i);
        for (Page p : new ArrayList<Page>(PAGES))
            if (p.getClass() != want && p.getClass() != MainActivity.class && !p.isFinishing()) p.finish();
    }

    /** Back to the page this one was opened from, or to its section when that one is gone. */
    @Override
    public void onBackPressed() {
        Page under = null;
        boolean away = away();
        // One opened over a My Packages that was closed has nothing under it, as far as the user knows.
        for (Page p : PAGES) if (p != this && !p.isFinishing() && !(away && p instanceof MainActivity)) under = p;
        if (sub && (under == null || under.section != section)) go(section, null);
        else if (isTaskRoot() || away && under == null) quit();
        else Ui.close(this);
    }

    /** Leaves the Manager, whatever page is up. My Packages is not ended, only put behind everything else: opened again
     *  it just has to be drawn. */
    private void quit() {
        litNow = -1; // the next time it is opened nothing was lit before
        try {
            Page first = null;
            for (Page p : PAGES) if (p instanceof MainActivity && !p.isFinishing()) first = p;
            if (first == null || !moveTaskToBack(true)) {
                finishAffinity();
                return;
            }
            away(true);
            for (Page p : new ArrayList<Page>(PAGES)) if (p != first && !p.isFinishing()) p.end();
        } catch (SecurityException e) {
            // As Ui.close: a build without GET_TASKS
            CrashLog.record(e);
            moveTaskToBack(true);
        }
    }

    /** Whether i opens one of these. */
    private static boolean page(Intent i) {
        try {
            return Page.class.isAssignableFrom(Class.forName(i.getComponent().getClassName()));
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /** The title bar and the sections stay where they are from page to page: no animation of Android's between ours, the
     *  next page brings its own (come). */
    @Override
    public void startActivity(Intent i) {
        boolean ours = i.getComponent() != null && getPackageName().equals(i.getComponent().getPackageName());
        boolean popup = ours && DialogActivity.class.getName().equals(i.getComponent().getClassName());
        if (popup) i.putExtra(STAY, true);
        if (ours && page(i)) leave(Stage.FURTHER);
        if (ours) openedAt = SystemClock.uptimeMillis();
        super.startActivity(i);
        if (ours && !popup) overridePendingTransition(0, 0);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            deaf = SystemClock.uptimeMillis() - openedAt < DEAF_MS;
            if (!deaf) still(); // it is for what is there then
        }
        return deaf || super.dispatchTouchEvent(e);
    }

    /** My Packages was closed, and is kept for the next time it is opened. */
    final boolean away() {
        return away || new File(getFilesDir(), "closed").exists();
    }

    /** Also a file: Android may end the app meanwhile, and My Packages has saved its state before another section closes
     *  the Manager. */
    final void away(boolean on) {
        away = on;
        File f = new File(getFilesDir(), "closed");
        try {
            if (on) f.createNewFile();
            else f.delete();
        } catch (IOException e) {
            CrashLog.record(e);
        }
    }

    /** Without finish()'s word on the animation: the Manager's own way out is under way. */
    private void end() {
        super.finish();
    }

    @Override
    public void finish() {
        boolean root = isTaskRoot();
        if (!root) leave(Stage.BACK);
        super.finish();
        if (!root) overridePendingTransition(0, 0);
    }

    /** A question or a job in the popup. */
    void ask(String mode) {
        startActivity(new Intent(this, DialogActivity.class).putExtra("nemesis_mode", mode));
    }

    /** Whether the page can show something before its checks have answered. */
    boolean ready() {
        return false;
    }

    /** Until the page is on screen, what background() is given waits: each `nemesis` that runs meanwhile keeps the first
     *  picture back. */
    private void hold() {
        synchronized (Page.class) {
            if (held == null) held = new ArrayList<Runnable>();
        }
        final View all = getWindow().getDecorView();
        all.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            private boolean second;

            public boolean onPreDraw() {
                // Android 4.4 asks twice for a window that comes into sight, and draws it the second time.
                if (second) {
                    all.getViewTreeObserver().removeOnPreDrawListener(this);
                    handler.post(drawn);
                }
                second = true;
                return true;
            }
        });
        // Something else came in front, and it is not drawn
        handler.removeCallbacks(drawn);
        handler.postDelayed(drawn, HOLD_MS);
    }

    /** Off the main thread. A fault there is noted, and does not take the Manager down. */
    static void background(final Runnable r) {
        synchronized (Page.class) {
            if (held != null) {
                held.add(r);
                return;
            }
        }
        new Thread(new Runnable() {
            public void run() {
                try {
                    r.run();
                } catch (Throwable t) {
                    CrashLog.record(t);
                }
                // Whatever it found out: the page looks again.
                Watch.tell();
            }
        }).start();
    }

    /** `nemesis args` for the button of row key, then `after` (or null) if the page is still there. When it fails the
     *  row says so (trouble): `fail`, and why. False, and nothing is done, while the same one still runs from an
     *  earlier tap. */
    boolean cli(final String key, final int fail, final Runnable after, final String... args) {
        final String cmd = Arrays.toString(args);
        if (!RUNNING.add(cmd)) return false;
        wrong.remove(key);
        background(new Runnable() {
            public void run() {
                final Cli.Result r = Cli.exec(args);
                if (r.rc != 0) CrashLog.note("update.log", cmd + " rc=" + r.rc + " " + r.out);
                handler.post(new Runnable() {
                    public void run() {
                        RUNNING.remove(cmd);
                        if (isFinishing() || isDestroyed()) return;
                        if (r.rc != 0) wrong.put(key, because(getString(fail), Queue.lastLine(r.out)));
                        if (after != null) after.run();
                        if (resumed) poll();
                    }
                });
            }
        });
        return true;
    }

    /** On the main thread, if the page is still there. */
    void ui(final Runnable r) {
        runOnUiThread(new Runnable() {
            public void run() {
                if (!isFinishing() && !isDestroyed()) r.run();
            }
        });
    }

    /** The same, and only while load g is the page's last one. */
    void post(final int g, final Runnable r) {
        ui(new Runnable() {
            public void run() {
                if (g == gen) r.run();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putSerializable("wrong", wrong);
        out.putCharSequence("note", notedPassing ? null : noted);
        out.putBoolean("note_bad", notedBad);
        if (list == null || list.getChildCount() == 0) return;
        out.putInt("list_at", list.getFirstVisiblePosition());
        out.putInt("list_top", list.getChildAt(0).getTop() - list.getListPaddingTop());
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void onRestoreInstanceState(Bundle b) {
        // Closed since that was saved: it starts from the top (MainActivity.anew)
        if (this instanceof MainActivity && away()) return;
        super.onRestoreInstanceState(b);
        if (findViewById(R.id.bars) != null && b.containsKey("wrong")) {
            wrong.putAll((HashMap<String, String>) b.getSerializable("wrong"));
            if (b.getCharSequence("note") != null) note(b.getCharSequence("note"), b.getBoolean("note_bad"), false);
        }
        if (list != null && b.containsKey("list_at")) rows.keep(list, b.getInt("list_at"), b.getInt("list_top"));
    }

    @Override
    public void onUserInteraction() {
        super.onUserInteraction();
        if (rows != null) rows.keep(null, 0, 0);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (ready()) hold();
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        top = this;
        online = Portal.connected(this);
        StoreIcons.changed = iconIn;
        if (findViewById(R.id.rail) == null) return;
        lit(section);
        // The one that left did not go anywhere
        if (out != null && out.from == this) out = null;
        come(true);
        if (rows != null) rows.anew();
        Watch.open(this, eye);
        look();
    }

    @Override
    protected void onPause() {
        super.onPause();
        resumed = false;
        if (top == this) top = null;
        if (light != null) light.stop(); // the next page's goes on
        View scroll = findViewById(R.id.rail_scroll);
        if (scroll != null) railY = scroll.getScrollY();
        if (StoreIcons.changed == iconIn) StoreIcons.changed = null;
        Watch.close(eye);
    }

    @Override
    protected void onDestroy() {
        gen++;
        PAGES.remove(this);
        super.onDestroy();
    }
}
