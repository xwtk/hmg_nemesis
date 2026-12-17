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
static uint32_t rd16(const unsigned char *p) { return p[0] | p[1] << 8; }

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

/* The classes of odex the verifier turned down, one descriptor per line in *out, all of them (the caller frees it).
 * Returns how many, -1 when odex cannot be read. */
int verify_rejected(const char *odex, char **out) {
    odex_view o;
    uint32_t i;
    size_t l = 0, cap = 1;
    const char *name;
    int ok, n = 0;
    *out = NULL;
    if (odex_open(odex, &o) != 0) return -1;
    for (i = 0; i < o.classes && n >= 0; i++)
        if (!(name = odex_class(&o, i, &ok))) n = -1;
        else if (!ok) cap += strlen(name) + 1;
    if (n == 0 && !(*out = malloc(cap))) n = -1;
    for (i = 0; i < o.classes && n >= 0; i++)
        if ((name = odex_class(&o, i, &ok)) && !ok) {
            n++;
            l += snprintf(*out + l, cap - l, "%s\n", name);
        }
    if (*out) (*out)[l] = 0;
    odex_close(&o);
    if (n < 0) {
        free(*out);
        *out = NULL;
    }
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

/* The string pool of a binary XML, and its resource ids: an attribute's name may be known by its id alone. */
typedef struct {
    const unsigned char *x;
    size_t end, offs, strs, ids;
    uint32_t n, nids;
    int utf8;
} axml_pool;

/* Whether string i of the pool is s (ASCII). UTF-8 strings start with their UTF-16 then UTF-8 length, UTF-16 ones with
 * their length; a length takes two units when its top bit is set. */
static int pool_is(const axml_pool *p, uint32_t i, const char *s) {
    size_t o, l, k, n = strlen(s);
    uint32_t r;
    if (i >= p->n) return 0;
    r = rd32(p->x + p->offs + 4 * i);
    if (r > p->end - p->strs) return 0; /* compared, not added: size_t is 32-bit on the unit and the sum can wrap */
    o = p->strs + r;
    if (p->utf8) {
        for (k = 0; k < 2; k++) {
            if (p->end - o < 2) return 0;
            l = p->x[o] & 0x80 ? (size_t)(p->x[o] & 0x7f) << 8 | p->x[o + 1] : p->x[o];
            o += p->x[o] & 0x80 ? 2 : 1;
        }
        return l == n && n <= p->end - o && !memcmp(p->x + o, s, n);
    }
    if (p->end - o < 4) return 0;
    l = rd16(p->x + o);
    if (l & 0x8000) l = (l & 0x7fff) << 16 | rd16(p->x + (o += 2));
    o += 2;
    if (l != n || p->end - o < 2 * n) return 0;
    for (k = 0; k < n; k++)
        if (rd16(p->x + o + 2 * k) != (unsigned char)s[k]) return 0;
    return 1;
}

/* Whether a binary AndroidManifest.xml has <uses-library android:name="lib">: only then does Android give the app that
 * library. Its chunks: a string pool, resource ids, then one per element start and end. */
int manifest_uses(const unsigned char *x, size_t len, const char *lib) {
    axml_pool p;
    size_t c, a;
    uint32_t i, cnt, step, v, t, hs, sz;
    memset(&p, 0, sizeof(p));
    if (len < 8 || rd16(x) != 0x0003) return 0;
    for (c = rd16(x + 2); c + 8 <= len; c += sz) {
        t = rd16(x + c);
        hs = rd16(x + c + 2);
        sz = rd32(x + c + 4);
        if (sz < 8 || sz > len - c || hs < 8 || hs > sz) return 0;
        if (t == 0x0001 && !p.x && hs >= 28) { /* the string pool */
            p.x = x;
            p.end = c + sz;
            p.n = rd32(x + c + 8);
            p.utf8 = (rd32(x + c + 16) & 0x100) != 0;
            p.offs = c + hs;
            if (rd32(x + c + 20) > sz) return 0;
            p.strs = c + rd32(x + c + 20);
            if (!fits(p.end, p.offs, p.n, 4)) return 0;
        } else if (t == 0x0180) { /* resource ids of the first strings */
            p.ids = c + hs;
            p.nids = (sz - hs) / 4;
        } else if (t == 0x0102 && p.x && hs >= 16 && sz >= hs + 20) { /* an element starts */
            a = c + hs;
            if (!pool_is(&p, rd32(x + a + 4), "uses-library")) continue;
            step = rd16(x + a + 10);
            cnt = rd16(x + a + 12);
            a += rd16(x + a + 8);
            if (step < 20 || !fits(c + sz, a, cnt, step)) return 0;
            for (i = 0; i < cnt; i++, a += step) {
                v = rd32(x + a + 4);
                if (!pool_is(&p, v, "name") && !(v < p.nids && rd32(x + p.ids + 4 * v) == 0x01010003)) continue;
                v = rd32(x + a + 8); /* its raw string, or a string value */
                if (v == 0xffffffff && x[a + 15] == 0x03) v = rd32(x + a + 16);
                if (pool_is(&p, v, lib)) return 1;
            }
        }
    }
    return 0;
}
