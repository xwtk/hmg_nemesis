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

static unsigned char f[8192];

static void w32(unsigned off, uint32_t v) {
    f[off] = v;
    f[off + 1] = v >> 8;
    f[off + 2] = v >> 16;
    f[off + 3] = v >> 24;
}

/* An odex whose classes are the names of list, one per word; a '-' before a name: the verifier turned it down. */
static void make(const char *path, const char *list, const char *dep) {
    enum { DEX = 40, STR = 112 };
    unsigned n = 0, i, typ, cls, data, len;
    char names[32][64];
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
    static const unsigned char M16[] = {9, 9, 6, 0, 'c', 0, 'o', 0, 'm', 0, '.', 0, 'b', 0, 't', 0, 0, 0, 1, 1},
                               M8[] = {9, 6, 6, 'c', 'o', 'm', '.', 'b', 't', 0, 1};
    char out[512], all[512], small[12];
    unsigned i, bad = 0;

    make(S, "La; Lb; -Lc; -Ld;", "");
    check(verify_rejected(S, out, sizeof(out)) == 2 && !strcmp(out, "Lc;\nLd;\n"), "the classes turned down");
    make(N, "La; Lb;", "");
    check(verify_rejected(N, out, sizeof(out)) == 0 && !out[0], "none turned down");
    make(N, "La; -Lb; -Lc; -Lnew; -Lnew$1;", "");
    check(verify_rejected(N, small, sizeof(small)) == 4 && !strcmp(small, "Lb;\nLc;\n"), "a short buffer holds whole names");

    verify_rejected(N, out, sizeof(out));
    check(verify_filter(S, out, VERIFY_BAD) == 0 && !strcmp(out, "Lc;\n"), "those the factory app has turned down");
    verify_rejected(N, all, sizeof(all));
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
    check(verify_rejected("out/none", out, sizeof(out)) == -1, "no file");
    for (i = 0; i < 152; i += 4) { /* a damaged header must not be read past the file's end */
        make(N, "La; -Lb;", "");
        cut(N, i, 0xfffffff0);
        bad += verify_rejected(N, out, sizeof(out)) > 2;
        make(N, "La; -Lb;", "");
        cut(N, i, 0x7ff);
        bad += verify_rejected(N, out, sizeof(out)) > 2;
        verify_loaded(N, "/a.jar");
    }
    check(!bad, "damaged headers");

    check(manifest_has(M16, sizeof(M16), "com.bt") && manifest_has(M8, sizeof(M8), "com.bt"), "manifest strings");
    check(!manifest_has(M16, sizeof(M16), "com.b") && !manifest_has(M8, sizeof(M8), "om.bt") && !manifest_has(M8, 8, "com.bt"),
          "only whole strings");

    unlink(S);
    unlink(N);
    unlink(L);
    printf("verify host test: %d passed, %d failed\n", passed, failed);
    return failed != 0;
}
