/*
 * Host tests for native/ini.c and native/meta.c (descriptor 1.1).
 * Build and run: make test-meta
 */
#include "../native/nemesis.h"

int read_file(const char *path, char *buf, size_t cap) {
    FILE *f = fopen(path, "rb");
    size_t n;
    if (!f) return -1;
    n = fread(buf, 1, cap - 1, f);
    buf[n] = 0;
    fclose(f);
    return (int)n;
}

static int fails, checks;

#define CHECK(cond, ...)                                  \
    do {                                                  \
        checks++;                                         \
        if (!(cond)) {                                    \
            fails++;                                      \
            fprintf(stderr, "FAIL %s:%d: ", __FILE__, __LINE__); \
            fprintf(stderr, __VA_ARGS__);                 \
            fputc('\n', stderr);                          \
        }                                                 \
    } while (0)

static int parse(const char *text, ini_file *ini, pkg_meta *m, char *err, size_t ecap) {
    if (ini_load_mem(ini, text) != 0) {
        snprintf(err, ecap, "ini: %s", ini->err);
        return -1;
    }
    return meta_parse(ini, m, err, ecap);
}

static const char *installed[][2] = {
    {"adb.tcp", "1.2.0"}, {"busybox", "1.36"}, {"noversion", ""}, {NULL, NULL}};

static int lookup(const char *id, char *ver, size_t cap) {
    int i;
    for (i = 0; installed[i][0]; i++) {
        if (!strcmp(installed[i][0], id)) {
            snprintf(ver, cap, "%s", installed[i][1]);
            return 1;
        }
    }
    return 0;
}

static void test_ini(void) {
    ini_file ini;
    const char *v;
    char big[2049];
    CHECK(ini_load_mem(&ini, "[nemesis]\r\nid=a.b\r\nname=  Spaced Name  \r\n") == 0, "crlf");
    v = ini_get(&ini, "nemesis", "id");
    CHECK(v && !strcmp(v, "a.b"), "crlf id '%s'", v ? v : "(null)");
    v = ini_get(&ini, "nemesis", "name");
    CHECK(v && !strcmp(v, "Spaced Name"), "trim '%s'", v ? v : "(null)");
    ini_free(&ini);

    CHECK(ini_load_mem(&ini, "\xEF\xBB\xBF[nemesis]\nid=a.b\n") == 0, "saved with a BOM");
    v = ini_get(&ini, "nemesis", "id");
    CHECK(v && !strcmp(v, "a.b"), "after a BOM: id '%s'", v ? v : "(null)");
    ini_free(&ini);

    CHECK(ini_load_mem(&ini, "[s]\nk=\"say \\\"hi\\\" \\\\ back\"  # tail\n") == 0, "escapes");
    v = ini_get(&ini, "s", "k");
    CHECK(v && !strcmp(v, "say \"hi\" \\ back"), "escapes '%s'", v ? v : "(null)");
    ini_free(&ini);

    CHECK(ini_load_mem(&ini, "[s]\nk=\"line1\r\nline2\rline3\nline4\"\nnext=1\n") == 0, "multiline");
    v = ini_get(&ini, "s", "k");
    CHECK(v && !strcmp(v, "line1\nline2\nline3\nline4"), "multiline '%s'", v ? v : "(null)");
    v = ini_get(&ini, "s", "next");
    CHECK(v && !strcmp(v, "1"), "key after multiline");
    ini_free(&ini);

    CHECK(ini_load_mem(&ini, "[s]\nk=\"=[x]#;\"\n") == 0, "specials in quotes");
    v = ini_get(&ini, "s", "k");
    CHECK(v && !strcmp(v, "=[x]#;"), "specials '%s'", v ? v : "(null)");
    ini_free(&ini);

    CHECK(ini_load_mem(&ini, "[s]\nk=a \"b\" c\n") == 0, "inner quotes unquoted");
    v = ini_get(&ini, "s", "k");
    CHECK(v && !strcmp(v, "a \"b\" c"), "unquoted kept '%s'", v ? v : "(null)");
    ini_free(&ini);

    CHECK(ini_load_mem(&ini, "[s]\nk=\"open\nother=1\n") != 0, "unterminated rejected");
    CHECK(strstr(ini.err, "line 2") && strstr(ini.err, "unterminated"), "err '%s'", ini.err);
    ini_free(&ini);

    memset(big, 'x', sizeof(big) - 1);
    big[sizeof(big) - 1] = 0;
    {
        char text[2200];
        snprintf(text, sizeof(text), "[s]\nk=%s\n", big);
        CHECK(ini_load_mem(&ini, text) != 0, "overflow rejected");
        CHECK(strstr(ini.err, "too long") != NULL, "overflow err '%s'", ini.err);
        ini_free(&ini);
    }
    CHECK(ini_load_mem(&ini, "# c\n; c\n\n[a]\nnoeq\nk=v\n[b]\nk=w\n") == 0, "sections");
    CHECK(!strcmp(ini_get(&ini, "a", "k"), "v") && !strcmp(ini_get(&ini, "b", "k"), "w"), "section keys");
    ini_free(&ini);
}

static void test_meta(void) {
    ini_file ini;
    pkg_meta m;
    char err[128], text[2048], longs[300];
    int i;

    CHECK(parse("[nemesis]\nversion=1.0\nid=old.pkg\ntypes=application,service\n", &ini, &m, err, sizeof(err)) == 0,
          "1.0: %s", err);
    CHECK(!strcmp(m.types, "application,service"), "1.0 types '%s'", m.types);
    CHECK(!strcmp(m.name, "old.pkg"), "name defaults to id");
    ini_free(&ini);

    CHECK(parse("[nemesis]\nid=nover\ntypes=service\n", &ini, &m, err, sizeof(err)) == 0, "no version: %s", err);
    CHECK(!strcmp(m.meta_ver, "1.0") && !strcmp(m.types, "service"), "implicit 1.0");
    ini_free(&ini);

    CHECK(parse("[nemesis]\nversion=1.1\nid=new.pkg\ntype=application, service\ntypes=ignored\n"
                "package-version=1.2.0\nshort-desc=\"Short \\\"one\\\"\"\n"
                "detailed-desc=\"Line A\nLine B\"\ndepends=\"adb.tcp@>=1.0, busybox@any\"\n"
                "os=\"ECOKMC.USA.*\"\nmodels=\"cvev_us, nq5_us\"\n",
                &ini, &m, err, sizeof(err)) == 0, "1.1: %s", err);
    CHECK(!strcmp(m.types, "application, service"), "1.1 type wins '%s'", m.types);
    CHECK(!strcmp(m.pkg_ver, "1.2.0"), "pkg ver");
    CHECK(!strcmp(m.short_desc, "Short \"one\""), "short '%s'", m.short_desc);
    CHECK(!strcmp(m.detailed_desc, "Line A\nLine B"), "detail '%s'", m.detailed_desc);
    CHECK(meta_depends_on(m.depends, "adb.tcp") && meta_depends_on(m.depends, "busybox") &&
          !meta_depends_on(m.depends, "adb"), "depends_on");
    ini_free(&ini);

    CHECK(parse("[nemesis]\nversion=1.1\nid=fallback\ntypes=service\n", &ini, &m, err, sizeof(err)) == 0 &&
          !strcmp(m.types, "service"), "1.1 falls back to types=");
    ini_free(&ini);

    CHECK(parse("[nemesis]\nversion=1.2\nid=fav\nfavicon=res/icon.png\n", &ini, &m, err, sizeof(err)) == 0 &&
          !strcmp(m.favicon, "res/icon.png"), "1.2 favicon: %s", err);
    ini_free(&ini);
    CHECK(parse("[nemesis]\nversion=1.2\nid=fav\nfavicon=../x.png\n", &ini, &m, err, sizeof(err)) != 0,
          "favicon outside the package");
    ini_free(&ini);
    CHECK(parse("[nemesis]\nversion=1.2\nid=fav\nfavicon=/data/x.png\n", &ini, &m, err, sizeof(err)) != 0,
          "absolute favicon");
    ini_free(&ini);

    /* limits are counted in characters after unescaping */
    memset(longs, 'a', 64);
    longs[64] = 0;
    snprintf(text, sizeof(text), "[nemesis]\nid=x\nshort-desc=\"%s\"\n", longs);
    CHECK(parse(text, &ini, &m, err, sizeof(err)) == 0, "64 chars ok: %s", err);
    ini_free(&ini);
    snprintf(text, sizeof(text), "[nemesis]\nid=x\nshort-desc=\"%s\\\"\"\n", longs);
    CHECK(parse(text, &ini, &m, err, sizeof(err)) != 0 && strstr(err, "short-desc"), "65 chars rejected");
    ini_free(&ini);
    snprintf(text, sizeof(text), "[nemesis]\nid=x\nchangelog=\"%s\"\n", longs);
    CHECK(parse(text, &ini, &m, err, sizeof(err)) == 0 && !strcmp(m.changelog, longs), "changelog 64 chars ok: %s", err);
    ini_free(&ini);
    snprintf(text, sizeof(text), "[nemesis]\nid=x\nchangelog=\"%s\\\"\"\n", longs);
    CHECK(parse(text, &ini, &m, err, sizeof(err)) != 0 && strstr(err, "changelog"), "changelog 65 chars rejected");
    ini_free(&ini);
    {
        char utf[200] = "";
        for (i = 0; i < 64; i++) strcat(utf, "\xc3\xa9");
        snprintf(text, sizeof(text), "[nemesis]\nid=x\nshort-desc=%s\n", utf);
        CHECK(parse(text, &ini, &m, err, sizeof(err)) == 0, "64 utf8 chars ok: %s", err);
        ini_free(&ini);
    }
    memset(longs, 'b', 257);
    longs[257] = 0;
    snprintf(text, sizeof(text), "[nemesis]\nid=x\ndetailed-desc=\"%s\"\n", longs);
    CHECK(parse(text, &ini, &m, err, sizeof(err)) != 0 && strstr(err, "detailed-desc"), "257 rejected");
    ini_free(&ini);
    longs[256] = 0;
    snprintf(text, sizeof(text), "[nemesis]\nid=x\ndetailed-desc=\"%s\"\n", longs);
    CHECK(parse(text, &ini, &m, err, sizeof(err)) == 0, "256 ok: %s", err);
    ini_free(&ini);

    {
        static char big[1100], t2[2300];
        memset(big, 'c', 1024);
        big[1024] = 0;
        snprintf(t2, sizeof(t2), "[nemesis]\nid=x\nos=\"%s\"\nmodels=\"%s\"\n", big, big);
        CHECK(parse(t2, &ini, &m, err, sizeof(err)) == 0, "os/models 1024 ok: %s", err);
        ini_free(&ini);
        big[1024] = 'c';
        big[1025] = 0;
        snprintf(t2, sizeof(t2), "[nemesis]\nid=x\nmodels=\"%s\"\n", big);
        CHECK(parse(t2, &ini, &m, err, sizeof(err)) != 0 && strstr(err, "models"), "models 1025 rejected");
        ini_free(&ini);
    }

    CHECK(parse("[nemesis]\nid=x\npackage-version=1.a\n", &ini, &m, err, sizeof(err)) != 0, "bad pkg ver");
    ini_free(&ini);
    CHECK(parse("[nemesis]\nid=x\ndepends=a@>=1.x\n", &ini, &m, err, sizeof(err)) != 0, "bad dep spec");
    ini_free(&ini);
    CHECK(parse("[nemesis]\nid=x\ndepends=a@2.0-\n", &ini, &m, err, sizeof(err)) != 0, "bad range");
    ini_free(&ini);
    CHECK(parse("[nemesis]\nid=x\ndepends=x\n", &ini, &m, err, sizeof(err)) != 0, "self dep");
    ini_free(&ini);
    CHECK(parse("[nemesis]\nid=x\ndepends=!x\n", &ini, &m, err, sizeof(err)) != 0, "self conflict");
    ini_free(&ini);
    CHECK(parse("[nemesis]\nid=x\ndepends=!a@>=1.x\n", &ini, &m, err, sizeof(err)) != 0, "bad conflict spec");
    ini_free(&ini);
    CHECK(parse("[nemesis]\nid=x\ndepends=a,!a\n", &ini, &m, err, sizeof(err)) != 0, "needs and refuses");
    ini_free(&ini);
    CHECK(parse("[nemesis]\nid=x\ndepends=a@>=1, !b@<=2.0\n", &ini, &m, err, sizeof(err)) == 0, "mixed depends");
    {
        char spec[64], reasons[128] = "";
        CHECK(!meta_depends_on(m.depends, "b"), "!b is not a dependency");
        CHECK(meta_conflict_spec(m.depends, "b", spec, sizeof(spec)) && !strcmp(spec, "<=2.0"), "!b spec");
        CHECK(!meta_conflict_spec(m.depends, "a", spec, sizeof(spec)), "a is not a conflict");
        CHECK(meta_deps_unmet(&m, NULL, reasons, sizeof(reasons)) == 1 && !strstr(reasons, "b"), "only a is unmet");
    }
    ini_free(&ini);
    CHECK(parse("[nemesis]\nname=x\n", &ini, &m, err, sizeof(err)) != 0, "missing id");
    ini_free(&ini);
}

/* Values that end up on one line of packages.db, services.db, a queue job or pkg-list. */
static void test_one_line(void) {
    ini_file ini;
    pkg_meta m;
    char err[256];
    CHECK(parse("[nemesis]\nversion=1.3\nid=my.pkg\nname=\"My\nApp\"\ntype=service\n", &ini, &m, err, sizeof(err)) != 0 &&
              strstr(err, "name must be on one line"),
          "a name on two lines is refused: %s", err);
    ini_free(&ini);
    /* The open quote takes the lines up to the next quote into the name. */
    CHECK(parse("[nemesis]\nversion=1.3\nid=my.pkg\nname=\"My App\ntype=service\npackage-version=1.0\n"
                "short-desc=\"Does things\"\n", &ini, &m, err, sizeof(err)) != 0 && strstr(err, "closing \" missing"),
          "a name whose closing quote is missing is refused: %s", err);
    ini_free(&ini);
    CHECK(parse("[nemesis]\nid=my.pkg\nname=\"Arabic | UI\"\n", &ini, &m, err, sizeof(err)) == 0 &&
              !strcmp(m.name, "Arabic | UI"),
          "a bar in the name stays allowed: %s", err);
    ini_free(&ini);
    CHECK(parse("[nemesis]\nversion=1.1\nid=my.pkg\ntype=\"application,\nservice\"\n", &ini, &m, err, sizeof(err)) != 0 &&
              strstr(err, "type must be on one line"),
          "a type on two lines is refused: %s", err);
    ini_free(&ini);
    CHECK(parse("[nemesis]\nversion=1.1\nid=my.pkg\ntype=application|service\n", &ini, &m, err, sizeof(err)) != 0 &&
              strstr(err, "type cannot hold |"),
          "a bar in type is refused: %s", err);
    ini_free(&ini);
    CHECK(parse("[nemesis]\nversion=1.0\nid=my.pkg\ntypes=\"service\nx\"\n", &ini, &m, err, sizeof(err)) != 0,
          "types= of a 1.0 descriptor is checked too");
    ini_free(&ini);
    CHECK(parse("[nemesis]\nversion=1.2\nid=my.pkg\nfavicon=\"res/a\nb.png\"\n", &ini, &m, err, sizeof(err)) != 0 &&
              strstr(err, "favicon"),
          "a favicon on two lines is refused: %s", err);
    ini_free(&ini);
    CHECK(parse("[nemesis]\nversion=1.2\nid=my.pkg\nfavicon=res/a|b.png\n", &ini, &m, err, sizeof(err)) != 0 &&
              strstr(err, "favicon cannot hold |"),
          "a bar in favicon is refused: %s", err);
    ini_free(&ini);
    /* Lists may wrap: they read the same on one line. */
    CHECK(parse("[nemesis]\nid=my.pkg\ndepends=\"adb.tcp@>=1.0,\n  !busybox\"\nos=\"26*,\n25*\"\nmodels=\"CN7,\nNE\"\n",
                &ini, &m, err, sizeof(err)) == 0 &&
              !strpbrk(m.depends, "\r\n") && !strpbrk(m.os, "\r\n") && !strpbrk(m.models, "\r\n") &&
              meta_depends_on(m.depends, "adb.tcp") && meta_list_match(m.os, "250101") && meta_list_match(m.models, "NE"),
          "wrapped lists are read on one line: %s [%s] [%s] [%s]", err, m.depends, m.os, m.models);
    ini_free(&ini);
    CHECK(parse("[nemesis]\nid=my.pkg\n[service.0]\nname=main\nkind=sh\npath=bin/run.sh\nuid=root\nmode=background\n",
                &ini, &m, err, sizeof(err)) == 0,
          "a plain service: %s", err);
    ini_free(&ini);
    {
        static const char *const bad[] = {
            "name=\"a\nb\"", "name=a|b", "kind=\"sh\nx\"", "path=bin/a|b.sh", "path=\"bin/a\nuninstall\"",
            "uid=root|1", "mode=\"background\nx\"", "mode=a|b"};
        char text[256];
        size_t i;
        for (i = 0; i < sizeof(bad) / sizeof(bad[0]); i++) {
            snprintf(text, sizeof(text), "[nemesis]\nid=my.pkg\n[service.5]\n%s\n", bad[i]);
            CHECK(parse(text, &ini, &m, err, sizeof(err)) != 0 && strstr(err, "[service.5]"),
                  "service field %s is refused: %s", bad[i], err);
            ini_free(&ini);
        }
    }
    CHECK(parse("[nemesis]\nid=my.pkg\ndetailed-desc=\"Line one\nLine | two\"\nshort-desc=\"a\nb\"\nchangelog=\"x\ny\"\n",
                &ini, &m, err, sizeof(err)) == 0 && strchr(m.detailed_desc, '\n'),
          "descriptions keep their lines (pkg-list and pkg-info escape them): %s", err);
    ini_free(&ini);
}

static void test_versions(void) {
    CHECK(ver_cmp("1.2", "1.2.0") == 0, "1.2 == 1.2.0");
    CHECK(ver_cmp("1.10", "1.9") > 0, "1.10 > 1.9");
    CHECK(ver_cmp("2", "10") < 0, "2 < 10");
    CHECK(dep_spec_match("1.2", "1.2.0"), "exact");
    CHECK(!dep_spec_match("1.2", "1.3"), "exact miss");
    CHECK(dep_spec_match(">=1.2", "1.10"), ">=");
    CHECK(!dep_spec_match(">=1.2", "1.1.9"), ">= miss");
    CHECK(dep_spec_match("<=2.0", "2.0"), "<=");
    CHECK(!dep_spec_match("<=2.0", "2.0.1"), "<= miss");
    CHECK(dep_spec_match("1.2-1.5", "1.2") && dep_spec_match("1.2-1.5", "1.5") &&
          dep_spec_match("1.2-1.5", "1.4.9"), "range inclusive");
    CHECK(!dep_spec_match("1.2-1.5", "1.5.1") && !dep_spec_match("1.2-1.5", "1.1"), "range miss");
    CHECK(dep_spec_match("any", "") && dep_spec_match("any", NULL), "any");
    CHECK(!dep_spec_match(">=1.0", ""), "no version fails a range");
    CHECK(glob_match("ECOKMC.USA.*", "ECOKMC.USA.0000.V015.012.260507"), "glob *");
    CHECK(!glob_match("ECOKMC.EUR.*", "ECOKMC.USA.0000"), "glob miss");
    CHECK(glob_match("cvev_??", "cvev_us"), "glob ?");
    CHECK(meta_list_match("", "x") && meta_list_match("any", "x") && meta_list_match(" a , any", "x"), "any lists");
    CHECK(meta_list_match("nq5_us, cvev_us", "cvev_us") && !meta_list_match("nq5_us", "cvev_us"), "list");
    CHECK(!meta_list_match("cvev_us", ""), "unknown model only matches any");
}

static int compat_of(const char *desc, const char *os, const char *model, char *reasons, size_t cap) {
    ini_file ini;
    pkg_meta m;
    char err[128];
    int c;
    if (parse(desc, &ini, &m, err, sizeof(err)) != 0) {
        fprintf(stderr, "parse: %s\n", err);
        return -1;
    }
    ini_free(&ini);
    c = meta_compat(&m, os, model, lookup, reasons, cap);
    return c;
}

static void test_compat(void) {
    char r[512];
    const char *os = "ECOKMC.USA.0000.V015.012.260507";
    CHECK(compat_of("[nemesis]\nid=a\n", os, "cvev_us", r, sizeof(r)) == COMPAT_FULL, "1.0 no fields = full");
    CHECK(compat_of("[nemesis]\nversion=1.4\nid=a\nname=Fancy Tool\n", os, "cvev_us", r, sizeof(r)) == COMPAT_NONE &&
          strstr(r, "Package \"Fancy Tool\" requires newer version of NEMESIS."),
          "newer metadata = incompatible, by display name '%s'", r);
    CHECK(compat_of("[nemesis]\nversion=" META_VERSION "\nid=a\n", os, "cvev_us", r, sizeof(r)) == COMPAT_FULL,
          "current metadata = full");
    CHECK(compat_of("[nemesis]\nversion=1.4\nid=nemesis.core\n", os, "cvev_us", r, sizeof(r)) == COMPAT_FULL,
          "a core update may be newer");
    CHECK(compat_of("[nemesis]\nid=a\nos=ECOKMC.USA.*\nmodels=nq5_us\n", os, "cvev_us", r, sizeof(r)) == COMPAT_FULL,
          "deps+os = full even if model differs");
    CHECK(compat_of("[nemesis]\nid=a\nos=ECOKMC.EUR.*\nmodels=cvev_us\n", os, "cvev_us", r, sizeof(r)) == COMPAT_PARTIAL,
          "deps+model = partial");
    CHECK(strstr(r, "os ") != NULL, "partial reason '%s'", r);
    CHECK(compat_of("[nemesis]\nid=a\nos=ECOKMC.EUR.*\nmodels=nq5_us\n", os, "cvev_us", r, sizeof(r)) == COMPAT_NONE,
          "neither = incompatible");
    CHECK(compat_of("[nemesis]\nid=a\ndepends=missing.pkg\n", os, "cvev_us", r, sizeof(r)) == COMPAT_FULL &&
          strstr(r, "dep-missing missing.pkg"), "missing dep is only a reason '%s'", r);
    CHECK(compat_of("[nemesis]\nid=a\ndepends=adb.tcp@>=2.0\n", os, "cvev_us", r, sizeof(r)) == COMPAT_FULL &&
          strstr(r, "dep-version adb.tcp have 1.2.0 need >=2.0"), "dep version is only a reason '%s'", r);
    CHECK(compat_of("[nemesis]\nid=a\ndepends=\"adb.tcp@1.0-1.5, busybox, noversion@any\"\n", os, "x", r, sizeof(r)) ==
          COMPAT_FULL, "deps satisfied '%s'", r);
    CHECK(compat_of("[nemesis]\nid=a\ndepends=noversion@1.0\n", os, "x", r, sizeof(r)) == COMPAT_FULL &&
          strstr(r, "have unknown"), "unversioned dep '%s'", r);
    CHECK(compat_of("[nemesis]\nid=a\nos=\"ECOKMC.USA.*.260507\"\nmodels=cvev_us\n", os, "cvev_us", r, sizeof(r)) == COMPAT_FULL,
          "wildcard in the middle '%s'", r);
    CHECK(compat_of("[nemesis]\nid=a\nos=\"x, ecokmc.usa.????.*.260507\"\nmodels=none\n", os, "cvev_us", r, sizeof(r)) == COMPAT_FULL,
          "list, any case, ? '%s'", r);
    CHECK(compat_of("[nemesis]\nid=a\nos=ECOKMC.USA.*.260903\nmodels=CVEV_*\n", os, "cvev_us", r, sizeof(r)) == COMPAT_PARTIAL,
          "other firmware, same car '%s'", r);
}

static void test_escape(void) {
    char out[64];
    meta_escape_field("a|b%c\nd\re", out, sizeof(out));
    CHECK(!strcmp(out, "a%7Cb%25c%0Ad%0De"), "escape '%s'", out);
    meta_escape_field("abcdef|", out, 8);
    CHECK(!strcmp(out, "abcdef"), "escape truncates whole '%s'", out);
}

static void test_pkg_line(void) {
    pkg_rec p;
    char out[64], longid[128];
    memset(longid, 'a', 100);
    strcpy(longid + 100, "|b|0|x");
    CHECK(meta_pkg_line(longid, &p) != 0, "an id too long for its field");
    CHECK(meta_pkg_line("adb.tcp|ADB over Wi-Fi|0|application,service", &p) == 0 && !strcmp(p.id, "adb.tcp") &&
              !strcmp(p.name, "ADB over Wi-Fi") && p.locked == 0 && !strcmp(p.types, "application,service"),
          "plain line");
    CHECK(meta_pkg_line("usb-handler|USB Handler|1|", &p) == 0 && p.locked == 1 && !p.types[0], "locked, no types");
    CHECK(meta_pkg_line("arabic.ui|Arabic language | for you|0|application", &p) == 0 &&
              !strcmp(p.name, "Arabic language | for you") && p.locked == 0 && !strcmp(p.types, "application"),
          "a name with a bar '%s' '%s'", p.name, p.types);
    CHECK(meta_pkg_line("a.b|Part | 1 | 2|0|application", &p) == 0 && !strcmp(p.name, "Part | 1 | 2") && p.locked == 0,
          "a digit after a bar in the name is not locked");
    meta_escape_field(p.name, out, sizeof(out));
    CHECK(!strcmp(out, "Part %7C 1 %7C 2"), "pkg-list name '%s'", out);
    /* As older versions rewrote a line whose name had a bar: the rest of the name is gone. */
    CHECK(meta_pkg_line("arabic.ui|Arabic language |0|0|application", &p) == 0 && p.locked == 0 &&
              !strcmp(p.types, "application"),
          "a record an older version rewrote '%s'", p.types);
    CHECK(meta_pkg_line("a|b|0", &p) != 0, "three fields");
    CHECK(meta_pkg_line("a", &p) != 0, "no bar");
    CHECK(meta_pkg_line("|b|0|x", &p) != 0, "no id");
}

static void test_blacklist(void) {
    CHECK(meta_blacklisted("hmgapi", "1.0.99.9"), "HMG-API rc.9 blacklisted");
    CHECK(meta_blacklisted("hmgapi", "1.0.99.1"), "HMG-API rc.1 blacklisted");
    CHECK(meta_blacklisted("hmgapi", "1.0.2"), "HMG-API 1.0.2 blacklisted");
    CHECK(meta_blacklisted("hmgapi", ""), "HMG-API with no version blacklisted");
    CHECK(!meta_blacklisted("hmgapi", "1.0.99.10"), "HMG-API rc.10 allowed");
    CHECK(!meta_blacklisted("hmgapi", "1.1.0"), "HMG-API 1.1.0 allowed");
    CHECK(!meta_blacklisted("hmgapi.cam", "0.1"), "an HMG-API mod is not HMG-API");
    CHECK(!meta_blacklisted("adb.tcp", "1.0"), "other packages allowed");
}

static int sw(const char *text, const char *ver) {
    return meta_syswrite(text, strlen(text), ver);
}

static void test_syswrite(void) {
    CHECK(sw("#!/system/bin/sh\nnemesis remount rw\n", "1.2"), "1.2 remount rw");
    CHECK(sw("/system/xbin/nemesis remount rw || exit 1", ""), "unversioned, full path, no newline");
    CHECK(sw("\"$NEM\" remount \"rw\";", "1.1"), "through a variable, quoted");
    CHECK(sw("nemesis remount ro; nemesis remount rw", "1.2"), "second remount on a line");
    CHECK(sw("nemesis remount --bypass-livepatch", "1.2"), "rw is the default");
    CHECK(!sw("nemesis remount ro\n  # nemesis remount rw\n", "1.2"), "ro and comments");
    CHECK(!sw("mount -o remount,rw /system", "1.2"), "not a nemesis remount");
    CHECK(!sw("nemesis remount rwx", "1.2"), "whole word");
    CHECK(!sw("nemesis remount rw\n", "1.3"), "1.3 plain rw is covered by LivePatch");
    CHECK(sw("nemesis remount rw --bypass-livepatch\r\n", "1.3"), "1.3 bypass");
    CHECK(sw("nemesis remount --bypass-livepatch rw", "1.4"), "later version, other order");
    CHECK(!sw("nemesis remount ro --bypass-livepatch", "1.3"), "bypass with ro");
    CHECK(!sw("nemesis remount rw\necho --bypass-livepatch", "1.3"), "flag on another line");
}

/* 'w' or 'r' when root -c remounts by itself, '-' when the shell gets the command. */
static int rem(const char *cmd) {
    int rw = -1;
    return !meta_sys_remount(cmd, &rw) ? '-' : rw ? 'w' : 'r';
}

/* What the shell gets for a longer command. */
static int own(const char *cmd, const char *want) {
    char buf[1024];
    snprintf(buf, sizeof(buf), "%s", cmd);
    meta_own_mount(buf);
    if (strcmp(buf, want)) fprintf(stderr, "  got: %s\n", buf);
    return !strcmp(buf, want);
}

static void test_sys_remount(void) {
    CHECK(rem("mount -o remount,rw /system") == 'w', "plain rw");
    CHECK(rem("mount -o rw,remount /system") == 'w', "options the other way round");
    CHECK(rem("  /system/bin/mount -o remount,rw /system/ ") == 'w', "full path, spaces");
    CHECK(rem("toolbox mount -o remount /system") == 'w', "toolbox, no rw");
    CHECK(rem("mount -o remount,rw -t ext4 /dev/block/platform/bdm/by-name/system /system") == 'w', "with the device");
    CHECK(rem("mount -o remount,rw /") == 'w', "root");
    CHECK(rem("mount -o remount,ro /system") == 'r', "plain ro");
    CHECK(rem("mount -o ro,remount -t ext4 /dev/block/rwdisk /system") == 'r', "ro, rw in the device's name");
    CHECK(rem("mount -o remount,rw /system && cp a /system/b") == '-', "a command after it");
    CHECK(rem("mount -o remount,rw /system; id") == '-', "after a semicolon");
    CHECK(rem("mount -o remount,rw /system\nid") == '-', "on a second line");
    CHECK(rem("mount -o remount,rw /system 2>/dev/null") == '-', "a redirect is the shell's");
    CHECK(rem("cp /system/etc/remount_mount.txt /data") == '-', "only the names match");
    CHECK(rem("/system/xbin/nemesis remount rw --bypass-livepatch") == '-', "nemesis remount keeps its flag");
    CHECK(rem("mount -o remount,rw /data") == '-', "another partition");
    CHECK(rem("mount -oro,remount /system") == 'r' && rem("mount -oremount,ro /system") == 'r', "-o with its list attached, ro");
    CHECK(rem("mount -orw,remount /system") == 'w', "-o with its list attached, rw");
    CHECK(rem("mount -r -o remount /system") == 'r', "-r");
    CHECK(own("/system/bin/mount -o remount,rw /system 2>/dev/null", "mount -o remount,rw /system 2>/dev/null"), "own mount: path and a redirect");
    CHECK(own("toolbox mount -o remount,rw /system && cp a /system/b", "mount -o remount,rw /system && cp a /system/b"), "own mount: toolbox, a command after it");
    CHECK(own("id; /system/bin/toolbox mount -o remount,rw \"/system\"\nid", "id; mount -o remount,rw \"/system\"\nid"), "own mount: second command, quoted target");
    CHECK(own("if ! /system/bin/mount -oremount,rw /; then exit 1; fi", "if ! mount -oremount,rw /; then exit 1; fi"), "own mount: after if !");
    CHECK(own("(/system/bin/mount -o remount,ro /system)", "(mount -o remount,ro /system)"), "own mount: in a subshell");
    CHECK(own("/system/bin/mount -o remount,rw /data; id", "/system/bin/mount -o remount,rw /data; id"), "own mount: another partition stays");
    CHECK(rem("/data/tools/mount -o remount,rw /system") == '-' && own("/data/tools/mount -o remount,rw /system; id", "/data/tools/mount -o remount,rw /system; id"), "own mount: another program called mount stays");
    CHECK(own("cp /system/bin/mount /data/remount; id", "cp /system/bin/mount /data/remount; id"), "own mount: a file name stays");
    CHECK(own("grep '/system/bin/mount -o remount,rw /system' x", "grep '/system/bin/mount -o remount,rw /system' x"), "own mount: text in quotes stays");
    CHECK(own("\"/system/bin/mount\" -o remount,rw /system", "mount -o remount,rw /system"), "own mount: quoted path");
    CHECK(own("'mount' -o remount,rw /system; \"toolbox\" 'mount' -o remount,rw /system", "mount -o remount,rw /system; mount -o remount,rw /system"), "own mount: quoted names");
    CHECK(own("\"/system/bin/mount -o remount,rw /system\"", "\"/system/bin/mount -o remount,rw /system\""), "own mount: all in one pair of quotes stays");
    CHECK(own("echo 'a; /system/bin/mount -o remount,rw /system' \"b; toolbox mount -o remount /system\"", "echo 'a; /system/bin/mount -o remount,rw /system' \"b; toolbox mount -o remount /system\""), "own mount: a separator in quotes is text");
    CHECK(own("echo \\\"; /system/bin/mount -o remount,rw /system", "echo \\\"; mount -o remount,rw /system"), "own mount: an escaped quote opens nothing");
    CHECK(own("x=\"$(/system/bin/mount -o remount,rw /system 2>&1)\" || `toolbox mount -o remount /system`", "x=\"$(mount -o remount,rw /system 2>&1)\" || `mount -o remount /system`"), "own mount: command substitution");
    CHECK(own("mount -o remount,rw /system;id", "mount -o remount,rw /system;id") && own("", ""), "own mount: nothing to change");
    CHECK(rem("mount /system") == '-' && rem("mount") == '-' && rem("toolbox") == '-', "no remount");
}

int main(void) {
    test_syswrite();
    test_sys_remount();
    test_blacklist();
    test_ini();
    test_meta();
    test_one_line();
    test_versions();
    test_compat();
    test_escape();
    test_pkg_line();
    printf("%d/%d meta host checks passed\n", checks - fails, checks);
    return fails ? 1 : 0;
}
