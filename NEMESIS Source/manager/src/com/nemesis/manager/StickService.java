package com.nemesis.manager;

import android.app.IntentService;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.util.List;

/** Started by the USB handler (usb.c) for a drive with a package list that went in: reads it, and asks about the
 *  updates on it, or else about the packages that are not installed. With neither it stays quiet. */
public class StickService extends IntentService {
    private static final int TRIES = 5;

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
                ask(app);
            }
        });
    }

    /** No need to ask: the USB side of My Packages shows it, or it is out again. */
    static boolean settled() {
        return MainActivity.usbShown || Stick.mounts().length() == 0;
    }

    private static void ask(Context c) {
        if (settled()) return;
        List<Queue.Job> jobs = Queue.list();
        int updates = Page.usbUpdates(c, jobs).size();
        int n = updates > 0 ? updates : StoreList.fresh(Stick.last().rows, Downloads.busy(c, jobs));
        if (n > 0) PkgUpdates.popup(c, n, true, updates == 0);
    }
}
