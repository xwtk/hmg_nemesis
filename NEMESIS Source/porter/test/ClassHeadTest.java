package porter;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.*;

/**
 * A patch that changes x/Foo's .implements, .class or .super line: the port carries members only, so a smali pack's
 * port reports it and a fingerprint pack is not made. A patch that keeps those lines ports as before. Exits 1 on a
 * failure.
 */
public class ClassHeadTest {
    static int fails;

    static final String INIT = "\n.method public constructor <init>()V\n    .registers 1\n"
            + "    invoke-direct {p0}, Ljava/lang/Object;-><init>()V\n    return-void\n.end method\n";
    static final String RUN = "\n.method public run()V\n    .registers 1\n    return-void\n.end method\n";

    static void check(boolean ok, String what) {
        System.out.println((ok ? "  ok   " : "  FAIL ") + what);
        if (!ok)
            fails++;
    }

    static String cls(String head) {
        return ".class public Lx/Foo;\n.super Ljava/lang/Object;\n.source \"Foo.java\"\n" + head + INIT;
    }

    /** the conflicts of a smali pack's port, or the fingerprint pack's refusal (null: made and ported, no conflict) */
    static String port(boolean fp, File dir, String patched) throws Exception {
        Map<String, String> stock = new LinkedHashMap<String, String>(), p = new LinkedHashMap<String, String>();
        stock.put("x/Foo.smali", cls(""));
        p.put("x/Foo.smali", patched);
        Map<String, String> tgt = new LinkedHashMap<String, String>(stock);
        Names nm = new Names(new LinkedHashMap<String, String>(), new LinkedHashMap<String, String>(),
                new LinkedHashMap<String, String>());
        Port.Result r;
        if (!fp)
            r = Port.port(Tree.of(stock), Tree.of(p), Tree.of(tgt), new HashMap<String, String>(), nm);
        else {
            try {
                Fp.write(dir, "App", stock, p);
            } catch (IOException e) {
                return e.getMessage();
            }
            r = Fp.port(Tree.of(Main.unzipTree(new File(dir, "fp/App.zip"))), Fp.read(new File(dir, "delta/App.delta")),
                    Tree.of(tgt), new HashMap<String, String>(), nm);
        }
        return r.conflicts.isEmpty() ? null : r.conflicts.toString();
    }

    public static void main(String[] a) throws Exception {
        File dir = Files.createTempDirectory("classhead").toFile();
        String[][] changes = {
            {"adds .implements", cls(".implements Ljava/lang/Runnable;\n") + RUN},
            {"makes the class final", cls("").replace(".class public ", ".class public final ")},
            {"changes .super", cls("").replace("Ljava/lang/Object;", "Ljava/lang/Thread;")},
        };
        for (boolean fp : new boolean[] {false, true}) {
            String kind = fp ? "fingerprint" : "smali";
            System.out.println(kind + " pack:");
            for (String[] c : changes) {
                String why = port(fp, dir, c[1]);
                check(why != null && why.contains("Lx/Foo;: the patch changes the class's .class, .super or .implements line"),
                        "a patch that " + c[0] + " is refused" + (fp ? " when the pack is made" : ""));
            }
            check(port(fp, dir, cls("") + RUN) == null, "a patch that only adds a method ports");
            check(port(fp, dir, cls("").replace("Foo.java", "Bar.java") + RUN) == null, "so does one that also changes .source");
        }
        System.out.println(fails == 0 ? "ClassHeadTest: all passed" : "ClassHeadTest: " + fails + " failed");
        System.exit(fails == 0 ? 0 : 1);
    }
}
