package com.nemesis.manager;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Rows with a checkbox on the right. `checkable` names the rows that have one; null means all.
 * Optional: `menus` rows show › (the row opens a screen; with a checkbox, pressing the box
 * calls onBox); a row's icon and `oneLine` as in TwoLineAdapter; with `onMove`, ticked rows
 * show up and down arrows, in the order of `checked`.
 */
final class CheckAdapter extends BaseAdapter {
    interface OnBox {
        void box(String key);
    }

    interface OnMove {
        /** by: -1 up, 1 down. */
        void move(String key, int by);
    }

    private final LayoutInflater inf;
    private final ArrayList<TwoLineAdapter.Row> rows;
    private final List<String> checked;
    private final List<String> checkable;
    List<String> menus = Collections.emptyList();
    OnBox onBox;
    OnMove onMove;
    boolean oneLine;

    CheckAdapter(Context ctx, ArrayList<TwoLineAdapter.Row> rows, List<String> checked, List<String> checkable) {
        this.inf = LayoutInflater.from(ctx);
        this.rows = rows;
        this.checked = checked;
        this.checkable = checkable;
    }

    public int getCount() {
        return rows.size();
    }

    public Object getItem(int pos) {
        return rows.get(pos);
    }

    public long getItemId(int pos) {
        return pos;
    }

    public View getView(int pos, View convert, ViewGroup parent) {
        View v = convert != null ? convert : inf.inflate(R.layout.check_row, parent, false);
        final TwoLineAdapter.Row r = rows.get(pos);
        TextView title = (TextView) v.findViewById(R.id.row_title);
        TextView summary = (TextView) v.findViewById(R.id.row_summary);
        title.setText(r.title);
        summary.setText(r.summary);
        if (oneLine) {
            TwoLineAdapter.clip(title);
            TwoLineAdapter.clip(summary);
        }
        ImageView icon = (ImageView) v.findViewById(R.id.row_icon);
        icon.setVisibility(r.icon == null ? View.GONE : View.VISIBLE);
        if (r.icon != null) Icons.set(icon, r.icon);
        ImageView box = (ImageView) v.findViewById(R.id.row_check);
        box.setVisibility(checkable == null || checkable.contains(r.key) ? View.VISIBLE : View.GONE);
        box.setImageResource(checked.contains(r.key) ? R.drawable.ic_checkbox_on : R.drawable.ic_checkbox_off);
        boolean menu = menus.contains(r.key);
        v.findViewById(R.id.row_arrow).setVisibility(menu ? View.VISIBLE : View.GONE);
        if (menu && onBox != null && box.getVisibility() == View.VISIBLE) {
            box.setOnClickListener(new View.OnClickListener() {
                public void onClick(View b) {
                    onBox.box(r.key);
                }
            });
        } else {
            box.setOnClickListener(null);
            box.setClickable(false);
        }
        int at = onMove == null ? -1 : checked.indexOf(r.key);
        arrow(v.findViewById(R.id.row_up), r.key, at >= 0, at > 0, -1);
        arrow(v.findViewById(R.id.row_down), r.key, at >= 0, at >= 0 && at < checked.size() - 1, 1);
        return v;
    }

    /** At an end the arrow is dimmed but still takes the tap, so the tap does not untick the row. */
    private void arrow(View a, final String key, boolean shown, boolean can, final int by) {
        a.setVisibility(shown ? View.VISIBLE : View.GONE);
        if (!shown) {
            a.setOnClickListener(null);
            return;
        }
        a.setEnabled(can);
        a.setAlpha(can ? 1f : 0.3f);
        a.setOnClickListener(new View.OnClickListener() {
            public void onClick(View b) {
                if (onMove != null) onMove.move(key, by);
            }
        });
    }
}
