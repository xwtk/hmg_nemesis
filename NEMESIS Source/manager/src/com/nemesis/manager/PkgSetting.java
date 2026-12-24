package com.nemesis.manager;

import android.content.Context;
import android.content.pm.PackageManager;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One setting of a package, as `nemesis setting list` gives it: its fields by their names in NEMESIS.data, and the
 *  value it has. Which values fit is for nemesis to say. */
final class PkgSetting {
    final String key;
    private final Map<String, String> fields = new HashMap<String, String>();

    private PkgSetting(String key) {
        this.key = key;
    }

    /** The command's [key] blocks. */
    static List<PkgSetting> parse(String out) {
        List<PkgSetting> all = new ArrayList<PkgSetting>();
        PkgSetting s = null;
        for (String line : out.split("\n")) {
            int eq = line.indexOf('=');
            if (line.startsWith("[") && line.endsWith("]")) all.add(s = new PkgSetting(line.substring(1, line.length() - 1)));
            else if (s != null && eq > 0) s.fields.put(line.substring(0, eq), StoreList.unescape(line.substring(eq + 1)));
        }
        return all;
    }

    /** "" when it has none. */
    String get(String field) {
        String v = fields.get(field);
        return v == null ? "" : v;
    }

    boolean is(String type) {
        return type.equals(get("type"));
    }

    String title() {
        return get("title");
    }

    /** {word, name} of each. */
    List<String[]> choices() {
        List<String[]> all = new ArrayList<String[]>();
        for (String c : get("choices").split("\\|")) {
            int at = c.indexOf(':');
            if (at > 0) all.add(new String[] {c.substring(0, at).trim(), c.substring(at + 1).trim()});
        }
        return all;
    }

    /** The words of a list of several. */
    static List<String> words(String value) {
        return value.length() == 0 ? new ArrayList<String>() : new ArrayList<String>(Arrays.asList(value.split(",")));
    }

    /** value in words, as its row shows it. */
    String says(Context c, String value) {
        if (is("choice") || is("color") || is("multi")) {
            List<String> on = is("multi") ? words(value) : Arrays.asList(value);
            StringBuilder sb = new StringBuilder();
            for (String[] ch : choices()) if (on.contains(ch[0])) sb.append(sb.length() > 0 ? ", " : "").append(ch[1]);
            return sb.length() > 0 ? sb.toString() : c.getString(R.string.none);
        }
        if (is("app")) return value.length() == 0 ? c.getString(R.string.none) : app(c, value);
        if (is("number") || is("slider")) return unit(value);
        if (value.length() == 0) return c.getString(R.string.not_set);
        if (secret()) return "\u2022\u2022\u2022\u2022\u2022\u2022";
        return is("text") && value.length() > 60 ? value.substring(0, 60) + "\u2026" : value; // its page shows all of it
    }

    private static String app(Context c, String pkg) {
        try {
            PackageManager pm = c.getPackageManager();
            return String.valueOf(pm.getApplicationInfo(pkg, 0).loadLabel(pm));
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    /** "50 km/h", "50%", "50°" */
    String unit(String number) {
        String u = get("unit");
        return number + (u.length() == 0 || u.startsWith("%") || u.startsWith("\u00b0") ? "" : " ") + u;
    }

    boolean secret() {
        return "1".equals(get("secret"));
    }

    /** When a change of it counts, or "" for at once. */
    String when(Context c) {
        String a = get("applies");
        return "restart".equals(a) ? c.getString(R.string.applies_restart)
                : "connect".equals(a) ? c.getString(R.string.applies_connect) : "";
    }

    // A slider's places, counted from its left end

    private BigDecimal number(String field, String without) {
        String v = get(field);
        return new BigDecimal(v.length() > 0 ? v : without);
    }

    int places() {
        return number("max", "0").subtract(number("min", "0")).divideToIntegralValue(number("step", "1")).intValue();
    }

    int place(String value) {
        return new BigDecimal(value).subtract(number("min", "0")).divideToIntegralValue(number("step", "1")).intValue();
    }

    String at(int place) {
        return number("min", "0").add(number("step", "1").multiply(BigDecimal.valueOf(place)))
                .setScale(number("step", "1").scale()).toPlainString();
    }
}
