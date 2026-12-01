package com.nemesis.manager;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

/**
 * Opened by a launcher stub (Stubs) with its package name. The market stub opens the Manager;
 * a package's stub runs its launch entry, as Launch in the Manager does. No window.
 */
public class TileActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String stub = getIntent().getStringExtra("nemesis_stub");
        final String id = Stubs.idOf(stub);
        final Context app = getApplicationContext();
        if (Stubs.MARKET.equals(stub))
            startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        Ui.close(this);
        if (id == null) return;
        new Thread(new Runnable() {
            public void run() {
                final String text = Cli.run("pkg-launch", id).replace("ok launched " + id, "").trim();
                if (text.length() == 0) return;
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    public void run() {
                        Toast.makeText(app, text, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }
}
