package porter;

import java.io.File;
import java.nio.file.Files;
import java.util.*;

/**
 * Resource ids the unit numbers differently, in code the patch writes and in a body it changes: every key of a
 * packed-switch keeps its resource (a gap between cases needs none), a const/high16 whose id gets a low half
 * becomes a const, for smali and fingerprint packs. Exits 1 on a failure.
 */
public class ResIdTest {
    static int fails;

    static final String HEAD = ".class public Lx/Foo;\n.super Ljava/lang/Object;\n.source \"Foo.java\"\n";
    static final String INIT = "\n.method public constructor <init>()V\n    .registers 1\n"
            + "    invoke-direct {p0}, Ljava/lang/Object;-><init>()V\n    return-void\n.end method\n";

    static void check(boolean ok, String what) {
        System.out.println((ok ? "  ok   " : "  FAIL ") + what);
        if (!ok)
            fails++;
    }

    /** name(I)I: a packed-switch from first over three keys, returning 1, 2, 3; hook: a call before it */
    static String sw(String name, String first, boolean hook) {
        return "\n.method public " + name + "(I)I\n    .registers 3\n" + (hook ? "    invoke-static {}, Lx/Hook;->run()V\n" : "")
                + "    packed-switch p1, :pswitch_data_0\n    const/4 v0, 0x0\n    return v0\n"
                + "    :pswitch_0\n    const/4 v0, 0x1\n    return v0\n    :pswitch_1\n    const/4 v0, 0x2\n    return v0\n"
                + "    :pswitch_2\n    const/4 v0, 0x3\n    return v0\n    :pswitch_data_0\n    .packed-switch " + first + "\n"
                + "        :pswitch_0\n        :pswitch_1\n        :pswitch_2\n    .end packed-switch\n.end method\n";
    }

    /** skip(I)I: cases 0x7f0d0010 and 0x7f0d0012 return 1 and 3; the key between them goes on to "return 0" */
    static String gapped() {
        return "\n.method public skip(I)I\n    .registers 3\n    packed-switch p1, :pswitch_data_0\n"
                + "    :pswitch_0\n    const/4 v0, 0x0\n    return v0\n    :pswitch_1\n    const/4 v0, 0x1\n    return v0\n"
                + "    :pswitch_2\n    const/4 v0, 0x3\n    return v0\n    :pswitch_data_0\n    .packed-switch 0x7f0d0010\n"
                + "        :pswitch_1\n        :pswitch_0\n        :pswitch_2\n    .end packed-switch\n.end method\n";
    }

    static String high16(String name, String value) {
        return "\n.method public " + name + "()I\n    .registers 2\n    const/high16 v0, " + value + "\n    return v0\n"
                + ".end method\n";
    }

    static Map<String, String> res(String... kv) {
        Map<String, String> m = new LinkedHashMap<String, String>();
        for (int i = 0; i < kv.length; i += 2)
            m.put(kv[i], kv[i + 1]);
        return m;
    }

    static Port.Result port(boolean fp, File dir, String stock, String patched, String target, Map<String, String> res)
            throws Exception {
        Map<String, String> s = new LinkedHashMap<String, String>(), p = new LinkedHashMap<String, String>(),
                t = new LinkedHashMap<String, String>();
        s.put("x/Foo.smali", stock);
        p.put("x/Foo.smali", patched);
        t.put("x/Foo.smali", target);
        Names nm = new Names(new LinkedHashMap<String, String>(), new LinkedHashMap<String, String>(), res);
        if (!fp)
            return Port.port(Tree.of(s), Tree.of(p), Tree.of(t), new HashMap<String, String>(), nm);
        Fp.write(dir, "App", s, p);
        return Fp.port(Tree.of(Main.unzipTree(new File(dir, "fp/App.zip"))), Fp.read(new File(dir, "delta/App.delta")),
                Tree.of(t), new HashMap<String, String>(), nm);
    }

    /** the class as the unit's dex has it, or null when it does not assemble */
    static String dex(String text) {
        Map<String, String> files = new LinkedHashMap<String, String>();
        files.put("x/Foo.smali", text);
        try {
            return Dex.disassemble(Dex.assemble(files, 18), 18).get("x/Foo.smali");
        } catch (Exception e) {
            System.out.println("  (does not assemble: " + e.getMessage() + ")");
            return null;
        }
    }

    /** what method name returns for key, read from its sparse-switch in a disassembled class; -1 if not there */
    static int value(String smali, String name, String key) {
        int m = smali.indexOf(" " + name + "(I)I"), at = smali.indexOf("        " + key + " -> ", m);
        if (m < 0 || at < 0 || at > smali.indexOf(".end method", m))
            return -1;
        String label = smali.substring(at + 12 + key.length(), smali.indexOf('\n', at)).trim();
        int def = smali.indexOf("\n    " + label + "\n", m), c = smali.indexOf("const/4 v0, 0x", def);
        return def < 0 || c < 0 ? -1 : Integer.parseInt(smali.substring(c + 14, smali.indexOf('\n', c)).trim(), 16);
    }

    public static void main(String[] a) throws Exception {
        File dir = Files.createTempDirectory("resid").toFile();
        Map<String, String> apart = res("0x7f0a0010", "0x7f0a0020", "0x7f0a0011", "0x7f0a0035", "0x7f0a0012", "0x7f0a0021",
                "0x7f0b0000", "0x7f0b0010", "0x7f0b0001", "0x7f0b0011", "0x7f0b0002", "0x7f0b0012",
                "0x7f020000", "0x7f020005", "0x7f030000", "0x7f040000");
        for (boolean fp : new boolean[] {false, true}) {
            System.out.println((fp ? "fingerprint" : "smali") + " pack, code the patch adds:");
            String added = sw("onClick", "0x7f0a0010", false) + sw("keep", "0x7f0b0000", false) + high16("icon", "0x7f020000")
                    + high16("mark", "0x7f030000") + high16("inf", "0x7f800000");
            Port.Result r = port(fp, dir, HEAD + INIT, HEAD + INIT + added, HEAD + INIT, apart);
            String out = r.files.get("x/Foo.smali"), back = dex(out);
            check(r.conflicts.isEmpty(), "ports without an issue " + r.conflicts);
            check(back != null, "the class assembles");
            back = back == null ? "" : back;
            check(value(back, "onClick", "0x7f0a0020") == 1 && value(back, "onClick", "0x7f0a0035") == 2
                    && value(back, "onClick", "0x7f0a0021") == 3, "a switch on ids the unit numbers apart: each key keeps its id");
            check(out.contains(".packed-switch 0x7f0b0010") && !back.contains("0x7f0b0011 ->"),
                    "one on ids still in a row stays a packed-switch");
            check(back.contains("const v0, 0x7f020005"), "const/high16 of an id with a low half becomes const");
            check(out.contains("const/high16 v0, 0x7f040000") && out.contains("const/high16 v0, 0x7f800000"),
                    "const/high16 of an id without one, and of a number, stay");
            r = port(fp, dir, HEAD + INIT, HEAD + INIT + sw("gap", "0x7f0c0000", false), HEAD + INIT,
                    res("0x7f0c0000", "0x7f0c0003", "0x7f0c0001", "", "0x7f0c0002", "0x7f0c0004"));
            check(r.conflicts.toString().contains("resource 0x7f0c0001 has no counterpart"),
                    "a key with no id on the unit is reported");
            String[][] spelt = {{"inside", "a blank line and a comment in the payload"},
                    {"around", "a comment before the payload and after the switch"},
                    {"tight", "no space after the switch's comma"}, {"tabs", "tabs for spaces"}};
            for (String[] v : spelt) {
                String name = v[0], m = sw(name, "0x7f0a0010", false), use = "packed-switch p1, :pswitch_data_0\n";
                if (name.equals("inside"))
                    m = m.replace("        :pswitch_1\n", "\n        # two\n        :pswitch_1\n");
                else if (name.equals("around"))
                    m = m.replace("    :pswitch_data_0\n", "    :pswitch_data_0\n    # the keys\n")
                            .replace(use, "packed-switch p1, :pswitch_data_0    # by id\n");
                else if (name.equals("tight"))
                    m = m.replace(use, "packed-switch p1,:pswitch_data_0\n");
                else
                    m = m.replace(use, "packed-switch\tp1,\t:pswitch_data_0\n").replace(".packed-switch 0x", ".packed-switch\t0x");
                r = port(fp, dir, HEAD + INIT, HEAD + INIT + m, HEAD + INIT, apart);
                back = dex(r.files.get("x/Foo.smali"));
                check(r.conflicts.isEmpty() && back != null && value(back, name, "0x7f0a0020") == 1
                        && value(back, name, "0x7f0a0035") == 2 && value(back, name, "0x7f0a0021") == 3,
                        v[1] + ": the same keys " + r.conflicts);
            }
            for (String to12 : new String[] {"0x7f0d0022", "0x7f0d0030"}) {
                r = port(fp, dir, HEAD + INIT, HEAD + INIT + gapped(), HEAD + INIT,
                        res("0x7f0d0010", "0x7f0d0020", "0x7f0d0011", "", "0x7f0d0012", to12));
                out = r.files.get("x/Foo.smali");
                back = dex(out);
                back = back == null ? "" : back;
                check(r.conflicts.isEmpty() && (to12.endsWith("22") ? out.contains(".packed-switch 0x7f0d0020")
                        : value(back, "skip", "0x7f0d0020") == 1 && value(back, "skip", to12) == 3 && !back.contains("0x7f0d0011 ->")),
                        "a gap between cases needs no id on the unit, " + (to12.endsWith("22") ? "ids in a row" : "ids apart")
                        + " " + r.conflicts);
            }
            r = port(fp, dir, HEAD + INIT, HEAD + INIT + gapped().replace("p1, :", "p1,:"), HEAD + INIT,
                    res("0x7f0d0010", "0x7f0d0020", "0x7f0d0011", "", "0x7f0d0012", "0x7f0d0030"));
            back = dex(r.files.get("x/Foo.smali"));
            check(r.conflicts.isEmpty() && back != null && value(back, "skip", "0x7f0d0030") == 3,
                    "and with no space after the switch's comma " + r.conflicts);

            System.out.println((fp ? "fingerprint" : "smali") + " pack, a switch in a body the patch changes:");
            String stock = HEAD + INIT + sw("pick", "0x7f0a0010", false), patched = HEAD + INIT + sw("pick", "0x7f0a0010", true);
            r = port(fp, dir, stock, patched, HEAD + INIT + sw("pick", "0x7f0a0020", false),
                    res("0x7f0a0010", "0x7f0a0020", "0x7f0a0011", "0x7f0a0021", "0x7f0a0012", "0x7f0a0022"));
            out = r.files.get("x/Foo.smali");
            check(r.conflicts.isEmpty() && out.contains("Lx/Hook;->run()V") && out.contains(".packed-switch 0x7f0a0020"),
                    "ids in a row on both sides: merged, the switch as the unit had it");
            r = port(fp, dir, stock, patched, HEAD + INIT + sw("pick", "0x7f0a0020", false), apart);
            check(r.conflicts.toString().contains("pick(I)I: target body differs from stock"),
                    "the unit's ids in a row are not stock's: the body differs from stock");
        }
        System.out.println(fails == 0 ? "ResIdTest: all passed" : "ResIdTest: " + fails + " failed");
        System.exit(fails == 0 ? 0 : 1);
    }
}
