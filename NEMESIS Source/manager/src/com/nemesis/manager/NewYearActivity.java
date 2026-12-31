package com.nemesis.manager;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import java.util.Calendar;

/** The New Year greeting: over the whole screen when the car is started on January 1, at each start until it is
 *  answered. To see it on another day: am start -n com.nemesis.manager/.NewYearActivity, as root. */
public class NewYearActivity extends Activity {
    private static final String ANSWERED = "new_year";
    /** How long a start waits for the unit's real time. */
    private static final int CLOCK_TRIES = 24;
    private static final long CLOCK_MS = 5000;

    /** After a start: shows it when it is due. True when it did. Waits: not on the main thread. */
    static boolean greet(Context c) {
        try {
            for (int i = 0; i < CLOCK_TRIES && !UpdateRule.clockSane(System.currentTimeMillis()); i++)
                SystemClock.sleep(CLOCK_MS);
            if (!due(c)) return false;
            AutoLaunch.afterDrive(); // the auto-launched apps are on screen by now
            if (DialogActivity.visible) return false;
            c.startActivity(new Intent(c, NewYearActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (Throwable t) {
            CrashLog.record(t);
            return false;
        }
    }

    private static boolean due(Context c) {
        Calendar now = Calendar.getInstance();
        return UpdateRule.newYear(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH),
                prefs(c).getInt(ANSWERED, 0));
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("flags", MODE_PRIVATE);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Ui.setLayout(this, R.layout.new_year)) {
            Ui.close(this);
            return;
        }
        if (savedInstanceState == null) ((Lines) findViewById(R.id.lines)).enter();
        ((Btn) findViewById(R.id.thanks)).look(Btn.MAIN).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                prefs(NewYearActivity.this).edit()
                        .putInt(ANSWERED, Calendar.getInstance().get(Calendar.YEAR)).commit();
                Ui.close(NewYearActivity.this);
            }
        });
    }

    /** As Page's. */
    @Override
    public View onCreateView(String name, Context c, AttributeSet a) {
        View v = Look.text(name, c, a);
        return v != null ? v : super.onCreateView(name, c, a);
    }

    /** Uncovered again, for one by CarPlay closing, when its day may be over. */
    @Override
    protected void onRestart() {
        super.onRestart();
        if (!due(this)) Ui.close(this);
    }
}
