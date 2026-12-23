package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** The page of one setting of a package: one of several to choose, several to tick, a colour, an app, a number or a text
 *  to enter; or a page of further settings. */
public class SettingActivity extends Page {
    /** Long enough to see the mark move */
    private static final int BACK_MS = 180;
    private PkgSettings settings;
    private String key;
    private List<String[]> apps;
    private boolean entry, saving;
    /** It could be changed when this was last drawn: not while its package is worked on. */
    private boolean could;
    /** The list is where it opens: with the chosen one in sight. */
    private boolean placed;
    /** Why the last one entered was not saved. */
    private String refused;

    static void open(Page from, String id, PkgSetting s) {
        PkgSettings.of(id).stay = true;
        from.startActivity(new Intent(from, SettingActivity.class).putExtra("nemesis_id", id).putExtra("setting_key", s.key)
                .putExtra("section", from.section));
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        settings = PkgSettings.of(String.valueOf(getIntent().getStringExtra("nemesis_id")));
        key = String.valueOf(getIntent().getStringExtra("setting_key"));
        PkgSetting s = settings.find(key);
        entry = s != null && (s.is("text") || s.is("number"));
        placed = saved != null;
        // Its list is there whenever a row opened this page; not when Android brings it back after the Manager was ended.
        if (!open(getIntent().getIntExtra("section", PACKAGES), true, s == null ? "" : s.title(), 0,
                entry ? R.layout.setting_entry : R.layout.list)) return;
        if (s == null) {
            Ui.close(this);
            return;
        }
        if (entry) bindEntry(s, saved == null);
        else if (s.is("app")) loadApps();
        show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        settings.resume(new Runnable() {
            public void run() {
                show();
            }
        });
    }

    @Override
    protected void onPause() {
        settings.pause();
        super.onPause();
    }

    @Override
    public void finish() {
        if (settings != null) settings.stay = true;
        super.finish();
    }

    @Override
    void poll() {
        super.poll();
        settings.poll();
        if (usable() == could) return;
        if (!could) settings.load(false); // the update may have changed what there is to choose
        show();
    }

    private void loadApps() {
        background(new Runnable() {
            public void run() {
                final List<String[]> found = AppList.load(SettingActivity.this, false, false);
                ui(new Runnable() {
                    public void run() {
                        apps = found;
                        show();
                    }
                });
            }
        });
    }

    private boolean usable() {
        return !Queue.busy(settings.id);
    }

    private void show() {
        final PkgSetting s = settings.find(key);
        // An update has done away with it, it was uninstalled, or nothing on this page shows any more
        if (s == null || (s.is("page") && !settings.any(key))) {
            if (!isFinishing()) Ui.close(this);
            return;
        }
        settings.restart(this);
        could = usable();
        String bad = settings.wrong(key);
        if (entry) {
            hint(s, bad);
            return;
        }
        List<Row> out = new ArrayList<Row>();
        if (!could) out.add(Row.note(getString(R.string.settings_busy)));
        if (s.is("page")) {
            if (s.get("summary").length() > 0) out.add(Row.note(s.get("summary")));
            settings.rows(this, key, could, out);
            rows.show(out);
            return;
        }
        String about = about(s);
        if (about.length() > 0) out.add(Row.note(about));
        if (bad != null) {
            Row r = Row.tall(s.title(), bad);
            r.summaryColor = R.color.warn;
            r.warn = true;
            out.add(r);
        }
        String value = settings.value(s);
        if (s.is("multi")) {
            List<String> on = PkgSetting.words(value);
            for (String[] c : s.choices()) out.add(tick(s, c, on));
        } else if (s.is("app")) {
            if (apps == null) out.add(Row.load());
            else {
                out.add(one(s, "", getString(R.string.none), value));
                for (String[] a : apps) out.add(one(s, a[0], a[1], value).icon(Icons.APP + a[0]));
            }
        } else {
            for (String[] c : s.choices()) {
                Row r = one(s, c[0], c[1], value);
                if (s.is("color")) r.value = Swatch.text(this, c[0]);
                out.add(r);
            }
        }
        rows.show(out);
        placed |= s.is("multi"); // it stays under the finger that ticks
        int at = rows.find(value);
        if (placed || at < 0) return;
        placed = true;
        list.setSelection(Math.max(0, at - 2));
    }

    private String about(PkgSetting s) {
        String when = s.when(this), sum = s.get("summary");
        return sum + (sum.length() > 0 && when.length() > 0 ? " " : "") + when;
    }

    private Row one(final PkgSetting s, final String word, String name, String now) {
        Row r = new Row(Row.ROW, word, name, "");
        r.tall = true;
        r.radio = word.equals(now);
        return could ? r.tap(new Runnable() {
            public void run() {
                settings.set(s, word, null);
                handler.postDelayed(new Runnable() {
                    public void run() {
                        if (!isFinishing()) onBackPressed();
                    }
                }, BACK_MS);
            }
        }) : faint(r);
    }

    private Row tick(final PkgSetting s, final String[] c, final List<String> on) {
        Row r = new Row(Row.ROW, c[0], c[1], "").box(on.contains(c[0]));
        r.tall = true;
        return could ? r.tap(new Runnable() {
            public void run() {
                // As they are now: this row may be older than the last tap.
                List<String> now = PkgSetting.words(settings.value(s));
                if (!now.remove(c[0])) now.add(c[0]);
                StringBuilder sb = new StringBuilder();
                for (String[] each : s.choices()) if (now.contains(each[0])) sb.append(sb.length() > 0 ? "," : "").append(each[0]);
                settings.set(s, sb.toString(), null);
            }
        }) : faint(r);
    }

    private static Row faint(Row r) {
        r.faint = true;
        return r;
    }

    // ---- a number or a text ----

    private EditText field() {
        return (EditText) findViewById(R.id.entry);
    }

    private void bindEntry(final PkgSetting s, boolean first) {
        final EditText field = field();
        boolean number = s.is("number");
        int type = number ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
        if (number && (s.get("min").length() == 0 || s.get("min").startsWith("-"))) type |= InputType.TYPE_NUMBER_FLAG_SIGNED;
        if (number && s.get("step").indexOf('.') >= 0) type |= InputType.TYPE_NUMBER_FLAG_DECIMAL;
        if (!number && s.secret()) type |= InputType.TYPE_TEXT_VARIATION_PASSWORD;
        field.setInputType(type);
        field.setHint(s.get("hint"));
        String most = s.get("max");
        // One that is there may be longer here: an emoji counts as two.
        field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(Math.max(settings.value(s).length(),
                number ? 20 : most.length() > 0 ? Integer.parseInt(most) : 255))});
        TextView unit = (TextView) findViewById(R.id.entry_unit);
        unit.setText(s.get("unit"));
        if (first) {
            field.setText(settings.value(s));
            field.selectAll();
        }
        field.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int action, KeyEvent e) {
                save();
                return true;
            }
        });
        findViewById(R.id.entry_save).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                save();
            }
        });
        ((Btn) findViewById(R.id.entry_save)).look(Btn.MAIN);
        ((TextView) findViewById(R.id.entry_about)).setText(about(s));
        field.requestFocus();
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
    }

    /** Under the field: what fits, or why the last one did not. */
    private void hint(PkgSetting s, String bad) {
        TextView t = (TextView) findViewById(R.id.entry_note);
        if (refused != null) bad = refused;
        boolean slow = settings.slow(key);
        t.setText(slow ? Dots.after(getString(R.string.applying), Dots.now())
                : !could ? getString(R.string.settings_busy) : bad != null ? bad : range(s));
        t.setTextColor(getResources().getColor(could && !slow && bad != null ? R.color.warn : R.color.sub));
        ((Btn) findViewById(R.id.entry_save)).usable(could && !saving);
    }

    private String range(PkgSetting s) {
        String lo = s.get("min"), hi = s.get("max");
        boolean text = s.is("text");
        if (text && lo.length() > 0 && !"0".equals(lo) && hi.length() > 0)
            return getString(R.string.chars_range).replace("%a", lo).replace("%b", hi);
        if (text) return hi.length() > 0 ? getString(R.string.chars_most).replace("%b", hi) : "";
        if (lo.length() > 0 && hi.length() > 0) return getString(R.string.number_range).replace("%a", s.unit(lo)).replace("%b", s.unit(hi));
        if (lo.length() > 0) return getString(R.string.number_least).replace("%a", s.unit(lo));
        return hi.length() > 0 ? getString(R.string.number_most).replace("%b", s.unit(hi)) : "";
    }

    private void save() {
        final PkgSetting s = settings.find(key);
        if (s == null || saving || !usable()) return;
        saving = true;
        ((Btn) findViewById(R.id.entry_save)).usable(false);
        settings.set(s, field().getText().toString().trim(), new PkgSettings.After() {
            public boolean ended(String why) {
                saving = false;
                if (isFinishing() || isDestroyed()) return false;
                refused = why;
                hint(s, null);
                if (why != null) return true;
                ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(field().getWindowToken(), 0);
                onBackPressed();
                return true;
            }
        });
    }
}
