package com.nemesis.manager;

import android.content.Intent;
import android.os.Bundle;

import java.util.ArrayList;
import java.util.List;

/** About: the version and its update check, how to support the people who make NEMESIS, and where to read more. */
public class AboutActivity extends Page {
    /** Shown to read, not tapped: there is no browser in the car. */
    static final String WEBSITE = "xwtk.cloud/services/nemesis", SOURCE = "github.com/xwtk/hmg_nemesis";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (open(ABOUT, false, getString(R.string.about), 0, R.layout.list)) show();
    }

    private void show() {
        List<Row> out = new ArrayList<Row>();
        out.add(Row.tall(getString(R.string.title) + " " + Ui.versionName(this), getString(R.string.version_sum))
                .act(getString(R.string.check_updates), Btn.PLAIN, new Runnable() {
            public void run() {
                ask("update_check");
            }
        }));
        out.add(Row.tall(getString(R.string.support), getString(R.string.support_sum)).more(new Runnable() {
            public void run() {
                startActivity(new Intent(AboutActivity.this, SupportActivity.class));
            }
        }));
        out.add(Row.head(getString(R.string.links)));
        out.add(Row.tall(getString(R.string.website), WEBSITE));
        out.add(Row.tall(getString(R.string.github), SOURCE));
        rows.show(out);
    }
}
