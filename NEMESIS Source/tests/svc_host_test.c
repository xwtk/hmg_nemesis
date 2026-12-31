/* Host test for services (native/svc.c). Safe mode: those of a package that uses LivePatch stay off, and only those.
 * svcmgr: it restarts what ends, gives up on what keeps crashing, honours a stop, and rests while nothing happens. */
#define _GNU_SOURCE /* posix_openpt */
#include "../native/nemesis.h"

#include <sys/mman.h>
#include <sys/system_properties.h>

#undef NEMESIS_ROOT
#undef NEMESIS_LOGS
#undef NEMESIS_LOGFILE
#undef PIDS_DIR
#undef SM_PIDFILE
#undef WD_PIDFILE
#undef BIN_PATH
#undef LOG_MAX_BYTES
#undef SVC_STABLE_SEC
#define NEMESIS_ROOT "out/svc"
#define NEMESIS_LOGS "out/svc/logs"
#define NEMESIS_LOGFILE "out/svc/nemesis.log"
#define PIDS_DIR "out/svc/pids"
#define SM_PIDFILE "out/svc/svcmgr.pid"
#define WD_PIDFILE "out/svc/watchdog.pid"
#define BIN_PATH "out/svc/nemesis"
#define LOG_MAX_BYTES (256 * 1024)
#define SVC_STABLE_SEC 1
#define SVC_LOOK_MS 200
#define SVC_REST_MS 5000
#define execl(sh, ...) execl("/bin/sh", __VA_ARGS__) /* the host has no /system/bin/sh */
static int prop_get(const char *n, char *v) {
    strcpy(v, strcmp(n, "sys.boot_completed") ? "" : "1");
    return (int)strlen(v);
}
#define __system_property_get(n, v) prop_get(n, v)
#include "../native/util.c"
/* A new service is slow to leave the shell's session. */
static pid_t late_setsid(void) {
    rest_ms(5);
    return setsid();
}
#define setsid late_setsid
#include "../native/svc.c"

/* Shared with the svcmgr that runs beside the test. */
static struct {
    int waits; /* what lp_waits says: LivePatch is off */
    int looks; /* how often the list was read */
    int n;
} *is;
static int fails;

static svc_rec recs[] = {
    {"patched/keep", "sh", "out/svc/keep.sh", "root", "restart"},
    {"patched/once", "sh", "out/svc/keep.sh", "root", "once"},
    {"plain/keep", "sh", "out/svc/keep.sh", "root", "restart"},
    {"plain/crash", "sh", "out/svc/crash.sh", "root", "restart"},
    {"loud/log", "sh", "out/svc/loud.sh", "root", "restart"},
    {"app/shown", "instance", "a.b/.Shown", "root", "restart"},
};

int lp_waits(void) {
    return is->waits;
}

int lp_uses(const char *id) {
    return !strcmp(id, "patched");
}

int svc_list_load(svc_rec **out, int *n) {
    *n = is->n;
    is->looks++;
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

static pid_t runs(const svc_rec *s) {
    svc_start(s->qname);
    rest_ms(100);
    return svc_pid(s->qname);
}

/* Started from an adb shell that ends at once, n times: how many of them live. */
static int live_on(const svc_rec *s, int n) {
    int i, ok = 0;
    for (i = 0; i < n; i++) {
        int tty = posix_openpt(O_RDWR | O_NOCTTY);
        pid_t pid;
        if (tty < 0 || grantpt(tty) != 0 || unlockpt(tty) != 0) return -1;
        pid = fork();
        if (pid == 0) {
            setsid();
            open(ptsname(tty), O_RDWR); /* its terminal: the end of this process hangs it up */
            svc_start(s->qname);
            _exit(0);
        }
        waitpid(pid, NULL, 0);
        close(tty);
        rest_ms(30);
        ok += svc_proc_ok(s);
        svc_stop(s->qname);
    }
    return ok;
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

static int ended(pid_t pid) {
    return waitpid(pid, NULL, WNOHANG) == pid;
}

/* ---- svcmgr itself, as a child of this process, which stands in for the watchdog ---- */

static pid_t svcmgr(void) {
    pid_t pid = fork();
    if (pid == 0) _exit(cmd_svcmgr());
    return pid;
}

/* Another pid than was, and it runs: within ms. */
static pid_t runs_anew(const svc_rec *s, pid_t was, int ms) {
    long long end = mono_ms() + ms;
    do {
        if (svc_proc_ok(s) && svc_pid(s->qname) != was) return svc_pid(s->qname);
        rest_ms(20);
    } while (mono_ms() < end);
    return 0;
}

static int file_within(const char *p, int there, int ms) {
    long long end = mono_ms() + ms;
    while (is_file(p) != there && mono_ms() < end) rest_ms(20);
    return is_file(p) == there;
}

static int lines(const char *p) {
    char c;
    int n = 0;
    FILE *f = fopen(p, "r");
    if (!f) return 0;
    while (fread(&c, 1, 1, f) == 1) n += c == '\n';
    fclose(f);
    return n;
}

static int looks_in(int ms) {
    int n = is->looks;
    rest_ms(ms);
    return is->looks - n;
}

static void test_svcmgr(void) {
    const svc_rec *lp = &recs[0], *plain = &recs[2], *crash = &recs[3];
    pid_t sm, wd, a, b;
    int i, n, st, most = 0;
    struct stat z;
    write_file("out/svc/crash.sh", "echo x >> out/svc/crashes\nexit 1\n", 0755);
    write_file("out/svc/loud.sh", "l=0123456789012345678901234567890123456789012345678901234567890123\n"
                                  "while :; do echo $l$l$l$l; done\n", 0755);
    write_file(BIN_PATH, "#!/bin/sh\necho $1 >> out/svc/started\n", 0755);
    mkdir_p("out/svc/livepatch", 0755);
    for (i = 0; i < 6; i++) svc_forget(recs[i].qname);
    write_pidfile(WD_PIDFILE, getpid());
    is->waits = 0;
    is->n = 3;
    sm = svcmgr();
    a = runs_anew(plain, 0, 3000);
    check(a && runs_anew(lp, 0, 1000), "svcmgr starts the services");
    check(!svc_proc_ok(&recs[1]), "but not one that runs once");
    rest_ms(700);
    check(looks_in(1500) <= 1, "and then rests");

    kill(a, SIGKILL);
    b = runs_anew(plain, a, 1500);
    check(b != 0, "one that was killed runs again");
    check(svc_fails(plain->qname) == 1, "counted as a crash");
    rest_ms(2500);
    check(svc_fails(plain->qname) == 0 && svc_pid(plain->qname) == b, "until it has stayed up");
    check(looks_in(1500) <= 1, "and svcmgr rests again");

    svc_stop(plain->qname);
    check(!runs_anew(plain, b, 1000), "one that is stopped stays off");
    check(svc_start_ex(plain->qname, 1) == 0 && (a = runs_anew(plain, 0, 500)), "until it is started by hand");
    rest_ms(700);
    kill(a, SIGKILL);
    waitpid(a, NULL, 0); /* this process started it */
    check(runs_anew(plain, a, 1500), "killed, it runs again too, though it was not svcmgr's child");

    /* An install that is still at its postinstall: it has listed the service. */
    svc_stop(plain->qname);
    svc_forget(plain->qname);
    a = fork();
    if (a == 0) {
        svc_installing(plain->qname);
        rest_ms(1000);
        svc_start(plain->qname);
        for (;;) pause();
    }
    rest_ms(100);
    write_file(NEMESIS_ROOT "/services.db", "listed\n", 0644);
    check(!runs_anew(plain, 0, 700) && !svc_fails(plain->qname), "an install's service waits for it");
    check((b = runs_anew(plain, 0, 500)) && !runs_anew(plain, b, 600) && !svc_fails(plain->qname), "is started by it, once");
    svc_stop(plain->qname);
    svc_forget(plain->qname);
    kill(a, SIGKILL);
    waitpid(a, NULL, 0);
    a = fork();
    if (a == 0) {
        svc_installing(plain->qname);
        for (;;) pause();
    }
    check(!runs_anew(plain, 0, 1000), "one whose install hangs is still off");
    kill(a, SIGKILL);
    waitpid(a, NULL, 0);
    check(runs_anew(plain, 0, 1000), "and runs soon after that install died");

    is->n = 4; /* an install */
    write_file(NEMESIS_ROOT "/services.db", "changed\n", 0644);
    for (i = 0; i < 100 && svc_fails(crash->qname) <= RESTART_LIMIT; i++) rest_ms(50);
    rest_ms(400);
    n = lines("out/svc/crashes");
    check(n == RESTART_LIMIT - 1, "a listed service is started, started again while it crashes, and given up on");
    rest_ms(700);
    check(lines("out/svc/crashes") == n && looks_in(1500) <= 1, "for good, and svcmgr rests");
    check(i * 50 >= (RESTART_LIMIT - 1) * SVC_LOOK_MS, "its restarts keep their pace");

    is->waits = 1;
    a = svc_pid(lp->qname);
    write_file("out/svc/livepatch/safe", "1\n", 0600);
    for (i = 0; i < 50 && svc_proc_ok(lp); i++) rest_ms(30);
    check(!svc_proc_ok(lp) && svc_proc_ok(plain), "safe mode: the LivePatch package's service stops, soon");
    is->waits = 0;
    unlink("out/svc/livepatch/safe");
    check(runs_anew(lp, a, 1500), "safe mode over: it runs again, soon");

    is->n = 5;
    write_file(NEMESIS_ROOT "/services.db", "changed again\n", 0644);
    for (i = 0; i < 100; i++) {
        rest_ms(25);
        if (stat("out/svc/logs/loud/log.log", &z) == 0 && z.st_size > most) most = (int)z.st_size;
    }
    check(is_file("out/svc/logs/loud/log.log.1"), "a log written fast is cut");
    printf("      %d KB at most, the limit is %d KB\n", most >> 10, LOG_MAX_BYTES >> 10);
    svc_stop("loud/log");

    is->n = 6;
    write_file(NEMESIS_ROOT "/services.db", "changed once more\n", 0644);
    svc_start("app/shown"); /* `am` is not here: a line in its log for each try */
    check(file_within("out/svc/logs/app/shown.log", 1, 500), "an app as a service is started");
    rest_ms(SVC_LOOK_MS * (RESTART_LIMIT + 1));
    check(lines("out/svc/logs/app/shown.log") == 2 && svc_fails("app/shown") == 0, "once, though mode=restart");

    kill(sm, SIGKILL);
    waitpid(sm, NULL, 0);
    /* A watchdog that ends: svcmgr is its child here. */
    unlink("out/svc/started");
    is->n = 3;
    wd = fork();
    if (wd == 0) {
        write_pidfile(WD_PIDFILE, getpid());
        svcmgr();
        for (;;) rest_ms(1000);
    }
    rest_ms(1000);
    check(!is_file("out/svc/started"), "no second watchdog beside one that runs");
    kill(wd, SIGKILL);
    waitpid(wd, &st, 0);
    check(file_within("out/svc/started", 1, 1500), "the watchdog ended: svcmgr starts one, soon");
    kill(read_pidfile(SM_PIDFILE), SIGKILL);
    for (i = 0; i < 6; i++) svc_stop(recs[i].qname);
}

int main(int argc, char **argv) {
    const svc_rec *lp = &recs[0], *once = &recs[1], *plain = &recs[2];
    pid_t a, b;
    int i;
    /* Its command line has to say watchdog, where /dev takes no boot token. */
    if (argc < 2) {
        execl("/bin/sh", "sh", "-c", "rm -rf out/svc; exec \"$0\" watchdog", argv[0], (char *)NULL);
        return 2;
    }
    is = mmap(NULL, sizeof(*is), PROT_READ | PROT_WRITE, MAP_SHARED | MAP_ANONYMOUS, -1, 0);
    if (is == MAP_FAILED) return 2;
    is->n = 3;
    mkdir_p("out/svc/pids", 0755);
    write_file("out/svc/keep.sh", "while :; do /bin/sleep 1; done\n", 0755);
    for (i = 0; i < 3; i++) svc_forget(recs[i].qname);
    a = runs(lp);
    b = runs(plain);
    check(svc_proc_ok(lp) && svc_proc_ok(plain), "both services run");

    check(!svc_hold(lp) && !svc_hold(plain) && svc_proc_ok(lp), "no safe mode: nothing is held");

    is->waits = 1;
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

    is->waits = 0;
    check(!svc_hold(lp), "LivePatch is back: no longer held");
    kill(b, SIGKILL);
    waitpid(b, NULL, 0);
    check(looks_gone() == 0, "its pid file is written anew: no reader takes it for gone");
    check(live_on(plain, 30) == 30, "started from an adb shell that ends at once: it runs on");
    svc_forget(plain->qname);
    rest_ms(1100); /* until the last sleep of each has ended: it closes the log, which svcmgr is told of */

    test_svcmgr();

    if (fails) printf("svc: %d FAILED\n", fails);
    else puts("ALL SERVICE TESTS PASSED");
    return fails != 0;
}
