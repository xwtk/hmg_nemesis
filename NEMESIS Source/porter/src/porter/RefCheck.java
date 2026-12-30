package porter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;

/**
 * Port of refcheck.py: every app member the patch references must mean the same in the target.
 *
 * A method whose body comes from an override (overrides/<app>/): its own lines in the patch were not used,
 * so their references are not checked. The override's references are, for existence only: it was written
 * for that build's body.
 * A member that matches only without constants' notes (Smali.CONST_NOTE) means the same.
 * A member that differs is accepted by a <key>.ref in overrides/<app>/ (the pack's or the unit's): someone read
 * it on that build and found it means the same for the patch. key = refHash of its body on that build; only the
 * file's name counts. It is the fix where no override can be: the reference is in code the package adds.
 */
final class RefCheck {
    private RefCheck() {}

    private static List<String> lines(String text) {
        return java.util.Arrays.asList(text.split("\n", -1));
    }

    static List<String> patchLines(Map<String, Smali.Cls> A, Map<String, Smali.Cls> P) {
        return patchLines(A, P, Collections.<String>emptySet());
    }

    /** as above, without the members in skip ("class\0key": methods whose body came from an override) */
    static List<String> patchLines(Map<String, Smali.Cls> A, Map<String, Smali.Cls> P, Set<String> skip) {
        List<String> out = new ArrayList<String>();
        for (Map.Entry<String, Smali.Cls> e : P.entrySet()) {
            Smali.Cls ac = A.get(e.getKey());
            if (ac == null) {
                out.addAll(lines(e.getValue().text()));
                continue;
            }
            Map<String, List<String>> am = ac.members();
            for (Map.Entry<String, List<String>> m : e.getValue().members().entrySet()) {
                if (skip.contains(e.getKey() + "\0" + m.getKey()))
                    continue;
                List<String> stock = am.get(m.getKey());
                if (stock == null)
                    out.addAll(m.getValue());
                else if (!Smali.canon(stock).equals(Smali.canon(m.getValue())))
                    out.addAll(changed(stock, m.getValue()));
            }
        }
        return out;
    }

    /**
     * The lines of an edited member that stock does not have (by shape, counted). A line stock already has
     * makes the same reference on the target, whose body the port requires to match stock or an override,
     * so only what the patch wrote needs the target's members to match (#115: DiPO cW() on CEEV.SGP).
     */
    static List<String> changed(List<String> stock, List<String> patched) {
        Map<String, Integer> left = new java.util.HashMap<String, Integer>();
        for (String l : Smali.shapeAll(Smali.canon(stock)))
            left.put(l, left.containsKey(l) ? left.get(l) + 1 : 1);
        List<String> out = new ArrayList<String>();
        for (String l : Smali.canon(patched)) {
            Integer n = left.get(Smali.shape(l));
            if (n != null && n > 0)
                left.put(Smali.shape(l), n - 1);
            else
                out.add(l);
        }
        return out;
    }

    /** the key of a target member for a <key>.ref: its shape without constants' notes (member: full text, its names) */
    static String refHash(List<String> member) {
        return Py.sha1hex(Py.join("\n", Smali.shapeAll(Smali.canon(Smali.noNotes(member))))).substring(0, 16);
    }

    /** the keys of a dir's *.ref files */
    static Set<String> loadAccepted(java.io.File dir) {
        Set<String> s = new java.util.HashSet<String>();
        String[] names = dir.list();
        if (names != null)
            for (String n : names)
                if (n.endsWith(".ref"))
                    s.add(n.substring(0, n.length() - 4));
        return s;
    }

    /**
     * What in the patch references member ck ("decl\0key"): "class\0key" of a changed method (by its changed
     * lines), or "+class\0key" of code the patch adds (a new class, an added member), which no override can replace
     */
    static List<String> referrers(Map<String, Smali.Cls> A, Map<String, Smali.Cls> P, String ck) {
        List<String> out = new ArrayList<String>();
        for (Map.Entry<String, Smali.Cls> e : P.entrySet()) {
            Smali.Cls ac = A.get(e.getKey());
            if (ac == null) {
                if (refers(A, lines(e.getValue().text()), ck))
                    out.add("+" + e.getKey() + "\0");
                continue;
            }
            Map<String, List<String>> am = ac.members();
            for (Map.Entry<String, List<String>> m : e.getValue().members().entrySet()) {
                List<String> stock = am.get(m.getKey());
                if (stock == null) {
                    if (refers(A, m.getValue(), ck))
                        out.add("+" + e.getKey() + "\0" + m.getKey());
                } else if (!Smali.canon(stock).equals(Smali.canon(m.getValue())) && refers(A, changed(stock, m.getValue()), ck))
                    out.add((m.getValue().get(0).startsWith(".method") ? "" : "+") + e.getKey() + "\0" + m.getKey());
            }
        }
        return out;
    }

    private static boolean refers(Map<String, Smali.Cls> A, List<String> lines, String ck) {
        Set<String> mems = new TreeSet<String>(), classes = new TreeSet<String>();
        refs(A, lines, mems, classes);
        return mems.contains(ck);
    }

    /**
     * Override templates for the members the patch references that differ or are missing on this build: for
     * each merged method that references one, its body as the port merged it, under its key. As an override
     * it is used as is and only its references' existence is checked, so it is the fix once someone has read
     * the member's body on this build (in the template) and found it means the same for the patch.
     * fpDelta: the pack's delta for a fingerprint pack, else null (P is the patched tree).
     */
    static void templates(Port.Result r, List<String> bad, Map<String, Smali.Cls> A, Map<String, Smali.Cls> P, Fp.Delta fpDelta,
            Map<String, Smali.Cls> T, Names names) {
        for (String b : bad) {
            boolean differs = b.endsWith(" differs");
            if (!differs && !b.endsWith(" missing"))
                continue;
            int ar = b.indexOf("->");
            if (ar < 0)
                continue;
            String c = b.substring(0, ar), k = b.substring(ar + 2, b.lastIndexOf(' ')), ck = c + "\0" + k;
            List<String> note = new ArrayList<String>();
            if (differs) {
                note.add("The patch uses " + c + "->" + k + ", which is not the same on this build.");
                note.add("If it still means the same for what the patch does here, save this method under this file's name.");
                note.add("It is this method as the port merged it; " + c + "->" + k + " reads on this build (its names):");
                List<String> tm0 = targetMember(A, T, names, c, k);
                for (String l : tm0 != null ? Smali.canon(tm0) : Collections.<String>emptyList())
                    note.add("    " + l);
            } else {
                note.add("The patch uses " + c + "->" + k + ", which this build does not have.");
                note.add("Change the method below (as the port merged it) not to use it, then save it under this file's name.");
            }
            List<String> refs = fpDelta != null ? Fp.referrers(A, fpDelta, ck) : referrers(A, P, ck);
            boolean all = !refs.isEmpty();
            for (String ref : refs)
                all &= r.ported.containsKey(ref);
            List<String> tm = targetMember(A, T, names, c, k);
            if (!all) { // code the package adds (or a method not merged) references it: only a .ref can say it is the same
                if (!differs || tm == null)
                    continue;
                List<String> n = new ArrayList<String>();
                n.add("Template, not used until saved as this file name: only the name counts, the text is a note.");
                n.add("The patch uses " + c + "->" + k + ", which is not the same on this build, from code it adds:");
                for (String ref : refs)
                    n.add("  " + ref.replace("+", "").replace("\0", "->") + (ref.startsWith("+") ? " (added)" : ""));
                n.add("Save this file only if, having read it below, you find it means the same for the patch.");
                n.add(c + "->" + k + " on this build (its names):");
                StringBuilder t = new StringBuilder();
                for (String l : n)
                    t.append("# ").append(l).append('\n');
                for (String l : Smali.canon(tm))
                    t.append("#     ").append(l).append('\n');
                r.templates.put(refHash(tm) + ".ref", t.toString());
                continue;
            }
            for (String ref : refs) {
                String[] p = r.ported.get(ref);
                if (r.templates.containsKey(p[0] + ".smali"))
                    continue;
                int z = ref.indexOf('\0');
                r.templates.put(p[0] + ".smali", Port.template(ref.substring(0, z), ref.substring(z + 1), note,
                        java.util.Arrays.asList(p[1].split("\n", -1))));
            }
        }
    }

    /**
     * The .ref keys that accept all of bad, each with the member it is of; null when something in bad is not a
     * member that differs, which no .ref accepts.
     */
    static Map<String, String> doubts(List<String> bad, Map<String, Smali.Cls> A, Map<String, Smali.Cls> T, Names names) {
        Map<String, String> keys = new java.util.LinkedHashMap<String, String>();
        for (String b : bad) {
            int ar = b.indexOf("->");
            List<String> tm = ar < 0 || !b.endsWith(" differs") ? null
                    : targetMember(A, T, names, b.substring(0, ar), b.substring(ar + 2, b.lastIndexOf(' ')));
            if (tm == null)
                return null;
            keys.put(refHash(tm), b.substring(0, b.lastIndexOf(' ')));
        }
        return keys;
    }

    /** member c->k (reference names) as the target has it, or null */
    static List<String> targetMember(Map<String, Smali.Cls> A, Map<String, Smali.Cls> T, Names names, String c, String k) {
        Smali.Cls ac = A.get(c), tc = T.get(Names.get(names.cls, c));
        if (ac == null || tc == null || ac.members().get(k) == null)
            return null;
        List<String> mine = names.segTo(c, ac.members().get(k), false);
        return tc.members().get(mine.get(0).startsWith(".method") ? Smali.msig(mine.get(0)) : Smali.fsig(mine.get(0)));
    }

    /** the references of some lines: members as "decl\0key" (declared in A), classes of A */
    static void refs(Map<String, Smali.Cls> A, Collection<String> lines, Set<String> mems, Set<String> classes) {
        for (String l : lines) {
            Matcher m = Names.MREF.matcher(l);
            while (m.find()) {
                String key = m.group(2) + m.group(3);
                String d = Learn.decl(A, m.group(1), key);
                if (d != null)
                    mems.add(d + "\0" + key);
            }
            for (String x : Learn.descs(l))
                if (A.containsKey(x))
                    classes.add(x);
        }
    }

    /** the references of the overrides used (their lines are in the reference's names) */
    static void overrideRefs(Map<String, Smali.Cls> A, Port.Result r, Set<String> mems, Set<String> classes) {
        if (r == null)
            return;
        for (String ov : r.overridden.values()) {
            List<String> body = new ArrayList<String>();
            for (String l : ov.split("\n", -1))
                if (!l.isEmpty() && !l.startsWith("#"))
                    body.add(l);
            refs(A, body, mems, classes);
        }
    }

    /**
     * The override references that the reference build does not declare (#142): a member only the target has,
     * or a name that means a different class on the target. refs() can't check them in the reference's
     * names, so each is translated and must be declared in the port's output (r.files), as "missing (an
     * override references it)". A class neither tree has is the framework's and is skipped.
     * shortcut: only constructors and invoke-direct are checked, as they resolve on that exact class. Any other
     * member may be inherited from the framework, which is not loaded; check those too if one is ever hit.
     */
    static List<String> looseRefs(Map<String, Smali.Cls> A, Map<String, Smali.Cls> T, Names names, Port.Result r) {
        TreeSet<String> bad = new TreeSet<String>();
        if (r == null)
            return new ArrayList<String>(bad);
        Map<String, Smali.Cls> out = new java.util.HashMap<String, Smali.Cls>();
        for (String ov : r.overridden.values())
            for (String l : ov.split("\n", -1)) {
                if (l.isEmpty() || l.startsWith("#"))
                    continue;
                Matcher m = Names.MREF.matcher(l);
                while (m.find()) {
                    String c = m.group(1), key = m.group(2) + m.group(3);
                    if (!m.group(2).equals("<init>") && !l.trim().startsWith("invoke-direct"))
                        continue;
                    if (Learn.decl(A, c, key) != null)
                        continue; // refs() checks it
                    Smali.Cls x = outCls(T, r, Names.get(names.cls, c), out);
                    if (x != null && !x.members().containsKey(m.group(2) + Names.sig(m.group(3), names.cls)))
                        bad.add(c + "->" + key + " missing (an override references it)");
                }
            }
        return new ArrayList<String>(bad);
    }

    /** class c as the port outputs it: its file in r.files (parsed once), else the target's, else null */
    private static Smali.Cls outCls(Map<String, Smali.Cls> T, Port.Result r, String c, Map<String, Smali.Cls> cache) {
        if (cache.containsKey(c))
            return cache.get(c);
        Smali.Cls t = T.get(c);
        String path = t != null ? t.path : c.substring(1, c.length() - 1) + ".smali";
        String text = r.files.get(path);
        Smali.Cls x = text != null ? new Smali.Cls(path, text) : t;
        cache.put(c, x);
        return x;
    }

    static List<String> check(Map<String, Smali.Cls> A, Map<String, Smali.Cls> P, Map<String, Smali.Cls> T, Names names) {
        return check(A, P, T, names, null);
    }

    /** r: the port's result (which methods came from overrides), or null */
    static List<String> check(Map<String, Smali.Cls> A, Map<String, Smali.Cls> P, Map<String, Smali.Cls> T, Names names,
            Port.Result r) {
        TreeSet<String> classes = new TreeSet<String>();
        TreeSet<String> mems = new TreeSet<String>(); // "decl\0key": \0 sorts first, so this is tuple order
        refs(A, patchLines(A, P, r == null ? Collections.<String>emptySet() : r.overridden.keySet()), mems, classes);
        TreeSet<String> ovMems = new TreeSet<String>(), ovClasses = new TreeSet<String>();
        overrideRefs(A, r, ovMems, ovClasses);
        List<String> bad = verify(A, T, T, false, names, classes, mems, ovClasses, ovMems,
                r == null ? Collections.<String>emptySet() : r.accepted);
        bad.addAll(looseRefs(A, T, names, r));
        return bad;
    }

    /**
     * The check itself, for both pack kinds. classes/mems: the patch's references, which must mean the same
     * in T; ovClasses/ovMems: the overrides' references, which must exist in T. T is the
     * target as compared (fingerprinted for a fingerprint pack: fp), full its full text (for the comparison
     * without constants' notes, member by member).
     */
    static List<String> verify(Map<String, Smali.Cls> A, Map<String, Smali.Cls> T, Map<String, Smali.Cls> full, boolean fp,
            Names names, Set<String> classes, Set<String> mems, Set<String> ovClasses, Set<String> ovMems, Set<String> accepted) {
        names.asup = Port.supers(A);
        names.tsup = Port.supers(T);
        TreeSet<String> allClasses = new TreeSet<String>(classes);
        allClasses.addAll(ovClasses);
        TreeSet<String> all = new TreeSet<String>(mems);
        all.addAll(ovMems);
        List<String> bad = new ArrayList<String>();
        for (String c : allClasses)
            if (!T.containsKey(Names.get(names.cls, c)))
                bad.add("class " + c + " missing");
        for (String ck : all) {
            String c = ck.substring(0, ck.indexOf('\0')), k = ck.substring(ck.indexOf('\0') + 1);
            Smali.Cls tc = T.get(Names.get(names.cls, c));
            List<String> mine = names.segTo(c, A.get(c).members().get(k), false, false);
            String tk = mine.get(0).startsWith(".method") ? Smali.msig(mine.get(0)) : Smali.fsig(mine.get(0));
            Map<String, List<String>> tsegs = tc != null ? tc.members() : Collections.<String, List<String>>emptyMap();
            if (!tsegs.containsKey(tk))
                bad.add(c + "->" + k + " missing" + (mems.contains(ck) ? "" : " (an override references it)"));
            else if (mems.contains(ck) && !Port.sameShape(mine, tsegs.get(tk))) {
                Smali.Cls fc = full.get(Names.get(names.cls, c));
                List<String> fm = fc != null ? fc.members().get(tk) : null;
                if (fm != null && Smali.hasNotes(fm)
                        && Port.sameShape(fp ? mine : Smali.noNotes(mine), fp ? Fp.member(Smali.noNotes(fm)) : Smali.noNotes(fm)))
                    continue; // the same once constants' notes are left out
                if (!accepted.isEmpty() && accepted.contains(refHash(fm != null ? fm : tsegs.get(tk))))
                    continue; // read on this build and accepted (<key>.ref)
                bad.add(c + "->" + k + " differs");
            }
        }
        return bad;
    }
}
