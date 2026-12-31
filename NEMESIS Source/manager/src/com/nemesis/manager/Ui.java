package com.nemesis.manager;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.InsetDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.ForegroundColorSpan;
import android.text.style.MetricAffectingSpan;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListPopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

final class Ui {
    /** dp: a narrower screen is an 8-inch unit's (1280x720 is 853dp wide, 1920x720 is 1280dp). */
    private static final int NARROW_DP = 1000;
    private static boolean watchdogStarted;

    interface Pick {
        void at(int i);
    }

    /** HMG's finishActivity() throws SecurityException without GET_TASKS.
     *  The manifest asks for it; a build missing the grant still closes. */
    static void close(Activity a) {
        try {
            a.finish();
        } catch (SecurityException e) {
            CrashLog.record(e);
            try {
                a.moveTaskToBack(true);
            } catch (Throwable ignored) {
            }
        }
    }

    static boolean setLayout(Activity a, int layoutRes) {
        CrashLog.install(a);
        try {
            a.setContentView(layoutRes);
            return a.findViewById(android.R.id.content) != null;
        } catch (Throwable t) {
            CrashLog.record(t);
            return false;
        }
    }

    static boolean narrow(Context c) {
        return c.getResources().getConfiguration().screenWidthDp < NARROW_DP;
    }

    /** A message over other apps, in the Manager's font. */
    static void toast(Context c, String text) {
        Toast t = Toast.makeText(c, text, Toast.LENGTH_LONG);
        TextView v = (TextView) t.getView().findViewById(android.R.id.message);
        if (v != null) v.setTypeface(Look.face(c, Look.REGULAR));
        t.show();
    }

    /** The X that closes, in the middle of v, which takes the tap; pressed, a light size dp across lies behind it. */
    static void closeButton(ImageView v, int size) {
        Context c = v.getContext();
        int x = (v.getLayoutParams().width - dp(c, size)) / 2, y = (v.getLayoutParams().height - dp(c, size)) / 2;
        v.setBackgroundDrawable(new InsetDrawable(Look.touch(c, size / 2), x, y, x, y));
        v.setPadding(0, 0, 0, 0);
        v.setImageDrawable(new Glyph(c, Glyph.CLOSE, 24, c.getResources().getColor(R.color.sub), 2));
    }

    static String versionName(Context c) {
        try {
            String name = c.getPackageManager()
                    .getPackageInfo(c.getPackageName(), 0).versionName;
            if (name != null && name.length() > 0) return name;
        } catch (Throwable ignored) {
        }
        return "";
    }

    static void ensureWatchdog() {
        if (watchdogStarted) return;
        watchdogStarted = true;
        new Thread(new Runnable() {
            public void run() {
                Cli.exec("watchdog");
            }
        }).start();
    }

    static int dp(Context c, int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics());
    }

    /** A text that takes no room when it is empty. */
    static void say(TextView t, CharSequence s) {
        t.setText(s);
        t.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
    }

    /** What a list holds, and lighter behind it how many; 0 is left out. */
    static CharSequence count(final Context c, CharSequence what, int n) {
        if (n == 0) return what;
        SpannableString s = new SpannableString(what + "  " + n);
        s.setSpan(new MetricAffectingSpan() {
            @Override
            public void updateMeasureState(TextPaint p) {
                p.setTypeface(Look.face(c, Look.REGULAR));
            }

            @Override
            public void updateDrawState(TextPaint p) {
                updateMeasureState(p);
                p.setColor(c.getResources().getColor(R.color.sub));
            }
        }, what.length(), s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    /** text, with the first `part` of it in a color resource. */
    static CharSequence tint(Context c, String text, String part, int color) {
        SpannableString s = new SpannableString(text);
        int at = text.indexOf(part);
        if (at >= 0) {
            s.setSpan(new ForegroundColorSpan(c.getResources().getColor(color)), at, at + part.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return s;
    }

    /** A list of things to pick from, under v. on: the one that holds now, -1 when they are not choices.
     *  One too long for the screen ends short of its edge, and scrolls. */
    static void menu(final View v, final String[] items, final int on, int width, final Pick pick) {
        final Context c = v.getContext();
        // Without the theme's style: that brings a background of its own for a list that opens upwards.
        final ListPopupWindow w = new ListPopupWindow(c, null, 0);
        w.setAnchorView(v);
        w.setModal(true);
        final int pad = dp(c, 8);
        w.setBackgroundDrawable(Look.popup(c, Look.CARD).padding(pad));
        w.setContentWidth(dp(c, width));
        // Without it Android scrolls the page under the menu, to where the menu no longer fits
        w.setInputMethodMode(ListPopupWindow.INPUT_METHOD_NOT_NEEDED);
        int gap = dp(c, 6), row = c.getResources().getDimensionPixelSize(R.dimen.menu_row), all = items.length * row + 2 * pad;
        w.setVerticalOffset(gap);
        // Under v, or over it by itself where only that has the room
        int[] at = new int[2];
        v.getLocationInWindow(at);
        int room = Math.max(v.getRootView().getHeight() - at[1] - v.getHeight(), at[1]) - gap;
        int high = all <= room ? all : room - dp(c, 12);
        w.setHeight(high);
        w.setAdapter(new ArrayAdapter<String>(c, R.layout.menu_item, items) {
            @Override
            public View getView(int pos, View convert, ViewGroup parent) {
                TextView t = (TextView) super.getView(pos, convert, parent);
                t.setTypeface(Look.face(c, Look.REGULAR)); // a menu's texts do not go through Page.onCreateView
                t.setBackgroundDrawable(Look.touch(c, Look.MENU_ITEM));
                t.setCompoundDrawablesWithIntrinsicBounds(null, null, pos != on ? null
                        : new Glyph(c, Glyph.CHECK, 22, c.getResources().getColor(R.color.accent), 2), null);
                return t;
            }
        });
        w.show();
        // Its window is as big as the menu, and nothing shows beyond that: it comes out from under v, and goes back there
        final View menu = w.getListView().getRootView();
        final int away = v.getRootView().getHeight() - at[1] - v.getHeight() - gap >= high ? -high : high;
        final Move in = new Move(menu, 250) {
            @Override
            void at(float past) {
                menu.setTranslationY(away * (1 - Curve.UP.at(past, 0, 250)));
            }
        }.start();
        final Move back = new Move(menu, 230) {
            @Override
            void at(float past) {
                menu.setTranslationY(away * Curve.PUSH.at(past, 0, 230));
            }

            @Override
            void over() {
                // Its page may be gone, and its window with it
                if (menu.getWindowToken() != null) w.dismiss();
            }
        };
        w.getListView().setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View row, int pos, long id) {
                if (back.on()) return;
                in.stop();
                back.start();
                pick.at(pos);
            }
        });
        // A touch beside it, before Android closes it at once
        menu.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View m, MotionEvent e) {
                boolean out = e.getAction() == MotionEvent.ACTION_OUTSIDE || e.getAction() == MotionEvent.ACTION_DOWN
                        && (e.getX() < 0 || e.getY() < 0 || e.getX() >= m.getWidth() || e.getY() >= m.getHeight());
                if (out && !back.on()) {
                    in.stop();
                    back.start();
                }
                return out;
            }
        });
        if (high < all && on > 0) w.getListView().setSelectionFromTop(on, (high - row) / 2);
    }

    static void fallbackDialog(Activity a) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF222628);
        root.setPadding(dp(a, 20), dp(a, 16), dp(a, 20), dp(a, 16));
        TextView title = new TextView(a);
        title.setId(R.id.title_bar_text);
        title.setTextColor(0xFFB6C1C8);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 23);
        TextView msg = new TextView(a);
        msg.setId(R.id.message);
        msg.setTextColor(Color.WHITE);
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        msg.setPadding(0, dp(a, 16), 0, dp(a, 16));
        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        Button yes = new Button(a);
        yes.setId(R.id.button1);
        Button no = new Button(a);
        no.setId(R.id.button2);
        bar.addView(yes, new LinearLayout.LayoutParams(0, dp(a, 48), 1));
        bar.addView(no, new LinearLayout.LayoutParams(0, dp(a, 48), 1));
        root.addView(title);
        ScrollView scroll = new ScrollView(a); // the buttons stay on screen however long the message
        scroll.addView(msg);
        root.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        root.addView(bar);
        a.setContentView(root);
    }
}
