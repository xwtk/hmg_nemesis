package com.nemesis.manager;

import android.app.IntentService;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.util.List;

/** Started by the USB handler (usb.c) for a drive with a package list that went in: reads it, and asks about the
 *  updates on it, or else about the packages that are not installed. With neither it stays quiet. A list of one package
 *  gets that package's own question. */
public class StickService extends IntentService {
    private static final int TRIES = 5;
    /** The last one that went in has nothing to ask about: a question about one before it, still waiting, is over. */
    private static boolean quiet;

    public StickService() {
        super("NemesisStick");
    }

    @Override
    protected void onHandleIntent(Intent intent) {
        try {
            Stick.arrived();
            // No answer yet, or mounted a second time meanwhile: again in a second
            for (int i = 1; Stick.read() == null || !Stick.same(); i++) {
                if (i == TRIES) return;
                SystemClock.sleep(1000);
            }
        } catch (Throwable t) {
            CrashLog.note("update.log", "usb drive: " + t);
            return;
        }
        final Context app = getApplicationContext();
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            public void run() {
                boolean asked = ask(app);
                // Out again, it says nothing about the one before: that may be this one, mounted a second time
                if (asked || Stick.mounts().length() > 0) quiet = !asked;
                if (!asked) AutoLaunch.drive(false);
            }
        });
    }

    /** No need to ask: the USB side of My Packages shows it, or it is out again. */
    private static boolean settled(Context c) {
        return MainActivity.usbShown(c) || Stick.mounts().length() == 0;
    }

    /** A question that waited is over: the same, or another drive is in its place. */
    static boolean over(Context c) {
        return quiet || settled(c);
    }

    private static boolean ask(Context c) {
        if (settled(c)) return false;
        List<Queue.Job> jobs = Queue.list();
        List<StoreList.Entry> rows = Stick.last().rows;
        int updates = Page.usbUpdates(c, jobs).size();
        int n = updates > 0 ? updates : StoreList.fresh(rows, Downloads.busy(c, jobs));
        if (n == 0) return false;
        if (rows.size() == 1) askOne(c, rows.get(0));
        else PkgUpdates.popup(c, n, true, updates == 0);
        return true;
    }

    /** As a drive made for one package asks (type=install). */
    private static void askOne(Context c, StoreList.Entry e) {
        Intent i = PackageActivity.installIntent(c, e).putExtra("nemesis_usb", true);
        if (!e.isInstalled) i.putExtra("nemesis_note", e.legacy ? c.getString(R.string.legacy_warning) : "");
        DialogActivity.show(c, i);
    }
}
