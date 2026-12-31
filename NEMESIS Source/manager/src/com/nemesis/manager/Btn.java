package com.nemesis.manager;

import android.content.Context;
import android.graphics.drawable.InsetDrawable;
import android.util.AttributeSet;
import android.widget.TextView;

/** A button (style Btn). Its text may hold an icon (Glyph.text), which takes the text's colour. With android:tag="key" its
 *  ordinary look is the quiet one of a button that stands on the page itself. */
public class Btn extends TextView {
    /** An ordinary button, what the page is for, what cannot be undone, a quiet one. */
    static final int PLAIN = 0, MAIN = 1, RISK = 2, KEY = 3;
    private final Look.Bevel back;

    public Btn(Context c, AttributeSet a) {
        super(c, a);
        back = new Look.Bevel(c, Look.ROUND);
        setBackgroundDrawable(back);
        setTypeface(Look.face(c, Look.MEDIUM));
        look(PLAIN);
    }

    Btn look(int look) {
        if (look == PLAIN && "key".equals(getTag())) look = KEY;
        if (look == MAIN) back.dress(R.color.main_top, R.color.main_bottom, R.color.main_edge_top, R.color.main_edge_bottom);
        else if (look == RISK) back.dress(R.color.risk_top, R.color.risk_bottom, R.color.risk_edge_top, R.color.risk_edge_bottom);
        else if (look == KEY) back.dress(R.color.key_top, R.color.key_bottom, R.color.key_edge_top, R.color.key_edge_bottom);
        else back.dress(R.color.btn_top, R.color.btn_bottom, R.color.btn_edge_top, R.color.btn_edge_bottom);
        setTextColor(getResources().getColor(look == MAIN ? R.color.main_ink : look == RISK ? R.color.risk : R.color.btn_ink));
        return this;
    }

    /** Stands out from any picture. Its shadow takes shot_room of the button's size at each side. */
    void overPicture() {
        int room = getResources().getDimensionPixelSize(R.dimen.shot_room);
        setTag(null);
        look(PLAIN);
        back.standOut(getResources().getColor(R.color.shot_shadow));
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        setBackgroundDrawable(new InsetDrawable(back, room));
    }

    /** Off: shown faint. It still takes the tap, so that does not reach the row under it. */
    void usable(boolean v) {
        setEnabled(v);
        setAlpha(v ? 1f : 0.4f);
    }
}
