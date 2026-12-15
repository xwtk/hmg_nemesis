/* What dexopt says about the classes of an app. It succeeds even when Android's verifier turns a class down: the
 * class only misses a mark in the odex, and the app fails once it uses it. LivePatch reads the marks here. */
#include "nemesis.h"
#include <stdint.h>
#include <sys/mman.h>
#include <sys/stat.h>

#define CLASS_VERIFIED (1u << 16) /* CLASS_ISPREVERIFIED in class_def.access_flags */

typedef struct {
    const unsigned char *map, *dex;
    size_t size, len;
    uint32_t strs, str_off, types, type_off, classes, class_off;
} odex_view;

static uint32_t rd32(const unsigned char *p) { return p[0] | p[1] << 8 | p[2] << 16 | (uint32_t)p[3] << 24; }

/* n items of w bytes at off, all inside len */
static int fits(size_t len, uint32_t off, uint32_t n, unsigned w) { return off <= len && n <= (len - off) / w; }

static void odex_close(odex_view *o) {
    if (o->map) munmap((void *)o->map, o->size);
    o->map = NULL;
}

/* An odex only: a plain dex has no marks. */
static int odex_open(const char *path, odex_view *o) {
    struct stat st;
    uint32_t off;
    void *m;
    int fd = open(path, O_RDONLY);
    memset(o, 0, sizeof(*o));
    if (fd < 0) return -1;
    if (fstat(fd, &st) != 0 || st.st_size < 152 || st.st_size > 64 << 20 ||
        (m = mmap(NULL, st.st_size, PROT_READ, MAP_PRIVATE, fd, 0)) == MAP_FAILED) {
        close(fd);
        return -1;
    }
    close(fd);
    o->map = m;
    o->size = st.st_size;
    off = rd32(o->map + 8);
    o->len = rd32(o->map + 12);
    if (memcmp(o->map, "dey\n", 4) || off > o->size || o->len < 112 || o->len > o->size - off) goto bad;
    o->dex = o->map + off;
    o->strs = rd32(o->dex + 56);
    o->str_off = rd32(o->dex + 60);
    o->types = rd32(o->dex + 64);
    o->type_off = rd32(o->dex + 68);
    o->classes = rd32(o->dex + 96);
    o->class_off = rd32(o->dex + 100);
    if (memcmp(o->dex, "dex\n", 4) || !fits(o->len, o->str_off, o->strs, 4) || !fits(o->len, o->type_off, o->types, 4) ||
        !fits(o->len, o->class_off, o->classes, 32))
        goto bad;
    return 0;
bad:
    odex_close(o);
    return -1;
}

/* Class i's descriptor ("Lcom/example/A;"), NULL when the file is not sound; *ok: the verifier accepted it. */
static const char *odex_class(const odex_view *o, uint32_t i, int *ok) {
    const unsigned char *c = o->dex + o->class_off + i * 32;
    uint32_t t = rd32(c), s;
    size_t p;
    if (t >= o->types || (s = rd32(o->dex + o->type_off + t * 4)) >= o->strs) return NULL;
    p = rd32(o->dex + o->str_off + s * 4);
    while (p < o->len && o->dex[p] & 0x80) p++; /* its length, a uleb128 */
    if (++p >= o->len || !memchr(o->dex + p, 0, o->len - p)) return NULL;
    *ok = (rd32(c + 4) & CLASS_VERIFIED) != 0;
    return (const char *)o->dex + p;
}

/* The classes of odex the verifier turned down, one descriptor per line in out, as many as fit. Returns how many,
 * -1 when odex cannot be read. */
int verify_rejected(const char *odex, char *out, size_t cap) {
    odex_view o;
    uint32_t i;
    size_t l = 0;
    int ok, n = 0;
    out[0] = 0;
    if (odex_open(odex, &o) != 0) return -1;
    for (i = 0; i < o.classes && n >= 0; i++) {
        const char *name = odex_class(&o, i, &ok);
        if (!name) n = -1;
        else if (!ok) {
            n++;
            if (l + strlen(name) + 2 <= cap) l += snprintf(out + l, cap - l, "%s\n", name);
        }
    }
    odex_close(&o);
    return n;
}

/* Keeps the lines of list that take() says 1 to. */
static void list_keep(char *list, int (*take)(const char *name, const void *ctx), const void *ctx) {
    char *r = list, *w = list;
    while (*r) {
        size_t l = strcspn(r, "\n");
        char end = r[l];
        int t;
        r[l] = 0;
        t = take(r, ctx);
        r[l] = end;
        if (end) l++;
        if (t) {
            memmove(w, r, l);
            w += l;
        }
        r += l;
    }
    *w = 0;
}

struct keep { const odex_view *o; int what; };

static int take_state(const char *name, const void *v) {
    const struct keep *k = v;
    uint32_t i;
    int ok;
    for (i = 0; i < k->o->classes; i++) {
        const char *n = odex_class(k->o, i, &ok);
        if (n && !strcmp(n, name)) return (k->what & (ok ? VERIFY_OK : VERIFY_BAD)) != 0;
    }
    return (k->what & VERIFY_NONE) != 0;
}

/* Keeps the classes of list that odex has accepted, turned down or does not have (what: VERIFY_ flags). -1 when odex
 * cannot be read; list then stays as it is. */
int verify_filter(const char *odex, char *list, int what) {
    odex_view o;
    struct keep k;
    if (odex_open(odex, &o) != 0) return -1;
    k.o = &o;
    k.what = what;
    list_keep(list, take_state, &k);
    odex_close(&o);
    return 0;
}

static int take_other(const char *name, const void *v) {
    const char *p = v;
    size_t n = strlen(name);
    for (; *p; p += strcspn(p, "\n"), p += *p == '\n')
        if (!strncmp(p, name, n) && (p[n] == '\n' || !p[n])) return 0;
    return 1;
}

/* Takes the classes of other out of list. */
void verify_except(char *list, const char *other) { list_keep(list, take_other, other); }

/* Whether odex was made with jar on its class path: dexopt leaves out a jar it cannot load and goes on. Its
 * dependencies name the jar's own odex, in the dalvik cache or beside the jar. */
int verify_loaded(const char *odex, const char *jar) {
    const char *b = strrchr(jar, '/');
    odex_view o;
    uint32_t off, len;
    size_t i, n;
    int r = 0;
    b = b ? b + 1 : jar;
    n = strlen(b);
    if (n > 4 && !strcmp(b + n - 4, ".jar")) n -= 4;
    if (odex_open(odex, &o) != 0) return 0;
    off = rd32(o.map + 16);
    len = rd32(o.map + 20);
    if (fits(o.size, off, len, 1))
        for (i = 1; i + n + 5 <= len && !r; i++) {
            const unsigned char *d = o.map + off + i;
            r = (d[-1] == '/' || d[-1] == '@') && !memcmp(d, b, n) && (!memcmp(d + n, ".jar@", 5) || !memcmp(d + n, ".odex", 5));
        }
    odex_close(&o);
    return r;
}

/* Whether a binary AndroidManifest.xml holds the string s: its pool is UTF-16 or UTF-8, each string after its length. */
int manifest_has(const unsigned char *x, size_t len, const char *s) {
    size_t n = strlen(s), i, k;
    if (!n || n > 127) return 0;
    for (i = 0; i + n + 2 <= len; i++) {
        if (x[i] != n) continue;
        if (!memcmp(x + i + 1, s, n) && !x[i + 1 + n]) return 1;
        if (x[i + 1] || i + 2 * n + 4 > len) continue;
        for (k = 0; k < n && x[i + 2 + 2 * k] == (unsigned char)s[k] && !x[i + 3 + 2 * k]; k++) {}
        if (k == n && !x[i + 2 + 2 * n] && !x[i + 3 + 2 * n]) return 1;
    }
    return 0;
}
