package porter;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * usage: porter regress <universal dir> <tag> <out dir>   build.py's app half from tgt/<tag>/smali, into <out dir>
 *        porter deodex <odex> <out dir> <class path dir>...   fetch.py's smali tree for one odex
 *        porter batch <pack dir> <jobs file> <class path dir>...   device for each "app odex apk dz report" line, one VM
 *        porter selftest
 *        porter pack <universal dir> <out dir> <ref apk dir> <app>...   the pack tree for a package (ref dexes, res ids, patched files)
 *        porter pack --fp <universal dir> <out dir> <ref apk dir> <app>...   the same as a fingerprint pack (no stock code, metadata 1.3)
 *        porter convert <pack dir> <out dir> <app>...   a smali pack's apps as a fingerprint pack
 *        porter serve <class path dir>...   LivePatch: one "port\t..." request per stdin line, protocol on stdout
 *        porter device <pack dir> <app> <odex> <apk> <out.dz> <report.json> <class path dir>...
 *               on the unit: port one stock odex; exit 1 (report kept) on conflicts or unresolved refs
 */
public final class Main {
    static final String[] APPS = {"HKMC_DiPO", "Iap2ServerApp", "Bluetooth", "PhoneProjection", "HKMC_GPM", "HKMC_Navi_ExSL"};

    public static void main(String[] a) throws Exception {
        if (a.length == 1 && a[0].equals("selftest")) {
            Merge.selfCheck();
            System.out.println("selftest ok");
        } else if (a.length == 4 && a[0].equals("regress")) {
            regress(new File(a[1]), a[2], new File(a[3]));
        } else if (a.length >= 6 && a[0].equals("pack") && a[1].equals("--fp")) {
            pack(new File(a[2]), new File(a[3]), new File(a[4]), Arrays.asList(a).subList(5, a.length), true);
        } else if (a.length >= 5 && a[0].equals("pack")) {
            pack(new File(a[1]), new File(a[2]), new File(a[3]), Arrays.asList(a).subList(4, a.length), false);
        } else if (a.length >= 4 && a[0].equals("convert")) {
            Fp.convert(new File(a[1]), new File(a[2]), Arrays.asList(a).subList(3, a.length));
        } else if (a.length >= 2 && a[0].equals("serve")) {
            serve(Arrays.asList(a).subList(1, a.length));
        } else if (a.length >= 8 && a[0].equals("device")) {
            System.exit(device(new File(a[1]), a[2], new File(a[3]), new File(a[4]), new File(a[5]), new File(a[6]),
                    Arrays.asList(a).subList(7, a.length)) ? 0 : 1);
        } else if (a.length >= 4 && a[0].equals("batch")) {
            System.exit(batch(new File(a[1]), new File(a[2]), Arrays.asList(a).subList(3, a.length)) ? 0 : 1);
        } else if (a.length >= 4 && a[0].equals("deodex")) {
            writeTree(new File(a[2]), Dex.target(new File(a[1]), Arrays.asList(a).subList(3, a.length)));
        } else {
            System.err.println("usage: porter regress <universal> <tag> <out> | deodex <odex> <out> <dir>... | selftest");
            System.exit(2);
        }
    }

    static Map<String, String> resMap(File refApk, File tgtApk) throws IOException {
        Map<String, String> r = Arsc.resIds(refApk), t = Arsc.resIds(tgtApk), out = new LinkedHashMap<String, String>();
        for (Map.Entry<String, String> e : r.entrySet())
            out.put(e.getValue(), t.containsKey(e.getKey()) ? t.get(e.getKey()) : "");
        return out;
    }

    /** ref/<app>.res (name id per line) against the unit's apk: ref id -> unit id, "" when the unit has none */
    static Map<String, String> refRes(File pk, String app, File apk) throws IOException {
        Map<String, String> t = Arsc.resIds(apk), res = new LinkedHashMap<String, String>();
        for (String l : Py.readText(new File(pk, "ref/" + app + ".res")).split("\n")) {
            int sp = l.indexOf(' ');
            if (sp > 0)
                res.put(l.substring(sp + 1), t.containsKey(l.substring(0, sp)) ? t.get(l.substring(0, sp)) : "");
        }
        return res;
    }

    static void regress(File u, String tag, File out) throws Exception {
        Map<String, Object> rep = new LinkedHashMap<String, Object>();
        for (String app : APPS) {
            long t0 = System.currentTimeMillis();
            Map<String, Smali.Cls> A = Smali.loadTree(new File(u, "ref/stock/" + app + "_smali"));
            Map<String, Smali.Cls> P = Smali.loadTree(new File(u, "ref/patched/" + app + "_smali"));
            File tdir = new File(u, "tgt/" + tag + "/smali/" + app);
            Learn m = new Learn(A, Smali.loadTree(tdir));
            Map<String, String> hc = new LinkedHashMap<String, String>(), hm = new LinkedHashMap<String, String>();
            readHints(new File(u, "overrides/" + app), hc, hm);
            learn(m, hc, hm);
            Py.writeText(new File(out, app + ".names.json"), Py.json(m.names(), 0));
            Map<String, String> res = resMap(new File(u, "tgt/ev6_usa/system/app/" + app + ".apk"),
                    new File(u, "tgt/" + tag + "/system/app/" + app + ".apk"));
            Map<String, String> cls = m.clsMap(), mem = m.memMap();
            Port.Result r = Port.port(A, P, Smali.loadTree(tdir), Port.loadOverrides(new File(u, "overrides/" + app)),
                    new Names(cls, mem, res));
            List<String> bad = RefCheck.check(A, P, Smali.loadTree(tdir), new Names(cls, mem, res), r);
            r.report.put("refs_differ", bad);
            File sm = new File(out, app + "_smali");
            writeTree(sm, r.files);
            if (r.conflicts.isEmpty())
                Py.writeBytes(new File(out, app + ".dex"), Dex.assemble(r.files, 18));
            rep.put(app, r.report);
            System.out.println(tag + " " + app + " conflicts " + r.conflicts.size() + " refs_differ " + bad.size() + " "
                    + (System.currentTimeMillis() - t0) + " ms");
        }
        Py.writeText(new File(out, "report.json"), Py.json(rep, 1));
    }

    /** stock ref trees as api-17 dexes (only if they disassemble back byte-identical), ref res ids, patched delta */
    /** fp: fp/ + delta/ (metadata 1.3, no stock code) instead of ref/<app>.zip + patched/ */
    static void pack(File u, File out, File apkDir, List<String> apps, boolean fp) throws IOException {
        for (String app : apps) {
            Map<String, String> A = readTree(new File(u, "ref/stock/" + app + "_smali"));
            Map<String, String> rt = Dex.disassemble(Dex.assemble(A, 17), 17);
            if (!rt.equals(A))
                throw new IOException(app + ": ref/stock does not survive smali a/baksmali d -a 17");
            StringBuilder b = new StringBuilder();
            for (Map.Entry<String, String> e : Arsc.resIds(new File(apkDir, app + ".apk")).entrySet())
                b.append(e.getKey()).append(' ').append(e.getValue()).append('\n');
            Py.writeText(new File(out, "ref/" + app + ".res"), b.toString());
            Map<String, String> P = readTree(new File(u, "ref/patched/" + app + "_smali")), delta = new LinkedHashMap<String, String>();
            if (!P.keySet().containsAll(A.keySet()))
                throw new IOException(app + ": patched tree drops stock classes");
            writeTree(new File(out, "overrides/" + app), readTree(new File(u, "overrides/" + app)));
            if (fp) {
                Fp.write(out, app, rt, P);
                System.out.println(app + " fingerprint " + new File(out, "fp/" + app + ".zip").length() + " bytes, delta "
                        + new File(out, "delta/" + app + ".delta").length() + " bytes");
                continue;
            }
            byte[] zip = zipTree(rt); // the order the unit used to get from baksmali d
            Py.writeBytes(new File(out, "ref/" + app + ".zip"), zip);
            for (Map.Entry<String, String> e : P.entrySet())
                if (!e.getValue().equals(A.get(e.getKey())))
                    delta.put(e.getKey(), e.getValue());
            writeTree(new File(out, "patched/" + app), delta);
            System.out.println(app + " ref " + zip.length + " bytes, " + delta.size() + " patched files");
        }
    }

    /** regress for one app on the unit, from the pack dir and the live odex/apk; the dz is written only on success */
    /**
     * PORTER_CACHE=<dir>: Learn's answer for one pack on one stock file, keyed by what Learn reads: the pack's reference
     * texts (ref), the odex's md5 and hints (readHints()' text). part (need not null): also the names the patch uses, in
     * the order runFor gets them, and the overrides, whose names a port adds; these must not pass for the whole app's.
     * The patch itself is not in it: an update that changes a patch but not the names it uses keeps them.
     * Entries are only deleted by LivePatch's cache trim.
     */
    static File namesFile(String app, boolean fp, Set<String> need, Map<String, String> ref, Map<String, String> overrides,
            String odexMd5, String hints) throws IOException {
        // learn3: bump when Learn's answer can change
        StringBuilder head = new StringBuilder("learn3\0serve\0").append(fp ? "fp\0" : "ref\0").append(odexMd5).append('\0')
                .append(hints).append('\0');
        if (need != null) {
            head.append("part\0");
            for (String x : need)
                head.append(x).append('\n'); // a name holds no line break
        }
        return cacheFile(app, head.toString(), ref, need != null ? overrides : java.util.Collections.<String, String>emptyMap());
    }

    /** <key>.open beside the names: runFor left the names the patch uses open for this key, and would again */
    static File openFile(File names) {
        String n = names.getName();
        return new File(names.getParentFile(), n.substring(0, n.length() - ".names".length()) + ".open");
    }

    /** the cache file for the key head plus ref and overrides, by content; null without PORTER_CACHE */
    static File cacheFile(final String app, String head, Map<String, String> ref, Map<String, String> overrides)
            throws IOException {
        final String dir = System.getenv("PORTER_CACHE");
        if (dir == null)
            return null;
        try {
            java.security.MessageDigest d = java.security.MessageDigest.getInstance("SHA-1");
            d.update(head.getBytes("UTF-8"));
            List<Map<String, String>> sides = new ArrayList<Map<String, String>>();
            sides.add(new java.util.TreeMap<String, String>(ref)); // zip order must not change the key
            sides.add(new java.util.TreeMap<String, String>(overrides));
            for (Map<String, String> side : sides)
                for (Map.Entry<String, String> e : side.entrySet()) {
                    d.update((e.getKey() + "\0").getBytes("UTF-8"));
                    d.update(e.getValue().getBytes("UTF-8"));
                    d.update((byte) 0);
                }
            StringBuilder h = new StringBuilder();
            for (byte b : d.digest())
                h.append(String.format("%02x", b & 255));
            return new File(dir, app + "." + h + ".names");
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    static boolean loadNames(File f, Map<String, String> cls, Map<String, String> mem, Set<String> used) {
        String t;
        try {
            t = Py.readText(f);
        } catch (IOException e) {
            return false; // none, or the other port's cache trim took it: relearn
        }
        Map<String, String> c = new LinkedHashMap<String, String>(), m = new LinkedHashMap<String, String>();
        Set<String> u = new java.util.LinkedHashSet<String>();
        for (String l : t.split("\n")) {
            String[] x = l.split("\t", 3);
            if (x.length == 3 && x[0].equals("C"))
                c.put(x[1], x[2]);
            else if (x.length == 3 && x[0].equals("M"))
                m.put(x[1], x[2]);
            else if (x.length > 1 && x[0].equals("O"))
                u.add(x.length == 2 ? x[1] : x[1] + "\0" + x[2]);
            else if (!l.equals("END"))
                return false; // truncated or foreign: relearn
        }
        if (!t.endsWith("END\n"))
            return false;
        cls.putAll(c);
        mem.putAll(m);
        used.addAll(u);
        return true;
    }

    static String namesText(Map<String, String> cls, Map<String, String> mem, Set<String> used) {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, String> e : cls.entrySet())
            b.append("C\t").append(e.getKey()).append('\t').append(e.getValue()).append('\n');
        for (Map.Entry<String, String> e : mem.entrySet())
            b.append("M\t").append(e.getKey()).append('\t').append(e.getValue()).append('\n');
        for (String x : used)
            b.append("O\t").append(x.replace('\0', '\t')).append('\n');
        b.append("END\n");
        return b.toString();
    }

    /** by a temp file and a rename: a cut write leaves no half file under f's name */
    static void write(File f, String t) throws IOException {
        f.getParentFile().mkdirs();
        File tmp = new File(f.getPath() + ".tmp");
        Py.writeBytes(tmp, t.getBytes("UTF-8"));
        tmp.renameTo(f);
    }

    /** serve's new cache file: to PORTER_NEW, then "C names" has LivePatch move it into the cache */
    static void keep(File cache, String t) throws IOException {
        String nw = System.getenv("PORTER_NEW");
        File f = nw != null ? new File(nw, cache.getName()) : cache;
        write(f, t);
        if (nw != null)
            proto("C names " + f.getPath());
    }

    /** an open mark that a cut write left short is not one: the port learns as it would without it */
    static boolean wasOpen(File f) {
        try {
            return Py.readText(f).equals("open\n");
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * overrides/<app>/*.names: name hints the package ships, in namesText's format (C/M lines; END, blank and other
     * lines are ignored, since people write these). Returns the files' text for cacheFile(), "" if none.
     */
    static String readHints(File dir, Map<String, String> cls, Map<String, String> mem) throws IOException {
        String[] names = dir.list();
        if (names == null)
            return "";
        java.util.Arrays.sort(names); // the cache key must not depend on listing order
        StringBuilder raw = new StringBuilder();
        for (String n : names) {
            if (!n.endsWith(".names"))
                continue;
            String t = Py.readText(new File(dir, n));
            raw.append(n).append('\0').append(t).append('\0');
            for (String l : t.split("\n")) { // readText already made CRLF \n
                String[] x = l.split("\t", 3);
                if (x.length == 3 && x[0].equals("C"))
                    cls.put(x[1], x[2]);
                else if (x.length == 3 && x[0].equals("M"))
                    mem.put(x[1], x[2]);
            }
        }
        return raw.toString();
    }

    /** Learn, then the package's name hints where it left a gap, then Learn again to build on them; returns the hints not applied */
    static List<String> learn(Learn m, Map<String, String> hc, Map<String, String> hm) {
        m.run();
        List<String> skipped = new ArrayList<String>();
        if (hc.isEmpty() && hm.isEmpty())
            return skipped;
        int n = m.hints(hc, hm, skipped);
        System.out.println("  name hints: " + n + " applied, " + skipped.size() + " not");
        for (String s : skipped)
            System.out.println("    hint not applied: " + s);
        if (n > 0)
            m.run();
        return skipped;
    }

    /** baksmali's "# <double>" note on const lines comes out differently on Dalvik than on the JDK */
    static final java.util.regex.Pattern CONST_NOTE = java.util.regex.Pattern.compile("(?m)^(    const[^\"\n]*?)    # [^\n]*$");

    static boolean sameText(String a, String b) {
        if (b == null)
            return false;
        if (a.equals(b))
            return true;
        return CONST_NOTE.matcher(a).replaceAll("$1").equals(CONST_NOTE.matcher(b).replaceAll("$1"));
    }

    /** The Manager's running row: $PORTER_UI is NEMESIS's session dir (ui.status, ui.progress percent). */
    static void ui(String app, String step, int pct) {
        String d = System.getenv("PORTER_UI");
        if (d == null)
            return;
        try {
            if (!"0".equals(System.getenv("PORTER_UI_STATUS")))
                Py.writeText(new File(d, "ui.status"), app + ": " + step + "\n");
            Py.writeText(new File(d, "ui.progress"), "0 100 " + pct + "\n");
        } catch (IOException ignored) {
        }
    }

    static boolean device(File pk, String app, File odex, File apk, File dz, File report, List<String> dirs)
            throws IOException {
        // shortcut: the bar moves at step boundaries only (shares measured for Iap2 on TCG), add ticks inside Port/assemble if users read it as hung
        ui(app, "reading stock", 0);
        long t0 = System.currentTimeMillis();
        org.jf.dexlib2.iface.DexFile deo = Dex.deodexCached(odex, dirs);
        long ta = System.currentTimeMillis(), tb = ta;
        ui(app, "reading classes", 33);
        Map<String, String> tgt = Dex.text(deo); // what fetch.py's assemble/disassemble round trip gives, see Dex.target
        ui(app, "matching names", 42);
        long tc = System.currentTimeMillis();
        boolean fp = Fp.isPack(pk, app);
        Fp.Delta delta = fp ? Fp.read(new File(pk, "delta/" + app + ".delta")) : null;
        Map<String, String> stock = unzipTree(new File(pk, (fp ? "fp/" : "ref/") + app + ".zip")), patched = null;
        if (!fp) {
            patched = new LinkedHashMap<String, String>(stock);
            patched.putAll(readTree(new File(pk, "patched/" + app)));
        }
        Map<String, String> res = refRes(pk, app, apk);
        long t1 = System.currentTimeMillis();
        Map<String, Smali.Cls> A = Smali.fromTexts(stock), P = fp ? null : Smali.fromTexts(patched);
        Set<String> same = new HashSet<String>();
        if (fp)
            same = Fp.same(pk, app, tgt);
        else if (System.getenv("PORTER_NOSEED") == null)
            for (Map.Entry<String, String> e : stock.entrySet())
                if (sameText(e.getValue(), tgt.get(e.getKey())))
                    same.add(e.getKey());
        String firstDiff = null;
        for (Map.Entry<String, String> e : stock.entrySet())
            if (!fp && firstDiff == null && !same.contains(e.getKey())) {
                String x = e.getValue(), y = tgt.get(e.getKey());
                int i = 0;
                while (y != null && i < x.length() && i < y.length() && x.charAt(i) == y.charAt(i))
                    i++;
                firstDiff = e.getKey() + (y == null ? " absent" : " @" + i + " ref[" + x.substring(Math.max(0, i - 40), Math.min(x.length(), i + 40))
                        + "] tgt[" + y.substring(Math.max(0, i - 40), Math.min(y.length(), i + 40)) + "]").replace("\n", "\\n");
            }
        System.out.println("  identical " + same.size() + "/" + stock.size() + (firstDiff == null ? "" : ", first differs: " + firstDiff));
        Map<String, String> hc = new LinkedHashMap<String, String>(), hm = new LinkedHashMap<String, String>();
        File cache = cacheFile(app, "learn3\0" + Dex.lastMd5 + "\0" + readHints(new File(pk, "overrides/" + app), hc, hm) + "\0",
                stock, java.util.Collections.<String, String>emptyMap()); // every name of the app is learned here
        stock = patched = null; // the unit's heap: drop the texts and Learn's caches before port
        long tp = System.currentTimeMillis();
        Map<String, String> cls = new LinkedHashMap<String, String>(), mem = new LinkedHashMap<String, String>();
        // every ref class byte-identical in the target: Learn's answer is the identity (13 builds x 6 apps agree)
        boolean identity = same.size() == A.size();
        if (!identity && (cache == null || !loadNames(cache, cls, mem, new HashSet<String>()))) {
            Learn m = new Learn(A, fp ? Fp.learnTree(tgt) : Smali.fromTexts(tgt));
            if (System.getenv("PORTER_SEED") != null) // shortcut: not exact (neev_can_v14 PhoneProjection differs), off until proven
                m.seed(same);
            learn(m, hc, hm);
            cls = m.clsMap();
            mem = m.memMap();
            m = null;
            if (cache != null)
                write(cache, namesText(cls, mem, java.util.Collections.<String>emptySet()));
        }
        long tl = System.currentTimeMillis();
        ui(app, "porting", 43);
        Map<String, String> overrides = Port.loadOverrides(new File(pk, "overrides/" + app));
        Port.Result r = fp ? Fp.port(A, delta, Smali.fromTexts(tgt), overrides, new Names(cls, mem, res))
                : Port.port(A, P, Smali.fromTexts(tgt), overrides, new Names(cls, mem, res));
        long tq = System.currentTimeMillis();
        ui(app, "checking", 54);
        r.accepted.addAll(RefCheck.loadAccepted(new File(pk, "overrides/" + app)));
        List<String> bad = fp ? Fp.refCheck(A, delta, Smali.fromTexts(tgt), cls, new Names(cls, mem, res), r)
                : RefCheck.check(A, P, Smali.fromTexts(tgt), new Names(cls, mem, res), r);
        r.report.put("refs_differ", bad);
        if (!bad.isEmpty())
            RefCheck.templates(r, bad, A, P, delta, Smali.fromTexts(tgt), new Names(cls, mem, res));
        r.report.put("override_templates", new ArrayList<String>(r.templates.keySet()));
        if (!r.templates.isEmpty() && !(r.conflicts.isEmpty() && bad.isEmpty())) {
            File td = new File(report.getPath().replaceAll("\\.json$", "") + "-overrides");
            clearTemplates(td);
            writeTemplates(td, r.templates, new File("overrides", app));
            System.out.println("  override templates for this build: " + td);
        }
        if (System.getenv("PORTER_FILES") != null) { // tests: the ported classes, as text (the dex is not reproducible)
            Map<String, String> ch = new LinkedHashMap<String, String>();
            for (Map.Entry<String, String> e : r.files.entrySet())
                if (!e.getValue().equals(tgt.get(e.getKey())))
                    ch.put(e.getKey(), e.getValue());
            writeTree(new File(System.getenv("PORTER_FILES"), app), ch);
        }
        long t2 = System.currentTimeMillis();
        System.out.println("  parse " + (tp - t1) + " learn " + (tl - tp) + " port " + (tq - tl) + " refcheck " + (t2 - tq));
        boolean ok = r.conflicts.isEmpty() && bad.isEmpty();
        if (ok) {
            ui(app, "building", 65);
            File tmp = new File(dz.getPath() + ".tmp");
            Py.writeBytes(tmp, Dz.make(Dex.assembleOver(deo, tgt, r.files, 18)));
            if (!tmp.renameTo(dz))
                throw new IOException("rename " + tmp);
        }
        long t3 = System.currentTimeMillis();
        r.report.put("ms", list("deodex " + (ta - t0), "tgt text " + (tc - tb),
                "ref " + (t1 - tc), "port " + (t2 - t1), "assemble " + (t3 - t2), "jobs " + Dex.JOBS));
        Py.writeText(report, Py.json(r.report, 1));
        System.out.println(app + (ok ? " ok" : " FAIL") + " conflicts " + r.conflicts.size() + " refs_differ " + bad.size()
                + " deodex " + (ta - t0) + " tgt-text " + (tc - tb) + " ref " + (t1 - tc)
                + " port " + (t2 - t1) + " assemble " + (t3 - t2) + " ms, " + Dex.JOBS + " jobs");
        return ok;
    }

    /**
     * device for several apps in one VM (the unit pays the VM start, the dexopt of porter.jar and the warm-up
     * once). jobs: one "app odex apk dz report" per line. A failed app does not stop the others.
     */
    static boolean batch(File pk, File jobs, List<String> dirs) throws IOException {
        boolean all = true;
        for (String l : Py.readText(jobs).split("\n")) {
            String[] j = l.trim().split(" +");
            if (j.length != 5)
                continue;
            try {
                all &= device(pk, j[0], new File(j[1]), new File(j[2]), new File(j[3]), new File(j[4]), dirs);
            } catch (Exception e) {
                System.out.println(j[0] + " FAIL " + e);
                all = false;
            }
            System.gc();
        }
        return all;
    }

    // ---- LivePatch serve mode (one JVM per port worker, one target each) ----

    /** the protocol stream (the real stdout); everything printed with System.out goes to the job log */
    static java.io.PrintStream PROTO;

    static synchronized void proto(String s) {
        if (PROTO == null)
            return;
        PROTO.print(s + "\n");
        PROTO.flush();
    }

    static String uiApp;
    static double uiBase, uiSpan, uiLo, uiHi;
    static int uiP;

    /** step != null: new status text "<app>: <step>" (app cut to fit 40 chars). lo..hi: this step's share of 0..99.5 */
    static void phase(String step, double lo, double hi) {
        uiLo = lo;
        uiHi = hi;
        String d = System.getenv("PORTER_UI");
        // PORTER_UI_STATUS=0: an uninstall re-port, NEMESIS keeps "Re-porting <app>" on the row
        if (step != null && d != null && PROTO != null && !"0".equals(System.getenv("PORTER_UI_STATUS"))) {
            String post = ": " + step, n = uiApp;
            int room = Math.max(4, 40 - post.length());
            if (n.length() > room)
                n = n.substring(0, room - 1) + "…";
            try {
                Py.writeText(new File(d, "ui.status"), n + post + "\n");
            } catch (IOException ignored) {
            }
        }
        tick(0);
    }

    /** frac of the current step done; the bar only moves forward, one write per whole percent */
    static synchronized void tick(double frac) {
        String d = System.getenv("PORTER_UI");
        if (d == null || PROTO == null)
            return;
        int p = (int) (uiBase + uiSpan * (uiLo + (uiHi - uiLo) * Math.min(1, frac)) / 100);
        if (p <= uiP)
            return;
        uiP = p;
        try {
            Py.writeText(new File(d, "ui.progress"), "0 100 " + p + "\n");
        } catch (IOException ignored) {
        }
    }

    static void serve(List<String> dirs) throws IOException {
        Dex.JOBS = 1;
        PROTO = new java.io.PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out), false, "UTF-8");
        System.setOut(System.err);
        java.io.BufferedReader in = new java.io.BufferedReader(new java.io.InputStreamReader(System.in, "UTF-8"));
        for (String l; (l = in.readLine()) != null; ) {
            String[] q = l.split("\t", -1);
            String r;
            if (q.length < 13 || !q[0].equals("port"))
                r = "fail other bad request";
            else
                try {
                    r = serveOne(q, dirs);
                } catch (Throwable e) {
                    e.printStackTrace();
                    r = "fail other " + e;
                }
            proto("R " + r.replace('\n', ' '));
            System.gc(); // drop the trees between targets
        }
    }

    /** "Lcom/a/B;" (+ member key) -> "com.a.B" / "com.a.B.name" */
    static String human(String c, String k) {
        String s = c.length() > 2 ? c.substring(1, c.length() - 1).replace('/', '.') : c;
        return k == null || k.isEmpty() ? s : s + "." + Smali.name0(k);
    }

    static String pathOf(String desc) {
        return desc.substring(1, desc.length() - 1) + ".smali";
    }

    /**
     * request: port app pack stockOdex input apk outDex pos belowNames belowDir base span report [userOverrides [belowPacks
     * [own]]]
     * input: stockOdex itself, the plain dex of the dex step below, or an odex. outDex is written as a plain dex.
     * belowNames: the packages below in the chain, nearest first, joined by "\u001f" (one name from older units).
     * belowPacks: their packs, in the same order and joined the same way, to find which one changed a method.
     * userOverrides: the unit's own overrides for this package (<dir>/<app>/<key>.smali); the templates a
     * failure leaves go to <report dir>/overrides/<its last name>/<app>/.
     * own: 0 when the job is another package's; then a port that works leaves this package's templates there.
     */
    static String serveOne(String[] q, List<String> dirs) throws IOException {
        boolean chain = !q[3].equals(q[4]);
        uiApp = q[1];
        uiBase = Double.parseDouble(q[10]);
        uiSpan = Double.parseDouble(q[11]);
        uiP = (int) uiBase;
        long t0 = System.currentTimeMillis();
        phase("reading stock", 0, 50);
        org.jf.dexlib2.iface.DexFile deo = Dex.deodexCached(new File(q[3]), dirs);
        phase(Dex.lastHit ? "stock cached" : null, 50, 50);
        Map<String, String> S = new Dex.Texts(deo), tgt = S;
        if (chain) { // the output below us: the plain dex of the dex step below, else an odex, deodexed uncached
            deo = Dex.plainOrDeodex(new File(q[4]), dirs);
            tgt = new Dex.Texts(deo);
        }
        long ta = System.currentTimeMillis();
        String r = Fp.isPack(new File(q[2]), q[1]) ? portOne(q, true, deo, S, tgt, t0, ta) : null;
        return r != null ? r : portOne(q, false, deo, S, tgt, t0, ta);
    }

    /**
     * serveOne's port. part: only the names the patch uses are learned, which reads a few dozen classes; null when some of
     * them stay open or the port does not pass, and then every class of the app has to be compared.
     */
    private static String portOne(String[] q, boolean part, org.jf.dexlib2.iface.DexFile deo, Map<String, String> S,
            Map<String, String> tgt, long t0, long ta) throws IOException {
        String app = q[1], below = belowText(q[8]);
        String[] belowNames = q[8].split("\u001f"), belowPacks = q.length > 14 ? q[14].split("\u001f") : new String[0];
        File pk = new File(q[2]), apk = new File(q[5]), out = new File(q[6]), bdir = new File(q[9]), report = new File(q[12]);
        int pos = Integer.parseInt(q[7]);
        phase(null, 50, 50);
        boolean fp = Fp.isPack(pk, app);
        Map<String, String> stock = unzipTree(new File(pk, (fp ? "fp/" : "ref/") + app + ".zip")), patched, pTexts;
        Map<String, Smali.Cls> A = Tree.of(stock);
        Fp.Delta delta = null;
        boolean same;
        Set<String> need = null;
        if (fp) { // the rename checks read the fingerprint plus what the delta adds; anyText also sees the delta's code
            delta = Fp.read(new File(pk, "delta/" + app + ".delta"));
            patched = Fp.patchedView(stock, A, delta);
            pTexts = new LinkedHashMap<String, String>(patched);
            pTexts.put("\0delta", Py.readText(new File(pk, "delta/" + app + ".delta")));
            need = part ? Fp.need(A, delta) : null;
            same = part ? Fp.same(pk, app, S, need) : Fp.same(pk, app, S).size() == A.size();
        } else {
            patched = new LinkedHashMap<String, String>(stock);
            patched.putAll(readTree(new File(pk, "patched/" + app)));
            pTexts = patched;
            same = true;
            for (Map.Entry<String, String> e : stock.entrySet())
                same = same && sameText(e.getValue(), S.get(e.getKey()));
        }
        Map<String, String> res = refRes(pk, app, apk);
        Map<String, Smali.Cls> P = Tree.of(patched);
        Map<String, String> overrides = Port.loadOverrides(new File(pk, "overrides/" + app));
        File userOv = q.length > 13 && !q[13].equals("-") ? new File(q[13]) : null, tplDir = null;
        if (userOv != null) {
            Map<String, String> mine = Port.loadOverrides(new File(userOv, app));
            if (!mine.isEmpty())
                System.out.println("  " + mine.size() + " override(s) of this unit's from " + new File(userOv, app));
            overrides.putAll(mine); // this unit's own win over the pack's
            tplDir = new File(report.getParentFile(), "overrides/" + userOv.getName() + "/" + app);
        }
        Map<String, String> hc = new LinkedHashMap<String, String>(), hm = new LinkedHashMap<String, String>();
        File cache = namesFile(app, fp, need, stock, overrides, Dex.lastMd5, readHints(new File(pk, "overrides/" + app), hc, hm));
        File open = part && cache != null ? openFile(cache) : null;
        Map<String, String> cls = new LinkedHashMap<String, String>(), mem = new LinkedHashMap<String, String>();
        Set<String> used = new java.util.LinkedHashSet<String>(); // what need gets from the overrides a port takes
        String how;
        Learn m = null;
        if (same) { // every ref class that is read is byte-identical in the stock target: the names are the identity
            how = "identical";
            phase("same build", 50, 50);
        } else if (cache != null && loadNames(cache, cls, mem, used)) {
            how = "names hit";
            if (part)
                need.addAll(used);
            proto("H names " + cache.getName());
            phase("names cached", 50, 50);
        } else if (open != null && wasOpen(open)) {
            proto("H names " + open.getName());
            return whole("some of the names it uses stayed open before");
        } else {
            how = "learned";
            phase("matching names", 50, 50); // Learn has no ticks: the bar holds here
            m = new Learn(A, fp ? Fp.learnTree(S) : Tree.of(S));
            if (!part)
                learn(m, hc, hm);
            else if (!m.runFor(need, stock)) {
                try {
                    if (open != null)
                        keep(open, "open\n");
                } catch (IOException e) { // only a shortcut: the port goes on without it
                    System.out.println("  open mark not saved: " + e);
                }
                return whole("some of the names it uses are still open");
            }
            cls = m.clsMap();
            mem = m.memMap();
        }
        long tl = System.currentTimeMillis();
        // renames of added names that clash with what the packages below added: ref class -> new class, "Lc;->key" -> new name
        Map<String, String> rcls = new LinkedHashMap<String, String>(), rmem = new LinkedHashMap<String, String>();
        List<String> renamed = new ArrayList<String>();
        Map<String, Smali.Cls> I0 = null;
        Port.Result r = null;
        Names nm = null;
        for (int round = 0; round < 4; round++) {
            Map<String, String> c2 = new LinkedHashMap<String, String>(cls), m2 = new LinkedHashMap<String, String>(mem);
            c2.putAll(rcls);
            m2.putAll(rmem);
            nm = new Names(c2, m2, res);
            phase("porting", 65, 70);
            r = fp ? Fp.port(A, delta, Tree.of(tgt), overrides, nm) : Port.port(A, P, Tree.of(tgt), overrides, nm);
            if (part && overrideNames(A, r, need, used)) { // the saved names may be from a port that took others
                if (m == null) {
                    how = "learned";
                    m = new Learn(A, Fp.learnTree(S));
                }
                if (!m.runFor(need, stock))
                    return whole("some of the names its overrides use are still open");
                cls = m.clsMap();
                mem = m.memMap();
                round--;
                continue;
            }
            if (pos < 2)
                break;
            boolean more = false;
            for (String[] is : r.issues) {
                if (!is[0].equals("addm") && !is[0].equals("addf") && !is[0].equals("newcls"))
                    continue;
                if (I0 == null)
                    I0 = Tree.of(tgt);
                String nn = renameOk(is, P, I0, S, nm, pTexts, tgt, bdir, apk, pos);
                if (nn == null)
                    continue;
                if (is[0].equals("newcls"))
                    rcls.put(is[1], nn);
                else
                    rmem.put(is[1] + "->" + is[2], nn);
                renamed.add(human(is[1], is[2]) + " -> " + (is[0].equals("newcls") ? human(nn, null) : nn));
                more = true;
            }
            if (!more)
                break;
        }
        long tq = System.currentTimeMillis();
        phase("checking", 70, 75);
        r.accepted.addAll(RefCheck.loadAccepted(new File(pk, "overrides/" + app)));
        if (userOv != null)
            r.accepted.addAll(RefCheck.loadAccepted(new File(userOv, app)));
        Map<String, Smali.Cls> ct = Tree.of(S);
        List<String> bad = fp ? Fp.refCheck(A, delta, ct, nm.cls, new Names(nm.cls, mem, res), r)
                : RefCheck.check(A, P, ct, new Names(nm.cls, mem, res), r);
        r.report.put("refs_differ", bad);
        RefCheck.templates(r, bad, A, P, delta, ct, nm);
        r.report.put("override_templates", new ArrayList<String>(r.templates.keySet()));
        r.report.put("renamed", renamed);
        r.report.put("names", how);
        String fail = null;
        for (String[] is : r.issues) { // the first issue of the worst kind decides the reply
            String f;
            if (is[0].equals("body")) {
                f = pos > 1 && segChanged(S, tgt, is[3], is[4])
                        ? "chain Conflicts with " + changedBy(belowNames, belowPacks, app, is[3], is[4], below) + ": " + human(is[1], is[2])
                        : "override " + app + ": no override for " + human(is[1], is[2]);
            } else if (pos > 1 && !is[0].equals("other") && !inStock(S, is, nm, P)) {
                f = "clash Name clash with " + below + ": " + human(is[1], is[2]);
            } else
                f = "other " + r.conflicts.get(r.issues.indexOf(is));
            if (fail == null || rank(f) < rank(fail))
                fail = f;
        }
        if (fail == null && !bad.isEmpty())
            fail = "other refs differ: " + bad.get(0);
        boolean ok = fail == null;
        if (part && !ok)
            return whole(fail);
        if (m != null && cache != null)
            keep(cache, namesText(cls, mem, used));
        if (tplDir != null && (!ok || q.length < 16 || !q[15].equals("0")))
            clearTemplates(tplDir);
        if (!ok && tplDir != null && !r.templates.isEmpty()) {
            writeTemplates(tplDir, r.templates, new File(userOv, app));
            System.out.println("  override templates for this build: " + tplDir);
        }
        if (ok) {
            phase("building", 75, 99.5);
            File tmp = new File(out.getPath() + ".tmp");
            Py.writeBytes(tmp, Dex.assembleOver(deo, tgt, r.files, 18)); // plain: LivePatch optimizes it, or the next step reads it
            if (!tmp.renameTo(out))
                throw new IOException("rename " + tmp);
            for (String x : renamed)
                proto("N " + x);
        }
        long t3 = System.currentTimeMillis();
        r.report.put("ms", list("deodex+text " + (ta - t0), "names " + (tl - ta), "port " + (tq - tl), "check+build " + (t3 - tq)));
        Py.writeText(report, Py.json(r.report, 1));
        System.out.println(app + (ok ? " ok " + how : " FAIL " + fail) + " conflicts " + r.conflicts.size() + " refs_differ " + bad.size()
                + " deodex " + (ta - t0) + " names " + (tl - ta) + " port " + (tq - tl) + " build " + (t3 - tq) + " ms");
        return ok ? "ok " + how : "fail " + fail;
    }

    private static String whole(String why) {
        System.out.println("  " + uiApp + ": comparing the whole app (" + why + ")");
        return null;
    }

    /** adds the names in the overrides a port took, if not in need yet, to need and used; true when there were any */
    private static boolean overrideNames(Map<String, Smali.Cls> A, Port.Result r, Set<String> need, Set<String> used) {
        Set<String> x = new java.util.LinkedHashSet<String>();
        for (String ov : r.overridden.values())
            Fp.names(A, java.util.Arrays.asList(ov.split("\n")), x);
        x.removeAll(need);
        used.addAll(x);
        return need.addAll(x);
    }

    /** the packages below, as a message names them: the nearest one alone, else all, nearest first */
    static String belowText(String q) {
        String[] n = q.split("\u001f");
        if (n.length == 1)
            return n[0];
        StringBuilder b = new StringBuilder("a package below it (");
        for (int i = 0; i < n.length; i++)
            b.append(i == 0 ? "" : i == n.length - 1 ? " or " : ", ").append(n[i]);
        return b.append(')').toString();
    }

    /**
     * The package below that changed target method tm (def line) of class tcls: the one whose pack edits a
     * method of that name, class and signature, when exactly one does; else all of them (dflt). Best effort:
     * a pack keeps its own reference build's names, which match the target's for the classes and methods
     * that are not obfuscated (services, activities, framework overrides such as onBind).
     */
    static String changedBy(String[] names, String[] packs, String app, String tcls, String tm, String dflt) {
        if (packs.length != names.length || tm.isEmpty())
            return dflt;
        String key = Smali.msig(tm), hit = null;
        for (int i = 0; i < packs.length; i++) {
            boolean m = false;
            try {
                File d = new File(packs[i], "delta/" + app + ".delta");
                if (d.isFile()) {
                    String cur = null;
                    for (String l : Py.readText(d).split("\n")) {
                        if (l.startsWith("C "))
                            cur = l.substring(2);
                        else if (l.equals("E"))
                            cur = null;
                        else if (l.startsWith("K ") && tcls.equals(cur) && l.substring(2).equals(key)) {
                            m = true;
                            break;
                        }
                    }
                } else {
                    File c = new File(packs[i], "patched/" + app + "/" + pathOf(tcls));
                    m = c.isFile() && new Smali.Cls(pathOf(tcls), Py.readText(c)).methods().containsKey(key);
                }
            } catch (IOException e) {
                m = false;
            }
            if (m) {
                if (hit != null)
                    return dflt;
                hit = names[i];
            }
        }
        return hit != null ? hit : dflt;
    }

    static void clearTemplates(File dir) {
        String[] old = dir.list();
        if (old != null)
            for (String n : old)
                if (n.endsWith(".smali") || n.endsWith(".ref"))
                    new File(dir, n).delete();
        dir.delete(); // when empty: LivePatch names the folder while it is there
    }

    /** the override templates of a failed port, each saying where a fix goes */
    static void writeTemplates(File dir, Map<String, String> t, File dest) throws IOException {
        if (!dir.isDirectory() && !dir.mkdirs())
            throw new IOException("mkdir " + dir);
        for (Map.Entry<String, String> e : t.entrySet())
            Py.writeText(new File(dir, e.getKey()), "# Template, not used until saved as " + new File(dest, e.getKey())
                    + "\n# (or as overrides/<app>/" + e.getKey() + " in the package), then install the package again.\n"
                    + e.getValue());
    }

    static int rank(String f) {
        return f.startsWith("chain") ? 0 : f.startsWith("clash") ? 1 : f.startsWith("override") ? 2 : 3;
    }

    /** the target's def line tm: its body in the input differs from (or is absent in) the stock target */
    static boolean segChanged(Map<String, String> S, Map<String, String> I, String tcls, String tm) {
        String it = I.get(pathOf(tcls)), st = S.get(pathOf(tcls));
        if (it == null || tm.isEmpty())
            return false;
        if (st == null)
            return true;
        List<String> a = null, b = null;
        for (Smali.Seg s : new Smali.Cls(pathOf(tcls), it).segs)
            if (!s.kind.equals("raw") && s.lines.get(0).equals(tm))
                a = s.lines;
        for (Smali.Seg s : new Smali.Cls(pathOf(tcls), st).segs)
            if (!s.kind.equals("raw") && s.lines.get(0).equals(tm))
                b = s.lines;
        return a != null && (b == null || !Smali.canon(a).equals(Smali.canon(b)));
    }

    /** target name of an addm/addf/newcls issue: "Lc;" for classes, "name+sig" for members */
    static String tgtKey(String[] is, Names nm, Map<String, Smali.Cls> P) {
        if (is[0].equals("newcls"))
            return is[3];
        Smali.Cls pc = P.get(is[1]);
        String def = (is[0].equals("addm") ? pc.methods() : pc.fields()).get(is[2]).get(0);
        String d = nm.defToTgt(is[1], def);
        return is[0].equals("addm") ? Smali.msig(d) : Smali.fsig(d);
    }

    /** the clashing name already exists in the stock target (not something a package below added) */
    static boolean inStock(Map<String, String> S, String[] is, Names nm, Map<String, Smali.Cls> P) {
        String st = S.get(pathOf(is[3]));
        if (is[0].equals("newcls") || st == null)
            return st != null;
        String k = tgtKey(is, nm, P);
        for (Smali.Seg s : new Smali.Cls(pathOf(is[3]), st).segs)
            if (k.equals(s.key))
                return true;
        return false;
    }

    /**
     * L435-477: the new name for an added name that collides with one a package below added, or null when
     * renaming could change behaviour (override, native, reflection, component, JNI from the .so below).
     */
    static String renameOk(String[] is, Map<String, Smali.Cls> P, Map<String, Smali.Cls> I, Map<String, String> S, Names nm,
            Map<String, String> pTexts, Map<String, String> iTexts, File bdir, File apk, int pos) throws IOException {
        if (inStock(S, is, nm, P))
            return null;
        String tk = tgtKey(is, nm, P);
        if (is[0].equals("newcls")) {
            String dotted = human(tk, null), slashed = tk.substring(1, tk.length() - 1);
            if (anyText(pTexts, "\"" + dotted + "\"") || anyText(iTexts, "\"" + dotted + "\"") || inSo(bdir, slashed)
                    || inManifest(apk, dotted))
                return null;
            return tk.substring(0, tk.length() - 1) + "$nms" + pos + ";";
        }
        String n = Smali.name0(tk);
        Smali.Cls pc = P.get(is[1]);
        String def = (is[0].equals("addm") ? pc.methods() : pc.fields()).get(is[2]).get(0);
        if (n.startsWith("<") || def.contains(" native "))
            return null;
        if (is[0].equals("addm") && !def.contains(" private ") && !def.contains(" static ")) {
            Smali.Cls tc = I.get(is[3]);
            Set<String> seen = new HashSet<String>();
            if (tc == null || inherited(I, tc.sup, n, seen))
                return null;
            for (String x : ifaces(tc))
                if (inherited(I, x, n, seen))
                    return null;
        }
        if (subDeclares(P, is[1], Smali.name0(is[2])) || subDeclares(I, is[3], n))
            return null;
        if (anyText(pTexts, "\"" + n + "\"") || anyText(iTexts, "\"" + n + "\"") || inSo(bdir, n))
            return null;
        return n + "$nms" + pos;
    }

    static List<String> ifaces(Smali.Cls c) {
        List<String> out = new ArrayList<String>();
        for (Smali.Seg s : c.segs)
            if (s.kind.equals("raw"))
                for (String l : s.lines)
                    if (l.startsWith(".implements "))
                        out.add(Py.split(l).get(1));
        return out;
    }

    /** c or a class/interface above it declares a method named n; a class we cannot see counts as yes */
    static boolean inherited(Map<String, Smali.Cls> tree, String c, String n, Set<String> seen) {
        if (c == null || !seen.add(c))
            return false;
        Smali.Cls k = tree.get(c);
        if (k == null) {
            try {
                return declares(Class.forName(human(c, null), false, null), n);
            } catch (Throwable e) {
                return true;
            }
        }
        for (Smali.Seg s : k.segs)
            if (s.kind.equals("method") && Smali.name0(s.key).equals(n))
                return true;
        for (String x : ifaces(k))
            if (inherited(tree, x, n, seen))
                return true;
        return inherited(tree, k.sup, n, seen);
    }

    static boolean declares(Class<?> k, String n) {
        for (; k != null; k = k.getSuperclass()) {
            for (java.lang.reflect.Method m : k.getDeclaredMethods())
                if (m.getName().equals(n))
                    return true;
            for (Class<?> i : k.getInterfaces())
                if (declares(i, n))
                    return true;
        }
        return false;
    }

    /** a class below c in tree declares a member named n */
    static boolean subDeclares(Map<String, Smali.Cls> tree, String c, String n) {
        for (Smali.Cls x : tree.values()) {
            if (x.name.equals(c))
                continue;
            boolean sub = false;
            for (String s = x.sup; s != null && !sub; s = tree.containsKey(s) ? tree.get(s).sup : null)
                sub = s.equals(c);
            if (sub)
                for (Smali.Seg s : x.segs)
                    if (!s.kind.equals("raw") && Smali.name0(s.key).equals(n))
                        return true;
        }
        return false;
    }

    static boolean anyText(Map<String, String> texts, String needle) {
        for (String s : texts.values())
            if (s.contains(needle))
                return true;
        return false;
    }

    static boolean has(byte[] h, byte[] n) {
        outer:
        for (int i = 0; i + n.length <= h.length; i++) {
            for (int j = 0; j < n.length; j++)
                if (h[i + j] != n[j])
                    continue outer;
            return true;
        }
        return false;
    }

    /** n in any .so of the package below (JNI names, RegisterNatives tables) */
    static boolean inSo(File dir, String n) throws IOException {
        String[] names = dir.list();
        if (names == null)
            return false;
        for (String x : names) {
            File f = new File(dir, x);
            if (f.isDirectory() ? inSo(f, n) : x.endsWith(".so") && has(Py.readBytes(f), n.getBytes(Py.UTF8)))
                return true;
        }
        return false;
    }

    /** the dotted class name (or its ".Simple" short form) in the apk's binary AndroidManifest.xml */
    static boolean inManifest(File apk, String dotted) throws IOException {
        java.util.zip.ZipFile z = new java.util.zip.ZipFile(apk);
        try {
            java.util.zip.ZipEntry e = z.getEntry("AndroidManifest.xml");
            if (e == null)
                return false;
            byte[] m = Py.readBytes(z.getInputStream(e));
            String simple = dotted.substring(dotted.lastIndexOf('.'));
            for (String s : new String[] {dotted, simple})
                if (has(m, s.getBytes(Py.UTF8)) || has(m, s.getBytes("UTF-16LE")))
                    return true;
            return false;
        } finally {
            z.close();
        }
    }

    /** relative path -> text of every .smali under root (empty if root is missing) */
    static Map<String, String> readTree(File root) throws IOException {
        Map<String, String> out = new LinkedHashMap<String, String>();
        readTree(root, "", out);
        return out;
    }

    private static void readTree(File dir, String rel, Map<String, String> out) throws IOException {
        String[] names = dir.list();
        if (names == null)
            return;
        Arrays.sort(names);
        for (String n : names) {
            File f = new File(dir, n);
            if (f.isDirectory())
                readTree(f, rel + n + "/", out);
            else if (n.endsWith(".smali"))
                out.put(rel + n, Py.readText(f));
        }
    }

    static byte[] zipTree(Map<String, String> files) throws IOException {
        java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
        java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(b);
        z.setLevel(9);
        for (Map.Entry<String, String> f : files.entrySet()) {
            z.putNextEntry(new java.util.zip.ZipEntry(f.getKey()));
            z.write(f.getValue().getBytes(Py.UTF8));
        }
        z.close();
        return b.toByteArray();
    }

    /** path -> text. ZipFile, not ZipInputStream: the ref zips use data descriptors,
     *  and Dalvik's ZipInputStream throws EOFException on those. */
    static Map<String, String> unzipTree(File zip) throws IOException {
        Map<String, String> out = new LinkedHashMap<String, String>();
        java.util.zip.ZipFile z = new java.util.zip.ZipFile(zip);
        try {
            java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries();
            while (en.hasMoreElements()) {
                java.util.zip.ZipEntry e = en.nextElement();
                java.io.InputStream in = z.getInputStream(e);
                try {
                    out.put(e.getName(), new String(Py.readBytes(in), Py.UTF8));
                } finally {
                    in.close();
                }
            }
        } finally {
            z.close();
        }
        return out;
    }

    static void writeTree(File root, Map<String, String> files) throws IOException {
        for (Map.Entry<String, String> f : files.entrySet())
            Py.writeText(new File(root, f.getKey()), f.getValue());
    }

    static List<String> list(String... s) {
        return new ArrayList<String>(Arrays.asList(s));
    }
}
