/* native/zip.c on the host: package zips that unpack right, damaged ones that must be refused, and
 * readers of one file that unpack only that file.
 * Build and run: make test-zip (needs zlib's headers) */
#include "../native/nemesis.h"

#include <zlib.h>

#define T "out/zip-test"

int read_file(const char *path, char *buf, size_t cap) {
    FILE *f = fopen(path, "rb");
    size_t n;
    if (!f) return -1;
    n = fread(buf, 1, cap - 1, f);
    buf[n] = 0;
    fclose(f);
    return (int)n;
}

int mkdir_p(const char *path, mode_t mode) {
    char tmp[MAX_PATH], *p;
    snprintf(tmp, sizeof(tmp), "%s", path);
    for (p = tmp + 1; *p; p++) {
        if (*p != '/') continue;
        *p = 0;
        mkdir(tmp, mode);
        *p = '/';
    }
    mkdir(tmp, mode);
    return 0;
}

int path_exists(const char *path) {
    struct stat st;
    return stat(path, &st) == 0;
}

static int fails, checks;

#define CHECK(cond, ...)                                         \
    do {                                                         \
        checks++;                                                \
        if (!(cond)) {                                           \
            fails++;                                             \
            fprintf(stderr, "FAIL %s:%d: ", __FILE__, __LINE__); \
            fprintf(stderr, __VA_ARGS__);                        \
            fputc('\n', stderr);                                 \
        }                                                        \
    } while (0)

struct member {
    const char *name;
    const unsigned char *data;
    size_t len;
    int method;     /* 0 stored, 8 deflated */
    int descriptor; /* flag bit 3: sizes only in the central directory, as macOS zip writes them */
};

/* Where each member's data and central entry ended up, to damage them afterwards. */
static size_t data_at[8], csize_at[8], central_at[8], zip_len;
static unsigned char zipbuf[1 << 20];

static void put16(unsigned char *p, unsigned v) {
    p[0] = (unsigned char)v;
    p[1] = (unsigned char)(v >> 8);
}

static void put32(unsigned char *p, unsigned long v) {
    put16(p, (unsigned)(v & 0xffff));
    put16(p + 2, (unsigned)(v >> 16));
}

static size_t deflate_raw(const unsigned char *in, size_t n, unsigned char *out, size_t cap) {
    z_stream s;
    size_t len;
    memset(&s, 0, sizeof(s));
    deflateInit2(&s, 9, Z_DEFLATED, -MAX_WBITS, 8, Z_DEFAULT_STRATEGY);
    s.next_in = (Bytef *)in;
    s.avail_in = (uInt)n;
    s.next_out = out;
    s.avail_out = (uInt)cap;
    deflate(&s, Z_FINISH);
    len = s.total_out;
    deflateEnd(&s);
    return len;
}

static void make_zip(const char *path, const struct member *m, int n) {
    static unsigned char packed[1 << 18];
    unsigned char *z = zipbuf, *cd;
    unsigned long crc[8], csize[8], off[8];
    size_t at = 0, cd_at;
    int i;
    FILE *f;
    for (i = 0; i < n; i++) {
        size_t nl = strlen(m[i].name);
        const unsigned char *body = m[i].data;
        crc[i] = crc32(0, m[i].data, (uInt)m[i].len);
        csize[i] = m[i].len;
        if (m[i].method == 8) {
            csize[i] = deflate_raw(m[i].data, m[i].len, packed, sizeof(packed));
            body = packed;
        }
        off[i] = at;
        memset(z + at, 0, 30);
        put32(z + at, 0x04034b50);
        put16(z + at + 4, 20);
        put16(z + at + 6, m[i].descriptor ? 8 : 0);
        put16(z + at + 8, (unsigned)m[i].method);
        if (!m[i].descriptor) {
            put32(z + at + 14, crc[i]);
            put32(z + at + 18, csize[i]);
            put32(z + at + 22, m[i].len);
        }
        put16(z + at + 26, (unsigned)nl);
        memcpy(z + at + 30, m[i].name, nl);
        at += 30 + nl;
        data_at[i] = at;
        csize_at[i] = csize[i];
        memcpy(z + at, body, csize[i]);
        at += csize[i];
        if (m[i].descriptor) {
            put32(z + at, 0x08074b50);
            put32(z + at + 4, crc[i]);
            put32(z + at + 8, csize[i]);
            put32(z + at + 12, m[i].len);
            at += 16;
        }
    }
    cd_at = at;
    for (i = 0; i < n; i++) {
        size_t nl = strlen(m[i].name);
        cd = z + at;
        central_at[i] = at;
        memset(cd, 0, 46);
        put32(cd, 0x02014b50);
        put16(cd + 4, 20);
        put16(cd + 6, 20);
        put16(cd + 8, m[i].descriptor ? 8 : 0);
        put16(cd + 10, (unsigned)m[i].method);
        put32(cd + 16, crc[i]);
        put32(cd + 20, csize[i]);
        put32(cd + 24, m[i].len);
        put16(cd + 28, (unsigned)nl);
        put32(cd + 42, off[i]);
        memcpy(cd + 46, m[i].name, nl);
        at += 46 + nl;
    }
    memset(z + at, 0, 22);
    put32(z + at, 0x06054b50);
    put16(z + at + 8, (unsigned)n);
    put16(z + at + 10, (unsigned)n);
    put32(z + at + 12, at - cd_at);
    put32(z + at + 16, cd_at);
    at += 22;
    zip_len = at;
    f = fopen(path, "wb");
    fwrite(z, 1, at, f);
    fclose(f);
}

/* The zip as made last, with one byte changed. */
static void save_with(const char *path, size_t pos, unsigned char xor_with) {
    FILE *f = fopen(path, "wb");
    zipbuf[pos] ^= xor_with;
    fwrite(zipbuf, 1, zip_len, f);
    zipbuf[pos] ^= xor_with;
    fclose(f);
}

static int same_file(const char *path, const unsigned char *data, size_t len) {
    static char buf[1 << 18];
    FILE *f = fopen(path, "rb");
    size_t n;
    if (!f) return 0;
    n = fread(buf, 1, sizeof(buf), f);
    fclose(f);
    return n == len && !memcmp(buf, data, len);
}

static unsigned char text[] = "[nemesis]\nid=zip.test\nname=Zip Test\nversion=1.3\n";
static unsigned char blob[100000], script[3000];

static struct member members[] = {
    {"NEMESIS.data", text, sizeof(text) - 1, 8, 0},
    {"bin/blob", blob, sizeof(blob), 0, 0},
    {"bin/run.sh", script, sizeof(script), 8, 0},
    {"empty", (const unsigned char *)"", 0, 0, 0},
    {"bin/mac.sh", script, sizeof(script), 8, 1},
};
#define NM ((int)(sizeof(members) / sizeof(members[0])))

/* Every reader of the damaged member refuses the zip and names the member. */
static void refused(const char *label, const char *member) {
    static char out[4096], err[1024], path[MAX_PATH];
    static unsigned char bin[1 << 17];
    size_t len = 0;
    int fd, saved = dup(2), x, c, f, b, e;
    if (system("rm -rf " T "/x") != 0) return;
    fflush(stderr);
    fd = open(T "/err", O_WRONLY | O_CREAT | O_TRUNC, 0644);
    dup2(fd, 2);
    close(fd);
    x = zip_extract(T "/bad.zip", T "/x");
    c = zip_check(T "/bad.zip");
    f = zip_extract_file(T "/bad.zip", member, out, sizeof(out));
    errno = 0;
    b = zip_extract_bin(T "/bad.zip", member, bin, sizeof(bin), &len);
    e = errno;
    fflush(stderr);
    dup2(saved, 2);
    close(saved);
    read_file(T "/err", err, sizeof(err));
    snprintf(path, sizeof(path), T "/x/%s", member);
    CHECK(x == -2, "%s: zip_extract rc=%d", label, x);
    CHECK(!strncmp(err, "damaged package: ", 17) && strstr(err, member), "%s: message [%s]", label, err);
    CHECK(!path_exists(path), "%s: the damaged %s was written", label, member);
    CHECK(c == -2, "%s: zip_check rc=%d", label, c);
    CHECK(f == -2, "%s: zip_extract_file rc=%d", label, f);
    CHECK(b == -1 && e == EINVAL, "%s: zip_extract_bin rc=%d errno=%d", label, b, e);
}

/* A reader of another file does not unpack the damaged one: no message, and its file reads. */
static void not_read(const char *label) {
    static char out[4096], err[1024];
    static unsigned char bin[256];
    size_t len = 0;
    int fd, saved = dup(2), f, b;
    fflush(stderr);
    fd = open(T "/err", O_WRONLY | O_CREAT | O_TRUNC, 0644);
    dup2(fd, 2);
    close(fd);
    f = zip_extract_file(T "/bad.zip", "NEMESIS.data", out, sizeof(out));
    b = zip_extract_bin(T "/bad.zip", "NEMESIS.data", bin, sizeof(bin), &len);
    fflush(stderr);
    dup2(saved, 2);
    close(saved);
    read_file(T "/err", err, sizeof(err));
    CHECK(f == 0 && !strcmp(out, (char *)text), "%s: zip_extract_file of another file rc=%d", label, f);
    CHECK(b == 0 && len == sizeof(text) - 1 && !memcmp(bin, text, len), "%s: zip_extract_bin of another file rc=%d",
          label, b);
    CHECK(!err[0], "%s: [%s] reading another file", label, err);
}

static unsigned char elf[6000], late[6000], tail[6000];

/* zip_syswrite reads a binary file only as far as its first NUL, and every text file whole. */
static void syswrite(void) {
    static const char rw[] = "nemesis remount rw\n";
    size_t i;
    struct member m[] = {
        {"NEMESIS.data", (const unsigned char *)rw, sizeof(rw) - 1, 8, 0}, /* a document */
        {"bin/tool", elf, sizeof(elf), 8, 0},                              /* NUL in its first bytes */
        {"bin/late", late, sizeof(late), 0, 0},                            /* NUL only after 5000 bytes */
        {"bin/late.z", late, sizeof(late), 8, 0},
        {"bin/run.sh", tail, sizeof(tail), 8, 0}, /* text, the remount after 5000 bytes */
    };
    memcpy(elf, "\x7f" "ELF\1\1\1\0", 8);
    for (i = 8; i < sizeof(elf); i++) elf[i] = (unsigned char)(i % 251 + 1);
    memcpy(elf + 3000, rw, sizeof(rw) - 1);
    for (i = 0; i < sizeof(late); i++) late[i] = (unsigned char)"echo hi\n"[i % 8];
    late[5000] = 0;
    memcpy(late + 5001, rw, sizeof(rw) - 1);
    for (i = 0; i < sizeof(tail); i++) tail[i] = (unsigned char)"echo hi\n"[i % 8];
    memcpy(tail + 5000, rw, sizeof(rw) - 1);

    make_zip(T "/sys.zip", m, 4);
    CHECK(zip_syswrite(T "/sys.zip", "1.2") == 0, "syswrite: a document or a binary file counted");
    make_zip(T "/sys.zip", m, 5);
    CHECK(zip_syswrite(T "/sys.zip", "1.2") == 1, "syswrite: the script's remount after 5000 bytes not seen");
    CHECK(zip_syswrite(T "/sys.zip", "1.3") == 0, "syswrite: 1.3 plain rw counted");
    /* the binary file damaged past its first bytes: not unpacked, so the script after it is still read */
    save_with(T "/sys.zip", data_at[1] + csize_at[1] - 8, 0x10);
    {
        int saved = dup(2), fd = open("/dev/null", O_WRONLY), c;
        dup2(fd, 2);
        close(fd);
        c = zip_check(T "/sys.zip");
        dup2(saved, 2);
        close(saved);
        CHECK(c == -2, "syswrite: the binary file is not damaged");
    }
    CHECK(zip_syswrite(T "/sys.zip", "1.2") == 1, "syswrite: stopped at a binary file it need not unpack");
    /* a damaged script: the scan stops without a word, the install says it */
    make_zip(T "/sys.zip", m, 5);
    save_with(T "/sys.zip", data_at[4] + 10, 0x10);
    {
        static char err[1024];
        int saved = dup(2), fd = open(T "/err", O_WRONLY | O_CREAT | O_TRUNC, 0644), r;
        fflush(stderr);
        dup2(fd, 2);
        close(fd);
        r = zip_syswrite(T "/sys.zip", "1.2");
        fflush(stderr);
        dup2(saved, 2);
        close(saved);
        read_file(T "/err", err, sizeof(err));
        CHECK(r == 0 && !err[0], "syswrite: damaged script rc=%d [%s]", r, err);
    }
}

int main(void) {
    static char out[4096];
    static unsigned char bin[1 << 17];
    char path[MAX_PATH];
    size_t len = 0, i;
    int k;
    for (i = 0; i < sizeof(blob); i++) blob[i] = (unsigned char)(i * 7 + i / 251);
    for (i = 0; i < sizeof(script); i++) script[i] = (unsigned char)"echo hello\n"[i % 11];
    if (system("rm -rf " T " && mkdir -p " T) != 0) return 1;

    make_zip(T "/good.zip", members, NM);
    CHECK(zip_check(T "/good.zip") == 0, "good: zip_check");
    CHECK(zip_extract(T "/good.zip", T "/good") == 0, "good: zip_extract");
    for (k = 0; k < NM; k++) {
        snprintf(path, sizeof(path), T "/good/%s", members[k].name);
        CHECK(same_file(path, members[k].data, members[k].len), "good: %s unpacked wrong", members[k].name);
    }
    CHECK(zip_extract_file(T "/good.zip", "NEMESIS.data", out, sizeof(out)) == 0 && !strcmp(out, (char *)text),
          "good: NEMESIS.data [%s]", out);
    CHECK(zip_extract_bin(T "/good.zip", "bin/blob", bin, sizeof(bin), &len) == 0 && len == sizeof(blob) &&
              !memcmp(bin, blob, len), "good: zip_extract_bin");

    save_with(T "/bad.zip", data_at[1] + 5000, 0x01); /* a byte of a stored member */
    refused("stored byte", "bin/blob");
    not_read("stored byte");
    save_with(T "/bad.zip", data_at[2] + 10, 0x10); /* a bit inside deflated data */
    refused("deflated bit", "bin/run.sh");
    not_read("deflated bit");
    save_with(T "/bad.zip", data_at[4] + 10, 0x10); /* the same in a member with a data descriptor */
    refused("descriptor", "bin/mac.sh");
    not_read("descriptor");
    save_with(T "/bad.zip", central_at[2] + 24, 100); /* says 100 bytes more than it unpacks to */
    refused("size", "bin/run.sh");
    not_read("size");
    save_with(T "/bad.zip", central_at[2] + 16, 0x01); /* checksum */
    refused("checksum", "bin/run.sh");
    not_read("checksum");
    save_with(T "/bad.zip", central_at[1] + 20, 0x40); /* stored, its packed size changed */
    refused("stored size", "bin/blob");
    not_read("stored size");
    {
        /* stored and both sizes 64 bytes larger: the next member's header would be read as data */
        unsigned char *cd = zipbuf + central_at[1];
        put32(cd + 20, sizeof(blob) + 64);
        put32(cd + 24, sizeof(blob) + 64);
        save_with(T "/bad.zip", 0, 0);
        put32(cd + 20, sizeof(blob));
        put32(cd + 24, sizeof(blob));
    }
    refused("both sizes", "bin/blob");
    not_read("both sizes");

    save_with(T "/bad.zip", zip_len - 22, 0xff); /* no end record: not a zip */
    CHECK(zip_extract(T "/bad.zip", T "/y") == -1, "not a zip: zip_extract");
    CHECK(zip_check(T "/bad.zip") == -1, "not a zip: zip_check");
    CHECK(zip_extract_file(T "/bad.zip", "NEMESIS.data", out, sizeof(out)) == -1, "not a zip: zip_extract_file");
    CHECK(zip_extract_file(T "/good.zip", "missing", out, sizeof(out)) == -1, "missing member");

    syswrite();

    printf("%d/%d zip host checks passed\n", checks - fails, checks);
    return fails ? 1 : 0;
}
