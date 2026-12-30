#include "nemesis.h"

#include <ctype.h>

/*
 * Descriptor metadata (NEMESIS.data [nemesis]) parsing, version specs and
 * compatibility. Pure logic: the caller supplies the device OS/model and a
 * lookup for installed package versions, so this file also builds on the host.
 */

static size_t utf8_chars(const char *s) {
    size_t n = 0;
    for (; *s; s++) {
        if (((unsigned char)*s & 0xC0) != 0x80) n++;
    }
    return n;
}

static void trim_copy(char *out, size_t cap, const char *s, size_t len) {
    while (len && (*s == ' ' || *s == '\t' || *s == '\n')) {
        s++;
        len--;
    }
    while (len && (s[len - 1] == ' ' || s[len - 1] == '\t' || s[len - 1] == '\n')) len--;
    if (len >= cap) len = cap - 1;
    memcpy(out, s, len);
    out[len] = 0;
}

/* Next comma separated item from *p, trimmed. Returns 0 at the end. */
int meta_list_next(const char **p, char *out, size_t cap) {
    const char *s = *p, *e;
    while (*s == ',' || *s == ' ' || *s == '\t' || *s == '\n') s++;
    if (!*s) return 0;
    e = strchr(s, ',');
    if (!e) e = s + strlen(s);
    trim_copy(out, cap, s, (size_t)(e - s));
    *p = e;
    return 1;
}

int ver_valid(const char *v) {
    int digits = 0;
    if (!v || !*v) return 0;
    for (; *v; v++) {
        if (*v >= '0' && *v <= '9') {
            digits++;
        } else if (*v == '.' && digits) {
            digits = 0;
        } else {
            return 0;
        }
    }
    return digits > 0;
}

/* Dotted numeric comparison; missing parts count as 0 (1.2 == 1.2.0). */
int ver_cmp(const char *a, const char *b) {
    while (*a || *b) {
        unsigned long x = 0, y = 0;
        while (*a >= '0' && *a <= '9') x = x * 10 + (unsigned long)(*a++ - '0');
        while (*b >= '0' && *b <= '9') y = y * 10 + (unsigned long)(*b++ - '0');
        if (x != y) return x < y ? -1 : 1;
        if (*a == '.') a++;
        if (*b == '.') b++;
    }
    return 0;
}

/* Checks the part after '@'. Returns 1 valid, 0 not. */
static int spec_valid(const char *spec) {
    char lo[32];
    const char *dash;
    if (!strcmp(spec, "any")) return 1;
    if (!strncmp(spec, ">=", 2) || !strncmp(spec, "<=", 2)) return ver_valid(spec + 2);
    dash = strchr(spec, '-');
    if (dash) {
        size_t n = (size_t)(dash - spec);
        if (n == 0 || n >= sizeof(lo)) return 0;
        memcpy(lo, spec, n);
        lo[n] = 0;
        return ver_valid(lo) && ver_valid(dash + 1);
    }
    return ver_valid(spec);
}

int dep_spec_match(const char *spec, const char *have) {
    char lo[32];
    const char *dash;
    if (!spec || !*spec || !strcmp(spec, "any")) return 1;
    if (!have || !ver_valid(have)) return 0;
    if (!strncmp(spec, ">=", 2)) return ver_cmp(have, spec + 2) >= 0;
    if (!strncmp(spec, "<=", 2)) return ver_cmp(have, spec + 2) <= 0;
    dash = strchr(spec, '-');
    if (dash) {
        size_t n = (size_t)(dash - spec);
        if (n >= sizeof(lo)) return 0;
        memcpy(lo, spec, n);
        lo[n] = 0;
        return ver_cmp(have, lo) >= 0 && ver_cmp(have, dash + 1) <= 0;
    }
    return ver_cmp(have, spec) == 0;
}

/* Splits "id@spec" (or bare "id", meaning any) into its parts. */
int dep_split(const char *item, char *id, size_t idcap, char *spec, size_t scap) {
    const char *at = strchr(item, '@');
    if (!at) {
        trim_copy(id, idcap, item, strlen(item));
        snprintf(spec, scap, "any");
    } else {
        trim_copy(id, idcap, item, (size_t)(at - item));
        trim_copy(spec, scap, at + 1, strlen(at + 1));
    }
    return id[0] ? 0 : -1;
}

/* Returns 1 when the comma list `deps` names `id`. */
int meta_depends_on(const char *deps, const char *id) {
    const char *p = deps;
    char item[160], did[MAX_ID], spec[64];
    while (meta_list_next(&p, item, sizeof(item))) {
        if (dep_split(item, did, sizeof(did), spec, sizeof(spec)) == 0 && !strcmp(did, id))
            return 1;
    }
    return 0;
}

/* The spec `deps` gives for `id`, or NULL. */
const char *meta_dep_spec(const char *deps, const char *id, char *spec, size_t cap) {
    const char *p = deps;
    char item[160], did[MAX_ID];
    while (meta_list_next(&p, item, sizeof(item))) {
        if (dep_split(item, did, sizeof(did), spec, cap) == 0 && !strcmp(did, id)) return spec;
    }
    return NULL;
}

/* The spec `deps` gives for `!id`, or NULL. */
const char *meta_conflict_spec(const char *deps, const char *id, char *spec, size_t cap) {
    const char *p = deps;
    char item[160], did[MAX_ID];
    while (meta_list_next(&p, item, sizeof(item))) {
        if (item[0] == '!' && dep_split(item + 1, did, sizeof(did), spec, cap) == 0 && !strcmp(did, id))
            return spec;
    }
    return NULL;
}

int glob_match(const char *pat, const char *s) {
    if (!*pat) return !*s;
    if (*pat == '*') {
        while (pat[1] == '*') pat++;
        for (;; s++) {
            if (glob_match(pat + 1, s)) return 1;
            if (!*s) return 0;
        }
    }
    if (!*s) return 0;
    if (*pat == '?' || tolower((unsigned char)*pat) == tolower((unsigned char)*s))
        return glob_match(pat + 1, s + 1);
    return 0;
}

/* An empty list or "any" matches everything; otherwise any glob item must match. */
int meta_list_match(const char *list, const char *value) {
    const char *p = list;
    char item[160];
    int seen = 0;
    if (!list) return 1;
    while (meta_list_next(&p, item, sizeof(item))) {
        seen = 1;
        if (!strcmp(item, "any")) return 1;
        if (value && glob_match(item, value)) return 1;
    }
    return !seen;
}

/* Returns 1 when the comma list `types` names `want`. */
int type_has(const char *types, const char *want) {
    const char *p = types;
    char item[64];
    if (!types) return 0;
    while (meta_list_next(&p, item, sizeof(item)))
        if (!strcmp(item, want)) return 1;
    return 0;
}

static int set_field(char *dst, size_t cap, const char *v, const char *key, char *err, size_t ecap) {
    if (!v) {
        dst[0] = 0;
        return 0;
    }
    if (strlen(v) >= cap) {
        snprintf(err, ecap, "%s is too long", key);
        return -1;
    }
    snprintf(dst, cap, "%s", v);
    return 0;
}

/* A value that goes on one line of packages.db, services.db, a queue job or pkg-list: a line break there
 * starts a new record, and a bar starts a new field where the reader counts them. */
static int one_line(const char *v, int bar, const char *key, char *err, size_t ecap) {
    if (v && strpbrk(v, "\r\n")) snprintf(err, ecap, "%s must be on one line", key);
    else if (v && bar && strchr(v, '|')) snprintf(err, ecap, "%s cannot hold |", key);
    else return 0;
    return -1;
}

/* A list may wrap inside its quotes; it reads the same on one line, as pkg-info prints it. */
static void unwrap(char *s) {
    for (; *s; s++)
        if (*s == '\r' || *s == '\n') *s = ' ';
}

static int services_ok(const ini_file *ini, char *err, size_t ecap) {
    static const char *const keys[] = {"name", "kind", "path", "uid", "mode"};
    char sec[32], key[48];
    size_t k;
    int i;
    for (i = 0; i < 32; i++) {
        snprintf(sec, sizeof(sec), "service.%d", i);
        for (k = 0; k < sizeof(keys) / sizeof(keys[0]); k++) {
            snprintf(key, sizeof(key), "[%s] %s", sec, keys[k]);
            if (one_line(ini_get(ini, sec, keys[k]), 1, key, err, ecap)) return -1;
        }
    }
    return 0;
}

/* depends= items are id, id@spec, or !id, !id@spec for an incompatible package. */
static int depends_ok(const char *list, const char *self, char *err, size_t ecap) {
    const char *p = list;
    char item[160], id[MAX_ID], spec[64];
    while (meta_list_next(&p, item, sizeof(item))) {
        int bang = item[0] == '!';
        if (dep_split(item + bang, id, sizeof(id), spec, sizeof(spec)) != 0 || !spec_valid(spec)) {
            snprintf(err, ecap, "bad depends entry: %s", item);
            return -1;
        }
        if (!strcmp(id, self)) {
            snprintf(err, ecap, "package names itself in depends");
            return -1;
        }
        if (bang && meta_depends_on(list, id)) {
            snprintf(err, ecap, "depends both needs and refuses %s", id);
            return -1;
        }
    }
    return 0;
}

int meta_parse(const ini_file *ini, pkg_meta *m, char *err, size_t ecap) {
    const char *v, *t;
    memset(m, 0, sizeof(*m));
    if (err && ecap) err[0] = 0;
    v = ini_get(ini, "nemesis", "version");
    snprintf(m->meta_ver, sizeof(m->meta_ver), "%s", v && *v ? v : "1.0");
    if (!ver_valid(m->meta_ver)) {
        snprintf(err, ecap, "bad version=%s", m->meta_ver);
        return -1;
    }
    v = ini_get(ini, "nemesis", "id");
    if (!v || !*v) {
        snprintf(err, ecap, "missing id");
        return -1;
    }
    if (set_field(m->id, sizeof(m->id), v, "id", err, ecap)) return -1;
    v = ini_get(ini, "nemesis", "name");
    if (v && strpbrk(v, "\r\n")) {
        /* Most often a quote left open: the name runs on to the next quote in the file. */
        snprintf(err, ecap, "name must be on one line (is its closing \" missing?)");
        return -1;
    }
    if (set_field(m->name, sizeof(m->name), v && *v ? v : m->id, "name", err, ecap)) return -1;
    /* 1.1 names the key type=; 1.0 used types=. Either is read as a fallback. */
    t = ini_get(ini, "nemesis", "type");
    v = ini_get(ini, "nemesis", "types");
    if (ver_cmp(m->meta_ver, "1.1") >= 0) {
        if (!t || !*t) t = v;
    } else if (v && *v) {
        t = v;
    }
    if (one_line(t, 1, "type", err, ecap) || set_field(m->types, sizeof(m->types), t, "type", err, ecap)) return -1;
    v = ini_get(ini, "nemesis", "package-version");
    if (v && *v && !ver_valid(v)) {
        snprintf(err, ecap, "package-version must be dotted numbers: %s", v);
        return -1;
    }
    if (set_field(m->pkg_ver, sizeof(m->pkg_ver), v, "package-version", err, ecap)) return -1;
    v = ini_get(ini, "nemesis", "short-desc");
    if (v && utf8_chars(v) > META_SHORT_MAX) {
        snprintf(err, ecap, "short-desc is over %d characters", META_SHORT_MAX);
        return -1;
    }
    if (set_field(m->short_desc, sizeof(m->short_desc), v, "short-desc", err, ecap)) return -1;
    v = ini_get(ini, "nemesis", "detailed-desc");
    if (v && utf8_chars(v) > META_DETAIL_MAX) {
        snprintf(err, ecap, "detailed-desc is over %d characters", META_DETAIL_MAX);
        return -1;
    }
    if (set_field(m->detailed_desc, sizeof(m->detailed_desc), v, "detailed-desc", err, ecap)) return -1;
    v = ini_get(ini, "nemesis", "changelog");
    if (v && utf8_chars(v) > META_SHORT_MAX) {
        snprintf(err, ecap, "changelog is over %d characters", META_SHORT_MAX);
        return -1;
    }
    if (set_field(m->changelog, sizeof(m->changelog), v, "changelog", err, ecap)) return -1;
    v = ini_get(ini, "nemesis", "depends");
    if (set_field(m->depends, sizeof(m->depends), v, "depends", err, ecap)) return -1;
    unwrap(m->depends);
    if (depends_ok(m->depends, m->id, err, ecap)) return -1;
    if (set_field(m->os, sizeof(m->os), ini_get(ini, "nemesis", "os"), "os", err, ecap)) return -1;
    if (set_field(m->models, sizeof(m->models), ini_get(ini, "nemesis", "models"), "models", err, ecap))
        return -1;
    unwrap(m->os);
    unwrap(m->models);
    v = ini_get(ini, "nemesis", "favicon");
    if (one_line(v, 1, "favicon", err, ecap)) return -1;
    if (v && *v && (v[0] == '/' || strstr(v, "..") || strchr(v, '\\'))) {
        snprintf(err, ecap, "favicon must be a path inside the package: %s", v);
        return -1;
    }
    if (set_field(m->favicon, sizeof(m->favicon), v, "favicon", err, ecap)) return -1;
    return services_ok(ini, err, ecap);
}

static void reason_add(char *out, size_t cap, const char *fmt, const char *a, const char *b, const char *c) {
    size_t n = strlen(out);
    if (n + 1 >= cap) return;
    snprintf(out + n, cap - n, fmt, a, b ? b : "", c ? c : "");
}

/* Appends one reason line per unmet dependency; returns how many. */
int meta_deps_unmet(const pkg_meta *m, meta_lookup_fn lookup, char *reasons, size_t cap) {
    const char *p = m->depends;
    char item[160], id[MAX_ID], spec[64], have[32];
    int unmet = 0;
    while (meta_list_next(&p, item, sizeof(item))) {
        if (item[0] == '!' || dep_split(item, id, sizeof(id), spec, sizeof(spec)) != 0) continue;
        have[0] = 0;
        if (!lookup || !lookup(id, have, sizeof(have))) {
            unmet++;
            reason_add(reasons, cap, "dep-missing %s%s%s\n", id, NULL, NULL);
        } else if (!dep_spec_match(spec, have)) {
            unmet++;
            reason_add(reasons, cap, "dep-version %s have %s need %s\n", id,
                       have[0] ? have : "unknown", spec);
        }
    }
    return unmet;
}

/* Written for a newer NEMESIS: its fields may mean things this binary cannot do.
 * A core update is exempt, since installing it is the way to read them. */
int meta_too_new(const pkg_meta *m) {
    return strcmp(m->id, CORE_ID) && ver_cmp(m->meta_ver, META_VERSION) > 0;
}

/* 1 when `id` at `ver` is on NEMESIS_BLACKLIST; a package with no version counts as 0. */
int meta_blacklisted(const char *id, const char *ver) {
    char spec[64];
    return meta_dep_spec(NEMESIS_BLACKLIST, id, spec, sizeof(spec)) && dep_spec_match(spec, ver && *ver ? ver : "0");
}

static const char *find_in(const char *s, const char *e, const char *word) {
    size_t n = strlen(word);
    for (; (size_t)(e - s) >= n; s++)
        if (!memcmp(s, word, n)) return s;
    return NULL;
}

static int arg_is(const char *s, const char *e, const char *word) {
    size_t n = strlen(word);
    return (size_t)(e - s) >= n && !memcmp(s, word, n) &&
           ((size_t)(e - s) == n || !isalnum((unsigned char)s[n]));
}

/* 1 when a script line asks for a writable /system in a way that gets past LivePatch: before
 * descriptor 1.3 any "remount rw", from 1.3 only a remount with --bypass-livepatch. */
int meta_syswrite(const char *text, size_t n, const char *version) {
    const char *s = text, *end = text + n;
    int old = ver_cmp(version && *version ? version : "1.0", "1.3") < 0;
    while (s < end) {
        const char *e = memchr(s, '\n', (size_t)(end - s)), *p, *a;
        if (!e) e = end;
        while (s < e && (*s == ' ' || *s == '\t')) s++;
        for (p = s; s < e && *s != '#' && (p = find_in(p, e, "remount")) != NULL; p = a) {
            a = p + 7;
            while (a < e && (*a == ' ' || *a == '\t' || *a == '"' || *a == '\'')) a++;
            if (arg_is(a, e, "ro")) continue;
            if (find_in(s, e, "--bypass-livepatch") || (old && arg_is(a, e, "rw"))) return 1;
        }
        s = e + 1;
    }
    return 0;
}

/* 1 when the simple command s[0..n) is a mount that remounts /system; rw is what it asks for, *name the
 * length up to the end of "mount" (/system/bin/, toolbox or busybox before it included). */
static int sys_remount(const char *s, size_t n, int *rw, size_t *name) {
    char buf[MAX_LINE], opt[MAX_LINE + 2], *t, *base, *sv = NULL;
    int remount = 0, sys = 0;
    if (n >= sizeof(buf)) return 0;
    memcpy(buf, s, n);
    buf[n] = 0;
    *rw = 1;
    *name = 0;
    for (t = strtok_r(buf, " \t\"'", &sv); t; t = strtok_r(NULL, " \t\"'", &sv)) {
        if (!*name) {
            base = !strncmp(t, "/system/bin/", 12) ? t + 12 : !strncmp(t, "/system/xbin/", 13) ? t + 13 : t;
            if (!strcmp(base, "toolbox") || !strcmp(base, "busybox")) continue;
            if (strcmp(base, "mount")) return 0;
            *name = (size_t)(t - buf) + strlen(t);
            continue;
        }
        if (!strcmp(t, "-r")) *rw = 0;
        snprintf(opt, sizeof(opt), ",%s,", !strncmp(t, "-o", 2) ? t + 2 : t); /* -o ro or -oro */
        if (strstr(opt, ",remount,")) remount = 1;
        if (strstr(opt, ",ro,")) *rw = 0;
        if (!strcmp(t, "/system") || !strcmp(t, "/system/") || !strcmp(t, "/")) sys = 1;
    }
    return remount && sys;
}

/* 1 when `cmd` (root -c) is one mount command that remounts /system, and nothing else. Whatever does more
 * goes to the shell, where PATH has NEMESIS's own mount. */
int meta_sys_remount(const char *cmd, int *rw) {
    size_t name;
    return !strpbrk(cmd, ";&|<>()`$\\\"'#\n") && sys_remount(cmd, strlen(cmd), rw, &name);
}

/* In a longer command, a remount of /system by path or through toolbox becomes a plain `mount`, so the shell
 * finds NEMESIS's own: the unit refuses its stock one. Text in quotes stays as it is. */
void meta_own_mount(char *cmd) {
    static const char *const kw[] = {"if", "then", "elif", "else", "while", "until", "do", "!", "{", "exec"};
    const char *in = cmd;
    char *out = cmd, q = 0;
    size_t w, name, k, nk = sizeof(kw) / sizeof(kw[0]);
    int rw, odd, start = 1;
    while (*in) {
        if (*in == '\\' && in[1] && q != '\'') {
            if (in[1] != '\n') start = 0;
            *out++ = *in++;
            *out++ = *in++;
            continue;
        }
        if ((!q && strchr(";&|()\n", *in)) ||
                   (q != '\'' && (*in == '`' || (*in == '(' && in > cmd && in[-1] == '$')))) {
            start = 1;
        } else if (start && *in != ' ' && *in != '\t') {
            w = strcspn(in, " \t;&|()`\n");
            for (k = 0; k < nk && (strlen(kw[k]) != w || strncmp(in, kw[k], w)); k++) {}
            if (k < nk) {
                memmove(out, in, w);
                out += w;
                in += w;
                continue;
            }
            start = 0;
            if (sys_remount(in, strcspn(in, ";&|()`\n"), &rw, &name)) {
                if (in[name] == '"' || in[name] == '\'') name++; /* "/system/bin/mount": both quotes go */
                for (odd = 0, k = 0; k < name; k++) odd ^= in[k] == '"' ? 1 : in[k] == '\'' ? 2 : 0;
                if (!odd) {
                    memcpy(out, "mount", 5);
                    out += 5;
                    in += name;
                    continue;
                }
            }
        }
        if (q ? *in == q : *in == '"' || *in == '\'') q = q ? 0 : *in;
        *out++ = *in++;
    }
    *out = 0;
}

/* The verdict is about this head unit only. Unmet dependencies stay listed as
 * reasons, and install refuses them on their own (exit 22). */
int meta_compat(const pkg_meta *m, const char *os_id, const char *model,
                meta_lookup_fn lookup, char *reasons, size_t cap) {
    int os_ok, model_ok;
    reasons[0] = 0;
    meta_deps_unmet(m, lookup, reasons, cap);
    os_ok = meta_list_match(m->os, os_id);
    if (!os_ok) reason_add(reasons, cap, "os %s not in %s%s\n", os_id && *os_id ? os_id : "unknown", m->os, NULL);
    model_ok = meta_list_match(m->models, model);
    if (!model_ok)
        reason_add(reasons, cap, "model %s not in %s%s\n", model && *model ? model : "unknown", m->models, NULL);
    if (meta_too_new(m)) {
        reason_add(reasons, cap, "Package \"%s\" requires newer version of NEMESIS.%s%s\n", m->name, NULL, NULL);
        return COMPAT_NONE;
    }
    if (os_ok) return COMPAT_FULL;
    if (model_ok) return COMPAT_PARTIAL;
    return COMPAT_NONE;
}

const char *compat_name(int c) {
    return c == COMPAT_FULL ? "full" : c == COMPAT_PARTIAL ? "partial" : "incompatible";
}

/* One-line form for pipe separated output: % | CR LF are percent-encoded. */
void meta_escape_field(const char *in, char *out, size_t cap) {
    size_t o = 0;
    if (!cap) return;
    for (; *in && o + 1 < cap; in++) {
        unsigned char c = (unsigned char)*in;
        if (c == '%' || c == '|' || c == '\n' || c == '\r') {
            if (o + 4 > cap) break;
            snprintf(out + o, cap - o, "%%%02X", c);
            o += 3;
        } else {
            out[o++] = (char)c;
        }
    }
    out[o] = 0;
}

/* A packages.db line: id|name|locked|types. A name can hold a bar (some Store packages' do) and an
 * id cannot, so the id ends at the first bar and locked and types are the last two fields. */
int meta_pkg_line(const char *line, pkg_rec *p) {
    char buf[MAX_LINE];
    char *a, *b, *c, *d;
    snprintf(buf, sizeof(buf), "%s", line);
    a = buf;
    b = strchr(a, '|');
    d = strrchr(a, '|');
    if (!b || d == b) return -1;
    *d++ = 0;
    c = strrchr(a, '|');
    if (c == b) return -1;
    *b++ = 0;
    *c++ = 0;
    if (!*a || strlen(a) >= sizeof(p->id)) return -1;
    memset(p, 0, sizeof(*p));
    memcpy(p->id, a, strlen(a));
    snprintf(p->name, sizeof(p->name), "%s", b);
    p->locked = atoi(c);
    snprintf(p->types, sizeof(p->types), "%s", d);
    return 0;
}
