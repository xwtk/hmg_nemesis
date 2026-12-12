package porter;

import java.io.File;
import java.util.*;

/**
 * Name hints (overrides/<app>/*.names): a hint fills a pair Learn leaves out, and is skipped wherever it does not
 * fit the build, since one file goes to every build. Exits 1 on a failure.
 *   tests/porter_unit_test.sh
 */
public class LearnHintTest {
    static int fails;

    static void check(String what, boolean ok, Object detail) {
        System.out.println((ok ? "ok   " : "FAIL ") + what + (ok ? "" : ": " + detail));
        if (!ok)
            fails++;
    }

    static String cls(String name, String body) {
        return ".class public L" + name + ";\n.super Ljava/lang/Object;\n.source \"x.java\"\n\n" + body;
    }

    static String method(String sig, String... body) {
        StringBuilder b = new StringBuilder(".method public " + sig + "\n    .locals 2\n");
        for (String l : body)
            b.append("    ").append(l).append('\n');
        return b.append(".end method\n\n").toString();
    }

    /** classes as "x/Foo" -> body */
    static Map<String, Smali.Cls> tree(String... nameBody) {
        Map<String, String> t = new LinkedHashMap<String, String>();
        for (int i = 0; i < nameBody.length; i += 2)
            t.put(nameBody[i] + ".smali", cls(nameBody[i], nameBody[i + 1]));
        return Smali.fromTexts(t);
    }

    static Map<String, String> map(String... kv) {
        Map<String, String> m = new LinkedHashMap<String, String>();
        for (int i = 0; i < kv.length; i += 2)
            m.put(kv[i], kv[i + 1]);
        return m;
    }

    static final Map<String, String> NONE = map();
    static final String AR = "ar(Ljava/lang/String;)Z", HINT_AR = "Lx/Foo;->" + AR;
    // the stock member, its body on another build (changed, so no exact match), and another body again
    static final String AR_STOCK = method(AR, "const/4 v0, 0x1", "return v0");
    static final String AP_BUILD = method("ap(Ljava/lang/String;)Z", "const/4 v0, 0x0", "return v0");
    static final String KEEP = method("keep()V", "return-void");

    static List<String> learn(Learn m, Map<String, String> c, Map<String, String> mm) {
        return Main.learn(m, c, mm);
    }

    public static void main(String[] a) throws Exception {
        Map<String, Smali.Cls> A = tree("x/Foo", AR_STOCK + KEEP);

        // ---- the ECOHMCSE case: ar is ap on this build and its body changed ----
        Map<String, Smali.Cls> T = tree("x/Foo", AP_BUILD + KEEP);
        Learn m = new Learn(A, T);
        learn(m, NONE, NONE);
        check("without a hint the renamed member stays unpaired", !m.memMap().containsKey(HINT_AR), m.memMap());
        Port.Result r = Port.port(A, tree("x/Foo", method(AR, "const/4 v0, 0x1", "const/4 v1, 0x2", "return v0") + KEEP), T,
                new HashMap<String, String>(), new Names(m.clsMap(), m.memMap(), NONE));
        check("... and the port says method missing", r.conflicts.toString().contains("method missing in target"), r.conflicts);

        m = new Learn(A, T);
        List<String> sk = learn(m, NONE, map(HINT_AR, "ap"));
        check("the hint pairs it", "ap".equals(m.memMap().get(HINT_AR)) && sk.isEmpty(), m.memMap() + " " + sk);
        r = Port.port(A, tree("x/Foo", method(AR, "const/4 v0, 0x1", "const/4 v1, 0x2", "return v0") + KEEP), T,
                new HashMap<String, String>(), new Names(m.clsMap(), m.memMap(), NONE));
        check("... and the port asks for an override of ap instead",
                r.conflicts.toString().contains("target body differs from stock") && !r.conflicts.toString().contains("missing"),
                r.conflicts);

        // ---- one file goes to every build: skipped where it does not fit ----
        m = new Learn(A, tree("x/Foo", method(AR, "const/4 v0, 0x0", "const/4 v1, 0x0", "return v0") + AP_BUILD + KEEP));
        sk = learn(m, NONE, map(HINT_AR, "ap"));
        check("a build that still has ar itself: skipped", !m.memMap().containsKey(HINT_AR) && sk.toString().contains("itself"),
                m.memMap() + " " + sk);

        m = new Learn(A, tree("x/Foo", AR_STOCK + AP_BUILD + KEEP));
        sk = learn(m, NONE, map(HINT_AR, "ap"));
        check("a build where Learn paired ar: skipped", sk.toString().contains("already paired"), sk);

        m = new Learn(A, T);
        sk = learn(m, NONE, map(HINT_AR, "zz"));
        check("a target member that does not exist: skipped",
                !m.memMap().containsKey(HINT_AR) && sk.toString().contains("no such target member"), sk);

        m = new Learn(A, T);
        sk = learn(m, NONE, map("Lx/Foo;->nope()V", "ap"));
        check("a ref member that does not exist: skipped", sk.toString().contains("no such ref member"), sk);

        Map<String, Smali.Cls> A2 = tree("x/Foo", AR_STOCK + method("aq(Ljava/lang/String;)Z", "const/4 v0, 0x2", "return v0") + KEEP);
        m = new Learn(A2, T);
        sk = learn(m, NONE, map(HINT_AR, "ap", "Lx/Foo;->aq(Ljava/lang/String;)Z", "ap"));
        check("two hints for one target member: the second is skipped",
                "ap".equals(m.memMap().get(HINT_AR)) && sk.toString().contains("target already paired"), m.memMap() + " " + sk);

        // ---- a readable name obfuscated on this build: equal bodies never match, a hint does, and run() builds on it ----
        String send = method("OnSendWifiInformation()V", "const/4 v0, 0x3", "return-void");
        String goRef = method("goNow()V", "invoke-virtual {p0}, Lx/Svc;->OnSendWifiInformation()V", "return-void");
        String goTgt = method("goNow()V", "invoke-virtual {p0}, Lx/Svc;->aI()V", "return-void");
        Map<String, Smali.Cls> AS = tree("x/Svc", send + goRef), TS = tree("x/Svc", send.replace("OnSendWifiInformation", "aI") + goTgt);
        m = new Learn(AS, TS);
        learn(m, NONE, NONE);
        check("readable -> obfuscated: no pair without a hint", !m.done.contains(Learn.mk("Lx/Svc;", "goNow()V")), m.memMap());
        m = new Learn(AS, TS);
        sk = learn(m, NONE, map("Lx/Svc;->OnSendWifiInformation()V", "aI"));
        check("readable -> obfuscated: the hint pairs it", "aI".equals(m.memMap().get("Lx/Svc;->OnSendWifiInformation()V")), m.memMap());
        check("... and Learn then pairs its caller", m.done.contains(Learn.mk("Lx/Svc;", "goNow()V")), sk);

        // ---- class hints ----
        String c1 = method("c()V", "const/4 v0, 0x5", "return-void");
        Map<String, Smali.Cls> AC = tree("x/Old", c1 + method("d()V", "const/4 v0, 0x6", "return-void")
                + method("e()V", "const/4 v0, 0x7", "return-void"));
        Map<String, Smali.Cls> TC = tree("x/b", c1.replace("c()V", "h()V") + method("f()V", "const/4 v1, 0x6", "return-void")
                + method("g()V", "const/4 v1, 0x7", "return-void"));
        m = new Learn(AC, TC);
        learn(m, NONE, NONE);
        check("class: no pair without a hint", !m.clsMap().containsKey("Lx/Old;"), m.clsMap());
        m = new Learn(AC, TC);
        sk = learn(m, map("Lx/Old;", "Lx/b;"), NONE);
        check("class: the hint pairs it", "Lx/b;".equals(m.clsMap().get("Lx/Old;")) && sk.isEmpty(), m.clsMap() + " " + sk);
        check("... and Learn then pairs its members", "h".equals(m.memMap().get("Lx/Old;->c()V")), m.memMap());
        Map<String, Smali.Cls> AB = tree("x/Foo", AR_STOCK + KEEP, "x/Old", c1), TB = tree("x/Foo", AP_BUILD + KEEP, "x/b", c1);
        m = new Learn(AB, TB);
        sk = learn(m, map("Lx/Foo;", "Lx/b;"), NONE);
        check("class: one Learn already paired is skipped", !m.clsMap().containsKey("Lx/Foo;") // identity: not listed
                && sk.toString().contains("already paired with Lx/Foo;"), m.clsMap() + " " + sk);
        m = new Learn(tree("x/Foo", AR_STOCK + KEEP, "x/Old", method("z()V", "const/4 v0, 0x9", "return-void")), TB);
        sk = learn(m, map("Lx/Old;", "Lx/Foo;"), NONE);
        check("class: a target class already taken is skipped", !"Lx/Foo;".equals(m.clsMap().get("Lx/Old;"))
                && sk.toString().contains("target already paired"), m.clsMap() + " " + sk);

        // ---- readHints: what people write ----
        // a[0]: a writable folder, for a run on the unit's Dalvik (dalvikvm ... porter.LearnHintTest /data/local/tmp)
        File d = new File(a.length > 0 ? a[0] : System.getProperty("java.io.tmpdir"), "learnhint" + System.nanoTime());
        d.mkdirs();
        Map<String, String> hc = new LinkedHashMap<String, String>(), hm = new LinkedHashMap<String, String>();
        check("no .names files: no hints, cache key unchanged", Main.readHints(d, hc, hm).isEmpty() && hc.isEmpty() && hm.isEmpty(),
                hc + " " + hm);
        Py.writeText(new File(d, "ecohmcse.names"), "# Bluetooth on V013\r\nM\t" + HINT_AR + "\tap\r\nC\tLx/Old;\tLx/b;\r\n\r\nEND\r\n");
        Py.writeText(new File(d, "x.smali"), "M\tLx/Foo;->keep()V\tzz\n");
        String raw = Main.readHints(d, hc, hm);
        check("CRLF, comments, blank and END lines; only .names files", "ap".equals(hm.get(HINT_AR)) && "Lx/b;".equals(hc.get("Lx/Old;"))
                && hm.size() == 1 && hc.size() == 1 && !raw.isEmpty(), hc + " " + hm);
        new File(d, "ecohmcse.names").delete();
        new File(d, "x.smali").delete();
        d.delete();
        File none = new File(d, "missing");
        check("a package with no overrides dir", Main.readHints(none, hc, hm).isEmpty(), "");

        System.out.println(fails == 0 ? "LearnHintTest: all passed" : "LearnHintTest: " + fails + " failed");
        System.exit(fails == 0 ? 0 : 1);
    }
}
