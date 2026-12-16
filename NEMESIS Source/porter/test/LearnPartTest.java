package porter;

import java.io.File;
import java.util.*;

/**
 * Learn.runFor: the names a patch uses, without reading the rest of the app. Same pairs as run() for those names, and
 * false when one cannot be paired, so that the port compares the whole app. Exits 1 on a failure.
 *   tests/porter_unit_test.sh
 */
public class LearnPartTest {
    static int fails;

    static void check(String what, boolean ok, Object detail) {
        System.out.println((ok ? "ok   " : "FAIL ") + what + (ok ? "" : ": " + detail));
        if (!ok)
            fails++;
    }

    static String method(String sig, String... body) {
        StringBuilder b = new StringBuilder(".method public " + sig + "\n    .locals 2\n");
        for (String l : body)
            b.append("    ").append(l).append('\n');
        return b.append(".end method\n\n").toString();
    }

    /** classes as "x/Foo" -> body */
    static Map<String, String> texts(String... nameBody) {
        Map<String, String> t = new LinkedHashMap<String, String>();
        for (int i = 0; i < nameBody.length; i += 2)
            t.put(nameBody[i] + ".smali", ".class public L" + nameBody[i] + ";\n.super Ljava/lang/Object;\n\n" + nameBody[i + 1]);
        return t;
    }

    /** Tree.of, noting the classes that are read */
    static Map<String, Smali.Cls> tree(final Map<String, String> t, final Set<String> read) {
        return new Tree(Tree.of(t).sup) {
            Smali.Cls make(String path) {
                read.add(path);
                return new Smali.Cls(path, t.get(path));
            }
        };
    }

    static Set<String> set(String... x) {
        return new LinkedHashSet<String>(Arrays.asList(x));
    }

    public static void main(String[] a) throws java.io.IOException {
        // Foo calls a.c on the stock build and b.d on this one; only User tells which of Foo's two fields is a; Far is never needed
        String far = method("far()V", "const/4 v0, 0x7", "return-void");
        String[] ref = {"x/a", method("c()V", "const/4 v0, 0x5", "return-void"),
                "x/Foo", ".field public a:I\n\n.field public b:I\n\n" + method("go()V", "invoke-virtual {p0}, Lx/a;->c()V", "return-void"),
                "x/User", method("use()V", "iget v0, p0, Lx/Foo;->a:I", "return-void"), "x/Far", far, "x/Far2", far, "x/Far3", far};
        Map<String, String> A = texts(ref), T = texts("x/b", method("d()V", "const/4 v0, 0x5", "return-void"),
                "x/Foo", ".field public e:I\n\n.field public f:I\n\n" + method("go()V", "invoke-virtual {p0}, Lx/b;->d()V", "return-void"),
                "x/User", method("use()V", "iget v0, p0, Lx/Foo;->e:I", "return-void"), "x/Far", far, "x/Far2", far, "x/Far3", far);

        Learn all = new Learn(Smali.fromTexts(A), Smali.fromTexts(T));
        all.run();
        check("run() pairs them", "Lx/b;".equals(all.clsMap().get("Lx/a;")) && "d".equals(all.memMap().get("Lx/a;->c()V")),
                all.clsMap() + " " + all.memMap());

        Set<String> read = new TreeSet<String>();
        Learn m = new Learn(tree(A, read), tree(T, read));
        check("a class and its method, from the class that uses them", m.runFor(set("Lx/Foo;", "Lx/a;", "Lx/a;\0c()V"), A), "");
        check("... the same pairs as run()", "Lx/b;".equals(m.clsMap().get("Lx/a;")) && "d".equals(m.memMap().get("Lx/a;->c()V")),
                m.clsMap() + " " + m.memMap());
        check("... without reading the others", !read.contains("x/User.smali") && !read.toString().contains("Far"), read);

        check("a field only another class names", m.runFor(set("Lx/Foo;", "Lx/Foo;\0a:I"), A), "");
        check("... the same pair as run()", "e".equals(m.memMap().get("Lx/Foo;->a:I"))
                && "e".equals(all.memMap().get("Lx/Foo;->a:I")), m.memMap() + " " + all.memMap());
        check("... from User, and still no Far", read.contains("x/User.smali") && !read.toString().contains("Far"), read);

        T.put("x/User.smali", T.get("x/User.smali").replace("iget v0", "iget v1"));
        m = new Learn(Tree.of(A), Tree.of(T));
        check("no class tells the field: give up", !m.runFor(set("Lx/Foo;", "Lx/Foo;\0a:I"), A), m.memMap());

        // two methods with one body: w is only known once c is, from the class that calls c
        String one = "    .locals 2\n    const/4 v0, 0x1\n    return v0\n.end method\n\n";
        A = texts("x/a", ".method public c()Z\n" + one + ".method public w()Z\n" + one, "x/User",
                method("use()V", "invoke-virtual {p0}, Lx/a;->c()Z", "return-void"), "x/Far", far, "x/Far2", far, "x/Far3", far);
        T = texts("x/a", ".method public d()Z\n" + one + ".method public e()Z\n" + one, "x/User",
                method("use()V", "invoke-virtual {p0}, Lx/a;->e()Z", "return-void"), "x/Far", far, "x/Far2", far, "x/Far3", far);
        read.clear();
        m = new Learn(tree(A, read), tree(T, read));
        check("a method with a twin: told apart by the twin's callers", m.runFor(set("Lx/a;", "Lx/a;\0w()Z"), A)
                && "d".equals(m.memMap().get("Lx/a;->w()Z")), m.memMap());
        check("... and no Far", !read.toString().contains("Far"), read);

        // Foo.a's body changed here (c), and d has the body it had: only the caller tells that a is c
        String was = method("a()V", "const/4 v0, 0x5", "return-void"), other = "x/Far2", u = "x/User";
        A = texts("x/Foo", was, u, method("use()V", "invoke-virtual {p0}, Lx/Foo;->a()V", "return-void"), "x/Far", far, other, far, "x/Far3", far);
        T = texts("x/Foo", method("c()V", "const/4 v0, 0x6", "return-void") + was.replace("a()V", "d()V"), u,
                method("use()V", "invoke-virtual {p0}, Lx/Foo;->c()V", "return-void"), "x/Far", far, other, far, "x/Far3", far);
        m = new Learn(Tree.of(A), Tree.of(T));
        check("a member another one looks like: its callers decide", m.runFor(set("Lx/Foo;", "Lx/Foo;\0a()V"), A)
                && "c".equals(m.memMap().get("Lx/Foo;->a()V")), m.memMap());
        T.put("x/User.smali", T.get("x/User.smali").replace("->c()V", "->d()V"));
        m = new Learn(Tree.of(A), Tree.of(T));
        check("... and can say it is the lookalike", m.runFor(set("Lx/Foo;", "Lx/Foo;\0a()V"), A)
                && "d".equals(m.memMap().get("Lx/Foo;->a()V")), m.memMap());
        T.put("x/User.smali", T.get("x/User.smali").replace("return-void", "nop"));
        m = new Learn(Tree.of(A), Tree.of(T));
        check("... and when none can tell, its body does, as in run()", m.runFor(set("Lx/Foo;", "Lx/Foo;\0a()V"), A)
                && "d".equals(m.memMap().get("Lx/Foo;->a()V")), m.memMap());

        // Bar.b's body changed here (h), and e has the body it had but calls x/f, not x/k: only Aaa, which runFor() does
        // not read, says x/c is x/k. A pair from a body that read unknown names, then doubted: compare the whole app.
        // Twice: b takes x/c (so its signature is not h's to the letter), and b()V with no caller at all.
        String[][] lk = {{"(Lx/c;)V", "(Lx/f;)V", "(Lx/k;)V", "p1"}, {"()V", "()V", "()V", "p0"}};
        for (String[] v : lk) {
            A = texts("x/Aaa", method("use()V", "invoke-virtual {p0}, Lx/c;->m()V", "return-void"),
                    "x/Bar", method("b" + v[0], "invoke-virtual {" + v[3] + "}, Lx/c;->m()V", "return-void"),
                    "x/c", method("m()V", "const/4 v0, 0x5", "return-void"), "x/Far", far, other, far, "x/Far3", far, "x/Far4", far);
            T = texts("x/Aaa", method("use()V", "invoke-virtual {p0}, Lx/k;->mm()V", "return-void"),
                    "x/Bar", method("e" + v[1], "invoke-virtual {" + v[3] + "}, Lx/f;->n()V", "return-void")
                            + method("h" + v[2], "const/4 v0, 0x1", "invoke-virtual {" + v[3] + "}, Lx/k;->mm()V", "return-void"),
                    "x/k", method("mm()V", "const/4 v0, 0x5", "return-void"), "x/f", method("n()V", "const/4 v0, 0x7", "nop", "return-void"),
                    "x/Far", far, other, far, "x/Far3", far, "x/Far4", far);
            all = new Learn(Smali.fromTexts(A), Smali.fromTexts(T));
            all.run();
            m = new Learn(Tree.of(A), Tree.of(T));
            boolean got = m.runFor(set("Lx/Bar;", "Lx/Bar;\0b" + v[0], "Lx/c;"), A);
            check("a lookalike that calls another class " + v[0] + ": run() leaves b, runFor() gives up",
                    !"e".equals(all.memMap().get("Lx/Bar;->b" + v[0])) && "Lx/k;".equals(all.clsMap().get("Lx/c;")) && !got,
                    all.memMap() + " " + all.clsMap() + " / " + got + " " + m.memMap() + " " + m.clsMap());
        }

        // ---- the names file keeps which names came from overrides ----
        File nf = File.createTempFile("names", null);
        Set<String> used = set("Lx/a;", "Lx/a;\0c()V"), back = new LinkedHashSet<String>();
        Map<String, String> cls = new LinkedHashMap<String, String>(), mem = new LinkedHashMap<String, String>();
        Main.write(nf, Main.namesText(all.clsMap(), all.memMap(), used));
        check("names saved and read back", Main.loadNames(nf, cls, mem, back) && cls.equals(all.clsMap()) && mem.equals(all.memMap())
                && back.equals(used), cls + " " + mem + " " + back);
        nf.delete();

        // ---- Tree: the classes of Smali.fromTexts, in its order ----
        Map<String, Smali.Cls> f = Smali.fromTexts(A), l = Tree.of(A);
        check("the same classes in the same order", new ArrayList<String>(f.keySet()).equals(new ArrayList<String>(l.keySet())),
                f.keySet() + " " + l.keySet());
        boolean same = Port.supers(f).equals(Port.supers(l));
        for (Map.Entry<String, Smali.Cls> e : l.entrySet())
            same &= e.getValue().text().equals(f.get(e.getKey()).text());
        check("... with the same text and superclass", same, "");

        System.out.println(fails == 0 ? "LearnPartTest: all passed" : "LearnPartTest: " + fails + " failed");
        System.exit(fails == 0 ? 0 : 1);
    }
}
