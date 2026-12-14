package porter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Port of matcher.py: learn the ref -> target obfuscation map. Member keys are "class\0name+sig". */
final class Learn {
    static final Pattern TOK = Pattern.compile(Names.MREF_RE + "|(" + Names.DESC_RE + ")");
    static final Pattern RID = Pattern.compile("(?<![A-Za-z0-9_])0x7f[0-9a-f]{6}(?![A-Za-z0-9_])");

    static boolean obfCls(String d) {
        int end = d.length() - 1, i = end;
        while (i > 1 && d.charAt(i - 1) != '/' && d.charAt(i - 1) != '$')
            i--;
        // shortcut: ProGuard names here are 1-2 chars; widen if a build ever uses 3-char names
        return end - i <= 2;
    }

    static boolean obfMem(String n) {
        return n.length() <= 2;
    }

    final Map<String, Smali.Cls> A, T;
    final Map<String, String> cmap = new LinkedHashMap<String, String>();
    final Map<String, String> mmap = new LinkedHashMap<String, String>();
    int bad;
    final Set<String> done = new HashSet<String>();
    /** ref classes whose members are all done: round() has nothing left to do there (done and cmap only grow) */
    private final Set<String> finished = new HashSet<String>();
    Map<String, String> rc = new HashMap<String, String>();
    Set<String> rm = new HashSet<String>();

    Learn(Map<String, Smali.Cls> A, Map<String, Smali.Cls> T) {
        this.A = A;
        this.T = T;
        for (String c : A.keySet())
            if (!obfCls(c) && T.containsKey(c))
                cmap.put(c, c);
    }

    /**
     * Ref classes whose text is byte-identical in the target (same path): mapped to themselves up front, members
     * included, and their bodies unified once so the names they reference still propagate. On 13 builds x 6 apps
     * Learn never mapped such a class, or one of its members, anywhere else.
     */
    void seed(Set<String> samePaths) {
        for (Smali.Cls c : A.values()) {
            if (!samePaths.contains(c.path) || !T.containsKey(c.name))
                continue;
            cmap.put(c.name, c.name);
            for (Map.Entry<String, List<String>> e : c.members().entrySet()) {
                String k = mk(c.name, e.getKey());
                mmap.put(k, Smali.name0(e.getKey()));
                done.add(k);
                unify(tail(e.getValue()), tail(e.getValue()));
            }
        }
    }

    static String mk(String c, String s) {
        return c + "\0" + s;
    }

    // --- abstraction ---
    String cls(String d, boolean a) {
        if (a) {
            String v = cmap.get(d);
            if (v != null)
                return v;
            return A.containsKey(d) && (obfCls(d) || !T.containsKey(d)) ? "L#;" : d;
        }
        if (rc.containsKey(d))
            return d;
        return T.containsKey(d) && (obfCls(d) || !A.containsKey(d)) ? "L#;" : d; // one-side name: renamed (V016 b/i -> util/NaviConfig)
    }

    /** sig cut at its descriptors: even indexes literal, odd indexes descriptors */
    private final Map<String, String[]> sigCut = new HashMap<String, String[]>();

    String sig(String sig, boolean a) {
        if (sig.indexOf(';') < 0)
            return sig;
        String[] c = sigCut.get(sig);
        if (c == null) {
            List<String> l = new ArrayList<String>();
            Matcher m = Names.DESC.matcher(sig);
            int last = 0;
            while (m.find()) {
                l.add(sig.substring(last, m.start()));
                l.add(m.group());
                last = m.end();
            }
            l.add(sig.substring(last));
            sigCut.put(sig, c = l.toArray(new String[0]));
        }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < c.length; i++)
            b.append(i % 2 == 0 ? c[i] : cls(c[i], a));
        return b.toString();
    }

    String mem(String c, String n, String sig, boolean a) {
        if (a) {
            String t = mmap.get(mk(c, n + sig));
            if (t == null) {
                String d = decl(A, c, n + sig);
                t = d != null ? mmap.get(mk(d, n + sig)) : null;
            }
            return t != null ? t : obfMem(n) ? "#" : n;
        }
        return rm.contains(mk(c, n + sig)) || !obfMem(n) ? n : "#";
    }

    static String decl(Map<String, Smali.Cls> tree, String c, String key) {
        while (c != null && tree.containsKey(c)) {
            Smali.Cls cl = tree.get(c);
            if (cl.methods().containsKey(key) || cl.fields().containsKey(key))
                return c;
            c = cl.sup;
        }
        return null;
    }

    String abstractDef(String line, boolean a, String cdef) {
        String[] d = Names.defSplit(line);
        Matcher m = Smali.NAME.matcher(d[1]);
        m.matches();
        return d[0] + " " + mem(cdef, m.group(1), m.group(2), a) + sig(m.group(2), a);
    }

    /** a shaped line cut at its TOK matches: lit[0] tok[0] lit[1] ... ; tok = {desc} or {class, name, sig} */
    static final class Pre {
        final String[] lit;
        final String[][] tok;

        Pre(String[] lit, String[][] tok) {
            this.lit = lit;
            this.tok = tok;
        }
    }

    private final Map<String, Pre> pre = new HashMap<String, Pre>();

    private Pre pre(String line) {
        Pre p = pre.get(line);
        if (p != null)
            return p;
        String s = Smali.shape(line);
        List<String> lit = new ArrayList<String>();
        List<String[]> tok = new ArrayList<String[]>();
        int last = 0;
        if (s.indexOf(';') >= 0) { // both TOK alternatives end in ';'
            Matcher m = TOK.matcher(s);
            while (m.find()) {
                lit.add(s.substring(last, m.start()));
                tok.add(m.group(4) != null ? new String[] {m.group(4)} : new String[] {m.group(1), m.group(2), m.group(3)});
                last = m.end();
            }
        }
        lit.add(s.substring(last));
        p = new Pre(lit.toArray(new String[0]), tok.toArray(new String[0][]));
        pre.put(line, p);
        return p;
    }

    /** TOK.sub then RID.sub, as matcher.abstract() does, from the cached cut */
    String abstractLine(String line, boolean a) {
        Pre p = pre(line);
        String s;
        if (p.tok.length == 0)
            s = p.lit[0];
        else {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < p.tok.length; i++) {
                String[] t = p.tok[i];
                b.append(p.lit[i]);
                if (t.length == 1)
                    b.append(cls(t[0], a));
                else
                    b.append(cls(t[0], a)).append("->").append(mem(t[0], t[1], t[2], a)).append(sig(t[2], a));
            }
            s = b.append(p.lit[p.tok.length]).toString();
        }
        return s.indexOf("0x7f") < 0 ? s : RID.matcher(s).replaceAll("0x#R");
    }

    /** member bodies never change while matching, so canon() is computed once per body */
    private final Map<List<String>, List<String>> canonMemo = new java.util.IdentityHashMap<List<String>, List<String>>();

    List<String> canon(List<String> lines) {
        List<String> c = canonMemo.get(lines);
        if (c == null)
            canonMemo.put(lines, c = Smali.canon(lines));
        return c;
    }

    List<String> fp(Smali.Cls cl, List<String> lines, boolean a) {
        List<String> c = canon(lines);
        List<String> out = new ArrayList<String>(c.size());
        out.add(abstractDef(c.get(0), a, cl.name));
        for (String l : c.subList(1, c.size()))
            out.add(abstractLine(l, a));
        return out;
    }

    /** TOK.findall: 4 groups, "" when unmatched */
    static List<String[]> findall(String s) {
        List<String[]> out = new ArrayList<String[]>();
        Matcher m = TOK.matcher(s);
        while (m.find()) {
            String[] g = new String[4];
            for (int i = 0; i < 4; i++)
                g[i] = m.group(i + 1) == null ? "" : m.group(i + 1);
            out.add(g);
        }
        return out;
    }

    static List<String> descs(String s) {
        List<String> out = new ArrayList<String>();
        Matcher m = Names.DESC.matcher(s);
        while (m.find())
            out.add(m.group());
        return out;
    }

    // --- unification ---
    boolean unify(List<String> al, List<String> tl) {
        Map<String, String> newC = new LinkedHashMap<String, String>(), newM = new LinkedHashMap<String, String>();
        for (int li = 0; li < Math.min(al.size(), tl.size()); li++) {
            List<String[]> ta = findall(al.get(li)), tt = findall(tl.get(li));
            if (ta.size() != tt.size())
                return false;
            for (int q = 0; q < ta.size(); q++) {
                String[] x = ta.get(q), y = tt.get(q);
                List<String[]> pairs = new ArrayList<String[]>();
                if (!x[3].isEmpty())
                    pairs.add(new String[] {x[3], y[3]});
                else {
                    pairs.add(new String[] {x[0], y[0]});
                    List<String> dx = descs(x[2]), dy = descs(y[2]);
                    for (int i = 0; i < Math.min(dx.size(), dy.size()); i++)
                        pairs.add(new String[] {dx.get(i), dy.get(i)});
                    String k = mk(x[0], x[1] + x[2]);
                    String have = mmap.containsKey(k) ? mmap.get(k) : newM.containsKey(k) ? newM.get(k) : y[1];
                    if (!have.equals(y[1]))
                        return false;
                    if (A.containsKey(x[0]))
                        newM.put(k, y[1]);
                }
                for (String[] pr : pairs) {
                    String ca = pr[0], ct = pr[1];
                    if (A.containsKey(ca)) {
                        String have = cmap.containsKey(ca) ? cmap.get(ca) : newC.containsKey(ca) ? newC.get(ca) : ct;
                        if (!have.equals(ct))
                            return false;
                    }
                    if (A.containsKey(ca) && T.containsKey(ct))
                        newC.put(ca, ct);
                }
            }
        }
        for (Map.Entry<String, String> e : newC.entrySet())
            if (rc.containsKey(e.getValue()) && !rc.get(e.getValue()).equals(e.getKey()))
                return false;
        cmap.putAll(newC);
        mmap.putAll(newM);
        return true;
    }

    private void reverse() {
        rc = new HashMap<String, String>();
        for (Map.Entry<String, String> e : cmap.entrySet())
            rc.put(e.getValue(), e.getKey());
    }

    private String tkey(String s, String n) {
        String name = Smali.name0(s);
        return n + Names.sig(s.substring(name.length()), cmap);
    }

    /** target members already taken: "tclass\0name+sig" of every mapped member */
    private Set<String> claims() {
        Set<String> s = new HashSet<String>();
        for (Map.Entry<String, String> e : mmap.entrySet()) {
            String[] cs = e.getKey().split("\0", -1);
            s.add(mk(Names.get(cmap, cs[0]), tkey(cs[1], e.getValue())));
        }
        return s;
    }

    int round() {
        reverse();
        rm = claims();
        int gained = 0;
        for (Map.Entry<String, String> ce : new ArrayList<Map.Entry<String, String>>(copy(cmap).entrySet())) {
            String ca = ce.getKey(), ct = ce.getValue();
            if (finished.contains(ca) || only != null && !only.contains(ca))
                continue;
            Smali.Cls ac = A.get(ca), tc = T.get(ct);
            Map<List<String>, List<String>> tfp = null;
            Map<List<String>, Integer> tfpN = null;
            Map<String, List<String>> tall = tc.members();
            boolean all = true;
            for (Map.Entry<String, List<String>> ae : ac.members().entrySet()) {
                String k = ae.getKey();
                List<String> v = ae.getValue();
                if (done.contains(mk(ca, k)))
                    continue;
                all = false;
                List<String> fa = fp(ac, v, true);
                if (mmap.containsKey(mk(ca, k))) { // named from a call site; its body still has names to give
                    String tk = tkey(k, mmap.get(mk(ca, k)));
                    if (tall.containsKey(tk) && fp(tc, tall.get(tk), false).equals(fa)) {
                        done.add(mk(ca, k));
                        if (unify(tail(v), tail(tall.get(tk))))
                            gained++;
                        else
                            bad++;
                    }
                    continue;
                }
                if (tfpN == null) { // the target table, built on first use: rm is fixed for the round
                    tfp = new HashMap<List<String>, List<String>>();
                    tfpN = new HashMap<List<String>, Integer>();
                    for (Map.Entry<String, List<String>> te : tall.entrySet()) {
                        if (rm.contains(mk(ct, te.getKey())))
                            continue;
                        List<String> f = fp(tc, te.getValue(), false);
                        Integer n = tfpN.get(f);
                        tfpN.put(f, n == null ? 1 : n + 1);
                        if (n == null)
                            tfp.put(f, java.util.Arrays.asList(te.getKey()));
                    }
                }
                Integer hits = tfpN.get(fa);
                if (hits != null && hits == 1) {
                    done.add(mk(ca, k));
                    String tk = tfp.get(fa).get(0);
                    mmap.put(mk(ca, k), Smali.name0(tk));
                    if (unify(tail(v), tail(tall.get(tk)))) {
                        byBody.put(mk(ca, k), tk);
                        if (fa.toString().contains("L#;") || fa.toString().contains("->#"))
                            blind.add(mk(ca, k));
                        gained++;
                    } else {
                        mmap.remove(mk(ca, k));
                        bad++;
                    }
                }
            }
            if (all)
                finished.add(ca);
        }
        return gained;
    }

    private static Map<String, String> copy(Map<String, String> m) {
        return new LinkedHashMap<String, String>(m);
    }

    private List<String> tail(List<String> lines) {
        List<String> c = canon(lines);
        return c.subList(1, c.size());
    }

    private Map<List<String>, Integer> prof(Smali.Cls cl, boolean a) {
        Map<List<String>, Integer> m = new HashMap<List<String>, Integer>();
        for (List<String> v : cl.members().values()) {
            List<String> f = fp(cl, v, a);
            List<String> k = new ArrayList<String>(f.subList(1, f.size()));
            Integer n = m.get(k);
            m.put(k, n == null ? 1 : n + 1);
        }
        return m;
    }

    private static String pkg(String c) {
        int i = c.lastIndexOf('/');
        return i < 0 ? c : c.substring(0, i);
    }

    int bySimilarity() {
        Set<String> mappedT = new HashSet<String>(cmap.values());
        reverse();
        List<String> ua = new ArrayList<String>(), ut = new ArrayList<String>();
        for (String c : A.keySet())
            if (!cmap.containsKey(c) && (only == null || whole.contains(pkg(c))))
                ua.add(c);
        for (String c : T.keySet())
            if (!mappedT.contains(c) && (only == null || whole.contains(pkg(c))))
                ut.add(c);
        Map<String, Map<List<String>, Integer>> tp = new HashMap<String, Map<List<String>, Integer>>();
        Map<String, Integer> tsum = new HashMap<String, Integer>();
        for (String c : ut) {
            Map<List<String>, Integer> p = prof(T.get(c), false);
            tp.put(c, p);
            tsum.put(c, sum(p));
        }
        Map<String, String> best = new LinkedHashMap<String, String>();
        for (String ca : ua) {
            Map<List<String>, Integer> pa = prof(A.get(ca), true);
            int asum = sum(pa);
            String pk = pkg(ca);
            double top = -1, second = -1;
            String topC = null;
            int cands = 0;
            for (String ct : ut) {
                if (!pkg(ct).equals(pk))
                    continue;
                Map<List<String>, Integer> pt = tp.get(ct);
                int inter = 0;
                Map<List<String>, Integer> small = pa.size() <= pt.size() ? pa : pt, big = small == pa ? pt : pa;
                for (Map.Entry<List<String>, Integer> e : small.entrySet()) {
                    Integer o = big.get(e.getKey());
                    if (o != null)
                        inter += Math.min(o, e.getValue());
                }
                int union = asum + tsum.get(ct) - inter;
                double sc = (double) inter / (union == 0 ? 1 : union);
                cands++;
                // sc.sort(reverse=True) on (score, name): ties go to the larger name
                if (sc > top || (sc == top && ct.compareTo(topC) > 0)) {
                    second = top;
                    top = sc;
                    topC = ct;
                } else if (sc > second)
                    second = sc;
            }
            if (cands > 0 && top >= 0.5 && (cands == 1 || second < top))
                best.put(ca, topC);
        }
        Map<String, Integer> claimed = new HashMap<String, Integer>();
        for (String ct : best.values()) {
            Integer n = claimed.get(ct);
            claimed.put(ct, n == null ? 1 : n + 1);
        }
        int n = 0;
        for (Map.Entry<String, String> e : best.entrySet())
            if (claimed.get(e.getValue()) == 1) {
                cmap.put(e.getKey(), e.getValue());
                n++;
            }
        return n;
    }

    private static int sum(Map<List<String>, Integer> m) {
        int s = 0;
        for (int v : m.values())
            s += v;
        return s;
    }

    /** the ref classes runFor() looks at (null: all of them), and the packages it compares whole */
    private Set<String> only;
    private final Set<String> whole = new HashSet<String>();
    /** members paired by their body alone -> the target member; of those, the ones a caller has to confirm -> its name */
    private final Map<String, String> byBody = new HashMap<String, String>(), held = new LinkedHashMap<String, String>();
    private final Set<String> asked = new HashSet<String>();
    /** of byBody, the members whose body read other short names it did not know yet: the pairs it taught came with it */
    private final Set<String> blind = new HashSet<String>();

    /**
     * run() for the names in need (Fp.need) alone. It compares their own classes and, while a short name is still open,
     * paired classes that mention it (texts: the ref texts), a few at a time and the shortest first: one use that did not
     * change settles a name. A name no mention settles may share its body with another member of its class, so then those
     * are looked for too, and last its package is compared whole, as bySimilarity() only pairs within one. A name is open
     * again when only its body told it and another member could be meant (doubt()). False when names stay open all the
     * same, or most of the app was needed.
     */
    boolean runFor(Set<String> need, final Map<String, String> texts) {
        if (only == null)
            only = new HashSet<String>();
        Set<String> want = new java.util.LinkedHashSet<String>(need);
        for (String x : need)
            only.add(owner(x));
        for (int few = 8; ; few *= 2) {
            int gained = round();
            if (open(need).isEmpty()) {
                List<String> back = doubt(need);
                if (back.isEmpty())
                    return true;
                // the pairs a doubted body taught stay, and run() may have known them otherwise: compare the whole app
                if (!java.util.Collections.disjoint(back, blind))
                    return false;
            }
            if (gained != 0) {
                few = 4;
                continue;
            }
            List<String> open = open(want), by = new ArrayList<String>();
            int had = only.size();
            for (Map.Entry<String, String> e : texts.entrySet())
                for (int i = 0; i < open.size(); i++)
                    if (e.getValue().contains(open.get(i)) && cmap.containsKey(Tree.name(e.getKey()))
                            && !only.contains(Tree.name(e.getKey()))) {
                        by.add(e.getKey());
                        break;
                    }
            java.util.Collections.sort(by, new java.util.Comparator<String>() {
                public int compare(String a, String b) {
                    return texts.get(a).length() - texts.get(b).length();
                }
            });
            for (String p : by.subList(0, Math.min(few, by.size())))
                only.add(Tree.name(p));
            if (only.size() > A.size() * 3 / 4)
                return false;
            if (only.size() > had)
                continue;
            if (!held.isEmpty()) { // no caller tells: what the bodies say stands, as in run()
                Set<String> claimed = claims();
                for (Map.Entry<String, String> e : held.entrySet())
                    if (!mmap.containsKey(e.getKey())) {
                        if (claimed.contains(mk(Names.get(cmap, owner(e.getKey())), byBody.get(e.getKey()))))
                            return false;
                        mmap.put(e.getKey(), e.getValue());
                    }
                held.clear();
                continue;
            }
            int wanted = want.size();
            Set<String> classes = new HashSet<String>();
            for (String x : open(need))
                classes.add(x.indexOf("->") < 0 ? x : x.substring(0, x.indexOf("->")));
            for (String c : classes)
                for (String k : A.get(c).members().keySet())
                    want.add(mk(c, k));
            if (want.size() > wanted)
                continue;
            for (String c : classes)
                whole.add(pkg(c));
            for (String c : A.keySet())
                if (whole.contains(pkg(c))) {
                    only.add(c);
                    want.add(c);
                }
            if (only.size() == had && bySimilarity() == 0)
                return false;
        }
    }

    /**
     * Takes back the short names in need that only a body told, where the target class has another free member of that
     * signature (class names aside: they may be the ones the body paired wrong) with a body no free ref member has: the
     * one meant may have a new body here, and the one paired the body it used to have. Returns the ones taken back.
     */
    private List<String> doubt(Set<String> need) {
        Map<String, Set<String>> odd = new HashMap<String, Set<String>>();
        List<String> back = new ArrayList<String>();
        reverse();
        rm = claims();
        for (String x : need) {
            String n = byBody.containsKey(x) && asked.add(x) ? mmap.get(x) : null, c = owner(x);
            if (n == null || !obfMem(n))
                continue;
            if (!odd.containsKey(c))
                odd.put(c, odd(A.get(c), T.get(cmap.get(c))));
            if (odd.get(c).contains(anyCls(byBody.get(x).substring(n.length()))))
                back.add(x);
        }
        for (String x : back)
            held.put(x, mmap.remove(x));
        return back;
    }

    private static String anyCls(String sig) {
        return sig.replaceAll("L[^;]*;", "L;");
    }

    /** the signatures of tc's free short-named members whose body no free member of ac has */
    private Set<String> odd(Smali.Cls ac, Smali.Cls tc) {
        List<List<String>> free = new ArrayList<List<String>>();
        for (Map.Entry<String, List<String>> e : ac.members().entrySet())
            if (!mmap.containsKey(mk(ac.name, e.getKey())))
                free.add(fp(ac, e.getValue(), true));
        Set<String> out = new HashSet<String>();
        for (Map.Entry<String, List<String>> e : tc.members().entrySet()) {
            String n = Smali.name0(e.getKey());
            if (obfMem(n) && !rm.contains(mk(tc.name, e.getKey())) && !free.remove(fp(tc, e.getValue(), false)))
                out.add(anyCls(e.getKey().substring(n.length())));
        }
        return out;
    }

    private static String owner(String x) {
        int i = x.indexOf('\0');
        return i < 0 ? x : x.substring(0, i);
    }

    /** the short names in need that are not paired yet, as code writes them */
    private List<String> open(Set<String> need) {
        List<String> out = new ArrayList<String>();
        for (String x : need) {
            int i = x.indexOf('\0');
            if (i < 0 ? obfCls(x) && !cmap.containsKey(x) : obfMem(Smali.name0(x.substring(i + 1))) && !mmap.containsKey(x))
                out.add(x.replace("\0", "->"));
        }
        return out;
    }

    void run() {
        while (true) {
            while (round() != 0) {
            }
            if (bySimilarity() == 0)
                return;
        }
    }

    /**
     * Name hints a package ships (overrides/<app>/*.names, saveNames' format) for pairs Learn cannot find, such
     * as a member renamed on one build whose body changed too. Called after run(). overrides/<app> goes to every
     * build, so a hint only fills a gap: a class hint needs its ref class unpaired and its target class free; a
     * member hint needs the member unpaired, its own name+sig missing from the paired target class (the port would
     * say "method missing in target"), and the hinted target member present and free. Hinted pairs are not
     * unified, since their bodies may differ; run() again spreads names through exact pairs. Returns how many were
     * applied and adds each other hint, with why, to skipped.
     */
    int hints(Map<String, String> cls, Map<String, String> mem, List<String> skipped) {
        int n = 0;
        Set<String> tcls = new HashSet<String>(cmap.values());
        for (Map.Entry<String, String> e : cls.entrySet()) {
            String a = e.getKey(), t = e.getValue();
            String why = !A.containsKey(a) ? "no such ref class"
                    : !T.containsKey(t) ? "no such target class"
                    : cmap.containsKey(a) ? "already paired with " + cmap.get(a)
                    : tcls.contains(t) ? "target already paired" : null;
            if (why != null) {
                skipped.add("C " + a + " " + t + ": " + why);
                continue;
            }
            cmap.put(a, t);
            tcls.add(t);
            n++;
        }
        Set<String> claimed = claims();
        for (Map.Entry<String, String> e : mem.entrySet()) {
            String key = e.getKey(), t = e.getValue();
            int i = key.indexOf("->");
            String c = i < 0 ? "" : key.substring(0, i), k = i < 0 ? "" : key.substring(i + 2);
            Smali.Cls ac = A.get(c);
            String tc = cmap.get(c), why = null, tk = null;
            Smali.Cls tcl = tc == null ? null : T.get(tc);
            if (ac == null || !ac.members().containsKey(k))
                why = "no such ref member";
            else if (mmap.containsKey(mk(c, k)))
                why = "already paired with " + mmap.get(mk(c, k));
            else if (tcl == null)
                why = "ref class not paired";
            else if (tcl.members().containsKey(tkey(k, Smali.name0(k))))
                why = "the target has " + Smali.name0(k) + " itself";
            else if (!tcl.members().containsKey(tk = tkey(k, t)))
                why = "no such target member";
            else if (claimed.contains(mk(tc, tk)))
                why = "target already paired";
            if (why != null) {
                skipped.add("M " + key + " " + t + ": " + why);
                continue;
            }
            mmap.put(mk(c, k), t);
            done.add(mk(c, k));
            claimed.add(mk(tc, tk));
            n++;
        }
        return n;
    }

    /** learn(): {"cls": {...}, "mem": {...}} with sorted keys, as names.json is written */
    Map<String, Object> names() {
        Map<String, String> c = new TreeMap<String, String>(), m = new TreeMap<String, String>();
        for (Map.Entry<String, String> e : cmap.entrySet())
            if (!e.getKey().equals(e.getValue()))
                c.put(e.getKey(), e.getValue());
        for (Map.Entry<String, String> e : mmap.entrySet()) {
            String[] cs = e.getKey().split("\0", -1);
            if (!Smali.name0(cs[1]).equals(e.getValue()))
                m.put(cs[0] + "->" + cs[1], e.getValue());
        }
        Map<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("cls", c);
        out.put("mem", m);
        return out;
    }

    /** cls / mem in the matcher's own insertion order, which is what port() and refcheck see */
    Map<String, String> clsMap() {
        Map<String, String> c = new LinkedHashMap<String, String>();
        for (Map.Entry<String, String> e : cmap.entrySet())
            if (!e.getKey().equals(e.getValue()))
                c.put(e.getKey(), e.getValue());
        return c;
    }

    Map<String, String> memMap() {
        Map<String, String> m = new LinkedHashMap<String, String>();
        for (Map.Entry<String, String> e : mmap.entrySet()) {
            String[] cs = e.getKey().split("\0", -1);
            if (!Smali.name0(cs[1]).equals(e.getValue()))
                m.put(cs[0] + "->" + cs[1], e.getValue());
        }
        return m;
    }
}
