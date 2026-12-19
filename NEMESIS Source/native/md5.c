#include "nemesis.h"

/* ---- MD5 (RFC 1321) ---- */

typedef struct {
    uint32_t a, b, c, d;
    uint64_t len;
    unsigned char buf[64];
    size_t used;
} md5_ctx;

static const uint32_t MD5_K[64] = {
    0xd76aa478, 0xe8c7b756, 0x242070db, 0xc1bdceee, 0xf57c0faf, 0x4787c62a, 0xa8304613, 0xfd469501,
    0x698098d8, 0x8b44f7af, 0xffff5bb1, 0x895cd7be, 0x6b901122, 0xfd987193, 0xa679438e, 0x49b40821,
    0xf61e2562, 0xc040b340, 0x265e5a51, 0xe9b6c7aa, 0xd62f105d, 0x02441453, 0xd8a1e681, 0xe7d3fbc8,
    0x21e1cde6, 0xc33707d6, 0xf4d50d87, 0x455a14ed, 0xa9e3e905, 0xfcefa3f8, 0x676f02d9, 0x8d2a4c8a,
    0xfffa3942, 0x8771f681, 0x6d9d6122, 0xfde5380c, 0xa4beea44, 0x4bdecfa9, 0xf6bb4b60, 0xbebfbc70,
    0x289b7ec6, 0xeaa127fa, 0xd4ef3085, 0x04881d05, 0xd9d4d039, 0xe6db99e5, 0x1fa27cf8, 0xc4ac5665,
    0xf4292244, 0x432aff97, 0xab9423a7, 0xfc93a039, 0x655b59c3, 0x8f0ccc92, 0xffeff47d, 0x85845dd1,
    0x6fa87e4f, 0xfe2ce6e0, 0xa3014314, 0x4e0811a1, 0xf7537e82, 0xbd3af235, 0x2ad7d2bb, 0xeb86d391};

/* Written out step by step, about twice as fast as a loop: every start checks each LivePatch file with it
 * while the zygote waits. */
#define MD5_F(x, y, z) ((z) ^ ((x) & ((y) ^ (z))))
#define MD5_G(x, y, z) ((y) ^ ((z) & ((x) ^ (y))))
#define MD5_H(x, y, z) ((x) ^ (y) ^ (z))
#define MD5_I(x, y, z) ((y) ^ ((x) | ~(z)))
#define MD5_STEP(f, a, b, c, d, x, i, s)                                    \
    do {                                                                    \
        (a) += MD5_##f((b), (c), (d)) + (x) + MD5_K[i];                     \
        (a) = ((a) << (s) | (a) >> (32 - (s))) + (b);                       \
    } while (0)

static void md5_block(md5_ctx *ctx, const unsigned char *p) {
    uint32_t m[16], a = ctx->a, b = ctx->b, c = ctx->c, d = ctx->d;
    int i;
    for (i = 0; i < 16; i++)
        m[i] = (uint32_t)p[i * 4] | (uint32_t)p[i * 4 + 1] << 8 | (uint32_t)p[i * 4 + 2] << 16 |
               (uint32_t)p[i * 4 + 3] << 24;
    MD5_STEP(F, a, b, c, d, m[0], 0, 7);   MD5_STEP(F, d, a, b, c, m[1], 1, 12);
    MD5_STEP(F, c, d, a, b, m[2], 2, 17);  MD5_STEP(F, b, c, d, a, m[3], 3, 22);
    MD5_STEP(F, a, b, c, d, m[4], 4, 7);   MD5_STEP(F, d, a, b, c, m[5], 5, 12);
    MD5_STEP(F, c, d, a, b, m[6], 6, 17);  MD5_STEP(F, b, c, d, a, m[7], 7, 22);
    MD5_STEP(F, a, b, c, d, m[8], 8, 7);   MD5_STEP(F, d, a, b, c, m[9], 9, 12);
    MD5_STEP(F, c, d, a, b, m[10], 10, 17); MD5_STEP(F, b, c, d, a, m[11], 11, 22);
    MD5_STEP(F, a, b, c, d, m[12], 12, 7); MD5_STEP(F, d, a, b, c, m[13], 13, 12);
    MD5_STEP(F, c, d, a, b, m[14], 14, 17); MD5_STEP(F, b, c, d, a, m[15], 15, 22);
    MD5_STEP(G, a, b, c, d, m[1], 16, 5);  MD5_STEP(G, d, a, b, c, m[6], 17, 9);
    MD5_STEP(G, c, d, a, b, m[11], 18, 14); MD5_STEP(G, b, c, d, a, m[0], 19, 20);
    MD5_STEP(G, a, b, c, d, m[5], 20, 5);  MD5_STEP(G, d, a, b, c, m[10], 21, 9);
    MD5_STEP(G, c, d, a, b, m[15], 22, 14); MD5_STEP(G, b, c, d, a, m[4], 23, 20);
    MD5_STEP(G, a, b, c, d, m[9], 24, 5);  MD5_STEP(G, d, a, b, c, m[14], 25, 9);
    MD5_STEP(G, c, d, a, b, m[3], 26, 14); MD5_STEP(G, b, c, d, a, m[8], 27, 20);
    MD5_STEP(G, a, b, c, d, m[13], 28, 5); MD5_STEP(G, d, a, b, c, m[2], 29, 9);
    MD5_STEP(G, c, d, a, b, m[7], 30, 14); MD5_STEP(G, b, c, d, a, m[12], 31, 20);
    MD5_STEP(H, a, b, c, d, m[5], 32, 4);  MD5_STEP(H, d, a, b, c, m[8], 33, 11);
    MD5_STEP(H, c, d, a, b, m[11], 34, 16); MD5_STEP(H, b, c, d, a, m[14], 35, 23);
    MD5_STEP(H, a, b, c, d, m[1], 36, 4);  MD5_STEP(H, d, a, b, c, m[4], 37, 11);
    MD5_STEP(H, c, d, a, b, m[7], 38, 16); MD5_STEP(H, b, c, d, a, m[10], 39, 23);
    MD5_STEP(H, a, b, c, d, m[13], 40, 4); MD5_STEP(H, d, a, b, c, m[0], 41, 11);
    MD5_STEP(H, c, d, a, b, m[3], 42, 16); MD5_STEP(H, b, c, d, a, m[6], 43, 23);
    MD5_STEP(H, a, b, c, d, m[9], 44, 4);  MD5_STEP(H, d, a, b, c, m[12], 45, 11);
    MD5_STEP(H, c, d, a, b, m[15], 46, 16); MD5_STEP(H, b, c, d, a, m[2], 47, 23);
    MD5_STEP(I, a, b, c, d, m[0], 48, 6);  MD5_STEP(I, d, a, b, c, m[7], 49, 10);
    MD5_STEP(I, c, d, a, b, m[14], 50, 15); MD5_STEP(I, b, c, d, a, m[5], 51, 21);
    MD5_STEP(I, a, b, c, d, m[12], 52, 6); MD5_STEP(I, d, a, b, c, m[3], 53, 10);
    MD5_STEP(I, c, d, a, b, m[10], 54, 15); MD5_STEP(I, b, c, d, a, m[1], 55, 21);
    MD5_STEP(I, a, b, c, d, m[8], 56, 6);  MD5_STEP(I, d, a, b, c, m[15], 57, 10);
    MD5_STEP(I, c, d, a, b, m[6], 58, 15); MD5_STEP(I, b, c, d, a, m[13], 59, 21);
    MD5_STEP(I, a, b, c, d, m[4], 60, 6);  MD5_STEP(I, d, a, b, c, m[11], 61, 10);
    MD5_STEP(I, c, d, a, b, m[2], 62, 15); MD5_STEP(I, b, c, d, a, m[9], 63, 21);
    ctx->a += a;
    ctx->b += b;
    ctx->c += c;
    ctx->d += d;
}

static void md5_init(md5_ctx *c) {
    c->a = 0x67452301;
    c->b = 0xefcdab89;
    c->c = 0x98badcfe;
    c->d = 0x10325476;
    c->len = 0;
    c->used = 0;
}

/* Whole blocks are hashed where they lie; only a part block is copied. */
static void md5_update(md5_ctx *c, const unsigned char *p, size_t n) {
    c->len += n;
    if (c->used) {
        size_t k = 64 - c->used;
        if (k > n) k = n;
        memcpy(c->buf + c->used, p, k);
        c->used += k;
        p += k;
        n -= k;
        if (c->used < 64) return;
        md5_block(c, c->buf);
        c->used = 0;
    }
    for (; n >= 64; p += 64, n -= 64) md5_block(c, p);
    memcpy(c->buf, p, n);
    c->used = n;
}

static void md5_final(md5_ctx *c, unsigned char out[16]) {
    uint64_t bits = c->len * 8;
    unsigned char pad = 0x80, zero = 0, lb[8];
    int i;
    md5_update(c, &pad, 1);
    while (c->used != 56) md5_update(c, &zero, 1);
    for (i = 0; i < 8; i++) lb[i] = (unsigned char)(bits >> (8 * i));
    md5_update(c, lb, 8);
    for (i = 0; i < 4; i++) {
        out[i] = (unsigned char)(c->a >> (8 * i));
        out[4 + i] = (unsigned char)(c->b >> (8 * i));
        out[8 + i] = (unsigned char)(c->c >> (8 * i));
        out[12 + i] = (unsigned char)(c->d >> (8 * i));
    }
}

/* Empty string when the file cannot be read. */
void md5_file_hex(const char *path, char out[33]) {
    unsigned char buf[64 << 10], dig[16];
    md5_ctx c;
    ssize_t n;
    int fd = open(path, O_RDONLY), i;
    out[0] = 0;
    if (fd < 0) return;
    md5_init(&c);
    while ((n = read(fd, buf, sizeof(buf))) > 0) md5_update(&c, buf, (size_t)n);
    close(fd);
    if (n < 0) return;
    md5_final(&c, dig);
    for (i = 0; i < 16; i++) snprintf(out + i * 2, 3, "%02x", dig[i]);
}

void md5_str_hex(const char *s, char out[33]) {
    unsigned char dig[16];
    md5_ctx c;
    int i;
    md5_init(&c);
    md5_update(&c, (const unsigned char *)s, strlen(s));
    md5_final(&c, dig);
    for (i = 0; i < 16; i++) snprintf(out + i * 2, 3, "%02x", dig[i]);
}
