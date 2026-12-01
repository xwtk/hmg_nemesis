package com.mobis.market;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/** Hands its own package name to NEMESIS Manager, which opens itself or runs that package. */
public class MarketMainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            startActivity(new Intent(Intent.ACTION_MAIN)
                    .setClassName("com.nemesis.manager", "com.nemesis.manager.TileActivity")
                    .putExtra("nemesis_stub", getPackageName())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception ignored) {
            // Manager not installed: nothing to open
        }
        try {
            finish();
        } catch (SecurityException ignored) {
            // HMG's ActivityManager checks GET_TASKS in finish(); noHistory removes it anyway
        }
    }
}
