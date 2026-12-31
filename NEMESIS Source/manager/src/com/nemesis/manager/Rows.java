package com.nemesis.manager;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The one list adapter of the Manager: a list of Row. */
final class Rows extends BaseAdapter implements AdapterView.OnItemClickListener {
    /** By Row's types. Last a row whose summary wraps: apart, so the two are not recycled into each other. */
    private static final int[] LAYOUTS = {R.layout.row, R.layout.row_head, R.layout.row_note, R.layout.row_pick,
            R.layout.row_load, R.layout.row_sort, R.layout.row_areas, R.layout.row_space, R.layout.row_slide, R.layout.row_shots,
            R.layout.row_pair, R.layout.row_more, R.layout.row};
    private static final int TALL = LAYOUTS.length - 1;

    private final Context c;
    private final LayoutInflater inf;
    private final int ink, side, under;
    private List<Row> rows = new ArrayList<Row>();
    private String looks = "";
    /** How far each row's bar has got, also of one scrolled out of sight. */
    private Map<String, SweepBar.Glide> glides = new HashMap<String, SweepBar.Glide>();
    /** The page was away: its bars start from where things stand now. */
    private boolean anew;
    /** Where each PICK's cards stand, by its key. */
    private final Map<String, Strip.Place> picks = new HashMap<String, Strip.Place>();
    /** Where the list goes back to, or null; see keep. */
    private ListView place;
    private int at, top;
    /** A finger is on the list (RowList). late: what is to be shown after it, stale: the same rows again. */
    private boolean held, stale;
    private List<Row> late;
    /** The list these are in (RowList.fill). */
    RowList list;
    /** Rows that come or go push the others to their new places. */
    boolean folds;
    private Move fold;

    Rows(Context c) {
        this.c = c;
        inf = LayoutInflater.from(c);
        ink = color(R.color.ink);
        side = c.getResources().getDimensionPixelSize(R.dimen.page_pad);
        under = Ui.dp(c, 12);
    }

    /** Draws the list again, where it is scrolled, only when something in it looks different. */
    void show(List<Row> next) {
        if (held) {
            late = next;
            return;
        }
        StringBuilder sb = new StringBuilder();
        Map<String, SweepBar.Glide> had = glides;
        glides = new HashMap<String, SweepBar.Glide>();
        for (Row r : next) {
            sb.append(r.looks());
            glide(r, had);
            if (r.type == Row.PAIR) for (Row cell : r.cards) glide(cell, had);
        }
        anew = false;
        boolean same = sb.toString().equals(looks);
        final Map<String, Integer> was = new HashMap<String, Integer>();
        if (!same && fold != null) fold.end();
        // Not while the whole page moves, nor for rows the list has yet to show
        if (!same && folds && !((Page) c).moving() && !list.isLayoutRequested())
            for (Map.Entry<String, View> e : seen().entrySet()) was.put(e.getKey(), e.getValue().getTop());
        rows = next;
        if (same) return;
        looks = sb.toString();
        notifyDataSetChanged();
        back();
        if (!was.isEmpty()) list.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            public boolean onPreDraw() {
                list.getViewTreeObserver().removeOnPreDrawListener(this);
                fold(was);
                return true;
            }
        });
    }

    /** The rows on screen by what they are, whatever number a name has beside it. */
    private Map<String, View> seen() {
        Map<String, View> out = new HashMap<String, View>();
        for (int i = 0; i < list.getChildCount() && list.getFirstVisiblePosition() + i < rows.size(); i++) {
            Row r = rows.get(list.getFirstVisiblePosition() + i);
            String id = r.type + "/" + (r.key.length() > 0 ? r.key : r.cards != null && r.cards.length > 0 ? r.cards[0].key
                    : r.title.toString().replaceAll("[0-9]", ""));
            // A package may have a row for its job, too
            while (out.containsKey(id)) id += "+";
            out.put(id, list.getChildAt(i));
        }
        return out;
    }

    /** was: how high each row was before. It comes from there; what is new fades in. */
    private void fold(Map<String, Integer> was) {
        final Map<View, Integer> from = new HashMap<View, Integer>();
        final List<View> fresh = new ArrayList<View>();
        boolean known = false;
        for (Map.Entry<String, View> e : seen().entrySet()) {
            View v = e.getValue();
            Integer top = was.get(e.getKey());
            known |= top != null;
            if (top == null) fresh.add(v);
            else if (top != v.getTop()) from.put(v, top - v.getTop());
        }
        if (!known || from.isEmpty() && fresh.isEmpty()) return;
        fold = new Move(list, Page.FOLD_MS) {
            @Override
            void at(float past) {
                float t = Curve.PUSH.at(past, 0, Page.FOLD_MS);
                for (Map.Entry<View, Integer> e : from.entrySet()) e.getKey().setTranslationY(e.getValue() * (1 - t));
                for (View v : fresh) v.setAlpha(Curve.TONE.at(past, 0, Page.FOLD_MS));
            }
        };
        fold.start();
    }

    private void glide(Row r, Map<String, SweepBar.Glide> had) {
        if (r.pct == -2) return; // many rows of a page have no key, and at most one of those a bar
        // A package can be on the page more than once, always as far.
        SweepBar.Glide g = glides.get(r.key);
        if (g == null && !anew) g = had.get(r.key);
        if (g == null) g = new SweepBar.Glide();
        g.set(r.pct);
        glides.put(r.key, g);
    }

    /** The page came to the front: what went on meanwhile is not played back. */
    void anew() {
        anew = true;
    }

    /** The same rows, for pictures that have come in. */
    void redraw() {
        if (held) stale = true;
        else notifyDataSetChanged();
    }

    /** What is shown now waits until the finger is off the list. */
    boolean held() {
        return held;
    }

    void hold(boolean on) {
        held = on;
        if (on && fold != null) fold.end();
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
        // Before its first layout the list leaves its own padding out.
        if (place != null && place.getCount() > at)
            place.setSelectionFromTop(at, top + place.getPaddingTop() - place.getListPaddingTop());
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
        return LAYOUTS.length;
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

    /** at counts what a page has put over its rows, id does not. */
    public void onItemClick(AdapterView<?> p, View v, int at, long id) {
        if (isEnabled((int) id)) run(rows.get((int) id).tap);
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
            head(v.findViewById(R.id.pick_head), pos);
            text(v, R.id.row_title).setText(r.title);
            cards((Strip) v.findViewById(R.id.pick_cards), v, r);
            return v;
        }
        if (kind == Row.PAIR) {
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++)
                cell(((ViewGroup) v).getChildAt(i), i < r.cards.length ? r.cards[i] : null);
            return v;
        }
        if (kind == Row.MORE) {
            text(v, R.id.row_value).setText(r.value);
            bind((Btn) v.findViewById(R.id.row_act), v, r, null, 0);
            return v;
        }
        if (kind == Row.AREAS) {
            for (int i = 0; i < r.cards.length; i++) {
                AreaPic pic = (AreaPic) ((ViewGroup) v).getChildAt(i);
                pic.show(r.cards[i].key, r.cards[i].radio);
                pic.setContentDescription(r.cards[i].title);
            }
            return v;
        }
        if (kind == Row.SPACE) {
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++)
                space(((ViewGroup) v).getChildAt(i), i < r.cards.length ? r.cards[i] : null);
            return v;
        }
        if (kind == Row.BAR) {
            head(v, pos);
            text(v, R.id.row_title).setText(r.title);
            bind((Btn) v.findViewById(R.id.btn_sort), v, r, null, 0);
            bind((Btn) v.findViewById(R.id.btn_compat), v, r, null, 1);
            return v;
        }
        TextView title = text(v, R.id.row_title);
        title.setText(r.title);
        if (kind == Row.NOTE) return v;
        if (kind == Row.SLIDE) {
            piece(v, pos);
            slide(v, r);
            return v;
        }
        if (kind == Row.SHOTS) {
            shots((ViewGroup) v.findViewById(R.id.shots), v, r);
            return v;
        }
        if (kind == Row.HEAD) {
            head(v, pos);
            whole(title, r.whole);
            bind((Btn) v.findViewById(R.id.row_act), v, r, null, 0);
            return v;
        }
        piece(v, pos);
        if (kind == TALL) whole(title, r.whole);
        fill(v, r);
        bind((Btn) v.findViewById(R.id.row_act), v, r, null, 0);
        bind((Btn) v.findViewById(R.id.row_act2), v, r, null, 1);
        v.findViewById(R.id.row_icons).setVisibility(nth(r, true, 0) == null ? View.GONE : View.VISIBLE);
        bind((Btn) v.findViewById(R.id.row_icon1), v, r, "", 0);
        bind((Btn) v.findViewById(R.id.row_icon2), v, r, "", 1);
        bind((Btn) v.findViewById(R.id.row_icon3), v, r, "", 2);
        mark(v, R.id.row_box, r.box, r);
        v.findViewById(R.id.row_box).setAlpha(r.faint ? 0.55f : 1f);
        mark(v, R.id.row_radio, r.radio, r);
        ImageView sign = (ImageView) v.findViewById(R.id.row_sign);
        sign.setVisibility(r.more || r.warn ? View.VISIBLE : View.GONE);
        if (r.more || r.warn) {
            sign.setImageDrawable(r.warn ? new Glyph(c, Glyph.WARN, 30, color(R.color.warn), 2)
                    : new Glyph(c, Glyph.MORE, 24, color(R.color.sub), 1.8f));
        }
        return v;
    }

    /** What a row and a package in one of the Store's lists have in common. */
    private void fill(View v, Row r) {
        ImageView icon = (ImageView) v.findViewById(R.id.row_icon);
        icon.setVisibility(r.icon == null ? View.GONE : View.VISIBLE);
        if (r.icon != null) Icons.set(icon, r.icon);
        TextView title = text(v, R.id.row_title), sum = text(v, R.id.row_summary), value = text(v, R.id.row_value);
        title.setText(r.title);
        Ui.say(sum, r.summary);
        Ui.say(value, r.pct == -2 ? r.value : "");
        Ui.say(text(v, R.id.row_count), r.pct == -2 ? "" : r.value);
        title.setTextColor(r.titleColor == 0 ? ink : color(r.titleColor));
        sum.setTextColor(color(r.summaryColor == 0 ? R.color.sub : r.summaryColor));
        value.setTextColor(color(r.valueColor == 0 ? R.color.sub : r.valueColor));
        float alpha = r.faint ? 0.55f : 1f;
        title.setAlpha(alpha);
        sum.setAlpha(alpha);
        icon.setAlpha(alpha);
        SweepBar bar = (SweepBar) v.findViewById(R.id.row_bar);
        bar.setVisibility(r.pct == -2 ? View.GONE : View.VISIBLE);
        if (r.pct != -2) bar.show(glides.get(r.key));
    }

    /** r: null for the room beside the last one of an odd number. */
    private void cell(View v, Row r) {
        v.setVisibility(r != null ? View.VISIBLE : Ui.narrow(c) ? View.GONE : View.INVISIBLE);
        if (r == null) return;
        fill(v, r);
        Look.tags(v, r.ours, r.livepatch);
    }

    private View make(int kind, ViewGroup parent) {
        View v = inf.inflate(LAYOUTS[kind], parent, false);
        if (kind == Row.LOAD || kind == Row.MORE) return v;
        if (kind == Row.PAIR) {
            ViewGroup g = (ViewGroup) v;
            // The light under a finger reaches a little past what it lies behind
            int room = side - g.getChildAt(0).getPaddingLeft();
            g.setPadding(room, 0, room, 0);
            for (int i = 0; i < g.getChildCount(); i++) {
                g.getChildAt(i).setBackgroundDrawable(Look.touch(c, 12));
                nthCard(g.getChildAt(i), v, i);
            }
            return v;
        }
        if (kind == Row.AREAS) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) nthCard(g.getChildAt(i), v, i);
            return v;
        }
        if (kind == Row.SPACE) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                g.getChildAt(i).setBackgroundDrawable(Look.card(c));
                nthCard(g.getChildAt(i), v, i);
            }
            return v;
        }
        if (kind == Row.PICK) {
            Btn less = (Btn) v.findViewById(R.id.pick_less), more = (Btn) v.findViewById(R.id.pick_more);
            less.setText(Glyph.text(c, Glyph.RETURN, 22, ""));
            more.setText(Glyph.text(c, Glyph.ONWARD, 22, ""));
            ((Strip) v.findViewById(R.id.pick_cards)).arrows(less, more);
            return v;
        }
        if (kind == Row.ROW || kind == TALL || kind == Row.SLIDE) v.setBackgroundDrawable(Look.card(c));
        if (kind != Row.ROW && kind != TALL) return v;
        TextView sum = text(v, R.id.row_summary);
        if (kind == TALL) {
            sum.setLineSpacing(0, 1.12f);
        } else {
            sum.setSingleLine(true);
            sum.setEllipsize(android.text.TextUtils.TruncateAt.END);
        }
        return v;
    }

    /** A section's name keeps clear of the rows over it. */
    private void head(View v, int pos) {
        int over = pos == 0 ? 0 : Ui.dp(c, 16), foot = Ui.dp(c, 10);
        v.setPadding(side, over, side, foot);
        v.setMinimumHeight(over + Ui.dp(c, 46) + foot);
    }

    /** Rows that follow each other are one card, of which v is a piece. A banner is a card of its own. */
    private void piece(View v, int pos) {
        Bar.Kind own = rows.get(pos).banner;
        Look.Bevel b = (Look.Bevel) v.getBackground();
        if (own == null) b.dress(R.color.card_top, R.color.card_bottom, R.color.card_edge_top, R.color.card_edge_bottom);
        else b.dress(own.ground, own.ground, own.edge, own.edge);
        b.room(side, own == null ? 0 : under).part(own != null || !joins(pos - 1), own != null || !joins(pos + 1));
        if (rows.get(pos).type == Row.SLIDE) return;
        int pad = rows.get(pos).tall ? Ui.dp(c, 5) : 0, foot = own == null ? 0 : under;
        v.setPadding(v.getPaddingLeft(), pad, v.getPaddingRight(), pad + foot);
        v.setMinimumHeight(Ui.dp(c, 76) + foot);
    }

    private boolean joins(int pos) {
        if (pos < 0 || pos >= rows.size()) return false;
        Row r = rows.get(pos);
        return (r.type == Row.ROW || r.type == Row.SLIDE) && r.banner == null;
    }

    private static void whole(TextView title, boolean all) {
        if (all == (title.getMaxLines() == 1)) title.setSingleLine(!all);
    }

    private void slide(final View v, final Row r) {
        Ui.say(text(v, R.id.row_summary), r.summary);
        TextView under = text(v, R.id.row_under);
        Ui.say(under, r.under);
        under.setTextColor(color(r.summaryColor == 0 ? R.color.sub : r.summaryColor));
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
        for (int id : new int[] {R.id.row_title, R.id.row_summary, R.id.row_value, R.id.slide, R.id.row_under}) v.findViewById(id).setAlpha(alpha);
    }

    private void shots(ViewGroup in, View row, Row r) {
        while (in.getChildCount() > r.cards.length) in.removeViewAt(in.getChildCount() - 1);
        int high = c.getResources().getDimensionPixelSize(R.dimen.shot_h), wide = r.wide ? high * 8 / 3 : high * 16 / 9;
        for (int i = 0; i < r.cards.length; i++) {
            if (i == in.getChildCount()) {
                ShotView v = new ShotView(c, false);
                v.setBackgroundColor(color(R.color.track));
                nthCard(v, row, i);
                in.addView(v);
            }
            ShotView v = (ShotView) in.getChildAt(i);
            LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(wide, high);
            at.leftMargin = i == 0 ? 0 : Ui.dp(c, 12);
            v.setLayoutParams(at);
            v.setContentDescription(r.cards[i].title);
            v.show(r.cards[i].key, null);
        }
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

    private void nthCard(View card, final View row, final int n) {
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Row r = of(row);
                if (r != null && n < r.cards.length && r.cards[n].tap != null) Rows.this.run(r.cards[n].tap);
            }
        });
    }

    private void cards(Strip v, View row, Row r) {
        StringBuilder ids = new StringBuilder();
        LinearLayout in = v.cards;
        while (in.getChildCount() > r.cards.length) in.removeViewAt(in.getChildCount() - 1);
        for (int i = 0; i < r.cards.length; i++) {
            if (i == in.getChildCount()) {
                View card = inf.inflate(R.layout.pick, in, false);
                if (i > 0) ((LinearLayout.LayoutParams) card.getLayoutParams()).leftMargin = under;
                // As a row, so that it lights up under a finger like one
                card.setBackgroundDrawable(Look.card(c, 24).room(0, 0));
                nthCard(card, row, i);
                in.addView(card);
            }
            card(in.getChildAt(i), r.cards[i]);
            ids.append(r.cards[i].key).append(' ');
        }
        Strip.Place at = picks.get(r.key);
        if (at == null) picks.put(r.key, at = new Strip.Place());
        v.show(at, ids.toString());
    }

    private void card(View v, Row r) {
        // Each time: its picture may have come in.
        Icons.set((ImageView) v.findViewById(R.id.row_icon), r.icon);
        // All cards are here whenever the list is drawn, and one that is written again is laid out again.
        String looks = r.looks();
        if (looks.equals(v.getTag())) return;
        v.setTag(looks);
        TextView title = text(v, R.id.row_title), sum = text(v, R.id.row_summary), value = text(v, R.id.row_value);
        title.setText(r.title);
        // Beside the 18dp at both sides, is the name on two lines? Then there is room for one of the summary.
        int wide = v.getLayoutParams().width - Ui.dp(c, 36);
        sum.setMaxLines(title.getPaint().measureText(r.title.toString()) > wide ? 1 : 2);
        Ui.say(sum, r.summary);
        Ui.say(text(v, R.id.pick_place), r.place == 0 ? "" : String.valueOf(r.place));
        value.setText(r.value);
        value.setTextColor(color(r.valueColor == 0 ? R.color.sub : r.valueColor));
        Look.tags(v, r.ours, r.livepatch);
    }

    /** A storage's card; null for none. */
    private static void space(View v, Row r) {
        v.setVisibility(r == null ? View.GONE : View.VISIBLE);
        if (r == null) return;
        text(v, R.id.row_title).setText(r.title);
        text(v, R.id.row_value).setText(r.value);
        text(v, R.id.row_summary).setText(r.summary);
        ((SweepBar) v.findViewById(R.id.row_bar)).setPct(r.pct);
        ((Look.Bevel) v.getBackground()).chosen(r.radio);
    }

    /** What a row's view shows now. */
    private Row of(View v) {
        int pos = (Integer) v.getTag();
        return pos < rows.size() ? rows.get(pos) : null;
    }

    private static TextView text(View v, int id) {
        return (TextView) v.findViewById(id);
    }

    private static void mark(View v, int id, Boolean on, Row r) {
        Mark m = (Mark) v.findViewById(id);
        m.setVisibility(on == null ? View.GONE : View.VISIBLE);
        if (on != null) m.show(on, r.key + "/" + r.title);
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
        b.setMaxWidth(r.whole ? Ui.dp(c, 200) : Integer.MAX_VALUE);
        press(b, row, icons, n);
    }

    /** The nth with an icon, or the nth with text. */
    private static Row.Act nth(Row r, boolean icon, int n) {
        for (Row.Act a : r.acts) if ((a.glyph != null) == icon && n-- == 0) return a;
        return null;
    }

    private void press(View b, final View row, final String icons, final int n) {
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Row r = of(row);
                Row.Act a = r == null ? null : nth(r, icons != null, n);
                if (a != null && a.run != null) Rows.this.run(a.run);
            }
        });
    }
}
