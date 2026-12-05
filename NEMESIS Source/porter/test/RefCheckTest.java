package porter;

import java.util.*;

/**
 * RefCheck for builds the pack's reference was not made on: overridden methods' references, the overrides'
 * own references, and baksmali's float notes. Exits 1 on a failure.
 *   tests/porter_unit_test.sh
 */
public class RefCheckTest {
    static int fails;

    static void check(String what, boolean ok, Object detail) {
        System.out.println((ok ? "ok   " : "FAIL ") + what + (ok ? "" : ": " + detail));
        if (!ok)
            fails++;
    }

    static String cls(String body) {
        return ".class public Lx/Foo;\n.super Ljava/lang/Object;\n.source \"Foo.java\"\n\n" + body;
    }

    static String method(String sig, String... body) {
        StringBuilder b = new StringBuilder(".method public " + sig + "\n    .locals 2\n");
        for (String l : body)
            b.append("    ").append(l).append('\n');
        return b.append(".end method\n\n").toString();
    }

    // stock: a() does nothing; h() is the helper the patch calls; g() is another member
    static final String H_STOCK = method("h()V", "const/4 v0, 0x1", "return-void");
    static final String H_TARGET = method("h()V", "const/4 v0, 0x1", "const/4 v1, 0x2", "return-void"); // differs
    static final String G = method("g()V", "return-void");
    static final String A_STOCK = method("a()V", "return-void");
    static final String A_PATCHED = method("a()V", "invoke-virtual {p0}, Lx/Foo;->h()V", "return-void");
    static final String A_TARGET = method("a()V", "const/4 v0, 0x0", "return-void"); // needs an override

    static Map<String, Smali.Cls> tree(String text) {
        Map<String, String> t = new HashMap<String, String>();
        t.put("x/Foo.smali", text);
        return Smali.fromTexts(t);
    }

    static Map<String, Smali.Cls> trees(String... pathText) {
        Map<String, String> t = new HashMap<String, String>();
        for (int i = 0; i < pathText.length; i += 2)
            t.put(pathText[i], pathText[i + 1]);
        return Smali.fromTexts(t);
    }

    static String helper(String name, String init) {
        return ".class public " + name + "\n.super Ljava/lang/Object;\n\n.method public constructor " + init
                + "\n    .locals 0\n    invoke-direct {p0}, Ljava/lang/Object;-><init>()V\n    return-void\n.end method\n";
    }

    /** ports a() with an override whose body is `lines`, onto the target tree given as path/text pairs */
    static List<String> looseCase(Map<String, Smali.Cls> A, Map<String, Smali.Cls> P, Names nm, String hash, String lines,
            String... target) {
        Map<String, String> ov = new HashMap<String, String>();
        ov.put(hash, ".method public a()V\n    .locals 2\n    " + lines + "    return-void\n.end method\n");
        Port.Result r = Port.port(A, P, trees(target), ov, nm);
        if (!r.conflicts.isEmpty())
            return r.conflicts;
        return RefCheck.check(A, P, trees(target), nm, r);
    }

    static Names names() {
        return new Names(new LinkedHashMap<String, String>(), new LinkedHashMap<String, String>(), new LinkedHashMap<String, String>());
    }

    static List<String> member(Map<String, Smali.Cls> t, String key) {
        return t.get("Lx/Foo;").members().get(key);
    }

    public static void main(String[] a) {
        Map<String, Smali.Cls> A = tree(cls(A_STOCK + H_STOCK + G));
        Map<String, Smali.Cls> P = tree(cls(A_PATCHED + H_STOCK + G));

        // ---- stock-shaped target: nothing to say ----
        {
            Map<String, Smali.Cls> T = tree(cls(A_STOCK + H_STOCK + G));
            Port.Result r = Port.port(A, P, T, new HashMap<String, String>(), names());
            List<String> bad = RefCheck.check(A, P, tree(cls(A_STOCK + H_STOCK + G)), names(), r);
            check("stock target: no conflicts, no refs", r.conflicts.isEmpty() && bad.isEmpty(), r.conflicts + " " + bad);
        }

        // ---- target where h() differs: the patch's reference to it fails ----
        {
            String tgt = cls(A_STOCK + H_TARGET + G);
            Port.Result r = Port.port(A, P, tree(tgt), new HashMap<String, String>(), names());
            List<String> bad = RefCheck.check(A, P, tree(tgt), names(), r);
            check("h() differs", bad.size() == 1 && bad.get(0).equals("Lx/Foo;->h()V differs"), bad);
        }

        // ---- target where a() differs: an override replaces it; its own lines' references are not checked ----
        {
            String tgt = cls(A_TARGET + H_TARGET + G);
            String hash = Port.bodyHash(member(tree(tgt), "a()V"));
            Port.Result r0 = Port.port(A, P, tree(tgt), new HashMap<String, String>(), names());
            check("a() without an override is a conflict", r0.conflicts.size() == 1 && r0.conflicts.get(0).contains(hash + ".smali"), r0.conflicts);

            Map<String, String> ov = new HashMap<String, String>();
            ov.put(hash, ".method public a()V\n    .locals 2\n    invoke-virtual {p0}, Lx/Foo;->g()V\n    return-void\n.end method\n");
            Port.Result r = Port.port(A, P, tree(tgt), ov, names());
            List<String> bad = RefCheck.check(A, P, tree(tgt), names(), r);
            check("with the override: no conflict", r.conflicts.isEmpty() && r.n("overridden") == 1, r.conflicts);
            check("the patch's h() call in a() is not checked", bad.isEmpty(), bad);
            check("the port recorded the override", r.overridden.containsKey("Lx/Foo;\0a()V"), r.overridden.keySet());

            Map<String, String> ov2 = new HashMap<String, String>();
            ov2.put(hash, ".method public a()V\n    .locals 2\n    invoke-virtual {p0}, Lx/Foo;->zz()V\n    return-void\n.end method\n");
            // zz() is not in the reference, so there is nothing to map it from: not a reference RefCheck knows
            Port.Result r2 = Port.port(A, P, tree(tgt), ov2, names());
            check("an override's unknown name is left to the unit", RefCheck.check(A, P, tree(tgt), names(), r2).isEmpty(), "");

            String tgtNoG = cls(A_TARGET + H_TARGET);
            Port.Result r3 = Port.port(A, P, tree(tgtNoG), ov, names());
            List<String> bad3 = RefCheck.check(A, P, tree(tgtNoG), names(), r3);
            check("an override's reference missing in the target fails",
                    bad3.size() == 1 && bad3.get(0).equals("Lx/Foo;->g()V missing (an override references it)"), bad3);
        }

        // ---- constants' notes (the unit's baksmali writes them, a PC's may not) ----
        {
            List<String> unit = Arrays.asList("    const v0, 0x3f2b851f    # 0.67f", "    const-string v1, \"a # b\"");
            List<String> pc = Arrays.asList("    const v0, 0x3f2b851f", "    const-string v1, \"a # b\"");
            check("noNotes drops a constant's note", Smali.noNotes(unit).equals(pc), Smali.noNotes(unit));
            check("noNotes keeps a const-string with # in it", Smali.noNotes(pc).equals(pc), Smali.noNotes(pc));

            String fStock = method("a()V", "const v0, 0x3f2b851f", "return-void");
            String fUnit = method("a()V", "const v0, 0x3f2b851f    # 0.67f", "return-void");
            String fPatched = method("a()V", "const v0, 0x3f2b851f", "invoke-virtual {p0}, Lx/Foo;->h()V", "return-void");
            Map<String, Smali.Cls> A2 = tree(cls(fStock + H_STOCK + G)), P2 = tree(cls(fPatched + H_STOCK + G));
            String tgt = cls(fUnit + method("h()V", "const v0, 0x3f2b851f    # 0.67f", "return-void") + G);
            Map<String, Smali.Cls> A3 = tree(cls(fStock + method("h()V", "const v0, 0x3f2b851f", "return-void") + G));
            Map<String, Smali.Cls> P3 = tree(cls(fPatched + method("h()V", "const v0, 0x3f2b851f", "return-void") + G));
            Port.Result r = Port.port(A3, P3, tree(tgt), new HashMap<String, String>(), names());
            check("a body that differs only by notes merges", r.conflicts.isEmpty() && r.n("merged") == 1, r.conflicts);
            List<String> bad = RefCheck.check(A3, P3, tree(tgt), names(), r);
            check("a referenced member that differs only by notes is the same", bad.isEmpty(), bad);

            // a target that needs an override and has notes: the override is named without them
            String tgt2 = cls(method("a()V", "const v0, 0x3f2b851f    # 0.67f", "const/4 v1, 0x0", "return-void") + H_STOCK + G);
            List<String> ta = member(tree(tgt2), "a()V");
            String free = Port.bodyHash(Smali.noNotes(ta));
            Port.Result r0 = Port.port(A2, P2, tree(tgt2), new HashMap<String, String>(), names());
            check("no override: the note-free hash is named", r0.conflicts.size() == 1 && r0.conflicts.get(0).contains(free + ".smali"), r0.conflicts);
            Map<String, String> ov = new HashMap<String, String>();
            ov.put(free, ".method public a()V\n    .locals 2\n    return-void\n.end method\n");
            Port.Result r1 = Port.port(A2, P2, tree(tgt2), ov, names());
            check("an override named without notes is found", r1.conflicts.isEmpty() && r1.n("overridden") == 1, r1.conflicts);
        }

        // ---- #142: an override's constructor the reference build does not declare ----
        {
            // The reference's helper Lx/G; is Lx/F; on the target, which has its own, different Lx/G;.
            Map<String, String> cm = new LinkedHashMap<String, String>();
            cm.put("Lx/G;", "Lx/F;");
            Names nm = new Names(cm, new LinkedHashMap<String, String>(), new LinkedHashMap<String, String>());
            String helperG = helper("Lx/G;", "<init>(Lx/Foo;)V");
            String newH = "new-instance v0, Lx/H;\n    const/4 v1, 0x0\n    invoke-direct {v0, p0, v1}, Lx/H;-><init>(Lx/Foo;I)V\n";
            String newN = "new-instance v0, Lx/N;\n    invoke-direct {v0}, Lx/N;-><init>()V\n";
            Map<String, Smali.Cls> A4 = trees("x/Foo.smali", cls(A_STOCK), "x/G.smali", helperG);
            Map<String, Smali.Cls> P4 = trees("x/Foo.smali", cls(method("a()V", "const/4 v0, 0x1", "return-void")), "x/G.smali", helperG,
                    "x/N.smali", helper("Lx/N;", "<init>()V")); // the patch adds Lx/N;
            String tgt = cls(A_TARGET);
            String hash = Port.bodyHash(member(tree(tgt), "a()V"));
            String fIs = helper("Lx/F;", "<init>(Lx/Foo;)V");

            List<String> bad = looseCase(A4, P4, nm, hash, "new-instance v0, Lx/G;\n    const/4 v1, 0x0\n"
                    + "    invoke-direct {v0, p0, v1}, Lx/G;-><init>(Lx/Foo;I)V\n",
                    "x/Foo.smali", tgt, "x/F.smali", fIs, "x/G.smali", helper("Lx/G;", "<init>(Lx/Foo;I)V"));
            check("a name that means another class on the target: its missing constructor fails",
                    bad.equals(Arrays.asList("Lx/G;-><init>(Lx/Foo;I)V missing (an override references it)")), bad);

            bad = looseCase(A4, P4, nm, hash, newH, "x/Foo.smali", tgt, "x/F.smali", fIs, "x/H.smali", helper("Lx/H;", "<init>(Lx/Foo;I)V"));
            check("a target-only class's constructor that exists passes", bad.isEmpty(), bad);

            bad = looseCase(A4, P4, nm, hash, newH, "x/Foo.smali", tgt, "x/F.smali", fIs, "x/H.smali", helper("Lx/H;", "<init>(Lx/Foo;)V"));
            check("a target-only class's constructor that does not exist fails",
                    bad.equals(Arrays.asList("Lx/H;-><init>(Lx/Foo;I)V missing (an override references it)")), bad);

            bad = looseCase(A4, P4, nm, hash, newN, "x/Foo.smali", tgt, "x/F.smali", fIs);
            check("a constructor of a class the patch adds passes", bad.isEmpty(), bad);
        }

        // ---- 0x7f constants: only the ref APK's resource types are resource ids ----
        {
            Map<String, String> res = new LinkedHashMap<String, String>();
            res.put("0x7f0a0001", "0x7f0b0002");
            res.put("0x7f0a0002", ""); // the target has no counterpart
            Names nm = new Names(new LinkedHashMap<String, String>(), new LinkedHashMap<String, String>(), res);
            check("a resource id is mapped", nm.toTgt("const v0, 0x7f0a0001").equals("const v0, 0x7f0b0002"), "");
            check("Integer.MAX_VALUE is a number", nm.toTgt("const v6, 0x7fffffff").equals("const v6, 0x7fffffff")
                    && nm.missingRes.isEmpty(), nm.missingRes);
            nm.toTgt("const v0, 0x7f0a0002");
            nm.toTgt("const v0, 0x7f0a0099"); // a type the ref has, an entry it doesn't
            check("ids of the ref's types with no counterpart are missing",
                    nm.missingRes.equals(new HashSet<String>(Arrays.asList("0x7f0a0002", "0x7f0a0099"))), nm.missingRes);
            check("back to ref", nm.toRef("const v0, 0x7f0b0002").equals("const v0, 0x7f0a0001"), "");
        }

        System.out.println(fails == 0 ? "RefCheckTest: all passed" : "RefCheckTest: " + fails + " failed");
        System.exit(fails == 0 ? 0 : 1);
    }
}
