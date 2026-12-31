package com.nemesis.manager;

import android.content.Context;
import android.graphics.drawable.InsetDrawable;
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

    /** One of several like a switch: the selected one is tinted and framed, the others' words are dimmer. */
    void on(boolean v) {
        back.key(v);
        setTextColor(getResources().getColor(v ? R.color.ink : R.color.sub));
    }

    void ends(boolean left, boolean right) {
        back.ends(left, right);
    }

    /** Stands out from any picture. Its shadow takes shot_room of the button's size at each side. */
    void overPicture() {
        int room = getResources().getDimensionPixelSize(R.dimen.shot_room);
        back.standOut(getResources().getColor(R.color.shot_shadow), getResources().getColor(R.color.field_edge));
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        setBackgroundDrawable(new InsetDrawable(back, room));
    }

    /** Off: shown faint. It still takes the tap, so that does not reach the row under it. */
    void usable(boolean v) {
        setEnabled(v);
        setAlpha(v ? 1f : 0.4f);
    }
}
