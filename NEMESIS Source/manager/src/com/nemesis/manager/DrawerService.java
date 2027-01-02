package com.nemesis.manager;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Shortcut drawer: a pull area along a screen edge (DrawerStrip) and the card it pulls out (DrawerShade). */
public class DrawerService extends Service implements DrawerShade.Host, DrawerStrip.Puller {
    private static final String PREFS = "drawer", KEY = "config";
    private static final int TYPE = WindowManager.LayoutParams.TYPE_SYSTEM_ALERT;
    private static final int AREA_DP = 16;

    private final Handler main = new Handler(Looper.getMainLooper());
    private HandlerThread ioThread;
    private Handler io;
    private WindowManager wm;
    private DrawerStrip strip;
    private WindowManager.LayoutParams stripLp;
    private boolean stripAdded, stripBlocked;
    private DrawerShade shade;
    private WindowManager.LayoutParams shadeLp;
    private boolean shadeAdded, shadeShown, primed;
    /** The uiMode the windows were made in. */
    private int night;
    private DrawerConfig config;
    /** id to {id, name, favicon}; null until pkg-list has answered. */
    private Map<String, String[]> pkgs;
    /** The ticked ones that cannot be opened for now. */
    private Set<String> busy = new HashSet<String>();
    /** Each tile as it was shown last, by its id. */
    private final Map<String, String[]> seen = new HashMap<String, String[]>();
    private String applied;
    private boolean running, listing;
    /** For 5 s after HOME, Android holds back a screen opened by an app that is not in front; am, run as root, is
     *  not held back. homeAt: when HOME was last pressed. */
    private static final long HOME_HOLD = 5000;
    private long homeAt = -HOME_HOLD;

    private final Runnable idle = new Runnable() {
        public void run() {
            shade.closeNow();
        }
    };

    private final BroadcastReceiver sys = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            if ("homekey".equals(i.getStringExtra("reason"))) homeAt = SystemClock.uptimeMillis();
            if (shadeShown) shade.snapClosed();
        }
    };

    static DrawerConfig load(Context c) {
        DrawerConfig cfg = DrawerConfig.parse(prefs(c).getString(KEY, null));
        // The Manager button opens it: its own shortcut, there from the start before, is no more.
        cfg.shortcuts.remove(c.getPackageName());
        return cfg;
    }

    static void save(Context c, DrawerConfig cfg) {
        prefs(c).edit().putString(KEY, cfg.format()).commit();
        sync(c);
    }

    /** Starts or stops the service to match the settings, which go in the intent:
     *  KitKat's MODE_MULTI_PROCESS can miss a second save within the same second. */
    static void sync(Context c) {
        try {
            DrawerConfig cfg = load(c);
            Intent i = new Intent(c, DrawerService.class);
            if (cfg.on) c.startService(i.putExtra(KEY, cfg.format()));
            else c.stopService(i);
        } catch (Throwable t) {
            CrashLog.note("drawer.log", "sync: " + t);
        }
    }

    @SuppressWarnings("deprecation")
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_MULTI_PROCESS);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        CrashLog.install(this);
        running = true;
        ioThread = new HandlerThread("drawer-io", android.os.Process.THREAD_PRIORITY_BACKGROUND);
        ioThread.start();
        io = new Handler(ioThread.getLooper());
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        create();
        IntentFilter f = new IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(AutoLaunch.ACTION_SCREEN_OFF);
        registerReceiver(sys, f);
        config = load(this);
        CrashLog.note("drawer.log", "started");
        apply();
        listPackages();
    }

    private void create() {
        night = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        // The Manager's theme: a service's own is the system default, whose text is not the head unit's font.
        Context ui = new android.view.ContextThemeWrapper(this, R.style.Hkmc);
        shade = new DrawerShade(ui, this);
        strip = new DrawerStrip(ui, this);
    }

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        String text = i == null ? null : i.getStringExtra(KEY);
        if (text != null) config = DrawerConfig.parse(text);
        if (!config.on) {
            stopSelf();
            return START_NOT_STICKY;
        }
        // Also when a window was refused: each start (screen on, ANDROID_UP) tries again.
        if (!config.format().equals(applied) || !shadeAdded || !stripAdded) apply();
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        try {
            unregisterReceiver(sys);
        } catch (Throwable ignored) {
        }
        main.removeCallbacks(idle);
        removeStrip();
        removeShade();
        ioThread.quit();
        CrashLog.note("drawer.log", "stopped");
        super.onDestroy();
    }

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if ((c.uiMode & Configuration.UI_MODE_NIGHT_MASK) != night) {
            // Day or night: both are made again in the other colours.
            if (shadeShown) shade.snapClosed();
            removeStrip();
            removeShade();
            create();
        }
        apply();
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    /** While the card is out: a job begins with a shortcut's package, or is done with it. */
    private final Watch.Eye eye = new Watch.Eye() {
        public void look() {
            Set<String> now = busy(DrawerService.this, config.shortcuts);
            if (now.equals(busy)) return;
            if (now.containsAll(busy)) {
                busy = now;
                apply();
            } else {
                // One is done: it opens again once the list has been read anew, as it may be gone.
                listPackages();
            }
        }
    };

    /** The ticked ones that cannot be opened for now: packages that a job is putting in or taking off, and Android apps
     *  that are away while one does. */
    private static Set<String> busy(Context c, List<String> ticked) {
        Set<String> ids = Queue.replaced();
        if (ids.isEmpty()) return ids;
        ids.retainAll(ticked);
        for (String id : ticked) if (id.startsWith(DrawerConfig.APP) && app(c, id) == null) ids.add(id);
        return ids;
    }

    private void listPackages() {
        if (listing) return;
        listing = true;
        final List<String> ticked = new ArrayList<String>(config.shortcuts);
        io.post(new Runnable() {
            public void run() {
                final Map<String, String[]> next = new LinkedHashMap<String, String[]>();
                Set<String> ids = null;
                // Before the list is read: one that is done by then stays busy until the next look.
                final Set<String> then = busy(DrawerService.this, ticked);
                try {
                    String out = Cli.run("pkg-list");
                    ids = DrawerConfig.installed(out);
                    for (String[] p : Installed.withApp(out)) next.put(p[0], p);
                } catch (Throwable t) {
                    CrashLog.note("drawer.log", "pkg-list: " + t);
                }
                final boolean read = ids != null;
                main.post(new Runnable() {
                    public void run() {
                        listing = false;
                        // A failed read (NEMESIS still starting) keeps what is shown; the next pull asks again.
                        // An answer with nothing to open is applied: the last package went.
                        if (!running || !read) return;
                        // A job can have begun or ended since.
                        if (shadeShown) Watch.tell();
                        if (pkgs != null && busy.equals(then) && same(pkgs, next)) return;
                        pkgs = next;
                        busy = then;
                        apply();
                    }
                });
                if (!read) return;
                final Set<String> gone = uninstalled(DrawerService.this, ticked, ids);
                if (gone.isEmpty()) return;
                main.post(new Runnable() {
                    public void run() {
                        if (!running || !config.shortcuts.removeAll(gone)) return;
                        CrashLog.note("drawer.log", "uninstalled, unticked: " + gone);
                        save(DrawerService.this, config);
                        apply();
                    }
                });
            }
        });
    }

    /** The ticked packages and Android apps uninstalled since (DrawerConfig.gone), when a second read a second
     *  later misses them too: until NEMESIS writes packages.db whole, a read that overlaps a rewrite can come
     *  back short, and an update has the package's folder away meanwhile. Off the main thread. */
    static Set<String> uninstalled(Context c, List<String> ticked, Set<String> installed) {
        Set<String> gone = DrawerConfig.gone(ticked, installed, apps(c, ticked), DrawerConfig.APPS);
        if (gone.isEmpty()) return gone;
        android.os.SystemClock.sleep(1000);
        Set<String> again = DrawerConfig.installed(Cli.run("pkg-list"));
        if (again == null) return new HashSet<String>();
        gone.retainAll(DrawerConfig.gone(ticked, again, apps(c, ticked), DrawerConfig.APPS));
        return gone;
    }

    /** The ticked Android apps Android knows, one it cannot open yet (storage not mounted) too. null while
     *  package work is unfinished (cut off or failed too, until it is retried or removed), as an update can take
     *  a package's app away until it reinstalls it, and when Package Manager does not answer. */
    static Set<String> apps(Context c, List<String> ticked) {
        if (Queue.unfinished()) return null;
        Set<String> known = new HashSet<String>();
        android.content.pm.PackageManager pm = c.getPackageManager();
        for (String id : ticked) {
            if (!id.startsWith(DrawerConfig.APP)) continue;
            try {
                pm.getApplicationInfo(id.substring(DrawerConfig.APP.length()),
                        android.content.pm.PackageManager.GET_UNINSTALLED_PACKAGES);
                known.add(id);
            } catch (android.content.pm.PackageManager.NameNotFoundException e) {
                // not on the unit
            } catch (RuntimeException e) {
                return null;
            }
        }
        return known;
    }

    private boolean same(Map<String, String[]> a, Map<String, String[]> b) {
        for (String id : config.shortcuts) {
            if (!Arrays.equals(a.get(id), b.get(id))) return false;
        }
        return true;
    }

    private void apply() {
        if (!running) return;
        applied = config.format();
        if (!config.on) {
            removeStrip();
            removeShade();
            return;
        }
        List<String[]> shown = new ArrayList<String[]>();
        for (String id : config.shortcuts) {
            // A busy one stays as it was: its name and icon can be away too.
            String[] p = busy.contains(id) ? seen.get(id) : null;
            if (p == null) p = id.startsWith(DrawerConfig.APP) ? app(this, id) : pkgs == null ? null : pkgs.get(id);
            if (p == null) continue;
            seen.put(id, p);
            shown.add(p);
        }
        if (config.bottom() != shade.bottom() && shadeShown) shade.snapClosed();
        boolean listed = pkgs != null;
        shade.fill(shown, busy, !listed && !config.shortcuts.isEmpty(), config.area, config.bottom());
        addShade();
        placeStrip();
    }

    private void addShade() {
        if (shadeAdded || !running || !config.on) return;
        shadeLp = new WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, TYPE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        shadeLp.gravity = Gravity.TOP | Gravity.LEFT;
        shadeLp.setTitle("NemesisDrawer");
        shade.setVisibility(View.GONE);
        try {
            wm.addView(shade, shadeLp);
            shadeAdded = true;
        } catch (Throwable t) {
            CrashLog.note("drawer.log", "window refused: " + t);
        }
    }

    /** GONE frees the window's surface; VISIBLE at the finger's down gets one ready before the pull. */
    private void showShade(boolean touchable) {
        if (!shadeAdded) return;
        if (!shadeShown) {
            shadeShown = true;
            shade.setVisibility(View.VISIBLE);
        }
        if (!touchable || (shadeLp.flags & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE) == 0) return;
        shadeLp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        update(shade, shadeLp);
    }

    private void hideShade() {
        primed = false;
        Watch.close(eye);
        if (!shadeAdded || !shadeShown) return;
        shadeShown = false;
        shade.setVisibility(View.GONE);
        if ((shadeLp.flags & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE) != 0) return;
        shadeLp.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        update(shade, shadeLp);
    }

    private void removeShade() {
        Watch.close(eye);
        if (!shadeAdded) return;
        shadeShown = false;
        shade.setVisibility(View.GONE);
        try {
            wm.removeViewImmediate(shade);
        } catch (Throwable ignored) {
        }
        shadeAdded = false;
    }

    /** The pull area lies over the open card, so it lets touches through until the card closes. */
    private void stripTouchable(boolean yes) {
        stripBlocked = !yes;
        if (stripLp == null || !stripAdded) return;
        if (yes) stripLp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        else stripLp.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        update(strip, stripLp);
    }

    private void update(View v, WindowManager.LayoutParams lp) {
        try {
            wm.updateViewLayout(v, lp);
        } catch (Throwable t) {
            CrashLog.note("drawer.log", "window update: " + t);
        }
    }

    private void placeStrip() {
        if (!running || !shadeAdded) {
            removeStrip();
            return;
        }
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int w = "full".equals(config.area) ? WindowManager.LayoutParams.MATCH_PARENT : Math.round(dm.widthPixels / 3f);
        if (stripLp == null) {
            stripLp = new WindowManager.LayoutParams(w, 0, TYPE,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            stripLp.setTitle("NemesisDrawerPullArea");
        }
        stripLp.width = w;
        stripLp.height = Ui.dp(this, AREA_DP);
        stripLp.gravity = (config.bottom() ? Gravity.BOTTOM : Gravity.TOP)
                | ("left".equals(config.area) ? Gravity.LEFT : "right".equals(config.area) ? Gravity.RIGHT : Gravity.CENTER_HORIZONTAL);
        if (stripBlocked) stripLp.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        else stripLp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        strip.setHandle(config.handle);
        strip.setEdge(config.bottom());
        try {
            if (stripAdded) {
                wm.updateViewLayout(strip, stripLp);
            } else {
                wm.addView(strip, stripLp);
                stripAdded = true;
            }
        } catch (Throwable t) {
            CrashLog.note("drawer.log", "window refused: " + t);
        }
    }

    private void removeStrip() {
        if (!stripAdded) return;
        try {
            wm.removeViewImmediate(strip);
        } catch (Throwable ignored) {
        }
        stripAdded = false;
    }

    public void down() {
        if (shadeShown) return;
        showShade(false);
        primed = shadeShown;
    }

    /** Hides only what down() showed: not a card still settling from the last pull. */
    public void up() {
        if (primed) hideShade();
    }

    public void begin() {
        primed = false;
        main.removeCallbacks(idle);
        showShade(true);
        if (shadeShown) Watch.files(eye);
        listPackages();
    }

    public void drag(float y) {
        if (shadeShown) shade.dragTo(y);
    }

    public void end(float vy) {
        if (shadeShown) shade.release(vy);
    }

    /** An Android app's tile, as Installed.withApp gives a package's; null once it is uninstalled. Its key is also its icon (Icons.APP). */
    static String[] app(Context c, String key) {
        try {
            android.content.pm.PackageManager pm = c.getPackageManager();
            CharSequence label = pm.getApplicationInfo(key.substring(DrawerConfig.APP.length()), 0).loadLabel(pm);
            return new String[] {key, String.valueOf(label), key};
        } catch (Throwable t) {
            return null;
        }
    }

    /** A tile's; for the Manager button, the Manager's own app. */
    public void open(String id) {
        shade.closeNow();
        boolean held = SystemClock.uptimeMillis() - homeAt < HOME_HOLD;
        if (id.startsWith(DrawerConfig.APP)) openApp(getApplicationContext(), id.substring(DrawerConfig.APP.length()), held);
        else launch(getApplicationContext(), id, held);
    }

    /** As Auto-launch opens an app; when held, right after HOME, the same intent goes through am. */
    private static void openApp(final Context app, final String pkg, boolean held) {
        final Intent i;
        try {
            i = AutoLaunch.launchIntent(app, pkg);
            if (i == null) return;
            if (!held) {
                app.startActivity(i);
                return;
            }
        } catch (Throwable t) {
            CrashLog.note("drawer.log", "open " + pkg + ": " + t);
            return;
        }
        new Thread(new Runnable() {
            public void run() {
                try {
                    // Without NEMESIS's root, Android opens it once the hold is over.
                    if (Cli.runRc("root", "-c", "am start '" + i.toUri(Intent.URI_INTENT_SCHEME) + "'") != 0) app.startActivity(i);
                } catch (Throwable t) {
                    CrashLog.note("drawer.log", "open " + pkg + ": " + t);
                }
            }
        }).start();
    }

    /** A tile: the package's launch entry, as Launch in the Manager does, through pkg-launch when held: right after
     *  HOME. A message from pkg-launch is shown. */
    static void launch(final Context app, final String id, final boolean held) {
        new Thread(new Runnable() {
            public void run() {
                final String text = (held ? Cli.launch(id) : Cli.launch(app, id)).out;
                if (text.length() == 0) return;
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    public void run() {
                        Ui.toast(app, text);
                    }
                });
            }
        }).start();
    }

    public void opened() {
        stripTouchable(false);
        touched();
    }

    public void touched() {
        main.removeCallbacks(idle);
        if (shadeShown && config.close > 0) main.postDelayed(idle, config.close * 1000L);
    }

    public void pulled(float px) {
        if (strip != null) strip.setCover(px);
    }

    public void closed() {
        main.removeCallbacks(idle);
        hideShade();
        stripTouchable(true);
    }
}
