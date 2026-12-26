#include "nemesis.h"

#include <strings.h>
#include <zlib.h>

static uint16_t u16(const unsigned char *p) {
    return (uint16_t)(p[0] | (p[1] << 8));
}
static uint32_t u32(const unsigned char *p) {
    return (uint32_t)p[0] | ((uint32_t)p[1] << 8) | ((uint32_t)p[2] << 16) | ((uint32_t)p[3] << 24);
}

static int zip_safe_name(const char *name) {
    if (!name || !*name) return 0;
    if (name[0] == '/' || name[0] == '\\') return 0;
    if (strstr(name, "..")) return 0;
    return 1;
}

/* 0 only when it unpacks to exactly outlen bytes, -1 when it does not, -2 when zlib had no memory
 * (errno ENOMEM), which says nothing about the data. */
static int inflate_buf(const unsigned char *in, size_t inlen, unsigned char *out, size_t outlen) {
    z_stream s;
    int rc;
    uLong n;
    memset(&s, 0, sizeof(s));
    rc = inflateInit2(&s, -MAX_WBITS);
    if (rc == Z_OK) {
        s.next_in = (Bytef *)in;
        s.avail_in = (uInt)inlen;
        s.next_out = out;
        s.avail_out = (uInt)outlen;
        rc = inflate(&s, Z_FINISH);
        n = s.total_out;
        inflateEnd(&s);
        if (rc != Z_MEM_ERROR) return rc == Z_STREAM_END && n == outlen ? 0 : -1;
    }
    errno = ENOMEM; /* with these arguments inflateInit2 fails only for memory */
    return -2;
}

/* A member that does not unpack to the size and checksum the zip gives: the file was cut short or
 * damaged on its way (download, stick, copy). */
static int zip_damaged(const char *name) {
    fprintf(stderr, "damaged package: %s does not match its checksum; download or copy it again\n", name);
    errno = EINVAL;
    return -2;
}

static int write_all(const char *path, const void *data, size_t n, mode_t mode) {
    int fd;
    char dir[MAX_PATH];
    char *slash;
    snprintf(dir, sizeof(dir), "%s", path);
    slash = strrchr(dir, '/');
    if (slash) {
        *slash = 0;
        mkdir_p(dir, 0755);
    }
    fd = open(path, O_WRONLY | O_CREAT | O_TRUNC, mode);
    if (fd < 0) return -1;
    if (n && write(fd, data, n) != (ssize_t)n) {
        close(fd);
        return -1;
    }
    close(fd);
    chmod(path, mode); /* umask would otherwise strip bits */
    return 0;
}

/* Sizes live in the central directory. Bit 3 (data descriptor) leaves the
 * local header sizes at zero; macOS zip sets that bit. */
static int zip_find_eocd(FILE *f, uint32_t *cd_off, uint16_t *nument) {
    unsigned char win[65557];
    long sz, start, i;
    size_t n;
    if (fseek(f, 0, SEEK_END) != 0) return -1;
    sz = ftell(f);
    if (sz < 22) return -1;
    start = sz > (long)sizeof(win) ? sz - (long)sizeof(win) : 0;
    if (fseek(f, start, SEEK_SET) != 0) return -1;
    n = fread(win, 1, sizeof(win), f);
    if (n < 22) return -1;
    for (i = (long)n - 22; i >= 0; i--) {
        if (u32(win + i) != 0x06054b50) continue;
        *nument = u16(win + i + 10);
        *cd_off = u32(win + i + 16);
        if (*cd_off == 0xffffffff) return -1;
        return 0;
    }
    return -1;
}

static int zip_member_skip(const char *name) {
    if (!strncmp(name, "__MACOSX/", 9) || strstr(name, "/__MACOSX/")) return 1;
    if (!strcmp(name, ".DS_Store") || strstr(name, "/.DS_Store")) return 1;
    return 0;
}

struct zip_entry {
    char name[MAX_PATH];
    uint16_t method;
    uint32_t crc, csize, usize, local_off;
};

/* Walks the central directory: cb sees each file (folders, __MACOSX and .DS_Store left out) and reads
 * what it needs with zip_read or zip_peek. -1 when it cannot be read as a zip, else the first non-zero
 * result of cb; -2 from cb is that file being damaged, and is reported here. */
static int zip_walk(const char *zip, int (*cb)(FILE *f, const struct zip_entry *e, void *ctx), void *ctx) {
    FILE *f;
    unsigned char hdr[46];
    uint32_t cd_off;
    uint16_t nument, i;
    char bad[MAX_PATH] = "";
    int rc = 0;
    f = fopen(zip, "rb");
    if (!f) return -1;
    if (zip_find_eocd(f, &cd_off, &nument) != 0 || fseek(f, (long)cd_off, SEEK_SET) != 0) {
        fclose(f);
        return -1;
    }
    for (i = 0; i < nument && !rc; i++) {
        struct zip_entry e;
        uint16_t namelen, extralen, commentlen, flags;
        if (fread(hdr, 1, 46, f) != 46 || u32(hdr) != 0x02014b50) {
            rc = -1;
            break;
        }
        flags = u16(hdr + 8);
        e.method = u16(hdr + 10);
        e.crc = u32(hdr + 16);
        e.csize = u32(hdr + 20);
        e.usize = u32(hdr + 24);
        namelen = u16(hdr + 28);
        extralen = u16(hdr + 30);
        commentlen = u16(hdr + 32);
        e.local_off = u32(hdr + 42);
        if (namelen >= sizeof(e.name) || e.csize == 0xffffffff || e.usize == 0xffffffff ||
            e.local_off == 0xffffffff || (flags & 0x1) || fread(e.name, 1, namelen, f) != namelen) {
            rc = -1;
            break;
        }
        e.name[namelen] = 0;
        if ((extralen && fseek(f, extralen, SEEK_CUR) != 0) || (commentlen && fseek(f, commentlen, SEEK_CUR) != 0)) {
            rc = -1;
            break;
        }
        if (e.name[0] && e.name[strlen(e.name) - 1] == '/') continue;
        if (zip_member_skip(e.name)) continue;
        /* For every file, read or not, so a reader of one file refuses the zips a full pass does. */
        if (!zip_safe_name(e.name) || (e.method != 0 && e.method != 8)) {
            rc = -1;
            break;
        }
        rc = cb(f, &e, ctx);
        if (rc == -2) snprintf(bad, sizeof(bad), "%s", e.name);
    }
    fclose(f);
    return bad[0] ? zip_damaged(bad) : rc;
}

/* Moves f to the start of e's data. */
static int zip_seek_data(FILE *f, const struct zip_entry *e) {
    unsigned char local[30];
    if (fseek(f, (long)e->local_off, SEEK_SET) != 0 || fread(local, 1, 30, f) != 30 || u32(local) != 0x04034b50)
        return -1;
    return fseek(f, (long)u16(local + 26) + (long)u16(local + 28), SEEK_CUR) != 0 ? -1 : 0;
}

/* e unpacked and checked: 0 with *out (e->usize bytes, to free), -1 unreadable, -2 damaged (not
 * reported). f is back where it was. */
static int zip_read(FILE *f, const struct zip_entry *e, unsigned char **out) {
    long pos = ftell(f);
    unsigned char *cdata, *udata = NULL;
    int rc = -1;
    *out = NULL;
    if (pos < 0 || zip_seek_data(f, e) != 0) return -1;
    cdata = malloc(e->csize ? e->csize : 1);
    if (cdata && (!e->csize || fread(cdata, 1, e->csize, f) == e->csize)) {
        if (e->method == 0) {
            if (e->csize != e->usize || crc32(0, cdata, e->csize) != e->crc) {
                rc = -2;
            } else {
                udata = cdata;
                cdata = NULL;
                rc = 0;
            }
        } else if ((udata = malloc(e->usize ? e->usize : 1)) != NULL) {
            int z = inflate_buf(cdata, e->csize, udata, e->usize);
            rc = z == -2 ? -1 : z != 0 || crc32(0, udata, e->usize) != e->crc ? -2 : 0;
        }
    }
    free(cdata);
    if (fseek(f, pos, SEEK_SET) != 0 && rc == 0) rc = -1;
    if (rc != 0) {
        free(udata);
        return rc;
    }
    *out = udata;
    return 0;
}

#define ZIP_PEEK 4096

/* Up to ZIP_PEEK bytes from the start of e unpacked, unchecked, in out; *n how many. f is back where
 * it was. */
static int zip_peek(FILE *f, const struct zip_entry *e, unsigned char *out, size_t *n) {
    unsigned char in[2 * ZIP_PEEK]; /* plenty of deflated input for ZIP_PEEK bytes out */
    long pos = ftell(f);
    *n = 0;
    if (pos < 0 || zip_seek_data(f, e) != 0) return -1;
    if (e->method == 0) {
        *n = fread(out, 1, e->csize < ZIP_PEEK ? e->csize : ZIP_PEEK, f);
    } else {
        z_stream s;
        memset(&s, 0, sizeof(s));
        s.next_in = in;
        s.avail_in = (uInt)fread(in, 1, e->csize < sizeof(in) ? e->csize : sizeof(in), f);
        if (inflateInit2(&s, -MAX_WBITS) == Z_OK) {
            s.next_out = out;
            s.avail_out = ZIP_PEEK;
            inflate(&s, Z_SYNC_FLUSH);
            *n = s.total_out;
            inflateEnd(&s);
        }
    }
    return fseek(f, pos, SEEK_SET) != 0 ? -1 : 0;
}

struct iter_ctx {
    int (*cb)(const char *name, const unsigned char *data, size_t n, void *ctx);
    void *ctx;
};

static int iter_cb(FILE *f, const struct zip_entry *e, void *v) {
    struct iter_ctx *c = v;
    unsigned char *data;
    int rc = zip_read(f, e, &data);
    if (rc == 0 && c->cb(e->name, data, e->usize, c->ctx) != 0) rc = -1;
    free(data);
    return rc;
}

/* Every file unpacked and checked, in order. -1 when it cannot be read as a zip, -2 when a file is
 * damaged (zip_damaged). */
static int zip_iter(const char *zip,
                    int (*cb)(const char *name, const unsigned char *data, size_t n, void *ctx),
                    void *ctx) {
    struct iter_ctx c;
    c.cb = cb;
    c.ctx = ctx;
    return zip_walk(zip, iter_cb, &c);
}

struct extract_ctx {
    const char *dest;
};

static int extract_cb(const char *name, const unsigned char *data, size_t n, void *v) {
    struct extract_ctx *c = v;
    char path[MAX_PATH];
    snprintf(path, sizeof(path), "%s/%s", c->dest, name);
    /* Zips from Windows or macOS carry no exec bit; scripts must run, so everything is 0755. */
    return write_all(path, data, n, 0755);
}

int zip_extract(const char *zip, const char *dest) {
    struct extract_ctx c;
    mkdir_p(dest, 0755);
    c.dest = dest;
    return zip_iter(zip, extract_cb, &c);
}

static int check_cb(const char *name, const unsigned char *data, size_t n, void *v) {
    (void)name;
    (void)data;
    (void)n;
    (void)v;
    return 0;
}

/* 0 when every member unpacks to its size and checksum, -1 not a zip, -2 damaged. */
int zip_check(const char *zip) {
    return zip_iter(zip, check_cb, NULL);
}

/* How deep name sits: its number of slashes. */
static int zip_depth(const char *name) {
    int depth = 0;
    for (; *name; name++)
        if (*name == '/') depth++;
    return depth;
}

struct file_ctx {
    const char *member;
    char *out;
    size_t cap;
    int found;
    int depth;
};

/* Only a file that would win is unpacked. */
static int file_cb(FILE *f, const struct zip_entry *e, void *v) {
    struct file_ctx *c = v;
    const char *base = strrchr(e->name, '/');
    unsigned char *data;
    size_t n;
    int depth = zip_depth(e->name), rc;
    base = base ? base + 1 : e->name;
    if (strcasecmp(e->name, c->member) && strcasecmp(base, c->member)) return 0;
    /* The shallowest match wins, so a nested copy cannot shadow the root one. */
    if (c->found && depth >= c->depth) return 0;
    if ((rc = zip_read(f, e, &data)) != 0) return rc;
    c->depth = depth;
    n = e->usize < c->cap ? e->usize : c->cap - 1;
    memcpy(c->out, data, n);
    c->out[n] = 0;
    c->found = 1;
    free(data);
    return 0;
}

/* 0, -1 missing or not a zip, -2 damaged. */
int zip_extract_file(const char *zip, const char *member, char *out, size_t cap) {
    struct file_ctx c;
    int rc;
    c.member = member;
    c.out = out;
    c.cap = cap;
    c.found = 0;
    out[0] = 0;
    rc = zip_walk(zip, file_cb, &c);
    if (rc != 0) return rc;
    return c.found ? 0 : -1;
}

struct syswrite_ctx {
    const char *version;
    int found;
};

/* Any text member can be a script a hook runs; documents only talk about commands. A binary file
 * shows a NUL in its first bytes, so only text is unpacked whole. Stops at the first one found, and
 * quietly at a damaged one, which the install refuses. */
static int syswrite_cb(FILE *f, const struct zip_entry *e, void *v) {
    static const char *const docs[] = {".md", ".txt", ".html", ".data"};
    struct syswrite_ctx *c = v;
    const char *dot = strrchr(e->name, '.');
    unsigned char head[ZIP_PEEK], *data;
    size_t i, n;
    for (i = 0; dot && i < sizeof(docs) / sizeof(docs[0]); i++)
        if (!strcasecmp(dot, docs[i])) return 0;
    if (zip_peek(f, e, head, &n) != 0) return -1;
    if (memchr(head, 0, n)) return 0;
    if (zip_read(f, e, &data) != 0) return -1;
    if (!memchr(data, 0, e->usize) && meta_syswrite((const char *)data, e->usize, c->version)) c->found = 1;
    free(data);
    return c->found;
}

/* 1 when a script in the package needs the user's yes first (meta_syswrite). */
int zip_syswrite(const char *zip, const char *version) {
    struct syswrite_ctx c = {version, 0};
    zip_walk(zip, syswrite_cb, &c);
    return c.found;
}

struct bin_ctx {
    const char *member;
    size_t mlen;
    unsigned char *out;
    size_t cap, len;
    int found, depth, big;
};

/* member is a path under the package root, which may sit inside one wrapper folder. Only a file that
 * would win and fits is unpacked. */
static int bin_cb(FILE *f, const struct zip_entry *e, void *v) {
    struct bin_ctx *c = v;
    size_t len = strlen(e->name);
    unsigned char *data;
    int depth, rc;
    if (len < c->mlen || strcasecmp(e->name + len - c->mlen, c->member)) return 0;
    if (len > c->mlen && e->name[len - c->mlen - 1] != '/') return 0;
    depth = zip_depth(e->name);
    if (c->found && depth >= c->depth) return 0;
    c->big = e->usize > c->cap;
    if (!c->big) {
        if ((rc = zip_read(f, e, &data)) != 0) return rc;
        memcpy(c->out, data, e->usize);
        free(data);
    }
    c->found = 1;
    c->depth = depth;
    c->len = c->big ? 0 : e->usize;
    return 0;
}

/* 0 and *len on success, -1 missing or damaged (errno EINVAL), -2 larger than cap. */
int zip_extract_bin(const char *zip, const char *member, unsigned char *out, size_t cap, size_t *len) {
    struct bin_ctx c;
    memset(&c, 0, sizeof(c));
    c.member = member;
    c.mlen = strlen(member);
    c.out = out;
    c.cap = cap;
    if (zip_walk(zip, bin_cb, &c) != 0 || !c.found) return -1; /* a damaged one included */
    if (c.big) return -2;
    *len = c.len;
    return 0;
}
