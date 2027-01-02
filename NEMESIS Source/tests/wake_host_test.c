/* What the daemons sleep on (native/wake.c), with the host's own inotify, signals and mounts.
 * Build: make test-wake */
#include "../native/nemesis.h"

#include <sched.h>
#include <signal.h>
#include <sys/mount.h>
#include <sys/wait.h>
#include <time.h>

int storage_up(void) { return 0; } /* util.c's ensure_dirs */

static int failed, passed;

static void check(int ok, const char *what) {
    if (ok) {
        passed++;
        return;
    }
    failed++;
    fprintf(stderr, "FAIL: %s\n", what);
}

static int waited(long ms, long from, long to, int want) {
    long long t = mono_ms();
    int told = wake_wait(ms);
    t = mono_ms() - t;
    if (told != want || t < from || t > to) fprintf(stderr, "  told %d after %lld ms\n", told, t);
    return told == want && t >= from && t <= to;
}

/* A child that does what after ms, and ends. */
static pid_t later(int ms, void (*what)(const char *), const char *arg) {
    pid_t pid = fork();
    if (pid) return pid;
    rest_ms(ms);
    if (what) what(arg);
    _exit(0);
}

static void writes(const char *p) { append_file(p, "x\n"); }
static void renames(const char *p) {
    char tmp[300];
    snprintf(tmp, sizeof(tmp), "%s.tmp", p);
    write_file(tmp, "y\n", 0644);
    rename(tmp, p);
}
static void takes_off(const char *p) { unlink(p); }
static void writes_to(const char *fd) { _exit(write(*(const int *)fd, "x", 1) != 1); }

static long cpu_ms(void) {
    return (long)(clock() * 1000 / CLOCKS_PER_SEC);
}

/* In a mount namespace of its own. 2: the host does not let us. */
static int mounts_tell(const char *dir) {
    int st;
    pid_t pid = fork();
    if (pid == 0) {
        int a, b, c;
        if (unshare(CLONE_NEWNS) != 0 || mount(NULL, "/", NULL, MS_REC | MS_PRIVATE, NULL) != 0) _exit(2);
        wake_mounts();
        a = waited(150, 140, 1000, 0);
        if (mount("none", dir, "tmpfs", 0, NULL) != 0) _exit(2);
        b = waited(2000, 0, 200, 1) && waited(150, 140, 1000, 0);
        umount2(dir, MNT_DETACH);
        c = waited(2000, 0, 200, 1) && waited(150, 140, 1000, 0);
        _exit(!(a && b && c));
    }
    waitpid(pid, &st, 0);
    return WIFEXITED(st) ? WEXITSTATUS(st) : 1;
}

int main(void) {
    char dir[] = "/tmp/nemesis-wake-XXXXXX", f[64], none[64];
    long long t;
    long cpu;
    pid_t pid;
    int st, i, p[2], q[2];
    if (!mkdtemp(dir)) return 1;
    snprintf(f, sizeof(f), "%s/a", dir);
    snprintf(none, sizeof(none), "%s/none", dir);

    check(waited(200, 190, 1000, 0), "nothing asked for: the time passes");

    wake_dir(none);
    wake_dir(dir);
    check(wake_sure(), "a folder that is not there is no reason for doubt");
    pid = later(200, writes, f);
    check(waited(3000, 150, 1500, 1), "a file written");
    waitpid(pid, NULL, 0);
    check(waited(200, 190, 1000, 0), "told once");
    writes(f);
    check(waited(200, 190, 1000, 0), "and only once until it is asked for again");
    wake_dir(dir);
    for (i = 0; i < 1000; i++) writes(f);
    check(waited(200, 0, 50, 1) && waited(200, 190, 1000, 0), "a thousand writes are told as one");
    wake_dir(dir);
    pid = later(100, renames, f);
    check(waited(3000, 50, 1500, 1), "a file replaced by rename");
    waitpid(pid, NULL, 0);
    wake_dir(dir);
    pid = later(100, takes_off, f);
    check(waited(3000, 50, 1500, 1), "a file deleted");
    waitpid(pid, NULL, 0);
    wake_dir(dir);
    writes(f);
    check(waited(3000, 0, 50, 1), "what happens before the wait is told too");

    wake_child();
    pid = later(200, NULL, NULL);
    check(waited(3000, 150, 1500, 1), "a child that ends");
    check(waitpid(pid, &st, WNOHANG) == pid, "it is left to be waited for");
    check(waited(200, 190, 1000, 0), "told once as well");
    pid = later(100, NULL, NULL);
    t = mono_ms();
    rest_ms(400);
    check(mono_ms() - t >= 400, "rest_ms is not cut short by a signal");
    check(waited(200, 0, 50, 1), "and the signal is not lost");
    waitpid(pid, NULL, 0);

    check(pipe(p) == 0 && pipe(q) == 0, "two pipes");
    wake_fd(p[0]);
    wake_fd(q[0]);
    check(waited(200, 190, 1000, 0), "nothing to read yet on what was given");
    pid = later(100, writes_to, (const char *)&q[1]);
    check(waited(3000, 50, 1500, 1), "something to read");
    check(waitpid(pid, &st, 0) == pid && waited(200, 0, 50, 1) && waited(200, 0, 50, 1), "told until it is read");
    check(read(q[0], none, 8) == 1 && waited(200, 190, 1000, 0) && wake_sure(), "and no longer");

    /* A parent's end: this child is the parent, its own child writes down that it was told. */
    snprintf(none, sizeof(none), "%s/told", dir);
    pid = fork();
    if (pid == 0) {
        if (fork() == 0) {
            wake_child();
            wake_wait(1); /* what this fork took over */
            if (wake_wait(5000)) write_file(none, "1", 0644);
            _exit(0);
        }
        rest_ms(300);
        _exit(0);
    }
    waitpid(pid, NULL, 0);
    for (i = 0; i < 40 && !is_file(none); i++) rest_ms(50);
    check(is_file(none), "the parent's end");
    wake_wait(100);

    st = mounts_tell(dir);
    if (st == 2) puts("wake: mounts not tried, this host allows no namespace");
    else check(st == 0, "a mount and an unmount, each told once");

    /* The inotify descriptor goes bad: no spinning, and the loops are told to go by the clock. */
    for (i = 3; i < 64; i++) close(i);
    cpu = cpu_ms();
    wake_wait(300);
    wake_wait(300);
    check(!wake_sure(), "a source that is gone gives doubt");
    check(waited(300, 290, 1000, 0) && cpu_ms() - cpu < 100, "and no spinning");
    unlink(none);
    unlink(f);
    check(rmdir(dir) == 0, "nothing else is left");
    printf("wake: %d passed, %d failed\n", passed, failed);
    return failed != 0;
}
