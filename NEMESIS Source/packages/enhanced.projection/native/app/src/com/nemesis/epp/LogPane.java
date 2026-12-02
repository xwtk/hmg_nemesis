package com.nemesis.epp;

import android.app.Activity;
import android.os.Handler;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPInputStream;

/**
 * The Logs tab. Live: the head unit's log buffer now (logcat through root, so it works with logging
 * off). Recorded: the newest segment the logger wrote to /data/nemesis/epp/logs. A filter keeps the
 * lines of one area by tag (or errors by level); Follow keeps the view at the newest line and
 * refreshes every few seconds while the tab is open.
 */
final class LogPane {
    static final int MAX_LINES = 600, LIVE_DUMP = 3000;
    static final long TAIL_BYTES = 512 * 1024, REFRESH_MS = 3000;

    /** EPP's own tags; each add-on's come from its switch (log-tags, log-match): addSwitches */
    static final Set<String> EPP_TAGS = set("EPP", "NemWifiAp");
    static final List<String> EPP_MATCH = new java.util.concurrent.CopyOnWriteArrayList<String>();
    static final Set<String> CARPLAY_TAGS = set("EPP", "CarPlayEV", "NemWifiAp", "TccCarPlay", "CarPlay_",
            "CarPlayService", "Iap2Service", "Iap2", "iAP2", "Iap2Server", "Iap2SvcManager", "PhoneProjection", "WlcpBridge");
    static final Set<String> AA_TAGS = set("EPP", "NemWifiAp", "GalReceiver", "GalConnectionSession", "GalReceiverService",
            "GpmNaviTBTManager", "AAProjection", "PhoneProjection");

    enum Filter { ALL, EPP, CARPLAY, AA, ERRORS }

    private final Activity a;
    private final Handler h = new Handler();
    private boolean live = true, follow = true, visible;
    private Filter filter = Filter.ALL;
    private volatile boolean loading;

    LogPane(Activity a) {
        this.a = a;
        live = Epp.preview() ? false : true;
        addSwitches(Epp.switches(a));
        chip(R.id.src_live, new Runnable() { public void run() { live = true; reload(); } });
        chip(R.id.src_recorded, new Runnable() { public void run() { live = false; reload(); } });
        chip(R.id.f_all, new Runnable() { public void run() { filter = Filter.ALL; reload(); } });
        chip(R.id.f_epp, new Runnable() { public void run() { filter = Filter.EPP; reload(); } });
        chip(R.id.f_carplay, new Runnable() { public void run() { filter = Filter.CARPLAY; reload(); } });
        chip(R.id.f_aa, new Runnable() { public void run() { filter = Filter.AA; reload(); } });
        chip(R.id.f_errors, new Runnable() { public void run() { filter = Filter.ERRORS; reload(); } });
        chip(R.id.follow, new Runnable() { public void run() { follow = !follow; reload(); } });
    }

    private void chip(int id, final Runnable r) {
        a.findViewById(id).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                r.run();
            }
        });
    }

    void show(boolean on) {
        visible = on;
        h.removeCallbacks(tick);
        if (on) reload();
    }

    private final Runnable tick = new Runnable() {
        public void run() {
            if (visible && follow) load();
        }
    };

    private void reload() {
        a.findViewById(R.id.src_live).setSelected(live);
        a.findViewById(R.id.src_recorded).setSelected(!live);
        a.findViewById(R.id.f_all).setSelected(filter == Filter.ALL);
        a.findViewById(R.id.f_epp).setSelected(filter == Filter.EPP);
        a.findViewById(R.id.f_carplay).setSelected(filter == Filter.CARPLAY);
        a.findViewById(R.id.f_aa).setSelected(filter == Filter.AA);
        a.findViewById(R.id.f_errors).setSelected(filter == Filter.ERRORS);
        a.findViewById(R.id.follow).setSelected(follow);
        load();
    }

    private void load() {
        h.removeCallbacks(tick);
        if (loading) {
            h.postDelayed(tick, 500);
            return;
        }
        loading = true;
        final boolean l = live;
        final Filter f = filter;
        new Thread(new Runnable() {
            public void run() {
                String note;
                List<String> lines;
                String text;
                File seg = null;
                if (l) text = Epp.preview() ? null : Epp.rootOut("logcat -d -v threadtime -t " + LIVE_DUMP);
                else {
                    seg = newest(Epp.logsDir(a));
                    text = seg == null ? null : tail(seg);
                }
                lines = text == null ? null : keep(text, f);
                if (text == null) note = l && Epp.preview() ? a.getString(R.string.note_preview_live)
                        : !l && seg == null ? a.getString(R.string.note_none_recorded) : a.getString(R.string.note_unreadable);
                else if (lines.isEmpty()) note = a.getString(R.string.note_nothing);
                else note = l ? a.getResources().getQuantityString(R.plurals.note_live, lines.size(), lines.size())
                        : a.getResources().getQuantityString(R.plurals.note_recorded, lines.size(), seg.getName(), lines.size());
                final CharSequence shown = lines == null ? "" : color(lines);
                final String n = note;
                a.runOnUiThread(new Runnable() {
                    public void run() {
                        loading = false;
                        ((TextView) a.findViewById(R.id.log_note)).setText(n);
                        final ScrollView sv = (ScrollView) a.findViewById(R.id.log_scroll);
                        ((TextView) a.findViewById(R.id.log_text)).setText(shown);
                        if (follow) sv.post(new Runnable() {
                            public void run() {
                                sv.fullScroll(View.FOCUS_DOWN);
                            }
                        });
                        if (visible && follow) h.postDelayed(tick, REFRESH_MS);
                    }
                });
            }
        }).start();
    }

    /** the newest seg-NNNNNN.log(.gz) in dir, or null */
    static File newest(File dir) {
        File[] f = dir.listFiles();
        if (f == null) return null;
        File best = null;
        for (File x : f) {
            String n = x.getName();
            if (!n.startsWith("seg-")) continue;
            if (best == null || n.compareTo(best.getName()) > 0) best = x;
        }
        return best;
    }

    /** the last TAIL_BYTES of a segment (all of a gzipped one, from its end) */
    static String tail(File f) {
        try {
            if (f.getName().endsWith(".gz")) {
                InputStream in = new GZIPInputStream(new FileInputStream(f));
                String all = Epp.drain(in);
                return all.length() > TAIL_BYTES ? all.substring((int) (all.length() - TAIL_BYTES)) : all;
            }
            RandomAccessFile r = new RandomAccessFile(f, "r");
            try {
                long len = r.length(), from = Math.max(0, len - TAIL_BYTES);
                byte[] b = new byte[(int) (len - from)];
                r.seek(from);
                r.readFully(b);
                return new String(b, "UTF-8");
            } finally {
                r.close();
            }
        } catch (Exception e) {
            return null;
        }
    }

    /** threadtime lines: "MM-DD HH:MM:SS.mmm  PID  TID L TAG: message" */
    static List<String> keep(String text, Filter f) {
        List<String> out = new ArrayList<String>();
        String[] all = text.split("\n");
        for (int i = all.length - 1; i >= 0 && out.size() < MAX_LINES; i--) {
            String l = all[i];
            if (l.length() == 0 || l.startsWith("-----")) continue;
            if (f != Filter.ALL && !match(l, f)) continue;
            out.add(l);
        }
        java.util.Collections.reverse(out);
        return out;
    }

    /** the add-ons' tags (log-tags: "Tag" or "Tag:V", comma or space separated) and text (log-match) */
    static void addSwitches(List<Epp.Switch> sw) {
        for (Epp.Switch w : sw) {
            for (String t : w.logTags.split("[,\\s]+")) {
                int c = t.indexOf(':');
                String tag = c < 0 ? t : t.substring(0, c);
                if (tag.length() > 0) {
                    EPP_TAGS.add(tag);
                    CARPLAY_TAGS.add(tag);
                }
            }
            if (w.logMatch != null && !EPP_MATCH.contains(w.logMatch)) EPP_MATCH.add(w.logMatch);
        }
    }

    static boolean epp(String l, String tag) {
        if (EPP_TAGS.contains(tag)) return true;
        for (String m : EPP_MATCH) if (l.contains(m)) return true;
        return false;
    }

    static boolean match(String l, Filter f) {
        char level = level(l);
        String tag = tag(l);
        switch (f) {
            case ERRORS:
                return level == 'E' || level == 'F' || "AndroidRuntime".equals(tag) || "DEBUG".equals(tag);
            case EPP:
                // EPP's and the add-ons' tags, and lines that name an add-on (CarPlay Ultra's native ones are TccCarPlay's)
                return epp(l, tag);
            case CARPLAY:
                return CARPLAY_TAGS.contains(tag);
            case AA:
                return AA_TAGS.contains(tag);
            default:
                return true;
        }
    }

    /** the level letter after the two numbers, or ' ' */
    static char level(String l) {
        String[] w = l.trim().split("\\s+", 7);
        return w.length >= 6 && w[4].length() == 1 ? w[4].charAt(0) : ' ';
    }

    static String tag(String l) {
        String[] w = l.trim().split("\\s+", 6);
        if (w.length < 6) return "";
        String rest = w[5];
        int c = rest.indexOf(": ");
        if (c < 0) c = rest.indexOf(':');
        return (c < 0 ? rest : rest.substring(0, c)).trim();
    }

    static CharSequence color(List<String> lines) {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        for (String l : lines) {
            int start = sb.length();
            sb.append(l).append('\n');
            char lv = level(l);
            int c = lv == 'E' || lv == 'F' ? 0xffe57373 : lv == 'W' ? 0xffe3c565 : lv == 'D' || lv == 'V' ? 0xff7d8b90 : 0;
            if (c != 0) sb.setSpan(new ForegroundColorSpan(c), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return sb;
    }

    static Set<String> set(String... s) {
        return new HashSet<String>(Arrays.asList(s));
    }
}
