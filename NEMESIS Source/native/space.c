/* `nemesis storage`: what NEMESIS and its packages take up on /data and on NEMESIS's own storage, for the Manager's
 * Storage page. A file counts once, for the first that has it: LivePatch links the same file into several folders,
 * and what is left once the packages are counted is NEMESIS's own. Host-tested in tests/space_host_test.c. */
#include "nemesis.h"
#include <dirent.h>

#ifndef ANDROID_DATA
#define ANDROID_DATA "/data"
#endif

enum { DATA, OWN, DISKS };
typedef long long room[DISKS];

static dev_t disk[DISKS];
static int disks; /* DATA only while NEMESIS storage is not mounted: its folders are on /data then */
static uint64_t *seen;
static size_t seen_n, seen_cap;

static size_t slot(const uint64_t *t, size_t cap, uint64_t key) {
    size_t i = (size_t)((key * 11400714819323198485ULL) >> 32) & (cap - 1);
    while (t[i] && t[i] != key) i = (i + 1) & (cap - 1);
    return i;
}

/* 0 the first time a file is asked about. */
static int again(int d, ino_t ino) {
    uint64_t key = (uint64_t)ino * DISKS + (uint64_t)d + 1;
    size_t i, cap;
    if (seen_n * 2 >= seen_cap) {
        uint64_t *t = calloc(cap = seen_cap ? seen_cap * 2 : 4096, sizeof(*t));
        if (!t) return 0;
        for (i = 0; i < seen_cap; i++)
            if (seen[i]) t[slot(t, cap, seen[i])] = seen[i];
        free(seen);
        seen = t;
        seen_cap = cap;
    }
    i = slot(seen, seen_cap, key);
    if (seen[i]) return 1;
    seen[i] = key;
    seen_n++;
    return 0;
}

static void inside(int dir, const char *pre, room sum);

/* p, looked up from the open folder at, and all that is in it. Links are not followed, and what is mounted in it from
 * elsewhere (LivePatch's farms) is left out. */
static void item(int at, const char *p, room sum) {
    struct stat st;
    int d = 0;
    if (fstatat(at, p, &st, AT_SYMLINK_NOFOLLOW) != 0) return;
    while (d < disks && st.st_dev != disk[d]) d++;
    if (d == disks || again(d, st.st_ino)) return;
    sum[d] += (long long)st.st_blocks * 512;
    if (S_ISDIR(st.st_mode)) inside(openat(at, p, O_RDONLY | O_DIRECTORY), "", sum);
}

/* What in the open folder dir (or -1) has a name that begins with pre. Closes it. */
static void inside(int dir, const char *pre, room sum) {
    DIR *d = dir < 0 ? NULL : fdopendir(dir);
    struct dirent *e;
    while (d && (e = readdir(d)))
        if (strcmp(e->d_name, ".") && strcmp(e->d_name, "..") && !strncmp(e->d_name, pre, strlen(pre)))
            item(dir, e->d_name, sum);
    if (d) closedir(d);
}

static void tree(const char *p, room sum) { item(AT_FDCWD, p, sum); }
static int folder(const char *p) { return open(p, O_RDONLY | O_DIRECTORY); }

/* The files in the cache folder of every app in dir: what Android deletes when it is asked to. */
static void caches(const char *dir, room sum) {
    char p[MAX_PATH];
    struct dirent *e;
    DIR *d = opendir(dir);
    while (d && (e = readdir(d))) {
        if (!strcmp(e->d_name, ".") || !strcmp(e->d_name, "..")) continue;
        if (snprintf(p, sizeof(p), "%s/cache", e->d_name) < (int)sizeof(p))
            inside(openat(dirfd(d), p, O_RDONLY | O_DIRECTORY), "", sum);
    }
    if (d) closedir(d);
}

/* An Android app on /data: its apk, libraries, compiled code and data. */
static void android_app(const char *name, room sum) {
    char p[MAX_PATH];
    snprintf(p, sizeof(p), "%s-", name);
    inside(folder(ANDROID_DATA "/app"), p, sum);
    inside(folder(ANDROID_DATA "/app-lib"), p, sum);
    snprintf(p, sizeof(p), "data@app@%s-", name);
    inside(folder(ANDROID_DATA "/dalvik-cache"), p, sum);
    snprintf(p, sizeof(p), ANDROID_DATA "/data/%s", name);
    tree(p, sum);
}

static void package(const char *id, room sum) {
    static const char *const at[] = {
        NEMESIS_ROOT "/apps/%s", NEMESIS_ROOT "/apps/.%s.old", NEMESIS_ROOT "/apps/.%s.old.del",
        NEMESIS_ROOT "/livepatch/pkg/%s", NEMESIS_ROOT "/livepatch/work/%s",
        NEMESIS_LOGS "/%s", NEMESIS_LOGS "/livepatch-%s.log", NEMESIS_LOGS "/livepatch-%s.log.1", SETTINGS_DIR "/%s"};
    char p[MAX_PATH], apps[4096], *a;
    size_t i;
    for (i = 0; i < sizeof(at) / sizeof(at[0]); i++) {
        snprintf(p, sizeof(p), at[i], id);
        tree(p, sum);
    }
    pkg_apks(id, apps, sizeof(apps));
    for (a = strtok(apps, "\n"); a; a = strtok(NULL, "\n")) android_app(a, sum);
}

static pkg_rec *pkgs;
static int npkgs;
static room *used, nemesis;

/* One file LivePatch made, in equal parts for the packages that patch it; a locked one is NEMESIS's own. */
static void output(const char *path, const char *const *ids, int n) {
    room all = {0, 0};
    int i, k, d;
    tree(path, all);
    for (d = 0; d < DISKS; d++) {
        long long part = n ? all[d] / n : 0;
        nemesis[d] += all[d];
        for (k = 0; k < n; k++)
            for (i = 0; i < npkgs; i++)
                if (!pkgs[i].locked && !strcmp(pkgs[i].id, ids[k])) {
                    used[i][d] += part;
                    nemesis[d] -= part;
                }
    }
}

static void start(void) {
    struct stat st;
    disks = 0;
    if (stat(ANDROID_DATA, &st) == 0) disk[disks++] = st.st_dev;
    if (disks && stat(STORAGE_DIR, &st) == 0 && st.st_dev != disk[DATA]) disk[disks++] = st.st_dev;
    free(seen);
    seen = NULL;
    seen_n = seen_cap = 0;
}

static long long cached(void) {
    room sum = {0, 0};
    start();
    caches(ANDROID_DATA "/data", sum);
    caches(ANDROID_DATA "/media/0/Android/data", sum);
    return sum[DATA];
}

/* Android's own way: it deletes cached files until that much is free, so all of them. pm says nothing and exits 0
 * either way. */
static int clear_cache(void) {
    long long had = cached(), left;
    if (framework_up()) run_cmd("/system/bin/pm trim-caches 999G >/dev/null 2>&1");
    left = cached();
    if (had && left >= had) {
        fprintf(stderr, "Android did not clear the cache\n");
        return 1;
    }
    log_msg("storage: cache cleared, %lld of %lld bytes left", left, had);
    printf("ok\n");
    return 0;
}

/* "cache|", "nemesis|" and "package|<id>|" lines, each with its bytes on /data and on NEMESIS storage. */
int cmd_storage(int argc, char **argv) {
    long long cache;
    int i;
    if (argc > 0 && !strcmp(argv[0], "clear-cache")) return clear_cache();
    if (argc > 0) {
        fprintf(stderr, "usage: nemesis storage [clear-cache]\n");
        return 1;
    }
    cache = cached(); /* first: a package's app does not count its own */
    pkg_list_load(&pkgs, &npkgs);
    used = calloc((size_t)npkgs + 1, sizeof(*used));
    if (!used) return 1;
    lp_outputs(output);
    for (i = 0; i < npkgs; i++) package(pkgs[i].id, pkgs[i].locked ? nemesis : used[i]);
    tree(NEMESIS_ROOT, nemesis);
    tree(NEMESIS_TMP, nemesis);
    android_app(MANAGER_PKG, nemesis);
    tree(ANDROID_DATA "/dalvik-cache/system@app@NEMESIS.apk@classes.dex", nemesis);
    printf("cache|%lld|0\nnemesis|%lld|%lld\n", cache, nemesis[DATA], nemesis[OWN]);
    for (i = 0; i < npkgs; i++)
        if (!pkgs[i].locked) printf("package|%s|%lld|%lld\n", pkgs[i].id, used[i][DATA], used[i][OWN]);
    free(used);
    free(pkgs);
    fflush(stdout);
    return 0;
}
