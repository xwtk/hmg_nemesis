/* packages.db and services.db are read, changed and written whole, by several nemesis processes at once:
 * every pkg-list seeds the core packages again. Host-tested in tests/db_host_test.c. */
#include "nemesis.h"

#include <sys/file.h>

static int held;                /* locks this process holds */
static char unsynced[MAX_PATH]; /* a db written under one, its folder not synced yet */

static int sync_folder(const char *path) {
    char dir[MAX_PATH], *sl;
    int fd, r;
    snprintf(dir, sizeof(dir), "%s", path);
    sl = strrchr(dir, '/');
    if (!sl) snprintf(dir, sizeof(dir), ".");
    else *(sl == dir ? sl + 1 : sl) = 0;
    fd = open(dir, O_RDONLY | O_CLOEXEC);
    if (fd < 0) return -1;
    r = fsync(fd);
    close(fd);
    return r;
}

static void sync_unsynced(void) {
    if (unsynced[0]) sync_folder(unsynced);
    unsynced[0] = 0;
}

/* Waits up to 3 s: a holder only reads and writes a small file. Past that it is -1 and the caller goes on
 * unlocked, as before, rather than hang a pkg-list the Manager is waiting for. */
int db_lock(const char *lock_path) {
    int i, fd = open(lock_path, O_CREAT | O_RDONLY | O_CLOEXEC, 0644);
    if (fd < 0) return -1;
    for (i = 0; i < 300; i++) {
        if (flock(fd, LOCK_EX | LOCK_NB) == 0) {
            held++;
            return fd;
        }
        if (errno != EWOULDBLOCK && errno != EINTR) break;
        usleep(10000);
    }
    close(fd);
    return -1;
}

void db_unlock(int fd) {
    if (fd < 0) return;
    close(fd);
    if (held > 0 && --held == 0) sync_unsynced();
}

static int same_text(const char *path, const char *text, size_t len) {
    char *buf;
    size_t got = 0;
    int same;
    FILE *f = fopen(path, "r");
    if (!f) return 0;
    buf = malloc(len + 1);
    if (buf) got = fread(buf, 1, len + 1, f);
    fclose(f);
    same = buf && got == len && !memcmp(buf, text, len);
    free(buf);
    return same;
}

/* A temp file beside it, synced, then renamed over it: a reader opens the old file or the new one, never
 * one cut short, and power loss leaves one of the two (a full partition: the old one). The same text is
 * not written again, only given its mode. */
/* chmod only when the mode is wrong: one that changes nothing still rewrites the inode's change time,
 * and some of these run every second or on every nemesis command. */
int set_mode(const char *path, mode_t mode) {
    struct stat st;
    if (stat(path, &st) == 0 && (st.st_mode & 07777) == (mode & 07777)) return 0;
    return chmod(path, mode);
}

/* 1 when it wrote, 0 when the text was there already. */
static int put_whole(const char *path, const char *text, mode_t mode) {
    char tmp[MAX_PATH];
    size_t len = strlen(text);
    FILE *f;
    int bad;
    if (same_text(path, text, len)) return set_mode(path, mode);
    snprintf(tmp, sizeof(tmp), "%s.%d.new", path, (int)getpid());
    f = fopen(tmp, "w");
    if (!f) return -1;
    bad = fwrite(text, 1, len, f) != len;
    bad |= fflush(f) != 0;
    bad |= fsync(fileno(f)) != 0;
    bad |= fchmod(fileno(f), mode) != 0;
    bad |= fclose(f) != 0;
    if (bad || rename(tmp, path) != 0) {
        unlink(tmp);
        return -1;
    }
    return 1;
}

int write_whole(const char *path, const char *text, mode_t mode) {
    int r = put_whole(path, text, mode);
    return r > 0 ? 0 : r;
}

/* The folder too, or a power cut can bring the old list back after the change: a package installed seconds before it
 * was gone from packages.db while its LivePatch rows, synced, stayed. Under a db lock that waits until the lock is
 * let go, so the lock is held no longer than before. */
int db_write(const char *path, const char *text) {
    static int at_exit;
    int r = put_whole(path, text, 0644);
    if (r <= 0) return r;
    if (!held) return sync_folder(path);
    if (unsynced[0] && strcmp(unsynced, path)) sync_unsynced();
    snprintf(unsynced, sizeof(unsynced), "%s", path);
    if (!at_exit++) atexit(sync_unsynced);
    return 0;
}

static int svc_of(const char *qname, const char *id) {
    size_t n = strlen(id);
    return !strncmp(qname, id, n) && qname[n] == '/';
}

/* Puts add in list in place of id's services and returns the new count, -1 without memory. They keep their
 * place when only NEMESIS's own services come after it, else they go last. So seeding the two core packages
 * again, on every boot and pkg-list, gives the same list and nothing is written, and svcmgr, which starts
 * services in this order, still starts the packages' before NEMESIS's own. */
int svc_list_put(svc_rec **list, int n, const char *id, const svc_rec *add, int nadd) {
    svc_rec *l = *list;
    int i, w = 0, at = -1;
    for (i = 0; i < n; i++) {
        if (svc_of(l[i].qname, id)) {
            if (at < 0) at = w;
            continue;
        }
        if (!svc_of(l[i].qname, LOCKED_ID) && !svc_of(l[i].qname, MONITOR_ID)) at = -1;
        l[w++] = l[i];
    }
    if (nadd < 1) return w;
    if (at < 0) at = w;
    l = realloc(l, (size_t)(w + nadd) * sizeof(*l));
    if (!l) return -1;
    memmove(l + at + nadd, l + at, (size_t)(w - at) * sizeof(*l));
    memcpy(l + at, add, (size_t)nadd * sizeof(*l));
    *list = l;
    return w + nadd;
}
