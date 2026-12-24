package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import java.util.ArrayList;
import java.util.List;

/** A setting with one of several values: the trigger button, and the drawer's pull area (cards) and auto-close.
 *  A tap saves it and goes back. */
public class ChoiceActivity extends Page {
    static final String TRIGGER = "trigger", AREA = "area", CLOSE = "close";
    private String what;

    static void open(Page from, String what) {
        from.startActivity(new Intent(from, ChoiceActivity.class).putExtra("choice", what));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        what = getIntent().getStringExtra("choice");
        int title = AREA.equals(what) ? R.string.drawer_area : CLOSE.equals(what) ? R.string.drawer_close : R.string.trigger_button;
        if (open(SETTINGS, true, getString(title), 0, R.layout.list)) show();
    }

    private void show() {
        List<Row> out = new ArrayList<Row>();
        final DrawerConfig c = DrawerService.load(this);
        if (AREA.equals(what)) {
            out.add(Row.note(getString(R.string.drawer_area_note)));
            for (String e : DrawerConfig.EDGES) {
                Row r = new Row(Row.AREAS, e, "", "");
                r.cards = new Row[DrawerConfig.AREAS.length];
                for (int i = 0; i < r.cards.length; i++) {
                    String a = DrawerConfig.AREAS[i];
                    r.cards[i] = choice(DrawerActivity.areaLabel(this, e, a), e + "/" + a, c.edge + "/" + c.area);
                }
                out.add(r);
            }
        } else if (CLOSE.equals(what)) {
            out.add(Row.note(getString(R.string.drawer_close_note)));
            for (int s : DrawerConfig.CLOSES)
                out.add(choice(DrawerActivity.closeLabel(this, s), String.valueOf(s), String.valueOf(c.close)));
        } else {
            out.add(Row.note(getString(R.string.trigger_hint)));
            for (Trigger.Item t : Trigger.ALL) out.add(choice(t.label, t.suffix, Trigger.suffix(this)));
        }
        rows.show(out);
    }

    private Row choice(String label, final String value, String now) {
        Row r = new Row(Row.ROW, value, label, "");
        r.radio = value.equals(now);
        return r.tap(new Runnable() {
            public void run() {
                save(ChoiceActivity.this, value);
                show();
                // Long enough to see the mark move
                handler.postDelayed(new Runnable() {
                    public void run() {
                        if (!isFinishing()) onBackPressed();
                    }
                }, 180);
            }
        });
    }

    private void save(Context ctx, String value) {
        if (!AREA.equals(what) && !CLOSE.equals(what)) {
            Trigger.save(ctx, value);
            return;
        }
        DrawerConfig c = DrawerService.load(ctx);
        if (CLOSE.equals(what)) {
            c.close = Integer.parseInt(value);
        } else {
            String[] ea = value.split("/");
            c.edge = ea[0];
            c.area = ea[1];
        }
        DrawerService.save(ctx, c);
    }
}
