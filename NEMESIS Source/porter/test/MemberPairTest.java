package porter;

import java.io.File;
import java.nio.file.Files;
import java.util.*;

/**
 * A package changes x/Foo's method a() and field f. On the target a() is named b() and f is g, and the class has
 * an a() and an f of its own, with the same shape. The change belongs in b() and g, for smali and fingerprint
 * packs, whichever comes first in the class. Exits 1 on a failure.
 */
public class MemberPairTest {
    static int fails;

    static final String HEAD = "\n.super Ljava/lang/Object;\n.source \"Foo.java\"\n\n";

    static String field(String name, String access) {
        return "." + "field " + access + " " + name + ":I\n\n";
    }

    static String method(String name, boolean patched) {
        return ".method public " + name + "()V\n    .locals 0\n"
                + (patched ? "    invoke-static {}, Lx/Hook;->run()V\n" : "") + "    return-void\n.end method\n\n";
    }

    static void check(boolean ok, String what) {
        System.out.println((ok ? "  ok   " : "  FAIL ") + what);
        if (!ok)
            fails++;
    }

    static String port(boolean fp, File dir, String target) throws Exception {
        Map<String, String> stock = new LinkedHashMap<String, String>(), patched = new LinkedHashMap<String, String>(),
                tgt = new LinkedHashMap<String, String>();
        stock.put("x/Foo.smali", ".class public Lx/Foo;" + HEAD + field("f", "private") + method("a", false));
        patched.put("x/Foo.smali", ".class public Lx/Foo;" + HEAD + field("f", "public") + method("a", true));
        tgt.put("x/Foo.smali", target);
        Map<String, String> cls = new LinkedHashMap<String, String>(), mem = new LinkedHashMap<String, String>();
        cls.put("Lx/Foo;", "Lx/Foo;");
        mem.put("Lx/Foo;->a()V", "b");
        mem.put("Lx/Foo;->f:I", "g");
        Names nm = new Names(cls, mem, new LinkedHashMap<String, String>());
        Port.Result r;
        if (!fp)
            r = Port.port(Tree.of(stock), Tree.of(patched), Tree.of(tgt), new HashMap<String, String>(), nm);
        else {
            Fp.write(dir, "App", stock, patched);
            r = Fp.port(Tree.of(Main.unzipTree(new File(dir, "fp/App.zip"))), Fp.read(new File(dir, "delta/App.delta")),
                    Tree.of(tgt), new HashMap<String, String>(), nm);
        }
        check(r.issues.isEmpty(), "ports without an issue");
        return r.files.get("x/Foo.smali");
    }

    static boolean hooked(String text, String name) {
        int at = text.indexOf(" " + name + "()V");
        return at >= 0 && text.substring(at, text.indexOf(".end method", at)).contains("Lx/Hook;");
    }

    public static void main(String[] a) throws Exception {
        File dir = Files.createTempDirectory("memberpair").toFile();
        for (boolean fp : new boolean[] {false, true})
            for (boolean last : new boolean[] {false, true}) {
                String own = last ? "last" : "first";
                System.out.println((fp ? "fingerprint" : "smali") + " pack, the target's own a() and f come " + own + ":");
                String t = port(fp, dir, ".class public Lx/Foo;" + HEAD
                        + (last ? field("g", "private") + field("f", "private") : field("f", "private") + field("g", "private"))
                        + (last ? method("b", false) + method("a", false) : method("a", false) + method("b", false)));
                check(t != null && hooked(t, "b") && !hooked(t, "a"), "b() has the change, a() is left alone");
                check(t != null && t.contains(".field public g:I") && t.contains(".field private f:I"), "so do g and f");
            }
        System.out.println(fails == 0 ? "MemberPairTest: all passed" : "MemberPairTest: " + fails + " failed");
        System.exit(fails == 0 ? 0 : 1);
    }
}
