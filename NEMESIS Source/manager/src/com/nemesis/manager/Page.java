package com.nemesis.manager;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * A screen of the Manager: the title bar, the sections down the left, and the page's own content. My
 * Packages is at the bottom of the stack, with at most one other section over it and that one's pages on
 * top. Close leaves the whole Manager; the button before a page's title goes back one page.
 */
abstract class Page extends Activity {
    static final int PACKAGES = 0, STORE = 1, SERVICES = 2, LOGS = 3, SETTINGS = 4, TOOLS = 5;
    private static final int[] NAMES = {R.string.my_packages, R.string.store, R.string.services, R.string.logs,
            R.string.settings, R.string.tools};
    private static final Class<?>[] SCREENS = {MainActivity.class, StoreActivity.class, ServiceActivity.class,
            LogActivity.class, SettingsActivity.class, ToolsActivity.class};
    private static final int POLL_MS = 500;
    /** Given to a popup asked from a page: after a yes that page stays, its job shows on it or in My Packages. */
    static final String STAY = "nemesis_stay";
    /** The pages alive now, oldest first. */
    private static final List<Page> PAGES = new ArrayList<Page>();
    private static final long HEALTH_MS = 30000;
    /** What `nemesis health` said last, for every page; null until it has, or when it did not answer. */
    static volatile Health.State health;
    private static volatile boolean healthBusy;
    /** When it was asked last, 0 to ask again now. */
    static long healthAt;

    final Handler handler = new Handler();
    /** The page's list, when it has one. */
    Rows rows;
    ListView list;
    boolean resumed;
    /** There is a connection, as of the last poll. */
    boolean online;
    int section;
    /** Opened from its section, not from the sections on the left. */
    private boolean sub;
    private final Runnable poll = new Runnable() {
        public void run() {
            if (!resumed) return;
            poll();
            handler.postDelayed(this, POLL_MS);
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
            setContentView(R.layout.page);
            ViewGroup beside = (ViewGroup) findViewById(R.id.title_bar_tools);
            if (tools != 0) getLayoutInflater().inflate(tools, beside);
            getLayoutInflater().inflate(body, (ViewGroup) findViewById(R.id.page_body));
            PAGES.add(this);
            bindBar(title, tools != 0);
            bindRail();
            bindAlert();
        } catch (Throwable t) {
            CrashLog.record(t);
            Ui.close(this);
            return false;
        }
        list = (ListView) findViewById(R.id.list);
        if (list != null) {
            rows = new Rows(this);
            list.setAdapter(rows);
            list.setOnItemClickListener(rows);
            list.setEmptyView(findViewById(R.id.empty));
            empty(getString(R.string.loading));
        }
        return true;
    }

    private void bindBar(CharSequence title, boolean tools) {
        TextView brand = (TextView) findViewById(R.id.brand);
        brand.setText(SmallSpan.after(this, getString(R.string.title), Ui.narrow(this) ? "" : Ui.versionName(this), 15));
        brand.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                go(PACKAGES, null);
            }
        });
        Btn back = (Btn) findViewById(R.id.btn_back);
        back.setVisibility(sub ? View.VISIBLE : View.GONE);
        back.setText(Glyph.text(this, Glyph.BACK, 26, ""));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                onBackPressed();
            }
        });
        TextView t = (TextView) findViewById(R.id.title_bar_text);
        t.setText(title);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) t.getLayoutParams();
        lp.leftMargin = sub ? Ui.dp(this, 12) : getResources().getDimensionPixelSize(R.dimen.page_pad);
        if (!tools) {
            // Nothing beside it: a long name gets the whole bar, and ends in "…" before close.
            lp.width = 0;
            lp.weight = 1;
            findViewById(R.id.title_bar_tools).setVisibility(View.GONE);
        }
        ImageView close = (ImageView) findViewById(R.id.btn_close);
        Ui.closeButton(close, 46);
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                quit();
            }
        });
    }

    private void bindRail() {
        LinearLayout rail = (LinearLayout) findViewById(R.id.rail);
        for (int i = 0; i < NAMES.length; i++) {
            final int to = i;
            View v = getLayoutInflater().inflate(R.layout.rail_item, rail, false);
            TextView name = (TextView) v.findViewById(R.id.rail_name);
            name.setText(NAMES[i]);
            if (i == section) name.setTextColor(getResources().getColor(R.color.ink));
            Look.Glow back = new Look.Glow(this, 0);
            back.on(i == section);
            v.setBackgroundDrawable(back);
            v.setOnClickListener(new View.OnClickListener() {
                public void onClick(View b) {
                    go(to, null);
                }
            });
            rail.addView(v);
        }
    }

    private void bindAlert() {
        View bar = findViewById(R.id.alert);
        Look.Glow back = new Look.Glow(this, R.color.line);
        back.banner(true);
        bar.setBackgroundDrawable(back);
        ((TextView) findViewById(R.id.alert_text)).setText(Ui.tint(this, getString(R.string.health_safe_bar),
                getString(R.string.health_safe), R.color.warn));
        ((ImageView) findViewById(R.id.alert_sign)).setImageDrawable(
                new Glyph(this, Glyph.WARN, 28, getResources().getColor(R.color.warn), 2));
        bar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (health != null) askHealth(health);
            }
        });
        alert();
    }

    /** Safe mode shows over every page, and a tap asks about leaving it. */
    private void alert() {
        boolean on = health != null && health.kind == Health.SAFE;
        View bar = findViewById(R.id.alert);
        if (on == (bar.getVisibility() == View.VISIBLE)) return;
        bar.setVisibility(on ? View.VISIBLE : View.GONE);
        alerted(on);
    }

    /** That bar came or went, and the page is lower or higher by it. */
    void alerted(boolean on) {
    }

    /** Off the main thread; the last answer stands meanwhile. No repairs: My Packages has rows for those. */
    private static void loadHealth() {
        if (healthBusy) return;
        healthBusy = true;
        healthAt = SystemClock.elapsedRealtime();
        new Thread(new Runnable() {
            public void run() {
                try {
                    health = Health.parse(Cli.run("health"), null);
                } finally {
                    healthBusy = false;
                }
            }
        }).start();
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
            String text = getString(s.safe == 1 ? R.string.health_safe_manual
                    : s.safe == 3 ? R.string.health_safe_restarts : R.string.health_safe_boot);
            if (s.safe != 1 && s.lastName.length() > 0)
                text += "\n\n" + getString(R.string.health_safe_last).replace("%s", s.lastName);
            ask.putExtra("nemesis_mode", "health_safe");
            ask.putExtra("health_safe", s.safe);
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

    /** Twice a second while the page shows. */
    void poll() {
        boolean was = online;
        online = Portal.connected(this);
        if (online != was) connection();
        if (healthAt == 0 || SystemClock.elapsedRealtime() - healthAt >= HEALTH_MS) loadHealth();
        alert();
        int[] jobs = Jobs.count(this);
        // What waits for the user goes before what is under way.
        if (jobs[1] > 0) badge(PACKAGES, jobs[1], Badge.STUCK);
        else badge(PACKAGES, jobs[0], Badge.JOB);
        // Nothing to be had while the Store is out of reach
        badge(STORE, online && !StoreActivity.noAnswer ? PkgUpdates.lastCount : 0, Badge.UPDATE);
    }

    /** The connection came or went. */
    void connection() {
        if (online) findUpdates();
    }

    /** Asks the portal, for the badge and the rows in My Packages. */
    void findUpdates() {
        new Thread(new Runnable() {
            public void run() {
                PkgUpdates.find(Page.this);
            }
        }).start();
    }

    void title(CharSequence t) {
        ((TextView) findViewById(R.id.title_bar_text)).setText(t);
    }

    /** What the list says while it has no rows. */
    void empty(CharSequence t) {
        ((TextView) findViewById(R.id.empty)).setText(t);
    }

    /** Another section, or this one's own list; with extra, its page is told "open". Every other page goes. */
    void go(int to, String extra) {
        if (to == section && !sub && extra == null) return;
        Class<?> want = SCREENS[to];
        Intent i = new Intent(this, want).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (extra != null) i.putExtra("open", extra);
        startActivity(i);
        for (Page p : new ArrayList<Page>(PAGES))
            if (p.getClass() != want && p.getClass() != MainActivity.class && !p.isFinishing()) p.finish();
    }

    /** Back to the page this one was opened from, or to its section when it came from elsewhere (the drawer). */
    @Override
    public void onBackPressed() {
        Page under = null;
        for (Page p : PAGES) if (p != this && !p.isFinishing()) under = p;
        if (sub && (under == null || under.section != section)) go(section, null);
        else if (isTaskRoot()) quit();
        else Ui.close(this);
    }

    /** Leaves the Manager, whatever page is up. */
    private void quit() {
        try {
            finishAffinity();
        } catch (SecurityException e) {
            // As Ui.close: a build without GET_TASKS
            CrashLog.record(e);
            moveTaskToBack(true);
        }
    }

    /** The title bar and the sections stay where they are from page to page: no animation between ours. */
    @Override
    public void startActivity(Intent i) {
        boolean ours = i.getComponent() != null && getPackageName().equals(i.getComponent().getPackageName());
        boolean popup = ours && DialogActivity.class.getName().equals(i.getComponent().getClassName());
        if (popup) i.putExtra(STAY, true);
        super.startActivity(i);
        if (ours && !popup) overridePendingTransition(0, 0);
    }

    @Override
    public void finish() {
        boolean root = isTaskRoot();
        super.finish();
        if (!root) overridePendingTransition(0, 0);
    }

    /** A question or a job in the popup. */
    void ask(String mode) {
        startActivity(new Intent(this, DialogActivity.class).putExtra("nemesis_mode", mode));
    }

    /** `nemesis args` off the main thread, then `after` on it, if the page is still there. */
    void cli(final Runnable after, final String... args) {
        new Thread(new Runnable() {
            public void run() {
                Cli.Result r = Cli.exec(args);
                if (r.rc != 0) CrashLog.note("update.log", args[0] + " " + args[1] + " rc=" + r.rc + " " + r.out);
                if (after != null) ui(after);
            }
        }).start();
    }

    /** On the main thread, if the page is still there. */
    void ui(final Runnable r) {
        runOnUiThread(new Runnable() {
            public void run() {
                if (!isFinishing()) r.run();
            }
        });
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (list == null || list.getChildCount() == 0) return;
        out.putInt("list_at", list.getFirstVisiblePosition());
        out.putInt("list_top", list.getChildAt(0).getTop() - list.getListPaddingTop());
    }

    @Override
    protected void onRestoreInstanceState(Bundle b) {
        super.onRestoreInstanceState(b);
        if (list != null && b.containsKey("list_at")) rows.keep(list, b.getInt("list_at"), b.getInt("list_top"));
    }

    @Override
    public void onUserInteraction() {
        super.onUserInteraction();
        if (rows != null) rows.keep(null, 0, 0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        online = Portal.connected(this);
        handler.removeCallbacks(poll);
        if (findViewById(R.id.rail) != null) handler.post(poll);
    }

    @Override
    protected void onPause() {
        super.onPause();
        resumed = false;
        handler.removeCallbacks(poll);
    }

    @Override
    protected void onDestroy() {
        PAGES.remove(this);
        super.onDestroy();
    }
}
