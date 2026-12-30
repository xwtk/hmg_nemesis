/* Bulky NEMESIS data lives on /oem_data (3 GiB, otherwise nearly empty) instead of /data (1 GiB,
 * shared with every app). /oem_data/nemesis is bound on /data/nemesis/storage and the old paths
 * become links into it, so no path anyone uses changes. Factory reset wipes both partitions alike.
 *
 * Init makes /oem_data 0777 without the sticky bit, so any app can swap the name. The directory is
 * opened without following links, checked (root's, nobody else may write) and that open directory
 * is what gets bound; renames in /oem_data after that change nothing. */
#include "nemesis.h"
#include <dirent.h>
#include <sys/file.h>
#include <sys/mount.h>
#include <sys/statfs.h>
#include <time.h>

#define STORAGE_LOCK NEMESIS_ROOT "/storage.lock"
#define STORAGE_WARNED "/dev/.nemesis-storage-warned"
#define STORAGE_TRIED "/dev/.nemesis-storage-tried" /* copies are tried once a boot, not by every command */

static const struct {
    const char *rel;
    mode_t mode;
    int keep; /* 0: recreated empty instead of copied */
} MOVED[] = {
    {"apps", 0755, 1},
    {"logs", 0777, 1},
    {"livepatch/out", 0711, 1},
    {"livepatch/pkg", 0700, 1},
    {"livepatch/work", 0700, 1},
    {"livepatch/cache", 0700, 0}, /* refilled on demand; its hardlinks to out/ would double on a copy */
    {"livepatch/tmp", 0700, 0},
    {"queue-zips", 0755, 1},
    {"stage", 0755, 0},
};
#define N_MOVED (int)(sizeof(MOVED) / sizeof(MOVED[0]))

static int other_dev(const char *a, const char *b) {
    struct stat x, y;
    return stat(a, &x) == 0 && stat(b, &y) == 0 && x.st_dev != y.st_dev;
}

static int src_ok(int fd) {
    struct stat st;
    return fstat(fd, &st) == 0 && S_ISDIR(st.st_mode) && st.st_uid == 0 && !(st.st_mode & 022);
}

static int open_src(void) {
    char bad[MAX_PATH];
    int fd, tries;
    for (tries = 0; tries < 2; tries++) {
        mkdir(STORAGE_SRC, 0755);
        fd = open(STORAGE_SRC, O_RDONLY | O_DIRECTORY | O_NOFOLLOW | O_CLOEXEC);
        if (fd >= 0 && src_ok(fd)) {
            fchmod(fd, 0755);
            return fd;
        }
        if (fd >= 0) close(fd);
        snprintf(bad, sizeof(bad), "%s.bad-%ld", STORAGE_SRC, (long)time(NULL));
        log_msg("storage: %s is not root's or is writable by others, moved to %s", STORAGE_SRC, bad);
        if (rename(STORAGE_SRC, bad) != 0) return -1;
    }
    return -1;
}

static long long tree_bytes(const char *p) {
    struct stat st;
    long long n = 0;
    DIR *d;
    struct dirent *e;
    char c[MAX_PATH];
    if (lstat(p, &st) != 0) return 0;
    if (!S_ISDIR(st.st_mode)) return st.st_size;
    if (!(d = opendir(p))) return 0;
    while ((e = readdir(d))) {
        if (!strcmp(e->d_name, ".") || !strcmp(e->d_name, "..")) continue;
        snprintf(c, sizeof(c), "%s/%s", p, e->d_name);
        n += tree_bytes(c) + 4096;
    }
    closedir(d);
    return n;
}

/* copy_tree without its losses: links, owners and times are kept (Manager-owned logs, Logs page order). */
static int move_tree(const char *src, const char *dst) {
    struct stat st;
    struct timespec ts[2];
    char s[MAX_PATH], t[MAX_PATH];
    DIR *d;
    struct dirent *e;
    ssize_t n;
    int rc = 0;
    if (lstat(src, &st) != 0) return -1;
    if (S_ISLNK(st.st_mode)) {
        if ((n = readlink(src, s, sizeof(s) - 1)) < 0) return -1;
        s[n] = 0;
        if (symlink(s, dst) != 0) return -1;
    } else if (S_ISDIR(st.st_mode)) {
        if (mkdir(dst, 0700) != 0 || !(d = opendir(src))) return -1;
        while (!rc && (e = readdir(d))) {
            if (!strcmp(e->d_name, ".") || !strcmp(e->d_name, "..")) continue;
            snprintf(s, sizeof(s), "%s/%s", src, e->d_name);
            snprintf(t, sizeof(t), "%s/%s", dst, e->d_name);
            rc = move_tree(s, t);
        }
        closedir(d);
        if (rc) return rc;
    } else if (S_ISREG(st.st_mode)) {
        if (copy_file(src, dst, st.st_mode & 0777) != 0) return -1;
    } else {
        return 0; /* sockets and fifos are recreated by their owners */
    }
    lchown(dst, st.st_uid, st.st_gid);
    if (!S_ISLNK(st.st_mode)) chmod(dst, st.st_mode & 0777);
    ts[0] = st.st_atim;
    ts[1] = st.st_mtim;
    utimensat(AT_FDCWD, dst, ts, AT_SYMLINK_NOFOLLOW);
    return 0;
}

/* NEMESIS_ROOT/rel becomes a link to STORAGE_DIR/rel. Each step can be cut and resumed: the copy
 * goes to .part, the old directory is renamed to .old before the link and removed after it. */
static int move_one(const char *rel, mode_t mode, int keep, int try_move) {
    char path[MAX_PATH], dst[MAX_PATH], part[MAX_PATH], old[MAX_PATH], cur[MAX_PATH];
    struct stat st;
    struct statfs fs;
    ssize_t n;
    snprintf(path, sizeof(path), "%s/%s", NEMESIS_ROOT, rel);
    snprintf(dst, sizeof(dst), "%s/%s", STORAGE_DIR, rel);
    snprintf(part, sizeof(part), "%s.part", dst);
    snprintf(old, sizeof(old), "%s.old", path);
    if (lstat(path, &st) == 0 && S_ISLNK(st.st_mode)) {
        n = readlink(path, cur, sizeof(cur) - 1);
        if (n > 0 && (cur[n] = 0, !strcmp(cur, dst))) {
            if (!is_dir(dst) && mkdir(dst, mode) == 0) chmod(dst, mode);
            rm_rf(old);
            return 0;
        }
        unlink(path);
    } else if (lstat(path, &st) == 0 && S_ISDIR(st.st_mode)) {
        if (!try_move) return -1;
        if (keep) {
            long long need = tree_bytes(path);
            rm_rf(part);
            if (statfs(STORAGE_DIR, &fs) != 0 || (long long)fs.f_bavail * fs.f_bsize < need + (64LL << 20)) {
                log_msg("storage: no room on /oem_data for %s (%lld bytes), it stays on /data", rel, need);
                return -1;
            }
            if (move_tree(path, part) != 0) {
                log_msg("storage: copying %s failed errno=%d, it stays on /data", rel, errno);
                rm_rf(part);
                return -1;
            }
            sync(); /* the copies on disk before the link points at them and the originals go */
            rm_rf(dst);
            if (rename(part, dst) != 0) return -1;
        }
        rm_rf(old);
        if (rename(path, old) != 0) return -1;
    }
    if (!is_dir(dst)) {
        rm_rf(dst);
        if (mkdir(dst, mode) != 0) return -1;
        chmod(dst, mode);
    }
    if (symlink(dst, path) != 0) {
        log_msg("storage: link %s errno=%d", path, errno);
        return -1;
    }
    rm_rf(old);
    log_msg("storage: %s now on /oem_data", rel);
    return 0;
}

/* Room on /oem_data for every LivePatch folder still to copy, together (move_one checks one at a time). */
static int lp_fits(void) {
    char p[MAX_PATH];
    struct stat st;
    struct statfs fs;
    long long need = 0;
    int i;
    for (i = 0; i < N_MOVED; i++) {
        snprintf(p, sizeof(p), "%s/%s", NEMESIS_ROOT, MOVED[i].rel);
        if (!strncmp(MOVED[i].rel, "livepatch/", 10) && MOVED[i].keep && lstat(p, &st) == 0 && S_ISDIR(st.st_mode))
            need += tree_bytes(p);
    }
    if (!need) return 1;
    if (statfs(STORAGE_DIR, &fs) == 0 && (long long)fs.f_bavail * fs.f_bsize >= need + (64LL << 20)) return 1;
    log_msg("storage: no room on /oem_data for LivePatch (%lld bytes), it stays on /data", need);
    return 0;
}

/* The Manager's downloads (store, package updates, NEMESIS updates) land here, not in its cache on /data.
 * Its own uid and 0700: no other app can swap a zip between the Manager's hash check and root installing it.
 * Without this folder the Manager falls back to its cache. */
static void manager_downloads(void) {
    struct stat m, st;
    if (stat("/data/data/" MANAGER_PKG, &m) != 0 || !S_ISDIR(m.st_mode) || m.st_uid < 10000) return;
    if (lstat(STORAGE_DL, &st) == 0 && (!S_ISDIR(st.st_mode) || st.st_uid != m.st_uid)) rm_rf(STORAGE_DL); /* a reinstalled Manager's new uid */
    if (mkdir(STORAGE_DL, 0700) != 0 && errno != EEXIST) return;
    if (lstat(STORAGE_DL, &st) != 0 || !S_ISDIR(st.st_mode)) return;
    if (st.st_uid != m.st_uid || st.st_gid != m.st_uid) chown(STORAGE_DL, m.st_uid, m.st_uid);
    if ((st.st_mode & 07777) != 0700) chmod(STORAGE_DL, 0700);
}

int storage_up(void) {
    static int done;
    int lk, fd, i, tried, try_move, lp_skip = 0, lp_checked = 0, rc = 0;
    if (done || geteuid() != 0) return done ? 0 : -1;
    mkdir_p(NEMESIS_ROOT, 0755);
    lk = open(STORAGE_LOCK, O_RDWR | O_CREAT | O_CLOEXEC, 0600);
    if (lk >= 0) flock(lk, LOCK_EX);
    if (!other_dev(STORAGE_DIR, NEMESIS_ROOT)) {
        char lnk[MAX_PATH];
        struct stat st;
        if (!other_dev("/oem_data", "/") || (fd = open_src()) < 0) {
            snprintf(lnk, sizeof(lnk), "%s/%s", NEMESIS_ROOT, MOVED[0].rel);
            if (lstat(lnk, &st) == 0 && S_ISLNK(st.st_mode) && !path_exists(STORAGE_WARNED)) {
                write_file(STORAGE_WARNED, "", 0600);
                log_msg("storage: /oem_data is unavailable; packages and LivePatch outputs are missing until it is");
            }
            rc = -1;
            goto out;
        }
        mkdir_p(STORAGE_DIR, 0755);
        snprintf(lnk, sizeof(lnk), "/proc/self/fd/%d", fd);
        if (mount(lnk, STORAGE_DIR, NULL, MS_BIND, NULL) != 0) {
            log_msg("storage: bind %s errno=%d", STORAGE_SRC, errno);
            close(fd);
            rc = -1;
            goto out;
        }
        close(fd);
    }
    /* chmod too: the boot-apply caller may run under init's umask 077, and zygote walks these. */
    mkdir_p(NEMESIS_ROOT "/livepatch", 0711);
    chmod(NEMESIS_ROOT "/livepatch", 0711);
    mkdir_p(STORAGE_DIR "/livepatch", 0711);
    chmod(STORAGE_DIR "/livepatch", 0711);
    /* Copies run only before Android and LivePatch are up (watchdog start, first boot-apply). Live, the
     * old livepatch/out removed after the copy would empty farms bound from it, and an update that
     * runs this binary and then rolls back would leave links an older binary cannot follow. */
    tried = path_exists(STORAGE_TRIED);
    try_move = !tried && !system_server_running() && !lp_any_bound();
    if (!tried && !try_move) log_msg("storage: Android or LivePatch is up; moving to /oem_data waits for the next boot");
    for (i = 0; i < N_MOVED; i++) {
        /* LivePatch renames and hard-links between its folders, so they share one partition: once one
         * stays on /data (no room, a failed copy, or a boot that does not copy), the rest stay too. */
        int lp = !strncmp(MOVED[i].rel, "livepatch/", 10);
        if (lp && lp_skip) continue;
        if (lp && try_move && !lp_checked++ && !lp_fits()) {
            lp_skip = 1;
            rc = -1;
            continue;
        }
        if (move_one(MOVED[i].rel, MOVED[i].mode, MOVED[i].keep, try_move) != 0) {
            rc = -1;
            if (lp) lp_skip = 1;
        }
    }
    {
        struct stat ls; /* a 1.17.3 stage's leftovers; pkg.c keeps a link to STAGE_DIR here */
        if (try_move && lstat(NEMESIS_TMP "/stage", &ls) == 0 && S_ISDIR(ls.st_mode)) rm_rf(NEMESIS_TMP "/stage");
    }
    if (!tried) write_file(STORAGE_TRIED, "", 0600); /* a failed move stays on /data until the next boot */
    manager_downloads();
    done = 1;
out:
    if (lk >= 0) close(lk);
    return rc;
}

/* `nemesis wipe`: the links go with NEMESIS_ROOT, the data with its partition directory. */
void storage_wipe(void) {
    umount2(STORAGE_DIR, MNT_DETACH);
    rm_rf(STORAGE_SRC);
}
