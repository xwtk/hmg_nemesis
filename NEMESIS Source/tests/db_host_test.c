/* db.c on the host: whole-file writes, the same text not written again, the lock, and the services' order. Build: make test-db */
#include "../native/nemesis.h"

#include <dirent.h>
#include <sys/time.h>
#include <sys/wait.h>

static int failed, passed;
static char dir[256];

static void check(int ok, const char *what) {
    if (ok) {
        passed++;
        return;
    }
    failed++;
    fprintf(stderr, "FAIL: %s\n", what);
}

static size_t slurp(const char *path, char *buf, size_t cap) {
    size_t n = 0;
    FILE *f = fopen(path, "r");
    if (f) {
        n = fread(buf, 1, cap - 1, f);
        fclose(f);
    }
    buf[n] = 0;
    return n;
}

static void lines(char *out, size_t cap, int count, char tag) {
    size_t used = 0;
    int i;
    out[0] = 0;
    for (i = 0; i < count; i++) used += snprintf(out + used, cap - used, "pkg.%c%d|Package %d|0|application\n", tag, i, i);
}

static int temp_files_left(void) {
    int n = 0;
    struct dirent *e;
    DIR *d = opendir(dir);
    if (!d) return -1;
    while ((e = readdir(d)))
        if (strstr(e->d_name, ".new")) n++;
    closedir(d);
    return n;
}

static int same_ctime(const struct stat *a, const struct stat *b) {
    return a->st_ctim.tv_sec == b->st_ctim.tv_sec && a->st_ctim.tv_nsec == b->st_ctim.tv_nsec;
}

static void test_write(void) {
    char path[300], buf[256];
    struct stat a, b;
    snprintf(path, sizeof(path), "%s/write.db", dir);
    check(db_write(path, "a|A|0|application\n") == 0, "a new file is written");
    slurp(path, buf, sizeof(buf));
    check(!strcmp(buf, "a|A|0|application\n"), "it holds the text");
    check(stat(path, &a) == 0 && (a.st_mode & 0777) == 0644, "mode 0644");
    check(db_write(path, "a|A|0|application\n") == 0 && stat(path, &b) == 0 && a.st_ino == b.st_ino,
          "the same text is not written again");
    check(db_write(path, "a|A|0|application\nb|B|0|service\n") == 0 && stat(path, &b) == 0 && a.st_ino != b.st_ino,
          "new text replaces the file");
    slurp(path, buf, sizeof(buf));
    check(!strcmp(buf, "a|A|0|application\nb|B|0|service\n"), "it holds the new text");
    check(db_write(path, "") == 0 && slurp(path, buf, sizeof(buf)) == 0, "an empty list is written too");
    check(temp_files_left() == 0, "no temp file is left");
    /* seed_core's service script: its own mode, and an unchanged script is only given that mode back. */
    snprintf(path, sizeof(path), "%s/svc.sh", dir);
    check(write_whole(path, "#!/system/bin/sh\n", 0755) == 0 && stat(path, &a) == 0 && (a.st_mode & 0777) == 0755,
          "write_whole sets the mode it is given");
    chmod(path, 0600);
    check(write_whole(path, "#!/system/bin/sh\n", 0755) == 0 && stat(path, &b) == 0 && a.st_ino == b.st_ino &&
              (b.st_mode & 0777) == 0755,
          "unchanged text keeps the file and gets its mode back");
    usleep(20000);
    check(write_whole(path, "#!/system/bin/sh\n", 0755) == 0 && stat(path, &a) == 0 && same_ctime(&a, &b),
          "unchanged text and mode: the file is not touched at all");
    unlink(path);
}

/* A chmod that changes nothing still writes the inode; set_mode leaves a right mode alone. */
static void test_set_mode(void) {
    char path[300];
    struct stat a, b;
    snprintf(path, sizeof(path), "%s/session", dir);
    mkdir(path, 0700);
    check(set_mode(path, 0777) == 0 && stat(path, &a) == 0 && (a.st_mode & 07777) == 0777, "a wrong mode is set");
    usleep(20000);
    chmod(path, 0777);
    check(stat(path, &b) == 0 && !same_ctime(&a, &b), "(a plain chmod to the same mode changes the inode)");
    usleep(20000);
    check(set_mode(path, 0777) == 0 && stat(path, &a) == 0 && same_ctime(&a, &b), "a right mode: nothing written");
    rmdir(path);
    check(set_mode(path, 0777) != 0, "a missing path fails, as chmod does");
    snprintf(path, sizeof(path), "%s/nemesis", dir);
    write_whole(path, "x", 0755);
    check(set_mode(path, 04755) == 0 && stat(path, &a) == 0 && (a.st_mode & 07777) == 04755, "the set-user-id bit is set");
    usleep(20000);
    check(set_mode(path, 04755) == 0 && stat(path, &b) == 0 && same_ctime(&a, &b), "and then left alone");
    check(set_mode(path, 0755) == 0 && stat(path, &b) == 0 && (b.st_mode & 07777) == 0755, "and taken off when asked");
    unlink(path);
}

/* A writer swaps two lists as fast as it can; every read must be one of them, whole. */
static void test_readers_see_whole_files(void) {
    static char x[64 * 1024], y[64 * 1024], got[64 * 1024];
    char path[300], what[128];
    int i, reads = 0, bad = 0, st;
    pid_t pid;
    snprintf(path, sizeof(path), "%s/swap.db", dir);
    lines(x, sizeof(x), 300, 'x');
    lines(y, sizeof(y), 500, 'y');
    db_write(path, x);
    pid = fork();
    if (pid == 0) {
        for (i = 0; i < 3000; i++) db_write(path, i % 2 ? y : x);
        _exit(0);
    }
    while (waitpid(pid, &st, WNOHANG) == 0) {
        slurp(path, got, sizeof(got));
        reads++;
        if (strcmp(got, x) && strcmp(got, y)) bad++;
    }
    snprintf(what, sizeof(what), "every read was a whole list (%d of %d were not)", bad, reads);
    check(bad == 0 && reads > 0, what);
    check(temp_files_left() == 0, "no temp file is left after the swaps");
}

/* Four processes each add 1 to a count 200 times under the lock: no change is lost. */
static void test_lock_keeps_every_change(void) {
    char path[300], lock[300], buf[64], what[128];
    int k, i, st, total;
    snprintf(path, sizeof(path), "%s/count.db", dir);
    snprintf(lock, sizeof(lock), "%s/db.lock", dir);
    db_write(path, "0\n");
    for (k = 0; k < 4; k++) {
        if (fork() == 0) {
            for (i = 0; i < 200; i++) {
                int fd = db_lock(lock);
                if (fd < 0) _exit(1);
                slurp(path, buf, sizeof(buf));
                snprintf(buf, sizeof(buf), "%d\n", atoi(buf) + 1);
                db_write(path, buf);
                db_unlock(fd);
            }
            _exit(0);
        }
    }
    for (k = 0; k < 4; k++) {
        wait(&st);
        check(WIFEXITED(st) && WEXITSTATUS(st) == 0, "each process had the lock every time");
    }
    slurp(path, buf, sizeof(buf));
    total = atoi(buf);
    snprintf(what, sizeof(what), "800 changes, none lost: %d", total);
    check(total == 800, what);
}

/* Held elsewhere for longer than the wait: -1 after about 3 s, not a hang. Not passed to a child. */
static void test_lock_gives_up(void) {
    char lock[300];
    int fd, st;
    snprintf(lock, sizeof(lock), "%s/db.lock", dir);
    fd = db_lock(lock);
    check(fd >= 0, "the lock is had");
    check(fd >= 0 && (fcntl(fd, F_GETFD) & FD_CLOEXEC), "close-on-exec, so a started process can't keep it");
    if (fork() == 0) {
        struct timeval a, b;
        long ms;
        int other;
        gettimeofday(&a, NULL);
        other = db_lock(lock);
        gettimeofday(&b, NULL);
        ms = (b.tv_sec - a.tv_sec) * 1000 + (b.tv_usec - a.tv_usec) / 1000;
        _exit(other < 0 && ms >= 2500 && ms < 6000 ? 0 : 1);
    }
    wait(&st);
    check(WIFEXITED(st) && WEXITSTATUS(st) == 0, "a second holder gives up after about 3 s");
    db_unlock(fd);
    fd = db_lock(lock);
    check(fd >= 0, "free again once let go");
    db_unlock(fd);
}

static svc_rec svc(const char *id, const char *name) {
    svc_rec s;
    memset(&s, 0, sizeof(s));
    snprintf(s.qname, sizeof(s.qname), "%s/%s", id, name);
    return s;
}

static int put(svc_rec **list, int n, const char *id, int count) {
    svc_rec add[3];
    int i;
    for (i = 0; i < count; i++) add[i] = svc(id, i == 0 ? "one" : i == 1 ? "two" : "three");
    return svc_list_put(list, n, id, add, count);
}

/* What pkg-list, the watchdog and svcmgr do each time. */
static int seed(svc_rec **list, int n) {
    return put(list, put(list, n, LOCKED_ID, 1), MONITOR_ID, 1);
}

static const char *names(const svc_rec *list, int n) {
    static char out[4096];
    size_t used = 0;
    int i;
    out[0] = 0;
    for (i = 0; i < n && used < sizeof(out); i++)
        used += snprintf(out + used, sizeof(out) - used, "%s%s", i ? " " : "", list[i].qname);
    return out;
}

static void test_seeding_keeps_the_list(void) {
    static const char core[] = "usb-handler/one nemesis.update-monitor/one";
    char want[256];
    svc_rec *list = NULL;
    int n = seed(&list, 0);
    check(!strcmp(names(list, n), core), "a new list holds the two core packages");
    n = put(&list, n, "pkg.a", 2);
    n = put(&list, n, "pkg.b", 1);
    n = seed(&list, n);
    snprintf(want, sizeof(want), "pkg.a/one pkg.a/two pkg.b/one %s", core);
    check(!strcmp(names(list, n), want), "installed packages come before the core ones");
    n = put(&list, n, LOCKED_ID, 1);
    check(!strcmp(names(list, n), want), "seeding the first core package again changes nothing");
    n = put(&list, n, MONITOR_ID, 1);
    check(!strcmp(names(list, n), want), "nor does the second");
    n = put(&list, n, "pkg.b", 2);
    snprintf(want, sizeof(want), "pkg.a/one pkg.a/two pkg.b/one pkg.b/two %s", core);
    check(!strcmp(names(list, n), want), "an updated package's services stay together");
    n = put(&list, n, "pkg", 1);
    check(n == 7, "an id that starts another package's id doesn't touch its services");
    n = put(&list, n, "pkg.a", 0);
    check(n == 5 && !strstr(names(list, n), "pkg.a/"), "a package without services loses its old ones");
    free(list);
}

/* As it was: every package's services go last, so each seeding moved the core ones. */
static int put_last(svc_rec *list, int n, const char *id, int count) {
    size_t len = strlen(id);
    int i, w = 0;
    for (i = 0; i < n; i++)
        if (strncmp(list[i].qname, id, len) || list[i].qname[len] != '/') list[w++] = list[i];
    for (i = 0; i < count; i++) list[w++] = svc(id, i == 0 ? "one" : i == 1 ? "two" : "three");
    return w;
}

/* svcmgr starts services in file order. Installs, updates and removals leave the same order as before. */
static void test_same_start_order(void) {
    svc_rec *list = NULL, old[64];
    int n = 0, m = 0, step, i, differ = 0, moved = 0;
    char id[16], what[128], before[4096];
    srand(1);
    for (step = 0; step < 20000; step++) {
        for (i = rand() % 3; i >= 0; i--) {
            int count = rand() % 4;
            snprintf(id, sizeof(id), "pkg.%d", rand() % 12);
            n = put(&list, n, id, count);
            m = put_last(old, m, id, count);
        }
        n = seed(&list, n);
        m = put_last(old, put_last(old, m, LOCKED_ID, 1), MONITOR_ID, 1);
        snprintf(before, sizeof(before), "%s", names(list, n));
        if (n != m || strcmp(before, names(old, m))) differ++;
        n = put(&list, n, LOCKED_ID, 1);
        if (strcmp(before, names(list, n))) moved++;
        n = put(&list, n, MONITOR_ID, 1);
        if (strcmp(before, names(list, n))) moved++;
    }
    snprintf(what, sizeof(what), "the start order is as before (%d of %d differ)", differ, step);
    check(differ == 0, what);
    snprintf(what, sizeof(what), "seeding again moves nothing (%d of %d did)", moved, 2 * step);
    check(moved == 0, what);
    free(list);
}

int main(void) {
    snprintf(dir, sizeof(dir), "/tmp/nemesis-db-test-%d", (int)getpid());
    mkdir(dir, 0755);
    test_write();
    test_set_mode();
    test_readers_see_whole_files();
    test_lock_keeps_every_change();
    test_lock_gives_up();
    test_seeding_keeps_the_list();
    test_same_start_order();
    {
        char cmd[300];
        snprintf(cmd, sizeof(cmd), "rm -rf %s", dir);
        if (system(cmd) != 0) fprintf(stderr, "could not remove %s\n", dir);
    }
    printf("%d passed, %d failed\n", passed, failed);
    return failed ? 1 : 0;
}
