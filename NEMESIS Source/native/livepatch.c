/* LivePatch: patched system files are kept in /data/nemesis/livepatch and bind-mounted over the
 * stock ones. Package syntax and rules: https://github.com/xwtk/hmg_nemesis/wiki/LivePatch. */
#include "nemesis.h"
#include <ctype.h>
#include <dirent.h>
#include <fnmatch.h>
#include <poll.h>
#include <signal.h>
#include <stdarg.h>
#include <stdint.h>
#include <sys/file.h>
#include <sys/mount.h>
#include <sys/prctl.h>
#include <sys/resource.h>
#include <sys/stat.h>
#include <sys/statfs.h>
#include <sys/wait.h>
#include <time.h>
#include <zlib.h>

#define LP_DIR NEMESIS_ROOT "/livepatch"
#define LP_TABLE LP_DIR "/table"
/* "<boot id> <tries> <zygote starts> <quick> <up>". tries: starts in a row that never got Android up.
 * quick: how many in a row had Android up within LP_QUICK_SEC of the one before, which was up at <up>
 * (LP_ASKED: this boot ends with a restart that was asked for). An older NEMESIS reads and writes only the
 * first three. */
#define LP_BOOT LP_DIR "/boot"
#define LP_BOOT_LOCK LP_DIR "/boot.lock" /* each change reads the file, then writes it whole */
#define LP_ASKED (-1L)
/* A unit that keeps restarting by itself is soon back. An owner's next start comes that soon now and then, but
 * not several times in a row. */
#define LP_QUICK_SEC 60
#define LP_QUICK_MAX 3
#define LP_CLOCK_SET 1451606400L /* 2016: the unit says 2015 until it has the real time */
#define LP_SAFE LP_DIR "/safe"
/* "<boot id> <2|3>": this boot runs stock because of a boot loop (2) or restarts with Android up (3). */
#define LP_SAFEBOOT LP_DIR "/safeboot"
#define LP_OUT LP_DIR "/out"
#define LP_STOCKB LP_DIR "/stock"
#define LP_PKG LP_DIR "/pkg"
#define LP_WORK LP_DIR "/work"
#define LP_CACHE LP_DIR "/cache"
#define LP_INDEX LP_CACHE "/index"
#define LP_TMP LP_DIR "/tmp"
#define LP_NEW LP_TMP "/new"
#define LP_ENGINE LP_DIR "/engine"
#define LP_LOWER LP_DIR "/lower"
#define LP_FARM LP_DIR "/farm"
#define LP_SWAPJOB LP_DIR "/swap.job"
#define LP_SWAPWAIT LP_DIR "/swap.wait"
#define LP_WRAPPER_DONE LP_DIR "/wrapper-version"
#define LP_ASIDE LP_DIR "/aside"
/* the unit's own porter overrides: <id>/<app>/<key>.smali, for builds a package's pack has none for */
#define LP_USER_OV NEMESIS_ROOT "/overrides"
#define WRAPPER "/system/bin/app_process"
#define WRAPPER_REAL "/system/bin/app_process.real"
#define LP_MAX 128
#define LP_WAIT_SEC 600 /* a repair or discard outside a job waits this long for one: a port on a car takes minutes */
#define CHAIN_MAX 16
#define LIBS_MAX 16
#define LP_WORKERS 3 /* targets ported at once at most (port workers) */
#define WK_LOOK_MS 200 /* between two looks at what the workers say, for the job's line and bar */
#define MB (1LL << 20)
#define CACHE_CAP (100 * MB)
#define NAMES_CAP (10 * MB)
#define DATA_FLOOR (100 * MB)
#define PORT_TEMP(size) (4 * (size)) /* storage for the temp files of a target this size, an estimate */
#define PORT_ROOM(size) (PORT_TEMP(size) + MB) /* with its logs and lists: below this a port may fail for want of it */

/* Only the zygote start does any work; am, pm and friends run app_process too. Stock app_process
 * execs /system/bin/app_process once more with NO_ADDR_COMPAT_LAYOUT_FIXUP=1: that pass skips. */
static const char WRAPPER_TEXT[] =
    "#!/system/bin/sh\n"
    "# NEMESIS LivePatch: apply patches before the zygote starts, then run the real binary.\n"
    "case \" $* \" in\n"
    "*\" --zygote \"*) [ -z \"$NO_ADDR_COMPAT_LAYOUT_FIXUP\" ] && [ -x " BIN_PATH " ] && " BIN_PATH " boot-apply ;;\n"
    "esac\n"
    "[ -n \"$NEMESIS_WRAPPER_TEST\" ] && " BIN_PATH " boot-apply --test\n"
    "exec " WRAPPER_REAL " \"$@\"\n";
/* What `boot-apply --test` prints; wrapper_test looks for it. */
#define WRAPPER_TEST_OK "nemesis: wrapper test ok"
#define WRAPPER_TEST_SEC 120

/* ---- SHA-1 (chain keys) ---- */

typedef struct { uint32_t h[5]; uint64_t len; unsigned char buf[64]; unsigned n; } sha1_ctx;
#define ROL(x, k) (((x) << (k)) | ((x) >> (32 - (k))))

static void sha1_block(sha1_ctx *c, const unsigned char *p) {
    uint32_t w[80], a, b, d, e, f, k, t, cc;
    int i;
    for (i = 0; i < 16; i++) w[i] = (uint32_t)p[4 * i] << 24 | (uint32_t)p[4 * i + 1] << 16 | (uint32_t)p[4 * i + 2] << 8 | p[4 * i + 3];
    for (; i < 80; i++) w[i] = ROL(w[i - 3] ^ w[i - 8] ^ w[i - 14] ^ w[i - 16], 1);
    a = c->h[0]; b = c->h[1]; cc = c->h[2]; d = c->h[3]; e = c->h[4];
    for (i = 0; i < 80; i++) {
        if (i < 20) { f = (b & cc) | (~b & d); k = 0x5A827999; }
        else if (i < 40) { f = b ^ cc ^ d; k = 0x6ED9EBA1; }
        else if (i < 60) { f = (b & cc) | (b & d) | (cc & d); k = 0x8F1BBCDC; }
        else { f = b ^ cc ^ d; k = 0xCA62C1D6; }
        t = ROL(a, 5) + f + e + k + w[i];
        e = d; d = cc; cc = ROL(b, 30); b = a; a = t;
    }
    c->h[0] += a; c->h[1] += b; c->h[2] += cc; c->h[3] += d; c->h[4] += e;
}

static void sha1_init(sha1_ctx *c) {
    static const uint32_t h0[5] = {0x67452301, 0xEFCDAB89, 0x98BADCFE, 0x10325476, 0xC3D2E1F0};
    memcpy(c->h, h0, sizeof(h0));
    c->len = 0;
    c->n = 0;
}

static void sha1_update(sha1_ctx *c, const void *data, size_t len) {
    const unsigned char *p = data;
    c->len += len;
    while (len--) {
        c->buf[c->n++] = *p++;
        if (c->n == 64) {
            sha1_block(c, c->buf);
            c->n = 0;
        }
    }
}

static void sha1_hex(sha1_ctx *c, char out[41]) {
    uint64_t bits = c->len * 8;
    unsigned char pad = 0x80, z = 0, lb[8];
    int i;
    sha1_update(c, &pad, 1);
    while (c->n != 56) sha1_update(c, &z, 1);
    for (i = 0; i < 8; i++) lb[i] = (unsigned char)(bits >> (56 - 8 * i));
    sha1_update(c, lb, 8);
    for (i = 0; i < 5; i++) snprintf(out + 8 * i, 9, "%08x", c->h[i]);
}

/* ---- small helpers ---- */

static int write_atomic(const char *path, const char *data) {
    char tmp[MAX_PATH];
    FILE *f;
    int bad;
    snprintf(tmp, sizeof(tmp), "%s.tmp", path);
    if (!(f = fopen(tmp, "w"))) return -1;
    bad = fputs(data, f) < 0;
    bad |= fflush(f) != 0;
    fsync(fileno(f));
    bad |= fclose(f) != 0;
    if (bad || rename(tmp, path) != 0) {
        unlink(tmp);
        return -1;
    }
    return 0;
}

static void parent_of(const char *path, char *out, size_t cap) {
    char *sl;
    snprintf(out, cap, "%s", path);
    sl = strrchr(out, '/');
    if (sl) *sl = 0;
}

static const char *base_of(const char *path) {
    const char *b = strrchr(path, '/');
    return b ? b + 1 : path;
}

static long long file_size(const char *p) {
    struct stat st;
    return stat(p, &st) == 0 ? (long long)st.st_size : 0;
}

static long long data_free(void) {
    struct statfs fs;
    if (statfs(LP_OUT, &fs) != 0) return 1LL << 40; /* outputs, work and cache share LP_OUT's partition */
    return (long long)fs.f_bavail * fs.f_bsize;
}

static int safe_rel(const char *v) { return v && *v && *v != '/' && !strstr(v, ".."); }

/* Traversable by apps: the farm's symlinks into out/ and stock/ are resolved in their processes. */
static void mkdir_x(const char *path) {
    char tmp[MAX_PATH], *p;
    snprintf(tmp, sizeof(tmp), "%s", path);
    for (p = tmp + strlen(LP_DIR); ; p++) {
        if (*p == '/' || !*p) {
            char c = *p;
            *p = 0;
            mkdir(tmp, 0711);
            chmod(tmp, 0711);
            *p = c;
            if (!c) break;
        }
    }
}

static void lp_dirs(void) {
    umask(022);
    mkdir_p(LP_DIR, 0711);
    chmod(NEMESIS_ROOT, 0755);
    chmod(LP_DIR, 0711);
    mkdir_x(LP_OUT);
    mkdir_x(LP_STOCKB);
    mkdir_p(LP_PKG, 0700);
    mkdir_p(LP_WORK, 0700);
    mkdir_p(LP_CACHE "/out", 0700);
    mkdir_p(LP_CACHE "/deodex", 0700);
    mkdir_p(LP_CACHE "/names", 0700);
    mkdir_p(LP_CACHE "/dex", 0700);
    mkdir_p(LP_CACHE "/pass", 0700);
    mkdir_p(LP_ENGINE, 0700);
}

static void engine_ver(char *out, size_t cap) {
    if (read_file(LP_ENGINE "/porter.out", out, cap) <= 0) snprintf(out, cap, "0");
    out[strcspn(out, "\r\n \t")] = 0;
}

/* ---- table: target output stock-md5 output-md5 ("-" stock = new file) ---- */

/* key: the hash half of the chain key the output was built with ("" in a table from before it was kept). */
typedef struct { char target[MAX_PATH], output[MAX_PATH], stock[33], out_md5[33], key[41]; } lp_row;

static int lp_load(lp_row *rows, int cap) {
    static char buf[LP_MAX * 1200];
    char *p, *nl;
    int n = 0;
    if (read_file(LP_TABLE, buf, sizeof(buf)) <= 0) return 0;
    for (p = buf; *p && n < cap; p = nl ? nl + 1 : p + strlen(p)) {
        nl = strchr(p, '\n');
        if (nl) *nl = 0;
        rows[n].key[0] = 0;
        if (sscanf(p, "%511s %511s %32s %32s %40s", rows[n].target, rows[n].output, rows[n].stock, rows[n].out_md5,
                   rows[n].key) >= 4)
            n++;
        if (!nl) break;
    }
    return n;
}

static int lp_save(const lp_row *rows, int n) {
    static char buf[LP_MAX * 1200];
    size_t o = 0;
    int i;
    buf[0] = 0;
    for (i = 0; i < n; i++)
        o += snprintf(buf + o, sizeof(buf) - o, "%s %s %s %s%s%s\n", rows[i].target, rows[i].output, rows[i].stock,
                      rows[i].out_md5, rows[i].key[0] ? " " : "", rows[i].key);
    return write_atomic(LP_TABLE, buf);
}

/* 1, or 2 when the top bind's output was replaced since (listed as "<target>\040(deleted)"). */
static int lp_mounted(const char *target) {
    char line[1024], mp[512];
    FILE *f = fopen("/proc/self/mounts", "r");
    size_t l = strlen(target);
    int hit = 0;
    if (!f) return 0;
    while (fgets(line, sizeof(line), f))
        if (sscanf(line, "%*s %511s", mp) == 1 && !strncmp(mp, target, l) &&
            (!mp[l] || !strcmp(mp + l, "\\040(deleted)")))
            hit = mp[l] ? 2 : 1;
    fclose(f);
    return hit;
}

static int lp_bind(const char *output, const char *target) {
    if (mount(output, target, NULL, MS_BIND, NULL) != 0) return -1;
    /* /system stays read-only through the bind. */
    if (mount(NULL, target, NULL, MS_BIND | MS_REMOUNT | MS_RDONLY, NULL) != 0)
        log_msg("livepatch: ro remount %s errno=%d", target, errno);
    return 0;
}

/* Lazy, so a process that maps the file does not block it; stacked mounts all go (older versions stacked a farm on
 * each change). */
static void lp_unbind(const char *target) {
    int guard = 64;
    while (guard-- > 0 && lp_mounted(target) && umount2(target, MNT_DETACH) == 0)
        ;
}

/* The stock file under the outputs: a non-recursive bind of /system shows no mounts. One for each process: boot-apply
 * at a framework restart took a job's away in the middle of its port. */
static int lower_refs;
static char lower_dir[MAX_PATH];

/* The views of processes that are gone. */
static void lower_sweep(void) {
    DIR *d = opendir(LP_DIR);
    struct dirent *e;
    char p[MAX_PATH];
    int pid;
    while (d && (e = readdir(d))) {
        if (strncmp(e->d_name, "lower.", 6) || (pid = atoi(e->d_name + 6)) <= 0 || pid == getpid() || pid_alive(pid))
            continue;
        snprintf(p, sizeof(p), "%s/%s", LP_DIR, e->d_name);
        umount2(p, MNT_DETACH);
        rmdir(p);
    }
    if (d) closedir(d);
}

static int lower_on(void) {
    if (lower_refs++) return 0;
    lower_sweep();
    snprintf(lower_dir, sizeof(lower_dir), "%s.%d", LP_LOWER, (int)getpid());
    mkdir_p(lower_dir, 0700);
    umount2(lower_dir, MNT_DETACH);
    if (mount("/system", lower_dir, NULL, MS_BIND, NULL) != 0) {
        lower_refs = 0;
        log_msg("livepatch: lower view errno=%d", errno);
        rmdir(lower_dir);
        return -1;
    }
    /* Private, so a later umount of /system does not take this view with it. */
    mount(NULL, lower_dir, NULL, MS_PRIVATE, NULL);
    return 0;
}

static void lower_off(void) {
    if (lower_refs > 0 && --lower_refs == 0) {
        umount2(lower_dir, MNT_DETACH);
        rmdir(lower_dir);
    }
}

static void stock_view(const char *target, char *out, size_t cap) {
    if (lower_refs && !strncmp(target, "/system/", 8)) snprintf(out, cap, "%s%s", lower_dir, target + 7);
    else snprintf(out, cap, "%s", target);
}

/* ---- new files: a tmpfs symlink farm over the directory ---- */

/* A farm's stock/ view is a bind of the system's own dir: on /system's device, its root ending in dir's path there. A
 * copy of another package's mount kept on stock/ below a farm is not one. No mountinfo or /system: any mount, as before. */
static int dir_farmed(const char *dir) {
    char s[MAX_PATH], line[1200], dev[32], root[MAX_PATH], mp[MAX_PATH], sys[32] = "", cand[8][32];
    const char *rel;
    size_t rl, l;
    int n = 0, i;
    FILE *f;
    snprintf(s, sizeof(s), "%s%s", LP_STOCKB, dir);
    if (!lp_mounted(s)) return 0;
    if (strncmp(dir, "/system/", 8) || !(f = fopen("/proc/self/mountinfo", "r"))) return 1;
    rel = dir + 7;
    rl = strlen(rel);
    while (fgets(line, sizeof(line), f))
        if (sscanf(line, "%*s %*s %31s %511s %511s", dev, root, mp) == 3) {
            if (!sys[0] && !strcmp(mp, "/system")) snprintf(sys, sizeof(sys), "%s", dev);
            else if (!strcmp(mp, s) && n < 8 && (l = strlen(root)) >= rl && !strcmp(root + l - rl, rel))
                snprintf(cand[n++], sizeof(cand[0]), "%s", dev);
        }
    fclose(f);
    if (!sys[0]) return 1;
    for (i = 0; i < n; i++)
        if (!strcmp(cand[i], sys)) return 1;
    return 0;
}

/* The farm resolves entries of a subdirectory through stock/, so a single bind below a farmed
 * directory is also placed on its stock/ path. */
static int under_farm(const char *target, char *spath, size_t cap) {
    char d[MAX_PATH];
    parent_of(target, d, sizeof(d));
    while (strlen(d) > 7) {
        char *sl;
        if (dir_farmed(d)) {
            snprintf(spath, cap, "%s%s", LP_STOCKB, target);
            return 1;
        }
        if (!(sl = strrchr(d, '/'))) break;
        *sl = 0;
    }
    return 0;
}

static void single_bind(const lp_row *r) {
    char sp[MAX_PATH];
    if (lp_bind(r->output, r->target) != 0) log_msg("livepatch: mount %s errno=%d", r->target, errno);
    else log_msg("livepatch: %s -> %s", r->output, r->target);
    if (under_farm(r->target, sp, sizeof(sp)) && !lp_mounted(sp)) lp_bind(r->output, sp);
}

static void single_unbind(const char *target) {
    char sp[MAX_PATH];
    lp_unbind(target);
    if (under_farm(target, sp, sizeof(sp))) lp_unbind(sp);
}

static int in_dir(const char *path, const char *dir) {
    size_t l = strlen(dir);
    return !strncmp(path, dir, l) && path[l] == '/' && !strchr(path + l + 1, '/');
}

#define MOUNTS_MAX (2 * LP_MAX)
static char mnts[MOUNTS_MAX][MAX_PATH];

/* The mount points below dir, each once ("\040(deleted)": the top bind's source was replaced since). */
static int mounts_below(const char *dir) {
    char line[1024], *s;
    size_t l = strlen(dir);
    int n = 0, i;
    FILE *f = fopen("/proc/self/mounts", "r");
    if (!f) return 0;
    while (n < MOUNTS_MAX && fgets(line, sizeof(line), f)) {
        if (sscanf(line, "%*s %511s", mnts[n]) != 1 || strncmp(mnts[n], dir, l) || mnts[n][l] != '/') continue;
        if ((s = strstr(mnts[n], "\\040(deleted)")) && !s[13]) *s = 0;
        for (i = 0; i < n && strcmp(mnts[i], mnts[n]); i++)
            ;
        if (i == n) n++;
    }
    fclose(f);
    return n;
}

/* The root of the mount on top at mp: its last line in mountinfo. 0: nothing is mounted there. */
static int top_root(const char *mp, char *root, size_t cap) {
    char line[1200], r[MAX_PATH], m[MAX_PATH], *s;
    int hit = 0;
    FILE *f = fopen("/proc/self/mountinfo", "r");
    if (!f) return 0;
    while (fgets(line, sizeof(line), f)) {
        if (sscanf(line, "%*s %*s %*s %511s %511s", r, m) != 2) continue;
        if ((s = strstr(m, "\\040(deleted)")) && !s[13]) *s = 0;
        if (!strcmp(m, mp)) {
            snprintf(root, cap, "%s", r);
            hit = 1;
        }
    }
    fclose(f);
    return hit;
}

/* LivePatch's outputs bound below dir (only in it: in), by the bind's root: a farm hides those of rows that changed
 * or went while it was up, and they show again when it goes. Only its own layers go, from the top: another package's
 * mount over one stays, and the one under it with it, until the restart. */
static void outs_off(const char *dir, int in) {
    char line[1200], root[MAX_PATH], *s;
    size_t l = strlen(dir);
    int n = 0, i, k;
    FILE *f = fopen("/proc/self/mountinfo", "r");
    if (!f) return;
    while (n < MOUNTS_MAX && fgets(line, sizeof(line), f)) {
        if (sscanf(line, "%*s %*s %*s %511s %511s", root, mnts[n]) != 2 || !strstr(root, "/livepatch/out/") ||
            strncmp(mnts[n], dir, l) || mnts[n][l] != '/')
            continue;
        if ((s = strstr(mnts[n], "\\040(deleted)")) && !s[13]) *s = 0;
        if (!in || in_dir(mnts[n], dir)) n++;
    }
    fclose(f);
    for (i = 0; i < n; i++)
        for (k = 0; k < 64 && top_root(mnts[i], root, sizeof(root)) && strstr(root, "/livepatch/out/") &&
                    umount2(mnts[i], MNT_DETACH) == 0;
             k++)
            ;
}

/* p is a farmed folder below dir, or in one: its own farm handles it. */
static int in_subfarm(const char *p, const char *dir) {
    char d[MAX_PATH], *sl;
    size_t l = strlen(dir);
    if (is_dir(p)) snprintf(d, sizeof(d), "%s", p);
    else parent_of(p, d, sizeof(d));
    while (strlen(d) > l) {
        if (dir_farmed(d)) return 1;
        if (!(sl = strrchr(d, '/'))) break;
        *sl = 0;
    }
    return 0;
}

/* Another change at p waits for the restart a job asked for (target: the one being swapped now). */
static int swap_wait(const char *t, int op);
static int waits(const char *p, const char *target) { return (!target || strcmp(p, target)) && swap_wait(p, 0); }

/* In place, by rename: a reader finds the old link or the new one. */
static void farm_put(const char *at, const char *name, const char *to, int inplace) {
    char p[MAX_PATH], t[MAX_PATH], cur[MAX_PATH];
    struct stat st;
    ssize_t l;
    int k;
    snprintf(p, sizeof(p), "%s/%s", at, name);
    if (!inplace) {
        symlink(to, p);
        return;
    }
    if ((l = readlink(p, cur, sizeof(cur) - 1)) >= 0) {
        cur[l] = 0;
        if (!strcmp(cur, to)) return;
    }
    for (k = 0; k < 64; k++) { /* a name no entry has: a package's new file may have any */
        snprintf(t, sizeof(t), "%s/.lp-new%d", at, k);
        if (lstat(t, &st) != 0) break;
    }
    if (k == 64 || symlink(to, t) != 0 || rename(t, p) != 0) {
        log_msg("livepatch: farm link %s errno=%d", p, errno);
        if (k < 64) unlink(t);
    }
}

/* The farm's links at at: stock entries to stock/, or to out/ when patched; new files to their outputs. Changing the
 * farm in place (at is dir), an entry whose change waits for the restart stays as it is, and a new file no row has
 * any more goes. The count of stock entries. */
static int farm_fill(const char *at, const char *dir, const lp_row *rows, int n, const int *ok, const char *target) {
    char sdir[MAX_PATH], p[MAX_PATH], to[MAX_PATH];
    int i, j, c = 0, inplace = !strcmp(at, dir), w = inplace && is_file(LP_SWAPWAIT);
    struct stat st;
    DIR *d;
    struct dirent *e;
    snprintf(sdir, sizeof(sdir), "%s%s", LP_STOCKB, dir);
    if (!(d = opendir(sdir))) return 0;
    while ((e = readdir(d))) {
        int managed = 0;
        if (!strcmp(e->d_name, ".") || !strcmp(e->d_name, "..")) continue;
        c++;
        snprintf(p, sizeof(p), "%s/%s", dir, e->d_name);
        if (w && waits(p, target)) continue;
        for (j = 0; j < n; j++)
            if (!strcmp(rows[j].target, p) && (!ok || ok[j])) managed = 1;
        snprintf(to, sizeof(to), "%s%s/%s", managed ? LP_OUT : LP_STOCKB, dir, e->d_name);
        farm_put(at, e->d_name, to, inplace);
    }
    closedir(d);
    for (i = 0; i < n; i++) {
        if (!in_dir(rows[i].target, dir) || strcmp(rows[i].stock, "-") || (ok && !ok[i])) continue;
        if (w && waits(rows[i].target, target)) continue;
        farm_put(at, base_of(rows[i].target), rows[i].output, inplace);
    }
    if (inplace && (d = opendir(dir))) {
        while ((e = readdir(d))) {
            if (!strcmp(e->d_name, ".") || !strcmp(e->d_name, "..")) continue;
            snprintf(p, sizeof(p), "%s/%s", sdir, e->d_name);
            if (lstat(p, &st) == 0) continue;
            snprintf(p, sizeof(p), "%s/%s", dir, e->d_name);
            if (w && waits(p, target)) continue;
            for (j = 0; j < n; j++)
                if (!strcmp(rows[j].target, p) && !strcmp(rows[j].stock, "-") && (!ok || ok[j])) break;
            if (j == n) unlink(p);
        }
        closedir(d);
    }
    return c;
}

/* The mount on top at dir is the farm: a tmpfs of links into LivePatch's folders only, as farm_fill makes. Another
 * package's tmpfs over it is not. */
static int farm_on_top(const char *dir) {
    char p[MAX_PATH], to[MAX_PATH];
    struct statfs fs;
    struct stat st;
    struct dirent *e;
    ssize_t l;
    int n = 0, ok = 1;
    DIR *d;
    if (statfs(dir, &fs) != 0 || fs.f_type != 0x01021994 /* tmpfs */ || !(d = opendir(dir))) return 0;
    while (ok && (e = readdir(d))) {
        if (!strcmp(e->d_name, ".") || !strcmp(e->d_name, "..")) continue;
        snprintf(p, sizeof(p), "%s/%s", dir, e->d_name);
        l = lstat(p, &st) == 0 && S_ISLNK(st.st_mode) ? readlink(p, to, sizeof(to) - 1) : -1;
        if (l >= 0) to[l] = 0;
        ok = l >= 0 && !strncmp(to, LP_DIR "/", strlen(LP_DIR) + 1);
        n++;
    }
    closedir(d);
    return ok && n > 0;
}

/* ok[i] == 0 leaves row i out: boot-apply's damaged or changed rows, a swap's rows whose change waits for the restart.
 * A farm already up is changed in place: one more on top would hide what is under it, and stack with every change. */
static int farm_dir(const char *dir, const lp_row *rows, int n, const int *ok, const char *target) {
    char sdir[MAX_PATH], low[MAX_PATH], p[MAX_PATH];
    int i, m, r = -1;
    snprintf(sdir, sizeof(sdir), "%s%s", LP_STOCKB, dir);
    if (dir_farmed(dir)) {
        errno = 0;
        if (farm_on_top(dir) && mount(NULL, dir, NULL, MS_BIND | MS_REMOUNT, NULL) == 0) {
            if (target && in_dir(target, dir)) { /* its own swap: a copy of what was on it goes from stock/ */
                snprintf(p, sizeof(p), "%s%s", LP_STOCKB, target);
                lp_unbind(p);
            }
            farm_fill(dir, dir, rows, n, ok, target);
            mount(NULL, dir, NULL, MS_BIND | MS_REMOUNT | MS_RDONLY, NULL);
            log_msg("livepatch: farm over %s changed", dir);
            return 0;
        }
        log_msg("livepatch: farm over %s not changed in place errno=%d", dir, errno);
    } else {
        if (lp_mounted(sdir)) { /* another package's folder, seen through a farm over its parent: left as it is */
            log_msg("livepatch: %s is another mount kept under a farm; not farmed until the restart", dir);
            return -1;
        }
        if (lower_on() != 0) return -1;
        snprintf(low, sizeof(low), "%s%s", lower_dir, dir + 7);
        mkdir_x(sdir);
        if (mount(low, sdir, NULL, MS_BIND, NULL) != 0) {
            log_msg("livepatch: stock bind %s errno=%d", dir, errno);
            lower_off();
            return -1;
        }
        /* Detach from lower's peer group before lower_off, or the umount clears this bind
         * and the farm is built from the empty directory underneath. */
        mount(NULL, sdir, NULL, MS_PRIVATE, NULL);
        mount(NULL, sdir, NULL, MS_BIND | MS_REMOUNT | MS_RDONLY, NULL);
        lower_off();
        /* The farm will hide every mount below dir, a row's or another package's, and resolve those files through
         * stock/: each is copied there, private, so what is mounted over a copy through the farm's links stays there.
         * The hidden ones stay, so a framework restart still finds them. A row the farm links to its output is
         * unbound. */
        m = mounts_below(dir);
        for (i = 0; i < m; i++) {
            int linked = 0, j;
            for (j = 0; j < n; j++)
                if (!strcmp(rows[j].target, mnts[i]) && in_dir(mnts[i], dir) && (!ok || ok[j])) linked = 1;
            if (linked || (target && !strcmp(mnts[i], target)) || in_subfarm(mnts[i], dir)) continue;
            snprintf(p, sizeof(p), "%s%s", LP_STOCKB, mnts[i]);
            if (mount(mnts[i], p, NULL, MS_BIND, NULL) != 0) log_msg("livepatch: mount %s errno=%d", p, errno);
            else mount(NULL, p, NULL, MS_PRIVATE, NULL);
        }
        for (i = 0; i < n; i++)
            if (in_dir(rows[i].target, dir) && (!ok || ok[i])) lp_unbind(rows[i].target);
        if (target && in_dir(target, dir)) lp_unbind(target);
    }
    mkdir_p(LP_FARM, 0700);
    umount2(LP_FARM, MNT_DETACH);
    if (mount("tmpfs", LP_FARM, "tmpfs", MS_NOSUID | MS_NODEV, "mode=0755,uid=0,gid=0") != 0) {
        log_msg("livepatch: farm tmpfs errno=%d", errno);
        return -1;
    }
    if (farm_fill(LP_FARM, dir, rows, n, ok, target) == 0) {
        log_msg("livepatch: farm %s has no stock entries, left unmounted", dir);
        umount2(LP_FARM, MNT_DETACH);
        return -1;
    }
    if (mount(LP_FARM, dir, NULL, MS_BIND, NULL) == 0) {
        mount(NULL, dir, NULL, MS_PRIVATE, NULL);
        mount(NULL, dir, NULL, MS_BIND | MS_REMOUNT | MS_RDONLY, NULL);
        log_msg("livepatch: farm over %s", dir);
        r = 0;
    } else log_msg("livepatch: farm bind %s errno=%d", dir, errno);
    umount2(LP_FARM, MNT_DETACH);
    return r;
}

/* What is mounted on its stock/ paths goes with it: a mount made through the farm's links (another package's bind made
 * after the farm) goes back on its own path first. The others still have theirs. */
static void unfarm(const char *dir) {
    char sdir[MAX_PATH];
    const char *real;
    int i, m;
    snprintf(sdir, sizeof(sdir), "%s%s", LP_STOCKB, dir);
    m = mounts_below(sdir);
    lp_unbind(dir);
    for (i = 0; i < m; i++) {
        real = mnts[i] + strlen(LP_STOCKB);
        if (!lp_mounted(real) && !in_subfarm(real, dir) && mount(mnts[i], real, NULL, MS_BIND, NULL) != 0)
            log_msg("livepatch: mount %s errno=%d", real, errno);
    }
    lp_unbind(sdir);
    log_msg("livepatch: farm over %s removed", dir);
}

static void lp_unmount_all(void) {
    static lp_row rows[LP_MAX];
    char d[MAX_PATH];
    int i, n = lp_load(rows, LP_MAX);
    for (i = 0; i < n; i++) single_unbind(rows[i].target);
    for (i = 0; i < n; i++) {
        parent_of(rows[i].target, d, sizeof(d));
        if (dir_farmed(d)) unfarm(d);
    }
    /* a bind made before a farm over its folder was hidden by it and shows again now */
    for (i = 0; i < n; i++) lp_unbind(rows[i].target);
    outs_off("/system", 0);
}

/* Any table target bound or farmed right now: its source in livepatch/out is in use. */
int lp_any_bound(void) {
    static lp_row rows[LP_MAX];
    char d[MAX_PATH];
    int i, n = lp_load(rows, LP_MAX);
    for (i = 0; i < n; i++) {
        parent_of(rows[i].target, d, sizeof(d));
        if (lp_mounted(rows[i].target) || dir_farmed(d)) return 1;
    }
    return 0;
}

/* ---- boot ---- */

typedef struct {
    char bid[64];
    int tries, zy, quick;
    long up;
} boot_rec;

static int lp_boot_read(boot_rec *b) {
    char buf[200];
    memset(b, 0, sizeof(*b));
    if (read_file(LP_BOOT, buf, sizeof(buf)) > 0 &&
        sscanf(buf, "%63s %d %d %d %ld", b->bid, &b->tries, &b->zy, &b->quick, &b->up) >= 3) return 0;
    memset(b, 0, sizeof(*b));
    return -1;
}

static void lp_boot_write(const boot_rec *b) {
    char line[160];
    snprintf(line, sizeof(line), "%s %d %d %d %ld\n", b->bid, b->tries, b->zy, b->quick, b->up);
    write_atomic(LP_BOOT, line);
}

/* Watchdog calls this once the framework is up: the boot made it. */
void lp_boot_ok(void) {
    boot_rec b;
    long now = (long)time(NULL);
    int lk = db_lock(LP_BOOT_LOCK);
    if (lp_boot_read(&b) == 0 && b.tries) {
        b.tries = 0;
        if (b.quick >= LP_QUICK_MAX) b.quick = 0, b.up = 0; /* this boot runs stock: the next one tries again */
        else if (b.up != LP_ASKED && now >= LP_CLOCK_SET) {
            b.quick = b.up && now >= b.up && now - b.up < LP_QUICK_SEC ? b.quick + 1 : 0;
            b.up = now;
        }
        lp_boot_write(&b);
    }
    db_unlock(lk);
}

/* This restart was asked for, so how soon the next start comes says nothing. */
void lp_boot_asked(void) {
    boot_rec b;
    int lk = db_lock(LP_BOOT_LOCK);
    if (lp_boot_read(&b) == 0) {
        b.quick = 0;
        b.up = LP_ASKED;
        lp_boot_write(&b);
    }
    db_unlock(lk);
}

/* ---- package entries: pkg/<id>/entries, the chain of each target ---- */

/* kind: 0 [file.N] source, 1 engine=exec tool, 2 engine=dex pack. Paths are under dir. input: an exec tool's input=,
 * the files it reads besides its input and args. */
typedef struct {
    int kind, seq;
    char id[MAX_ID], ver[32], name[MAX_NAME], dir[MAX_PATH];
    char path[MAX_PATH], args[256], app[64], stop[256], restart[128], input[MAX_PATH];
} lp_step;

static int opt_set(const ini_file *ini, const char *sec, const char *key) {
    const char *v = ini_get(ini, sec, key);
    return v && !strcmp(v, "1");
}

/* name (n bytes) is in the comma list. */
static int list_has(const char *list, const char *name, size_t n) {
    for (;;) {
        size_t m = strcspn(list, ",");
        if (m == n && !strncmp(list, name, n)) return 1;
        if (!list[m]) return 0;
        list += m + 1;
    }
}

/* Adds the names of the "a,b c" list add that dst lacks. Read in place; a name that does not fit is
 * left out whole, never cut into another one. */
static void union_list(char *dst, size_t cap, const char *add) {
    size_t n, dl;
    for (;; add += n) {
        add += strspn(add, ", ");
        if (!*add) break;
        n = strcspn(add, ", ");
        dl = strlen(dst);
        if (list_has(dst, add, n) || dl + (dl > 0) + n >= cap) continue;
        snprintf(dst + dl, cap - dl, "%s%.*s", dl ? "," : "", (int)n, add);
    }
}

/* The [file.N] or [patch.N] of the package in dir that names this target. */
static int step_in(const char *dir, const char *target, lp_step *s) {
    ini_file ini;
    char meta[MAX_PATH], sec[24];
    int k, f, rc = -1;
    snprintf(meta, sizeof(meta), "%s/entries", dir);
    if (ini_load(&ini, meta) != 0) return -1;
    for (k = 1; k < 100 && rc != 0; k++)
        for (f = 0; f < 2 && rc != 0; f++) {
            const char *t, *rel, *v;
            snprintf(sec, sizeof(sec), "%s.%d", f ? "patch" : "file", k);
            t = ini_get(&ini, sec, "target");
            if (!t || fnmatch(t, target, FNM_PATHNAME)) continue;
            memset(s, 0, sizeof(*s));
            if (!f) rel = ini_get(&ini, sec, "source");
            else {
                const char *eng = ini_get(&ini, sec, "engine");
                if (eng && !strcmp(eng, "exec")) {
                    s->kind = 1;
                    rel = ini_get(&ini, sec, "tool");
                    v = ini_get(&ini, sec, "input");
                    snprintf(s->input, sizeof(s->input), "%s", v ? v : "");
                } else if (eng && !strcmp(eng, "dex")) {
                    const char *app = ini_get(&ini, sec, "app");
                    s->kind = 2;
                    rel = ini_get(&ini, sec, "pack");
                    if (!app || strspn(app, "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789._-") != strlen(app)) continue;
                    snprintf(s->app, sizeof(s->app), "%s", app);
                } else continue;
                v = ini_get(&ini, sec, "args");
                snprintf(s->args, sizeof(s->args), "%s", v ? v : "");
            }
            if (!safe_rel(rel)) continue;
            v = ini_get(&ini, sec, "stop");
            union_list(s->stop, sizeof(s->stop), v ? v : "");
            v = ini_get(&ini, sec, "restart");
            union_list(s->restart, sizeof(s->restart), v ? v : "");
            snprintf(s->path, sizeof(s->path), "%s/%s", dir, rel);
            snprintf(s->dir, sizeof(s->dir), "%s", dir);
            v = ini_get(&ini, "livepatch", "id");
            snprintf(s->id, sizeof(s->id), "%s", v ? v : base_of(dir));
            v = ini_get(&ini, "livepatch", "version");
            snprintf(s->ver, sizeof(s->ver), "%s", v ? v : "");
            v = ini_get(&ini, "livepatch", "name");
            snprintf(s->name, sizeof(s->name), "%s", v && *v ? v : s->id);
            v = ini_get(&ini, "livepatch", "seq");
            s->seq = v ? atoi(v) : 0;
            rc = 0;
        }
    ini_free(&ini);
    return rc;
}

/* Does id go with the uninstall at work? */
static int goes(const char *id) {
    const char *w;
    int i;
    for (i = 0; (w = uninstall_with(i)); i++)
        if (!strcmp(w, id)) return 1;
    return 0;
}

/* Registered packages (pkg/<id>) that change target, by seq. skip leaves one out; extra (a staged
 * pkg dir) is added; all=0 also leaves out packages being uninstalled (pkg/<id>/removing). */
static int chain_for(const char *target, const char *skip, const char *extra, int all, lp_step *ch, int cap) {
    DIR *d = opendir(LP_PKG);
    struct dirent *e;
    char dir[MAX_PATH], rm[MAX_PATH];
    int n = 0, i, j;
    while (d && (e = readdir(d)) && n < cap) {
        if (e->d_name[0] == '.' || (skip && !strcmp(e->d_name, skip))) continue;
        snprintf(dir, sizeof(dir), "%s/%s", LP_PKG, e->d_name);
        snprintf(rm, sizeof(rm), "%s/removing", dir);
        if (!all && (path_exists(rm) || goes(e->d_name))) continue;
        if (step_in(dir, target, &ch[n]) == 0) n++;
    }
    if (d) closedir(d);
    if (extra && n < cap && step_in(extra, target, &ch[n]) == 0) n++;
    for (i = 1; i < n; i++)
        for (j = i; j > 0 && ch[j - 1].seq > ch[j].seq; j--) {
            lp_step t = ch[j];
            ch[j] = ch[j - 1];
            ch[j - 1] = t;
        }
    return n;
}

/* Each output, with the packages that change its target (space.c). chain_for for every one would read every
 * package's entries again each time. */
void lp_outputs(void (*each)(const char *path, const char *const *ids, int n)) {
    static lp_row rows[LP_MAX];
    static const char *ids[LP_MAX][CHAIN_MAX];
    static int on[LP_MAX];
    int i, k, f, n = lp_load(rows, LP_MAX);
    DIR *d = opendir(LP_PKG);
    struct dirent *e;
    while (d && (e = readdir(d))) {
        char meta[MAX_PATH], sec[24], *id;
        ini_file ini;
        if (e->d_name[0] == '.') continue;
        snprintf(meta, sizeof(meta), "%s/%s/entries", LP_PKG, e->d_name);
        if (ini_load(&ini, meta) != 0) continue;
        id = strdup(e->d_name); /* kept: this runs once */
        for (k = 1; id && k < 100; k++)
            for (f = 0; f < 2; f++) {
                const char *t;
                snprintf(sec, sizeof(sec), "%s.%d", f ? "patch" : "file", k);
                t = ini_get(&ini, sec, "target");
                for (i = 0; t && i < n; i++)
                    if (on[i] < CHAIN_MAX && !(on[i] && ids[i][on[i] - 1] == id) &&
                        !fnmatch(t, rows[i].target, FNM_PATHNAME))
                        ids[i][on[i]++] = id;
            }
        ini_free(&ini);
    }
    if (d) closedir(d);
    for (i = 0; i < n; i++) each(rows[i].output, ids[i], on[i]);
}

static int cmp_str(const void *a, const void *b) { return strcmp((const char *)a, (const char *)b); }
static int cmp_ptr(const void *a, const void *b) { return strcmp(*(char *const *)a, *(char *const *)b); }

/* The unit's own overrides of package id for app (LP_USER_OV/<id>/<app>/<key>.smali and .ref) as a short SHA-1 of
 * their names and md5s, so adding, changing or removing one re-ports that app. 0 when there are none. */
static int user_ov_sig(const char *id, const char *app, char *out, size_t cap) {
    static char names[256][MAX_NAME + 40];
    char dir[MAX_PATH], f[MAX_PATH], m[33], hex[41];
    DIR *d;
    struct dirent *x;
    sha1_ctx c;
    int n = 0, i;
    snprintf(dir, sizeof(dir), "%s/%s/%s", LP_USER_OV, id, app);
    if (!(d = opendir(dir))) return 0;
    while ((x = readdir(d)) && n < 256) {
        size_t l = strlen(x->d_name);
        if (!(l > 6 && !strcmp(x->d_name + l - 6, ".smali")) && !(l > 4 && !strcmp(x->d_name + l - 4, ".ref")))
            continue;
        snprintf(f, sizeof(f), "%s/%s", dir, x->d_name);
        md5_file_hex(f, m);
        snprintf(names[n++], sizeof(names[0]), "%.60s/%.60s %s", app, x->d_name, m);
    }
    closedir(d);
    if (!n) return 0;
    qsort(names, n, sizeof(names[0]), cmp_str);
    sha1_init(&c);
    for (i = 0; i < n; i++) sha1_update(&c, names[i], strlen(names[i]) + 1);
    sha1_hex(&c, hex);
    snprintf(out, cap, "%.12s", hex);
    return 1;
}

/* The name (pre + its path under dir) and md5 of every file under dir, in name order. only keeps the files named
 * <only>.* in dir itself, sfx the files whose name ends so. A folder that is not there adds nothing. -1 when
 * something cannot be read. */
static int tree_sig(sha1_ctx *c, const char *dir, const char *pre, const char *only, const char *sfx, int depth) {
    DIR *d = opendir(dir);
    struct dirent *e;
    struct stat st;
    char **n = NULL, **t, f[MAX_PATH], rel[MAX_PATH], m[33];
    size_t ol = only ? strlen(only) : 0, sl = sfx ? strlen(sfx) : 0, l;
    int k = 0, cap = 0, i, rc = 0;
    if (!d) return errno == ENOENT ? 0 : -1;
    while (rc == 0 && (e = readdir(d))) {
        if (!strcmp(e->d_name, ".") || !strcmp(e->d_name, "..")) continue;
        if (only && (strncmp(e->d_name, only, ol) || e->d_name[ol] != '.')) continue;
        if (k == cap) {
            if (!(t = realloc(n, (cap ? cap * 2 : 64) * sizeof(*n)))) {
                rc = -1;
                break;
            }
            n = t;
            cap = cap ? cap * 2 : 64;
        }
        if (!(n[k] = strdup(e->d_name))) rc = -1;
        else k++;
    }
    closedir(d);
    if (rc == 0 && k) qsort(n, k, sizeof(*n), cmp_ptr);
    for (i = 0; i < k && rc == 0; i++) {
        if (snprintf(f, sizeof(f), "%s/%s", dir, n[i]) >= (int)sizeof(f) ||
            snprintf(rel, sizeof(rel), "%s%s/", pre, n[i]) >= (int)sizeof(rel) || stat(f, &st) != 0)
            rc = -1;
        else if (S_ISDIR(st.st_mode))
            rc = depth < 32 ? tree_sig(c, f, rel, NULL, sfx, depth + 1) : -1;
        else if (!sfx || ((l = strlen(n[i])) > sl && !strcmp(n[i] + l - sl, sfx))) {
            rel[strlen(rel) - 1] = 0;
            md5_file_hex(f, m);
            if (!m[0]) rc = -1;
            sha1_update(c, rel, strlen(rel) + 1);
            sha1_update(c, m, 33);
        }
    }
    for (i = 0; i < k; i++) free(n[i]);
    free(n);
    return rc;
}

/* What a dex step's output depends on in a package, as a SHA-1. With app: the pack's files for that app, as the
 * porter reads them (path is the pack). Without: every .so in the package (path is its folder), which the porter
 * reads for the step above when a name that step adds clashes. Kept for the job (prepare clears it): a package's
 * files do not change while it runs. */
static struct { char path[MAX_PATH], app[64], sig[41]; } sigs[4 * CHAIN_MAX];
static int nsigs;

static void pkg_sig(const char *path, const char *app, char *out, size_t cap) {
    static const char *const flat[] = {"ref", "fp", "delta"}, *const tree[] = {"patched", "overrides"};
    static unsigned bad;
    char d[MAX_PATH], pre[16], hex[41];
    sha1_ctx c;
    int i, rc = 0;
    for (i = 0; i < nsigs; i++)
        if (!strcmp(sigs[i].path, path) && !strcmp(sigs[i].app, app ? app : "")) {
            snprintf(out, cap, "%s", sigs[i].sig);
            return;
        }
    sha1_init(&c);
    if (!app) rc = tree_sig(&c, path, "", NULL, ".so", 0);
    for (i = 0; app && i < 3 && rc == 0; i++) { /* ref/<app>.zip and .res, fp/<app>.zip and .ids, delta/<app>.delta */
        snprintf(d, sizeof(d), "%s/%s", path, flat[i]);
        snprintf(pre, sizeof(pre), "%s/", flat[i]);
        rc = tree_sig(&c, d, pre, app, NULL, 0);
    }
    for (i = 0; app && i < 2 && rc == 0; i++) {
        snprintf(d, sizeof(d), "%s/%s/%s", path, tree[i], app);
        snprintf(pre, sizeof(pre), "%s/", tree[i]);
        rc = tree_sig(&c, d, pre, NULL, NULL, 0);
    }
    if (rc != 0) { /* matches nothing: the step is ported again */
        log_msg("livepatch: cannot read %s%s%s", path, app ? " for " : "", app ? app : "");
        char tok[40] = "";
        boot_token(tok, sizeof(tok)); /* with the pid alone, a later boot could make the same key */
        snprintf(out, cap, "unread %s.%d.%u", tok, (int)getpid(), ++bad);
        return;
    }
    sha1_hex(&c, hex);
    snprintf(out, cap, "%s", hex);
    if (nsigs < (int)(sizeof(sigs) / sizeof(sigs[0]))) {
        snprintf(sigs[nsigs].path, sizeof(sigs[0].path), "%s", path);
        snprintf(sigs[nsigs].app, sizeof(sigs[0].app), "%s", app ? app : "");
        snprintf(sigs[nsigs++].sig, sizeof(sigs[0].sig), "%s", hex);
    }
}

/* An exec tool's args, and the md5 of each one that names a file in the package (the tool runs in its copy of the
 * package root): its output depends on them. */
static void args_sig(const lp_step *s, sha1_ctx *c) {
    char a[sizeof(s->args)], *p, *sv, f[MAX_PATH], m[33];
    snprintf(a, sizeof(a), "%s", s->args);
    sha1_update(c, "args ", 5);
    sha1_update(c, s->args, strlen(s->args) + 1);
    for (p = strtok_r(a, " \t", &sv); p; p = strtok_r(NULL, " \t", &sv)) {
        size_t l = strlen(p);
        if (l > 1 && (*p == '\'' || *p == '"') && p[l - 1] == *p) {
            p[l - 1] = 0;
            p++;
        }
        if (!safe_rel(p) || snprintf(f, sizeof(f), "%s/tools/%s", s->dir, p) >= (int)sizeof(f) || !is_file(f)) continue;
        md5_file_hex(f, m);
        sha1_update(c, p, strlen(p) + 1);
        sha1_update(c, m, 33);
    }
}

/* Each file an exec tool names in input= (a switch its package keeps elsewhere), with its md5, "-" when it is not
 * there: each state gets its own key. One that cannot be read or is no plain file (opening a FIFO would wait for its
 * writer) gets a key no other run matches. */
static void input_sig(const lp_step *s, sha1_ctx *c) {
    static char bad[80];
    char a[sizeof(s->input)], *p, *sv, m[80];
    struct stat st;
    snprintf(a, sizeof(a), "%s", s->input);
    for (p = strtok_r(a, ", \t", &sv); p; p = strtok_r(NULL, ", \t", &sv)) {
        if (stat(p, &st) != 0) snprintf(m, sizeof(m), "-");
        else if (!S_ISREG(st.st_mode) || (md5_file_hex(p, m), !m[0])) {
            if (!bad[0]) {
                char tok[40] = "";
                boot_token(tok, sizeof(tok));
                snprintf(bad, sizeof(bad), "unread %s.%d.%ld", tok, (int)getpid(), (long)time(NULL));
            }
            snprintf(m, sizeof(m), "%s", bad);
        }
        sha1_update(c, "input ", 6);
        sha1_update(c, p, strlen(p) + 1);
        sha1_update(c, m, strlen(m) + 1);
    }
}

/* 1 when every exec step of the package in dir has input= (empty: its tool reads nothing else), so its repair can go
 * by the keys. -1 when only some have it: a tool without may read a setting its key does not see. 0: none. */
static int names_inputs(const char *dir) {
    ini_file ini;
    char e[MAX_PATH], sec[24];
    int k, with = 0, without = 0;
    snprintf(e, sizeof(e), "%s/entries", dir);
    if (ini_load(&ini, e) != 0) return 0;
    for (k = 1; k < 100; k++) {
        const char *eng;
        snprintf(sec, sizeof(sec), "patch.%d", k);
        eng = ini_get(&ini, sec, "engine");
        if (!eng || strcmp(eng, "exec")) continue;
        if (ini_get(&ini, sec, "input")) with = 1;
        else without = 1;
    }
    ini_free(&ini);
    return with ? (without ? -1 : 1) : 0;
}

/* Every exec step of the chain is from a package that names its inputs. Another package's tool on the same file may
 * read a setting its key does not see: that file is rebuilt in full, as before. */
static int chain_named(const lp_step *ch, int n) {
    int k;
    for (k = 0; k < n; k++)
        if (ch[k].kind == 1 && names_inputs(ch[k].dir) != 1) return 0;
    return 1;
}

/* <stock md5>.<SHA-1 of the ordered steps + engine version>, "-" for an empty chain. A dex step counts by its pack's
 * files for its app, not by the package's version: an update that leaves an app's patch as it was does not port it
 * again, and a patch that changed under the same version is ported. Other steps keep their version too. */
static void chain_key(const lp_step *ch, int n, const char *smd5, char *key, size_t cap, char *over, size_t ocap) {
    sha1_ctx c;
    char hex[41], ev[32], m[33], line[MAX_ID + 220], ov[16], ps[41], so[50] = "";
    int i, dex = 0;
    if (!n) {
        snprintf(key, cap, "-");
        snprintf(over, ocap, "-");
        return;
    }
    engine_ver(ev, sizeof(ev));
    sha1_init(&c);
    for (i = 0; i < n; i++) {
        if (ch[i].kind == 2) {
            dex = 1;
            pkg_sig(ch[i].path, ch[i].app, ps, sizeof(ps));
            if (i) { /* the package below's .so */
                memcpy(so, " so ", 4);
                pkg_sig(ch[i - 1].dir, NULL, so + 4, sizeof(so) - 4);
            }
            /* the unit's own overrides only when there are some */
            if (user_ov_sig(ch[i].id, ch[i].app, ov, sizeof(ov)))
                snprintf(line, sizeof(line), "%s pack %s%s porter %s ov %s\n", ch[i].id, ps, so, ev, ov);
            else
                snprintf(line, sizeof(line), "%s pack %s%s porter %s\n", ch[i].id, ps, so, ev);
        } else {
            md5_file_hex(ch[i].path, m);
            snprintf(line, sizeof(line), "%s@%s %s %s\n", ch[i].id, ch[i].ver, ch[i].kind ? "tool" : "file", m);
        }
        sha1_update(&c, line, strlen(line));
        if (ch[i].kind == 1 && ch[i].args[0]) args_sig(&ch[i], &c); /* none: the key stays as it was */
        if (ch[i].kind == 1 && ch[i].input[0]) input_sig(&ch[i], &c);
    }
    sha1_hex(&c, hex);
    snprintf(key, cap, "%s.%s", smd5, hex);
    snprintf(over, ocap, "%s", dex ? ev : "-");
}

/* The version alone, as chain_key gives it. */
static void chain_ver(const lp_step *ch, int n, char *ver, size_t cap) {
    char ev[32] = "-";
    while (n > 0 && ch[n - 1].kind != 2) n--;
    if (n > 0) engine_ver(ev, sizeof(ev));
    snprintf(ver, cap, "%s", ev);
}

/* ---- damaged outputs ---- */

/* A line of a note for the queue (LP_DAMAGED, LP_MISSING), once for each package. */
static void note_add(const char *note, const char *id) {
    char buf[2048] = "", *p;
    size_t l = strlen(id);
    int lk = db_lock(LP_NOTES_LOCK);
    if (read_file(note, buf, sizeof(buf) - MAX_ID - 2) < 0) buf[0] = 0;
    for (p = buf; (p = strstr(p, id)); p += l)
        if ((p == buf || p[-1] == '\n') && (p[l] == '\n' || !p[l])) break;
    if (!p) snprintf(buf + strlen(buf), sizeof(buf) - strlen(buf), "%s\n", id);
    if (!p && write_atomic(note, buf) != 0) log_msg("livepatch: cannot note %s in %s: %s", id, base_of(note), strerror(errno));
    db_unlock(lk);
}

/* ---- cache: cache/index "kind name bytes last-hit over [md5]" ----
 * out: a chain's output, by chain key, with the md5 it was committed with (none: kept before that was recorded, or
 * from an interrupted job); dex: a dex step's plain dex, by the key of the chain up to it (the step above starts
 * there); pass: an empty file, the chain of that key leaves its file stock; deodex, names: the porter's. */

typedef struct { char kind[8], name[160], ver[16], md5[33]; long long bytes; long hit; } cent;
#define CMAX 512
static cent cidx[CMAX];
static int cn;

static void cpath(const char *kind, const char *name, char *out, size_t cap) {
    snprintf(out, cap, "%s/%s/%s", LP_CACHE, kind, name);
}

static void idx_load(void) {
    static char buf[CMAX * 260];
    char *p, *nl, path[MAX_PATH];
    int k;
    cn = 0;
    if (read_file(LP_INDEX, buf, sizeof(buf)) <= 0) return;
    for (p = buf; *p && cn < CMAX; p = nl ? nl + 1 : p + strlen(p)) {
        cent *c = &cidx[cn];
        nl = strchr(p, '\n');
        if (nl) *nl = 0;
        if ((k = sscanf(p, "%7s %159s %lld %ld %15s %32s", c->kind, c->name, &c->bytes, &c->hit, c->ver, c->md5)) >= 5) {
            if (k == 5 || strlen(c->md5) != 32) c->md5[0] = 0;
            cpath(c->kind, c->name, path, sizeof(path));
            if (is_file(path)) cn++; /* an index line without its file is dropped */
        }
        if (!nl) break;
    }
}

static void idx_save(void) {
    static char buf[CMAX * 260];
    size_t o = 0;
    int i;
    buf[0] = 0;
    for (i = 0; i < cn; i++)
        o += snprintf(buf + o, sizeof(buf) - o, "%s %s %lld %ld %s%s%s\n", cidx[i].kind, cidx[i].name, cidx[i].bytes,
                      cidx[i].hit, cidx[i].ver, cidx[i].md5[0] ? " " : "", cidx[i].md5);
    write_atomic(LP_INDEX, buf);
}

static int idx_find(const char *kind, const char *name) {
    int i;
    for (i = 0; i < cn; i++)
        if (!strcmp(cidx[i].kind, kind) && !strcmp(cidx[i].name, name)) return i;
    return -1;
}

static void idx_drop(int i) {
    char path[MAX_PATH];
    cpath(cidx[i].kind, cidx[i].name, path, sizeof(path));
    unlink(path);
    cidx[i] = cidx[--cn];
}

/* Two ports at once share the index: each read, change and write of it holds this lock. */
static int idx_lock(void) {
    int fd = open(LP_CACHE "/lock", O_RDWR | O_CREAT, 0600);
    if (fd >= 0)
        while (flock(fd, LOCK_EX) != 0 && errno == EINTR) {}
    return fd;
}

static void idx_unlock(int fd) {
    if (fd >= 0) close(fd);
}

/* Files without an index line are orphans (a write cut before its index line). */
static void cache_sweep(void) {
    static const char *const kinds[] = {"out", "deodex", "names", "dex", "pass"};
    int k, lk = idx_lock();
    idx_load();
    for (k = 0; k < 5; k++) {
        char dir[MAX_PATH], p[MAX_PATH];
        DIR *d;
        struct dirent *e;
        snprintf(dir, sizeof(dir), "%s/%s", LP_CACHE, kinds[k]);
        if (!(d = opendir(dir))) continue;
        while ((e = readdir(d))) {
            if (e->d_name[0] == '.' || idx_find(kinds[k], e->d_name) >= 0) continue;
            snprintf(p, sizeof(p), "%s/%s", dir, e->d_name);
            unlink(p);
        }
        closedir(d);
    }
    idx_save();
    idx_unlock(lk);
}

/* Names have their own 10 MB; the rest share the remaining 90 MB: dead outputs first, then LRU.
 * shortcut: a cache/out entry hardlinked to a live output counts its bytes twice; fine at these sizes. */
static void cache_evict(void) {
    char ev[32];
    long long names = 0, rest = 0;
    int i, old;
    engine_ver(ev, sizeof(ev));
    for (i = cn - 1; i >= 0; i--)
        if ((!strcmp(cidx[i].kind, "out") || !strcmp(cidx[i].kind, "dex") || !strcmp(cidx[i].kind, "pass")) &&
            strcmp(cidx[i].ver, "-") && strcmp(cidx[i].ver, ev))
            idx_drop(i);
    for (;;) {
        names = rest = 0;
        for (i = 0; i < cn; i++) *(strcmp(cidx[i].kind, "names") ? &rest : &names) += cidx[i].bytes;
        if (names > NAMES_CAP) {
            old = -1;
            for (i = 0; i < cn; i++)
                if (!strcmp(cidx[i].kind, "names") && (old < 0 || cidx[i].hit < cidx[old].hit)) old = i;
            idx_drop(old);
            continue;
        }
        if (rest > CACHE_CAP - NAMES_CAP) {
            old = -1;
            for (i = 0; i < cn; i++)
                if (strcmp(cidx[i].kind, "names") && (old < 0 || cidx[i].hit < cidx[old].hit)) old = i;
            idx_drop(old);
            continue;
        }
        break;
    }
}

/* src -> cache/<kind>/<name> by rename (move=1) or hardlink, then the index line. md5: what src was committed with
 * (NULL: not known; a line for the same file keeps its own). */
static void cache_add(const char *kind, const char *src, const char *name, const char *ver, int move, const char *md5) {
    char dst[MAX_PATH], keep[33] = "";
    long long sz = file_size(src);
    struct stat a, b;
    int i, lk;
    if (!name[0] || !strcmp(name, "-") || strchr(name, '/')) {
        if (move) unlink(src);
        return;
    }
    if (data_free() - sz < DATA_FLOOR) {
        log_msg("livepatch: cache write skipped (/data low)");
        if (move) unlink(src);
        return;
    }
    cpath(kind, name, dst, sizeof(dst));
    lk = idx_lock();
    idx_load();
    if ((i = idx_find(kind, name)) >= 0) {
        if (!md5 && stat(src, &a) == 0 && stat(dst, &b) == 0 && a.st_ino == b.st_ino && a.st_dev == b.st_dev)
            snprintf(keep, sizeof(keep), "%s", cidx[i].md5);
        cidx[i] = cidx[--cn];
    }
    if (md5 && strlen(md5) == 32) snprintf(keep, sizeof(keep), "%s", md5);
    unlink(dst);
    if ((move ? rename(src, dst) : link(src, dst)) != 0) {
        if (move) unlink(src);
        idx_unlock(lk);
        return;
    }
    if (cn >= CMAX) { /* a full index takes nothing new, and the sweep deletes its files: the oldest line goes */
        int old = 0;
        for (i = 1; i < cn; i++)
            if (cidx[i].hit < cidx[old].hit) old = i;
        idx_drop(old);
    }
    if (cn < CMAX) {
        cent *c = &cidx[cn++];
        snprintf(c->kind, sizeof(c->kind), "%s", kind);
        snprintf(c->name, sizeof(c->name), "%s", name);
        snprintf(c->ver, sizeof(c->ver), "%s", ver && *ver ? ver : "-");
        snprintf(c->md5, sizeof(c->md5), "%s", keep);
        c->bytes = sz;
        c->hit = (long)time(NULL);
    }
    cache_evict();
    idx_save();
    idx_unlock(lk);
}

/* md5: the md5 the entry was recorded with, "" for none. */
static int cache_touch(const char *kind, const char *name, char *md5) {
    int i, lk = idx_lock();
    idx_load();
    if ((i = idx_find(kind, name)) >= 0) {
        cidx[i].hit = (long)time(NULL);
        idx_save();
    }
    if (md5) snprintf(md5, 33, "%s", i >= 0 ? cidx[i].md5 : "");
    idx_unlock(lk);
    return i >= 0;
}

/* A known result for key: the chain leaves its file stock (a pass entry). Recorded at commit. */
static void pass_note(const char *dir, const char *key, const char *ver) {
    char p[MAX_PATH];
    snprintf(p, sizeof(p), "%s/pass", dir);
    if (write_file(p, "", 0600) == 0) cache_add("pass", p, key, ver, 1, NULL);
}

static void cache_forget(const char *kind, const char *name) {
    int i, lk = idx_lock();
    idx_load();
    if ((i = idx_find(kind, name)) >= 0) {
        idx_drop(i);
        idx_save();
    }
    idx_unlock(lk);
}

/* A damaged output's links in cache/out go too: it must not come back as a cached chain or the base of one. Its
 * index line is dropped with the file. */
static void cache_drop_file(const char *path) {
    struct stat a, b;
    char p[MAX_PATH];
    struct dirent *e;
    DIR *d;
    if (stat(path, &a) != 0 || !(d = opendir(LP_CACHE "/out"))) return;
    while ((e = readdir(d))) {
        if (e->d_name[0] == '.') continue;
        snprintf(p, sizeof(p), "%s/out/%s", LP_CACHE, e->d_name);
        if (stat(p, &b) == 0 && b.st_ino == a.st_ino && b.st_dev == a.st_dev) unlink(p);
    }
    closedir(d);
}

/* The parts of a port that take time, in the order a step goes through them: an exec tool; for a dex reading the app,
 * finding the names its patch uses, porting and building, then dexopt. */
enum { T_TOOL, T_READ, T_NAMES, T_BUILD, T_OPT, T_KINDS };

/* What a worker says it is doing (the porter's phase()), for the job's line, and its part; -1: the part before goes on. */
static const struct {
    const char *step;
    int part;
} says[] = {{"patching", T_TOOL},     {"reading stock", T_READ}, {"stock cached", -1}, {"matching names", T_NAMES},
            {"names cached", T_NAMES}, {"same build", T_NAMES},   {"porting", T_BUILD}, {"checking", -1},
            {"building", -1},          {"optimizing", T_OPT}};
#define SAYS ((int)(sizeof(says) / sizeof(says[0])))

/* A line of the plan: how far the job is with a target. */
typedef struct {
    char target[MAX_PATH], nkey[80], okey[80], state[12], nver[16], over[16], stops[512], restart[128], detail[400];
} lp_plan;

/* md5: the stock file's, read once ("-" for a new file). For the time estimate: need, the seconds each part of each step
 * usually takes (0: not run), and work, their sum; step and part, the one that runs, say, what its worker said last, and
 * t0, when it began (0: no worker has the target). ports: how many times its app is built, once for each package that
 * changes it. The rest is decide()'s: act, and l, its line for the plan; row, its line in the table; named: a repair may
 * go by its keys; inputs: a tool of its has files in input=; dex: its last step is a dex step. */
typedef struct {
    char t[MAX_PATH];
    long long size;
    char md5[33];
    double need[CHAIN_MAX][T_KINDS], work, t0;
    int step, part, say, ports;
    int act, named, inputs, dex;
    const lp_row *row;
    lp_plan l;
} lp_tgt;

/* ---- time remaining ----
 * The job's bar is the time it has taken out of that and what is left: files and bytes say little, as an app that is
 * cached or stays as it is takes no time and finding names takes the most. What is left comes from the usual cost of
 * each part, measured at a unit's speed, and from the pace: how long parts really take here, learned as they end. */
#define COST_TOOL 1.0   /* seconds per MB; a small file still costs a start of the tool or of dexopt: 1 MB at least */
#define COST_READ 30.0  /* per MB of an app that is not in the cache yet */
#define COST_NAME 0.6   /* per obfuscated name a patch uses; each MB of the app takes as long as NAMES_MB of them */
#define NAMES_MB 7
#define COST_BUILD 16.0 /* per MB */
#define COST_OPT 1.0    /* per MB, as COST_TOOL */
#define AGAIN_READ 30   /* how many times faster the cache makes it */
#define AGAIN_NAMES 10
#define PART_LATE 0.2   /* a part that takes longer than expected counts as having this much of it left */
#define PACE_KEEP 60    /* the pace of earlier jobs counts as much as this many seconds of this one */
#define LP_TIMING LP_DIR "/timing"

static double pace_old, pace_need, pace_took, job_t0;
static lp_tgt *eta_tg;
static const int *eta_ord; /* the order the targets start in */
static int eta_n, eta_lanes; /* eta_lanes: how many port at once */

static double mono_sec(void) {
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return ts.tv_sec + ts.tv_nsec / 1e9;
}

static void pace_load(void) {
    char buf[64];
    pace_need = pace_took = 0;
    if (read_file(LP_TIMING, buf, sizeof(buf)) <= 0 || sscanf(buf, "pace %lf", &pace_old) != 1 ||
        !(pace_old > 0.1 && pace_old < 10))
        pace_old = 1;
}

static double pace(void) { return (PACE_KEEP * pace_old + pace_took) / (PACE_KEEP + pace_need); }

static void pace_save(void) {
    char line[32];
    if (pace_need <= 0) return;
    snprintf(line, sizeof(line), "pace %.3f\n", pace());
    write_atomic(LP_TIMING, line);
}

/* The running part of g ended at t. One far from what was expected is not counted: the cache had it, or it had to be
 * done again, which says nothing about the unit's speed. Expected at the pace learned so far, so a unit far from the
 * costs' speed still learns. */
static void part_end(lp_tgt *g, double t) {
    double need = g->need[g->step][g->part], took = t - g->t0, q = need * pace();
    if (g->t0 <= 0 || took < q / 4 || took > q * 4) return;
    pace_need += need;
    pace_took += took;
}

static double tgt_left(const lp_tgt *g, double now) {
    double s = 0, q, left;
    int k, i;
    for (k = g->step; k < CHAIN_MAX; k++)
        for (i = k == g->step ? g->part : 0; i < T_KINDS; i++) {
            q = g->need[k][i] * pace();
            if (g->t0 > 0 && k == g->step && i == g->part) {
                left = q - (now - g->t0);
                q = left > q * PART_LATE ? left : q * PART_LATE;
            }
            s += q;
        }
    return s;
}

/* Until the last port ends: each target goes to the lane that is free first, as the workers take them. */
static double job_left(double now) {
    double lane[LP_WORKERS] = {0}, end = 0;
    int i, j, k;
    for (i = 0; i < eta_n; i++) {
        for (j = 0, k = 1; k < eta_lanes; k++)
            if (lane[k] < lane[j]) j = k;
        lane[j] += tgt_left(&eta_tg[eta_ord[i]], now);
        if (lane[j] > end) end = lane[j];
    }
    return end;
}

/* ---- progress + status line ---- */

static int ui_pct = -1;

static void ui_bar(double pct) {
    char line[32];
    int p = (int)pct;
    if (p > 100) p = 100;
    if (p <= ui_pct) return;
    ui_pct = p;
    snprintf(line, sizeof(line), "0 100 %d\n", p);
    ui_put(UI_PROGRESS, line);
}

static void job_show(void) {
    double now = mono_sec(), took = now - job_t0;
    ui_bar(100 * took / (took + job_left(now) + 1));
}

/* The factory apps whose file name is not what the owner knows them by. */
static const char *const app_names[][2] = {
    {"HKMC_GPM", "Android Auto"},      {"HKMC_DiPO", "CarPlay"},      {"Iap2ServerApp", "iPhone link"},
    {"HKMC_Navi_ExSL", "Navigation"},  {"Launcher_WP3", "Home screen"}, {"Settings_W", "Settings"},
};

/* What the job's line calls a target: an app by its name ("HKMC_VoiceMemo.odex" is "Voice Memo"), another file by its own. */
static void app_label(const char *target, char *out, size_t cap) {
    char name[MAX_NAME];
    const char *p = name;
    size_t l = strlen(base_of(target)), n = 0, i;
    if (l < 6 || strcmp(base_of(target) + l - 5, ".odex") || !strncmp(target, "/system/framework/", 18)) {
        snprintf(out, cap, "%s", base_of(target));
        return;
    }
    snprintf(name, sizeof(name), "%.*s", (int)(l - 5), base_of(target));
    for (i = 0; i < sizeof(app_names) / sizeof(app_names[0]); i++)
        if (!strcmp(name, app_names[i][0])) {
            snprintf(out, cap, "%s", app_names[i][1]);
            return;
        }
    if (!strncmp(p, "HKMC_", 5)) p += 5;
    for (i = 0; p[i] && n + 2 < cap; i++) {
        /* a new word: a capital after a small letter, or the last of several before one */
        if (i && isupper((unsigned char)p[i]) && p[i - 1] != '_' &&
            (!isupper((unsigned char)p[i - 1]) || islower((unsigned char)p[i + 1])))
            out[n++] = ' ';
        out[n++] = p[i] == '_' ? ' ' : p[i];
    }
    out[n] = 0;
}

/* ---- swap: binding a new output over a live target ---- */

/* 1 when a process of package pkg runs (cmdline is pkg, or pkg:sub); sig != 0 also sends it. */
static int proc_pkg(const char *pkg, int sig) {
    DIR *d = opendir("/proc");
    struct dirent *e;
    size_t l = strlen(pkg);
    int hit = 0;
    while (d && (e = readdir(d))) {
        char cp[64], cl[256];
        if (e->d_name[0] < '0' || e->d_name[0] > '9') continue;
        snprintf(cp, sizeof(cp), "/proc/%s/cmdline", e->d_name);
        if (read_file(cp, cl, sizeof(cl)) <= 0) continue;
        if (strncmp(cl, pkg, l) || (cl[l] && cl[l] != ':')) continue;
        hit = 1;
        if (!sig) break;
        kill(atoi(e->d_name), sig);
    }
    if (d) closedir(d);
    return hit;
}

/* Processes whose maps hold target (or its out/ path, through a farm symlink): bit 1 an app,
 * bit 2 a native daemon (cmdline starts with '/', system_server, zygote). sig kills the apps. */
static int maps_users(const char *target, int sig) {
    DIR *d = opendir("/proc");
    struct dirent *e;
    char outp[MAX_PATH];
    int r = 0, self = getpid();
    snprintf(outp, sizeof(outp), "%s%s", LP_OUT, target);
    while (d && (e = readdir(d))) {
        char p[64], cl[256] = "", line[1024];
        FILE *f;
        int pid, hit = 0;
        if (e->d_name[0] < '0' || e->d_name[0] > '9') continue;
        pid = atoi(e->d_name);
        if (pid == self) continue;
        snprintf(p, sizeof(p), "/proc/%d/maps", pid);
        if (!(f = fopen(p, "r"))) continue;
        while (!hit && fgets(line, sizeof(line), f)) {
            char *s = strchr(line, '/');
            if (!s) continue;
            s[strcspn(s, "\n")] = 0;
            if (!strncmp(s, target, strlen(target)) || !strncmp(s, outp, strlen(outp))) {
                size_t l = !strncmp(s, target, strlen(target)) ? strlen(target) : strlen(outp);
                if (!s[l] || s[l] == ' ') hit = 1;
            }
        }
        fclose(f);
        if (!hit) continue;
        snprintf(p, sizeof(p), "/proc/%d/cmdline", pid);
        read_file(p, cl, sizeof(cl));
        if (cl[0] == '/' || !strcmp(cl, "system_server") || !strncmp(cl, "zygote", 6)) r |= 2;
        else {
            r |= 1;
            if (sig) kill(pid, sig);
        }
    }
    if (d) closedir(d);
    return r;
}

/* am force-stop for each package name in a "a,b c" list; skip what is in done.
 * force-stop spares persistent apps, so what still runs is killed (AMS restarts persistent ones). */
static void force_stop_list(const char *stops, char *done, size_t cap) {
    char list[1024], *t, *sv = NULL, cmd[200], key[100];
    snprintf(list, sizeof(list), "%s", stops);
    for (t = strtok_r(list, ", ", &sv); t; t = strtok_r(NULL, ", ", &sv)) {
        if (strspn(t, "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789._") != strlen(t) || strlen(t) > 90) continue;
        snprintf(key, sizeof(key), " %s ", t);
        if (strstr(done, key)) continue;
        if (strlen(done) + strlen(key) < cap) strcat(done, key + (done[0] ? 1 : 0));
        snprintf(cmd, sizeof(cmd), "am force-stop %s >/dev/null 2>&1", t);
        run_cmd(cmd);
        proc_pkg(t, SIGKILL);
    }
}

/* stop and start each init service in a "a,b c" list; [prop.N] uses it too. Read in place, so a
 * long list is never cut into another service's name. */
void lp_restart_list(const char *svcs) {
    char cmd[200];
    size_t n;
    for (;;) {
        svcs += strspn(svcs, ", ");
        if (!*svcs) break;
        n = strcspn(svcs, ", ");
        if (n <= 90 && strspn(svcs, "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789._-") == n) {
            snprintf(cmd, sizeof(cmd), "stop %.*s; start %.*s", (int)n, svcs, (int)n, svcs);
            run_cmd(cmd);
        }
        svcs += n;
    }
}

static int same_file(const char *p, const char *q) {
    struct stat a, b;
    return stat(p, &a) == 0 && stat(q, &b) == 0 && a.st_ino == b.st_ino && a.st_dev == b.st_dev;
}

/* The output of a file that is stock again, kept by lp_commit while a farm linked to it. */
static void out_drop(const char *target, const lp_row *rows, int n) {
    char out[MAX_PATH];
    int i;
    for (i = 0; i < n; i++)
        if (!strcmp(rows[i].target, target)) return;
    snprintf(out, sizeof(out), "%s%s", LP_OUT, target);
    unlink(out);
}

/* Boot: the same for the lines of file (swap.wait, swap.job), but those of this boot, whose farm can still be up. */
static void out_drop_lines(const char *file, const char *bid, const lp_row *rows, int n) {
    static char buf[LP_MAX * 900];
    char *p, *nl, *t;
    int here = 0;
    if (read_file(file, buf, sizeof(buf)) <= 0) return;
    for (p = buf; *p; p = nl ? nl + 1 : p + strlen(p)) {
        nl = strchr(p, '\n');
        if (nl) *nl = 0;
        p[strcspn(p, "\t")] = 0;
        if (!strncmp(p, bid, strlen(bid))) here = 1;
        else if ((t = strchr(p, '/'))) out_drop(t, rows, n);
        if (!nl) break;
    }
    if (!here) unlink(file);
}

/* Waits for the restart: another target in dir, a row's or one whose row is gone. */
static int waits_in(const char *dir, const char *target) {
    static char buf[LP_MAX * 600];
    char *p, *nl, *t;
    if (read_file(LP_SWAPWAIT, buf, sizeof(buf)) <= 0) return 0;
    for (p = buf; *p; p = nl ? nl + 1 : p + strlen(p)) {
        nl = strchr(p, '\n');
        if (nl) *nl = 0;
        if ((t = strchr(p, ' ')) && in_dir(t + 1, dir) && waits(t + 1, target)) return 1;
        if (!nl) break;
    }
    return 0;
}

/* The mounts of target's directory made to match the table, but for other changes that wait for the restart. */
static int swap_one(const char *target) {
    static lp_row rows[LP_MAX];
    static int ok[LP_MAX];
    char dir[MAX_PATH];
    int i, n = lp_load(rows, LP_MAX), news = 0, r = 0, w = is_file(LP_SWAPWAIT);
    parent_of(target, dir, sizeof(dir));
    for (i = 0; i < n; i++) {
        ok[i] = !w || !waits(rows[i].target, target);
        if (ok[i] && in_dir(rows[i].target, dir) && !strcmp(rows[i].stock, "-")) news = 1;
    }
    if (news || (w && dir_farmed(dir) && waits_in(dir, target))) {
        if (farm_dir(dir, rows, n, ok, target) != 0) return -1;
        out_drop(target, rows, n);
        return 0;
    }
    if (dir_farmed(dir)) {
        unfarm(dir);
        outs_off(dir, 1); /* nothing in dir waits: the rows are bound again */
        for (i = 0; i < n; i++)
            if (in_dir(rows[i].target, dir)) single_bind(&rows[i]);
        out_drop(target, rows, n);
        return 0;
    }
    single_unbind(target);
    for (i = 0; i < n; i++)
        if (!strcmp(rows[i].target, target)) {
            single_bind(&rows[i]);
            if (!lp_mounted(target)) r = -1;
        }
    return r;
}

static void after_swap(const char *target, const char *stops, const char *restart, char *done, size_t cap) {
    if (!framework_up()) return;
    if (stops[0]) force_stop_list(stops, done, cap);
    maps_users(target, SIGKILL);
    if (restart[0]) lp_restart_list(restart);
}

static int line_in(const char *buf, const char *line);

/* Targets whose swap waits for the restart a queue job asked for: until then the system can still show an output
 * the table no longer has. One "<boot id> <target>" line each, so a restart forgets them. op 1 adds t, -1 takes it
 * off, 0 asks. */
static int swap_wait(const char *t, int op) {
    static char buf[LP_MAX * 600], nb[LP_MAX * 600];
    char bid[64], line[MAX_PATH + 72], *p, *nl;
    size_t o = 0, bl;
    int hit, old = 0;
    if (read_file("/proc/sys/kernel/random/boot_id", bid, sizeof(bid)) <= 0) return 0;
    bid[strcspn(bid, "\n")] = 0;
    bl = strlen(bid);
    snprintf(line, sizeof(line), "%s %s", bid, t);
    if (read_file(LP_SWAPWAIT, buf, sizeof(buf)) <= 0) buf[0] = 0;
    hit = line_in(buf, line);
    if (!op || (op > 0) == hit) return hit;
    for (p = buf; *p; p = nl ? nl + 1 : p + strlen(p)) {
        nl = strchr(p, '\n');
        if (nl) *nl = 0;
        if (strcmp(p, line) && !strncmp(p, bid, bl) && p[bl] == ' ' && o + strlen(p) + 2 < sizeof(nb))
            o += snprintf(nb + o, sizeof(nb) - o, "%s\n", p);
        else old = 1;
        if (!nl) break;
    }
    if (op > 0) o += snprintf(nb + o, sizeof(nb) - o, "%s\n", line);
    if (o) write_atomic(LP_SWAPWAIT, nb);
    else if (old || hit) unlink(LP_SWAPWAIT);
    return hit;
}

/* Inside a queue job with Android up, the apps would need a restart and some (EPP) only pick the
 * change up after a full reboot: ask for one; boot-apply mounts the new outputs. Otherwise (CLI,
 * Android down) at once. */
static void lp_swap_add(const char *target, const char *stops, const char *restart) {
    char done[1024] = "";
    if (getenv("NEMESIS_JOB") && framework_up()) {
        log_msg("livepatch: %s changed; reboot to apply", target);
        swap_wait(target, 1);
        cmd_reboot(0, NULL);
        return;
    }
    swap_one(target);
    swap_wait(target, -1);
    after_swap(target, stops, restart, done, sizeof(done));
}

/* After postinstall (or unregister): the swap lines of the job's commit are queued. */
void lp_swap_flush(void) {
    static char buf[LP_MAX * 900];
    char *p, *nl;
    if (read_file(LP_SWAPJOB, buf, sizeof(buf)) <= 0) return;
    ui_say("Putting the changes in place");
    for (p = buf; *p; p = nl ? nl + 1 : p + strlen(p)) {
        char *a, *b;
        nl = strchr(p, '\n');
        if (nl) *nl = 0;
        a = strchr(p, '\t');
        b = a ? strchr(a + 1, '\t') : NULL;
        if (a) *a++ = 0;
        if (b) *b++ = 0;
        if (*p) lp_swap_add(p, a ? a : "", b ? b : "");
        if (!nl) break;
    }
    unlink(LP_SWAPJOB);
}

/* ---- boot-apply ---- */

static void unbind_lines(const char *file) {
    static char buf[LP_MAX * 900];
    char *p, *nl, d[MAX_PATH];
    if (read_file(file, buf, sizeof(buf)) <= 0) return;
    for (p = buf; *p; p = nl ? nl + 1 : p + strlen(p)) {
        nl = strchr(p, '\n');
        if (nl) *nl = 0;
        p[strcspn(p, "\t")] = 0;
        if (*p) {
            single_unbind(p);
            parent_of(p, d, sizeof(d));
            if (dir_farmed(d)) unfarm(d);
        }
        if (!nl) break;
    }
}

/* A commit cut off while it moved its outputs in: the row's key is "+" and the md5 of the output on its way ("-": none),
 * and the file there is that output, or none. */
static int moving_in(const lp_row *r, const char *md5) {
    return r->key[0] == '+' && (!is_file(r->output) || !strcmp(md5, r->key + 1));
}

/* Its job is still in the queue to finish it: work/<id>/plan lists the target and id has a job. A repair run from a
 * shell leaves none, so the boot queues a repair. */
static int commit_waits(const char *target) {
    static char buf[LP_MAX * 2400];
    char p[MAX_PATH], line[MAX_PATH + 2];
    struct dirent *e;
    DIR *d = opendir(LP_WORK);
    int hit = 0;
    snprintf(line, sizeof(line), "\n%s\t", target);
    while (d && !hit && (e = readdir(d))) {
        if (e->d_name[0] == '.') continue;
        snprintf(p, sizeof(p), "%s/%s/plan", LP_WORK, e->d_name);
        buf[0] = '\n';
        hit = read_file(p, buf + 1, sizeof(buf) - 1) > 0 && strstr(buf, line) && queue_has(e->d_name);
    }
    if (d) closedir(d);
    return hit;
}

/* The file under a row is still the one its output was built from, and the output is intact.
 * Needs lower_on() for /system targets. */
static int row_ok(const lp_row *r) {
    char md5[33], sv[MAX_PATH];
    stock_view(r->target, sv, sizeof(sv));
    if (!strcmp(r->stock, "-") ? path_exists(sv) : (md5_file_hex(sv, md5), strcmp(md5, r->stock) != 0)) {
        log_msg("livepatch: skip %s (target changed)", r->target);
        return 0;
    }
    md5_file_hex(r->output, md5);
    if (strcmp(md5, r->out_md5) && moving_in(r, md5) && commit_waits(r->target)) {
        log_msg("livepatch: skip %s (its job stopped while putting it in place)", r->target);
        return 0;
    }
    if (strcmp(md5, r->out_md5)) {
        lp_step ch[CHAIN_MAX];
        int c = chain_for(r->target, NULL, NULL, 1, ch, CHAIN_MAX);
        log_msg("livepatch: %s damaged", r->output);
        cache_drop_file(r->output);
        if (c) note_add(LP_DAMAGED, ch[c - 1].id);
        return 0;
    }
    return 1;
}

/* ---- step aside (`nemesis remount --bypass-livepatch`): farms are read-only, so a writer of
 * /system that asks for it gets the real directories ---- */

static char aside_buf[LP_MAX * (MAX_PATH + 1)];

static int aside_load(void) { return read_file(LP_ASIDE, aside_buf, sizeof(aside_buf)) > 0; }

static int line_in(const char *buf, const char *line) {
    size_t l = strlen(line);
    const char *p;
    for (p = buf; (p = strstr(p, line)); p += l)
        if ((p == buf || p[-1] == '\n') && p[l] == '\n') return 1;
    return 0;
}

static int aside_has(const char *dir) { return aside_load() && line_in(aside_buf, dir); }

int lp_aside_active(void) { return is_file(LP_ASIDE); }

static int aside_add(const char *line) {
    size_t o = strlen(aside_buf);
    if (line_in(aside_buf, line) || o + strlen(line) + 2 >= sizeof(aside_buf)) return 0;
    snprintf(aside_buf + o, sizeof(aside_buf) - o, "%s\n", line);
    return 1;
}

/* Takes every single-file bind and every farm down and lists each target or dir in LP_ASIDE;
 * a second call adds to the list. Binds first: one below a farm also sits on the farm's stock/ path. */
void lp_step_aside(const char *why) {
    static lp_row rows[LP_MAX];
    char d[MAX_PATH], sp[MAX_PATH];
    int i, n = lp_load(rows, LP_MAX), added = 0;
    if (!aside_load()) aside_buf[0] = 0;
    for (i = 0; i < n; i++) {
        if (!lp_mounted(rows[i].target) && !(under_farm(rows[i].target, sp, sizeof(sp)) && lp_mounted(sp))) continue;
        single_unbind(rows[i].target);
        added += aside_add(rows[i].target);
    }
    for (i = 0; i < n; i++) {
        parent_of(rows[i].target, d, sizeof(d));
        if (!dir_farmed(d)) continue;
        unfarm(d);
        added += aside_add(d);
    }
    /* a bind made before a farm over its folder was hidden by it and shows again now */
    for (i = 0; i < n; i++) lp_unbind(rows[i].target);
    if (added) {
        write_atomic(LP_ASIDE, aside_buf);
        log_msg("livepatch: stepped aside for %s", why);
    }
}

/* Rebuilds the farms and single binds lp_step_aside took down, from the real files as the writer
 * left them: a target the writer changed stays stock (row_ok). */
void lp_step_back(const char *why) {
    static lp_row rows[LP_MAX];
    static int ok[LP_MAX];
    char d[MAX_PATH];
    int i, n;
    if (!aside_load()) return;
    n = lp_load(rows, LP_MAX);
    lower_on();
    for (i = 0; i < n; i++) {
        parent_of(rows[i].target, d, sizeof(d));
        ok[i] = (line_in(aside_buf, d) || line_in(aside_buf, rows[i].target)) && row_ok(&rows[i]);
    }
    lower_off();
    for (i = 0; i < n; i++) {
        parent_of(rows[i].target, d, sizeof(d));
        if (line_in(aside_buf, d) && !dir_farmed(d) && farm_dir(d, rows, n, ok, NULL) != 0)
            log_msg("livepatch: farm over %s not rebuilt; the next boot tries again", d);
    }
    for (i = 0; i < n; i++) {
        parent_of(rows[i].target, d, sizeof(d));
        if (ok[i] && line_in(aside_buf, rows[i].target) && !dir_farmed(d) && !lp_mounted(rows[i].target))
            single_bind(&rows[i]);
    }
    unlink(LP_ASIDE);
    log_msg("livepatch: back after %s", why);
}

/* Why LivePatch is off: 0 it is on, 1 safe mode was turned on (stays until `safe off`), 2 Android failed to
 * start more than twice, 3 the framework restarted more than three times, or the unit kept restarting soon
 * after its start. 2 and 3 last for this boot only.
 * `safe off` answers 0 at once, though what was unmounted comes back at the next zygote start (lp_waits). */
static int lp_safe_state(void) {
    char buf[200], bid[64] = "", old[64] = "";
    int why = 0;
    if (path_exists(LP_SAFE)) return 1;
    if (read_file(LP_SAFEBOOT, buf, sizeof(buf)) <= 0 || sscanf(buf, "%63s %d", old, &why) != 2) return 0;
    if (read_file("/proc/sys/kernel/random/boot_id", bid, sizeof(bid)) <= 0) return 0;
    bid[strcspn(bid, "\n")] = 0;
    return !strcmp(old, bid) && (why == 2 || why == 3) ? why : 0;
}

/* Is what LivePatch puts in place off right now: in safe mode, and after `safe off` until the next zygote start.
 * boot-apply takes LP_SAFEBOOT away when it puts everything back. */
int lp_waits(void) {
    char buf[200], bid[64] = "", old[64] = "";
    if (path_exists(LP_SAFE)) return 1;
    if (read_file(LP_SAFEBOOT, buf, sizeof(buf)) <= 0 || sscanf(buf, "%63s", old) != 1) return 0;
    if (read_file("/proc/sys/kernel/random/boot_id", bid, sizeof(bid)) <= 0) return 0;
    bid[strcspn(bid, "\n")] = 0;
    return !strcmp(old, bid);
}

/* Does the installed package id change anything through LivePatch: files, patches or properties. */
int lp_uses(const char *id) {
    char p[MAX_PATH];
    snprintf(p, sizeof(p), "%s/%s/entries", LP_PKG, id);
    return is_file(p);
}

/* Runs as root from the app_process wrapper, before the zygote. Never fails the boot. */
static int lp_boot_apply(void) {
    static lp_row rows[LP_MAX];
    static int ok[LP_MAX];
    char buf[200], bid[64] = "", d[MAX_PATH], sp[MAX_PATH];
    boot_rec b;
    int zy, n, i, lk, safe;
    lp_dirs();
    if (read_file("/proc/sys/kernel/random/boot_id", bid, sizeof(bid)) <= 0) return 0;
    bid[strcspn(bid, "\n")] = 0;
    lk = db_lock(LP_BOOT_LOCK);
    lp_boot_read(&b);
    if (!strcmp(b.bid, bid)) b.zy++;
    else {
        snprintf(b.bid, sizeof(b.bid), "%s", bid);
        b.tries++;
        b.zy = 1;
        if (b.up == LP_ASKED) b.up = 0;
    }
    lp_boot_write(&b);
    db_unlock(lk);
    zy = b.zy;
    safe = lp_safe_state(); /* also when this boot began in it: Android up has cleared the counts since */
    if (!safe && b.tries > 2) safe = 2;
    if (!safe && (zy > 3 || b.quick >= LP_QUICK_MAX)) safe = 3;
    if (safe) {
        log_msg("livepatch: safe mode (%s), tries=%d zygote=%d quick=%d",
                safe == 1 ? "safe file" : safe == 2 ? "boot loop" : zy > 3 ? "framework restarts" : "restarts soon after start",
                b.tries, zy, b.quick);
        if (safe > 1) {
            snprintf(buf, sizeof(buf), "%s %d\n", bid, safe);
            write_atomic(LP_SAFEBOOT, buf);
        }
        lp_unmount_all();
        return 0;
    }
    unlink(LP_SAFEBOOT);
    lp_props_boot();
    /* A zygote restart before the job's swap ran: the table has the new outputs. */
    unbind_lines(LP_SWAPJOB);
    /* Farms stepped aside last boot are rebuilt below like the rest; this boot's writer keeps its dirs. */
    if (zy == 1) unlink(LP_ASIDE);
    n = lp_load(rows, LP_MAX);
    out_drop_lines(LP_SWAPWAIT, bid, rows, n);
    out_drop_lines(LP_SWAPJOB, bid, rows, n);
    lower_on();
    for (i = 0; i < n; i++) {
        const char *m = rows[i].target;
        int mt;
        ok[i] = 0;
        parent_of(rows[i].target, d, sizeof(d));
        if (dir_farmed(d)) continue; /* zygote restart: the farm has it */
        /* below a farmed dir the bind in use is on its stock/ path; one left on the target itself is hidden */
        if (under_farm(rows[i].target, sp, sizeof(sp))) m = sp;
        if ((mt = lp_mounted(m)) == 2) { /* a job replaced it since */
            single_unbind(rows[i].target);
            mt = lp_mounted(m);
        }
        if (mt) continue; /* zygote restart: already applied */
        if (aside_has(d) || aside_has(rows[i].target)) continue;
        if (!strcmp(rows[i].out_md5, rows[i].stock)) continue; /* a copy of stock (older versions kept those) */
        ok[i] = row_ok(&rows[i]);
    }
    lower_off();
    /* farms first (a dir with a new file), then single binds */
    for (i = 0; i < n; i++) {
        if (!ok[i] || strcmp(rows[i].stock, "-")) continue;
        parent_of(rows[i].target, d, sizeof(d));
        if (!dir_farmed(d)) farm_dir(d, rows, n, ok, NULL);
    }
    for (i = 0; i < n; i++) {
        if (!ok[i]) continue;
        parent_of(rows[i].target, d, sizeof(d));
        if (!dir_farmed(d)) single_bind(&rows[i]);
    }
    return 0;
}

/* ---- wrapper ---- */

static int is_wrapper(void) {
    char buf[sizeof(WRAPPER_TEXT) + 8];
    int n = read_file(WRAPPER, buf, sizeof(buf));
    return n > 0 && !strncmp(buf, "#!/system/bin/sh\n# NEMESIS LivePatch", 36);
}

int fsync_path(const char *path) {
    int fd = open(path, O_RDONLY), r;
    if (fd < 0) return -1;
    r = fsync(fd);
    close(fd);
    return r;
}

/* init's own environment (init.environ.rc: BOOTCLASSPATH, ANDROID_ROOT…) for what this process
 * lacks: a watchdog started from adb or the Manager may not have it, and the VM needs it. */
static void init_environ(void) {
    static char rc[8192];
    char *line, *save = NULL;
    if (read_file("/init.environ.rc", rc, sizeof(rc)) <= 0) return;
    for (line = strtok_r(rc, "\n", &save); line; line = strtok_r(NULL, "\n", &save)) {
        char name[64], value[4096];
        if (sscanf(line, " export %63s %4095s", name, value) == 2) setenv(name, value, 0);
    }
}

/* Runs `script` the way it will be run, through to Dalvik: the script, nemesis from it
 * (boot-apply --test), exec of .real, the linker and libraries, the VM starting `am`, which prints
 * its usage. 0 when both answers come back within WRAPPER_TEST_SEC; otherwise why says what's missing. */
static int wrapper_test(const char *script, char *why, size_t cap) {
    char out[4096];
    size_t used = 0;
    int p[2], st = 0, t, ended = 0;
    pid_t pid;
    if (pipe(p) != 0) {
        snprintf(why, cap, "pipe errno=%d", errno);
        return -1;
    }
    pid = fork();
    if (pid < 0) {
        snprintf(why, cap, "fork errno=%d", errno);
        close(p[0]);
        close(p[1]);
        return -1;
    }
    if (pid == 0) {
        char *argv[] = {(char *)script, (char *)"/system/bin", (char *)"com.android.commands.am.Am", NULL};
        setpgid(0, 0);
        close(p[0]);
        dup2(p[1], 1);
        dup2(p[1], 2);
        if (p[1] > 2) close(p[1]);
        init_environ();
        setenv("CLASSPATH", "/system/framework/am.jar", 1);
        setenv("NEMESIS_WRAPPER_TEST", "1", 1);
        unsetenv("NO_ADDR_COMPAT_LAYOUT_FIXUP"); /* .real's own re-exec through app_process is part of the run */
        execv(script, argv);
        _exit(127);
    }
    close(p[1]);
    fcntl(p[0], F_SETFL, O_NONBLOCK);
    for (t = 0; t <= WRAPPER_TEST_SEC * 10; t++) {
        char buf[512];
        ssize_t n;
        while ((n = read(p[0], buf, sizeof(buf))) > 0)
            if (used + 1 < sizeof(out)) {
                size_t take = (size_t)n < sizeof(out) - 1 - used ? (size_t)n : sizeof(out) - 1 - used;
                memcpy(out + used, buf, take);
                used += take;
            }
        if (ended) break; /* one last read after the exit */
        if (waitpid(pid, &st, WNOHANG) == pid) ended = 1;
        else usleep(100000);
    }
    close(p[0]);
    out[used] = 0;
    for (t = 0; out[t]; t++)
        if (out[t] == '\n' || out[t] == '\r') out[t] = ' '; /* one log line */
    if (!ended) {
        kill(-pid, SIGKILL);
        waitpid(pid, &st, 0);
        snprintf(why, cap, "no end in %d s", WRAPPER_TEST_SEC);
        return -1;
    }
    if (strstr(out, WRAPPER_TEST_OK) && strstr(out, "usage: am")) return 0;
    snprintf(why, cap, "%s (exit %d): %.120s", !strstr(out, WRAPPER_TEST_OK) ? "nemesis did not run from it"
             : "the VM did not start", WIFEXITED(st) ? WEXITSTATUS(st) : -WTERMSIG(st), out);
    return -1;
}

/* Idempotent. The first run keeps the real binary as app_process.real.
 * .real reaches storage (temp, fsync, rename, fsync dir) before the script replaces app_process:
 * a reset without sync must never leave the script in front of an empty or short .real (#120).
 * The script is run before it replaces app_process and again from there (wrapper_test): a chain
 * that cannot start the VM never waits for the next boot's zygote. */
int lp_wrapper_install(void) {
    char tmp[MAX_PATH], cur[sizeof(WRAPPER_TEXT) + 8];
    if (!path_exists(WRAPPER)) return -1;
    if (is_wrapper()) {
        int n = read_file(WRAPPER, cur, sizeof(cur));
        if (n == (int)sizeof(WRAPPER_TEXT) - 1 && !strcmp(cur, WRAPPER_TEXT)) return 0;
    } else if (stock_app_process(WRAPPER) || !is_file(WRAPPER_REAL)) {
        /* Stock app_process is the real binary: .real is always copied fresh from it, so an old,
         * empty or cut-off .real is never trusted. Another wrapper (HMG-API) with no .real yet
         * becomes the next link, as in 1.17. */
        struct stat st;
        snprintf(tmp, sizeof(tmp), "%s.nemesis-new", WRAPPER_REAL);
        if (stat(WRAPPER, &st) != 0 || copy_file(WRAPPER, tmp, st.st_mode & 0777) != 0 ||
            chown(tmp, 0, 2000) != 0 || fsync_path(tmp) != 0 || rename(tmp, WRAPPER_REAL) != 0 ||
            fsync_path("/system/bin") != 0) {
            log_msg("livepatch: cannot keep %s errno=%d", WRAPPER_REAL, errno);
            unlink(tmp);
            return -1;
        }
    } else {
        /* app_process is another tool's binary and .real is already there: replacing app_process
         * would delete that tool, and a modified .real would run something unknown. Leave both. */
        log_msg("livepatch: app_process was replaced by another tool (app_process.real %s), wrapper not installed",
                stock_app_process(WRAPPER_REAL) ? "is stock" : "is modified too");
        return -1;
    }
    if (!is_file(WRAPPER_REAL)) return -1;
    snprintf(tmp, sizeof(tmp), "%s.nemesis-new", WRAPPER);
    if (write_file(tmp, WRAPPER_TEXT, 0755) != 0 || chmod(tmp, 0755) != 0 ||
        chown(tmp, 0, 2000) != 0 || fsync_path(tmp) != 0) {
        log_msg("livepatch: wrapper write failed errno=%d", errno);
        unlink(tmp);
        return -1;
    }
    {
        char why[200];
        if (wrapper_test(tmp, why, sizeof(why)) != 0) {
            log_msg("livepatch: wrapper not installed, its test failed: %s", why);
            unlink(tmp);
            return -1;
        }
        if (rename(tmp, WRAPPER) != 0) {
            log_msg("livepatch: wrapper write failed errno=%d", errno);
            unlink(tmp);
            return -1;
        }
        fsync_path("/system/bin");
        if (wrapper_test(WRAPPER, why, sizeof(why)) != 0) {
            /* .real is what app_process was (stock, or the next wrapper): it goes back in front. */
            int back = rename(WRAPPER_REAL, WRAPPER) == 0;
            fsync_path("/system/bin");
            log_msg("livepatch: wrapper test failed in place: %s; %s", why,
                    back ? "app_process put back" : "app_process could not be put back");
            return -1;
        }
    }
    log_msg("livepatch: wrapper installed and tested");
    return 0;
}

/* The watchdog's part of an install or update: the first start of each NEMESIS version installs
 * (and tests) the wrapper, once. A failed test is not retried until the next version;
 * `nemesis livepatch wrapper` runs it again by hand. A reset mid-test leaves no mark, so it reruns. */
void lp_wrapper_first_start(void) {
    char v[32];
    if (read_file(LP_WRAPPER_DONE, v, sizeof(v)) > 0 && !strcmp(v, NEMESIS_VERSION "\n")) return;
    lp_wrapper_install();
    mkdir_p(LP_DIR, 0711);
    write_file(LP_WRAPPER_DONE, NEMESIS_VERSION "\n", 0644);
}

int lp_wrapper_remove(void) {
    if (!is_wrapper()) return 0;
    if (!is_file(WRAPPER_REAL)) return -1;
    lp_unmount_all();
    if (rename(WRAPPER_REAL, WRAPPER) != 0) return -1;
    log_msg("livepatch: wrapper removed");
    return 0;
}

/* ---- engine=dex ---- */

/* The SHA-1 signature of the dex inside an odex ("dey\n" header, dex offset at 8), as hex.
 * plain: a plain dex is taken too (the output of the dex step below, see build_target). */
static int dex_sig(const char *path, char out[41], int plain) {
    unsigned char h[40], d[32];
    unsigned off;
    int fd = open(path, O_RDONLY), i, ok = -1;
    if (fd < 0) return -1;
    if (read(fd, h, sizeof(h)) == (ssize_t)sizeof(h)) {
        d[0] = 0;
        if (plain && !memcmp(h, "dex\n", 4)) {
            memcpy(d, h, sizeof(d));
        } else if (!memcmp(h, "dey\n", 4)) {
            off = h[8] | h[9] << 8 | h[10] << 16 | (unsigned)h[11] << 24;
            if (lseek(fd, off, SEEK_SET) != (off_t)off || read(fd, d, sizeof(d)) != (ssize_t)sizeof(d)) d[0] = 0;
        }
        if (!memcmp(d, "dex\n", 4)) {
            for (i = 0; i < 20; i++) snprintf(out + 2 * i, 3, "%02x", d[12 + i]);
            ok = 0;
        }
    }
    close(fd);
    return ok;
}

static int odex_sig(const char *path, char out[41]) { return dex_sig(path, out, 0); }

static void put16(unsigned char *p, unsigned v) { p[0] = v; p[1] = v >> 8; }
static void put32(unsigned char *p, unsigned v) { p[0] = v; p[1] = v >> 8; p[2] = v >> 16; p[3] = v >> 24; }
static unsigned get32(const unsigned char *p) { return p[0] | p[1] << 8 | p[2] << 16 | (unsigned)p[3] << 24; }

static int adler_range(int fd, unsigned from, unsigned to, uLong *a) {
    static unsigned char buf[65536];
    if (lseek(fd, from, SEEK_SET) != (off_t)from) return -1;
    while (from < to) {
        ssize_t r = read(fd, buf, to - from < sizeof(buf) ? to - from : sizeof(buf));
        if (r <= 0) return -1;
        *a = adler32(*a, buf, (uInt)r);
        from += (unsigned)r;
    }
    return 0;
}

/* A cached dex or odex as it was written: the sizes in its headers fit the file and, with sums, the checksums match
 * its bytes (a power loss can leave a short or empty file behind its index line). sums only for what the porter and
 * dexopt wrote: a tool may edit an odex and leave them. 1 a plain dex, 2 an odex, 0 neither. */
static int dex_whole(const char *path, int sums) {
    unsigned char h[40], d[36];
    struct stat st;
    unsigned off = 0, len, dep, opt, end, sz;
    uLong a;
    int fd, r = 0;
    if (stat(path, &st) != 0 || st.st_size < 112 || st.st_size > 64 << 20 || (fd = open(path, O_RDONLY)) < 0) return 0;
    sz = (unsigned)st.st_size;
    if (read(fd, h, sizeof(h)) != (ssize_t)sizeof(h)) goto out;
    if (!memcmp(h, "dey\n", 4)) { /* dex, then deps and opt data, which dexopt checksums together */
        off = get32(h + 8);
        len = get32(h + 12);
        dep = get32(h + 16);
        opt = get32(h + 24);
        end = opt + get32(h + 28);
        a = adler32(0, Z_NULL, 0);
        if (off < 40 || len < 112 || off + len < off || off + len > dep || opt < dep || end < opt || end > sz ||
            (sums && (adler_range(fd, dep, end, &a) != 0 || a != get32(h + 36))))
            goto out;
        r = 2;
    } else if (!memcmp(h, "dex\n", 4)) {
        len = sz;
        r = 1;
    } else
        goto out;
    a = adler32(0, Z_NULL, 0);
    if (lseek(fd, off, SEEK_SET) != (off_t)off || read(fd, d, sizeof(d)) != (ssize_t)sizeof(d) || memcmp(d, "dex\n", 4) ||
        get32(d + 32) != len || (sums && (adler_range(fd, off + 12, off + len, &a) != 0 || a != get32(d + 8))))
        r = 0;
out:
    close(fd);
    return r;
}

/* A plain dex (the porter's output), or the dex inside an odex -> a zip holding it as classes.dex, stored, for dexopt. */
static int dex_to_zip(const char *dexp, const char *zip) {
    struct stat st;
    unsigned char *file = NULL, *dex, lh[30], cd[46], eo[22];
    unsigned crc, size;
    FILE *f = NULL;
    int fd, r = -1;
    static const char NAME[] = "classes.dex";
    if (stat(dexp, &st) != 0 || st.st_size < 112 || st.st_size > 64 << 20 || !(file = malloc(st.st_size))) goto out;
    if ((fd = open(dexp, O_RDONLY)) < 0) goto out;
    if (read(fd, file, st.st_size) != st.st_size) {
        close(fd);
        goto out;
    }
    close(fd);
    dex = file;
    size = (unsigned)st.st_size;
    if (!memcmp(file, "dey\n", 4)) {
        unsigned off = get32(file + 8), len = get32(file + 12);
        if (off > size || len < 112 || len > size - off) goto out;
        dex += off;
        size = len;
    }
    if (memcmp(dex, "dex\n", 4) || get32(dex + 32) != size) goto out;
    crc = crc32(0, dex, size);
    memset(lh, 0, sizeof(lh));
    put32(lh, 0x04034b50); put16(lh + 4, 10); put16(lh + 12, 0x21);
    put32(lh + 14, crc); put32(lh + 18, size); put32(lh + 22, size); put16(lh + 26, sizeof(NAME) - 1);
    memset(cd, 0, sizeof(cd));
    put32(cd, 0x02014b50); put16(cd + 4, 20); put16(cd + 6, 10); put16(cd + 14, 0x21);
    put32(cd + 16, crc); put32(cd + 20, size); put32(cd + 24, size); put16(cd + 28, sizeof(NAME) - 1);
    memset(eo, 0, sizeof(eo));
    put32(eo, 0x06054b50); put16(eo + 8, 1); put16(eo + 10, 1);
    put32(eo + 12, sizeof(cd) + sizeof(NAME) - 1); put32(eo + 16, sizeof(lh) + sizeof(NAME) - 1 + size);
    if (!(f = fopen(zip, "wb"))) goto out;
    if (fwrite(lh, sizeof(lh), 1, f) == 1 && fwrite(NAME, sizeof(NAME) - 1, 1, f) == 1 && fwrite(dex, size, 1, f) == 1 &&
        fwrite(cd, sizeof(cd), 1, f) == 1 && fwrite(NAME, sizeof(NAME) - 1, 1, f) == 1 && fwrite(eo, sizeof(eo), 1, f) == 1)
        r = 0;
    if (fclose(f) != 0) r = -1;
out:
    free(file);
    if (r) unlink(zip);
    return r;
}

#define BOOT_CP_DEFAULT                                                                                         \
    "/system/framework/core.jar:/system/framework/conscrypt.jar:/system/framework/okhttp.jar:"                  \
    "/system/framework/core-junit.jar:/system/framework/bouncycastle.jar:/system/framework/ext.jar:"            \
    "/system/framework/framework.jar:/system/framework/framework2.jar:/system/framework/telephony-common.jar:"  \
    "/system/framework/voip-common.jar:/system/framework/mms-common.jar:/system/framework/android.policy.jar:"  \
    "/system/framework/services.jar:/system/framework/apache-xml.jar:/system/framework/webviewchromium.jar:"    \
    "/system/framework/automotive.jar"

static const char *boot_cp(void) {
    const char *bcp = getenv("BOOTCLASSPATH");
    return bcp && bcp[0] ? bcp : BOOT_CP_DEFAULT;
}

/* One porter JVM per port worker ("porter.Main serve"), fed one request line per dex step of its target. */
static pid_t por_pid = -1;
static FILE *por_w, *por_r;
static char wtmp[MAX_PATH] = LP_TMP; /* the worker's own temp dir: step files, the dexopt zip */
/* MODE_REBUILD: what an uninstall had no room to build. Both bring nothing new: what a tool fails on stays stock. */
enum { MODE_INSTALL, MODE_UNINSTALL, MODE_REPAIR, MODE_REBUILD };
#define NOTHING_NEW(mode) ((mode) == MODE_UNINSTALL || (mode) == MODE_REBUILD)
#define NO_SPACE "no space" /* in the plan: why a target stays stock */
static int wk_mode; /* the worker's job */
static int wk_unsure; /* what it builds is for the user to accept first (Try Anyway) */
#define WK_UNSURE 3 /* its exit code then */

/* What this worker begins to do, one of says: for the job's line and time estimate (wk_parts). */
static int wk_step;
static void part_begin(const char *what) {
    char p[MAX_PATH], line[48];
    int i;
    for (i = 0; i < SAYS && strcmp(says[i].step, what); i++) {}
    if (i == SAYS) return;
    snprintf(p, sizeof(p), "%s/parts", wtmp);
    snprintf(line, sizeof(line), "%d %d %.2f\n", wk_step, i, mono_sec());
    append_file(p, line);
}

static int porter_start(const char *logf) {
    int in[2], out[2], fd;
    if (por_pid > 0) return 0;
    if (!is_file(LP_ENGINE "/porter.jar")) {
        fprintf(stderr, "LivePatch engine missing: reinstall NEMESIS\n");
        return -1;
    }
    mkdir_p(LP_DIR "/porter/dalvik-cache", 0700);
    mkdir_p(LP_NEW, 0700);
    if (pipe(in) != 0) return -1;
    if (pipe(out) != 0) {
        close(in[0]);
        close(in[1]);
        return -1;
    }
    por_pid = fork();
    if (por_pid < 0) return -1;
    if (por_pid == 0) {
        fd = open(logf, O_WRONLY | O_CREAT | O_APPEND, 0644);
        dup2(in[0], 0);
        dup2(out[1], 1);
        if (fd >= 0) dup2(fd, 2);
        for (fd = 3; fd < 256; fd++) close(fd);
        if (chdir(LP_DIR) != 0) {
            /* fd 2 is this worker's log by now, and dex_step() points there. */
            fprintf(stderr, "porter: cannot enter %s: %s\n", LP_DIR, strerror(errno));
            _exit(127);
        }
        setenv("ANDROID_DATA", LP_DIR "/porter", 1);
        setenv("ANDROID_ROOT", "/system", 1);
        setenv("BOOTCLASSPATH", boot_cp(), 1);
        setenv("PORTER_CACHE", LP_CACHE "/names", 1);
        setenv("PORTER_DEODEX", LP_CACHE "/deodex", 1);
        setenv("PORTER_NEW", LP_NEW, 1);
        /* a small start: the heap grows to what the port keeps (under 100 MB), not to 512 MB of garbage before
         * its first collection */
        execl("/system/bin/dalvikvm", "dalvikvm", "-Xms64m", "-Xmx512m", "-XX:HeapMinFree=16m", "-XX:HeapMaxFree=128m",
              "-cp", LP_ENGINE "/porter.jar", "porter.Main", "serve", "/system/framework", "/system/app", (char *)NULL);
        fprintf(stderr, "porter: cannot start dalvikvm: %s\n", strerror(errno));
        _exit(127);
    }
    close(in[0]);
    close(out[1]);
    signal(SIGPIPE, SIG_IGN);
    {
        char p[MAX_PATH], pid[16];
        snprintf(p, sizeof(p), "%s/porter.pid", wtmp); /* the job watches its memory (wk_grow) */
        snprintf(pid, sizeof(pid), "%d", (int)por_pid);
        write_file(p, pid, 0600);
    }
    por_w = fdopen(in[1], "w");
    por_r = fdopen(out[0], "r");
    return por_w && por_r ? 0 : -1;
}

/* Reports the JVM's status when the caller wants to know why it went, NULL when it does
 * not - a worker stopping its own porter at the end of a target is not a failure. */
static void porter_stop(int *status) {
    if (por_pid <= 0) return;
    if (por_w) fclose(por_w);
    if (por_r) fclose(por_r);
    por_w = por_r = NULL;
    waitpid(por_pid, status, 0);
    por_pid = -1;
}

/* What can keep dalvikvm from starting the porter and can be looked up: a damaged jar, or no room on /data for its
 * dex, which Dalvik unpacks and optimizes there first. Dalvik's own words are the same for both. 0 with the reason in
 * why, -1 when it is neither. */
static int porter_fault(char *why, size_t cap) {
    static const char CACHE[] = LP_DIR "/porter/dalvik-cache/data@nemesis@livepatch@engine@porter.jar@classes.dex";
    unsigned char *dex = malloc(16 * MB);
    struct statfs fs;
    struct stat st;
    long long need, room;
    size_t len = 0;
    int r, bad;
    if (!dex) return -1;
    errno = 0;
    r = zip_extract_bin(LP_ENGINE "/porter.jar", "classes.dex", dex, 16 * MB, &len);
    if (r == -2 || (r == -1 && errno && errno != EINVAL)) { /* no memory or a failed read (EINVAL: a damaged offset) */
        free(dex);
        return -1;
    }
    /* the checksum starts after itself; Dalvik takes versions 035 and 036 */
    bad = r != 0 || len < 112 || (memcmp(dex, "dex\n035", 8) && memcmp(dex, "dex\n036", 8)) || get32(dex + 32) != len ||
          adler32(adler32(0, Z_NULL, 0), dex + 12, (uInt)len - 12) != get32(dex + 8);
    free(dex);
    if (bad) {
        snprintf(why, cap, "LivePatch's porter.jar is damaged: reinstall NEMESIS from the USB package");
    } else {
        /* a whole optimized dex is there: room was not it */
        if (dex_whole(CACHE, 0) || statfs(LP_DIR, &fs) != 0) return -1;
        need = len + len / 6; /* optimized, 1.18.0's is 13% larger than its dex */
        room = (long long)fs.f_bavail * fs.f_bsize + (stat(CACHE, &st) == 0 ? st.st_blocks * 512LL : 0);
        if (room >= need) return -1;
        snprintf(why, cap, "/data is too full for LivePatch's porter (%.1f MB free, it needs %.1f): free up space, then retry",
                 (double)room / MB, (double)need / MB);
    }
    log_msg("livepatch: %s", why);
    return 0;
}

/* Sends one request; handles P (a part begins), H (cache hit), C (new cache file), N (rename), D (members differ) until
 * R. */
static int porter_port(const char *req, char *res, size_t rcap, char *detail, size_t dcap) {
    char line[2048];
    if (fputs(req, por_w) < 0 || fflush(por_w) != 0) goto dead;
    while (fgets(line, sizeof(line), por_r)) {
        char *a;
        line[strcspn(line, "\n")] = 0;
        a = strchr(line, ' ');
        if (!a) continue;
        *a++ = 0;
        if (!strcmp(line, "P")) part_begin(a);
        else if (!strcmp(line, "D")) wk_unsure = 1;
        else if (!strcmp(line, "H") || !strcmp(line, "C")) {
            char *f = strchr(a, ' ');
            if (!f) continue;
            *f++ = 0;
            if (line[0] == 'H') cache_touch(a, base_of(f), NULL);
            else cache_add(a, f, base_of(f), "-", 1, NULL);
        } else if (!strcmp(line, "N")) {
            size_t l = strlen(detail);
            snprintf(detail + l, dcap - l, "%s%s", l ? ", " : "renamed ", a);
        } else if (!strcmp(line, "R")) {
            snprintf(res, rcap, "%s", a);
            return strncmp(a, "ok", 2) ? -1 : 0;
        }
    }
dead:
    /* The JVM is the only thing that knows why it stopped answering. Report what it
     * did, not why - a non-zero exit can also be a heap reservation or an uncaught Java
     * exception, and only 127 is attributable, to the two _exit(127) sites above - unless
     * porter_fault() looks and finds the reason. The word after "fail" is read by dex_step():
     * "jvm" has it name the app and the job's log, "engine" shows the reason alone, and
     * "other" keeps its generic message, which is right for a clean stop. */
    {
        char why[200];
        int st = 0;
        porter_stop(&st);
        if (WIFSIGNALED(st))
            snprintf(res, rcap, "fail jvm stopped unexpectedly (signal %d)", WTERMSIG(st));
        else if (WEXITSTATUS(st) == 127)
            snprintf(res, rcap, "fail jvm could not start");
        else if (!WEXITSTATUS(st))
            snprintf(res, rcap, "fail other porter stopped");
        else if (porter_fault(why, sizeof(why)) == 0)
            snprintf(res, rcap, "fail engine %s", why);
        else
            snprintf(res, rcap, "fail jvm exited %d without answering", WEXITSTATUS(st));
    }
    return -1;
}

/* The jars of the shared libraries that the app of an odex target declares in its manifest. -1 when it cannot be read. */
static int app_libs(const char *target, char (*jar)[MAX_PATH], int cap) {
    static const char DIRP[] = "/system/etc/permissions";
    unsigned char *man = malloc(MB);
    char *xml = malloc(64 << 10), p[MAX_PATH], name[MAX_NAME], *e, *end, *a;
    struct dirent *de;
    size_t len = 0;
    int n = 0;
    DIR *d = NULL;
    snprintf(p, sizeof(p), "%.*s.apk", (int)strlen(target) - 5, target);
    if (man && xml && zip_extract_bin(p, "AndroidManifest.xml", man, MB, &len) == 0) d = opendir(DIRP);
    else if (is_file(p)) n = -1;
    while (d && (de = readdir(d))) {
        snprintf(p, sizeof(p), "%s/%s", DIRP, de->d_name);
        if (fnmatch("*.xml", de->d_name, 0) || read_file(p, xml, 64 << 10) <= 0) continue;
        for (e = xml; n < cap && (e = strstr(e, "<library")) && (end = strchr(e, '>')); e = end + 1) {
            *end = 0;
            if (!(a = strstr(e, "name=\"")) || sscanf(a + 6, "%127[^\"]", name) != 1 || !manifest_uses(man, len, name) ||
                !(a = strstr(e, "file=\"")) || sscanf(a + 6, "%255[^\"]", p) != 1 || strchr(p, '\'') || strlen(p) < 5 ||
                strstr(boot_cp(), p))
                continue;
            snprintf(jar[n++], MAX_PATH, "%s", p);
        }
    }
    if (d) closedir(d);
    free(man);
    free(xml);
    return n;
}

/* dexopt with libs (":<jar>" each) after the boot class path, and data as Android's /data. how: dexopt's flags. */
static int dexopt_with(const char *libs, const char *data, const char *in, const char *odex, const char *how,
                       const char *logf) {
    char cmd[16 * MAX_PATH];
    unlink(odex);
    if (snprintf(cmd, sizeof(cmd), "ANDROID_DATA='%s' BOOTCLASSPATH='%s%s' /system/bin/dexopt --preopt '%s' '%s' '%s' >> '%s' 2>&1",
                 data, boot_cp(), libs, in, odex, how, logf) >= (int)sizeof(cmd))
        return -1;
    return run_cmd(cmd);
}

/* Has the verifier judge the classes in list again, with every shared library the app declares loaded together, and
 * takes out those it accepts: dexopt does not load these libraries, so a class that uses one is turned down although
 * it works in the app. The odex made here is thrown away, as the app's must name the boot class path alone. A library
 * whose odex is beside its jar loads only right after the boot class path it was made with, so its dex is copied
 * into a jar of ours as it is and loaded from there, after the ones before it. -1 when a library did not load: what
 * is left then proves nothing. */
static int dex_retry(const char *app, char (*jar)[MAX_PATH], int n, const char *zip, const char *logf, char *list) {
    char data[MAX_PATH], odex[MAX_PATH], dir[MAX_PATH], p[2 * MAX_PATH], lib[MAX_PATH], libs[8 * MAX_PATH] = "", *c;
    const char *how;
    int i, r = 0;
    size_t l;
    if (n <= 0 || !list[0]) return 0;
    snprintf(data, sizeof(data), "%s/lib", wtmp); /* not Android's: a library's odex it finds stale there is emptied */
    snprintf(odex, sizeof(odex), "%s/%s.lib.odex", wtmp, app);
    rm_rf(data);
    for (i = 0; i < n && r == 0; i++) {
        snprintf(p, sizeof(p), "%.*sodex", (int)strlen(jar[i]) - 3, jar[i]);
        how = "v=a o=v m=y u=n";
        snprintf(lib, sizeof(lib), "%s", jar[i]);
        if (is_file(p)) { /* not optimized again: dexopt only takes it in */
            snprintf(lib, sizeof(lib), "%s/%d/%s", data, i, base_of(jar[i]));
            how = "v=n o=n m=y u=n";
            parent_of(lib, dir, sizeof(dir));
            if (mkdir_p(dir, 0700) != 0 || dex_to_zip(p, lib) != 0) r = -1;
        }
        l = snprintf(p, sizeof(p), "%s/dalvik-cache/", data);
        snprintf(p + l, sizeof(p) - l, "%s@classes.dex", lib + 1);
        for (c = p + l; *c; c++)
            if (*c == '/') *c = '@';
        parent_of(p, dir, sizeof(dir));
        if (r == 0 && mkdir_p(dir, 0700) == 0) dexopt_with(libs, data, lib, p, how, logf);
        l = strlen(libs);
        snprintf(libs + l, sizeof(libs) - l, ":%s", lib);
    }
    if (r != 0 || dexopt_with(libs, data, zip, odex, "v=a o=v m=y u=n", logf) != 0) r = -1;
    for (i = 0; i < n && r == 0; i++)
        if (!verify_loaded(odex, jar[i])) r = -1;
    if (r == 0 && verify_filter(odex, list, VERIFY_BAD | VERIFY_NONE) != 0) r = -1;
    unlink(odex);
    rm_rf(data);
    return r;
}

/* dexopt succeeds whatever Android's verifier says: a class it turns down is only left unmarked, and the app fails
 * once it uses it. 0 when the verifier accepts every class of odex but those it turns down in the factory app too. */
static int dex_verified(const char *id, const char *app, const char *target, const char *stock, const char *zip,
                        const char *odex, const char *logf) {
    char jar[LIBS_MAX][MAX_PATH], szip[MAX_PATH], line[700], cls[300], *list, *own = NULL, *c;
    int n = verify_rejected(odex, &list), libs, sure, rc = 0;
    if (n > 0 && !(own = malloc(strlen(list) + 1))) n = -1;
    if (n < 0) log_msg("livepatch: %s: cannot read what the verifier said", app);
    if (n <= 0) goto out;
    libs = app_libs(target, jar, LIBS_MAX);
    sure = dex_retry(app, jar, libs, zip, logf, list) == 0 && libs >= 0;
    if (!list[0]) goto out;
    /* those the factory app has unmarked as well: it is judged the same way. dexopt rewrites only the classes it
     * accepts, so the dex in the factory odex still has these as they were built. */
    strcpy(own, list);
    if (verify_filter(stock, own, VERIFY_BAD) != 0) sure = 0;
    else if (own[0]) {
        snprintf(szip, sizeof(szip), "%s/%s.stock.zip", wtmp, app);
        if (dex_to_zip(stock, szip) == 0) dex_retry(app, jar, libs, szip, logf, own);
        unlink(szip);
        verify_except(list, own);
        if (!list[0]) goto out;
    }
    append_file(logf, "Android's verifier rejects:\n");
    append_file(logf, list);
    snprintf(cls, sizeof(cls), "%.*s", (int)strcspn(list + 1, ";\n"), list + 1);
    for (c = cls; *c; c++)
        if (*c == '/') *c = '.';
    for (n = 0, c = list; *c; c++) n += *c == '\n';
    if (n > 1) snprintf(line, sizeof(line), "%s: Android's verifier rejects %s and %d more", app, cls, n - 1);
    else snprintf(line, sizeof(line), "%s: Android's verifier rejects %s", app, cls);
    if (!sure || NOTHING_NEW(wk_mode)) /* it was like this before */
        log_msg("livepatch: %s%s; kept", line, sure ? "" : ", but a library it may need did not load");
    else {
        fprintf(stderr, "%s, see livepatch-%s.log\n", line, id);
        rc = -1;
    }
out:
    free(list);
    free(own);
    return rc;
}

/* A plain dex -> odex, by dexopt, checked against stock's. */
static int dex_opt(const char *id, const char *app, const char *target, const char *stock, const char *dexp,
                   const char *odex, const char *logf) {
    char sig[41], zip[MAX_PATH], cmd[4 * MAX_PATH + 600];
    int rc;
    part_begin("optimizing");
    snprintf(zip, sizeof(zip), "%s/%s.zip", wtmp, app);
    if (dex_to_zip(dexp, zip) != 0) {
        fprintf(stderr, "%s: bad dex payload, see livepatch-%s.log\n", app, id);
        return -1;
    }
    unlink(odex);
    snprintf(cmd, sizeof(cmd), "BOOTCLASSPATH='%s' /system/bin/dexopt --preopt '%s' '%s' 'v=a o=v m=y u=n' >> '%s' 2>&1",
             boot_cp(), zip, odex, logf);
    rc = run_cmd(cmd);
    if (rc != 0 || odex_sig(odex, sig) != 0) {
        fprintf(stderr, "%s: optimizing failed, see livepatch-%s.log\n", app, id);
        rc = -1;
    } else
        rc = dex_verified(id, app, target, stock, zip, odex, logf);
    unlink(zip);
    if (rc != 0) unlink(odex);
    return rc;
}

/* What the chain starts from: the factory file, or the package file that replaces it. */
static const char *first_file(const lp_step *ch, const char *stockp) { return ch[0].kind == 0 ? ch[0].path : stockp; }

/* For a step's failure line, which the Manager puts after "Install failed: " and the like. by: "" for the job's own
 * package, else `"<its name>"` (a step of another package is built again in this job). below: the packages that
 * changed the file first, nearest first, `"A", "B"`. */
static void clash_names(const char *id, const lp_step *ch, int k, char *by, size_t bycap, char *below, size_t bcap) {
    size_t o = 0;
    int j, r;
    by[0] = below[0] = 0;
    if (strcmp(ch[k].id, id)) snprintf(by, bycap, "\"%s\"", ch[k].name);
    for (j = k - 1; j >= 0; j--) {
        r = snprintf(below + o, bcap - o, "%s\"%s\"", j == k - 1 ? "" : ", ", ch[j].name);
        if (r < 0 || (size_t)r >= bcap - o) break;
        o += (size_t)r;
    }
}

/* `Could not patch "F"`, or `"X" could not patch "F"`, then ` on top of "A", "B"` when packages changed it first. */
static void not_patched(char *out, size_t cap, const char *by, const char *f, const char *below) {
    snprintf(out, cap, "%s%s patch \"%s\"%s%s", by, by[0] ? " could not" : "Could not", f, below[0] ? " on top of " : "",
             below);
}

/* One dex step: in (an odex, or the plain dex of the dex step below) -> dexp, the plain dex, and when odex is set
 * that dex optimized into odex. Always ported on the unit (no per-build outputs ship). The apk stays stock. */
static int dex_step(const char *id, const lp_step *ch, int k, const char *target, const char *stockp, const char *in,
                    const char *dexp, const char *odex, const char *logf, char *detail, size_t dcap) {
    const lp_step *s = &ch[k];
    char sig[41], apk[MAX_PATH], req[16 * MAX_PATH + 600], res[600];
    size_t tl = strlen(target);
    if (tl < 6 || strcmp(target + tl - 5, ".odex") || dex_sig(in, sig, k > 0) != 0) {
        fprintf(stderr, "%s: engine=dex needs an odex target\n", s->app);
        return -1;
    }
    {
        char below[4 * MAX_NAME] = "-", bdir[MAX_PATH] = "-", uov[MAX_PATH], tpl[MAX_PATH], bpk[4 * MAX_PATH] = "-";
        int j;
        snprintf(apk, sizeof(apk), "%.*s.apk", (int)(tl - 5), target);
        unlink(dexp);
        if (k > 0) { /* every package below, nearest first: a conflict may come from any of them */
            size_t bl = 0, pl = 0;
            for (j = k - 1; j >= 0 && bl < sizeof(below) - 1 && pl < sizeof(bpk) - 1; j--) {
                bl += snprintf(below + bl, sizeof(below) - bl, "%s%s", j == k - 1 ? "" : "\x1f", ch[j].name);
                pl += snprintf(bpk + pl, sizeof(bpk) - pl, "%s%s", j == k - 1 ? "" : "\x1f", ch[j].path);
            }
            if (bl >= sizeof(below) - 1 || pl >= sizeof(bpk) - 1) snprintf(bpk, sizeof(bpk), "-"); /* cut: names only */
            snprintf(bdir, sizeof(bdir), "%s", ch[k - 1].dir);
        }
        /* the step's own package, not the job's: its overrides are what chain_key keys this step by, and a lower
         * step can be ported in another package's job */
        snprintf(uov, sizeof(uov), "%s/%s", LP_USER_OV, s->id);
        snprintf(tpl, sizeof(tpl), "%s/overrides/%s/%s", NEMESIS_LOGS, s->id, s->app);
        if (porter_start(logf) != 0) return -1;
        log_msg("livepatch: %s: porting %s (dex %s)", s->app, s->id, sig);
        snprintf(req, sizeof(req), "port\t%s\t%s\t%s\t%s\t%s\t%s\t%d\t%s\t%s\t0\t100\t%s/porter-%s-%s.json\t%s\t%s\t%d\t%d\n",
                 s->app, s->path, stockp, in, apk, dexp, k + 1, below, bdir, NEMESIS_LOGS, s->id, s->app, uov, bpk,
                 !strcmp(s->id, id), !strcmp(s->id, id) && wk_mode == MODE_INSTALL);
        if (porter_port(req, res, sizeof(res), detail, dcap) != 0 || !is_file(dexp)) {
            char *t = strchr(res, ' '), *msg = t ? strchr(t + 1, ' ') : NULL, *c, by[MAX_NAME + 4], who[4 * MAX_NAME + 64],
                 line[5 * MAX_NAME + MAX_PATH + 128];
            const char *f = base_of(target);
            int clash = msg && (!strncmp(t + 1, "chain ", 6) || !strncmp(t + 1, "clash ", 6)),
                ovr = msg && !strncmp(t + 1, "override ", 9),
                /* the factory file is not the one the patch was made for: a body no package below changed, or with
                 * nothing below, a class or member it lacks or already has, or references that differ */
                differs = ovr || (msg && k == 0 && !strncmp(t + 1, "other ", 6) &&
                                  (strstr(msg, " in target") || strstr(msg, ": no target class ") ||
                                   !strncmp(msg + 1, "refs differ: ", 13)));
            clash_names(id, ch, k, by, sizeof(by), who, sizeof(who));
            /* the job's last line is what the Manager shows: the reason goes after these */
            if (is_dir(tpl))
                fprintf(stderr, "%s: override templates for this build in %s (see https://github.com/xwtk/hmg_nemesis/wiki/LivePatch)\n", s->app, tpl);
            /* what it clashes on or differs in, for the package's maker */
            if (ovr) fprintf(stderr, "%s\n", msg + 1);
            else if (clash || differs) fprintf(stderr, "%s: %s\n", s->app, msg + 1);
            if (msg && !strncmp(t + 1, "chain Conflicts with ", 21) && strncmp(msg + 16, "a package below", 15) &&
                (c = strrchr(msg, ':')) && c > msg + 16) { /* the port found whose change it is */
                *c = 0;
                snprintf(who, sizeof(who), "\"%s\"", msg + 16);
            }
            not_patched(line, sizeof(line), by, f, who);
            if (msg && !strncmp(t + 1, "jvm ", 4))
                fprintf(stderr, "%s: the porter %s, see livepatch-%s.log\n", line, msg + 1, id);
            else if (clash && who[0] && by[0]) fprintf(stderr, "%s conflicts with %s in \"%s\"\n", by, who, f);
            else if (clash && who[0]) fprintf(stderr, "Conflicting changes in \"%s\" from %s\n", f, who);
            else if (differs) fprintf(stderr, "%s%s support this version of \"%s\"\n", by, by[0] ? " doesn't" : "Doesn't", f);
            else if (msg && strncmp(t + 1, "other", 5)) fprintf(stderr, "%s\n", msg + 1);
            else fprintf(stderr, "%s, see livepatch-%s.log\n", line, id);
            return -1;
        }
        {
            char *sh = res + 2, tmp[400];
            while (*sh == ' ') sh++;
            snprintf(tmp, sizeof(tmp), "%s%s%s", sh, detail[0] ? "; " : "", detail);
            snprintf(detail, dcap, "%s", tmp);
        }
    }
    /* no odex: the dex step above reads the plain dex */
    return odex ? dex_opt(id, s->app, target, first_file(ch, stockp), dexp, odex, logf) : 0;
}

/* The last non-empty line the tool wrote to the job log after byte offset off: the reason a patch step failed. */
static void log_reason(const char *logf, long off, char *out, size_t cap) {
    char line[300];
    FILE *f = fopen(logf, "r");
    out[0] = 0;
    if (!f) return;
    if (fseek(f, off, SEEK_SET) == 0)
        while (fgets(line, sizeof(line), f)) {
            line[strcspn(line, "\r\n")] = 0;
            if (line[0]) snprintf(out, cap, "%s", line);
        }
    fclose(f);
}

/* The cache kind of the chain's first k steps when their output is cached and cached_prefix may start from it, with
 * its key (80 bytes), version (16) and path; else NULL. */
static const char *prefix_hit(const lp_step *ch, int n, int k, const char *smd5, char *key, char *ver, char *hit) {
    const char *kind = ch[k - 1].kind == 2 ? "dex" : "out";
    if (k < n ? ch[k].kind != 2 : ch[k - 1].kind != 2) return NULL;
    chain_key(ch, k, smd5, key, 80, ver, 16);
    cpath(kind, key, hit, MAX_PATH);
    return is_file(hit) ? kind : NULL;
}

/* The longest cached prefix of the chain that a dex step follows, linked to <wtmp>/base: the packages below are not
 * ported again. Below a dex step that is its plain dex only (its odex would give the step above other text for the
 * code that package changed, and so other override keys), below an exec tool its output. The whole chain counts too
 * when it ends in a dex step and its plain dex is cached (as the lower part of a longer chain, whose top package is
 * being uninstalled): only the dexopt is left. A cached file that is not whole is dropped. Returns the prefix's
 * length (cur is then the base), 0 for none. */
static int cached_prefix(const lp_step *ch, int n, const char *smd5, char *cur, size_t cap) {
    char key[80], ver[16], hit[MAX_PATH], base[MAX_PATH];
    int k;
    snprintf(base, sizeof(base), "%s/base", wtmp);
    for (k = n; k > 0; k--) {
        const char *kind = prefix_hit(ch, n, k, smd5, key, ver, hit);
        if (!kind || !cache_touch(kind, key, NULL)) continue;
        if (kind[0] == 'd' ? dex_whole(hit, 1) != 1 : !dex_whole(hit, 0)) {
            log_msg("livepatch: dropped a damaged cache file (%s/%s)", kind, key);
            cache_forget(kind, key);
            continue;
        }
        unlink(base);
        if (link(hit, base) == 0 || copy_file(hit, base, 0600) == 0) {
            snprintf(cur, cap, "%s", base);
            return k;
        }
        unlink(base);
    }
    return 0;
}

/* Runs the chain on the stock file, or on its longest cached prefix, into out. */
static int build_target(const char *id, const char *target, const char *stockp, int is_new, const lp_step *ch, int n,
                        const char *smd5, int reuse, const char *out, const char *logf, char *detail, size_t dcap) {
    char cur[MAX_PATH], nxt[MAX_PATH], dx[MAX_PATH], dir[MAX_PATH], cmd[3 * MAX_PATH + 400], key0[80] = "", kv[16];
    const char *name = base_of(target);
    struct stat st;
    mode_t mode = 0644;
    int k, k0 = 0, rc, own = 0;
    long off;
    /* the inputs as the port begins: a dex is cached only while they still read the same */
    for (k = 0; k < n && !key0[0]; k++)
        if (ch[k].kind == 1 && ch[k].input[0]) chain_key(ch, n, smd5, key0, sizeof(key0), kv, sizeof(kv));
    snprintf(cur, sizeof(cur), "%s", is_new ? "" : stockp);
    if (!is_new && stat(stockp, &st) == 0) mode = st.st_mode & 0777;
    if (is_new && ch[0].kind == 0 && stat(ch[0].path, &st) == 0) mode = (st.st_mode & 0777) | 0444;
    if (reuse && (k0 = cached_prefix(ch, n, smd5, cur, sizeof(cur))) > 0) {
        log_msg("livepatch: %s: %d of %d steps from cache", target, k0, n);
        if (k0 == n) {
            wk_step = n - 1;
            snprintf(nxt, sizeof(nxt), "%s/step%d", wtmp, n - 1);
            if (dex_opt(id, ch[n - 1].app, target, first_file(ch, stockp), cur, nxt, logf) != 0) return -1;
            snprintf(cur, sizeof(cur), "%s", nxt);
            snprintf(detail, dcap, "from cache");
            own = 1;
        }
    }
    for (k = k0; k < n; k++) {
        const lp_step *s = &ch[k];
        wk_step = k;
        snprintf(nxt, sizeof(nxt), "%s/step%d", wtmp, k);
        if (s->kind == 0) {
            if (k) {
                if (ch[0].kind == 0) fprintf(stderr, "%s: %s already replaces it\n", name, ch[0].name);
                else fprintf(stderr, "%s: a replacement file must come first in the chain (%s changes it)\n", name, ch[0].name);
                return -1;
            }
            snprintf(cur, sizeof(cur), "%s", s->path);
            if (is_new && stat(s->path, &st) == 0) mode = (st.st_mode & 0777) | 0444;
            own = 0;
        } else if (!cur[0]) {
            fprintf(stderr, "%s: needs an existing file\n", name);
            return -1;
        } else if (s->kind == 1) {
            chmod(s->path, 0755);
            snprintf(cmd, sizeof(cmd), "cd '%s/tools' && export NEMESIS_PACKAGE='%s' PATH=/data/nemesis/bin:/sbin:/system/sbin:/system/bin:/system/xbin; '%s' %s '%s' '%s' >> '%s' 2>&1",
                     s->dir, s->id, s->path, s->args, cur, nxt, logf);
            if (stat(logf, &st) != 0) st.st_size = 0;
            off = (long)st.st_size;
            part_begin("patching");
            rc = run_cmd(cmd);
            if (rc == 10) continue; /* already patched: pass-through */
            if (rc != 0 || !is_file(nxt)) {
                char why[300], by[MAX_NAME + 4], who[4 * MAX_NAME + 64], line[5 * MAX_NAME + MAX_PATH + 128];
                log_reason(logf, off, why, sizeof(why));
                clash_names(id, ch, k, by, sizeof(by), who, sizeof(who));
                not_patched(line, sizeof(line), by, name, who);
                if (why[0]) fprintf(stderr, "%s: %s\n", line, why);
                else fprintf(stderr, "%s, see livepatch-%s.log\n", line, id);
                return -1;
            }
            snprintf(cur, sizeof(cur), "%s", nxt);
            own = 1;
        } else {
            /* a dex step above takes the plain dex: only the last one is optimized */
            int opt = k == n - 1 || ch[k + 1].kind != 2;
            char key[80], ver[16], kn[80];
            snprintf(dx, sizeof(dx), "%s/step%d.dex", wtmp, k);
            if (dex_step(id, ch, k, target, stockp, cur, dx, opt ? nxt : NULL, logf, detail, dcap) != 0)
                return -1;
            chain_key(ch, k + 1, smd5, key, sizeof(key), ver, sizeof(ver));
            fsync_path(dx); /* on storage before its index line */
            if (wk_unsure) {} /* found in the cache, it would go in unasked */
            else if (!key0[0] || (chain_key(ch, n, smd5, kn, sizeof(kn), kv, sizeof(kv)), !strcmp(kn, key0)))
                cache_add("dex", dx, key, ver, 0, NULL);
            else log_msg("livepatch: %s: a file in input= changed during the port; its dex is not cached", target);
            snprintf(cur, sizeof(cur), "%s", opt ? nxt : dx);
            own = 1;
        }
    }
    if (!own && !is_new && !strcmp(cur, stockp)) { /* every step passed it through: no output, stock stays */
        unlink(out); /* nor one an interrupted attempt left */
        log_msg("livepatch: %s unchanged, stays stock", target);
        snprintf(detail, dcap, "unchanged");
        return 0;
    }
    parent_of(out, dir, sizeof(dir));
    mkdir_p(dir, 0700);
    unlink(out);
    if (own ? rename(cur, out) != 0 : copy_file(cur, out, mode) != 0) {
        fprintf(stderr, "%s: cannot write the output (disk full?)\n", name);
        return -1;
    }
    chown(out, 0, 0);
    chmod(out, mode);
    /* on storage before the plan says done: a job resumed after a power cut takes the file as it finds it */
    if (fsync_path(out) != 0) {
        fprintf(stderr, "%s: cannot write the output (disk full?)\n", name);
        return -1;
    }
    return 0;
}

/* ---- staging pkg/<id> from the package root ---- */

/* Hard link, else copy. A destination that is already the same file is done: several [patch] sections can name
 * one pack dir, and copy_file onto its own source (O_TRUNC) would empty the package's files. */
static int link_or_copy(const char *s, const char *t, mode_t mode) {
    struct stat a, b;
    if (link(s, t) == 0) return 0;
    if (errno == EEXIST && stat(s, &a) == 0 && stat(t, &b) == 0 && a.st_ino == b.st_ino && a.st_dev == b.st_dev)
        return 0;
    return copy_file(s, t, mode);
}

static int link_tree(const char *src, const char *dst, const char *rel, char (*skip)[MAX_PATH], int ns) {
    DIR *d = opendir(src);
    struct dirent *e;
    int r = 0, i;
    if (!d) return -1;
    mkdir_p(dst, 0700);
    while ((e = readdir(d))) {
        char s[MAX_PATH], t[MAX_PATH], rr[MAX_PATH];
        struct stat st;
        int skipit = 0;
        if (!strcmp(e->d_name, ".") || !strcmp(e->d_name, "..")) continue;
        snprintf(s, sizeof(s), "%s/%s", src, e->d_name);
        snprintf(t, sizeof(t), "%s/%s", dst, e->d_name);
        snprintf(rr, sizeof(rr), "%s%s%s", rel, rel[0] ? "/" : "", e->d_name);
        for (i = 0; i < ns; i++)
            if (!strcmp(rr, skip[i])) skipit = 1;
        if (skipit || lstat(s, &st) != 0) continue;
        if (S_ISDIR(st.st_mode)) r |= link_tree(s, t, rr, skip, ns);
        else if (S_ISREG(st.st_mode)) {
            if (link_or_copy(s, t, st.st_mode & 07777) != 0) r = -1;
        } else if (S_ISLNK(st.st_mode)) {
            char lt[MAX_PATH];
            ssize_t l = readlink(s, lt, sizeof(lt) - 1);
            if (l > 0) {
                lt[l] = 0;
                symlink(lt, t);
            }
        }
    }
    closedir(d);
    return r;
}

static int link_one(const char *src, const char *dst) {
    char dir[MAX_PATH];
    struct stat st;
    parent_of(dst, dir, sizeof(dir));
    mkdir_p(dir, 0700);
    if (stat(src, &st) != 0) return -1;
    if (S_ISDIR(st.st_mode)) return link_tree(src, dst, "", NULL, 0);
    return link_or_copy(src, dst, st.st_mode & 07777) == 0 ? 0 : -1;
}

static int has_lp_sections(const ini_file *ini) {
    char sec[24];
    int k, f;
    for (k = 1; k < 100; k++)
        for (f = 0; f < 3; f++) {
            snprintf(sec, sizeof(sec), "%s.%d", f == 0 ? "file" : f == 1 ? "patch" : "prop", k);
            if (ini_has_section(ini, sec)) return 1;
        }
    return 0;
}

static int max_seq(const char *skip, int *mine) {
    DIR *d = opendir(LP_PKG);
    struct dirent *e;
    int mx = 0;
    *mine = 0;
    while (d && (e = readdir(d))) {
        char p[MAX_PATH];
        ini_file ini;
        const char *v;
        if (e->d_name[0] == '.') continue;
        snprintf(p, sizeof(p), "%s/%s/entries", LP_PKG, e->d_name);
        if (ini_load(&ini, p) != 0) continue;
        v = ini_get(&ini, "livepatch", "seq");
        if (v && atoi(v) > mx) mx = atoi(v);
        if (v && !strcmp(e->d_name, skip)) *mine = atoi(v);
        ini_free(&ini);
    }
    if (d) closedir(d);
    return mx;
}

/* Appends at *o; once full, *o stays at cap - 1 and nothing more is written. */
static void text_add(char *buf, size_t cap, size_t *o, const char *fmt, ...) {
    va_list ap;
    int r;
    if (*o >= cap - 1) return;
    va_start(ap, fmt);
    r = vsnprintf(buf + *o, cap - *o, fmt, ap);
    va_end(ap);
    *o = r < 0 || (size_t)r >= cap - *o ? cap - 1 : *o + (size_t)r;
}

/* work/<id>/pkg: entries (paths rewritten to tools/, files/, pack/) + hardlinked copies. */
static int stage_pkg(const char *id, const ini_file *ini, const char *name, const char *version, const char *root,
                     const char *pdir) {
    static char text[256 * 1024];
    static char skip[64][MAX_PATH];
    char sec[24], s[MAX_PATH], t[MAX_PATH];
    int k, f, i, ns = 0, mine, seq = max_seq(id, &mine) + 1;
    size_t o;
    if (opt_set(ini, "nemesis", "livepatch-first")) seq = 0; /* replacements under every other package (HMG-API) */
    else if (mine) seq = mine; /* an update keeps its place in the chains */
    rm_rf(pdir);
    mkdir_p(pdir, 0700);
    o = snprintf(text, sizeof(text), "[livepatch]\nid=%s\nseq=%d\nversion=%s\nname=%s\n", id, seq, version ? version : "",
                 name ? name : id);
    snprintf(skip[ns++], MAX_PATH, "scripts");
    snprintf(skip[ns++], MAX_PATH, "NEMESIS.data");
    for (k = 1; k < 100; k++)
        for (f = 0; f < 3; f++) {
            snprintf(sec, sizeof(sec), "%s.%d", f == 0 ? "file" : f == 1 ? "patch" : "prop", k);
            if (!ini_has_section(ini, sec)) continue;
            text_add(text, sizeof(text), &o, "\n[%s]\n", sec);
            if (f == 1) {
                const char *eng = ini_get(ini, sec, "engine");
                if (eng && !strcmp(eng, "dex") && !ini_get(ini, sec, "pack"))
                    text_add(text, sizeof(text), &o, "pack=pack/files/porter\n");
                if (eng && !strcmp(eng, "dex") && !ini_get(ini, sec, "pack") && ns < 64) {
                    snprintf(skip[ns++], MAX_PATH, "files/porter");
                    snprintf(s, sizeof(s), "%s/files/porter", root);
                    snprintf(t, sizeof(t), "%s/pack/files/porter", pdir);
                    if (is_dir(s)) link_one(s, t);
                }
            }
            for (i = 0; i < ini->n; i++) {
                const ini_kv *kv = &ini->items[i];
                const char *pre = NULL;
                if (strcmp(kv->section, sec)) continue;
                if (f == 0 && !strcmp(kv->key, "source")) pre = "files";
                else if (f == 1 && !strcmp(kv->key, "tool")) pre = "tools";
                else if (f == 1 && !strcmp(kv->key, "pack")) pre = "pack";
                if (f == 0 && !strcmp(kv->key, "create")) continue; /* dropped: new files come from the farm */
                if (!pre) {
                    text_add(text, sizeof(text), &o, "%s=%s\n", kv->key, kv->val);
                    continue;
                }
                if (!safe_rel(kv->val)) {
                    fprintf(stderr, "[%s]: %s= must be a path inside the package\n", sec, kv->key);
                    return -1;
                }
                text_add(text, sizeof(text), &o, "%s=%s/%s\n", kv->key, pre, kv->val);
                snprintf(s, sizeof(s), "%s/%s", root, kv->val);
                snprintf(t, sizeof(t), "%s/%s/%s", pdir, pre, kv->val);
                if (strcmp(pre, "tools") && link_one(s, t) != 0) {
                    fprintf(stderr, "[%s]: %s=%s is not in the package\n", sec, kv->key, kv->val);
                    return -1;
                }
                if (!strcmp(pre, "pack") && ns < 64) snprintf(skip[ns++], MAX_PATH, "%s", kv->val);
            }
            if (o >= sizeof(text) - 1) {
                fprintf(stderr, "LivePatch entries too large\n");
                return -1;
            }
        }
    snprintf(t, sizeof(t), "%s/tools", pdir);
    if (link_tree(root, t, "", skip, ns) != 0) {
        fprintf(stderr, "cannot copy the package's tools (disk full?)\n");
        return -1;
    }
    snprintf(t, sizeof(t), "%s/entries", pdir);
    if (write_atomic(t, text) != 0) {
        fprintf(stderr, "cannot write the LivePatch entries (disk full?)\n");
        return -1;
    }
    return 0;
}

/* ---- targets of a package ---- */


static int tgt_add(lp_tgt *v, int n, int cap, const char *t) {
    int i;
    for (i = 0; i < n; i++)
        if (!strcmp(v[i].t, t)) return n;
    if (n >= cap) return n;
    memset(&v[n], 0, sizeof(v[n]));
    snprintf(v[n].t, sizeof(v[n].t), "%s", t);
    return n + 1;
}

/* [file.N]/[patch.N] targets of ini, in the stock view (lower must be on for that). -1 on error.
 * quiet: a registered package's own list, where a target that is gone is just left out. */
static int ini_targets(const ini_file *ini, lp_tgt *v, int n, int cap, int quiet) {
    char sec[24], sv[MAX_PATH];
    int k, f;
    for (k = 1; k < 100; k++)
        for (f = 0; f < 2; f++) {
            const char *target, *star;
            int opt;
            snprintf(sec, sizeof(sec), "%s.%d", f ? "patch" : "file", k);
            if (!ini_has_section(ini, sec)) continue;
            target = ini_get(ini, sec, "target");
            opt = quiet || opt_set(ini, sec, "optional");
            if (!target || strncmp(target, "/system/", 8) || strstr(target, "..")) {
                if (quiet) continue;
                fprintf(stderr, "[%s]: target= must be a /system/... path\n", sec);
                return -1;
            }
            star = strchr(target, '*');
            if (star) {
                /* One wildcard path component, e.g. /system/onebin/x/featurexml.cfg for each x. */
                char dir[MAX_PATH], path[MAX_PATH], low[MAX_PATH];
                const char *ds = star, *rest = strchr(star, '/');
                DIR *d;
                struct dirent *e;
                int hit = 0;
                while (ds > target && ds[-1] != '/') ds--;
                snprintf(dir, sizeof(dir), "%.*s", (int)(ds - target), target);
                stock_view(dir, low, sizeof(low));
                if (strchr(rest ? rest : "", '*') || !(d = opendir(low))) {
                    if (!opt) {
                        fprintf(stderr, "[%s]: %s matches no file\n", sec, target);
                        return -1;
                    }
                    continue;
                }
                while ((e = readdir(d))) {
                    if (e->d_name[0] == '.') continue;
                    snprintf(path, sizeof(path), "%s%s%s", dir, e->d_name, rest ? rest : "");
                    stock_view(path, sv, sizeof(sv));
                    if (fnmatch(target, path, FNM_PATHNAME) || !is_file(sv)) continue;
                    hit = 1;
                    n = tgt_add(v, n, cap, path);
                }
                closedir(d);
                if (!hit && !opt) {
                    fprintf(stderr, "[%s]: %s matches no file\n", sec, target);
                    return -1;
                }
                continue;
            }
            stock_view(target, sv, sizeof(sv));
            if (!is_file(sv)) {
                if (opt) continue;
                if (f) {
                    fprintf(stderr, "[%s]: %s does not exist\n", sec, target);
                    return -1;
                }
                /* a [file.N] without a stock file: a new file */
            }
            n = tgt_add(v, n, cap, target);
        }
    return n;
}

/* ---- the job: plan, prepare, commit ---- */

static lp_plan plan[LP_MAX];
static int pn;

static void plan_path(const char *id, char *out, size_t cap) { snprintf(out, cap, "%s/%s/plan", LP_WORK, id); }

static void work_out(const char *id, const char *target, char *out, size_t cap) {
    snprintf(out, cap, "%s/%s%s", LP_WORK, id, target);
}

static void plan_load(const char *id) {
    static char buf[LP_MAX * 2400];
    char path[MAX_PATH], *p, *nl;
    pn = 0;
    plan_path(id, path, sizeof(path));
    if (read_file(path, buf, sizeof(buf)) <= 0) return;
    for (p = buf; *p && pn < LP_MAX; p = nl ? nl + 1 : p + strlen(p)) {
        char *f[9];
        int i;
        nl = strchr(p, '\n');
        if (nl) *nl = 0;
        f[0] = p;
        for (i = 1; i < 9 && f[i - 1]; i++) {
            f[i] = strchr(f[i - 1], '\t');
            if (f[i]) *f[i]++ = 0;
        }
        if (i == 9 && f[8]) {
            lp_plan *l = &plan[pn++];
            snprintf(l->target, sizeof(l->target), "%s", f[0]);
            snprintf(l->nkey, sizeof(l->nkey), "%s", f[1]);
            snprintf(l->okey, sizeof(l->okey), "%s", f[2]);
            snprintf(l->state, sizeof(l->state), "%s", f[3]);
            snprintf(l->nver, sizeof(l->nver), "%s", f[4]);
            snprintf(l->over, sizeof(l->over), "%s", f[5]);
            snprintf(l->stops, sizeof(l->stops), "%s", f[6]);
            snprintf(l->restart, sizeof(l->restart), "%s", f[7]);
            snprintf(l->detail, sizeof(l->detail), "%s", f[8]);
        }
        if (!nl) break;
    }
}

static int plan_err; /* the last save failed: the plan on storage is not the job's */

static int plan_save(const char *id) {
    static char buf[LP_MAX * 2400];
    char path[MAX_PATH];
    size_t o = 0;
    int i;
    buf[0] = 0;
    for (i = 0; i < pn; i++)
        o += snprintf(buf + o, sizeof(buf) - o, "%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\n", plan[i].target, plan[i].nkey,
                      plan[i].okey, plan[i].state, plan[i].nver, plan[i].over, plan[i].stops[0] ? plan[i].stops : "",
                      plan[i].restart, plan[i].detail);
    plan_path(id, path, sizeof(path));
    return plan_err = write_atomic(path, buf);
}

static void lp_tmp_wipe(void) {
    rm_contents(LP_TMP); /* not rm_rf: tmp may be a link into storage */
    mkdir_p(LP_TMP, 0700);
}

static void job_log(const char *id, char *out, size_t cap) {
    mkdir_p(NEMESIS_LOGS, 0755);
    snprintf(out, cap, "%s/livepatch-%s.log", NEMESIS_LOGS, id);
}

/* ---- port workers ----
 * Dalvik takes one lock for every allocation, so one porter VM keeps about one core busy whatever its threads do;
 * more VMs are what puts other cores to work, three of the unit's four. Each target ports in a worker process with its
 * own porter, temp dir and log, the longest port first. */
#define WK_MEM_MB 384    /* MemFree + Cached that one more worker needs */
#define WK_PORTER_MB 280 /* a porter's peak */
#define WK_NICE 10       /* Android's background priority: what plays or draws meanwhile comes first */

typedef struct {
    pid_t pid; /* 0: free, -1: failed, ended after the rest */
    int end;   /* a pipe that only the worker writes to, and never does: it closes as the worker ends */
    int pi, n;
    lp_tgt *g;
    off_t seen; /* how far its parts file is taken */
    char dir[MAX_PATH], log[MAX_PATH];
    lp_step ch[CHAIN_MAX];
} lp_worker;

static lp_worker wk[LP_WORKERS];
static int wk_on;                   /* the worker the job's line is about, -1: none yet */
static int ports_all, ports_done;   /* of the job */
static char line_was[128];          /* the job's line, and since when */
static double line_t0;
#define LINE_SEC 1.5                /* it stays this long: one that is true for a moment only is never seen */

static int wk_busy(void) {
    int i, n = 0;
    for (i = 0; i < LP_WORKERS; i++) n += wk[i].pid > 0;
    return n;
}

/* kB a running worker's porter may still take: a whole peak before it starts, none once it ended. */
static long wk_grow(const lp_worker *w) {
    char p[MAX_PATH], buf[2048], *s;
    long kb = WK_PORTER_MB * 1024L;
    snprintf(p, sizeof(p), "%s/porter.pid", w->dir);
    if (read_file(p, buf, 16) <= 0) return kb;
    snprintf(p, sizeof(p), "/proc/%d/status", atoi(buf));
    if (read_file(p, buf, sizeof(buf)) <= 0) return 0;
    if ((s = strstr(buf, "VmRSS:"))) kb -= atol(s + 6);
    return kb > 0 ? kb : 0;
}

/* Room for one more port of a target this size: memory for its porter and what the running ones may still take,
 * storage for its temp files and theirs. */
static int wk_room(long long size, int say) {
    char buf[2048], *p;
    long kb = 0, need = WK_MEM_MB * 1024L;
    long long disk = DATA_FLOOR + PORT_TEMP(size);
    int i;
    for (i = 0; i < LP_WORKERS; i++)
        if (wk[i].pid > 0) {
            need += wk_grow(&wk[i]);
            disk += PORT_TEMP(wk[i].g->size);
        }
    if (read_file("/proc/meminfo", buf, sizeof(buf)) <= 0) kb = need;
    if ((p = strstr(buf, "MemFree:"))) kb += atol(p + 8);
    if ((p = strstr(buf, "\nCached:"))) kb += atol(p + 8);
    if (kb >= need && data_free() >= disk) return 1;
    if (say) log_msg("livepatch: no room for another port yet (%ld MB memory, %lld MB storage free)", kb / 1024, data_free() / MB);
    return 0;
}

/* The job's line. Several apps are ported at once: it stays with one until that is done, then goes to the one that
 * takes longest, and counts them all: "Android Auto (2 of 5): matching names". */
static void wk_say(int mode) {
    char app[40], count[32] = "", line[128];
    const lp_tgt *g;
    int i, k, done = ports_done;
    if (mono_sec() - line_t0 < LINE_SEC) return;
    if (wk_on < 0 || wk[wk_on].pid <= 0 || !wk[wk_on].g->ports)
        for (wk_on = -1, i = 0; i < LP_WORKERS; i++)
            if (wk[i].pid > 0 && (wk_on < 0 || wk[i].g->work > wk[wk_on].g->work)) wk_on = i;
    if (wk_on < 0) return;
    for (i = 0; i < LP_WORKERS; i++)
        for (k = 0; wk[i].pid > 0 && k < wk[i].g->step; k++) done += wk[i].g->need[k][T_BUILD] > 0;
    g = wk[wk_on].g;
    app_label(g->t, app, sizeof(app));
    if (ports_all > 1 && g->ports) snprintf(count, sizeof(count), " (%d of %d)", done < ports_all ? done + 1 : done, ports_all);
    snprintf(line, sizeof(line), "%s%s%s: %s", NOTHING_NEW(mode) ? "Rebuilding " : "", app, count,
             says[g->say].step);
    if (!strcmp(line, line_was)) return;
    snprintf(line_was, sizeof(line_was), "%s", line);
    line_t0 = mono_sec();
    ui_say(line);
}

/* The job's line and bar. */
static void wk_show(int mode) {
    wk_say(mode);
    job_show();
}

static void tgt_need(lp_tgt *g, const lp_step *ch, int k, int n);

/* Takes what the workers said since the last look: each part ends the one before it. */
static void wk_parts(void) {
    char p[MAX_PATH], line[64];
    double t;
    int i, step, say;
    for (i = 0; i < LP_WORKERS; i++) {
        lp_worker *w = &wk[i];
        FILE *f;
        if (w->pid <= 0) continue;
        snprintf(p, sizeof(p), "%s/parts", w->dir);
        if (!(f = fopen(p, "r"))) continue;
        fseek(f, w->seen, SEEK_SET);
        while (fgets(line, sizeof(line), f) && strchr(line, '\n')) {
            w->seen += strlen(line);
            if (sscanf(line, "%d %d %lf", &step, &say, &t) != 3) continue;
            if (step < 0 || step >= CHAIN_MAX || say < 0 || say >= SAYS) continue;
            w->g->say = say;
            if (says[say].part < 0) continue;
            part_end(w->g, t);
            if (!w->g->need[step][says[say].part]) /* what it was to start from was no good */
                tgt_need(w->g, w->ch, step, w->n);
            w->g->step = step;
            w->g->part = says[say].part;
            w->g->t0 = t;
        }
        fclose(f);
    }
}

static void wk_die(int sig) {
    (void)sig;
    kill(0, SIGKILL); /* the worker's group: it, its porter, tools and dexopt */
}

/* Ports g, the job's ti-th target, by the chain in w->ch. Its log is in logs/ until it ends, so an interruption keeps
 * it; what it prints waits in its dir. */
static int wk_start(lp_worker *w, lp_tgt *g, int ti, const char *id, int mode, int pi) {
    char path[MAX_PATH], sv[MAX_PATH], out[MAX_PATH], detail[400] = "";
    pid_t pid, job = getpid();
    int fd, is_new, p[2];
    stock_view(g->t, sv, sizeof(sv));
    is_new = !is_file(sv);
    work_out(id, g->t, out, sizeof(out));
    snprintf(w->dir, sizeof(w->dir), "%s/t%d", LP_TMP, ti);
    snprintf(w->log, sizeof(w->log), "%s/livepatch-%s.t%d.log", NEMESIS_LOGS, id, ti);
    rm_rf(w->dir);
    unlink(w->log);
    if (mkdir_p(w->dir, 0700) != 0) return -1;
    w->pi = pi;
    if (pipe(p) != 0) return -1;
    fcntl(p[0], F_SETFD, FD_CLOEXEC);
    fcntl(p[1], F_SETFD, FD_CLOEXEC); /* its porter and tools do not hold it open */
    fflush(stdout);
    fflush(stderr);
    pid = fork();
    if (pid != 0) close(p[1]);
    if (pid < 0) {
        close(p[0]);
        return -1;
    }
    if (pid == 0) {
        int rc;
        setpgid(0, 0); /* its porter and dexopt go with it when another target fails */
        signal(SIGTERM, wk_die);
        prctl(PR_SET_PDEATHSIG, SIGTERM); /* and when the job dies (a shell's Ctrl-C) */
        if (getppid() != job) _exit(1);
        setpriority(PRIO_PROCESS, 0, WK_NICE); /* its porter, tools and dexopt inherit it */
        snprintf(path, sizeof(path), "%s/err", w->dir);
        if ((fd = open(path, O_WRONLY | O_CREAT | O_TRUNC, 0600)) >= 0) {
            dup2(fd, 2);
            close(fd);
        }
        snprintf(wtmp, sizeof(wtmp), "%s", w->dir);
        wk_mode = mode;
        rc = build_target(id, g->t, is_new ? "" : sv, is_new, w->ch, w->n, g->md5, mode != MODE_REPAIR, out, w->log, detail,
                          sizeof(detail));
        porter_stop(NULL);
        snprintf(path, sizeof(path), "%s/detail", w->dir);
        if (rc == 0) write_file(path, detail, 0600);
        _exit(rc ? 1 : wk_unsure ? WK_UNSURE : 0);
    }
    setpgid(pid, pid);
    w->pid = pid;
    w->end = p[0];
    w->g = g;
    w->seen = 0;
    g->t0 = mono_sec();
    g->say = g->ports > 0; /* a port begins by reading */
    return 0;
}

/* Waits for a worker to end, which is told at once: its slot; *ok when its target ported (2: the user has to be asked).
 * room >= 0: -1 once a target of that size has room beside the running ones. -2 when an uninstall came in behind this
 * one. What nobody tells is looked at by the clock: the bar moves with the time, what the workers say is in files, as
 * their porter and tools write there too, memory and storage get free silently, and an uninstall joins seldom. */
static int wk_wait(int mode, int *ok, long long room) {
    int rest = 0;
    for (;; rest = WK_LOOK_MS) {
        struct pollfd p[LP_WORKERS];
        int i, st;
        for (i = 0; i < LP_WORKERS; i++) {
            p[i].fd = wk[i].pid > 0 ? wk[i].end : -1;
            p[i].events = p[i].revents = 0;
        }
        poll(p, LP_WORKERS, rest);
        for (i = 0; i < LP_WORKERS; i++) {
            pid_t r;
            if (wk[i].pid <= 0) continue;
            while ((r = waitpid(wk[i].pid, &st, p[i].revents ? 0 : WNOHANG)) < 0 && errno == EINTR) {}
            if (r == 0) continue;
            *ok = r <= 0 || !WIFEXITED(st) ? 0 : WEXITSTATUS(st) == WK_UNSURE ? 2 : WEXITSTATUS(st) == 0;
            if (r > 0 && WIFSIGNALED(st)) { /* it could not say why, nor stop its porter */
                char p[MAX_PATH], line[MAX_PATH + 40];
                kill(-wk[i].pid, SIGKILL);
                snprintf(p, sizeof(p), "%s/err", wk[i].dir);
                snprintf(line, sizeof(line), "%s: port stopped (signal %d)\n", plan[wk[i].pi].target, WTERMSIG(st));
                append_file(p, line);
            }
            return i;
        }
        if (room >= 0 && wk_room(room, 0)) return -1;
        if (mode == MODE_UNINSTALL && uninstall_joined()) return -2;
        wk_parts();
        wk_show(mode);
    }
}

/* Appends file from to fd out and removes it. */
static void log_take(const char *from, int out) {
    char buf[8192];
    int in = open(from, O_RDONLY);
    ssize_t r;
    if (in < 0) return;
    while (out >= 0 && (r = read(in, buf, sizeof(buf))) > 0)
        if (write(out, buf, r) != r) break;
    close(in);
    unlink(from);
}

/* The logs of workers an interruption cut short go into the job's log, before it runs again or is discarded. */
static void log_leftovers(const char *id, const char *logf) {
    char pre[MAX_ID + 16], p[MAX_PATH];
    struct dirent *e;
    DIR *d = opendir(NEMESIS_LOGS);
    int fd = -1, l = snprintf(pre, sizeof(pre), "livepatch-%s.t", id);
    size_t n;
    while (d && (e = readdir(d))) {
        if (strncmp(e->d_name, pre, l)) continue;
        n = strspn(e->d_name + l, "0123456789");
        if (!n || strcmp(e->d_name + l + n, ".log")) continue;
        if (fd < 0 && (fd = open(logf, O_WRONLY | O_CREAT | O_APPEND, 0644)) < 0) break;
        snprintf(p, sizeof(p), "%s/%s", NEMESIS_LOGS, e->d_name);
        log_take(p, fd);
    }
    if (fd >= 0) close(fd);
    if (d) closedir(d);
}

/* A worker's log goes into the job's whole, one target's lines together, and what it printed into the job's
 * output. */
static void wk_end(lp_worker *w, const char *logf, char *detail, size_t dcap) {
    char path[MAX_PATH];
    int fd = open(logf, O_WRONLY | O_CREAT | O_APPEND, 0644);
    log_take(w->log, fd);
    if (fd >= 0) close(fd);
    snprintf(path, sizeof(path), "%s/err", w->dir);
    log_take(path, 2);
    snprintf(path, sizeof(path), "%s/detail", w->dir);
    if (detail && read_file(path, detail, dcap) < 0) detail[0] = 0;
    rm_rf(w->dir);
    close(w->end);
    w->pid = 0;
}

/* A file the chain names in input= changed while its tool ran: the output may be for either state. */
static int inputs_moved(const lp_worker *w, const char *nkey) {
    char key[80], ver[16];
    if (!w->g->inputs) return 0;
    chain_key(w->ch, w->n, w->g->md5, key, sizeof(key), ver, sizeof(ver));
    return strcmp(key, nkey) != 0;
}

/* What an uninstall or a rebuild could not build: the rest of the chain does not build on stock, so stock is mounted.
 * by: the package it failed on, NULL: there was no room (LP_MISSING). */
static void stays_stock(lp_plan *l, const char *by) {
    if (by) fprintf(stderr, "%s stays stock: %s failed on it\n", l->target, by);
    else fprintf(stderr, "%s stays stock: not enough space to build it\n", l->target);
    snprintf(l->nkey, sizeof(l->nkey), "-");
    snprintf(l->state, sizeof(l->state), "done");
    if (by) snprintf(l->detail, sizeof(l->detail), "failed on %s", l->target);
    else snprintf(l->detail, sizeof(l->detail), NO_SPACE);
}

/* A rebuild ends here: what it is for stays undone, and its job says why. */
static int no_space(const char *id, lp_plan *l) {
    fprintf(stderr, "not enough space for %s\n", base_of(l->target));
    snprintf(l->state, sizeof(l->state), "failed");
    plan_save(id);
    return -1;
}

/* A worker ended: the plan says how its target went. -1 stops the job. */
static int wk_done(int slot, int ok, int mode, const char *id, const char *logf) {
    lp_worker *w = &wk[slot];
    lp_plan *l = &plan[w->pi];
    char detail[400] = "";
    int k;
    wk_parts(); /* its last ones */
    if (ok) part_end(w->g, mono_sec());
    memset(w->g->need, 0, sizeof(w->g->need));
    ports_done += w->g->ports;
    if (slot == wk_on) wk_on = -1;
    if (ok && inputs_moved(w, l->nkey)) { /* neither kept nor cached under a key it may not match */
        wk_end(w, logf, NULL, 0);
        fprintf(stderr, "%s: a file in input= changed while it was built; run it again "
                "(if this comes back every time, its tool may write to its own input=)\n", l->target);
        snprintf(l->state, sizeof(l->state), "failed");
        plan_save(id);
        return -1;
    }
    if (!ok && !NOTHING_NEW(mode)) {
        snprintf(l->state, sizeof(l->state), "failed");
        plan_save(id);
        w->pid = -1; /* wk_kill ends it after the rest: its error is the job's last line */
        return -1;
    }
    wk_end(w, logf, detail, sizeof(detail));
    if (ok) {
        for (k = 0; detail[k]; k++)
            if (detail[k] == '\t' || detail[k] == '\n') detail[k] = ' ';
        snprintf(l->detail, sizeof(l->detail), "%s", detail);
        snprintf(l->state, sizeof(l->state), ok == 2 ? "unsure" : "done"); /* unsure: neither cached nor taken by a retry */
    } else {
        int full = data_free() < PORT_ROOM(w->g->size);
        if (full && mode == MODE_REBUILD) return no_space(id, l);
        stays_stock(l, full ? NULL : w->ch[w->n - 1].name);
    }
    plan_save(id);
    return 0;
}

/* Another target failed: the workers still running stop, porter and all, then the failed one ends. */
static void wk_kill(const char *logf) {
    int i;
    for (i = 0; i < LP_WORKERS; i++)
        if (wk[i].pid > 0) {
            kill(-wk[i].pid, SIGKILL);
            waitpid(wk[i].pid, NULL, 0);
            wk_end(&wk[i], logf, NULL, 0);
        }
    for (i = 0; i < LP_WORKERS; i++)
        if (wk[i].pid < 0) wk_end(&wk[i], logf, NULL, 0);
}

static int lp_again; /* ports left out for an uninstall that came in: prepare() has to run once more */

/* Built for nothing: the next uninstall takes a step of this chain off again. */
static int chain_leaves(const lp_step *ch, int n) {
    int k;
    for (k = 0; k < n; k++)
        if (uninstall_waits(ch[k].id)) return 1;
    return 0;
}

/* An uninstall came in: the ports it makes pointless stop, the others run on. */
static void wk_drop(const char *logf) {
    int i;
    for (i = 0; i < LP_WORKERS; i++) {
        if (wk[i].pid <= 0 || !chain_leaves(wk[i].ch, wk[i].n)) continue;
        kill(-wk[i].pid, SIGKILL);
        waitpid(wk[i].pid, NULL, 0);
        memset(wk[i].g->need, 0, sizeof(wk[i].g->need));
        snprintf(plan[wk[i].pi].state, sizeof(plan[0].state), "todo");
        log_msg("livepatch: %s: port stopped, the next uninstall changes it too", plan[wk[i].pi].target);
        wk_end(&wk[i], logf, NULL, 0);
        if (i == wk_on) wk_on = -1;
        lp_again = 1;
    }
}

static int name_char(char c) { return c == '_' || c == '$' || isalnum((unsigned char)c); }

/* How many different members "Lclass;->name" a delta uses whose class or own name has three letters at most, as
 * obfuscated ones do. Platform classes do not count. */
static int short_names(const char *b, size_t n) {
    static unsigned seen[4096];
    const char *p = b, *end = b + n;
    int hits = 0;
    memset(seen, 0, sizeof(seen));
    while (hits < 3000 && (p = memchr(p, ';', end - p))) {
        const char *cls = p, *last, *name = p + 3, *e = name;
        unsigned h = 5381, k;
        if (end - p++ < 4 || cls[1] != '-' || cls[2] != '>') continue;
        for (last = cls; last > b && name_char(last[-1]); last--) {}
        for (cls = last; cls > b && (name_char(cls[-1]) || cls[-1] == '/'); cls--) {}
        if (last == cls) last++; /* no package: the L is not part of the name */
        while (e < end && name_char(*e)) e++;
        if (name - 3 - last > 3 && e - name > 3) continue;
        if (!strncmp(cls, "Ljava/", 6) || !strncmp(cls, "Landroid/", 9)) continue;
        for (; cls < e; cls++) h = h * 33 + (unsigned char)*cls;
        h += !h;
        for (k = h % 4096; seen[k] && seen[k] != h; k = (k + 1) % 4096) {}
        if (!seen[k]) hits++;
        seen[k] = h;
    }
    return hits;
}

/* How many obfuscated names a dex step's patch uses: those have to be told apart by what they do. */
static int step_names(const lp_step *s) {
    char p[MAX_PATH], *b;
    long long len;
    int l, n = 0;
    if (snprintf(p, sizeof(p), "%s/delta/%s.delta", s->path, s->app) >= (int)sizeof(p)) return 0;
    len = file_size(p);
    if (len <= 0 || len > 16 * MB || !(b = malloc(len + 1))) return 0;
    if ((l = read_file(p, b, len + 1)) > 0) n = short_names(b, l);
    free(b);
    return n;
}

/* Fills in g->need for the steps k to n - 1 of its chain and counts its ports in. What this unit did before is in the
 * cache: the app as it was read, and under its checksum the names that an installed patch uses. */
static void tgt_need(lp_tgt *g, const lp_step *ch, int k, int n) {
    char p[MAX_PATH];
    double mb = g->size / (double)MB, mb1 = mb < 1 ? 1 : mb, names;
    lp_step old;
    int seen, cached, i;
    ports_all -= g->ports;
    g->work = g->ports = 0;
    snprintf(p, sizeof(p), "%s/deodex/%s.dex", LP_CACHE, g->md5);
    seen = cached = is_file(p);
    if (k == n) { /* the whole chain is in the cache */
        g->need[n - 1][T_OPT] = COST_OPT * mb1;
        g->ports = 1;
    }
    for (; k < n; k++) {
        if (ch[k].kind == 1) g->need[k][T_TOOL] = COST_TOOL * mb1;
        if (ch[k].kind != 2) continue;
        g->ports++;
        g->need[k][T_READ] = COST_READ * mb / (cached ? AGAIN_READ : 1);
        cached = 1;
        names = COST_NAME * (step_names(&ch[k]) + NAMES_MB * mb);
        snprintf(p, sizeof(p), "%s/%s", LP_PKG, ch[k].id);
        g->need[k][T_NAMES] = names / (seen && step_in(p, g->t, &old) == 0 && old.kind == 2 ? AGAIN_NAMES : 1);
        g->need[k][T_BUILD] = COST_BUILD * mb;
        if (k == n - 1 || ch[k + 1].kind != 2) g->need[k][T_OPT] = COST_OPT * mb1;
    }
    ports_all += g->ports;
    for (k = 0; k < n; k++)
        for (i = 0; i < T_KINDS; i++) g->work += g->need[k][i];
}

/* The steps target t has after this job. staged: the new package, which takes the place of the installed one. */
static int job_chain(const char *t, const char *id, const char *staged, int mode, lp_step *ch) {
    return chain_for(t, mode == MODE_REPAIR || mode == MODE_REBUILD ? NULL : id, staged, 0, ch, CHAIN_MAX);
}

static lp_plan *plan_line(const char *t) {
    int j;
    for (j = 0; j < pn; j++)
        if (!strcmp(plan[j].target, t)) return &plan[j];
    return NULL;
}

/* A plan line left for t by an interrupted attempt is set aside, with its output: this job leaves t as it is. Lines
 * keep their places, as a running port's worker points at its own. */
static void plan_drop(const char *id, const char *t) {
    char wo[MAX_PATH];
    lp_plan *l = plan_line(t);
    if (!l || !strcmp(l->state, "kept")) return;
    work_out(id, t, wo, sizeof(wo));
    unlink(wo);
    snprintf(l->state, sizeof(l->state), "kept");
    plan_save(id);
}

/* A row's output is still what it was committed with, not a copy of stock (older versions kept those), and the file
 * the system shows at its target: its bind, or its farm's link, is this output's inode. Anything else is rebuilt,
 * which also puts it in use. A damaged one goes from the cache too, as at boot. */
static int out_intact(const lp_row *r) {
    char m[33];
    if (!strcmp(r->out_md5, r->stock)) return 0;
    md5_file_hex(r->output, m);
    if (strcmp(m, r->out_md5) && moving_in(r, m)) {
        log_msg("livepatch: %s rebuilt (its job stopped while putting it in place)", r->target);
        return 0;
    }
    if (strcmp(m, r->out_md5)) {
        log_msg("livepatch: %s damaged", r->output);
        cache_drop_file(r->output);
        return 0;
    }
    if (same_file(r->target, r->output)) return 1;
    log_msg("livepatch: %s not in use, rebuilt", r->target);
    return 0;
}

/* What becomes of a target: the first of these that holds. One that turns out not to when the target's turn comes (a
 * damaged file) gives way to the next that does. */
enum {
    ACT_KEEP,  /* the job does not change it */
    ACT_STOCK, /* it is stock and stays so: the cache knows that these steps change nothing in it */
    ACT_DONE,  /* ported before an interruption */
    ACT_DROP,  /* no package changes it any more */
    ACT_PASS,  /* as ACT_STOCK, but it has an output now */
    ACT_CACHE, /* its output is in the cache */
    ACT_PORT
};

typedef struct {
    const char *id, *staged; /* the new package, staged */
    int mode, keep;          /* a repair by the keys: every tool of the package names its inputs */
    const lp_row *rows;
    int nr;
} lp_job;

/* Decides what becomes of g, not before from in the list above, by its keys and by which files are there. Whole outputs
 * are read only at its turn, when the first ports already run. A rebuild is for what has no output: a target that is
 * known to stay stock is not what it looks for. */
static void decide(const lp_job *jb, lp_tgt *g, int from) {
    static lp_step och[CHAIN_MAX], nch[CHAIN_MAX];
    char pass[MAX_PATH], out[MAX_PATH], wo[MAX_PATH], p[MAX_PATH], key[80], ver[16];
    const lp_plan *was = plan_line(g->t);
    lp_plan *l = &g->l;
    int on = chain_for(g->t, NULL, NULL, 1, och, CHAIN_MAX), nn = job_chain(g->t, jb->id, jb->staged, jb->mode, nch), k, known;
    if (!g->md5[0]) {
        stock_view(g->t, p, sizeof(p));
        if (!is_file(p)) snprintf(g->md5, sizeof(g->md5), "-");
        else md5_file_hex(p, g->md5);
    }
    for (g->row = NULL, k = 0; k < jb->nr; k++)
        if (!strcmp(jb->rows[k].target, g->t)) g->row = &jb->rows[k];
    memset(l, 0, sizeof(*l));
    snprintf(l->target, sizeof(l->target), "%s", g->t);
    snprintf(l->state, sizeof(l->state), "todo");
    chain_key(nch, nn, g->md5, l->nkey, sizeof(l->nkey), l->nver, sizeof(l->nver));
    /* The output in place counts by the key it was built with: the packs on the unit may have changed under it
     * since. One from before that key was kept matches nothing, so it is ported again and not cached. */
    if (!g->row || !g->row->stock[0]) on = 0, snprintf(l->okey, sizeof(l->okey), "-");
    else if (!g->row->key[0] || g->row->key[0] == '+') snprintf(l->okey, sizeof(l->okey), "old");
    else snprintf(l->okey, sizeof(l->okey), "%s.%s", g->row->stock, g->row->key);
    chain_ver(och, on, l->over, sizeof(l->over));
    for (k = 0; k < on; k++) {
        union_list(l->stops, sizeof(l->stops), och[k].stop);
        union_list(l->restart, sizeof(l->restart), och[k].restart);
    }
    for (g->inputs = 0, k = 0; k < nn; k++) {
        union_list(l->stops, sizeof(l->stops), nch[k].stop);
        union_list(l->restart, sizeof(l->restart), nch[k].restart);
        g->inputs |= nch[k].kind == 1 && nch[k].input[0];
    }
    g->named = jb->keep && chain_named(nch, nn);
    known = g->named || jb->mode == MODE_REBUILD;
    g->dex = nn && nch[nn - 1].kind == 2;
    cpath("pass", l->nkey, pass, sizeof(pass));
    cpath("out", l->nkey, out, sizeof(out));
    work_out(jb->id, g->t, wo, sizeof(wo));
    if (from <= ACT_KEEP && !strcmp(l->nkey, l->okey) && (jb->mode != MODE_REPAIR || g->named)) g->act = ACT_KEEP;
    else if (from <= ACT_STOCK && known && !strcmp(l->okey, "-") && is_file(pass) && !swap_wait(g->t, 0))
        g->act = ACT_STOCK;
    else if (from <= ACT_DONE && was && !strcmp(was->nkey, l->nkey) && !strcmp(was->state, "done") && (!nn || is_file(wo)))
        g->act = ACT_DONE;
    else if (!nn) g->act = ACT_DROP;
    else if (from <= ACT_PASS && known && is_file(pass)) g->act = ACT_PASS;
    else if (from <= ACT_CACHE && (jb->mode != MODE_REPAIR || g->named) && is_file(out)) g->act = ACT_CACHE;
    else {
        g->act = ACT_PORT;
        for (k = jb->mode == MODE_REPAIR ? 0 : nn; k > 0 && !prefix_hit(nch, nn, k, g->md5, key, ver, p); k--) {}
        memset(g->need, 0, sizeof(g->need));
        tgt_need(g, nch, k, nn);
    }
}

/* The cached output of g's key as wo, its output in this job. Not when its bytes are not the ones it was committed with;
 * a repair takes only one whose md5 was recorded. */
static int cache_take(const lp_tgt *g, const char *wo) {
    char hit[MAX_PATH], dir[MAX_PATH], rec[33] = "", m[33];
    size_t tl = strlen(g->t);
    int bad;
    cpath("out", g->l.nkey, hit, sizeof(hit));
    if (!is_file(hit)) return 0; /* a port of this job may have pushed it out */
    bad = tl > 5 && !strcmp(g->t + tl - 5, ".odex") && !dex_whole(hit, g->dex);
    if (!bad && !cache_touch("out", g->l.nkey, rec)) return 0;
    if (bad || (rec[0] && (md5_file_hex(hit, m), strcmp(m, rec)))) {
        log_msg("livepatch: dropped a damaged cache file (out/%s)", g->l.nkey);
        cache_forget("out", g->l.nkey);
        return 0;
    }
    if (g->named && !rec[0]) return 0;
    parent_of(wo, dir, sizeof(dir));
    mkdir_p(dir, 0700);
    unlink(wo);
    /* a copy reaches storage before the plan says done, like a port */
    return link(hit, wo) == 0 || (copy_file(hit, wo, 0) == 0 && fsync_path(wo) == 0);
}

/* Carries out what was decided for g, up to a port: 0 when it needs one, *pi is its plan line then. */
static int settle(const lp_job *jb, lp_tgt *g, int *pi) {
    char wo[MAX_PATH];
    lp_plan *l = NULL;
    int first;
    work_out(jb->id, g->t, wo, sizeof(wo));
    for (;; decide(jb, g, g->act + 1)) {
        if (g->act == ACT_DONE) return 1;
        if (g->act < ACT_DONE) {
            if (g->act == ACT_KEEP ? g->named && g->row && !out_intact(g->row) : !cache_touch("pass", g->l.nkey, NULL)) continue;
            if (g->named)
                log_msg("livepatch: %s %s", g->t,
                        g->act == ACT_KEEP ? "kept: same key, output intact" : "stays stock: same key as before");
            plan_drop(jb->id, g->t);
            return 1;
        }
        if ((first = !l) && !(l = plan_line(g->t))) {
            if (pn >= LP_MAX) return 1;
            l = &plan[pn++];
        }
        *l = g->l;
        if (first) plan_save(jb->id);
        *pi = l - plan;
        if (g->act == ACT_PORT) return 0;
        if (g->act == ACT_PASS) { /* the commit drops the row */
            if (!cache_touch("pass", l->nkey, NULL)) continue;
            unlink(wo);
            log_msg("livepatch: %s stays stock (known)", g->t);
            snprintf(l->detail, sizeof(l->detail), "unchanged");
        } else if (g->act == ACT_CACHE) {
            if (!cache_take(g, wo)) continue;
            log_msg("livepatch: %s from cache", g->t);
            snprintf(l->detail, sizeof(l->detail), "from cache");
        }
        snprintf(l->state, sizeof(l->state), "done");
        plan_save(jb->id);
        return 1;
    }
}

/* Room for a port of a target this size: the cache makes way, what was not used for longest first. Not an output that
 * this job takes from it, nor one in use, which would free nothing. 0: there is none. */
static int cache_room(long long size) {
    char p[MAX_PATH];
    struct stat st;
    int i, k, old = 0, lk, n = 0;
    if (data_free() >= PORT_ROOM(size)) return 1;
    lk = idx_lock();
    idx_load();
    while (old >= 0 && data_free() < PORT_ROOM(size)) {
        for (old = -1, i = 0; i < cn; i++) {
            if (!cidx[i].bytes || (old >= 0 && cidx[i].hit >= cidx[old].hit)) continue;
            cpath(cidx[i].kind, cidx[i].name, p, sizeof(p));
            if (stat(p, &st) == 0 && st.st_nlink > 1) continue;
            for (k = 0; k < eta_n && strcmp(cidx[i].name, eta_tg[k].l.nkey); k++) {}
            if (k == eta_n) old = i;
        }
        if (old < 0) break;
        idx_drop(old);
        n++;
    }
    idx_save();
    idx_unlock(lk);
    log_msg("livepatch: storage low, %d files of the cache made way, %lld MB free", n, data_free() / MB);
    return data_free() >= PORT_ROOM(size);
}

/* The targets of a registered package: those with an output, and those without one (they came out as stock), which this
 * job may change. */
static int pkg_targets(const char *dir, const lp_row *rows, int nr, lp_tgt *tg, int nt) {
    char f[MAX_PATH];
    ini_file e;
    lp_step s;
    int i, k;
    if (!is_dir(dir)) return nt;
    for (i = 0; i < nr; i++)
        if (step_in(dir, rows[i].target, &s) == 0) nt = tgt_add(tg, nt, LP_MAX, rows[i].target);
    snprintf(f, sizeof(f), "%s/entries", dir);
    if (ini_load(&e, f) != 0) return nt;
    if ((k = ini_targets(&e, tg, nt, LP_MAX, 1)) > nt) nt = k;
    ini_free(&e);
    return nt;
}

/* Ports every target the job changes into work/<id>/, nothing mounted, after preinstall/preuninstall.
 * Install: ini is the new package. Uninstall: ini NULL. Repair: every output rebuilt from stock, no cache; for a
 * package that names its inputs (unless all), on files whose every tool is from such a package, only those whose key
 * changed or whose output is damaged, and a cached output only when its bytes are the ones recorded for it. Rebuild:
 * the targets of the package that have no output, as the uninstall that left them out would have built them. */
static int prepare(const char *id, const ini_file *ini, const char *name, const char *version, const char *stage, int mode,
                   int all) {
    static lp_row rows[LP_MAX];
    static lp_tgt tg[LP_MAX];
    char oldp[MAX_PATH], sdir[MAX_PATH], wdir[MAX_PATH], logf[MAX_PATH], sv[MAX_PATH];
    int has_new = ini && has_lp_sections(ini), nr, nt = 0, i, j, k, rc = 0, oi, ord[LP_MAX], ok, s, pi, ran = 0;
    const char *with;
    lp_job jb = {id, has_new && mode == MODE_INSTALL ? sdir : NULL, mode, 0, rows, 0};
    int cpus = (int)sysconf(_SC_NPROCESSORS_CONF), nw = cpus > 3 ? LP_WORKERS : cpus > 1 ? 2 : 1;
    nsigs = 0; /* packages may have changed since the last job */
    snprintf(oldp, sizeof(oldp), "%s/%s", LP_PKG, id);
    k = mode == MODE_REPAIR && !all ? names_inputs(oldp) : 0;
    jb.keep = k == 1;
    if (k < 0) log_msg("livepatch: %s has exec steps without input=, full repair", id);
    snprintf(wdir, sizeof(wdir), "%s/%s", LP_WORK, id);
    snprintf(sdir, sizeof(sdir), "%s/pkg", wdir);
    if (!has_new && !is_dir(oldp) && !uninstall_with(0)) {
        if (is_dir(wdir)) rm_rf(wdir);
        return 0;
    }
    if (!lp_again) { /* else the same job goes on, and so does its bar */
        ui_say("Preparing the changes");
        ui_pct = -1;
        job_t0 = mono_sec();
    }
    lp_again = 0;
    line_was[0] = 0;
    line_t0 = mono_sec();
    lp_dirs();
    lp_tmp_wipe();
    cache_sweep();
    job_log(id, logf, sizeof(logf));
    log_leftovers(id, logf);
    plan_err = 0;
    if (mkdir_p(wdir, 0700) != 0 && (!cache_room(0) || mkdir_p(wdir, 0700) != 0)) {
        fprintf(stderr, "not enough space for LivePatch to work\n"); /* lp_commit takes no folder for nothing to do */
        return 1;
    }
    if (mode == MODE_INSTALL && has_new) {
        if (stage_pkg(id, ini, name, version, stage, sdir) != 0) return 1;
    } else if (mode == MODE_INSTALL) {
        rm_rf(sdir);
        write_file(LP_WORK "/drop", "", 0600);
        snprintf(sv, sizeof(sv), "%s/drop", wdir);
        rename(LP_WORK "/drop", sv); /* the new version has no LivePatch entries: pkg/<id> goes at commit */
    } else if (mode == MODE_UNINSTALL) {
        snprintf(sv, sizeof(sv), "%s/removing", oldp);
        if (!path_exists(sv)) write_file(sv, "", 0600);
    }
    if (lower_on() != 0) {
        fprintf(stderr, "LivePatch cannot read the stock files\n");
        return 1;
    }
    if (has_new && mode == MODE_INSTALL) {
        ini_file e;
        snprintf(sv, sizeof(sv), "%s/entries", sdir);
        if (ini_load(&e, sv) != 0) {
            rc = 1;
            goto out;
        }
        nt = ini_targets(&e, tg, 0, LP_MAX, 0);
        ini_free(&e);
        if (nt < 0) {
            rc = 1;
            goto out;
        }
    }
    jb.nr = nr = lp_load(rows, LP_MAX);
    /* An older version's copy of stock is not checked at boot: its cache links go before any lookup, so a damaged
     * one cannot stand in for another target with the same stock and steps. */
    for (i = 0; i < nr; i++)
        if (!strcmp(rows[i].out_md5, rows[i].stock)) cache_drop_file(rows[i].output);
    nt = pkg_targets(oldp, rows, mode == MODE_REBUILD ? 0 : nr, tg, nt);
    for (i = 0; mode == MODE_REBUILD && i < nt;) {
        for (j = 0; j < nr && strcmp(rows[j].target, tg[i].t); j++) {}
        if (j < nr) tg[i] = tg[--nt];
        else i++;
    }
    for (i = 0; mode == MODE_UNINSTALL && (with = uninstall_with(i)); i++) {
        snprintf(sv, sizeof(sv), "%s/%s", LP_PKG, with);
        nt = pkg_targets(sv, rows, nr, tg, nt);
    }
    for (i = 0; i < nt; i++) {
        stock_view(tg[i].t, sv, sizeof(sv));
        tg[i].size = file_size(sv);
        if (!tg[i].size) tg[i].size = 4096;
    }
    plan_load(id);
    for (j = 0; NOTHING_NEW(mode) && j < pn; j++) { /* of one that was to go along, and stays now; or built since */
        for (i = 0; i < nt && strcmp(tg[i].t, plan[j].target); i++) {}
        if (i == nt) plan_drop(id, plan[j].target);
    }
    wk_on = -1;
    ports_all = ports_done = 0;
    for (i = 0; i < nt; i++) decide(&jb, &tg[i], ACT_KEEP);
    for (i = 0; i < nt; i++) ord[i] = i;
    for (i = 1; i < nt; i++) /* the longest first: the workers end close together */
        for (j = i; j > 0 && tg[ord[j]].work > tg[ord[j - 1]].work; j--) {
            k = ord[j];
            ord[j] = ord[j - 1];
            ord[j - 1] = k;
        }
    pace_load();
    eta_tg = tg;
    eta_ord = ord;
    eta_n = nt;
    eta_lanes = nw;
    for (oi = 0; oi < nt; oi++) {
        lp_tgt *g = &tg[ord[oi]];
        lp_worker *w;
        if (ran && g->inputs) decide(&jb, g, ACT_KEEP); /* a tool may have written one of them since */
        if (settle(&jb, g, &pi)) goto skip;
        while (wk_busy() >= nw || (wk_busy() && !wk_room(g->size, 1))) {
            if (wk_busy() < nw) eta_lanes = 1; /* no room for another: count on one at a time */
            if ((s = wk_wait(mode, &ok, wk_busy() < nw ? g->size : -1)) == -1) break; /* room now */
            if (s == -2) {
                wk_drop(logf);
                continue;
            }
            if (wk_done(s, ok, mode, id, logf) != 0) {
                rc = 1;
                goto out;
            }
        }
        if (NOTHING_NEW(mode) && !wk_busy() && !cache_room(g->size) && mode == MODE_REBUILD) {
            rc = 1;
            no_space(id, &plan[pi]); /* not tried: it takes minutes to fail */
            goto out;
        }
        for (w = wk; w->pid > 0; w++) {}
        w->n = job_chain(g->t, id, jb.staged, mode, w->ch);
        if (chain_leaves(w->ch, w->n)) {
            lp_again = 1;
            goto skip;
        }
        if (wk_start(w, g, ord[oi], id, mode, pi) != 0) {
            if (mode == MODE_UNINSTALL && data_free() < PORT_ROOM(g->size)) { /* not one byte left: it has to work all the same */
                stays_stock(&plan[pi], NULL);
                plan_save(id);
                goto skip;
            }
            fprintf(stderr, "LivePatch cannot start a port\n");
            snprintf(plan[pi].state, sizeof(plan[pi].state), "failed");
            plan_save(id);
            rc = 1;
            goto out;
        }
        ran = 1;
        if (wk_busy() > eta_lanes) eta_lanes = wk_busy();
        continue;
    skip:
        memset(g->need, 0, sizeof(g->need));
        ports_done += g->ports;
        wk_show(mode);
    }
    while (wk_busy()) {
        if ((s = wk_wait(mode, &ok, -1)) == -2) {
            wk_drop(logf);
            continue;
        }
        if (wk_done(s, ok, mode, id, logf) != 0) {
            rc = 1;
            goto out;
        }
    }
    if (lp_again) {
        plan_save(id);
        rc = LP_AGAIN;
    } else if (nt) ui_bar(99); /* the files still have to be put in place */
    pace_save();
    for (j = 0; j < pn && rc == 0; j++)
        if (!strcmp(plan[j].state, "unsure")) rc = LP_UNSURE;
    if (rc == 0 && plan_err && plan_save(id) != 0) {
        fprintf(stderr, "not enough space for LivePatch to work\n"); /* nor does it see what is missing in an old plan */
        rc = 1;
    }
    if (rc == LP_UNSURE)
        fprintf(stderr, "LivePatch completed the changes, but is not confident they will work on this head unit "
                "(run it again with --try-anyway to install them)\n");
out:
    wk_kill(logf);
    lower_off();
    return rc;
}

int lp_prepare(const char *id, const ini_file *ini, const char *name, const char *version, const char *stage) {
    return prepare(id, ini, name, version, stage, ini ? MODE_INSTALL : MODE_UNINSTALL, 0);
}

/* ---- Try Anyway ---- */

#define TRY_MARK "# Try Anyway: " /* how a .ref the porter made for it begins (Main.TRIED); one without is a developer's */

/* Each <dir>/<app>/<key>.ref: moved to the same place under to, or with to NULL deleted if it has TRY_MARK. The
 * folders this leaves empty go. */
static void try_refs(const char *dir, const char *to) {
    char sub[MAX_PATH], f[MAX_PATH], t[MAX_PATH], b[sizeof(TRY_MARK)];
    struct dirent *e, *x;
    DIR *d = opendir(dir), *a;
    size_t l;
    while (d && (e = readdir(d))) {
        if (e->d_name[0] == '.') continue;
        snprintf(sub, sizeof(sub), "%s/%s", dir, e->d_name);
        if (!(a = opendir(sub))) continue;
        while ((x = readdir(a))) {
            if ((l = strlen(x->d_name)) < 5 || strcmp(x->d_name + l - 4, ".ref")) continue;
            snprintf(f, sizeof(f), "%s/%s", sub, x->d_name);
            if (to) {
                snprintf(t, sizeof(t), "%s/%s", to, e->d_name);
                mkdir_p(t, 0755);
                snprintf(t, sizeof(t), "%s/%s/%s", to, e->d_name, x->d_name);
                if (rename(f, t) != 0) log_msg("livepatch: cannot keep %s errno=%d", t, errno);
            } else if (read_file(f, b, sizeof(b)) > 0 && !strcmp(b, TRY_MARK))
                unlink(f);
        }
        closedir(a);
        rmdir(sub);
    }
    if (d) closedir(d);
    rmdir(dir);
}

/* An install of id begins. accept: the user said Try Anyway to what the last one found to differ, so those become
 * overrides of this unit, each for that one member as it is now. Else they are forgotten, and found again. */
void lp_try(const char *id, int accept) {
    char dir[MAX_PATH], tr[MAX_PATH];
    snprintf(dir, sizeof(dir), "%s/%s", LP_USER_OV, id);
    snprintf(tr, sizeof(tr), "%s/.try", dir);
    if (!is_dir(tr)) return;
    if (accept) {
        log_msg("livepatch: %s: the user tries it anyway", id);
        try_refs(tr, dir);
    }
    rm_rf(tr);
    rmdir(dir); /* unless the unit has overrides in it */
}

/* id is gone: what the user accepted for it goes too, a developer's own overrides stay. */
static void try_drop(const char *id) {
    char dir[MAX_PATH];
    lp_try(id, 0);
    snprintf(dir, sizeof(dir), "%s/%s", LP_USER_OV, id);
    try_refs(dir, NULL);
}

/* The packages on their way out get their mark; "off" in it: these outputs leave steps of it out, so one that stays
 * after all (lp_discard) needs a repair. */
static void mark_off(void) {
    DIR *d = opendir(LP_PKG);
    struct dirent *e;
    char dir[MAX_PATH], rm[MAX_PATH];
    lp_step s;
    int i;
    while (d && (e = readdir(d))) {
        snprintf(dir, sizeof(dir), "%s/%s", LP_PKG, e->d_name);
        snprintf(rm, sizeof(rm), "%s/removing", dir);
        if (e->d_name[0] == '.' || (!path_exists(rm) && !goes(e->d_name))) continue;
        for (i = 0; i < pn; i++)
            if (!strcmp(plan[i].state, "done") && step_in(dir, plan[i].target, &s) == 0) {
                write_atomic(rm, "off\n"); /* on the disk before the table is */
                break;
            }
    }
    if (d) closedir(d);
}

/* What stays stock for want of space gets a job of its own once this one is done (queue.c): the package whose change comes
 * last in it rebuilds it, with those below. */
static void note_missing(void) {
    static lp_step ch[CHAIN_MAX];
    int i, n;
    for (i = 0; i < pn; i++)
        if (!strcmp(plan[i].state, "done") && !strcmp(plan[i].detail, NO_SPACE) &&
            (n = chain_for(plan[i].target, NULL, NULL, 0, ch, CHAIN_MAX)) > 0)
            note_add(LP_MISSING, ch[n - 1].id);
}

/* Outputs into out/, table, pkg/<id>, props, swap lines (queued by lp_swap_flush). Old and new
 * outputs are kept in cache/out. */
int lp_commit(const char *id) {
    static lp_row rows[LP_MAX];
    static char swl[LP_MAX * 900], in[LP_MAX], nm[LP_MAX][33];
    char wdir[MAX_PATH], sdir[MAX_PATH], pdir[MAX_PATH], drop[MAX_PATH], out[MAX_PATH], wo[MAX_PATH], dir[MAX_PATH];
    int nr, i, j;
    size_t so = 0;
    snprintf(wdir, sizeof(wdir), "%s/%s", LP_WORK, id);
    snprintf(sdir, sizeof(sdir), "%s/pkg", wdir);
    snprintf(drop, sizeof(drop), "%s/drop", wdir);
    snprintf(pdir, sizeof(pdir), "%s/%s", LP_PKG, id);
    if (!is_dir(wdir)) return 0;
    plan_load(id);
    ui_say("Putting the changes in place");
    if (is_dir(sdir)) {
        char e[MAX_PATH];
        ini_file ini;
        rm_rf(pdir);
        if (rename(sdir, pdir) != 0) {
            fprintf(stderr, "cannot register the LivePatch entries\n");
            return 1;
        }
        lp_props_remove(id);
        snprintf(e, sizeof(e), "%s/entries", pdir);
        if (ini_load(&ini, e) == 0) {
            int r = lp_props_install(&ini, id);
            ini_free(&ini);
            if (r != 0) return 1;
        }
    } else if (is_file(drop)) {
        rm_rf(pdir);
        lp_props_remove(id);
    }
    nr = lp_load(rows, LP_MAX);
    /* No output in work/: the steps left the file as it was (the plan says so), or an attempt cut off after it wrote
     * the table has moved it in already. That one stays, with only its swap and status left to do. */
    for (i = 0; i < pn; i++) {
        lp_plan *l = &plan[i];
        char key[80];
        in[i] = 0;
        work_out(id, l->target, wo, sizeof(wo));
        if (strcmp(l->state, "done") || !strcmp(l->nkey, "-") || !strcmp(l->detail, "unchanged") || is_file(wo)) continue;
        for (j = 0; j < nr; j++) {
            if (strcmp(rows[j].target, l->target)) continue;
            snprintf(key, sizeof(key), "%s.%s", rows[j].stock, rows[j].key);
            in[i] = !strcmp(key, l->nkey) && is_file(rows[j].output);
        }
        if (!in[i]) {
            fprintf(stderr, "%s: its output is missing\n", base_of(l->target));
            return 1;
        }
    }
    mark_off();
    /* The outputs move in before the table is written. Until then these rows have "+" and the new output's md5 for a
     * key ("-": none): after a power cut in between, a later job does not take the new output for the old one, and the
     * boot tells it from a damaged one (row_ok). Its folder is synced too: the outputs can be on the storage
     * partition, whose changes may reach the disk before this one's. */
    for (i = 0; i < pn; i++) {
        nm[i][0] = 0;
        if (in[i] || strcmp(plan[i].state, "done")) continue;
        work_out(id, plan[i].target, wo, sizeof(wo));
        if (strcmp(plan[i].nkey, "-") && is_file(wo)) md5_file_hex(wo, nm[i]);
        for (j = 0; j < nr; j++)
            if (!strcmp(rows[j].target, plan[i].target)) snprintf(rows[j].key, sizeof(rows[j].key), "+%s", nm[i][0] ? nm[i] : "-");
    }
    if (lp_save(rows, nr) != 0 || fsync_path(LP_DIR) != 0) {
        fprintf(stderr, "cannot write the LivePatch table (disk full?)\n");
        return 1;
    }
    swl[0] = 0;
    for (i = 0; i < pn; i++) {
        lp_plan *l = &plan[i];
        char md5[33];
        if (strcmp(l->state, "done")) continue;
        if (in[i]) goto swap;
        snprintf(out, sizeof(out), "%s%s", LP_OUT, l->target);
        work_out(id, l->target, wo, sizeof(wo));
        for (j = 0; j < nr; j++)
            if (!strcmp(rows[j].target, l->target)) break;
        if (is_file(out) && strcmp(l->okey, "-") && strcmp(l->okey, "old")) {
            /* repair: that inode is damaged; a copy of stock is not worth keeping */
            if (!strcmp(l->okey, l->nkey) || (j < nr && !strcmp(rows[j].out_md5, rows[j].stock)))
                cache_forget("out", l->okey);
            else cache_add("out", out, l->okey, l->over, 0, j < nr ? rows[j].out_md5 : NULL);
        }
        if (strcmp(l->nkey, "-")) {
            /* no output: every step passed it through; or stock's own bytes (cached by an older version) */
            int none = !is_file(wo);
            snprintf(md5, sizeof(md5), "%s", nm[i]);
            if (none || !strncmp(md5, l->nkey, 32)) { /* stock stays, as for an empty chain */
                cache_forget("out", l->nkey);
                unlink(wo);
                pass_note(wdir, l->nkey, l->nver);
                snprintf(l->nkey, sizeof(l->nkey), "-");
                snprintf(l->detail, sizeof(l->detail), "unchanged");
            }
        }
        if (!strcmp(l->nkey, "-")) {
            /* a farm links to the output itself, which the system reads until the swap: swap_one or the boot drops it */
            parent_of(l->target, dir, sizeof(dir));
            if (!dir_farmed(dir) || !same_file(l->target, out)) unlink(out);
            if (j < nr) rows[j] = rows[--nr];
            /* stock before and after, unless an older output's swap still waits for a restart: nothing to swap */
            if (!strcmp(l->okey, "-") && !swap_wait(l->target, 0)) continue;
        } else {
            parent_of(out, dir, sizeof(dir));
            mkdir_x(dir);
            unlink(out);
            if (rename(wo, out) != 0) {
                fprintf(stderr, "%s: cannot write the output\n", base_of(l->target));
                return 1;
            }
            cache_forget("pass", l->nkey);
            cache_add("out", out, l->nkey, l->nver, 0, md5);
            if (j == nr) {
                if (nr >= LP_MAX) continue;
                nr++;
            }
            snprintf(rows[j].target, MAX_PATH, "%s", l->target);
            snprintf(rows[j].output, MAX_PATH, "%s", out);
            snprintf(rows[j].stock, sizeof(rows[j].stock), "%.32s", l->nkey);
            rows[j].stock[strcspn(rows[j].stock, ".")] = 0;
            snprintf(rows[j].key, sizeof(rows[j].key), "%s", strchr(l->nkey, '.') ? strchr(l->nkey, '.') + 1 : "");
            snprintf(rows[j].out_md5, sizeof(rows[j].out_md5), "%s", md5);
            if (l->detail[0] && strcmp(l->detail, "from cache")) log_msg("livepatch: %s: %s", l->target, l->detail);
        }
    swap:
        so += snprintf(swl + so, sizeof(swl) - so, "%s\t%s\t%s\n", l->target, l->stops, l->restart);
    }
    if (swl[0]) append_file(LP_SWAPJOB, swl); /* before the table: a retry after it may see nothing left to swap */
    note_missing(); /* so too: after it nothing says that they are missing */
    if (lp_save(rows, nr) != 0) {
        fprintf(stderr, "cannot write the LivePatch table (disk full?)\n");
        return 1;
    }
    rm_rf(wdir);
    return 0;
}

/* pkg/<id> goes, its entries first: cut off with its "removing" gone and them still there, it would be back in every
 * chain. */
static void pkg_drop(const char *id) {
    char p[MAX_PATH];
    snprintf(p, sizeof(p), "%s/%s/entries", LP_PKG, id);
    unlink(p);
    snprintf(p, sizeof(p), "%s/%s", LP_PKG, id);
    rm_rf(p);
}

/* Uninstall, after the package is unregistered: its props and pkg/<id> go, the swap is queued. */
void lp_finish_remove(const char *id) {
    char p[MAX_PATH];
    lp_props_remove(id);
    pkg_drop(id);
    snprintf(p, sizeof(p), "%s/%s", LP_WORK, id);
    rm_rf(p);
    try_drop(id);
    lp_swap_flush();
}

/* Did an uninstall take patches of id off, and end before it took the package too? */
int lp_is_off(const char *id) {
    char p[MAX_PATH], mark[8];
    snprintf(p, sizeof(p), "%s/%s/removing", LP_PKG, id);
    return read_file(p, mark, sizeof(mark)) > 0;
}

/* Outside a job, LivePatch work waits for the job that runs: they share tmp/, the stock view, the table and the farms.
 * Then it holds the job lock until it ends. In a job, or a hook of one, the job holds it. -1: a job still ran after sec
 * seconds. */
static volatile sig_atomic_t rang;
static void ring(int s) {
    (void)s;
    rang = 1;
}

int lp_job_wait(int sec) {
    static int fd = -1;
    struct sigaction sa, old;
    double t0 = mono_sec();
    int r;
    if (fd >= 0 || getenv("NEMESIS_JOB")) return 0;
    mkdir_p(QUEUE_DIR, 0755);
    if ((fd = open(QUEUE_DIR "/job.lock", O_CREAT | O_RDWR | O_CLOEXEC, 0644)) < 0) return 0;
    if (flock(fd, LOCK_EX | LOCK_NB) == 0) return 0;
    if (errno != EWOULDBLOCK) return 0; /* no lock to be had: as before */
    if (sec > 0) { /* blocked in flock, woken when the lock is let go: it can get in between two jobs */
        memset(&sa, 0, sizeof(sa));
        sa.sa_handler = ring; /* no SA_RESTART: the alarm ends the wait */
        sigaction(SIGALRM, &sa, &old);
        rang = 0;
        alarm((unsigned)sec);
        while ((r = flock(fd, LOCK_EX)) != 0 && errno == EINTR && !rang)
            ;
        alarm(0);
        sigaction(SIGALRM, &old, NULL);
        if (r == 0) {
            log_msg("livepatch: waited %.0f s for the job that ran", mono_sec() - t0);
            return 0;
        }
    }
    if (sec > 0) log_msg("livepatch: a job runs; not done (waited %d s)", sec);
    close(fd);
    fd = -1;
    return -1;
}

static int busy(void) {
    fprintf(stderr, "LivePatch is busy with a package job: try again when it is done\n");
    return 2;
}

/* queue delete of an interrupted or failed job: ported outputs are kept in cache/out. 1 when the package stays and
 * its patches have to go back on. */
int lp_discard(const char *id) {
    pkg_rec pr;
    char p[MAX_PATH], wo[MAX_PATH];
    int i, off = 0;
    plan_load(id);
    if (pn) cache_sweep();
    for (i = 0; i < pn; i++) {
        work_out(id, plan[i].target, wo, sizeof(wo));
        if (!strcmp(plan[i].state, "done") && strcmp(plan[i].nkey, "-") && is_file(wo))
            cache_add("out", wo, plan[i].nkey, plan[i].nver, 1, NULL);
    }
    job_log(id, p, sizeof(p));
    log_leftovers(id, p);
    snprintf(p, sizeof(p), "%s/%s", LP_WORK, id);
    rm_rf(p);
    lp_tmp_wipe();
    if (pkg_find(id, &pr) != 0) { /* an uninstall cut off after it unregistered the package left its props too: they
                                   * go first, while pkg/<id> still names what to restart */
        lp_props_remove(id);
        pkg_drop(id);
        try_drop(id);
    } else {
        off = lp_is_off(id);
        snprintf(p, sizeof(p), "%s/%s/removing", LP_PKG, id); /* an interrupted uninstall is cancelled */
        unlink(p);
    }
    log_msg("livepatch: discarded the job of %s", id);
    return off;
}

/* The space check: 100 MB free plus the size of every target, and prop conflicts. */
int lp_check(const ini_file *ini, const char *id) {
    static lp_tgt tg[LP_MAX];
    long long need = DATA_FLOOR;
    int n, i;
    if (!has_lp_sections(ini)) return 0;
    if (opt_set(ini, "nemesis", "livepatch-first"))
        for (i = 1; i < 100; i++) {
            char sec[24];
            snprintf(sec, sizeof(sec), "patch.%d", i);
            if (ini_has_section(ini, sec)) {
                fprintf(stderr, "livepatch-first takes only [file.N] and [prop.N], not [%s]\n", sec);
                return 1;
            }
        }
    for (i = 1; i < 100; i++) { /* input= is part of the key: one it cannot read whole would leave a switch out */
        char sec[24], a[MAX_PATH], *p, *sv;
        const char *v, *eng;
        snprintf(sec, sizeof(sec), "patch.%d", i);
        if (!(v = ini_get(ini, sec, "input"))) continue;
        eng = ini_get(ini, sec, "engine");
        if (!eng || strcmp(eng, "exec") || strlen(v) >= sizeof(a)) {
            fprintf(stderr, "[%s]: input= is for engine=exec, under %d characters\n", sec, (int)sizeof(a));
            return 1;
        }
        snprintf(a, sizeof(a), "%s", v);
        for (p = strtok_r(a, ", \t", &sv); p; p = strtok_r(NULL, ", \t", &sv))
            if (*p != '/' || strstr(p, "..")) {
                fprintf(stderr, "[%s]: input= takes full paths of files, not %s\n", sec, p);
                return 1;
            }
    }
    if (lp_props_check(ini, id) != 0) return 1;
    n = ini_targets(ini, tg, 0, LP_MAX, 0);
    if (n < 0) return 1;
    for (i = 0; i < n; i++) need += file_size(tg[i].t);
    if (data_free() < need) {
        fprintf(stderr, "Not enough space for LivePatch outputs\n");
        return 1;
    }
    return 0;
}

/* Report-only: a hook that touches a managed target is logged (LivePatch wiki page, 3.7). */
void lp_hook_watch(const char *hook, int after) {
    static struct { char t[MAX_PATH]; struct stat st; int ok; } hw[LP_MAX];
    static int hn;
    static lp_row rows[LP_MAX];
    int i, n;
    if (after == 2) { /* discard the snapshot */
        hn = 0;
        return;
    }
    if (!after) {
        n = lp_load(rows, LP_MAX);
        for (hn = 0; hn < n; hn++) {
            snprintf(hw[hn].t, sizeof(hw[hn].t), "%s", rows[hn].target);
            hw[hn].ok = lstat(rows[hn].target, &hw[hn].st) == 0;
        }
        return;
    }
    for (i = 0; i < hn; i++) {
        struct stat st;
        int ok = lstat(hw[i].t, &st) == 0;
        if (ok != hw[i].ok || (ok && (st.st_ino != hw[i].st.st_ino || st.st_size != hw[i].st.st_size ||
                                      st.st_mtime != hw[i].st.st_mtime || st.st_mode != hw[i].st.st_mode)))
            log_msg("livepatch: hook %s changed %s (managed by LivePatch)", hook, hw[i].t);
    }
    hn = 0;
}

static int selftest(void) {
    sha1_ctx c;
    char h[41];
    sha1_init(&c);
    sha1_update(&c, "abc", 3);
    sha1_hex(&c, h);
    if (strcmp(h, "a9993e364706816aba3e25717850c26c9cd0d89d")) {
        fprintf(stderr, "sha1 abc: %s\n", h);
        return 1;
    }
    sha1_init(&c);
    sha1_update(&c, "abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq", 56);
    sha1_hex(&c, h);
    if (strcmp(h, "84983e441c3bd26ebaae4aa1f95129e5e54670f1")) {
        fprintf(stderr, "sha1 448: %s\n", h);
        return 1;
    }
    {
        static const char d[] = "invoke-virtual {p0}, La/b;->run(Lcom/x/c;)V\niget v0, p0, Lcom/x/Main;->a:I\n"
                                "iget v1, p0, Lcom/x/Main;->a:I\niget v1, p0, Lcom/x/Main;->speed:I\n"
                                "invoke-static {}, Lab;->values()V\ninvoke-static {}, Ljava/a;->b()V\nconst v0, 1 # ;->";
        int n = short_names(d, sizeof(d) - 1);
        if (n != 3) {
            fprintf(stderr, "short names: %d\n", n);
            return 1;
        }
    }
    {
        static const char *const t[][2] = {{"/system/app/HKMC_GPM.odex", "Android Auto"},
                                           {"/system/app/HKMC_VoiceMemo.odex", "Voice Memo"},
                                           {"/system/app/HKMC_DMClient_OTA.odex", "DM Client OTA"},
                                           {"/system/app/PhoneProjection.odex", "Phone Projection"},
                                           {"/system/framework/services.odex", "services.odex"},
                                           {"/system/lib/libCarPlayCore.so", "libCarPlayCore.so"}};
        char l[40];
        size_t i;
        for (i = 0; i < sizeof(t) / sizeof(t[0]); i++) {
            app_label(t[i][0], l, sizeof(l));
            if (strcmp(l, t[i][1])) {
                fprintf(stderr, "label %s: %s\n", t[i][0], l);
                return 1;
            }
        }
    }
    printf("livepatch selftest ok\n");
    return 0;
}

int cmd_livepatch(int argc, char **argv) {
    const char *op = argc > 0 ? argv[0] : "status";
    if (!strcmp(op, "status")) {
        static lp_row rows[LP_MAX];
        char d[MAX_PATH];
        int i, n = lp_load(rows, LP_MAX);
        printf("wrapper=%d safe=%d\n", is_wrapper(), path_exists(LP_SAFE) ? 1 : 0);
        for (i = 0; i < n; i++) {
            parent_of(rows[i].target, d, sizeof(d));
            printf("%s %s\n", rows[i].target, lp_mounted(rows[i].target) ? "mounted" : dir_farmed(d) ? "farmed" : "unmounted");
        }
        return 0;
    }
    if (!strcmp(op, "selftest")) return selftest();
    if (!strcmp(op, "stock") && argc > 2) {
        /* the stock bytes under any output, for tools that build their own (HMG-API): 2 = no stock file.
         * Its own view: LP_LOWER belongs to a job that may be porting right now. */
        char low[MAX_PATH], sv[MAX_PATH];
        int r;
        if (strncmp(argv[1], "/system/", 8) || strstr(argv[1], "..")) {
            fprintf(stderr, "target must be a /system/... path\n");
            return 1;
        }
        lp_dirs();
        snprintf(low, sizeof(low), "%s.%d", LP_LOWER, (int)getpid());
        mkdir_p(low, 0700);
        if (mount("/system", low, NULL, MS_BIND, NULL) != 0) {
            fprintf(stderr, "LivePatch cannot read the stock files\n");
            rmdir(low);
            return 1;
        }
        mount(NULL, low, NULL, MS_PRIVATE, NULL);
        snprintf(sv, sizeof(sv), "%s%s", low, argv[1] + 7);
        r = !is_file(sv) ? 2 : copy_file(sv, argv[2], 0) == 0 ? 0 : 1;
        umount2(low, MNT_DETACH);
        rmdir(low);
        if (r == 1) fprintf(stderr, "cannot copy %s to %s\n", argv[1], argv[2]);
        return r;
    }
    if (!strcmp(op, "safe") && argc > 1) {
        char to[8], bid[64] = "", line[80];
        int on, unsaved;
        snprintf(to, sizeof(to), "%s", argv[1]);
        to[strcspn(to, "\r")] = 0; /* a stick's script saved on Windows */
        on = !strcmp(to, "on");
        if (!on && strcmp(to, "off")) {
            fprintf(stderr, "nemesis livepatch safe on|off\n");
            return 1;
        }
        mkdir_p(LP_DIR, 0711);
        if (on) write_file(LP_SAFE, "1\n", 0600);
        else {
            /* The boot's own safe mode ends too. 0: nothing is back in place before the next zygote start. */
            if (lp_waits() && read_file("/proc/sys/kernel/random/boot_id", bid, sizeof(bid)) > 0) {
                bid[strcspn(bid, "\n")] = 0;
                snprintf(line, sizeof(line), "%s 0\n", bid);
                /* Without it nothing would tell that LivePatch is still off: safe mode stays on. */
                if (write_atomic(LP_SAFEBOOT, line) != 0) {
                    fprintf(stderr, "livepatch: cannot turn safe mode off: %s\n", strerror(errno));
                    return 1;
                }
            }
            unlink(LP_SAFE);
        }
        /* On the storage before this returns: a unit that keeps restarting may be gone in a second. */
        unsaved = on && fsync_path(LP_SAFE) != 0;
        unsaved |= fsync_path(LP_DIR) != 0;
        if (path_exists(LP_SAFE) != on) {
            fprintf(stderr, "livepatch: cannot turn safe mode %s\n", to);
            return 1;
        }
        log_msg("livepatch: safe mode turned %s%s", to, unsaved ? ", but not saved to the storage" : "");
        if (on) lp_unmount_all();
        if (unsaved) fprintf(stderr, "livepatch: safe mode is %s, but a power cut may undo it: could not save it\n", to);
        return unsaved;
    }
    if ((!strcmp(op, "repair") || !strcmp(op, "rebuild")) && argc > 1) {
        /* --all: every output from stock, also for a package that names its inputs. rebuild: see MODE_REBUILD */
        int all = !strcmp(argv[1], "--all") || (argc > 2 && !strcmp(argv[2], "--all")), r;
        const char *id = !strcmp(argv[1], "--all") ? argc > 2 ? argv[2] : "" : argv[1];
        if (!*id) {
            fprintf(stderr, "nemesis livepatch repair <id> [--all] | rebuild <id>\n");
            return 1;
        }
        if (lp_job_wait(LP_WAIT_SEC) != 0) return busy();
        r = prepare(id, NULL, NULL, NULL, NULL, strcmp(op, "repair") ? MODE_REBUILD : MODE_REPAIR, all);
        if (r == 0) r = lp_commit(id);
        if (r == 0) lp_swap_flush();
        return r ? 1 : 0;
    }
    if (!strcmp(op, "discard") && argc > 1) {
        if (lp_job_wait(LP_WAIT_SEC) != 0) return busy();
        lp_discard(argv[1]);
        return 0;
    }
    if (!strcmp(op, "wrapper") || !strcmp(op, "unwrap")) remount_system(1);
    if (!strcmp(op, "wrapper")) return lp_wrapper_install() == 0 ? 0 : 1;
    if (!strcmp(op, "unwrap")) return lp_wrapper_remove() == 0 ? 0 : 1;
    fprintf(stderr, "nemesis livepatch status|safe on|off|wrapper|unwrap|repair <id> [--all]|rebuild <id>|discard <id>|stock <target> <dest>|selftest\n");
    return 1;
}

/* With /data full, PackageManager fails to write packages.xml and leaves only packages-backup.xml.
 * Stock 4.4 reads the backup on the next boot; this HKMC build deletes both and starts over, so
 * every app gets a new uid and its data is erased. Put the backup back before system_server runs
 * (never while it does: a backup beside a packages.xml it is writing is not the newer one). */
#define PM_SETTINGS "/data/system/packages.xml"
#define PM_BACKUP "/data/system/packages-backup.xml"
static void pm_settings_rescue(void) {
    struct stat st;
    if (stat(PM_BACKUP, &st) != 0 || !S_ISREG(st.st_mode) || st.st_size == 0 || system_server_running()) return;
    if (rename(PM_BACKUP, PM_SETTINGS) == 0)
        log_msg("restored %s from its backup: the last write failed (is /data full?)", PM_SETTINGS);
    else
        log_msg("cannot restore %s from its backup errno=%d", PM_SETTINGS, errno);
}

/* nemesis health: what the Manager's home screen says about the unit. Reads only.
 *   safe=<0-3>          see lp_safe_state
 *   last=<id>|<name>    after a failed start (2, 3): the package whose folder changed last, a hint at the one to
 *                       suspect and no more
 *   service=<qname>     one line per service that was given up on */
int cmd_health(void) {
    int safe = lp_safe_state();
    printf("safe=%d\n", safe);
    if (safe > 1) {
        pkg_rec *list = NULL;
        char dir[MAX_PATH];
        struct stat st;
        time_t best = 0;
        int n = 0, i, at = -1;
        pkg_list_load(&list, &n);
        for (i = 0; i < n; i++) {
            if (list[i].locked) continue;
            snprintf(dir, sizeof(dir), "%s/%s", NEMESIS_APPS, list[i].id);
            if (stat(dir, &st) != 0 || (at >= 0 && st.st_mtime <= best)) continue;
            best = st.st_mtime;
            at = i;
        }
        if (at >= 0) printf("last=%s|%s\n", list[at].id, list[at].name);
        free(list);
    }
    svc_health_print();
    fflush(stdout);
    return 0;
}

int cmd_boot_apply(int test) {
    /* The wrapper's test run (wrapper_test): nemesis ran from it. No counters, no mounts. */
    if (test) return puts(WRAPPER_TEST_OK) < 0;
    if (geteuid() != 0) return 0;
    pm_settings_rescue();
    /* The outputs are under it; this can run before any other NEMESIS process. With oem_data missing
     * they cannot be reached: stock files stay, and nothing is marked damaged for the next boot. */
    if (storage_up() != 0 && !is_dir(LP_OUT)) {
        log_msg("livepatch: outputs unreachable (oem_data not mounted), stock files kept this boot");
        return 0;
    }
    return lp_boot_apply();
}
