import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Applies a located native recipe (tools/recipelocate.py) to whatever build of the library the head unit
 * has: every address the recipe uses is found again by its anchor (an import stub or GOT slot by symbol,
 * an exported symbol, a byte window, the literal of an instruction), then the recipe is applied as
 * tools/recipe2file.py does: verify, patch, the segment as a new PT_LOAD in the PT_GNU_STACK slot, rel32
 * words, Thumb-2 B.W branches into it.
 *
 *   LpRecipe apply <recipe> <in.so> <out.so>   0 patched, 10 <in> is already patched, 2 not this library
 *   LpRecipe resolve <recipe> <in.so>          prints where each address is in <in> (0, or 2)
 *
 * Nothing is written unless every anchor is found exactly once, anchors that are close together in the
 * recipe's build moved together, and every verify region holds the bytes it was made for. Runs on the
 * unit's dalvikvm (Android 4.4) and on a PC's JVM.
 */
public final class LpRecipe {
    static final int PT_LOAD = 1, PT_GNU_STACK = 0x6474E551, R_ARM_JUMP_SLOT = 22;

    /** "not this library": exit 2 with the reason */
    static final class NotThis extends Exception {
        NotThis(String m) {
            super(m);
        }
    }

    public static void main(String[] a) {
        try {
            if (a.length == 4 && a[0].equals("apply")) {
                System.exit(apply(read(new File(a[1])), read(new File(a[2])), new File(a[3])));
            } else if (a.length == 3 && a[0].equals("resolve")) {
                Recipe r = new Recipe(new String(read(new File(a[1])), "UTF-8"));
                Map<Long, Long> m = resolve(r, new Elf(read(new File(a[2]))));
                for (Map.Entry<Long, Long> e : new TreeMap<Long, Long>(m).entrySet())
                    System.out.println(String.format("%#x -> %#x", e.getKey(), e.getValue()));
                System.exit(0);
            } else {
                System.err.println("LpRecipe apply <recipe> <in.so> <out.so> | resolve <recipe> <in.so>");
                System.exit(1);
            }
        } catch (NotThis e) {
            System.out.println("not this library: " + e.getMessage());
            System.exit(2);
        } catch (Exception e) {
            System.out.println("error: " + e);
            System.exit(1);
        }
    }

    // ---- the recipe ----

    static final class Recipe {
        String id = "?";
        final List<long[]> verifyAt = new ArrayList<long[]>(); // {addr, len}
        final List<String[]> verifyMd5 = new ArrayList<String[]>(); // {before, after}
        final List<Object[]> patch = new ArrayList<Object[]>(); // {addr, bytes}
        final List<long[]> rel32 = new ArrayList<long[]>(); // {seg off, anchor, lib}
        final List<long[]> branch = new ArrayList<long[]>(); // {site, seg off}
        final Map<Long, String[]> anchors = new HashMap<Long, String[]>();
        long segva = -1;
        byte[] seg;

        Recipe(String text) {
            for (String line : text.split("\n")) {
                int h = line.indexOf('#');
                if (h >= 0) line = line.substring(0, h);
                String[] w = line.trim().split("\\s+");
                if (w.length == 0 || w[0].length() == 0) continue;
                if (w[0].equals("id")) id = w[1];
                else if (w[0].equals("verify")) {
                    verifyAt.add(new long[]{num(w[1]), num(w[2])});
                    verifyMd5.add(new String[]{w[3], w[4]});
                } else if (w[0].equals("patch")) patch.add(new Object[]{num(w[1]), hex(w[2])});
                else if (w[0].equals("segment")) {
                    segva = num(w[1]);
                    seg = hex(w[2]);
                } else if (w[0].equals("rel32")) rel32.add(new long[]{num(w[1]), num(w[2]), num(w[3])});
                else if (w[0].equals("branch")) branch.add(new long[]{num(w[1]), num(w[2])});
                else if (w[0].equals("anchor")) {
                    String[] rest = new String[w.length - 2];
                    System.arraycopy(w, 2, rest, 0, rest.length);
                    anchors.put(num(w[1]) & ~1L, rest);
                }
            }
        }

        /** every library address the recipe uses */
        List<Long> addresses() {
            List<Long> out = new ArrayList<Long>();
            for (long[] v : verifyAt) out.add(v[0]);
            for (Object[] p : patch) out.add((Long) p[0]);
            for (long[] b : branch) out.add(b[0]);
            for (long[] r : rel32) out.add(r[2]);
            return out;
        }
    }

    // ---- the library ----

    static final class Elf {
        final byte[] b;
        final List<long[]> ph = new ArrayList<long[]>(); // type, offset, vaddr, paddr, filesz, memsz, flags, align
        final Map<String, long[]> sec = new HashMap<String, long[]>(); // name -> {addr, offset, size, link, entsize}
        final List<long[]> secList = new ArrayList<long[]>();
        long phoff, phentsize;

        Elf(byte[] b) throws NotThis {
            this.b = b;
            if (b.length < 52 || b[0] != 0x7f || b[1] != 'E' || b[2] != 'L' || b[3] != 'F' || b[4] != 1 || b[5] != 1)
                throw new NotThis("not a 32-bit little-endian ELF");
            phoff = u32(28);
            phentsize = u16(42);
            int phnum = u16(44);
            for (int i = 0; i < phnum; i++) {
                long[] p = new long[8];
                for (int k = 0; k < 8; k++) p[k] = u32((int) (phoff + i * phentsize + 4 * k));
                ph.add(p);
            }
            long shoff = u32(32);
            int shentsize = u16(46), shnum = u16(48), shstrndx = u16(50);
            if (shoff == 0 || shnum == 0) throw new NotThis("no section headers");
            for (int i = 0; i < shnum; i++) {
                int o = (int) (shoff + i * shentsize);
                secList.add(new long[]{u32(o), u32(o + 12), u32(o + 16), u32(o + 20), u32(o + 24), u32(o + 36)});
            }
            long[] strs = secList.get(shstrndx);
            // secList: name, addr, offset, size, link, entsize; sec: addr, offset, size, link, entsize
            for (long[] s : secList) sec.put(cstr((int) (strs[2] + s[0])), new long[]{s[1], s[2], s[3], s[4], s[5]});
        }

        int u16(int o) {
            return (b[o] & 0xff) | (b[o + 1] & 0xff) << 8;
        }

        long u32(int o) {
            return (b[o] & 0xffL) | (b[o + 1] & 0xffL) << 8 | (b[o + 2] & 0xffL) << 16 | (b[o + 3] & 0xffL) << 24;
        }

        String cstr(int o) {
            int e = o;
            while (e < b.length && b[e] != 0) e++;
            return new String(b, o, e - o, Charset.forName("ISO-8859-1"));
        }

        long[] need(String name) throws NotThis {
            long[] s = sec.get(name);
            if (s == null) throw new NotThis("no " + name);
            return s;
        }

        /** the file offset of an address (the first PT_LOAD is at offset 0 = vaddr 0 in these libraries) */
        int off(long va) throws NotThis {
            for (long[] p : ph)
                if (p[0] == PT_LOAD && va >= p[2] && va < p[2] + p[4]) return (int) (va - p[2] + p[1]);
            throw new NotThis(String.format("%#x is not in the file", va));
        }

        /** name -> value of each defined .dynsym symbol */
        Map<String, Long> dynsyms() throws NotThis {
            long[] ds = need(".dynsym"), st = need(".dynstr");
            Map<String, Long> m = new HashMap<String, Long>();
            for (long o = ds[1]; o + 16 <= ds[1] + ds[2]; o += 16) {
                long value = u32((int) o + 4);
                int shndx = u16((int) o + 14);
                if (value != 0 && shndx != 0) m.put(cstr((int) (st[1] + u32((int) o))), value);
            }
            return m;
        }

        String dynName(long index) throws NotThis {
            long[] ds = need(".dynsym"), st = need(".dynstr");
            return cstr((int) (st[1] + u32((int) (ds[1] + index * 16))));
        }

        /** {r_offset, type, symbol name} of .rel.dyn and .rel.plt */
        List<Object[]> relocs() throws NotThis {
            List<Object[]> out = new ArrayList<Object[]>();
            for (String n : new String[]{".rel.dyn", ".rel.plt"}) {
                long[] s = sec.get(n);
                if (s == null) continue;
                for (long o = s[1]; o + 8 <= s[1] + s[2]; o += 8) {
                    long info = u32((int) o + 4);
                    out.add(new Object[]{u32((int) o), (int) (info & 0xff), (info >> 8) == 0 ? "" : dynName(info >> 8)});
                }
            }
            return out;
        }

        /** the executable PT_LOAD: file offset, end, vaddr */
        long[] code() throws NotThis {
            for (long[] p : ph)
                if (p[0] == PT_LOAD && (p[6] & 1) != 0) return new long[]{p[1], p[1] + p[4], p[2]};
            throw new NotThis("no executable segment");
        }
    }

    // ---- anchors ----

    static long armImm(long insn) {
        int rot = (int) ((insn >> 8) & 0xF) * 2;
        long imm = insn & 0xFF;
        return rot == 0 ? imm : ((imm >>> rot) | (imm << (32 - rot))) & 0xFFFFFFFFL;
    }

    static long resolve1(Elf e, String[] an, Map<Long, Long> done, Map<Long, String[]> all) throws NotThis {
        String kind = an[0];
        if (kind.equals("dyn")) {
            Long v = e.dynsyms().get(an[1]);
            if (v == null) throw new NotThis("no symbol " + an[1]);
            return (v & ~1L) + Long.parseLong(an[2]);
        }
        if (kind.equals("got")) {
            Long hit = null;
            for (Object[] r : e.relocs())
                if (an[1].equals(r[2]) && (Integer) r[1] != R_ARM_JUMP_SLOT) {
                    if (hit != null && !hit.equals(r[0])) throw new NotThis("two GOT slots for " + an[1]);
                    hit = (Long) r[0];
                }
            if (hit == null) throw new NotThis("no GOT slot for " + an[1]);
            return hit;
        }
        if (kind.equals("plt")) {
            Long slot = null;
            for (Object[] r : e.relocs())
                if (an[1].equals(r[2]) && (Integer) r[1] == R_ARM_JUMP_SLOT) slot = (Long) r[0];
            if (slot == null) throw new NotThis("no import " + an[1]);
            long[] plt = e.need(".plt");
            Long entry = null;
            for (long a = plt[0]; a + 12 <= plt[0] + plt[2]; a += 4) {
                int o = e.off(a);
                long i1 = e.u32(o), i2 = e.u32(o + 4), i3 = e.u32(o + 8);
                if ((i1 & 0xFFFFF000L) == 0xE28FC000L && (i2 & 0xFFFFF000L) == 0xE28CC000L && (i3 & 0xFFFFF000L) == 0xE5BCF000L
                        && a + 8 + armImm(i1) + armImm(i2) + (i3 & 0xFFF) == slot) {
                    if (entry != null) throw new NotThis("two PLT entries for " + an[1]);
                    entry = a;
                }
            }
            if (entry == null) throw new NotThis("no PLT entry for " + an[1]);
            return entry + Long.parseLong(an[2]);
        }
        if (kind.equals("code")) {
            long back = Long.parseLong(an[1]);
            String w = an[2];
            int n = w.length() / 2;
            int[] pat = new int[n];
            for (int k = 0; k < n; k++) {
                String x = w.substring(2 * k, 2 * k + 2);
                pat[k] = x.equals("??") ? -1 : Integer.parseInt(x, 16);
            }
            long[] r = e.code();
            long found = -1;
            for (long s = r[0]; s + n <= r[1]; s += 2) {
                boolean ok = true;
                for (int k = 0; k < n && ok; k++) ok = pat[k] < 0 || (e.b[(int) s + k] & 0xff) == pat[k];
                if (ok) {
                    if (found >= 0) throw new NotThis("window for " + an[2].substring(0, 16) + "... matches twice");
                    found = s;
                }
            }
            if (found < 0) throw new NotThis("window " + an[2].substring(0, 16) + "... not found");
            return found - r[0] + r[2] + back;
        }
        if (kind.equals("lit")) {
            long insn = Long.decode(an[1]) & ~1L;
            Long at = done.get(insn);
            if (at == null) {
                String[] ia = all.get(insn);
                if (ia == null || ia[0].equals("lit")) throw new NotThis("literal without its instruction");
                at = resolve1(e, ia, done, all);
                done.put(insn, at);
            }
            int o = e.off(at);
            int h1 = e.u16(o), h2 = e.u16(o + 2);
            if ((h1 & 0xF800) == 0x4800) return ((at + 4) & ~3L) + (h1 & 0xFF) * 4L;
            if ((h1 & 0xFF7F) == 0xF85F) {
                long imm = h2 & 0xFFF;
                return ((at + 4) & ~3L) + ((h1 & 0x80) != 0 ? imm : -imm);
            }
            throw new NotThis(String.format("%#x is not a literal load", at));
        }
        throw new NotThis("unknown anchor " + kind);
    }

    static Map<Long, Long> resolve(Recipe r, Elf e) throws NotThis {
        Map<Long, Long> m = new HashMap<Long, Long>();
        for (long a : r.addresses()) {
            long k = a & ~1L;
            if (m.containsKey(k)) continue;
            String[] an = r.anchors.get(k);
            if (an == null) throw new NotThis(String.format("the recipe has no anchor for %#x", a));
            m.put(k, resolve1(e, an, m, r.anchors));
        }
        // anchors close together in the recipe's build (windows, symbols) must have moved together
        List<Long> keys = new ArrayList<Long>(new TreeMap<Long, Long>(m).keySet());
        for (int i = 0; i < keys.size(); i++)
            for (int j = i + 1; j < keys.size(); j++) {
                long a = keys.get(i), b = keys.get(j);
                if (b - a >= 0x40) break;
                if (!movable(r.anchors.get(a)) || !movable(r.anchors.get(b))) continue;
                if (m.get(a) - a != m.get(b) - b)
                    throw new NotThis(String.format("%#x and %#x didn't move together", a, b));
            }
        return m;
    }

    static boolean movable(String[] an) {
        return an[0].equals("code") || an[0].equals("dyn");
    }

    static long map(Map<Long, Long> m, long a) {
        return m.get(a & ~1L) | (a & 1L);
    }

    // ---- applying ----

    static int apply(byte[] recipeBytes, byte[] in, File out) throws Exception {
        Recipe r = new Recipe(new String(recipeBytes, "UTF-8"));
        Elf e = new Elf(in);
        long top = 0;
        boolean stack = false;
        for (long[] p : e.ph) {
            if (p[0] == PT_LOAD) top = Math.max(top, p[2] + p[5]);
            if (p[0] == PT_GNU_STACK) stack = true;
        }
        if (r.seg != null && !stack) {
            for (long[] p : e.ph)
                if (p[0] == PT_LOAD && (p[6] & 1) != 0 && p[4] == r.seg.length && p[2] >= 0x10000) {
                    System.out.println(r.id + ": already patched");
                    return 10;
                }
            throw new NotThis("no PT_GNU_STACK slot for the segment");
        }
        Map<Long, Long> m = resolve(r, e);
        byte[] b = in.clone();
        for (int i = 0; i < r.verifyAt.size(); i++) {
            long[] v = r.verifyAt.get(i);
            int o = e.off(map(m, v[0]));
            if (!md5(b, o, (int) v[1]).equals(r.verifyMd5.get(i)[0]))
                throw new NotThis(String.format("%#x (here %#x): not the bytes the recipe was made for", v[0], map(m, v[0])));
        }
        for (Object[] p : r.patch) {
            byte[] d = (byte[]) p[1];
            System.arraycopy(d, 0, b, e.off(map(m, (Long) p[0])), d.length);
        }
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        if (r.seg != null) {
            long segva = r.segva >= top ? r.segva : (top + 0xFFFF) & ~0xFFFFL;
            byte[] seg = r.seg.clone();
            for (long[] x : r.rel32) {
                long v = map(m, x[2]) - (segva + x[1]);
                put32(seg, (int) x[0], v);
            }
            long foff = b.length + floorMod(segva - b.length, 0x1000);
            int slot = -1;
            for (int i = 0; i < e.ph.size(); i++)
                if (e.ph.get(i)[0] == PT_GNU_STACK) slot = i;
            long[] p = {PT_LOAD, foff, segva, segva, seg.length, seg.length, 5, 0x1000};
            for (int k = 0; k < 8; k++) put32(b, (int) (e.phoff + slot * e.phentsize + 4 * k), p[k]);
            for (long[] x : r.branch) {
                long site = map(m, x[0]);
                put(b, e.off(site), bw(site, segva + x[1]));
            }
            file.write(b);
            file.write(new byte[(int) (foff - b.length)]);
            file.write(seg);
        } else {
            file.write(b);
        }
        byte[] res = file.toByteArray();
        for (int i = 0; i < r.verifyAt.size(); i++) {
            String after = r.verifyMd5.get(i)[1];
            long[] v = r.verifyAt.get(i);
            if (!after.equals("-") && !md5(res, e.off(map(m, v[0])), (int) v[1]).equals(after))
                throw new Exception(String.format("%#x: patched bytes aren't what the recipe expects", v[0]));
        }
        File tmp = new File(out.getPath() + ".tmp");
        FileOutputStream o = new FileOutputStream(tmp);
        try {
            o.write(res);
        } finally {
            o.close();
        }
        if (!tmp.renameTo(out)) throw new Exception("rename " + tmp);
        int moved = 0;
        for (Map.Entry<Long, Long> x : m.entrySet())
            if (!x.getKey().equals(x.getValue())) moved++;
        System.out.println(r.id + ": patched, " + m.size() + " addresses found (" + moved + " moved), md5 " + md5(res, 0, res.length));
        return 0;
    }

    static long floorMod(long a, long n) {
        long r = a % n;
        return r < 0 ? r + n : r;
    }

    /** Thumb-2 B.W (T4) at site to target */
    static byte[] bw(long site, long target) throws Exception {
        long off = target - (site + 4);
        if ((off & 1) != 0 || off < -(1L << 24) || off >= (1L << 24))
            throw new Exception(String.format("branch %#x -> %#x out of range", site, target));
        long s = off < 0 ? 1 : 0, imm = off & 0x1FFFFFF;
        long i1 = (imm >> 23) & 1, i2 = (imm >> 22) & 1, imm10 = (imm >> 12) & 0x3FF, imm11 = (imm >> 1) & 0x7FF;
        long j1 = (1 - i1) ^ s, j2 = (1 - i2) ^ s;
        long hw1 = 0xF000 | (s << 10) | imm10, hw2 = 0x9000 | (j1 << 13) | (j2 << 11) | imm11;
        return new byte[]{(byte) hw1, (byte) (hw1 >> 8), (byte) hw2, (byte) (hw2 >> 8)};
    }

    static void put32(byte[] b, int o, long v) {
        b[o] = (byte) v;
        b[o + 1] = (byte) (v >> 8);
        b[o + 2] = (byte) (v >> 16);
        b[o + 3] = (byte) (v >> 24);
    }

    static void put(byte[] b, int o, byte[] d) {
        System.arraycopy(d, 0, b, o, d.length);
    }

    static String md5(byte[] b, int o, int n) throws Exception {
        MessageDigest d = MessageDigest.getInstance("MD5");
        d.update(b, o, n);
        StringBuilder s = new StringBuilder();
        for (byte x : d.digest()) s.append(String.format("%02x", x & 0xff));
        return s.toString();
    }

    static long num(String s) {
        return Long.decode(s);
    }

    static byte[] hex(String s) {
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return b;
    }

    static byte[] read(File f) throws Exception {
        InputStream in = new FileInputStream(f);
        try {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
            return o.toByteArray();
        } finally {
            in.close();
        }
    }
}
