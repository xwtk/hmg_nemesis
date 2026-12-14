package com.nemesis.manager;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;

import java.util.Arrays;

/** A log as a list, a row for each of its lines: only those on screen are laid out, however long it is. */
final class LogLines extends BaseAdapter {
    /** A longer line goes on in the next row: a row is laid out in one go. */
    private static final int LONG = 2000;
    /** As much of the text as finds a place in it again. */
    private static final int MARK = 200;
    private final LayoutInflater inf;
    private final String text;
    /** Where the rows start in text; the first n count. */
    private int[] at = new int[256];
    private int n;

    /** Goes through all of text, so not on the main thread. */
    LogLines(Context c, String text) {
        inf = LayoutInflater.from(c);
        this.text = text;
        int len = text.trim().length() == 0 ? 0 : text.length(), end = -1;
        for (int from = 0; from < len; from = end - from > LONG ? from + LONG : end + 1) {
            if (end < from) end = text.indexOf('\n', from);
            if (end < 0) end = len;
            if (n == at.length) at = Arrays.copyOf(at, n * 2);
            at[n++] = from;
        }
    }

    /** Where l is scrolled to, for go; null at its end. */
    Bundle place(ListView l) {
        if (l.getChildCount() == 0 || l.getLastVisiblePosition() >= n - 1) return null;
        int from = at[l.getFirstVisiblePosition()];
        Bundle b = new Bundle();
        b.putInt("from", from);
        b.putString("text", text.substring(from, Math.min(from + MARK, text.length())));
        b.putInt("top", l.getChildAt(0).getTop());
        return b;
    }

    /** To that place again, or to the end when the log does not have it any more. */
    void go(ListView l, Bundle place) {
        int from = -1;
        if (place != null) {
            String s = place.getString("text");
            from = place.getInt("from");
            // A file only grows; logcat also loses its first lines.
            if (!text.startsWith(s, from)) from = text.indexOf(s);
        }
        if (from < 0) {
            l.setSelection(n - 1);
            return;
        }
        int i = Arrays.binarySearch(at, 0, n, from);
        // A list that has not been on screen yet has no padding to add.
        l.setSelectionFromTop(i < 0 ? -i - 2 : i, place.getInt("top") - l.getListPaddingTop());
    }

    @Override
    public int getCount() {
        return n;
    }

    @Override
    public String getItem(int i) {
        int from = at[i], to = i + 1 < n ? at[i + 1] : text.length();
        while (to > from && (text.charAt(to - 1) == '\n' || text.charAt(to - 1) == '\r')) to--;
        return text.substring(from, to);
    }

    @Override
    public long getItemId(int i) {
        return i;
    }

    @Override
    public View getView(int i, View v, ViewGroup parent) {
        if (v == null) v = inf.inflate(R.layout.log_line, parent, false);
        ((TextView) v).setText(getItem(i));
        return v;
    }
}
