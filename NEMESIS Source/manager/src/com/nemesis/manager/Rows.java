package com.nemesis.manager;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The one list adapter of the Manager: a list of Row. */
final class Rows extends BaseAdapter implements AdapterView.OnItemClickListener {
    /** A row whose summary wraps is laid out apart, so the two are not recycled into each other. */
    private static final int TALL = 6;
    private static final int[] CARDS = {R.id.pick_a, R.id.pick_b};

    private final Context c;
    private final LayoutInflater inf;
    private final int ink, dim;
    private List<Row> rows = new ArrayList<Row>();
    private String looks = "";
    /** How far each row's bar has got. */
    private final Map<String, SweepBar.Glide> glides = new HashMap<String, SweepBar.Glide>();
    /** Where the list goes back to, or null; see keep. */
    private ListView place;
    private int at, top;
    /** A finger is on the list (RowList). late: what is to be shown after it, stale: the same rows again. */
    private boolean held, stale;
    private List<Row> late;

    Rows(Context c) {
        this.c = c;
        inf = LayoutInflater.from(c);
        ink = color(R.color.ink);
        dim = color(R.color.dim);
    }

    /** Draws the list again, where it is scrolled, only when something in it looks different. */
    void show(List<Row> next) {
        if (held) {
            late = next;
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (Row r : next) sb.append(r.looks());
        rows = next;
        if (sb.toString().equals(looks)) return;
        looks = sb.toString();
        notifyDataSetChanged();
        back();
    }

    /** The same rows, for pictures that have come in. */
    void redraw() {
        if (held) stale = true;
        else notifyDataSetChanged();
    }

    void hold(boolean on) {
        held = on;
        if (on) return;
        List<Row> next = late;
        late = null;
        if (next != null) show(next);
        if (stale) notifyDataSetChanged();
        stale = false;
    }

    /** What a tap does shows at once. */
    private void run(Runnable r) {
        hold(false);
        r.run();
    }

    private void back() {
        if (place != null && rows.size() > at) place.setSelectionFromTop(at, top);
    }

    /** The page was made again, for day or night: its rows come in little by little, and the list stays at
     *  this one until the user touches something (l is null then). */
    void keep(ListView l, int at, int top) {
        place = l;
        this.at = at;
        this.top = top;
        back();
    }

    /** The row of key, or -1. */
    int find(String key) {
        for (int i = 0; i < rows.size(); i++) if (rows.get(i).key.equals(key)) return i;
        return -1;
    }

    public int getCount() {
        return rows.size();
    }

    public Object getItem(int pos) {
        return rows.get(pos);
    }

    public long getItemId(int pos) {
        return pos;
    }

    @Override
    public int getViewTypeCount() {
        return 7;
    }

    @Override
    public int getItemViewType(int pos) {
        Row r = rows.get(pos);
        return r.type == Row.ROW && r.tall ? TALL : r.type;
    }

    @Override
    public boolean areAllItemsEnabled() {
        return false;
    }

    @Override
    public boolean isEnabled(int pos) {
        return pos >= 0 && pos < rows.size() && rows.get(pos).tap != null;
    }

    public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
        if (isEnabled(pos)) run(rows.get(pos).tap);
    }

    private int color(int res) {
        return c.getResources().getColor(res);
    }

    public View getView(int pos, View convert, ViewGroup parent) {
        Row r = rows.get(pos);
        int kind = getItemViewType(pos);
        View v = convert != null ? convert : make(kind, parent);
        // A button finds its row when it is pressed: rows may have been replaced by equal looking ones.
        v.setTag(pos);
        if (kind == Row.LOAD) return v;
        if (kind == Row.PICK) {
            for (int i = 0; i < CARDS.length; i++) card(v.findViewById(CARDS[i]), pos, i < r.cards.length ? r.cards[i] : null);
            return v;
        }
        TextView title = text(v, R.id.row_title);
        title.setText(r.title);
        if (kind == Row.NOTE) return v;
        if (kind == Row.SLIDE) {
            slide(v, r);
            return v;
        }
        if (kind == Row.HEAD) {
            // Beside a button the name stands level with it, else low, over its rows.
            boolean has = !r.acts.isEmpty();
            v.getLayoutParams().height = has ? Ui.dp(c, 66) : ViewGroup.LayoutParams.WRAP_CONTENT;
            v.setMinimumHeight(Ui.dp(c, 52));
            title.setSingleLine(has);
            title.setGravity(Gravity.LEFT | (has ? Gravity.CENTER_VERTICAL : Gravity.BOTTOM));
            title.setPadding(title.getPaddingLeft(), has ? 0 : Ui.dp(c, 14), has ? 0 : title.getPaddingLeft(), has ? 0 : Ui.dp(c, 11));
            bind((Btn) v.findViewById(R.id.row_act), v, r, null, 0);
            return v;
        }
        ImageView icon = (ImageView) v.findViewById(R.id.row_icon);
        icon.setVisibility(r.icon == null ? View.GONE : View.VISIBLE);
        if (r.icon != null) Icons.set(icon, r.icon);
        TextView sum = text(v, R.id.row_summary);
        say(sum, r.summary);
        TextView value = text(v, R.id.row_value);
        say(value, r.pct == -2 ? r.value : "");
        say(text(v, R.id.row_count), r.pct == -2 ? "" : r.value);
        bind((Btn) v.findViewById(R.id.row_act), v, r, null, 0);
        bind((Btn) v.findViewById(R.id.row_act2), v, r, null, 1);
        sum.setTextColor(color(r.summaryColor == 0 ? R.color.sub : r.summaryColor));
        ((Look.Glow) v.getBackground()).banner(r.banner);
        title.setTextColor(r.titleColor == 0 ? ink : color(r.titleColor));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, r.icon == null ? 23 : 21);
        value.setTextColor(color(r.valueColor == 0 ? R.color.sub : r.valueColor));
        float alpha = r.faint ? 0.55f : 1f;
        title.setAlpha(alpha);
        sum.setAlpha(alpha);
        icon.setAlpha(alpha);
        SweepBar bar = (SweepBar) v.findViewById(R.id.row_bar);
        bar.setVisibility(r.pct == -2 ? View.GONE : View.VISIBLE);
        if (r.pct != -2) { // many rows of a page have no key, and at most one of those a bar
            SweepBar.Glide glide = glides.get(r.key);
            if (glide == null) glides.put(r.key, glide = new SweepBar.Glide());
            bar.setPct(r.pct, glide);
        }
        v.findViewById(R.id.row_icons).setVisibility(nth(r, true, 0) == null ? View.GONE : View.VISIBLE);
        bind((Btn) v.findViewById(R.id.row_icon1), v, r, "", 0);
        bind((Btn) v.findViewById(R.id.row_icon2), v, r, "", 1);
        mark(v, R.id.row_box, r.box);
        v.findViewById(R.id.row_box).setAlpha(alpha);
        mark(v, R.id.row_radio, r.radio);
        AreaPic pic = (AreaPic) v.findViewById(R.id.row_area);
        pic.setVisibility(r.area == null ? View.GONE : View.VISIBLE);
        if (r.area != null) pic.show(r.area, r.radio != null && r.radio);
        ImageView sign = (ImageView) v.findViewById(R.id.row_sign);
        sign.setVisibility(r.more || r.warn ? View.VISIBLE : View.GONE);
        if (r.more || r.warn) {
            sign.setImageDrawable(r.warn ? new Glyph(c, Glyph.WARN, 30, color(R.color.warn), 2)
                    : new Glyph(c, Glyph.MORE, 26, dim, 2));
        }
        return v;
    }

    private View make(int kind, ViewGroup parent) {
        int layout = kind == Row.HEAD ? R.layout.row_head : kind == Row.NOTE ? R.layout.row_note
                : kind == Row.PICK ? R.layout.row_pick : kind == Row.LOAD ? R.layout.row_load
                : kind == Row.SLIDE ? R.layout.row_slide : R.layout.row;
        View v = inf.inflate(layout, parent, false);
        if (kind == Row.LOAD) return v;
        if (kind == Row.PICK) {
            for (int id : CARDS) {
                final View card = v.findViewById(id);
                card.setBackgroundDrawable(Look.card(c));
                card.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        Row r = of(card);
                        if (r != null && r.tap != null) Rows.this.run(r.tap);
                    }
                });
            }
            return v;
        }
        v.setBackgroundDrawable(new Look.Glow(c, R.color.line));
        if (kind == Row.HEAD || kind == Row.NOTE || kind == Row.SLIDE) return v;
        TextView sum = text(v, R.id.row_summary);
        if (kind == TALL) {
            int pad = Ui.dp(c, 5);
            v.setPadding(v.getPaddingLeft(), pad, v.getPaddingRight(), pad);
            sum.setLineSpacing(0, 1.12f);
            text(v, R.id.row_title).setSingleLine(false);
        } else {
            sum.setSingleLine(true);
            sum.setEllipsize(android.text.TextUtils.TruncateAt.END);
        }
        return v;
    }

    private void slide(final View v, final Row r) {
        TextView sum = text(v, R.id.row_summary);
        say(sum, r.summary);
        sum.setTextColor(color(r.summaryColor == 0 ? R.color.sub : r.summaryColor));
        final TextView value = text(v, R.id.row_value);
        value.setText(r.slide.says(r.slide.at));
        // As wide as it gets, or a long name beside it would wrap anew while it is moved.
        float most = 0;
        for (int at : new int[] {0, 1, r.slide.places}) most = Math.max(most, value.getPaint().measureText(r.slide.says(at)));
        value.setMinWidth((int) Math.ceil(most));
        ((Slider) v.findViewById(R.id.slide)).show(r.slide.places, r.slide.at, !r.slide.usable ? null : new Slider.Moved() {
            public void to(int place, boolean done) {
                Row now = of(v);
                value.setText(now.slide.says(place));
                if (done) now.slide.set(place);
            }
        });
        step(v, R.id.slide_less, Glyph.LESS, R.string.less, r, -1);
        step(v, R.id.slide_more, Glyph.PLUS, R.string.more, r, 1);
        float alpha = r.faint ? 0.55f : 1f;
        for (int id : new int[] {R.id.row_title, R.id.row_summary, R.id.row_value, R.id.slide}) v.findViewById(id).setAlpha(alpha);
    }

    /** One place down or up. */
    private void step(final View row, int id, String glyph, int says, Row r, final int by) {
        Btn b = (Btn) row.findViewById(id);
        b.setText(Glyph.text(c, glyph, 24, ""));
        b.setContentDescription(c.getString(says));
        b.usable(r.slide.usable && r.slide.at + by >= 0 && r.slide.at + by <= r.slide.places);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                final Row now = of(row);
                final int to = now.slide.at + by;
                if (now.slide.usable && to >= 0 && to <= now.slide.places) Rows.this.run(new Runnable() {
                    public void run() {
                        now.slide.set(to);
                    }
                });
            }
        });
    }

    private void card(View v, int pos, Row r) {
        v.setTag(pos);
        v.setVisibility(r == null ? View.GONE : View.VISIBLE);
        if (r == null) return;
        Icons.set((ImageView) v.findViewById(R.id.row_icon), r.icon);
        text(v, R.id.row_title).setText(r.title);
        TextView sum = text(v, R.id.row_summary);
        say(sum, r.summary);
        sum.setSingleLine(!r.tall);
        sum.setTextColor(color(r.summaryColor == 0 ? R.color.sub : r.summaryColor));
        text(v, R.id.row_value).setText(r.value);
        bind((Btn) v.findViewById(R.id.row_act), v, r, null, 0);
    }

    /** What a row's view, or one card's, shows now. */
    private Row of(View v) {
        int pos = (Integer) v.getTag();
        Row r = pos < rows.size() ? rows.get(pos) : null;
        for (int i = 0; i < CARDS.length; i++)
            if (v.getId() == CARDS[i]) return r != null && i < r.cards.length ? r.cards[i] : null;
        return r;
    }

    private static TextView text(View v, int id) {
        return (TextView) v.findViewById(id);
    }

    private static void say(TextView t, CharSequence s) {
        t.setText(s);
        t.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
    }

    private static void mark(View v, int id, Boolean on) {
        Mark m = (Mark) v.findViewById(id);
        m.setVisibility(on == null ? View.GONE : View.VISIBLE);
        if (on != null) m.on(on);
    }

    /** The nth button of one sort (see nth) onto b. */
    private void bind(Btn b, View row, Row r, String icons, int n) {
        Row.Act a = nth(r, icons != null, n);
        b.setVisibility(a == null ? View.GONE : View.VISIBLE);
        if (a == null) return;
        b.setText(a.glyph == null ? a.text : Glyph.text(c, a.glyph, 24, ""));
        b.setContentDescription(a.text);
        b.look(a.look);
        b.usable(a.run != null);
        press(b, row, icons, n == 0);
    }

    /** The nth with an icon, or the nth with text. */
    private static Row.Act nth(Row r, boolean icon, int n) {
        for (Row.Act a : r.acts) if ((a.glyph != null) == icon && n-- == 0) return a;
        return null;
    }

    private void press(View b, final View row, final String icons, final boolean first) {
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Row r = of(row);
                Row.Act a = r == null ? null : nth(r, icons != null, first ? 0 : 1);
                if (a != null && a.run != null) Rows.this.run(a.run);
            }
        });
    }
}
