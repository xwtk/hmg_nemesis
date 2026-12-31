package com.nemesis.manager;

import android.os.Bundle;

/** Where to donate to NEMESIS, as codes for a phone: there is no browser in the car. */
public class DonateActivity extends Page {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        open(ABOUT, true, getString(R.string.donate), 0, R.layout.donate_body);
    }
}
