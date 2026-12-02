package porter;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Host helper: Main.pack --fp for trees in the head unit's own text. Same steps, but the round-trip
 * check ignores the trailing comment baksmali puts after a constant: that comment depends on
 * DecimalFormat, which differs between the PC's JVM and the unit's Dalvik (floatfix.py writes the
 * unit's). The pack is built from the tree as given, the unit's text.
 *   PackFp <universal dir> <out dir> <ref apk dir> <app>...
 */
public final class PackFp {
    static final Pattern CONST_COMMENT = Pattern.compile("(?m)^(\\s+const(?:-wide)?(?:/high16|/32|/16)? [vp]\\d+, -?0x[0-9a-fA-F]+L?)\\s+#.*$");

    static String bare(String s) {
        return CONST_COMMENT.matcher(s).replaceAll("$1");
    }

    public static void main(String[] a) throws Exception {
        File u = new File(a[0]), out = new File(a[1]), apkDir = new File(a[2]);
        List<String> apps = Arrays.asList(a).subList(3, a.length);
        for (String app : apps) {
            Map<String, String> A = Main.readTree(new File(u, "ref/stock/" + app + "_smali"));
            Map<String, String> rt = Dex.disassemble(Dex.assemble(A, 17), 17);
            if (!rt.keySet().equals(A.keySet())) throw new Exception(app + ": round trip changes the class list");
            for (Map.Entry<String, String> e : A.entrySet())
                if (!bare(e.getValue()).equals(bare(rt.get(e.getKey()))))
                    throw new Exception(app + ": " + e.getKey() + " does not survive smali a/baksmali d -a 17");
            StringBuilder b = new StringBuilder();
            for (Map.Entry<String, String> e : Arsc.resIds(new File(apkDir, app + ".apk")).entrySet())
                b.append(e.getKey()).append(' ').append(e.getValue()).append('\n');
            Py.writeText(new File(out, "ref/" + app + ".res"), b.toString());
            Map<String, String> P = Main.readTree(new File(u, "ref/patched/" + app + "_smali"));
            if (!P.keySet().containsAll(A.keySet())) throw new Exception(app + ": patched tree drops stock classes");
            Main.writeTree(new File(out, "overrides/" + app), Main.readTree(new File(u, "overrides/" + app)));
            Fp.write(out, app, A, P);
            System.out.println(app + " fingerprint " + new File(out, "fp/" + app + ".zip").length() + " bytes, delta "
                    + new File(out, "delta/" + app + ".delta").length() + " bytes");
        }
    }
}
