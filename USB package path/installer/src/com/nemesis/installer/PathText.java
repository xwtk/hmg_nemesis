package com.nemesis.installer;

import android.content.Context;
import android.text.Layout;
import android.util.AttributeSet;
import android.widget.TextView;

/** Text that keeps a path whole. Android 4.4 may end a line after any "/", which leaves the slash of
 *  "/system" on the line above: a word that would be parted so starts the next line instead. */
public class PathText extends TextView {
    public PathText(Context c, AttributeSet a) {
        super(c, a);
    }

    @Override
    protected void onMeasure(int w, int h) {
        super.onMeasure(w, h);
        for (int n = 0; n < 8 && moved(); n++) super.onMeasure(w, h); // a text has few paths
    }

    /** Puts a line end before the first word that is parted after a "/". False when there is none. */
    private boolean moved() {
        Layout l = getLayout();
        CharSequence t = getText();
        for (int i = 0; l != null && i < l.getLineCount() - 1; i++) {
            int start = l.getLineStart(i), end = l.getLineEnd(i), word = end;
            if (end <= start || end >= t.length() || t.charAt(end - 1) != '/'
                    || Character.isWhitespace(t.charAt(end))) continue;
            while (word > start && !Character.isWhitespace(t.charAt(word - 1))) word--;
            if (word == start) continue; // the word has the line to itself: it parts where it can
            setText(new StringBuilder(t).replace(word - 1, word, "\n"));
            return true;
        }
        return false;
    }
}
