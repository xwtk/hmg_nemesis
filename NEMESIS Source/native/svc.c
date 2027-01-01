#include "nemesis.h"

#include <dirent.h>
#include <fcntl.h>
#include <signal.h>
#include <sys/wait.h>

static void ignore_hup_pipe(void) {
    signal(SIGHUP, SIG_IGN);
    signal(SIGPIPE, SIG_IGN);
}

static void reap_children(void) {
    while (waitpid((pid_t)-1, NULL, WNOHANG) > 0) {}
}

static void svc_log_path(char *out, size_t cap, const char *qname) {
    char id[MAX_ID], local[MAX_NAME];
    qname_split(qname, id, sizeof(id), local, sizeof(local));
    mkdir_p(NEMESIS_LOGS, 0755);
    snprintf(out, cap, "%s/%s", NEMESIS_LOGS, id);
    mkdir_p(out, 0755);
    snprintf(out, cap, "%s/%s/%s.log", NEMESIS_LOGS, id, local);
}

/* Bound every *.log directly in one directory. Together the two calls below
 * cover the daemon and package logs in /data/nemesis and the livepatch job
 * logs and usb-session.log in /data/nemesis/logs. Service logs sit one level
 * deeper and are bounded per service by the poll. Those writers hold their own
 * fd, so log_bound truncates in place instead of renaming. */
static void bound_logs_in(const char *dir) {
    DIR *d = opendir(dir);
    struct dirent *de;
    if (!d) return;
    while ((de = readdir(d))) {
        size_t len = strlen(de->d_name);
        char p[MAX_PATH];
        if (len < 4 || strcmp(de->d_name + len - 4, ".log") != 0) continue;
        snprintf(p, sizeof(p), "%s/%s", dir, de->d_name);
        log_bound(p);
    }
    closedir(d);
}

static void bound_loose_logs(void) {
    bound_logs_in(NEMESIS_ROOT);
    bound_logs_in(NEMESIS_LOGS);
}

static int find_svc(const char *qname, svc_rec *out) {
    svc_rec *list = NULL;
    int n = 0, i, rc = -1;
    svc_list_load(&list, &n);
    for (i = 0; i < n; i++) {
        if (!strcmp(list[i].qname, qname)) {
            *out = list[i];
            rc = 0;
            break;
        }
    }
    free(list);
    return rc;
}

static pid_t svc_pid(const char *qname) {
    char p[MAX_PATH], b[96];
    pid_path_for(p, sizeof(p), qname);
    if (read_file(p, b, sizeof(b)) < 0) return 0;
    return (pid_t)atoi(b);
}

static int svc_fails(const char *qname) {
    char p[MAX_PATH], b[32];
    pid_path_for(p, sizeof(p), qname);
    strcat(p, ".fails");
    if (read_file(p, b, sizeof(b)) < 0) return 0;
    return atoi(b);
}

static void svc_set_fails(const char *qname, int n) {
    char p[MAX_PATH], b[32];
    pid_path_for(p, sizeof(p), qname);
    strcat(p, ".fails");
    snprintf(b, sizeof(b), "%d\n", n);
    write_file(p, b, 0644);
}

/* Marker files beside the pidfile: ".stopped" is a stop svcmgr must honor, ".deferred" an
 * instance start that waits for Android. What is in one is on: 1, or for ".stopped" the pid of an install. */
static void svc_mark(const char *qname, const char *ext, int on) {
    char p[MAX_PATH], b[32];
    pid_path_for(p, sizeof(p), qname);
    strcat(p, ext);
    snprintf(b, sizeof(b), "%d\n", on);
    if (on) write_file(p, b, 0644);
    else unlink(p);
}

static int svc_marked(const char *qname, const char *ext) {
    char p[MAX_PATH], b[32];
    pid_path_for(p, sizeof(p), qname);
    strcat(p, ext);
    if (read_file(p, b, sizeof(b)) < 0) return 0;
    return atoi(b) > 1 ? atoi(b) : 1;
}

/* Install and uninstall start a service with a clean crash count. */
void svc_forget(const char *qname) {
    char p[MAX_PATH];
    pid_path_for(p, sizeof(p), qname);
    strcat(p, ".fails");
    unlink(p);
    svc_mark(qname, ".stopped", 0);
    svc_mark(qname, ".deferred", 0);
}

static int svc_locked(const char *qname) {
    return qname && (!strncmp(qname, LOCKED_ID "/", (int)strlen(LOCKED_ID) + 1) ||
                     !strncmp(qname, MONITOR_ID "/", (int)strlen(MONITOR_ID) + 1));
}

/* This process installs it and starts it after postinstall: until then svcmgr must not take it for crashed. */
void svc_installing(const char *qname) {
    if (!svc_locked(qname)) svc_mark(qname, ".stopped", getpid());
}

/* Safe mode: a package's services stay off with the changes it makes through LivePatch. One that runs once is a step of
 * its install, not something that keeps running. */
static int svc_waits(const svc_rec *s) {
    char id[MAX_ID], local[MAX_NAME];
    if (svc_locked(s->qname) || !strcmp(s->mode, "once") || !lp_waits()) return 0;
    qname_split(s->qname, id, sizeof(id), local, sizeof(local));
    return lp_uses(id);
}

static int svc_proc_ok(const svc_rec *s) {
    char p[MAX_PATH], local[MAX_NAME];
    const char *base, *slash;
    if (!s) return 0;
    pid_path_for(p, sizeof(p), s->qname);
    base = s->path;
    slash = s->path[0] ? strrchr(s->path, '/') : NULL;
    if (slash && slash[1]) base = slash + 1;
    if (base && base[0] && pidfile_is(p, base)) return 1;
    local[0] = 0;
    qname_split(s->qname, NULL, 0, local, sizeof(local));
    if (local[0] && (!base || strcmp(local, base) != 0) && pidfile_is(p, local))
        return 1;
    return 0;
}

int svc_stop(const char *qname) {
    svc_rec s;
    pid_t pid;
    char p[MAX_PATH];
    pid_path_for(p, sizeof(p), qname);
    svc_mark(qname, ".deferred", 0);
    /* Before the kill, so svcmgr cannot restart it in between. Built-in services always restart. */
    if (!svc_locked(qname) && find_svc(qname, &s) == 0) svc_mark(qname, ".stopped", 1);
    if (find_svc(qname, &s) != 0 || !svc_proc_ok(&s)) {
        unlink(p);
        return 0;
    }
    pid = svc_pid(qname);
    if (pid > 0 && pid_alive(pid)) {
        kill(pid, SIGTERM);
        rest_ms(200);
        if (pid_alive(pid)) kill(pid, SIGKILL);
    }
    unlink(p);
    return 0;
}

/* svcmgr's look at a service in safe mode: 1 when it has to stay off. One that runs is stopped, and starts again by
 * itself (.deferred) once LivePatch is back. */
static int svc_hold(const svc_rec *s) {
    if (!svc_waits(s)) return 0;
    if (svc_proc_ok(s)) {
        log_msg("safe mode: stopping %s", s->qname);
        svc_stop(s->qname);
        svc_mark(s->qname, ".stopped", 0);
        svc_mark(s->qname, ".deferred", 1);
    }
    return 1;
}

/* manual: started by the user. A service that hit the restart limit gets
 * one more run; svcmgr clears the count if it stays up for SVC_STABLE_SEC. */
int svc_start_ex(const char *qname, int manual) {
    svc_rec s;
    pid_t pid;
    char logp[MAX_PATH], pidp[MAX_PATH];
    int logfd;
    uid_t uid = 0;
    gid_t gid = 0;
    char owner[MAX_ID] = "", local[MAX_ID];
    qname_split(qname, owner, sizeof(owner), local, sizeof(local));
    if (find_svc(qname, &s) != 0) {
        fprintf(stderr, "unknown service %s\n", qname);
        return 1;
    }
    if (svc_proc_ok(&s)) return 0;
    if (svc_waits(&s)) {
        if (manual) {
            fprintf(stderr, "off in safe mode: it starts again after safe mode is turned off and the unit restarts\n");
            return 1;
        }
        log_msg("safe mode: %s waits", qname);
        svc_mark(qname, ".stopped", 0);
        svc_mark(qname, ".deferred", 1);
        return 0;
    }
    svc_mark(qname, ".stopped", 0);
    if (!svc_locked(qname) && svc_fails(qname) >= RESTART_LIMIT && !strcmp(s.mode, "restart")) {
        if (!manual) {
            log_msg("service %s disabled after %d restarts", qname, RESTART_LIMIT);
            return 2;
        }
        log_msg("manual start of disabled service %s", qname);
    }
    svc_log_path(logp, sizeof(logp), qname);
    pid_path_for(pidp, sizeof(pidp), qname);
    if (s.uid[0] && !strcmp(s.uid, "system")) {
        uid = 1000;
        gid = 1000;
    }
    if (!strcmp(s.kind, "instance") && !framework_up()) {
        log_msg("defer instance %s (android down)", qname);
        svc_mark(qname, ".deferred", 1);
        return 0;
    }
    svc_mark(qname, ".deferred", 0);
    /* Before the fork: an adb shell that ends now hangs up on what has no session of its own yet. */
    signal(SIGHUP, SIG_IGN);
    pid = fork();
    if (pid < 0) return 1;
    if (pid == 0) {
        int i;
        setsid();
        ignore_hup_pipe();
        for (i = 0; i < 64; i++) close(i);
        /* /dev/null takes fd 0 first, so the log lands on 1 and 2, never on stdin. */
        open("/dev/null", O_RDONLY);
        logfd = open(logp, O_WRONLY | O_CREAT | O_APPEND, 0644);
        if (logfd < 0) logfd = open("/dev/null", O_WRONLY);
        if (logfd >= 0) {
            dup2(logfd, 1);
            dup2(logfd, 2);
            if (logfd > 2) close(logfd);
        }
        setenv("PATH", NEMESIS_PATH, 1);
        setenv("LD_LIBRARY_PATH", "/vendor/lib:/system/lib", 1);
        /* A service started by an install is not part of that job, nor of a setting's script. */
        unsetenv("NEMESIS_JOB");
        unsetenv("NEMESIS_SETTING");
        setenv("NEMESIS_PACKAGE", owner, 1);
        if (uid && (setgid(gid) != 0 || setuid(uid) != 0)) {
            fprintf(stderr, "cannot switch to uid %d\n", (int)uid);
            _exit(126);
        }
        if (!strcmp(s.kind, "instance")) {
            char cmd[MAX_PATH + 64];
            alarm(8);
            snprintf(cmd, sizeof(cmd), "am start -n '%s' || am startservice -n '%s'", s.path, s.path);
            execl("/system/bin/sh", "sh", "-c", cmd, (char *)NULL);
        } else {
            chmod(s.path, 0755);
            execl("/system/bin/sh", "sh", s.path, (char *)NULL);
        }
        _exit(127);
    }
    write_pidfile(pidp, pid);
    if (!strcmp(s.mode, "once")) {
        int st;
        waitpid(pid, &st, 0);
        unlink(pidp);
        return WIFEXITED(st) ? WEXITSTATUS(st) : 1;
    }
    log_msg("started %s pid=%d", qname, (int)pid);
    return 0;
}

int svc_start(const char *qname) {
    return svc_start_ex(qname, 0);
}

/* A setting of the package changed that its services read at their start. One that is stopped stays so. */
void svc_restart_running(const char *id) {
    svc_rec *list = NULL;
    int n = 0, i;
    char prefix[MAX_ID + 2];
    snprintf(prefix, sizeof(prefix), "%s/", id);
    svc_list_load(&list, &n);
    for (i = 0; i < n; i++) {
        if (strncmp(list[i].qname, prefix, strlen(prefix)) || !strcmp(list[i].kind, "instance") ||
            !svc_proc_ok(&list[i]))
            continue;
        log_msg("restart %s for a changed setting", list[i].qname);
        svc_stop(list[i].qname);
        svc_start(list[i].qname);
    }
    free(list);
}

int svc_status(const char *qname) {
    svc_rec s;
    pid_t pid;
    const char *st;
    if (find_svc(qname, &s) != 0) {
        fprintf(stderr, "unknown service %s\n", qname);
        return 1;
    }
    pid = svc_proc_ok(&s) ? svc_pid(qname) : 0;
    if (pid > 0) st = "running";
    else if (!svc_locked(qname) && svc_fails(qname) >= RESTART_LIMIT) st = "failed";
    else st = "stopped";
    printf("%s|%s|%s|%d\n", qname, s.mode, st, (int)pid);
    return 0;
}

/* nemesis health: "service=<qname>" for each service that died too often and is no longer restarted. */
void svc_health_print(void) {
    svc_rec *list = NULL;
    int n = 0, i;
    svc_list_load(&list, &n);
    for (i = 0; i < n; i++) {
        if (svc_locked(list[i].qname) || svc_fails(list[i].qname) < RESTART_LIMIT) continue;
        if (svc_proc_ok(&list[i]) && svc_pid(list[i].qname) > 0) continue;
        printf("service=%s\n", list[i].qname);
    }
    free(list);
}

int cmd_service(int argc, char **argv) {
    const char *op, *name;
    if (argc < 1) {
        fprintf(stderr, "usage: nemesis service start|status|stop|list <name>\n");
        return 1;
    }
    op = argv[0];
    if (!strcmp(op, "list")) {
        svc_rec *list = NULL;
        int n = 0, i;
        seed_core_packages();
        svc_list_load(&list, &n);
        for (i = 0; i < n; i++) {
            pid_t pid = svc_proc_ok(&list[i]) ? svc_pid(list[i].qname) : 0;
            const char *st = (pid > 0) ? "running" : "stopped";
            if (pid <= 0 && !svc_locked(list[i].qname) && svc_fails(list[i].qname) >= RESTART_LIMIT)
                st = "failed";
            printf("%s|%s|%s|%d\n", list[i].qname, list[i].mode, st, (int)pid);
        }
        free(list);
        fflush(stdout);
        return 0;
    }
    if (argc < 2) {
        fprintf(stderr, "usage: nemesis service start|status|stop <package-id>/<name>\n");
        return 1;
    }
    name = argv[1];
    if (!strcmp(op, "start")) return svc_start_ex(name, 1);
    if (!strcmp(op, "stop")) return svc_stop(name);
    if (!strcmp(op, "status")) return svc_status(name);
    fprintf(stderr, "unknown service op %s\n", op);
    return 1;
}

static int spawn_argv(const char *pidfile, char *const argv[]) {
    pid_t pid = fork();
    if (pid < 0) return -1;
    if (pid == 0) {
        execv(argv[0], argv);
        _exit(127);
    }
    if (pidfile) write_pidfile(pidfile, pid);
    return 0;
}

/* 1: it had to cut one. */
static int bound_svc_logs(const svc_rec *list, int n) {
    int i, cut = 0;
    for (i = 0; i < n; i++) {
        char lp[MAX_PATH];
        svc_log_path(lp, sizeof(lp), list[i].qname);
        cut |= log_bound(lp);
    }
    return cut;
}

/* svcmgr sleeps until something is told (wake.c): a service that ended, a changed services.db, mark or pid file, safe mode,
 * the watchdog's end, a log being written. It looks at everything every SVC_LOOK_MS while a service goes by the clock or
 * can end untold, and every SVC_REST_MS otherwise, in case something was not told. */
#ifndef SVC_LOOK_MS
#define SVC_LOOK_MS 2000
#define SVC_REST_MS 10000
#endif
#define SAFE_MODE_DIR NEMESIS_ROOT "/livepatch" /* what lp_waits() reads */

/* The watchdog runs. 1: its end will be told, as it is svcmgr's parent. */
static int watchdog_look(void) {
    if (!pidfile_is(WD_PIDFILE, "watchdog")) {
        char *args[] = { (char *)BIN_PATH, (char *)"watchdog", NULL };
        /* Watchdog writes its own pidfile after detaching. */
        spawn_argv(NULL, args);
        return 0;
    }
    return getppid() == read_pidfile(WD_PIDFILE);
}

/* One service. 1: what comes next goes by the clock or will not be told, so look again in SVC_LOOK_MS. */
static int svc_look(const svc_rec *s) {
    int f, by;
    if (!strcmp(s->mode, "once") || svc_hold(s)) return 0;
    f = svc_fails(s->qname);
    if (svc_proc_ok(s)) {
        pid_t pid = svc_pid(s->qname);
        /* A crash loop can look alive between two polls. Only a
         * process that stayed up clears the count. */
        if (f && proc_age_sec(pid) >= SVC_STABLE_SEC) {
            if (f > RESTART_LIMIT) log_msg("service %s recovered", s->qname);
            svc_set_fails(s->qname, 0);
            f = 0;
        }
        /* To be restarted when it ends, but started by another nemesis process: not svcmgr's child, so nothing tells. */
        return f || (!strcmp(s->mode, "restart") && waitpid(pid, NULL, WNOHANG) != 0);
    }
    if (!strcmp(s->kind, "instance") && !framework_up()) return 1;
    /* An install that died starts nothing any more, and nothing tells of its end. */
    by = svc_marked(s->qname, ".stopped");
    if (by == 1 || pid_alive(by)) return by > 1;
    if (svc_marked(s->qname, ".deferred")) {
        svc_start(s->qname);
        return 1;
    }
    /* An instance's pid is that of `am`, which ends as soon as the app has started. */
    if (strcmp(s->mode, "restart") || !strcmp(s->kind, "instance")) return 0;
    if (svc_locked(s->qname)) {
        svc_set_fails(s->qname, 0);
        log_msg("restart %s (locked)", s->qname);
        svc_start(s->qname);
        return 1;
    }
    if (++f > RESTART_LIMIT + 1) return 0;
    svc_set_fails(s->qname, f);
    if (f <= RESTART_LIMIT) {
        log_msg("restart %s attempt %d", s->qname, f);
        svc_start(s->qname);
    } else {
        log_msg("giving up on %s", s->qname);
    }
    return 1;
}

/* Until the next look. What is told gets its look half a SVC_LOOK_MS later, not at once: a service that another nemesis
 * process stops and starts again, or has listed and not started yet, would look crashed and be started twice. */
static void svc_rest(int clock) {
    long long from = mono_ms();
    long gone;
    if (clock || !wake_sure()) {
        rest_ms(SVC_LOOK_MS);
        return;
    }
    if (!wake_wait(SVC_REST_MS)) return;
    gone = (long)(mono_ms() - from);
    rest_ms(gone < SVC_LOOK_MS / 2 ? SVC_LOOK_MS - gone : SVC_LOOK_MS / 2);
}

int cmd_svcmgr(void) {
    int hot = 0;
    ignore_hup_pipe();
    ensure_dirs();
    seed_core_packages();
    write_pidfile(SM_PIDFILE, getpid());
    log_msg("svcmgr start pid=%d", (int)getpid());
    wake_child();
    /* launch all registered services */
    /* shortcut: svcmgr's start clears every ".stopped" mark, so a user stop lasts until svcmgr or the unit restarts; persist it if that matters. */
    {
        svc_rec *list = NULL;
        int n = 0, i;
        svc_list_load(&list, &n);
        for (i = 0; i < n; i++) {
            if (!strcmp(list[i].mode, "once")) continue;
            svc_start(list[i].qname);
        }
        free(list);
    }
    for (;;) {
        svc_rec *list = NULL;
        int n = 0, i, t, cut, clock;
        /* Before the look, so that what happens during it is told. */
        wake_dir(NEMESIS_ROOT);
        wake_dir(PIDS_DIR);
        wake_dir(SAFE_MODE_DIR);
        wake_dir(NEMESIS_LOGS);
        reap_children();
        clock = !watchdog_look();
        svc_list_load(&list, &n);
        for (i = 0; i < n; i++) {
            char id[MAX_ID], logs[MAX_PATH];
            qname_split(list[i].qname, id, sizeof(id), NULL, 0);
            snprintf(logs, sizeof(logs), "%s/%s", NEMESIS_LOGS, id);
            wake_dir(logs);
        }
        cut = bound_svc_logs(list, n);
        for (i = 0; i < n; i++) clock |= svc_look(&list[i]);
        bound_loose_logs();
        /* While service logs are being cut, they are looked at every 250 ms between two passes: one written fast would
         * grow by all of 2 s of output. Restarts keep the 2 s pace. */
        if (cut || hot) {
            for (t = 0; t < 7; t++) {
                rest_ms(250);
                cut |= bound_svc_logs(list, n);
            }
            rest_ms(250);
        } else {
            svc_rest(clock);
        }
        hot = cut;
        free(list);
    }
}

static void read_boot_id(char *out, size_t cap) {
    FILE *f = fopen("/proc/sys/kernel/random/boot_id", "r");
    out[0] = 0;
    if (!f) return;
    if (!fgets(out, (int)cap, f)) out[0] = 0;
    fclose(f);
    out[strcspn(out, "\n")] = 0;
}

/* On its own, not as the watchdog's child: putting the old version back stops the watchdog. */
static void finish_update(void) {
    pid_t pid = fork();
    if (pid < 0) return;
    if (pid == 0) {
        setsid();
        if (fork() != 0) _exit(0);
        execl(BIN_PATH, "nemesis", "update", "--finish", (char *)NULL);
        _exit(127);
    }
    waitpid(pid, NULL, 0);
}

/*
 * One "Android up" event per boot; 1 once it is over. HMG's package manager clears
 * sys.boot_completed for a moment during an install, so the value has to hold
 * and the mark outlives both that dip and a watchdog restart.
 */
static int android_up_tick(void) {
    static long since;
    static int done;
    char id[64], seen[64];
    FILE *f;
    pid_t pid;
    if (done) return 1;
    if (!framework_up()) {
        since = 0;
        return 0;
    }
    if (!since) since = mono_now();
    if (mono_now() - since < ANDROID_UP_SEC) return 0;
    done = 1;
    lp_boot_ok();
    if (update_cut()) finish_update(); /* core packages may hold apps, so not before Android is up */
    queue_scan_boot(); /* boot-apply ran after the watchdog started: its damaged list becomes repair jobs */
    pkg_logs_sweep();
    read_boot_id(id, sizeof(id));
    seen[0] = 0;
    f = fopen(ANDROID_UP_MARK, "r");
    if (f) {
        if (!fgets(seen, sizeof(seen), f)) seen[0] = 0;
        fclose(f);
        seen[strcspn(seen, "\n")] = 0;
    }
    if (id[0] && !strcmp(id, seen)) return 1;
    host_state_android_up();
    f = fopen(ANDROID_UP_MARK, "w");
    if (f) {
        fprintf(f, "%s\n", id);
        fclose(f);
    }
    log_msg("android up");
    pid = fork();
    if (pid == 0) {
        alarm(30);
        /* Foreground queue: not behind what Android sends every app at its start. */
        execl("/system/bin/am", "am", "broadcast", "-f", "0x10000020",
              "-a", "com.nemesis.manager.ANDROID_UP",
              "-n", MANAGER_EVENTS, (char *)NULL);
        _exit(127);
    }
    return 1;
}

/* svcmgr runs, or is started: not within SVC_LOOK_MS of its last start, or one that cannot run would be started without end,
 * and not the moment its end is told: who stops both daemons (stop_daemons) may come to it first, and to the watchdog next.
 * Returns the ms until the next look at it. */
static long svcmgr_look(void) {
    static long long started, due = 1; /* 0: it ran in the last look */
    static long back;
    long long now = mono_ms();
    pid_t pid;
    if (pidfile_is(SM_PIDFILE, "svcmgr")) {
        /* Nothing tells of its end if it is not this process's child: the watchdog was started anew. */
        int child = waitpid(read_pidfile(SM_PIDFILE), NULL, WNOHANG) == 0;
        due = 0;
        back = child && wake_sure() ? SVC_LOOK_MS / 4 : 0;
        return child ? SVC_REST_MS : SVC_LOOK_MS;
    }
    if (!due) due = now + back > started + SVC_LOOK_MS ? now + back : started + SVC_LOOK_MS;
    if (now < due) return (long)(due - now);
    started = now;
    due = 0;
    pid = fork();
    if (pid == 0) {
        char *args[] = { (char *)BIN_PATH, (char *)"svcmgr", NULL };
        execv(BIN_PATH, args);
        _exit(127);
    }
    if (pid > 0) write_pidfile(SM_PIDFILE, pid);
    return pid > 0 ? SVC_REST_MS : SVC_LOOK_MS;
}

/* The watchdog sleeps until a request on the root channel, the end of svcmgr or the modem rules' next look. By the clock,
 * every SVC_LOOK_MS, while it waits for Android and when nothing would tell; every SVC_REST_MS otherwise. */
int cmd_watchdog(void) {
    int lk;
    ignore_hup_pipe();
    if (pidfile_is(WD_PIDFILE, "watchdog")) {
        log_msg("watchdog already running pid=%d", (int)read_pidfile(WD_PIDFILE));
        return 0;
    }
    if (read_pidfile(WD_PIDFILE) > 0)
        log_msg("watchdog stale pidfile pid=%d, starting", (int)read_pidfile(WD_PIDFILE));
    switch (detach_daemon()) {
    case 1:
        return 0;
    case -1:
        return 1;
    }
    ensure_dirs();
    lk = pidfile_lock(WD_PIDFILE);
    if (pidfile_is(WD_PIDFILE, "watchdog")) {
        if (lk >= 0) close(lk);
        daemon_ready();
        _exit(0);
    }
    write_pidfile(WD_PIDFILE, getpid());
    if (lk >= 0) close(lk);
    seed_core_packages();
    host_state_boot_apply();
    queue_scan_boot();
    {
        int su_fds[2];
        int su_n = su_listen(su_fds), i;
        log_msg("watchdog start pid=%d su_socks=%d", (int)getpid(), su_n);
        daemon_ready();
        remount_system(1);
        if (!update_cut()) lp_wrapper_first_start(); /* else after the update is finished, it may refuse this unit */
        for (i = 0; i < su_n; i++) wake_fd(su_fds[i]);
        wake_child();
        for (;;) {
            long ms, modem;
            reap_children();
            ms = svcmgr_look();
            if ((!android_up_tick() || !wake_sure()) && ms > SVC_LOOK_MS) ms = SVC_LOOK_MS;
            modem = modem_tick();
            wake_wait(modem < ms ? modem : ms);
            su_serve(su_fds, su_n);
        }
    }
}
