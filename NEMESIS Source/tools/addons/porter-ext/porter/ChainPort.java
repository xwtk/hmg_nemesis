package porter;

import java.io.File;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Host helper (not shipped): the port step LivePatch runs for the second package of a chain, on smali.
 *
 *   ChainPort <pack> <app> <apk> <out dir> <stock smali dir> [<overlay smali dir>...]
 *
 * The target is the stock tree with each overlay's classes on top (the output of the packages below).
 * Same calls as Main.device: same-build check, Learn when needed, Fp.port with the pack's overrides,
 * then Fp.refCheck. Writes the changed classes to <out dir> and exits 1 on conflicts or refs.
 */
public final class ChainPort {
    public static void main(String[] a) throws Exception {
        File pk = new File(a[0]), apk = new File(a[2]), out = new File(a[3]);
        String app = a[1];
        Map<String, String> tgt = new LinkedHashMap<String, String>(Main.readTree(new File(a[4])));
        for (String d : Arrays.asList(a).subList(5, a.length)) tgt.putAll(Main.readTree(new File(d)));
        Fp.Delta delta = Fp.read(new File(pk, "delta/" + app + ".delta"));
        Map<String, String> stock = Main.unzipTree(new File(pk, "fp/" + app + ".zip"));
        Map<String, Smali.Cls> A = Smali.fromTexts(stock);
        Set<String> same = Fp.same(pk, app, tgt);
        Map<String, String> cls = new LinkedHashMap<String, String>(), mem = new LinkedHashMap<String, String>();
        if (same.size() != A.size()) {
            Learn m = new Learn(A, Fp.learnTree(tgt));
            m.run();
            cls = m.clsMap();
            mem = m.memMap();
        }
        Map<String, String> res = Main.refRes(pk, app, apk);
        Port.Result r = Fp.port(A, delta, Smali.fromTexts(tgt), Port.loadOverrides(new File(pk, "overrides/" + app)),
                new Names(cls, mem, res));
        List<String> bad = Fp.refCheck(A, delta, Smali.fromTexts(tgt), cls, new Names(cls, mem, res), r); // main's porter
        if (!bad.isEmpty()) System.out.println("refs: " + bad);
        Map<String, String> ch = new LinkedHashMap<String, String>();
        for (Map.Entry<String, String> e : r.files.entrySet())
            if (!e.getValue().equals(tgt.get(e.getKey()))) ch.put(e.getKey(), e.getValue());
        Main.writeTree(out, ch);
        System.out.println(app + " identical " + same.size() + "/" + A.size() + " conflicts " + r.conflicts + " refs_differ " + bad.size()
                + " changed " + ch.size());
        System.exit(r.conflicts.isEmpty() && bad.isEmpty() ? 0 : 1);
    }
}
