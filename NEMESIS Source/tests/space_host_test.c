/* space.c on the host: what counts for whom, and that nothing counts twice. Build: make test-space
 * /data is a folder here, NEMESIS storage one on another partition (/dev/shm). */
#include "../native/nemesis.h"
#undef NEMESIS_ROOT
#undef NEMESIS_LOGS
#undef NEMESIS_TMP
#undef STORAGE_DIR
#define ANDROID_DATA "out/space/data"
#define NEMESIS_ROOT ANDROID_DATA "/nemesis"
#define NEMESIS_LOGS NEMESIS_ROOT "/logs"
#define NEMESIS_TMP ANDROID_DATA "/local/tmp/nemesis"
#define STORAGE_DIR NEMESIS_ROOT "/storage"
/* a link here, a mount on the unit */
#define lstat(p, st) (!strcmp(p, STORAGE_DIR) ? stat(p, st) : lstat(p, st))
#include "../native/space.c"
#undef lstat

#define SHM "/dev/shm/nemesis-space-test"
#define KB 1024LL

static int failed, passed, android = 1, trims;

static void check(int ok, const char *what) {
    if (ok) {
        passed++;
        return;
    }
    failed++;
    fprintf(stderr, "FAIL: %s\n", what);
}

/* What space.c asks of the rest of NEMESIS */
int is_dir(const char *p) {
    struct stat st;
    return stat(p, &st) == 0 && S_ISDIR(st.st_mode);
}
int log_msg(const char *fmt, ...) { return fmt == NULL; }
int framework_up(void) { return android; }
int run_cmd(const char *cmd) {
    check(strstr(cmd, "pm trim-caches 999G") != NULL, "the cache is cleared by Android");
    trims++;
    return system("rm -rf " ANDROID_DATA "/data/*/cache/* " ANDROID_DATA "/media/0/Android/data/*/cache/*");
}
int pkg_list_load(pkg_rec **out, int *n) {
    static const char *const ids[] = {"a", "a.b", "core"};
    *out = calloc(3, sizeof(pkg_rec));
    for (*n = 0; *n < 3; ++*n) snprintf((*out)[*n].id, MAX_ID, "%s", ids[*n]);
    (*out)[2].locked = 1;
    return 0;
}
size_t pkg_apks(const char *id, char *out, size_t cap) {
    return (size_t)snprintf(out, cap, "%s", !strcmp(id, "a") ? "com.x\n" : "");
}
void lp_outputs(void (*each)(const char *path, const char *const *ids, int n)) {
    static const char *const both[] = {"a", "a.b"}, *const gone[] = {"a", "gone"}, *const core[] = {"core", "a"};
    each(NEMESIS_ROOT "/livepatch/out/one", both, 1);
    each(NEMESIS_ROOT "/livepatch/out/two", both, 2);
    each(NEMESIS_ROOT "/livepatch/out/half", gone, 2);
    each(NEMESIS_ROOT "/livepatch/out/core", core, 2);
    each("-", both, 1);
}

static void sh(const char *cmd) {
    if (system(cmd) != 0) {
        fprintf(stderr, "FAIL: %s\n", cmd);
        exit(1);
    }
}

/* kb of data, with no hole that would take no room */
static void put(const char *path, int kb) {
    char cmd[MAX_PATH * 3];
    snprintf(cmd, sizeof(cmd), "mkdir -p \"$(dirname '%s')\" && head -c %d /dev/urandom > '%s'", path, kb * 1024, path);
    sh(cmd);
}

/* The two numbers of a line of the report, less the folders' own few KB; -1 for no such line. */
static long long got(const char *line, int d) {
    char buf[4096] = "", key[64], *p;
    long long v[DISKS];
    FILE *f = fopen("out/space/said", "r");
    size_t n = f ? fread(buf, 1, sizeof(buf) - 1, f) : 0;
    if (f) fclose(f);
    buf[n] = 0;
    snprintf(key, sizeof(key), "%s|", line);
    for (p = buf; p; p = strchr(p, '\n') ? strchr(p, '\n') + 1 : NULL)
        if (!strncmp(p, key, strlen(key)) && sscanf(p + strlen(key), "%lld|%lld", &v[DATA], &v[OWN]) == 2) return v[d];
    return -1;
}

static int about(const char *line, int d, long long kb) {
    long long v = got(line, d), over = v - kb * KB;
    if (v >= 0 && over >= 0 && over <= 64 * KB) return 1;
    fprintf(stderr, "%s on %s: %lld KB, expected about %lld\n", line, d == DATA ? "/data" : "storage", v / KB, kb);
    return 0;
}

static int run(char *op) {
    int rc, out = dup(1), to;
    fflush(stdout);
    to = open("out/space/said", O_CREAT | O_TRUNC | O_WRONLY, 0644);
    dup2(to, 1);
    nemesis[DATA] = nemesis[OWN] = 0;
    rc = cmd_storage(op ? 1 : 0, &op);
    fflush(stdout);
    dup2(out, 1);
    close(out);
    close(to);
    return rc;
}

int main(void) {
    char clear[] = "clear-cache", odd[] = "odd";
    sh("rm -rf out/space " SHM " && mkdir -p " NEMESIS_ROOT " " NEMESIS_TMP " " SHM);
    sh("ln -s " SHM " " STORAGE_DIR " && for d in apps logs livepatch; do mkdir " SHM "/$d; ln -s storage/$d " NEMESIS_ROOT "/$d; done");
    put(NEMESIS_ROOT "/apps/a/file", 1000);
    put(NEMESIS_ROOT "/apps/.a.old/file", 500);
    put(NEMESIS_ROOT "/apps/a.b/file", 2000);
    put(NEMESIS_ROOT "/apps/core/file", 300);
    put(NEMESIS_LOGS "/a/s.log", 100);
    put(NEMESIS_ROOT "/livepatch/out/one", 4000);
    put(NEMESIS_ROOT "/livepatch/out/two", 6000);
    put(NEMESIS_ROOT "/livepatch/out/half", 800);
    put(NEMESIS_ROOT "/livepatch/out/core", 2400);
    put(NEMESIS_ROOT "/livepatch/cache/names", 700);
    /* the same files under other names */
    sh("mkdir -p " SHM "/livepatch/pkg/a " SHM "/livepatch/cache/out");
    sh("ln " SHM "/apps/a/file " SHM "/livepatch/pkg/a/file && ln " SHM "/livepatch/out/one " SHM "/livepatch/cache/out/k");
    sh("ln -s /etc " SHM "/apps/a/link");
    put(NEMESIS_ROOT "/nemesis.log", 200);
    put(ANDROID_DATA "/app/com.x-1.apk", 3000);
    put(ANDROID_DATA "/app/com.xy-1.apk", 9000);
    put(ANDROID_DATA "/app-lib/com.x-1/lib.so", 400);
    put(ANDROID_DATA "/dalvik-cache/data@app@com.x-1.apk@classes.dex", 600);
    put(ANDROID_DATA "/data/com.x/files/f", 50);
    put(ANDROID_DATA "/data/com.x/cache/c", 5000);
    put(ANDROID_DATA "/data/com.other/cache/deep/c", 1500);
    put(ANDROID_DATA "/data/com.other/files/f", 9000);
    put(ANDROID_DATA "/media/0/Android/data/com.x/cache/c", 250);
    put(ANDROID_DATA "/data/" MANAGER_PKG "/files/f", 80);

    check(run(NULL) == 0, "the report ends well");
    check(about("package|a", OWN, 1000 + 500 + 100 + 4000 + 3000 + 400 + 1200), "a package: folder, kept version, log, its outputs, half of a shared one");
    check(about("package|a.b", OWN, 2000 + 3000), "the other half");
    check(about("package|a", DATA, 3000 + 400 + 600 + 50), "its Android app, without its cache and without a similar name");
    check(got("package|a.b", DATA) == 0, "nothing on /data");
    check(got("package|core", OWN) == -1, "NEMESIS's own packages are not listed");
    check(about("nemesis", OWN, 300 + 400 + 1200 + 700), "NEMESIS: its packages and what they patch, the part of a package that is gone, the cache; no link twice");
    check(about("nemesis", DATA, 200 + 80), "NEMESIS on /data: its log and the Manager's data");
    check(about("cache", DATA, 5000 + 1500 + 250), "every app's cached files");

    check(run(clear) == 0 && trims == 1, "clear-cache");
    check(run(NULL) == 0 && got("cache", DATA) == 0, "nothing is cached after it");
    check(run(clear) == 0, "clearing an empty cache is no failure");
    put(ANDROID_DATA "/data/com.x/cache/c", 10);
    android = 0;
    check(run(clear) == 1, "a cache that stays is a failure");
    check(run(odd) == 1, "an unknown word");

    /* Storage not mounted: the folders are on /data */
    sh("rm " STORAGE_DIR " " NEMESIS_ROOT "/apps && mkdir " STORAGE_DIR);
    put(NEMESIS_ROOT "/apps/a.b/file", 2000);
    check(run(NULL) == 0 && about("package|a.b", DATA, 2000) && got("package|a.b", OWN) == 0, "without NEMESIS storage it is all on /data");

    sh("rm -rf out/space " SHM);
    if (failed) return 1;
    printf("ALL SPACE TESTS PASSED (%d checks)\n", passed);
    return 0;
}
