package com.nemesis.manager;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.TextView;

/** A package's screenshots on the whole screen. A finger or the arrows go from one to the next; a tap on the picture
 *  takes the buttons away, and brings them back. */
public class ShotActivity extends Activity {
    /** The pictures side by side, each as wide as the screen: it comes to rest on one, not between two. */
    public static class Pages extends HorizontalScrollView {
        private ShotActivity of;
        private boolean flung, placed;

        public Pages(Context c, AttributeSet a) {
            super(c, a);
        }

        @Override
        protected void onMeasure(int w, int h) {
            ViewGroup row = (ViewGroup) getChildAt(0);
            for (int i = 0; i < row.getChildCount(); i++) row.getChildAt(i).getLayoutParams().width = MeasureSpec.getSize(w);
            super.onMeasure(w, h);
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            super.onLayout(changed, l, t, r, b);
            if (!placed) scrollTo(of.at * getWidth(), 0);
            placed = true;
        }

        /** speed: more than 0 toward the next one. */
        @Override
        public void fling(int speed) {
            flung = true;
            float now = (float) getScrollX() / getWidth();
            of.go((int) (speed > 0 ? Math.floor(now) + 1 : Math.ceil(now) - 1));
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            flung = false;
            boolean took = super.onTouchEvent(e);
            int kind = e.getActionMasked();
            if ((kind == MotionEvent.ACTION_UP || kind == MotionEvent.ACTION_CANCEL) && !flung)
                of.go(Math.round((float) getScrollX() / getWidth()));
            return took;
        }
    }

    private String[] urls, small;
    private int at;
    /** The way they went last: 1, or -1 for back. */
    private int way = 1;
    private Pages pages;
    private ViewGroup row;
    private boolean bare;
    private final Runnable came = new Runnable() {
        public void run() {
            runOnUiThread(new Runnable() {
                public void run() {
                    fill();
                }
            });
        }
    };

    static Intent intent(Context c, StoreList.Entry e, int at) {
        return new Intent(c, ShotActivity.class).putExtra("urls", e.shots).putExtra("small", e.smallShots).putExtra("at", at);
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        urls = getIntent().getStringArrayExtra("urls");
        small = getIntent().getStringArrayExtra("small");
        if (urls == null || small == null || !Ui.setLayout(this, R.layout.shots)) {
            Ui.close(this);
            return;
        }
        at = saved != null ? saved.getInt("at") : getIntent().getIntExtra("at", 0);
        pages = (Pages) findViewById(R.id.shots_pages);
        pages.of = this;
        row = (ViewGroup) findViewById(R.id.shots);
        Shots.again();
        for (int i = 0; i < urls.length; i++) {
            ShotView v = new ShotView(this, true);
            v.setContentDescription(getString(R.string.screenshot_n).replace("%s", String.valueOf(i + 1)));
            v.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    bare = !bare;
                    buttons();
                }
            });
            row.addView(v, 0, ViewGroup.LayoutParams.MATCH_PARENT);
        }
        button(R.id.shot_close, Glyph.CLOSE, R.string.close, new View.OnClickListener() {
            public void onClick(View v) {
                Ui.close(ShotActivity.this);
            }
        });
        step(R.id.shot_prev, Glyph.BACK, R.string.previous, -1);
        step(R.id.shot_next, Glyph.NEXT, R.string.next, 1);
        fill();
        buttons();
    }

    /** As Page's. */
    @Override
    public View onCreateView(String name, Context c, AttributeSet a) {
        View v = Look.text(name, c, a);
        return v != null ? v : super.onCreateView(name, c, a);
    }

    private void step(int id, String glyph, int says, final int by) {
        button(id, glyph, says, new View.OnClickListener() {
            public void onClick(View v) {
                go(at + by);
            }
        });
    }

    private void button(int id, String glyph, int says, View.OnClickListener tap) {
        Btn b = (Btn) findViewById(id);
        b.overPicture();
        b.setText(Glyph.text(this, glyph, 26, ""));
        b.setContentDescription(getString(says));
        b.setOnClickListener(tap);
    }

    private void go(int to) {
        to = Math.max(0, Math.min(urls.length - 1, to));
        if (to != at) {
            Shots.again();
            way = to > at ? 1 : -1;
        }
        at = to;
        pages.smoothScrollTo(at * pages.getWidth(), 0);
        fill();
        buttons();
    }

    /** This one large, and once it is there the next one is loaded too, so that shows at once. The others stay small, which
     *  saves memory and downloads. */
    private void fill() {
        for (int i = 0; i < urls.length; i++) {
            boolean large = i == at || Math.abs(i - at) == 1 && Shots.ready(urls[i]);
            ((ShotView) row.getChildAt(i)).show(small[i], large ? urls[i] : null);
        }
        int next = ShotRule.ahead(at, way, urls.length);
        if (next >= 0 && Shots.ready(urls[at])) Shots.get(this, urls[next], true);
    }

    private void buttons() {
        boolean many = urls.length > 1;
        show(R.id.shot_close, true);
        show(R.id.shot_count, many);
        show(R.id.shot_prev, many);
        show(R.id.shot_next, many);
        ((TextView) findViewById(R.id.shot_count)).setText((at + 1) + " / " + urls.length);
        ((Btn) findViewById(R.id.shot_prev)).usable(at > 0);
        ((Btn) findViewById(R.id.shot_next)).usable(at < urls.length - 1);
    }

    private void show(int id, boolean on) {
        findViewById(id).setVisibility(on && !bare ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        StoreIcons.changed = came;
        if (row != null) fill();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (StoreIcons.changed == came) StoreIcons.changed = null;
    }

    @Override
    protected void onDestroy() {
        if (!isChangingConfigurations()) Shots.small();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        Ui.close(this);
    }

    /** As from page to page. */
    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(0, 0);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("at", at);
    }
}
