package com.nemesis.manager;

import java.io.ByteArrayOutputStream;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Who may leave feedback, the local queue and its line format. No Android. */
final class FeedbackRule {
    static final long WAIT_MS = 5L * 60 * 60 * 1000;
    static final int MAX_CUSTOM = 256;
    static final String UP = "up", DOWN = "down";
    static final String[] REASONS = {"not_working", "crashed", "hard_to_use", "unit_issues"};

    private FeedbackRule() {
    }

    /** Whether version is one of the Store's, however it was installed; store: the version there now, null for a package
     *  it does not have. A newer one is a build that was never published. */
    static boolean inStore(String version, String store) {
        return store != null && store.length() > 0 && UpdateRule.compare(version, store) <= 0;
    }

    static final class Item {
        String key, id, name, version, rating, reason = "", comment = "";
        long at;
    }

    static final class State {
        boolean enabled = true;
        Map<String, String> given = new LinkedHashMap<String, String>(); // id -> last reviewed version
        List<Item> pending = new ArrayList<Item>();
        /** Not asked about again, in any version, until they are uninstalled. */
        Set<String> dismissed = new LinkedHashSet<String>();
        /** The bar over the packages was closed: it never comes back. */
        boolean barClosed;

        boolean canReview(String id, String version) {
            if (!enabled) return false;
            if (id == null || id.length() == 0 || version == null || version.length() == 0) return false;
            String seen = given.get(id);
            return seen == null || UpdateRule.compare(version, seen) > 0;
        }

        boolean eligible(String id, String version, boolean damaged, long installedAt, long now) {
            return canReview(id, version) && !dismissed.contains(id) && !damaged
                    && UpdateRule.clockSane(now) && UpdateRule.clockSane(installedAt)
                    && installedAt > 0 && now >= installedAt && now - installedAt >= WAIT_MS;
        }

        Item give(String id, String name, String version, String rating, String reason,
                String comment, long now) {
            if (!enabled) return null;
            if (id == null || id.length() == 0 || version == null || version.length() == 0) return null;
            if (!UP.equals(rating) && !DOWN.equals(rating)) return null;
            String r = knownReason(reason);
            String c = limit(comment == null ? "" : comment.trim(), MAX_CUSTOM);

            String seen = given.get(id);
            if (seen != null && UpdateRule.compare(version, seen) <= 0) return null;

            Item it = new Item();
            it.key = UUID.randomUUID().toString();
            it.id = id;
            it.name = name == null ? "" : name;
            it.version = version;
            it.rating = rating;
            it.reason = r;
            it.comment = c;
            it.at = now;
            pending.add(it);
            given.put(id, version);
            return it;
        }

        void sent(String key) {
            if (key == null) return;
            for (int i = pending.size() - 1; i >= 0; i--) {
                if (key.equals(pending.get(i).key)) pending.remove(i);
            }
        }

        /** What is installed now: one that is gone may be asked about when it is installed again. */
        boolean installed(Collection<String> ids) {
            return dismissed.retainAll(ids);
        }

        int pendingCount() {
            return pending.size();
        }

        void erase() {
            given.clear();
            pending.clear();
            dismissed.clear();
        }

        String encode() {
            StringBuilder sb = new StringBuilder();
            sb.append("v1\n");
            sb.append(enabled ? "enabled=1\n" : "enabled=0\n");
            if (barClosed) sb.append("bar=0\n");
            for (String id : dismissed) sb.append("d=").append(esc(id)).append('\n');
            for (Map.Entry<String, String> e : given.entrySet()) {
                sb.append("g=").append(esc(e.getKey())).append('\t').append(esc(e.getValue())).append('\n');
            }
            for (int i = 0; i < pending.size(); i++) {
                Item p = pending.get(i);
                sb.append("p=").append(esc(p.key)).append('\t')
                        .append(esc(p.id)).append('\t')
                        .append(esc(p.name)).append('\t')
                        .append(esc(p.version)).append('\t')
                        .append(esc(p.rating)).append('\t')
                        .append(esc(p.reason)).append('\t')
                        .append(esc(p.comment)).append('\t')
                        .append(p.at).append('\n');
            }
            return sb.toString();
        }

        static State decode(String text) {
            State s = new State();
            if (text == null || text.length() == 0) return s;
            String[] lines = text.split("\n", -1);
            if (lines.length == 0 || !"v1".equals(stripCr(lines[0]))) return s;
            for (int i = 1; i < lines.length; i++) {
                String line = stripCr(lines[i]);
                if (line.length() == 0) continue;
                if ("enabled=1".equals(line)) s.enabled = true;
                else if ("enabled=0".equals(line)) s.enabled = false;
                else if ("bar=0".equals(line)) s.barClosed = true;
                else if (line.startsWith("d=")) decodeDismissed(s, line.substring(2));
                else if (line.startsWith("g=")) decodeGiven(s, line.substring(2));
                else if (line.startsWith("p=")) decodeItem(s, line.substring(2));
            }
            return s;
        }
    }

    private static String stripCr(String line) {
        return line.endsWith("\r") ? line.substring(0, line.length() - 1) : line;
    }

    private static void decodeDismissed(State s, String rest) {
        String id = unesc(rest);
        if (id != null && id.length() > 0) s.dismissed.add(id);
    }

    private static void decodeGiven(State s, String rest) {
        String[] f = rest.split("\t", -1);
        if (f.length != 2) return;
        String id = unesc(f[0]), v = unesc(f[1]);
        if (id == null || v == null || id.length() == 0) return;
        s.given.put(id, v);
    }

    private static void decodeItem(State s, String rest) {
        String[] f = rest.split("\t", -1);
        if (f.length != 8) return;
        String[] v = new String[7];
        for (int i = 0; i < 7; i++) {
            v[i] = unesc(f[i]);
            if (v[i] == null) return;
        }
        if (v[0].length() == 0 || v[1].length() == 0 || v[3].length() == 0) return;
        if (!UP.equals(v[4]) && !DOWN.equals(v[4])) return;
        long at;
        try {
            at = Long.parseLong(f[7]);
        } catch (NumberFormatException e) {
            return;
        }
        Item it = new Item();
        it.key = v[0];
        it.id = v[1];
        it.name = v[2];
        it.version = v[3];
        it.rating = v[4];
        it.reason = knownReason(v[5]);
        it.comment = limit(v[6], MAX_CUSTOM);
        it.at = at;
        s.pending.add(it);
    }

    private static String knownReason(String reason) {
        if (reason != null) {
            for (int i = 0; i < REASONS.length; i++) {
                if (REASONS[i].equals(reason)) return reason;
            }
        }
        return "";
    }

    private static String limit(String s, int max) {
        if (s.codePointCount(0, s.length()) <= max) return s;
        return s.substring(0, s.offsetByCodePoints(0, max));
    }

    private static final char[] HEX = "0123456789ABCDEF".toCharArray();

    private static String esc(String s) {
        if (s == null) s = "";
        byte[] b;
        try {
            b = s.getBytes("UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new AssertionError(e);
        }
        StringBuilder sb = new StringBuilder(b.length + 8);
        for (int i = 0; i < b.length; i++) {
            int v = b[i] & 0xFF;
            if (v >= 0x20 && v <= 0x7E && v != '%' && v != '|') {
                sb.append((char) v);
            } else {
                sb.append('%');
                sb.append(HEX[(v >> 4) & 0xF]);
                sb.append(HEX[v & 0xF]);
            }
        }
        return sb.toString();
    }

    private static String unesc(String s) {
        if (s == null) return null;
        ByteArrayOutputStream bos = new ByteArrayOutputStream(s.length());
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '%') {
                if (i + 2 >= s.length()) return null;
                int hi = hex(s.charAt(i + 1)), lo = hex(s.charAt(i + 2));
                if (hi < 0 || lo < 0) return null;
                bos.write((hi << 4) | lo);
                i += 3;
                continue;
            }
            int cp = s.codePointAt(i);
            int n = Character.charCount(cp);
            if (cp < 0x80) {
                bos.write(cp);
            } else {
                byte[] b;
                try {
                    b = new String(Character.toChars(cp)).getBytes("UTF-8");
                } catch (UnsupportedEncodingException e) {
                    throw new AssertionError(e);
                }
                bos.write(b, 0, b.length);
            }
            i += n;
        }
        try {
            return new String(bos.toByteArray(), "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new AssertionError(e);
        }
    }

    private static int hex(char c) {
        if (c >= '0' && c <= '9') return c - '0';
        if (c >= 'A' && c <= 'F') return c - 'A' + 10;
        if (c >= 'a' && c <= 'f') return c - 'a' + 10;
        return -1;
    }
}
