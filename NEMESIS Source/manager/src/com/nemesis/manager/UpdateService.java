package com.nemesis.manager;

import android.app.IntentService;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.SystemClock;

import java.io.File;
import java.util.Map;

/** Android-up work and the background update check. Runs off the main thread. */
public class UpdateService extends IntentService {
    static final String ACTION_ANDROID_UP = "com.nemesis.manager.ANDROID_UP";
    static final String ACTION_TICK = "com.nemesis.manager.UPDATE_TICK";
    static final String ACTION_WOKE = "com.nemesis.manager.SCREEN_BACK";
    // CarPlay comes up about a second after the screen and would cover an earlier launch.
    private static final long WOKE_DELAY_MS = 3000;
    static final String ZIP_NAME = "nemesis-update.zip";
    private static final String PREFS = "update_check";

    public UpdateService() {
        super("NemesisUpdate");
    }

    @Override
    protected void onHandleIntent(Intent intent) {
        if (intent == null) return;
        try {
            if (ACTION_ANDROID_UP.equals(intent.getAction())) {
                AutoLaunch.run(this);
                // Interrupted work comes first; the questions then wait for this version's next boot.
                if (!askResume() && (openFirstRun() || NewYearActivity.greet(this))) {
                    // The update popup would take the question's place; the next tick checks.
                    sweep(this);
                    Feedback.sync(this);
                    return;
                }
            }
            if (ACTION_WOKE.equals(intent.getAction())) {
                SystemClock.sleep(WOKE_DELAY_MS);
                AutoLaunch.run(this);
                if (NewYearActivity.greet(this)) return;
            }
            sweep(this);
            Feedback.sync(this);
            if (!backgroundCheck()) packageCheck();
        } catch (Throwable t) {
            CrashLog.note("update.log", "service: " + t);
        }
    }

    /** Work a reboot cut off: My Packages asks whether to continue it. True when it asked. */
    private boolean askResume() {
        boolean cut = Downloads.hasInterrupted(this);
        for (Queue.Job j : Queue.list()) cut |= "interrupted".equals(j.state);
        if (!cut) return false;
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        i.putExtra("ask_resume", true);
        startActivity(i);
        return true;
    }

    /** The first boot on a new install or version with a first-start question open: the Manager
     *  opens and asks them one after another (FirstRun). True when it opened. */
    private boolean openFirstRun() {
        try {
            if (!FirstRun.takeFirstBoot(this)) return false;
            // The auto-launched apps are on screen by now; a USB drive's question goes before it.
            AutoLaunch.afterDrive();
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            i.putExtra(FirstRun.EXTRA, true);
            startActivity(i);
            return true;
        } catch (Throwable t) {
            CrashLog.note("update.log", "first run: " + t);
            return false;
        }
    }

    /** Packages get their own 24 h clock. A popup on screen waits for the next tick. Only the Store's: a USB drive's
     *  are asked about when it goes in (StickService). */
    private void packageCheck() {
        SharedPreferences p = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (DialogActivity.visible || !UpdateRule.due(System.currentTimeMillis(), p.getLong("pkg_wall", 0),
                SystemClock.elapsedRealtime(), p.getLong("pkg_elapsed", 0))) return;
        PkgUpdates.Found f = PkgUpdates.find(this);
        int n = f.updates.size();
        if (!f.onlineFailed || n > 0) saveMark(this, "pkg_wall", "pkg_elapsed");
        if (n > 0) PkgUpdates.popup(this, n, false, false);
    }

    /** Failures stay silent and leave the last-check time alone, so the next tick retries.
     *  True when this put a popup on screen. */
    private boolean backgroundCheck() {
        SharedPreferences p = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        // A popup on screen (a first-start question) would be replaced: wait for the next tick.
        if (DialogActivity.visible) return false;
        if (!UpdateRule.due(System.currentTimeMillis(), p.getLong("wall", 0),
                SystemClock.elapsedRealtime(), p.getLong("elapsed", 0))) return false;
        try {
            File f = fetch(this, null, null);
            if (f == null) return false;
            Intent i = new Intent(this, DialogActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            i.putExtra("nemesis_mode", "confirm_online_update");
            i.putExtra("nemesis_path", f.getPath());
            i.putExtra("nemesis_name", zipVersion(f));
            startActivity(i);
            return true;
        } catch (Throwable t) {
            if (!Portal.blocked(t)) CrashLog.note("update.log", "check failed: " + t);
            return false;
        }
    }

    /** The downloaded update, or null when none is newer than this install. A zip that is
     *  no newer (updated since, by stick or online) or unreadable is deleted. */
    private static File held(Context c) {
        File f = new File(Portal.downloadDir(c), ZIP_NAME);
        File cached = new File(c.getCacheDir(), ZIP_NAME);
        if (!cached.equals(f)) cached.delete(); // from before downloads moved to NEMESIS storage
        if (!f.isFile()) return null;
        String v = zipVersion(f);
        if (v != null && UpdateRule.compare(v, Ui.versionName(c)) > 0) return f;
        f.delete();
        return null;
    }

    /** The downloaded update when it is newer than this install, else null. Only reads: About shows it. */
    static File ready(Context c) {
        File f = new File(Portal.downloadDir(c), ZIP_NAME);
        String v = f.isFile() ? zipVersion(f) : null;
        return v != null && UpdateRule.compare(v, Ui.versionName(c)) > 0 ? f : null;
    }

    static String zipVersion(File f) {
        Map<String, String> m = Cli.fields(Cli.run("pkg-info", f.getPath()));
        return "nemesis.core".equals(m.get("id")) ? m.get("package-version") : null;
    }

    /** Leftovers of downloads. Half a NEMESIS update stays as long as a stopped download's files, for the next check to
     *  go on with, or until there is a whole one. An update popup on screen may own that one, so they wait. */
    static void sweep(Context c) {
        Downloads.sweep(c);
        if (DialogActivity.visible) return;
        // Downloads moved to NEMESIS storage; the cache holds ones from before, or from while it was missing.
        File[] dirs = {Portal.downloadDir(c), c.getCacheDir()};
        for (File d : dirs) {
            File[] all = d.listFiles();
            if (all != null) for (File f : all) {
                String n = f.getName();
                if (!DownloadRule.partOf(n, ZIP_NAME) || Portal.writing(n)) continue;
                if (!DownloadRule.lasting(n) || !DownloadRule.keep(System.currentTimeMillis(), f.lastModified(), d.getUsableSpace()))
                    f.delete();
            }
        }
        if (held(c) != null) Portal.dropParts(c, ZIP_NAME);
    }

    /** The update to offer: the one on disk when the portal has nothing newer or cannot be
     *  reached, else a fresh download (replacing an older one). Null when up to date.
     *  onDownload, or null, runs just before a download starts; watch: see Portal.download. */
    static File fetch(Context c, Runnable onDownload, Portal.Fetch watch) throws Exception {
        File have = held(c);
        Portal.Update u;
        try {
            u = latest(c);
        } catch (Exception e) {
            if (have != null) return have;
            throw e;
        }
        // The portal answered: this check counts, even when it only offers what is on disk.
        if (u == null) {
            if (have != null) have.delete();
            Portal.dropParts(c, ZIP_NAME);
            saveChecked(c);
            return null;
        }
        if (have != null) {
            if (u.version.equals(zipVersion(have))) {
                saveChecked(c);
                return have;
            }
            have.delete();
        }
        if (watch != null) watch.version = u.version;
        if (onDownload != null) onDownload.run();
        File f = Portal.download(c, u.url, u.sha256, ZIP_NAME, watch);
        if (f == null) throw new java.io.IOException("bad hash for " + u.version);
        saveChecked(c);
        return f;
    }

    /** True when there is no update, on disk or at the portal: that check counts, as fetch's does. */
    static boolean none(Context c) throws Exception {
        if (ready(c) != null || latest(c) != null) return false;
        Portal.dropParts(c, ZIP_NAME);
        saveChecked(c);
        return true;
    }

    static Portal.Update latest(Context c) throws Exception {
        Map<String, String> ids = Cli.fields(Cli.run("compat-check", "any", "any"));
        return Portal.latestUpdate(c, Ui.versionName(c), ids.get("os"), ids.get("model"));
    }

    static void saveChecked(Context c) {
        saveMark(c, "wall", "elapsed");
    }

    private static void saveMark(Context c, String wallKey, String elapsedKey) {
        long wall = System.currentTimeMillis();
        SharedPreferences.Editor e = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        if (UpdateRule.clockSane(wall)) e.putLong(wallKey, wall);
        e.putLong(elapsedKey, SystemClock.elapsedRealtime());
        e.commit();
    }
}
