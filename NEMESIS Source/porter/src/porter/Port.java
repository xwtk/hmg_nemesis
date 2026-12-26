package porter;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Port of port.py's port(): the ref patch onto one target tree, entirely in memory. */
final class Port {
    private Port() {}

    static boolean sameShape(List<String> a, List<String> b) {
        return Smali.shapeAll(Smali.canon(a)).equals(Smali.shapeAll(Smali.canon(b)));
    }

    static String bodyHash(List<String> lines) {
        return Py.sha1hex(Py.join("\n", Smali.canon(lines))).substring(0, 16);
    }

    static List<String> indent(List<String> m) {
        List<String> out = new ArrayList<String>(m.size());
        for (String l : m)
            out.add(l.startsWith(".method") || l.startsWith(".end method") ? l : "    " + l);
        return out;
    }

    private static List<String> lines(String text) {
        return new ArrayList<String>(java.util.Arrays.asList(text.split("\n", -1)));
    }

    static final class Result {
        final Map<String, Object> report = new LinkedHashMap<String, Object>();
        final List<String> conflicts = new ArrayList<String>();
        /** {kind, ref class, ref member key or "", target class, target member key or ""}; kind body|addm|addf|newcls|other */
        final List<String[]> issues = new ArrayList<String[]>();
        /** tree-relative path -> text, for every file of the output tree */
        final Map<String, String> files = new LinkedHashMap<String, String>();
        /**
         * "ref class\0member key" -> override text, for each method whose body came from overrides/: the
         * patch's own lines for it were not used, so RefCheck leaves their references out and checks the
         * override's instead
         */
        final Map<String, String> overridden = new LinkedHashMap<String, String>();
        /**
         * Override files this build would need, for the failures above: file name (<key>.smali or <key>.ref)
         * -> text. Main writes them where the user can copy them from.
         */
        final Map<String, String> templates = new LinkedHashMap<String, String>();
        /** the keys of the pack's and the unit's <key>.ref files (RefCheck.refHash), set before the check */
        final Set<String> accepted = new HashSet<String>();
        /**
         * "ref class\0member key" -> {override key, merged body}, for each method the port merged: the
         * override that keeps the patch as merged here, for a member it references that differs (#165)
         */
        final Map<String, String[]> ported = new LinkedHashMap<String, String[]>();

        void bad(String kind, String c, String m, String tc, String tm, String text) {
            conflicts.add(text);
            issues.add(new String[] {kind, c, m, tc, tm});
        }

        int n(String k) {
            return (Integer) report.get(k);
        }

        void inc(String k) {
            report.put(k, n(k) + 1);
        }
    }

    /**
     * T is the target tree (consumed: its classes are edited in place). overrides: body hash -> file
     * text, for this app. Output tree = T's files with the edits, plus the new classes.
     */
    static Result port(Map<String, Smali.Cls> A, Map<String, Smali.Cls> P, Map<String, Smali.Cls> T,
            Map<String, String> overrides, Names names) {
        Result r = new Result();
        for (String k : new String[] {"merged", "overridden", "taken", "added", "new_classes"})
            r.report.put(k, 0);
        r.report.put("conflicts", r.conflicts);
        for (Smali.Cls c : T.values()) // nothing is edited yet: each class's own text
            r.files.put(c.path, c.src);
        names.asup = supers(A);
        names.tsup = supers(T);
        for (String cname : P.keySet()) { // a new inner class follows its outer class's target name, unless Main renamed it
            String outer = cname.split("\\$", -1)[0] + ";";
            if (!A.containsKey(cname) && cname.contains("$") && names.cls.containsKey(outer) && !names.cls.containsKey(cname)) {
                String o = names.cls.get(outer);
                names.cls.put(cname, o.substring(0, o.length() - 1) + cname.substring(outer.length() - 1));
                names.rcls.put(names.cls.get(cname), cname);
            }
        }
        for (String cname : P.keySet())
            if (!A.containsKey(cname) && T.containsKey(Names.get(names.cls, cname)))
                r.bad("newcls", cname, "", Names.get(names.cls, cname), "", cname + ": new class name already taken in target");
        for (Map.Entry<String, Smali.Cls> pe : P.entrySet()) {
            String cname = pe.getKey();
            Smali.Cls pc = pe.getValue();
            String tname = Names.get(names.cls, cname);
            if (!A.containsKey(cname)) { // whole new class
                List<String> out = new ArrayList<String>();
                for (Smali.Seg s : pc.segs)
                    if (!s.kind.equals("raw"))
                        out.addAll(names.segTo(cname, s.lines, false));
                    else
                        for (String x : s.lines)
                            out.add(names.toTgt(x));
                r.files.put(tname.substring(1, tname.length() - 1) + ".smali", Py.join("\n", out));
                r.inc("new_classes");
                continue;
            }
            Smali.Cls ac = A.get(cname);
            if (Smali.canon(lines(ac.text())).equals(Smali.canon(lines(pc.text()))))
                continue;
            Smali.Cls tc = T.get(tname);
            if (tc == null) {
                r.bad("other", cname, "", tname, "", cname + ": no target class " + tname);
                continue;
            }
            if (!head(ac).equals(head(pc)))
                r.bad("other", cname, "", tname, "", cname + HEAD_CHANGED);
            Map<String, List<String>> am = ac.methods(), pm = pc.methods(), af = ac.fields(), pf = pc.fields();
            Map<String, Integer> tidx = names.members(tc, tname);
            // an added member collides by its target name, so a name-map rename (LivePatch collisions) clears it
            Set<String> ttaken = new HashSet<String>();
            for (Smali.Seg s : tc.segs)
                if (!s.kind.equals("raw"))
                    ttaken.add(s.kind + " " + (s.kind.equals("method") ? Smali.msig(s.lines.get(0)) : Smali.fsig(s.lines.get(0))));
            List<List<String>> extra = new ArrayList<List<String>>();
            for (Map.Entry<String, List<String>> me : pm.entrySet()) {
                String k = me.getKey();
                List<String> plines = me.getValue();
                if (am.containsKey(k)) {
                    if (Smali.canon(am.get(k)).equals(Smali.canon(plines)))
                        continue;
                    Integer i = tidx.get("method " + k);
                    if (i == null) {
                        r.bad("other", cname, k, tname, "", cname + "->" + k + ": method missing in target");
                        continue;
                    }
                    List<String> traw = names.segTo(tname, tc.segs.get(i).lines, true), tref = traw;
                    // an override made for this exact body wins, even over a body shaped like stock: the fix for
                    // a member the patch references that differs on this build ("<member> differs") is an
                    // override of the method that references it, whose body is often stock
                    String ovk = overrideKey(overrides, traw);
                    // a body that matches only without constants' notes (Smali.CONST_NOTE) is stock too
                    if (ovk == null && !sameShape(am.get(k), tref) && sameShape(am.get(k), Smali.noNotes(tref)))
                        tref = Smali.noNotes(tref);
                    // a hunk can fit its context yet write a register the target keeps live; only a body
                    // equal to stock proves the patch's register use holds
                    if (ovk != null || !sameShape(am.get(k), tref)) {
                        if (ovk == null) {
                            String h = reportKey(traw);
                            r.bad("body", cname, k, tname, tc.segs.get(i).lines.get(0),
                                    cname + "->" + k + ": target body differs from stock (no override " + h + ".smali)");
                            r.templates.put(h + ".smali", bodyTemplate(cname, k, traw, changedNote(am.get(k), plines)));
                            continue;
                        }
                        useOverride(r, tc, i, names, cname, k, overrides.get(ovk));
                        continue;
                    }
                    List<String> m;
                    try {
                        try {
                            m = Merge.merge(am.get(k), plines, tref);
                        } catch (Merge.Conflict e) {
                            if (!Smali.hasNotes(tref))
                                throw e;
                            m = Merge.merge(am.get(k), plines, Smali.noNotes(tref));
                        }
                    } catch (Merge.Conflict e) {
                        r.bad("body", cname, k, tname, tc.segs.get(i).lines.get(0), cname + "->" + k + ": " + e.getMessage());
                        r.templates.put(reportKey(traw) + ".smali", bodyTemplate(cname, k, traw, changedNote(am.get(k), plines)));
                        continue;
                    }
                    r.ported.put(cname + "\0" + k, new String[] {reportKey(traw), Py.join("\n", indent(m))});
                    tc.segs.get(i).lines = indent(names.segTo(cname, m, false));
                    r.inc("merged");
                } else {
                    if (ttaken.contains("method " + Smali.msig(names.defToTgt(cname, plines.get(0))))) {
                        r.bad("addm", cname, k, tname, "", cname + "->" + k + ": added method already exists in target");
                        continue;
                    }
                    extra.add(names.segTo(cname, plines, false));
                    r.inc("added");
                }
            }
            for (Map.Entry<String, List<String>> fe : pf.entrySet()) {
                String k = fe.getKey();
                List<String> flines = fe.getValue();
                if (!af.containsKey(k)) {
                    if (ttaken.contains("field " + Smali.fsig(names.defToTgt(cname, flines.get(0))))) {
                        r.bad("addf", cname, k, tname, "", cname + "." + k + ": added field already exists in target");
                        continue;
                    }
                    extra.add(0, names.segTo(cname, flines, false));
                    r.inc("added");
                } else if (!Smali.canon(af.get(k)).equals(Smali.canon(flines))) {
                    Integer i = tidx.get("field " + k);
                    if (i == null) {
                        r.bad("other", cname, k, tname, "", cname + "." + k + ": field missing in target");
                        continue;
                    }
                    tc.segs.get(i).lines = names.segTo(cname, flines, false);
                    r.inc("taken");
                }
            }
            for (List<String> e : extra) {
                List<String> blank = new ArrayList<String>();
                blank.add("");
                tc.segs.add(new Smali.Seg("raw", null, blank));
                tc.segs.add(new Smali.Seg("x", null, e));
            }
            tc.touched();
            r.files.put(tc.path, tc.text());
        }
        List<String> miss = new ArrayList<String>(names.missingRes);
        Collections.sort(miss);
        for (String x : miss)
            r.bad("other", "", x, "", "", "resource " + x + " has no counterpart in target APK");
        return r;
    }

    static final String HEAD_CHANGED = ": the patch changes the class's .class, .super or .implements line, which the porter does not port";

    /** a class's .class, .super and .implements lines: the port carries members only, so a patch must keep these */
    static List<String> head(Smali.Cls c) {
        List<String> out = new ArrayList<String>();
        for (Smali.Seg s : c.segs)
            if (s.kind.equals("raw"))
                for (String l : s.lines)
                    if (l.startsWith(".class ") || l.startsWith(".super ") || l.startsWith(".implements "))
                        out.add(Py.strip(l));
        return out;
    }

    /** the key of the override for a target body (in the reference's names): exact, else without constants' notes */
    static String overrideKey(Map<String, String> overrides, List<String> tref) {
        String h = bodyHash(tref);
        if (overrides.containsKey(h))
            return h;
        if (Smali.hasNotes(tref)) { // an override named on a PC, or reported by the unit
            h = bodyHash(Smali.noNotes(tref));
            if (overrides.containsKey(h))
                return h;
        }
        return null;
    }

    /** the key to name for a target body: without constants' notes, which a PC's baksmali does not write */
    static String reportKey(List<String> tref) {
        return bodyHash(Smali.hasNotes(tref) ? Smali.noNotes(tref) : tref);
    }

    /** method i of target class tc becomes the override (text in the reference's names) */
    static void useOverride(Result r, Smali.Cls tc, int i, Names names, String cname, String k, String ov) {
        List<String> m = new ArrayList<String>();
        for (String l : ov.split("\n", -1))
            if (!l.isEmpty() && !l.startsWith("#"))
                m.add(l);
        tc.segs.get(i).lines = indent(names.segTo(cname, m, false));
        r.inc("overridden");
        r.overridden.put(cname + "\0" + k, ov);
    }

    /** the lines a patch adds to a method (by shape, counted), for a template's notes */
    static List<String> changedNote(List<String> stock, List<String> patched) {
        List<String> out = new ArrayList<String>();
        out.add("The package adds these lines to this method on its own build:");
        for (String l : RefCheck.changed(stock, patched))
            out.add("  + " + l);
        return out;
    }

    /** marks a template that does nothing useful as it is: loadOverrides skips a file with this line */
    static final String EDIT_ME = "#!edit-me (delete this line once the body below has the package's change)";

    /** an override template for a method whose body on this build is not the package's stock */
    static String bodyTemplate(String cname, String k, List<String> traw, List<String> note) {
        List<String> n = new ArrayList<String>();
        n.add("This build's body of the method differs from the package's stock, so the patch can't be merged.");
        n.add("Below is this build's body, unpatched: make the package's change to it, then save it under this file's name.");
        n.addAll(note);
        return EDIT_ME + "\n" + template(cname, k, n, traw);
    }

    /** an override file: the method's name, notes as comments, then the method in the reference's names */
    static String template(String cname, String k, List<String> notes, List<String> body) {
        StringBuilder b = new StringBuilder("# " + cname + "->" + k + "\n");
        for (String l : notes)
            b.append("# ").append(l).append('\n');
        for (String l : indent(Smali.canon(body)))
            b.append(l).append('\n');
        return b.toString();
    }

    static Map<String, String> supers(Map<String, Smali.Cls> tree) {
        if (tree instanceof Tree)
            return ((Tree) tree).sup;
        Map<String, String> m = new HashMap<String, String>();
        for (Map.Entry<String, Smali.Cls> e : tree.entrySet())
            m.put(e.getKey(), e.getValue().sup);
        return m;
    }

    /** overrides/<App>/*.smali as hash -> text */
    static Map<String, String> loadOverrides(File dir) throws IOException {
        Map<String, String> m = new HashMap<String, String>();
        String[] names = dir.list();
        if (names != null)
            for (String n : names)
                if (n.endsWith(".smali")) {
                    String t = Py.readText(new File(dir, n));
                    if (t.startsWith("#!edit-me") || t.contains("\n#!edit-me"))
                        System.out.println("  " + new File(dir, n) + ": a template not edited yet (#!edit-me), skipped");
                    else
                        m.put(n.substring(0, n.length() - 6), t);
                }
        return m;
    }
}
