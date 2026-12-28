package com.nemesis.manager;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Map;

/** Resets the Manager's own preferences; packages and NEMESIS settings are untouched. */
final class ManagerReset {
    private ManagerReset() {
    }

    @SuppressWarnings("deprecation")
    static void reset(Context c) {
        c.getSharedPreferences("nemesis_options", Context.MODE_PRIVATE).edit().clear().commit();
        c.getSharedPreferences("drawer", Context.MODE_MULTI_PROCESS).edit().clear().commit();
        DrawerService.sync(c);
        c.getSharedPreferences("auto_launch", Context.MODE_PRIVATE).edit().clear().commit();
        c.getSharedPreferences("setup_press", Context.MODE_PRIVATE).edit().clear().commit();
        SharedPreferences flags = c.getSharedPreferences("flags", Context.MODE_PRIVATE);
        SharedPreferences.Editor ed = flags.edit();
        for (Map.Entry<String, ?> e : flags.getAll().entrySet()) {
            String k = e.getKey();
            if (k.startsWith("choice_") || k.equals("ota_asked_version") || k.equals("first_run_seen_version"))
                ed.remove(k);
        }
        ed.commit();
    }
}
