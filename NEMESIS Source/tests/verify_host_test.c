/* verify.c on the host, with odex files made here. Build: make test-verify
 * Not covered here: dexopt itself, and the retry with an app's shared libraries (checked on an emulator). */
#include "../native/nemesis.h"
#include <stdint.h>

static int failed, passed;

static void check(int ok, const char *what) {
    if (ok) {
        passed++;
        return;
    }
    failed++;
    fprintf(stderr, "FAIL: %s\n", what);
}

static unsigned char f[256 << 10];

static void w32x(unsigned char *x, size_t off, uint32_t v) {
    x[off] = v;
    x[off + 1] = v >> 8;
    x[off + 2] = v >> 16;
    x[off + 3] = v >> 24;
}

static void w32(unsigned off, uint32_t v) { w32x(f, off, v); }

/* An odex whose classes are the names of list, one per word; a '-' before a name: the verifier turned it down. */
static void make(const char *path, const char *list, const char *dep) {
    enum { DEX = 40, STR = 112 };
    unsigned n = 0, i, typ, cls, data, len;
    static char names[1600][64];
    const char *p = list;
    FILE *o;
    memset(f, 0, sizeof(f));
    while (sscanf(p, " %63s", names[n]) == 1) {
        p = strstr(p, names[n]) + strlen(names[n]);
        n++;
    }
    typ = STR + 4 * n;
    cls = typ + 4 * n;
    data = cls + 32 * n;
    memcpy(f + DEX, "dex\n035", 8);
    for (i = 0; i < n; i++) {
        const char *s = names[i][0] == '-' ? names[i] + 1 : names[i];
        w32(DEX + STR + 4 * i, data);
        f[DEX + data] = (unsigned char)strlen(s);
        strcpy((char *)f + DEX + data + 1, s);
        data += (unsigned)strlen(s) + 2;
        w32(DEX + typ + 4 * i, i);
        w32(DEX + cls + 32 * i, i);
        w32(DEX + cls + 32 * i + 4, 1 | (names[i][0] == '-' ? 0 : 1 << 16) | 1 << 17);
    }
    w32(DEX + 32, data);
    w32(DEX + 56, n);
    w32(DEX + 60, STR);
    w32(DEX + 64, n);
    w32(DEX + 68, typ);
    w32(DEX + 96, n);
    w32(DEX + 100, cls);
    memcpy(f, "dey\n036", 8);
    w32(8, DEX);
    w32(12, data);
    len = DEX + data;
    w32(16, len);
    w32(20, (uint32_t)strlen(dep) + 24);
    memcpy(f + len + 20, dep, strlen(dep));
    len += (unsigned)strlen(dep) + 24;
    if (!(o = fopen(path, "wb"))) return;
    fwrite(f, 1, len, o);
    fclose(o);
}

/* A binary manifest: <manifest><application android:label=label><uses-library android:name=lib/>, its strings in
 * UTF-8 or UTF-16. bare: the attribute names are empty strings, known by their resource ids only. */
static size_t axml(unsigned char *x, int utf8, const char *label, const char *lib, int bare) {
    const char *str[7] = {bare ? "" : "name", bare ? "" : "label", "manifest", "application", "uses-library", label, lib};
    size_t c, o, k, e;
    unsigned i, el;
    memset(x, 0, 4096);
    x[0] = 3;
    x[2] = 8;
    c = 8; /* the string pool */
    x[c] = 1;
    x[c + 2] = 28;
    w32x(x, c + 8, 7);
    w32x(x, c + 16, utf8 ? 0x100 : 0);
    w32x(x, c + 20, 28 + 4 * 7);
    for (i = 0, o = 0; i < 7; i++) {
        size_t n = strlen(str[i]), s0 = c + 28 + 4 * 7 + o;
        w32x(x, c + 28 + 4 * i, (uint32_t)o);
        if (utf8) {
            x[s0] = x[s0 + 1] = (unsigned char)n;
            memcpy(x + s0 + 2, str[i], n);
            o += n + 3;
        } else {
            x[s0] = (unsigned char)n;
            for (k = 0; k < n; k++) x[s0 + 2 + 2 * k] = (unsigned char)str[i][k];
            o += 2 * n + 4;
        }
    }
    o = (28 + 4 * 7 + o + 3) & ~(size_t)3;
    w32x(x, c + 4, (uint32_t)o);
    c += o; /* resource ids of name and label */
    x[c] = 0x80;
    x[c + 1] = 1;
    x[c + 2] = 8;
    w32x(x, c + 4, 16);
    w32x(x, c + 8, 0x01010003);
    w32x(x, c + 12, 0x01010001);
    c += 16;
    for (el = 2; el <= 4; el++, c = e) { /* the elements, each starting; uses-library's name as a typed string */
        e = c + 36 + (el > 2 ? 20 : 0);
        x[c] = 2;
        x[c + 1] = 1;
        x[c + 2] = 16;
        w32x(x, c + 4, (uint32_t)(e - c));
        w32x(x, c + 12, 0xffffffff);
        w32x(x, c + 16, 0xffffffff);
        w32x(x, c + 20, el);
        x[c + 24] = 20;
        x[c + 26] = 20;
        x[c + 28] = el > 2;
        if (el > 2) {
            w32x(x, c + 36, 0xffffffff);
            w32x(x, c + 40, el == 3 ? 1 : 0);
            w32x(x, c + 44, el == 3 ? 5 : 0xffffffff);
            x[c + 48] = 8;
            x[c + 51] = 3;
            w32x(x, c + 52, el == 3 ? 5 : 6);
        }
    }
    w32x(x, 4, (uint32_t)c);
    return c;
}

static void cut(const char *path, unsigned off, uint32_t v) { /* one field changed */
    FILE *o;
    size_t n;
    if (!(o = fopen(path, "rb"))) return;
    n = fread(f, 1, sizeof(f), o);
    fclose(o);
    w32(off, v);
    if (!(o = fopen(path, "wb"))) return;
    fwrite(f, 1, n, o);
    fclose(o);
}

int main(void) {
    static const char S[] = "out/verify_stock.odex", N[] = "out/verify_new.odex", L[] = "out/verify_lib.odex";
    static unsigned char m[4096];
    static char many[1600 * 64];
    char *out, *all, *p;
    unsigned i, bad = 0;
    size_t ml, l;

    make(S, "La; Lb; -Lc; -Ld;", "");
    check(verify_rejected(S, &out) == 2 && !strcmp(out, "Lc;\nLd;\n"), "the classes turned down");
    free(out);
    make(N, "La; Lb;", "");
    check(verify_rejected(N, &out) == 0 && out && !out[0], "none turned down");
    free(out);
    for (i = 0, l = 0; i < 1500; i++) /* more than 64 KiB of names */
        l += snprintf(many + l, sizeof(many) - l, " -Lcom/example/a/rather/long/package/name/for/the/test/C%04u;", i);
    make(N, many, "");
    i = verify_rejected(N, &out);
    for (l = 0, p = out; p && *p; p++) l += *p == '\n';
    check(i == 1500 && l == 1500 && strlen(out) > 64 << 10 && strstr(out, "/C1499;\n"), "every class, however many");
    free(out);

    make(N, "La; -Lb; -Lc; -Lnew; -Lnew$1;", "");
    verify_rejected(N, &out);
    check(verify_filter(S, out, VERIFY_BAD) == 0 && !strcmp(out, "Lc;\n"), "those the factory app has turned down");
    verify_rejected(N, &all);
    verify_except(all, out);
    check(!strcmp(all, "Lb;\nLnew;\nLnew$1;\n"), "taken out of the list");
    verify_except(all, "Lnew;");
    check(!strcmp(all, "Lb;\nLnew$1;\n"), "only the whole name, with no line end");
    verify_except(all, "");
    check(!strcmp(all, "Lb;\nLnew$1;\n"), "nothing to take out");

    make(L, "La; -Lb; Lnew$1;", "/system/framework/com.x.bt.odex");
    check(verify_filter(L, all, VERIFY_BAD | VERIFY_NONE) == 0 && !strcmp(all, "Lb;\n"), "accepted with the library");
    check(verify_filter(L, all, VERIFY_OK | VERIFY_NONE) == 0 && !all[0], "all taken out");
    check(verify_loaded(L, "/system/framework/com.x.bt.jar"), "library loaded from its odex");
    check(!verify_loaded(L, "/system/framework/x.bt.jar") && !verify_loaded(L, "/system/framework/com.x.jar"), "another library");
    make(L, "La;", "/d/dalvik-cache/system@framework@com.x.bt.jar@classes.dex");
    check(verify_loaded(L, "/system/framework/com.x.bt.jar"), "library loaded from the dalvik cache");
    make(L, "La;", "/system/framework/core.odex");
    check(!verify_loaded(L, "/system/framework/com.x.bt.jar"), "library left out");

    strcpy(out, "La;\n");
    check(verify_filter("out/none", out, VERIFY_OK) == -1 && !strcmp(out, "La;\n"), "no file: the list stays");
    free(out);
    free(all);
    check(verify_rejected("out/none", &out) == -1 && !out, "no file");
    for (i = 0; i < 152; i += 4) { /* a damaged header must not be read past the file's end */
        make(N, "La; -Lb;", "");
        cut(N, i, 0xfffffff0);
        bad += verify_rejected(N, &out) > 2;
        free(out);
        make(N, "La; -Lb;", "");
        cut(N, i, 0x7ff);
        bad += verify_rejected(N, &out) > 2;
        free(out);
        verify_loaded(N, "/a.jar");
    }
    check(!bad, "damaged headers");

    for (i = 0; i < 4; i++) {
        ml = axml(m, i & 1, "Bluetooth", "com.y.lib", i >> 1);
        check(manifest_uses(m, ml, "com.y.lib"), "a library the manifest uses");
        check(!manifest_uses(m, ml, "com.y.li") && !manifest_uses(m, ml, "Bluetooth") && !manifest_uses(m, ml, "manifest"),
              "only a uses-library name, whole");
        ml = axml(m, i & 1, "com.y.lib", "com.z.other", i >> 1);
        check(!manifest_uses(m, ml, "com.y.lib") && manifest_uses(m, ml, "com.z.other"), "a library name as a label");
    }
    ml = axml(m, 1, "Bluetooth", "com.y.lib", 0);
    for (l = 0, bad = 0; l < ml; l++) bad += manifest_uses(m, l, "com.y.lib"); /* cut short: none is whole */
    for (l = 0; l < ml; l++) {
        unsigned char k = m[l];
        m[l] = 0xff;
        manifest_uses(m, ml, "com.y.lib"); /* a damaged byte: must not be read past the end */
        m[l] = k;
    }
    check(!bad, "a manifest cut short");

    unlink(S);
    unlink(N);
    unlink(L);
    printf("verify host test: %d passed, %d failed\n", passed, failed);
    return failed != 0;
}
