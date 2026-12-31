package com.nemesis.manager;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/** One line of a list (Rows): what it shows, and what a tap on it or on one of its buttons does. */
final class Row {
    /** A row, a section's name, a paragraph, one of the Store's sections as cards, that the rest is still loading, the
     *  name of the Store's list with its order and filter, pull areas of the drawer, how full the storages are, a slider,
     *  screenshots, packages of a Store list beside each other, or that such a list goes on. */
    static final int ROW = 0, HEAD = 1, NOTE = 2, PICK = 3, LOAD = 4, BAR = 5, AREAS = 6, SPACE = 7, SLIDE = 8, SHOTS = 9,
            PAIR = 10, MORE = 11;

    static final class Act {
        final CharSequence text;
        /** The icon of a square button; null: a button with text. */
        final String glyph;
        final int look;
        /** null: shown faint. */
        final Runnable run;

        Act(CharSequence text, String glyph, int look, Runnable run) {
            this.text = text;
            this.glyph = glyph;
            this.look = look;
            this.run = run;
        }
    }

    /** What a SLIDE moves: places 0 to `places`, `at` now. */
    abstract static class Slide {
        final int places, at;
        final boolean usable;

        Slide(int places, int at, boolean usable) {
            this.places = places;
            this.at = at;
            this.usable = usable;
        }

        /** The value of a place, as text. */
        abstract String says(int at);

        abstract void set(int at);
    }

    final int type;
    /** An id, for whoever made the row. */
    final String key;
    CharSequence title, summary;
    /** A favicon path or Icons.APP and a package; "" is the generic icon, null none. */
    String icon;
    /** The summary may take several lines. */
    boolean tall;
    /** Of a package's settings: its name is shown in full, where the Manager's own rows end in an ellipsis. */
    boolean whole;
    /** Everything but the value shown faint. */
    boolean faint;
    /** Small text on the right. Colors are resources, 0 the usual one. */
    CharSequence value = "";
    int titleColor, summaryColor, valueColor;
    /** -2 no bar, -1 a sweep, else percent. */
    int pct = -2;
    /** The summary is a step under way, ending in moving dots: how many show (Dots), so the list is drawn again
     *  as they move; 0 for none. */
    int dots;
    /** On the right: a switch, or the tick of the chosen one of many; null for none. */
    Boolean box, radio;
    /** A sign on the right: more to open, or a warning. */
    boolean more, warn;
    /** SHOTS from a 10.25-inch unit, whose screen is wider. */
    boolean wide;
    /** Whose colours it has; null for a row like any other. */
    Bar.Kind banner;
    /** The two tags of a package in the Store: whether it is NEMESIS's own, null for no word of that, and that it is
     *  patched through LivePatch. */
    Boolean ours;
    boolean livepatch;
    /** A card's place in its section, from 1; 0 where places do not count. */
    int place;
    Runnable tap;
    /** A job's zip on a USB drive: which of the versions there it installs. "" for one from the Store. */
    String from = "";
    /** The version of that; null when it is not known. */
    String version;
    /** What a PICK (Strip), AREAS, SPACE, SHOTS or PAIR is made of: side by side, each with its own tap. */
    Row[] cards = {};
    Slide slide;
    /** Under a slider's bar, in summaryColor: what comes and goes. Over it, it would move the bar away from the finger. */
    CharSequence under = "";
    /** At most two with text and three with an icon. */
    final List<Act> acts = new ArrayList<Act>(3);

    Row(int type, String key, CharSequence title, CharSequence summary) {
        this.type = type;
        this.key = key;
        this.title = title;
        this.summary = summary == null ? "" : summary;
    }

    /** With how many there are. */
    static Row head(Context c, CharSequence title, int n) {
        return head(Ui.count(c, title, n));
    }

    static Row head(CharSequence title) {
        return new Row(HEAD, "", title, "");
    }

    static Row note(CharSequence text) {
        return new Row(NOTE, "", text, "");
    }

    static Row load() {
        return new Row(LOAD, "", "", "");
    }

    /** A setting or a fact: no icon, and as many lines as it needs. */
    static Row tall(CharSequence title, CharSequence summary) {
        Row r = new Row(ROW, "", title, summary);
        r.tall = true;
        return r;
    }

    /** What holds for the whole page, over its list: a Bar with a summary, which scrolls along. */
    static Row banner(Bar.Kind kind, CharSequence title, CharSequence summary) {
        Row r = tall(title, summary);
        r.banner = kind;
        r.warn = kind == Bar.Kind.WARN;
        r.titleColor = kind.ink;
        return r;
    }

    Row icon(String path) {
        icon = path;
        return this;
    }

    Row value(CharSequence text, int color) {
        value = text;
        valueColor = color;
        return this;
    }

    Row box(boolean on) {
        box = on;
        return this;
    }

    Row tap(Runnable r) {
        tap = r;
        return this;
    }

    /** Opens a page. */
    Row more(Runnable r) {
        more = true;
        tap = r;
        return this;
    }

    Row act(CharSequence text, int look, Runnable r) {
        acts.add(new Act(text, null, look, r));
        return this;
    }

    Row act(String glyph, CharSequence says, Runnable r) {
        acts.add(new Act(says, glyph, Btn.PLAIN, r));
        return this;
    }

    /** All that shows, to tell whether a list has to be drawn again. */
    String looks() {
        StringBuilder sb = new StringBuilder();
        sb.append(type).append(title).append('|').append(summary).append('|').append(icon).append('|').append(value)
                .append('|').append(tall).append(whole).append(faint).append(pct).append(dots).append(box).append(radio).append(more).append(warn).append(banner).append(ours).append(livepatch).append(place)
                .append(tap == null).append(titleColor).append(summaryColor).append(valueColor);
        if (slide != null) sb.append(slide.at).append('/').append(slide.places).append(slide.usable).append(slide.says(slide.at)).append('|').append(under);
        for (Act a : acts) sb.append('|').append(a.text).append(a.glyph).append(a.look).append(a.run == null);
        for (Row r : cards) sb.append('|').append(r.looks());
        return sb.append('\n').toString();
    }
}
