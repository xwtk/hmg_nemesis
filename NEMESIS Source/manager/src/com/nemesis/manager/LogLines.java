package com.nemesis.manager;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A log as a list, a row for each of its lines: only those on screen are laid out, however long it is. */
final class LogLines extends BaseAdapter {
    /** As many rows as find a place in the log again. */
    private static final int MARK = 3;
    private final LayoutInflater inf;
    private final ArrayList<String> rows = new ArrayList<String>();
    private int chars;

    LogLines(Context c) {
        inf = LayoutInflater.from(c);
    }

    /** more goes in the place of the last `again` rows; the oldest rows go when more than most characters are left. */
    void add(List<String> more, int again, int most) {
        for (; again > 0 && !rows.isEmpty(); again--) chars -= rows.remove(rows.size() - 1).length();
        for (String s : more) chars += s.length();
        rows.addAll(more);
        chars = LogFeed.trim(rows, chars, most);
        notifyDataSetChanged();
    }

    /** In characters. */
    int size() {
        return chars;
    }

    boolean atEnd(ListView l) {
        return l.getChildCount() == 0 || l.getLastVisiblePosition() >= rows.size() - 1;
    }

    /** Where l is scrolled to, for go; null at its end. */
    Bundle place(ListView l) {
        if (atEnd(l)) return null;
        int row = l.getFirstVisiblePosition();
        Bundle b = new Bundle();
        b.putInt("row", row);
        b.putStringArray("text", rows.subList(row, Math.min(row + MARK, rows.size())).toArray(new String[0]));
        b.putInt("top", l.getChildAt(0).getTop());
        return b;
    }

    /** To that place again, or to the end when the log does not have it any more. */
    void go(ListView l, Bundle place) {
        int i = place == null ? -1 : find(Arrays.asList(place.getStringArray("text")), place.getInt("row"));
        // A list that has not been on screen yet has no padding to add.
        if (i < 0) l.setSelection(rows.size() - 1);
        else l.setSelectionFromTop(i, place.getInt("top") - l.getListPaddingTop());
    }

    /** The row nearest to `near` where text starts, or -1: a log also loses its oldest rows. */
    private int find(List<String> text, int near) {
        int last = rows.size() - text.size();
        for (int d = 0; near - d >= 0 || near + d <= last; d++) {
            if (near - d >= 0 && near - d <= last && rows.subList(near - d, near - d + text.size()).equals(text)) return near - d;
            if (near + d <= last && rows.subList(near + d, near + d + text.size()).equals(text)) return near + d;
        }
        return -1;
    }

    @Override
    public int getCount() {
        return rows.size();
    }

    @Override
    public String getItem(int i) {
        return rows.get(i);
    }

    @Override
    public long getItemId(int i) {
        return i;
    }

    @Override
    public View getView(int i, View v, ViewGroup parent) {
        if (v == null) v = inf.inflate(R.layout.log_line, parent, false);
        ((TextView) v).setText(rows.get(i));
        return v;
    }
}
