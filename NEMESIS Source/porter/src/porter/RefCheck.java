package porter;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;

/**
 * Port of refcheck.py: every app member the patch references must mean the same in the target.
 *
 * Two things a pack can say for a build its reference was not made on (overrides/<app>/):
 * - a method whose body comes from an override: its own lines in the patch were not used, so their
 *   references are not checked. The override's references are, for existence only: it was written for
 *   that build's body.
 * - <hash>.ref: a referenced member whose target body hashes to <hash> (refHash: its shape, without
 *   constants' notes) was checked by hand to mean the same as the reference's. Only the file's name counts;
 *   its text can say which member it is. A "differs" names the hash to use.
 * A member that matches only without constants' notes (Smali.CONST_NOTE) means the same.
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

    /** the key of a target member for a <hash>.ref: its shape without constants' notes (member: full text) */
    static String refHash(List<String> member) {
        return Py.sha1hex(Py.join("\n", Smali.shapeAll(Smali.canon(Smali.noNotes(member))))).substring(0, 16);
    }


    /** overrides/<app>/*.ref, as the set of hashes */
    static Set<String> loadAccepted(File dir) {
        Set<String> s = new HashSet<String>();
        String[] names = dir.list();
        if (names != null)
            for (String n : names)
                if (n.endsWith(".ref"))
                    s.add(n.substring(0, n.length() - 4));
        return s;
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

    static List<String> check(Map<String, Smali.Cls> A, Map<String, Smali.Cls> P, Map<String, Smali.Cls> T, Names names) {
        return check(A, P, T, names, null, Collections.<String>emptySet());
    }

    /** r: the port's result (which methods came from overrides), or null; accepted: overrides/<app>/*.ref */
    static List<String> check(Map<String, Smali.Cls> A, Map<String, Smali.Cls> P, Map<String, Smali.Cls> T, Names names,
            Port.Result r, Set<String> accepted) {
        TreeSet<String> classes = new TreeSet<String>();
        TreeSet<String> mems = new TreeSet<String>(); // "decl\0key": \0 sorts first, so this is tuple order
        refs(A, patchLines(A, P, r == null ? Collections.<String>emptySet() : r.overridden.keySet()), mems, classes);
        TreeSet<String> ovMems = new TreeSet<String>(), ovClasses = new TreeSet<String>();
        overrideRefs(A, r, ovMems, ovClasses);
        return verify(A, T, T, false, names, classes, mems, ovClasses, ovMems, accepted);
    }

    /**
     * The check itself, for both pack kinds. classes/mems: the patch's references, which must mean the same
     * in T (or be accepted); ovClasses/ovMems: the overrides' references, which must exist in T. T is the
     * target as compared (fingerprinted for a fingerprint pack: fp), full its full text (for the comparison
     * without constants' notes, member by member, and for refHash, so both pack kinds name the same hash).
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
            List<String> mine = names.segTo(c, A.get(c).members().get(k), false);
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
                String h = refHash(fm != null ? fm : tsegs.get(tk));
                if (!accepted.contains(h))
                    bad.add(c + "->" + k + " differs (accept " + h + ".ref)");
            }
        }
        return bad;
    }
}
