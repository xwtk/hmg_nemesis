package com.nemesis.manager;

import android.app.Activity;
import android.graphics.PorterDuff;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.LeadingMarginSpan;
import android.util.TypedValue;
import android.view.View;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** A package's details page (activity_package): badges and facts on the left, its text on
 *  the right. Without that layout (Ui.fallbackShell) the same calls write the old plain text. */
final class Details {
    private static final int BLUE = 0xFF0ABDDB;
    private static final int CARD = 0xFF1C2124;
    private static final int LABEL = 0xFF6F8187;
    private static final int VALUE = 0xFFDFE6E9;

    private final Activity a;
    private final TableLayout facts;
    private final StringBuilder plain = new StringBuilder();

    /** Starts the page over: every part hidden until something fills it. */
    Details(Activity a) {
        this.a = a;
        facts = (TableLayout) a.findViewById(R.id.facts);
        if (facts == null) return;
        facts.removeAllViews();
        int[] parts = {R.id.badge_installed, R.id.badge_compat, R.id.fact_id, R.id.warning, R.id.lead, R.id.whats_new,
                R.id.about_title, R.id.needs_title, R.id.needs_text, R.id.conflicts_title, R.id.conflicts_text};
        for (int i = 0; i < parts.length; i++) a.findViewById(parts[i]).setVisibility(View.GONE);
    }

    void installed(String version) {
        if (facts == null) {
            line(a.getString(R.string.installed_version).replace("%s", version));
            return;
        }
        TextView t = (TextView) a.findViewById(R.id.badge_installed);
        t.setText(a.getString(R.string.badge_installed).replace("%s", version).trim());
        check(t, BLUE);
        badge(t, BLUE);
    }

    /** The Store's colours for a verdict; nothing while it is still unknown. */
    void compat(int compat, boolean legacy) {
        if (facts == null || compat == StoreList.UNKNOWN) return;
        TextView t = (TextView) a.findViewById(R.id.badge_compat);
        int color = compat == StoreList.NONE ? StoreActivity.RED
                : compat == StoreList.PARTIAL || legacy ? StoreActivity.YELLOW : StoreActivity.GREEN;
        // An old descriptor's "full" says nothing: the list's own words for it.
        t.setText(compat == StoreList.NONE ? R.string.compat_none
                : compat == StoreList.PARTIAL ? R.string.compat_partial
                : legacy ? R.string.legacy_short : R.string.compat_full);
        t.setTextColor(color);
        if (color == StoreActivity.GREEN) check(t, color);
        else t.setCompoundDrawables(null, null, null, null);
        badge(t, color);
    }

    private void check(TextView t, int color) {
        Drawable d = a.getResources().getDrawable(R.drawable.ic_check).mutate();
        d.setColorFilter(color, PorterDuff.Mode.SRC_IN);
        int s = Ui.dp(a, 22);
        d.setBounds(0, 0, s, s);
        t.setCompoundDrawables(d, null, null, null);
    }

    private void badge(TextView t, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x29000000 | (color & 0xFFFFFF));
        g.setCornerRadius(Ui.dp(a, 16));
        t.setBackgroundDrawable(g);
        t.setVisibility(View.VISIBLE);
    }

    void fact(int labelRes, String value) {
        if (value == null || value.length() == 0) return;
        if (facts == null) {
            line(a.getString(labelRes) + ": " + value);
            return;
        }
        TableRow row = new TableRow(a);
        row.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));
        TextView l = text(a.getString(labelRes), LABEL, 20);
        l.setPadding(0, 0, Ui.dp(a, 16), 0);
        row.addView(l);
        row.addView(text(value, VALUE, 21));
        facts.addView(row);
    }

    void id(String id) {
        if (facts == null) {
            line(a.getString(R.string.package_id).replace("%s", id));
            return;
        }
        TextView t = (TextView) a.findViewById(R.id.fact_id);
        t.setText(a.getString(R.string.package_id).replace("%s", id));
        t.setVisibility(View.VISIBLE);
    }

    private TextView text(String s, int color, int sp) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        return t;
    }

    /** Why the verdict is yellow or red: the text the car itself compared. */
    void warning(String text, int color) {
        if (text.length() == 0) return;
        if (facts == null) {
            line(text);
            return;
        }
        TextView t = (TextView) a.findViewById(R.id.warning);
        t.setText(text);
        t.setTextColor(color);
        card(t, color);
    }

    void lead(String text) {
        if (text.length() == 0) return;
        if (facts == null) {
            para(text);
            return;
        }
        TextView t = (TextView) a.findViewById(R.id.lead);
        t.setText(text);
        t.setVisibility(View.VISIBLE);
    }

    void whatsNew(String version, String text) {
        if (text.length() == 0) return;
        if (facts == null) {
            line(a.getString(R.string.changelog_line).replace("%s", text));
            return;
        }
        ((TextView) a.findViewById(R.id.whats_new_title)).setText(version.length() > 0
                ? a.getString(R.string.whats_new_in).replace("%s", version) : a.getString(R.string.whats_new));
        ((TextView) a.findViewById(R.id.whats_new_text)).setText(text);
        card(a.findViewById(R.id.whats_new), BLUE);
    }

    /** A card with a coloured left edge, as the Store list marks its rows. */
    private void card(View v, int edge) {
        LayerDrawable d = new LayerDrawable(new Drawable[] {
                new ColorDrawable(edge), new InsetDrawable(new ColorDrawable(CARD), Ui.dp(a, 4), 0, 0, 0)});
        int l = v.getPaddingLeft(), t = v.getPaddingTop(), r = v.getPaddingRight(), b = v.getPaddingBottom();
        v.setBackgroundDrawable(d);
        v.setPadding(l, t, r, b);
        v.setVisibility(View.VISIBLE);
    }

    /** The package's own text, its "- " lines as bullets. Also the loading and failure messages. */
    void about(String text, boolean titled) {
        if (facts == null) {
            para(text);
            return;
        }
        TextView t = (TextView) a.findViewById(R.id.log_text);
        t.setText(bullets(t, text));
        // An empty TextView still takes a line: gone, so Requires follows What's new directly.
        boolean has = text.trim().length() > 0;
        t.setVisibility(has ? View.VISIBLE : View.GONE);
        a.findViewById(R.id.about_title).setVisibility(titled && has ? View.VISIBLE : View.GONE);
    }

    /** depends=: what it needs, then what it cannot be installed with. */
    void depends(String depends) {
        StringBuilder needs = new StringBuilder(), bad = new StringBuilder();
        String[] items = depends == null ? new String[0] : depends.split(",");
        for (int i = 0; i < items.length; i++) {
            String item = items[i].trim();
            if (item.length() == 0) continue;
            boolean bang = item.charAt(0) == '!';
            if (bang) item = item.substring(1).trim();
            int at = item.indexOf('@');
            String id = (at < 0 ? item : item.substring(0, at)).trim();
            String spec = spec(at < 0 ? "any" : item.substring(at + 1).trim());
            StringBuilder to = bang ? bad : needs;
            if (to.length() > 0) to.append('\n');
            to.append("- ").append(StoreList.nameOf(id)).append(spec.length() > 0 ? " (" + spec + ")" : "");
        }
        list(R.string.needs, R.id.needs_title, R.id.needs_text, needs.toString());
        list(R.string.conflicts, R.id.conflicts_title, R.id.conflicts_text, bad.toString());
    }

    private void list(int titleRes, int titleId, int textId, String text) {
        if (text.length() == 0) return;
        if (facts == null) {
            para(a.getString(titleRes) + ":\n" + text);
            return;
        }
        TextView t = (TextView) a.findViewById(textId);
        t.setText(bullets(t, text));
        t.setVisibility(View.VISIBLE);
        a.findViewById(titleId).setVisibility(View.VISIBLE);
    }

    /** A depends spec in words (05-Packages.md): ">=1.2" is "1.2 or newer". */
    private String spec(String s) {
        if (s.length() == 0 || "any".equals(s)) return "";
        if (s.startsWith(">=")) return a.getString(R.string.spec_newer).replace("%s", s.substring(2));
        if (s.startsWith("<=")) return a.getString(R.string.spec_older).replace("%s", s.substring(2));
        int dash = s.indexOf('-');
        if (dash > 0) return a.getString(R.string.spec_range, s.substring(0, dash), s.substring(dash + 1));
        return s;
    }

    /** "- " lines get a bullet and a hanging indent, so a wrapped line starts under its text. */
    private static CharSequence bullets(TextView t, String text) {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        String dot = "•  ";
        int indent = (int) Math.ceil(t.getPaint().measureText(dot));
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) sb.append('\n');
            String ln = lines[i];
            if (!ln.startsWith("- ") && !ln.startsWith("* ")) {
                sb.append(ln);
                continue;
            }
            int start = sb.length();
            sb.append(dot).append(ln.substring(2).trim());
            sb.setSpan(new LeadingMarginSpan.Standard(0, indent), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return sb;
    }

    /** The fallback's plain text, once the page is filled. */
    void done() {
        if (facts != null) return;
        TextView t = (TextView) a.findViewById(R.id.log_text);
        if (t != null) t.setText(plain.toString().trim());
    }

    private void line(String s) {
        plain.append(s).append('\n');
    }

    private void para(String s) {
        if (s.length() > 0) plain.append('\n').append(s).append('\n');
    }

    static String size(long bytes) {
        if (bytes <= 0) return "";
        if (bytes < 1048576) return String.format(Locale.US, "%d KB", Math.max(1, Math.round(bytes / 1024.0)));
        return String.format(Locale.US, "%.1f MB", bytes / 1048576.0);
    }

    /** A time on the unit's clock, in its own date format. */
    static String date(long ms) {
        return DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(ms));
    }

    /** The catalog's "2026-12-07 00:39:49" as the unit's own date format; as given if it will not parse. */
    static String date(String published) {
        String day = published.substring(0, Math.min(10, published.length()));
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(day);
            return DateFormat.getDateInstance(DateFormat.MEDIUM).format(d);
        } catch (Exception e) {
            return day;
        }
    }
}
