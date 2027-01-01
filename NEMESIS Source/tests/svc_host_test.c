/* Host test for services in safe mode (native/svc.c): those of a package that uses LivePatch stay off, and only those. */
#include "../native/nemesis.h"

#undef PIDS_DIR
#define PIDS_DIR "out/svc/pids"
#include "../native/util.c"
#include "../native/svc.c"

static int waits; /* what lp_waits says: LivePatch is off */
static int fails;

static svc_rec recs[] = {
    {"patched/keep", "sh", "out/svc/keep.sh", "root", "restart"},
    {"patched/once", "sh", "out/svc/keep.sh", "root", "once"},
    {"plain/keep", "sh", "out/svc/keep.sh", "root", "restart"},
};

int lp_waits(void) {
    return waits;
}

int lp_uses(const char *id) {
    return !strcmp(id, "patched");
}

int svc_list_load(svc_rec **out, int *n) {
    *n = 3;
    *out = malloc(sizeof(recs));
    memcpy(*out, recs, sizeof(recs));
    return 0;
}

/* The rest of what the daemons call; none of it runs here. */
int storage_up(void) { return 0; }
int update_cut(void) { return 0; }
int su_listen(int fds[2]) { (void)fds; return 0; }
int su_poll(int fds[2], int n, int ms) { (void)fds; (void)n; (void)ms; return 0; }
void lp_boot_ok(void) {}
void lp_wrapper_first_start(void) {}
void modem_tick(void) {}
void pkg_logs_sweep(void) {}
void queue_scan_boot(void) {}
int seed_core_packages(void) { return 0; }
void host_state_android_up(void) {}
void host_state_boot_apply(void) {}

static void check(int ok, const char *what) {
    if (!ok) fails++;
    printf("%s  %s\n", ok ? "ok  " : "FAIL", what);
}

/* The service as svc_start leaves it: running, with its pidfile. The host has no /system/bin/sh. */
static pid_t runs(const svc_rec *s) {
    char p[MAX_PATH];
    pid_t pid = fork();
    if (pid == 0) {
        execl("/bin/sh", "sh", s->path, (char *)NULL);
        _exit(127);
    }
    usleep(100000);
    pid_path_for(p, sizeof(p), s->qname);
    write_pidfile(p, pid);
    return pid;
}

static int ended(pid_t pid) {
    return waitpid(pid, NULL, WNOHANG) == pid;
}

/* A pid file is written again and again while it is read: how often the process looks gone. */
static int looks_gone(void) {
    int i, gone = 0;
    pid_t me = getpid(), pid;
    write_pidfile("out/svc/race", me);
    pid = fork();
    if (pid == 0)
        for (;;) write_pidfile("out/svc/race", me);
    for (i = 0; i < 50000; i++) {
        char b[96];
        gone += read_file("out/svc/race", b, sizeof(b)) < 0 || atoi(b) != me;
    }
    kill(pid, SIGKILL);
    waitpid(pid, NULL, 0);
    return gone;
}

int main(void) {
    const svc_rec *lp = &recs[0], *once = &recs[1], *plain = &recs[2];
    pid_t a, b;
    int i;
    mkdir_p("out/svc/pids", 0755);
    write_file("out/svc/keep.sh", "while :; do sleep 1; done\n", 0755);
    for (i = 0; i < 3; i++) svc_forget(recs[i].qname);
    a = runs(lp);
    b = runs(plain);
    check(svc_proc_ok(lp) && svc_proc_ok(plain), "both services run");

    check(!svc_hold(lp) && !svc_hold(plain) && svc_proc_ok(lp), "no safe mode: nothing is held");

    waits = 1;
    check(svc_hold(lp) && ended(a) && !svc_proc_ok(lp), "safe mode: the LivePatch package's service is stopped");
    check(svc_marked(lp->qname, ".deferred") && !svc_marked(lp->qname, ".stopped"), "and is to start again by itself");
    check(!svc_hold(plain) && svc_proc_ok(plain), "another package's service runs on");
    check(!svc_hold(once), "one that runs once is not held");

    svc_forget(lp->qname);
    check(svc_start(lp->qname) == 0 && !svc_proc_ok(lp) && svc_marked(lp->qname, ".deferred"),
          "an install in safe mode: its service waits");
    check(svc_start_ex(lp->qname, 1) == 1 && !svc_proc_ok(lp), "started by hand: refused");

    svc_mark(lp->qname, ".deferred", 0);
    svc_mark(lp->qname, ".stopped", 1);
    check(svc_hold(lp) && svc_marked(lp->qname, ".stopped") && !svc_marked(lp->qname, ".deferred"),
          "one the user stopped stays stopped afterwards");

    waits = 0;
    check(!svc_hold(lp), "LivePatch is back: no longer held");
    kill(b, SIGKILL);

    svc_forget(plain->qname);
    a = fork();
    if (a == 0) {
        svc_installing(plain->qname);
        for (;;) pause();
    }
    usleep(100000);
    check(svc_off(plain->qname), "its install is at the postinstall: svcmgr leaves it alone");
    kill(a, SIGKILL);
    waitpid(a, NULL, 0);
    check(!svc_off(plain->qname), "that install died: svcmgr starts it");
    svc_mark(plain->qname, ".stopped", 1);
    check(svc_off(plain->qname), "one the user stopped stays off");

    check(looks_gone() == 0, "its pid file is written anew: no reader takes it for gone");

    if (fails) printf("svc: %d FAILED\n", fails);
    else puts("ALL SERVICE TESTS PASSED");
    return fails != 0;
}
