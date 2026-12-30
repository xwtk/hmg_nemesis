package porter;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Port of port.py's Names: ref <-> target names. Member keys are "class\0name\0sig". */
final class Names {
    // ASCII spellings of Python's \w, \s and \b (Dalvik's ICU regex differs from both on the rest)
    static final String DESC_RE = "L[A-Za-z0-9_/$\\-]+;";
    static final String MREF_RE = "(" + DESC_RE + ")->([A-Za-z0-9_$\\-<>]+)([:(][^\\s\\x1c-\\x1f,}]*)";
    static final Pattern DESC = Pattern.compile(DESC_RE);
    static final Pattern MREF = Pattern.compile(MREF_RE);
    static final Pattern TOK = Pattern.compile(MREF_RE + "|(" + DESC_RE + ")|(?<![A-Za-z0-9_])(0x7f[0-9a-f]{6})(?![A-Za-z0-9_])");

    Map<String, String> cls, rcls;
    final Map<String, String> mem = new LinkedHashMap<String, String>(), rmem = new LinkedHashMap<String, String>();
    Map<String, String> asup = new HashMap<String, String>(), tsup = new HashMap<String, String>();
    final Map<String, String> res, rres = new LinkedHashMap<String, String>();
    final Set<String> missingRes = new HashSet<String>();
    /** "0x7fTT" of each resource type the ref APK has: a 0x7f constant of another type is a plain number */
    private final Set<String> resTypes = new HashSet<String>();

    static String key(String c, String n, String sig) {
        return c + "\0" + n + "\0" + sig;
    }

    /** Names(cls, mem, res=res); res is every ref id, to "" when the target has no counterpart.
     *  Like Python's `cls or {}`, a non-empty cls map is shared, not copied. */
    Names(Map<String, String> cls, Map<String, String> memIn, Map<String, String> res) {
        this.cls = cls != null && !cls.isEmpty() ? cls : new LinkedHashMap<String, String>();
        this.res = res != null && !res.isEmpty() ? res : new LinkedHashMap<String, String>();
        for (Map.Entry<String, String> e : this.res.entrySet()) {
            resTypes.add(e.getKey().substring(0, 6));
            if (e.getValue().length() > 0)
                rres.put(e.getValue(), e.getKey());
        }
        if (memIn != null)
            for (Map.Entry<String, String> e : memIn.entrySet()) {
                String k = e.getKey();
                int at = k.indexOf("->");
                if (at < 0 || k.indexOf("->", at + 2) >= 0)
                    throw new IllegalArgumentException("bad member key " + k);
                String c = k.substring(0, at);
                Matcher m = Smali.NAME.matcher(k.substring(at + 2));
                if (!m.matches())
                    throw new IllegalArgumentException("bad member key " + k);
                mem.put(key(c, m.group(1), m.group(2)), e.getValue());
            }
        rcls = new LinkedHashMap<String, String>();
        for (Map.Entry<String, String> e : this.cls.entrySet())
            rcls.put(e.getValue(), e.getKey());
        for (Map.Entry<String, String> e : mem.entrySet()) {
            String[] p = e.getKey().split("\0", -1);
            rmem.put(key(get(this.cls, p[0]), e.getValue(), sig(p[2], this.cls)), p[1]);
        }
    }

    static String get(Map<String, String> m, String k) {
        String v = m.get(k);
        return v == null ? k : v;
    }

    static String sig(String sig, final Map<String, String> cmap) {
        if (sig.indexOf(';') < 0)
            return sig;
        return Py.sub(DESC, sig, new Py.Rep() {
            public String rep(Matcher m) {
                return get(cmap, m.group());
            }
        });
    }

    private static String look(Map<String, String> table, Map<String, String> sup, String c, String n, String sig) {
        while (c != null) {
            String v = table.get(key(c, n, sig));
            if (v != null)
                return v;
            c = sup.get(c);
        }
        return n;
    }

    private String tr(String line, final Map<String, String> cmap, final Map<String, String> table,
            final Map<String, String> sup, final Map<String, String> rs) {
        if (cls.isEmpty() && mem.isEmpty() && res.isEmpty())
            return line;
        return Py.sub(TOK, line, new Py.Rep() {
            public String rep(Matcher m) {
                if (m.group(5) != null) {
                    String id = m.group(5), to = rs.get(id);
                    if (to != null && to.length() > 0)
                        return to;
                    if (rs == res && resTypes.contains(id.substring(0, 6)))
                        missingRes.add(id);
                    return id;
                }
                if (m.group(4) != null)
                    return get(cmap, m.group(4));
                String c = m.group(1), n = m.group(2), s = m.group(3);
                return get(cmap, c) + "->" + look(table, sup, c, n, s) + sig(s, cmap);
            }
        });
    }

    /** const/high16 holds the top half of a number: an id whose other half is not zero needs a plain const */
    static final Pattern HIGH16 = Pattern.compile("\\s*const/high16 [vp][0-9]+, 0x7f[0-9a-f]{2}(?!0000)[0-9a-f]{4}(?![0-9a-f]).*");

    String toTgt(String line) {
        String t = tr(line, cls, mem, asup, res);
        return t.indexOf("const/high16 ") >= 0 && HIGH16.matcher(t).matches() ? t.replace("const/high16 ", "const ") : t;
    }

    String toRef(String line) {
        return tr(line, rcls, rmem, tsup, rres);
    }

    /** {head, name+sig, rest} of a .method/.field definition line */
    static String[] defSplit(String line) {
        int eq = line.indexOf(" = ");
        String left = eq >= 0 ? line.substring(0, eq) : line;
        int sp = left.lastIndexOf(' ');
        if (sp < 0)
            throw new IllegalArgumentException("not a definition: " + line);
        String head = left.substring(0, sp), s = left.substring(sp + 1);
        return new String[] {head, s, line.substring(head.length() + 1 + s.length())};
    }

    String defToRef(String tcls, String line) {
        if (cls.isEmpty() && mem.isEmpty())
            return line;
        String[] d = defSplit(line);
        Matcher m = Smali.NAME.matcher(d[1]);
        m.matches();
        return d[0] + " " + get(rmem, key(tcls, m.group(1), m.group(2)), m.group(1)) + sig(m.group(2), rcls) + d[2];
    }

    /** target member line (a definition) has a reference member of another name */
    boolean paired(String tcls, String line) {
        Matcher m = Smali.NAME.matcher(defSplit(line)[1]);
        m.matches();
        return rmem.containsKey(key(tcls, m.group(1), m.group(2)));
    }

    /** "method name(sig)" or "field name:type", in the reference's names -> where it is in target class tcls */
    Map<String, Integer> members(Smali.Cls tc, String tcls) {
        Map<String, Integer> at = new HashMap<String, Integer>();
        for (int i = 0; i < tc.segs.size(); i++) {
            Smali.Seg s = tc.segs.get(i);
            if (s.kind.equals("raw"))
                continue;
            String d = defToRef(tcls, s.lines.get(0));
            String k = s.kind + " " + (s.kind.equals("method") ? Smali.msig(d) : Smali.fsig(d));
            if (!at.containsKey(k) || paired(tcls, s.lines.get(0))) // a paired member before one that kept its own name
                at.put(k, i);
        }
        return at;
    }

    String defToTgt(String rc, String line) {
        if (cls.isEmpty() && mem.isEmpty())
            return line;
        String[] d = defSplit(line);
        Matcher m = Smali.NAME.matcher(d[1]);
        m.matches();
        return d[0] + " " + get(mem, key(rc, m.group(1), m.group(2)), m.group(1)) + sig(m.group(2), cls) + d[2];
    }

    private static String get(Map<String, String> m, String k, String dflt) {
        String v = m.get(k);
        return v == null ? dflt : v;
    }

    /** seg_to: first line is a definition, the rest are code */
    List<String> segTo(String cdesc, List<String> lines, boolean ref) {
        return segTo(cdesc, lines, ref, true);
    }

    /** keys false: a packed-switch keeps its other keys as they are, as a fingerprint compares it (RefCheck) */
    List<String> segTo(String cdesc, List<String> lines, boolean ref, boolean keys) {
        List<String> out = new java.util.ArrayList<String>(lines.size());
        out.add(ref ? defToRef(cdesc, lines.get(0)) : defToTgt(cdesc, lines.get(0)));
        for (String l : lines.subList(1, lines.size()))
            out.add(ref ? toRef(l) : toTgt(l));
        if (keys && !res.isEmpty())
            switches(lines, out, ref ? rres : res);
        return out;
    }

    /**
     * A packed-switch's keys are its first key, +1, +2...; tr maps only the first. When the ids it switches on are not
     * numbered alike on the other side, it becomes a sparse-switch with every key mapped (smali sorts them). A key
     * that fills a gap between cases only goes on to the next instruction: it needs no counterpart, and the
     * sparse-switch leaves it out. The other way round the body then differs from stock, as the switch does.
     */
    private void switches(List<String> in, List<String> out, Map<String, String> rs) {
        Set<String> sparse = new HashSet<String>(); // the labels of the payloads made sparse
        for (int i = 1; i < in.size(); i++) {
            String s = in.get(i).indexOf(".packed-switch") < 0 ? "" : code(in.get(i));
            if (!s.startsWith(".packed-switch 0x7f"))
                continue;
            String to0 = rs.get(s.substring(15));
            int end = i + 1;
            while (end < in.size() && !code(in.get(end)).equals(".end packed-switch"))
                end++;
            if (to0 == null || to0.isEmpty() || end == in.size())
                continue;
            Set<String> labels = labels(in, i - 1, -1), gap = gaps(in, labels);
            long k0 = Long.parseLong(s.substring(17), 16), t0 = Long.parseLong(to0.substring(2), 16), k = 0;
            String[] rows = new String[end - i - 1]; // null: a line with no key (blank, a comment)
            boolean apart = false;
            for (int r = 0; r < rows.length; r++)
                for (String l : Py.split(code(in.get(i + 1 + r)))) {
                    String id = "0x" + Long.toHexString(k0 + k), to = rs.get(id), at = "0x" + Long.toHexString(t0 + k);
                    k++;
                    rows[r] = rows[r] == null ? "" : rows[r];
                    if (gap.contains(l))
                        continue;
                    if (to == null || to.isEmpty()) {
                        if (rs == res && resTypes.contains(id.substring(0, 6)))
                            missingRes.add(id);
                        to = id;
                    }
                    apart |= !to.equals(at);
                    rows[r] += (rows[r].isEmpty() ? "" : " ") + to + " -> " + l;
                }
            if (!apart)
                continue;
            out.set(i, lead(in.get(i)) + ".sparse-switch");
            for (int r = 0; r < rows.length; r++)
                if (rows[r] != null)
                    out.set(i + 1 + r, rows[r].isEmpty() ? "" : lead(in.get(i + 1 + r)) + rows[r]);
            out.set(end, lead(in.get(end)) + ".end sparse-switch");
            sparse.addAll(labels);
        }
        for (int j = 1; j < out.size() && !sparse.isEmpty(); j++)
            if (sparse.contains(target(out.get(j))))
                out.set(j, out.get(j).replaceFirst("packed-switch", "sparse-switch"));
    }

    /** the payload label a packed-switch instruction names, however it is spaced; null for any other line */
    private static String target(String l) {
        String c = code(l);
        int k = c.lastIndexOf(',');
        return c.startsWith("packed-switch ") && k > 0 ? Py.strip(c.substring(k + 1)) : null;
    }

    /** the payload's gaps: labels at the instruction after every switch that uses it (its labels given) */
    private static Set<String> gaps(List<String> in, Set<String> payload) {
        Set<String> gap = null;
        for (int j = 1; j < in.size(); j++) {
            if (payload.contains(target(in.get(j)))) {
                Set<String> next = labels(in, j + 1, 1);
                if (gap != null)
                    next.retainAll(gap);
                gap = next;
            }
        }
        return gap == null ? new HashSet<String>() : gap;
    }

    /** the labels from line i on, stepping by step past blank lines, comments and debug lines */
    private static Set<String> labels(List<String> in, int i, int step) {
        Set<String> at = new HashSet<String>();
        for (; i > 0 && i < in.size(); i += step) {
            String c = code(in.get(i));
            if (c.startsWith(":"))
                at.addAll(Py.split(c));
            else if (!c.isEmpty() && !Smali.startsAny(c, Smali.DEBUG))
                break;
        }
        return at;
    }

    /** a line without its comment, its spaces one each; switches, their payloads and labels hold no strings */
    private static String code(String l) {
        int h = l.indexOf('#');
        return Py.join(" ", Py.split(h < 0 ? l : l.substring(0, h)));
    }

    private static String lead(String l) {
        int n = 0;
        while (n < l.length() && Character.isWhitespace(l.charAt(n)))
            n++;
        return l.substring(0, n);
    }
}
