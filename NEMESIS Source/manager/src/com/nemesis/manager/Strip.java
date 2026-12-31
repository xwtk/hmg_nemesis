package com.nemesis.manager;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

/** The cards of one of the Store's sections (Rows fills them), side by side: a finger moves them, or the two arrows
 *  beside the section's name. They fade out at an end where there are more. */
public class Strip extends HorizontalScrollView {
    /** How far it is moved. The list may make this view again once it has been scrolled away: Rows keeps this. */
    static final class Place {
        private String ids = "";
        private int x;
    }

    final LinearLayout cards;
    private final int near, far;
    private View less, more;
    private Place now = new Place();
    /** It is to go to that place once its cards are laid out. */
    private boolean put;

    public Strip(Context c, AttributeSet a) {
        super(c, a);
        near = Ui.dp(c, 40);
        far = Ui.dp(c, Ui.narrow(c) ? 80 : 130);
        cards = new LinearLayout(c);
        int side = getResources().getDimensionPixelSize(R.dimen.page_pad);
        cards.setPadding(side, 0, side, 0);
        addView(cards, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        setHorizontalScrollBarEnabled(false);
        setOverScrollMode(OVER_SCROLL_NEVER);
        setFocusable(false);
        setHorizontalFadingEdgeEnabled(true);
        setFadingEdgeLength(far);
    }

    void arrows(View less, View more) {
        this.less = less;
        this.more = more;
        turn(less, -1);
        turn(more, 1);
    }

    private void turn(View arrow, final int way) {
        arrow.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                smoothScrollBy(way * getWidth() * 3 / 4, 0);
            }
        });
    }

    /** The cards are in; ids says which. */
    void show(Place p, String ids) {
        boolean other = !ids.equals(p.ids);
        if (other) {
            p.ids = ids;
            p.x = 0;
        }
        // The list may give this view to another section, also while its cards move.
        if (p == now && !other) return;
        now = p;
        put = true;
        requestLayout();
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (put) {
            put = false;
            scrollTo(now.x, 0);
            fling(0); // ends a movement of before, which would go on from where that was
        }
        lit();
    }

    @Override
    protected void onScrollChanged(int x, int y, int wasX, int wasY) {
        super.onScrollChanged(x, y, wasX, wasY);
        if (put) return;
        now.x = x;
        lit();
    }

    /** How much is out of sight at the right. */
    private int rest() {
        return Math.max(0, cards.getWidth() - getWidth() - getScrollX());
    }

    /** An arrow with nothing left on its side is faint. */
    private void lit() {
        if (less == null) return;
        int shown = getScrollX() + rest() > 0 ? VISIBLE : INVISIBLE;
        less.setVisibility(shown);
        more.setVisibility(shown);
        less.setAlpha(getScrollX() > 0 ? 1 : 0.32f);
        more.setAlpha(rest() > 0 ? 1 : 0.32f);
    }

    @Override
    protected float getLeftFadingEdgeStrength() {
        return Math.min(getScrollX(), near) / (float) far;
    }

    @Override
    protected float getRightFadingEdgeStrength() {
        return Math.min(rest(), far) / (float) far;
    }
}
