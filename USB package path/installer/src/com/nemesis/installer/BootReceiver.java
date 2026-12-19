package com.nemesis.installer;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Open the installation interface once Android has booted after the USB drop (see Prompt). */
public class BootReceiver extends BroadcastReceiver {
    public void onReceive(Context context, Intent intent) {
        Prompt.catchCrashes();
        String action = String.valueOf(intent.getAction());
        if (Prompt.CHECK.equals(action)) {
            Prompt.check(context, intent.getIntExtra("n", 0));
        } else {
            Prompt.start(context, action);
        }
    }
}
