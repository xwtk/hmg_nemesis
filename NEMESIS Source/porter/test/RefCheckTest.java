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

        // ---- h() differs: the port leaves a template, the override of a() (stock body) that references it (#165) ----
        {
            String tgt = cls(A_STOCK + H_TARGET + G);
            String key = Port.bodyHash(member(tree(tgt), "a()V"));
            Port.Result r = Port.port(A, P, tree(tgt), new HashMap<String, String>(), names());
            List<String> bad = RefCheck.check(A, P, tree(tgt), names(), r);
            RefCheck.templates(r, bad, A, P, null, tree(tgt), names());
            String t = r.templates.get(key + ".smali");
            check("a template for a(), under its body's key", r.templates.size() == 1 && t != null, r.templates.keySet());
            check("the template shows h() as this build has it", t != null && t.contains("#     const/4 v1, 0x2"), t);
            check("the template is a() as merged", t != null && t.contains("\n    invoke-virtual {p0}, Lx/Foo;->h()V\n"), t);

            Map<String, String> ov = new HashMap<String, String>();
            ov.put(key, t);
            Port.Result r2 = Port.port(A, P, tree(tgt), ov, names());
            List<String> bad2 = RefCheck.check(A, P, tree(tgt), names(), r2);
            check("an override of a body shaped like stock is used", r2.conflicts.isEmpty() && r2.n("overridden") == 1
                    && r2.n("merged") == 0, r2.report);
            check("with it, h() no longer stops the port", bad2.isEmpty(), bad2);
            check("the override's output is the merge's",
                    Smali.canon(Arrays.asList(r2.files.get("x/Foo.smali").split("\n"))).equals(
                            Smali.canon(Arrays.asList(r.files.get("x/Foo.smali").split("\n")))), r2.files.get("x/Foo.smali"));

            Port.Result r3 = Port.port(A, P, tree(cls(A_STOCK + H_STOCK + G)), new HashMap<String, String>(), names());
            check("a stock target merges as before", r3.n("merged") == 1 && r3.n("overridden") == 0, r3.report);
        }

        // ---- the same through a fingerprint pack ----
        try {
            java.io.File df = java.io.File.createTempFile("delta", ".delta");
            df.deleteOnExit();
            Py.writeText(df, Fp.delta(A, P));
            Fp.Delta d = Fp.read(df);
            Map<String, Smali.Cls> FA = Smali.fromTexts(Fp.tree(A));
            String tgt = cls(A_STOCK + H_TARGET + G);
            Map<String, String> cl = new LinkedHashMap<String, String>();
            Port.Result r = Fp.port(FA, d, tree(tgt), new HashMap<String, String>(), names());
            List<String> bad = Fp.refCheck(FA, d, tree(tgt), cl, names(), r);
            check("fp: h() differs", bad.size() == 1 && bad.get(0).equals("Lx/Foo;->h()V differs"), bad);
            RefCheck.templates(r, bad, FA, null, d, tree(tgt), names());
            String key = Port.bodyHash(member(tree(tgt), "a()V"));
            check("fp: a template for a()", r.templates.containsKey(key + ".smali"), r.templates.keySet());
            Map<String, String> ov = new HashMap<String, String>();
            ov.put(key, r.templates.get(key + ".smali"));
            Port.Result r2 = Fp.port(FA, d, tree(tgt), ov, names());
            List<String> bad2 = Fp.refCheck(FA, d, tree(tgt), cl, names(), r2);
            check("fp: with it, the port goes ahead", r2.conflicts.isEmpty() && r2.n("overridden") == 1 && bad2.isEmpty(),
                    r2.conflicts + " " + bad2);

            String tgtA = cls(A_TARGET + H_STOCK + G);
            Port.Result r4 = Fp.port(FA, d, tree(tgtA), new HashMap<String, String>(), names());
            String k4 = Port.bodyHash(member(tree(tgtA), "a()V"));
            String t4 = r4.templates.get(k4 + ".smali");
            check("fp: a body that differs leaves a template of this build's body", t4 != null
                    && t4.contains("\n    const/4 v0, 0x0\n") && t4.contains("#   + invoke-virtual {p0}, Lx/Foo;->h()V"), t4);
        } catch (java.io.IOException e) {
            check("fp cases", false, e);
        }

        // ---- a body that differs leaves a template of this build's body, with the patch's lines ----
        {
            String tgt = cls(A_TARGET + H_STOCK + G);
            String key = Port.bodyHash(member(tree(tgt), "a()V"));
            Port.Result r = Port.port(A, P, tree(tgt), new HashMap<String, String>(), names());
            String t = r.templates.get(key + ".smali");
            check("body template: this build's a()", t != null && t.contains("\n    const/4 v0, 0x0\n")
                    && t.contains("#   + invoke-virtual {p0}, Lx/Foo;->h()V"), t);
        }

        // ---- a member that differs, referenced from a method the patch adds: a .ref template, and the .ref ----
        {
            String added = method("b()V", "invoke-virtual {p0}, Lx/Foo;->h()V", "return-void");
            Map<String, Smali.Cls> P2 = tree(cls(A_STOCK + H_STOCK + G + added));
            String tgt = cls(A_STOCK + H_TARGET + G);
            Port.Result r = Port.port(A, P2, tree(tgt), new HashMap<String, String>(), names());
            List<String> bad = RefCheck.check(A, P2, tree(tgt), names(), r);
            RefCheck.templates(r, bad, A, P2, null, tree(tgt), names());
            String key = RefCheck.refHash(member(tree(tgt), "h()V"));
            check("added code: a .ref template, no override", r.templates.keySet().equals(Collections.singleton(key + ".ref")),
                    r.templates.keySet());
            Port.Result r2 = Port.port(A, P2, tree(tgt), new HashMap<String, String>(), names());
            r2.accepted.add(key);
            check("with the .ref, h() is the same", RefCheck.check(A, P2, tree(tgt), names(), r2).isEmpty(), "");
            check("Try Anyway accepts it by the same key", Collections.singletonMap(key, "Lx/Foo;->h()V")
                    .equals(RefCheck.doubts(bad, A, tree(tgt), names())), RefCheck.doubts(bad, A, tree(tgt), names()));
            for (String x : new String[] {"Lx/Foo;->g()V missing", "class Lx/Bar; missing"})
                check("not what the build lacks: " + x, RefCheck.doubts(Arrays.asList(bad.get(0), x), A, tree(tgt), names()) == null, "");
            Port.Result r3 = Port.port(A, P2, tree(cls(A_STOCK + method("h()V", "return-void") + G)), new HashMap<String, String>(), names());
            r3.accepted.add(key);
            check("the .ref is for that body only",
                    RefCheck.check(A, P2, tree(cls(A_STOCK + method("h()V", "return-void") + G)), names(), r3).size() == 1, "");
        }

        // ---- a body template is skipped until edited ----
        try {
            java.io.File dir = java.nio.file.Files.createTempDirectory("ov").toFile();
            Py.writeText(new java.io.File(dir, "aaaa.smali"), Port.bodyTemplate("Lx/Foo;", "a()V", Arrays.asList(".method public a()V",
                    "return-void", ".end method"), new ArrayList<String>()));
            Py.writeText(new java.io.File(dir, "bbbb.smali"), "# note\n.method public a()V\n    return-void\n.end method\n");
            Map<String, String> ov = Port.loadOverrides(dir);
            check("an unedited body template is skipped", ov.keySet().equals(Collections.singleton("bbbb")), ov.keySet());
            for (java.io.File f : dir.listFiles())
                f.delete();
            dir.delete();
        } catch (java.io.IOException e) {
            check("template files", false, e);
        }

        // ---- which package below changed the method (wifi-recovery on wireless.projection, under carplay-aa) ----
        try {
            java.io.File base = java.nio.file.Files.createTempDirectory("packs").toFile();
            java.io.File wp = new java.io.File(base, "wp"), aa = new java.io.File(base, "aa");
            new java.io.File(wp, "delta").mkdirs();
            new java.io.File(aa, "delta").mkdirs();
            String svc = "Lcom/x/WirelessService;";
            Py.writeText(new java.io.File(wp, "delta/PP.delta"), "C " + svc + "\nK onBind(Landroid/content/Intent;)Landroid/os/IBinder;\nM h 0 0\nE\n");
            Py.writeText(new java.io.File(aa, "delta/PP.delta"), "C " + svc + "\nK a(Landroid/os/Message;J)V\nM h 0 0\nE\n");
            String[] names = {"Wireless CarPlay and Improved Android Auto", "Enable Wireless Features"};
            String[] packs = {aa.getPath(), wp.getPath()};
            String def = ".method public onBind(Landroid/content/Intent;)Landroid/os/IBinder;";
            String who = Main.changedBy(names, packs, "PP", svc, def, "dflt");
            check("the package whose pack edits onBind is named", who.equals("Enable Wireless Features"), who);
            check("no pack edits it: all are named",
                    Main.changedBy(names, packs, "PP", svc, ".method public onUnbind(Landroid/content/Intent;)Z", "dflt").equals("dflt"), "");
            check("no packs from an older unit: all are named", Main.changedBy(names, new String[0], "PP", svc, def, "dflt").equals("dflt"), "");
        } catch (java.io.IOException e) {
            check("changedBy", false, e);
        }

        // ---- the packages below a chain conflict ----
        check("one package below is named", Main.belowText("A").equals("A"), Main.belowText("A"));
        check("several are all named, nearest first", Main.belowText("A\u001fB\u001fC").equals("a package below it (A, B or C)"),
                Main.belowText("A\u001fB\u001fC"));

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
