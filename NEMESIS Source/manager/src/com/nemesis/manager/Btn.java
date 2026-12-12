package com.nemesis.manager;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.TextView;

/** A button (style Btn). Its text may hold an icon (Glyph.text), which takes the text's colour. */
public class Btn extends TextView {
    /** The colour of the words: an ordinary button, what the page is for, what cannot be undone. */
    static final int PLAIN = 0, MAIN = 1, RISK = 2;
    private final Look.Bevel back;

    public Btn(Context c, AttributeSet a) {
        super(c, a);
        back = Look.button(c);
        setBackgroundDrawable(back);
    }

    Btn look(int look) {
        setTextColor(getResources().getColor(look == MAIN ? R.color.accent : look == RISK ? R.color.risk : R.color.ink));
        return this;
    }

    /** One of several like a switch: the selected one stands up, the others are pushed in and dimmer. */
    void on(boolean v) {
        back.sunk(!v);
        setTextColor(getResources().getColor(v ? R.color.accent : R.color.sub));
    }

    void ends(boolean left, boolean right) {
        back.ends(left, right);
    }

    /** Off: shown faint. It still takes the tap, so that does not reach the row under it. */
    void usable(boolean v) {
        setEnabled(v);
        setAlpha(v ? 1f : 0.4f);
    }
}
