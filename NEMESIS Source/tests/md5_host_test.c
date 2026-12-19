/* md5.c on the host: RFC 1321's own examples, and files of many lengths against a plain reference loop
 * (the code md5.c replaced). Build: make test-md5 */
#include "../native/nemesis.h"

static int failed, passed;

static void check(int ok, const char *what) {
    if (ok) {
        passed++;
        return;
    }
    failed++;
    fprintf(stderr, "FAIL: %s\n", what);
}

static void ref_md5(const unsigned char *p, size_t n, char out[33]) {
    static const uint32_t K[64] = {
        0xd76aa478, 0xe8c7b756, 0x242070db, 0xc1bdceee, 0xf57c0faf, 0x4787c62a, 0xa8304613, 0xfd469501,
        0x698098d8, 0x8b44f7af, 0xffff5bb1, 0x895cd7be, 0x6b901122, 0xfd987193, 0xa679438e, 0x49b40821,
        0xf61e2562, 0xc040b340, 0x265e5a51, 0xe9b6c7aa, 0xd62f105d, 0x02441453, 0xd8a1e681, 0xe7d3fbc8,
        0x21e1cde6, 0xc33707d6, 0xf4d50d87, 0x455a14ed, 0xa9e3e905, 0xfcefa3f8, 0x676f02d9, 0x8d2a4c8a,
        0xfffa3942, 0x8771f681, 0x6d9d6122, 0xfde5380c, 0xa4beea44, 0x4bdecfa9, 0xf6bb4b60, 0xbebfbc70,
        0x289b7ec6, 0xeaa127fa, 0xd4ef3085, 0x04881d05, 0xd9d4d039, 0xe6db99e5, 0x1fa27cf8, 0xc4ac5665,
        0xf4292244, 0x432aff97, 0xab9423a7, 0xfc93a039, 0x655b59c3, 0x8f0ccc92, 0xffeff47d, 0x85845dd1,
        0x6fa87e4f, 0xfe2ce6e0, 0xa3014314, 0x4e0811a1, 0xf7537e82, 0xbd3af235, 0x2ad7d2bb, 0xeb86d391};
    static const unsigned char S[16] = {7, 12, 17, 22, 5, 9, 14, 20, 4, 11, 16, 23, 6, 10, 15, 21};
    uint32_t h[4] = {0x67452301, 0xefcdab89, 0x98badcfe, 0x10325476};
    size_t total = ((n + 8) / 64 + 1) * 64, off, j;
    unsigned char *msg = calloc(total, 1);
    uint64_t bits = (uint64_t)n * 8;
    int i;
    memcpy(msg, p, n);
    msg[n] = 0x80;
    for (i = 0; i < 8; i++) msg[total - 8 + i] = (unsigned char)(bits >> (8 * i));
    for (off = 0; off < total; off += 64) {
        uint32_t m[16], a = h[0], b = h[1], c = h[2], d = h[3], f, t;
        int g;
        for (j = 0; j < 16; j++)
            m[j] = (uint32_t)msg[off + j * 4] | (uint32_t)msg[off + j * 4 + 1] << 8 |
                   (uint32_t)msg[off + j * 4 + 2] << 16 | (uint32_t)msg[off + j * 4 + 3] << 24;
        for (i = 0; i < 64; i++) {
            if (i < 16) f = (b & c) | (~b & d), g = i;
            else if (i < 32) f = (d & b) | (~d & c), g = (5 * i + 1) & 15;
            else if (i < 48) f = b ^ c ^ d, g = (3 * i + 5) & 15;
            else f = c ^ (b | ~d), g = (7 * i) & 15;
            t = d;
            d = c;
            c = b;
            f += a + K[i] + m[g];
            b += (f << S[(i / 16) * 4 + i % 4]) | (f >> (32 - S[(i / 16) * 4 + i % 4]));
            a = t;
        }
        h[0] += a;
        h[1] += b;
        h[2] += c;
        h[3] += d;
    }
    free(msg);
    for (i = 0; i < 16; i++) snprintf(out + i * 2, 3, "%02x", (unsigned)(h[i / 4] >> (8 * (i % 4))) & 0xff);
}

int main(void) {
    static const char *rfc[][2] = {
        {"", "d41d8cd98f00b204e9800998ecf8427e"},
        {"a", "0cc175b9c0f1b6a831c399e269772661"},
        {"abc", "900150983cd24fb0d6963f7d28e17f72"},
        {"message digest", "f96b697d7cb7938d525a2f31aaf161d0"},
        {"abcdefghijklmnopqrstuvwxyz", "c3fcd3d76192e4007dfb496cca67e13b"},
        {"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789", "d174ab98d277d9f5a5611c2c9f419d9f"},
        {"12345678901234567890123456789012345678901234567890123456789012345678901234567890",
         "57edf4a22be3c955ac49da2e2107b67a"},
    };
    static const size_t big[] = {65535, 65536, 65537, 131085, 1048583};
    static unsigned char data[1 << 21];
    char path[] = "/tmp/md5_host_test.XXXXXX", got[33], want[33], what[160];
    size_t i, n;
    uint32_t x = 2463534242u;
    int fd = mkstemp(path);
    for (i = 0; i < sizeof(rfc) / sizeof(rfc[0]); i++) {
        md5_str_hex(rfc[i][0], got);
        snprintf(what, sizeof(what), "RFC 1321 \"%s\"", rfc[i][0]);
        check(!strcmp(got, rfc[i][1]), what);
    }
    for (i = 0; i < sizeof(data); i++) {
        x ^= x << 13, x ^= x >> 17, x ^= x << 5;
        data[i] = (unsigned char)x;
    }
    check(fd >= 0, "temp file");
    for (n = 0; n <= 300 + sizeof(big) / sizeof(big[0]); n++) {
        size_t len = n <= 300 ? n : big[n - 301];
        FILE *f = fopen(path, "wb");
        fwrite(data, 1, len, f);
        fclose(f);
        md5_file_hex(path, got);
        ref_md5(data, len, want);
        snprintf(what, sizeof(what), "file of %zu bytes: %s, reference %s", len, got, want);
        check(!strcmp(got, want), what);
    }
    unlink(path);
    if (fd >= 0) close(fd);
    md5_file_hex(path, got);
    check(got[0] == 0, "a missing file gives an empty sum");
    printf("md5: %d passed, %d failed\n", passed, failed);
    return failed != 0;
}
