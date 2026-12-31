package com.nemesis.manager;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

/**
 * A line over a page, for what holds for all of it or has no button or row of its own to show on (Page.bars). Its kind
 * says how it looks. A tap on it, a button and an X are each there only when they do something.
 */
final class Bar {
    /** How a bar, or a banner in a list (Row.banner), looks. The colours are in values/colors.xml. */
    enum Kind {
        /** Something to know. */
        INFO(R.color.info, R.color.info_ground, R.color.info_edge, Glyph.INFO),
        /** Something is wrong. */
        WARN(R.color.warn, R.color.warn_ground, R.color.warn_edge, Glyph.WARN);

        /** Colour resources: of its sign and the word that stands out, behind it all, and around it. */
        final int ink, ground, edge;
        /** Before the text. */
        final String sign;

        Kind(int ink, int ground, int edge, String sign) {
            this.ink = ink;
            this.ground = ground;
            this.edge = edge;
            this.sign = sign;
        }
    }

    private final Kind kind;
    private final CharSequence text;
    private String word;
    private CharSequence button;
    private Runnable tap, press, close;

    Bar(Kind kind, CharSequence text) {
        this.kind = kind;
        this.text = text;
    }

    /** The part of the text that stands out. */
    Bar word(String part) {
        word = part;
        return this;
    }

    Bar tap(Runnable r) {
        tap = r;
        return this;
    }

    /** Before the X. */
    Bar button(CharSequence says, Runnable r) {
        button = says;
        press = r;
        return this;
    }

    /** The X. */
    Bar close(Runnable r) {
        close = r;
        return this;
    }

    /** All that shows, to tell whether it has to be drawn again. */
    String looks() {
        return kind + "|" + text + '|' + word + '|' + button + '|' + (tap == null) + (close == null) + '\n';
    }

    View view(ViewGroup box) {
        Context c = box.getContext();
        View v = LayoutInflater.from(c).inflate(R.layout.bar, box, false);
        v.setBackgroundDrawable(new Look.Bevel(c, 18).dress(kind.ground, kind.ground, kind.edge, kind.edge));
        ((ImageView) v.findViewById(R.id.bar_icon)).setImageDrawable(
                new Glyph(c, kind.sign, 24, c.getResources().getColor(kind.ink), 1.8f));
        ((TextView) v.findViewById(R.id.bar_text)).setText(word == null ? text : Ui.tint(c, text.toString(), word, kind.ink));
        ImageView sign = (ImageView) v.findViewById(R.id.bar_sign), x = (ImageView) v.findViewById(R.id.bar_close);
        Btn act = (Btn) v.findViewById(R.id.bar_act);
        sign.setImageDrawable(new Glyph(c, Glyph.MORE, 24, c.getResources().getColor(R.color.sub), 2));
        act.setText(button);
        Ui.closeButton(x, 40);
        does(v, sign, tap);
        does(act, act, press);
        does(x, x, close);
        return v;
    }

    /** A tap on v does r, and shown says so; without r it is not there. */
    private static void does(View v, View shown, final Runnable r) {
        shown.setVisibility(r == null ? View.GONE : View.VISIBLE);
        if (r == null) return;
        v.setOnClickListener(new View.OnClickListener() {
            public void onClick(View w) {
                r.run();
            }
        });
    }
}
