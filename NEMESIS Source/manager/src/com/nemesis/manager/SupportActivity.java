package com.nemesis.manager;

import android.os.Bundle;
import android.widget.TextView;

/** Support the Devs, under About: a QR code to NEMESIS on GitHub, whose Sponsor button lists who to support. */
public class SupportActivity extends Page {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!open(ABOUT, true, getString(R.string.support), 0, R.layout.support_body)) return;
        ((TextView) findViewById(R.id.support_url)).setText(AboutActivity.SOURCE);
    }
}
