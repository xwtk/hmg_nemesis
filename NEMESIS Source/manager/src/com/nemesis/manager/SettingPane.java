package com.nemesis.manager;

import android.content.Context;
import android.text.InputFilter;
import android.text.InputType;
import android.text.Spanned;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** One setting of a package, in place of the rows on the package's page (PackageActivity.open), its name in the title
 *  bar: one of several to choose, several to tick, a colour, an app, a number or a text to enter; or a page of further
 *  settings. */
final class SettingPane {
    /** Long enough to see the mark move */
    private static final int BACK_MS = 180;
    final String key;
    final View view;
    private final PackageActivity p;
    private final PkgSettings settings;
    private final RowList list;
    private final Rows rows;
    private final boolean entry;
    private List<String[]> apps;
    private boolean saving;
    /** It can be changed: not while its package is worked on. */
    private boolean could;
    /** The list is where it opens: with the chosen one in sight. */
    private boolean placed;
    /** Why the last one entered was not saved. */
    private String refused;

    /** again: Android made the page anew, for day or night say. */
    SettingPane(PackageActivity p, PkgSettings settings, PkgSetting s, ViewGroup in, boolean again) {
        this.p = p;
        this.settings = settings;
        key = s.key;
        entry = s.is("text") || s.is("number");
        placed = again;
        view = p.getLayoutInflater().inflate(R.layout.setting_pane, in, false);
        rows = new Rows(p);
        list = (RowList) view.findViewById(R.id.pane_list);
        list.fill(rows);
        if (!entry) {
            if (s.is("app")) loadApps();
            return;
        }
        list.setVisibility(View.GONE);
        p.getLayoutInflater().inflate(R.layout.setting_entry, (ViewGroup) view);
        bindEntry(s);
    }

    /** False: an update has done away with it, or nothing in it shows any more. */
    boolean there() {
        PkgSetting s = settings.find(key);
        return s != null && (!s.is("page") || settings.any(key));
    }

    /** It is on screen now. */
    void opened() {
        if (!entry) return;
        final EditText field = field();
        field.requestFocus();
        field.post(new Runnable() {
            public void run() {
                keyboard().showSoftInput(field, 0);
            }
        });
    }

    void closed() {
        if (entry) keyboard().hideSoftInputFromWindow(field().getWindowToken(), 0);
    }

    private InputMethodManager keyboard() {
        return (InputMethodManager) p.getSystemService(Context.INPUT_METHOD_SERVICE);
    }

    void redraw() {
        rows.redraw();
    }

    private void loadApps() {
        Page.background(new Runnable() {
            public void run() {
                final List<String[]> found = AppList.load(p, true);
                found.remove(0); // the Manager itself
                p.ui(new Runnable() {
                    public void run() {
                        apps = found;
                        if (there()) show();
                    }
                });
            }
        });
    }

    void show() {
        final PkgSetting s = settings.find(key);
        p.title(s.title(), true);
        could = !Queue.busy(settings.id);
        String bad = settings.wrong(key);
        if (entry) {
            hint(s, bad);
            return;
        }
        List<Row> out = new ArrayList<Row>();
        if (!could) out.add(Row.note(p.getString(R.string.settings_busy)));
        if (s.is("page")) {
            if (s.get("summary").length() > 0) out.add(Row.note(s.get("summary")));
            settings.rows(p, key, could, out);
            rows.show(out);
            return;
        }
        String about = about(s);
        if (about.length() > 0) out.add(Row.note(about));
        if (bad != null) {
            Row r = Row.tall(s.title(), bad);
            r.whole = true;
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
                out.add(one(s, "", p.getString(R.string.none), value));
                for (String[] a : apps) out.add(one(s, a[0], a[1], value).icon(Icons.APP + a[0]));
            }
        } else {
            for (String[] c : s.choices()) {
                Row r = one(s, c[0], c[1], value);
                if (s.is("color")) r.value = Swatch.text(p, c[0]);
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
        String when = s.when(p), sum = s.get("summary");
        return sum + (sum.length() > 0 && when.length() > 0 ? " " : "") + when;
    }

    private Row one(final PkgSetting s, final String word, String name, String now) {
        Row r = new Row(Row.ROW, word, name, "");
        r.tall = r.whole = true;
        r.radio = word.equals(now);
        return could ? r.tap(new Runnable() {
            public void run() {
                settings.set(s, word, null);
                p.handler.postDelayed(new Runnable() {
                    public void run() {
                        p.close(SettingPane.this);
                    }
                }, BACK_MS);
            }
        }) : faint(r);
    }

    private Row tick(final PkgSetting s, final String[] c, final List<String> on) {
        Row r = new Row(Row.ROW, c[0], c[1], "").box(on.contains(c[0]));
        r.tall = r.whole = true;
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
        return (EditText) view.findViewById(R.id.entry);
    }

    private void bindEntry(PkgSetting s) {
        final EditText field = field();
        boolean number = s.is("number");
        int type = number ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
        if (number && (s.get("min").length() == 0 || s.get("min").startsWith("-"))) type |= InputType.TYPE_NUMBER_FLAG_SIGNED;
        if (number && s.get("step").indexOf('.') >= 0) type |= InputType.TYPE_NUMBER_FLAG_DECIMAL;
        if (!number && s.secret()) type |= InputType.TYPE_TEXT_VARIATION_PASSWORD;
        field.setInputType(type);
        field.setHint(s.get("hint"));
        String most = s.get("max");
        field.setFilters(new InputFilter[] {atMost(number ? 20 : most.length() > 0 ? Integer.parseInt(most) : 255)});
        TextView unit = (TextView) view.findViewById(R.id.entry_unit);
        unit.setText(s.get("unit"));
        // After the page was made anew Android puts back what had been typed.
        field.setText(settings.value(s));
        field.selectAll();
        field.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int action, KeyEvent e) {
                save();
                return true;
            }
        });
        Btn save = (Btn) view.findViewById(R.id.entry_save);
        save.look(Btn.MAIN).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                save();
            }
        });
        ((TextView) view.findViewById(R.id.entry_about)).setText(about(s));
    }

    /** As many characters as nemesis counts: an emoji is one, and two for Android's own filter. */
    private static InputFilter atMost(final int most) {
        return new InputFilter() {
            public CharSequence filter(CharSequence in, int start, int end, Spanned old, int from, int to) {
                int room = most - Character.codePointCount(old, 0, from) - Character.codePointCount(old, to, old.length());
                if (Character.codePointCount(in, start, end) <= room) return null;
                return room <= 0 ? "" : in.subSequence(start, Character.offsetByCodePoints(in, start, room));
            }
        };
    }

    /** Under the field: what fits, or why the last one did not. */
    private void hint(PkgSetting s, String bad) {
        TextView t = (TextView) view.findViewById(R.id.entry_note);
        if (refused != null) bad = refused;
        boolean slow = settings.slow(key);
        t.setText(slow ? Dots.after(p.getString(R.string.applying), Dots.now())
                : !could ? p.getString(R.string.settings_busy) : bad != null ? bad : range(s));
        t.setTextColor(p.getResources().getColor(could && !slow && bad != null ? R.color.warn : R.color.sub));
        ((Btn) view.findViewById(R.id.entry_save)).usable(could && !saving);
    }

    private String range(PkgSetting s) {
        String lo = s.get("min"), hi = s.get("max");
        boolean text = s.is("text");
        if (text && lo.length() > 0 && !"0".equals(lo) && hi.length() > 0)
            return p.getString(R.string.chars_range).replace("%a", lo).replace("%b", hi);
        if (text) return hi.length() > 0 ? p.getString(R.string.chars_most).replace("%b", hi) : "";
        if (lo.length() > 0 && hi.length() > 0) return p.getString(R.string.number_range).replace("%a", s.unit(lo)).replace("%b", s.unit(hi));
        if (lo.length() > 0) return p.getString(R.string.number_least).replace("%a", s.unit(lo));
        return hi.length() > 0 ? p.getString(R.string.number_most).replace("%b", s.unit(hi)) : "";
    }

    private void save() {
        final PkgSetting s = settings.find(key);
        if (s == null || saving || Queue.busy(settings.id)) return;
        saving = true;
        ((Btn) view.findViewById(R.id.entry_save)).usable(false);
        settings.set(s, field().getText().toString().trim(), new PkgSettings.After() {
            public boolean ended(String why) {
                saving = false;
                if (!p.shows(SettingPane.this)) return false;
                refused = why;
                hint(s, null);
                if (why == null) p.close(SettingPane.this);
                return true;
            }
        });
    }
}
