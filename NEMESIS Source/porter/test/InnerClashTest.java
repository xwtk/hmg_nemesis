package porter;

import java.io.File;
import java.nio.file.Files;
import java.util.*;

/**
 * A package adds the inner class x/Foo$1 to a class that is e/b on the target, where the package below already
 * added an e/b$1. Main renames the new class (newcls -> e/b$1$nms1, as renameOk does) and ports again: that
 * round must keep the rename, for smali and fingerprint packs. Exits 1 on a failure.
 */
public class InnerClashTest {
    static int fails;

    static final String INIT = ".method public constructor <init>()V\n    .locals 0\n"
            + "    invoke-direct {p0}, Ljava/lang/Object;-><init>()V\n    return-void\n.end method\n";
    static final String FOO = ".class public Lx/Foo;\n.super Ljava/lang/Object;\n.source \"Foo.java\"\n\n# direct methods\n" + INIT;
    static final String MAKE = "\n# virtual methods\n.method public make()Ljava/lang/Object;\n    .locals 1\n"
            + "    new-instance v0, Lx/Foo$1;\n    invoke-direct {v0, p0}, Lx/Foo$1;-><init>(Lx/Foo;)V\n"
            + "    return-object v0\n.end method\n";
    static final String INNER = ".class Lx/Foo$1;\n.super Ljava/lang/Object;\n.source \"Foo.java\"\n\n"
            + "# instance fields\n.field final synthetic this$0:Lx/Foo;\n\n# direct methods\n"
            + ".method constructor <init>(Lx/Foo;)V\n    .locals 0\n    iput-object p1, p0, Lx/Foo$1;->this$0:Lx/Foo;\n"
            + "    invoke-direct {p0}, Ljava/lang/Object;-><init>()V\n    return-void\n.end method\n";
    static final String EB = ".class public Le/b;\n.super Ljava/lang/Object;\n.source \"Foo.java\"\n\n# direct methods\n" + INIT;
    static final String BELOW = ".class Le/b$1;\n.super Ljava/lang/Object;\n.source \"Foo.java\"\n\n"
            + "# direct methods\n.method constructor <init>()V\n    .locals 1\n    const-string v0, \"below\"\n"
            + "    invoke-direct {p0}, Ljava/lang/Object;-><init>()V\n    return-void\n.end method\n";

    static void check(boolean ok, String what) {
        System.out.println((ok ? "  ok   " : "  FAIL ") + what);
        if (!ok)
            fails++;
    }

    static Port.Result port(boolean fp, File dir, Map<String, String> tgt, Map<String, String> rcls) throws Exception {
        Map<String, String> stock = new LinkedHashMap<String, String>(), patched = new LinkedHashMap<String, String>();
        stock.put("x/Foo.smali", FOO);
        patched.put("x/Foo.smali", FOO + MAKE);
        patched.put("x/Foo$1.smali", INNER);
        Map<String, String> cls = new LinkedHashMap<String, String>(); // as Main's c2: learned names, then its renames
        cls.put("Lx/Foo;", "Le/b;");
        cls.putAll(rcls);
        Names nm = new Names(cls, new LinkedHashMap<String, String>(), new LinkedHashMap<String, String>());
        if (!fp)
            return Port.port(Tree.of(stock), Tree.of(patched), Tree.of(tgt), new HashMap<String, String>(), nm);
        Fp.write(dir, "App", stock, patched);
        return Fp.port(Tree.of(Main.unzipTree(new File(dir, "fp/App.zip"))), Fp.read(new File(dir, "delta/App.delta")),
                Tree.of(tgt), new HashMap<String, String>(), nm);
    }

    static String[] newcls(Port.Result r) {
        for (String[] is : r.issues)
            if (is[0].equals("newcls"))
                return is;
        return null;
    }

    /** the path of cls in the port's output, null if the port did not write it */
    static String path(Port.Result r, String cls) {
        for (Map.Entry<String, String> e : r.files.entrySet())
            if (e.getValue().startsWith(".class ") && e.getValue().split("\n", 2)[0].endsWith(" " + cls))
                return e.getKey();
        return null;
    }

    static String file(Port.Result r, String cls) {
        String p = path(r, cls);
        return p == null ? null : r.files.get(p);
    }

    public static void main(String[] a) throws Exception {
        File dir = Files.createTempDirectory("innerclash").toFile();
        for (boolean fp : new boolean[] {false, true}) {
            String kind = fp ? "fingerprint pack" : "smali pack";
            Map<String, String> tgt = new LinkedHashMap<String, String>();
            tgt.put("e/b.smali", EB);
            System.out.println(kind + ", nothing below:");
            Port.Result r = port(fp, dir, tgt, Collections.<String, String>emptyMap());
            String eb = file(r, "Le/b;");
            check(newcls(r) == null && file(r, "Le/b$1;") != null, "the new class is e/b$1");
            check(eb != null && eb.contains("new-instance v0, Le/b$1;"), "e/b makes an e/b$1");

            tgt.put("e/b$1.smali", BELOW);
            System.out.println(kind + ", the package below added e/b$1:");
            r = port(fp, dir, tgt, Collections.<String, String>emptyMap());
            String[] is = newcls(r);
            check(is != null && is[1].equals("Lx/Foo$1;") && is[3].equals("Le/b$1;"), "first round: x/Foo$1 clashes with e/b$1");
            if (is == null)
                continue;
            String nn = is[3].substring(0, is[3].length() - 1) + "$nms1;";
            r = port(fp, dir, tgt, Collections.singletonMap("Lx/Foo$1;", nn));
            eb = file(r, "Le/b;");
            String mine = file(r, nn), below = file(r, "Le/b$1;");
            check(newcls(r) == null, "second round: no clash");
            check(mine != null && mine.contains("iput-object p1, p0, " + nn + "->this$0:Le/b;"), "the new class is " + nn);
            check("e/b$1$nms1.smali".equals(path(r, nn)), "in its own file, e/b$1$nms1.smali");
            check(eb != null && eb.contains("new-instance v0, " + nn) && !eb.contains("Le/b$1;-><init>"), "e/b makes a " + nn);
            // a fingerprint port lists only the files it changes
            check(below == null ? fp && !r.files.containsKey("e/b$1.smali") : below.contains("\"below\""),
                    "the package below's e/b$1 is left as it was");
        }
        System.out.println(fails == 0 ? "InnerClashTest: all passed" : "InnerClashTest: " + fails + " failed");
        System.exit(fails == 0 ? 0 : 1);
    }
}
