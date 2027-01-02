#include "nemesis.h"

#include <dirent.h>
#include <signal.h>
#include <sys/file.h>
#include <sys/mount.h>
#include <sys/statfs.h>
#include <sys/syscall.h>
#include <sys/system_properties.h>
#include <sys/wait.h>
#include <linux/reboot.h>

/*
 * One tunnel for package work. Every install, uninstall, update and wipe holds
 * QUEUE_DIR/job.lock while it runs, with NEMESIS_JOB set and the reboot shim
 * bound over /system/bin/reboot, so a hook's reboot only leaves REBOOT_REQ.
 * The queue runner works the <seq>.job files in order and, once nothing is
 * queued, does the one reboot the jobs asked for.
 *
 * Job files are key=value lines, world-readable for the Manager:
 * action id name zip from ver risk try state boot rc unclean first. from is the file the user picked, and ver
 * its version, for the Manager: a stick can hold several of one package, and get another file by
 * the same name. first=1: the package was not installed when its install started, also for the Manager: one whose
 * postinstall fails is in all the same, and a retry of it is still no update. action: install uninstall restore repair
 * rebuild. rebuild: files that id and others change are stock, as an uninstall had no room to build them (LP_MISSING);
 * deleting that job leaves them so, deleting a repair uninstalls the package.
 */

#define JOB_LOCK QUEUE_DIR "/job.lock"
#define RUN_LOCK QUEUE_DIR "/run.lock"
#define ADD_LOCK QUEUE_DIR "/add.lock"
#define SYS_REBOOT "/system/bin/reboot"
#define REBOOT_SHIM NEMESIS_BINDIR "/reboot"
#define REBOOT_SESSION SESSION_DIR "/reboot"
#define REBOOT_PROMPT_SEC 25
#define NO_ROOM "not enough free space on /data"

typedef struct {
    int seq;
    char action[16];
    char id[MAX_ID];
    char name[MAX_NAME];
    char zip[MAX_PATH];
    char from[MAX_PATH];
    char ver[32];
    char state[16];
    char boot[40];
    int risk, try, rc, unclean, first;
} qjob;

static void job_path(char *out, size_t cap, int seq, const char *ext) {
    snprintf(out, cap, "%s/%08d.%s", strcmp(ext, "zip") ? QUEUE_DIR : QUEUE_ZIPS, seq, ext);
}

static void kv_copy(char *dst, size_t cap, const char *line, const char *key) {
    size_t n = strlen(key);
    if (!strncmp(line, key, n) && line[n] == '=') snprintf(dst, cap, "%s", line + n + 1);
}

static int job_load(int seq, qjob *j) {
    char p[MAX_PATH], buf[4096], *line, *save = NULL;
    memset(j, 0, sizeof(*j));
    j->seq = seq;
    job_path(p, sizeof(p), seq, "job");
    if (read_file(p, buf, sizeof(buf)) <= 0) return -1;
    for (line = strtok_r(buf, "\n", &save); line; line = strtok_r(NULL, "\n", &save)) {
        char num[16] = "";
        kv_copy(j->action, sizeof(j->action), line, "action");
        kv_copy(j->id, sizeof(j->id), line, "id");
        kv_copy(j->name, sizeof(j->name), line, "name");
        kv_copy(j->zip, sizeof(j->zip), line, "zip");
        kv_copy(j->from, sizeof(j->from), line, "from");
        kv_copy(j->ver, sizeof(j->ver), line, "ver");
        kv_copy(j->state, sizeof(j->state), line, "state");
        kv_copy(j->boot, sizeof(j->boot), line, "boot");
        kv_copy(num, sizeof(num), line, "risk");
        if (num[0]) j->risk = atoi(num);
        num[0] = 0;
        kv_copy(num, sizeof(num), line, "try");
        if (num[0]) j->try = atoi(num);
        num[0] = 0;
        kv_copy(num, sizeof(num), line, "rc");
        if (num[0]) j->rc = atoi(num);
        num[0] = 0;
        kv_copy(num, sizeof(num), line, "unclean");
        if (num[0]) j->unclean = atoi(num);
        num[0] = 0;
        kv_copy(num, sizeof(num), line, "first");
        if (num[0]) j->first = atoi(num);
    }
    return j->action[0] ? 0 : -1;
}

static void job_text(const qjob *j, char *buf, size_t cap) {
    snprintf(buf, cap,
             "from=%s\nver=%s\naction=%s\nid=%s\nname=%s\nzip=%s\nrisk=%d\ntry=%d\nstate=%s\nboot=%s\nrc=%d\nunclean=%d\nfirst=%d\n",
             j->from, j->ver,
             j->action, j->id, j->name, j->zip, j->risk, j->try, j->state, j->boot, j->rc, j->unclean, j->first);
}

/* tmp + rename: the Manager never reads half a file. A full partition has no room for the tmp: then the file
 * is written over in the block it has, or a job that cannot be marked failed would run again and again. */
static int job_save(const qjob *j) {
    char p[MAX_PATH], tmp[MAX_PATH], buf[2048];
    size_t len;
    int fd, ok;
    job_path(p, sizeof(p), j->seq, "job");
    snprintf(tmp, sizeof(tmp), "%s.tmp", p);
    job_text(j, buf, sizeof(buf));
    if (write_file(tmp, buf, 0644) == 0) {
        chmod(tmp, 0644);
        if (rename(tmp, p) == 0) return 0;
    }
    unlink(tmp);
    if ((fd = open(p, O_WRONLY | O_CLOEXEC)) < 0) return -1;
    len = strlen(buf);
    ok = write(fd, buf, len) == (ssize_t)len && ftruncate(fd, (off_t)len) == 0;
    close(fd);
    return ok ? 0 : -1;
}

/* A new job: on storage before anyone hears that it is queued. A power cut in the seconds after would leave its file
 * empty, and nothing would say that the install did not happen. Written through before it has its name: a runner takes it
 * as soon as it has one, and then it is too late to say that it failed. */
static int job_new(const qjob *j) {
    char p[MAX_PATH], tmp[MAX_PATH], buf[2048];
    job_path(p, sizeof(p), j->seq, "job");
    job_path(tmp, sizeof(tmp), j->seq, "job.tmp");
    job_text(j, buf, sizeof(buf));
    if (write_file(tmp, buf, 0644) != 0 || fsync_path(tmp) != 0) return -1;
    chmod(tmp, 0644);
    if (rename(tmp, p) != 0) return -1;
    fsync_path(p); /* the name too */
    return 0;
}

/* A job's output keeps the block it got with the job: cut to its first byte, never emptied, so what the job prints,
 * and why it failed, still fit once the partition is full. */
static int out_keep(int seq) {
    char p[MAX_PATH];
    int fd;
    job_path(p, sizeof(p), seq, "out");
    fd = open(p, O_CREAT | O_WRONLY | O_CLOEXEC, 0644);
    if (fd >= 0 && (pwrite(fd, "\n", 1, 0) != 1 || ftruncate(fd, 1) != 0 || lseek(fd, 1, SEEK_SET) != 1)) {
        close(fd);
        fd = -1;
    }
    return fd;
}

/* A block free where the job files are. Without one, every write a job makes is refused part-way through. */
static int room(void) {
    int fd = open(QUEUE_DIR "/room", O_CREAT | O_TRUNC | O_WRONLY | O_CLOEXEC, 0600), ok;
    if (fd < 0) return errno != ENOSPC;
    ok = write(fd, "\n", 1) == 1 || errno != ENOSPC;
    close(fd);
    unlink(QUEUE_DIR "/room");
    return ok;
}

static void save_failed(void) {
    fputs(room() ? "queue: could not save the job\n" : NO_ROOM "\n", stderr);
}

static void job_remove(int seq) {
    static const char *ext[] = {"job", "zip", "out", "hook", "job.tmp"};
    char p[MAX_PATH];
    unsigned i;
    for (i = 0; i < sizeof(ext) / sizeof(ext[0]); i++) {
        job_path(p, sizeof(p), seq, ext[i]);
        unlink(p);
    }
    snprintf(p, sizeof(p), "%s/%08d.zip", QUEUE_DIR, seq); /* queued before 1.17.4 */
    unlink(p);
}

/* Job seqs in ascending order; returns the count. */
static int job_list(int *out, int cap) {
    DIR *d = opendir(QUEUE_DIR);
    struct dirent *e;
    int n = 0, i, k;
    if (!d) return 0;
    while ((e = readdir(d)) && n < cap) {
        size_t len = strlen(e->d_name);
        if (len != 12 || strcmp(e->d_name + 8, ".job")) continue;
        out[n++] = atoi(e->d_name);
    }
    closedir(d);
    for (i = 1; i < n; i++)
        for (k = i; k > 0 && out[k - 1] > out[k]; k--) {
            int t = out[k];
            out[k] = out[k - 1];
            out[k - 1] = t;
        }
    return n;
}

static int job_alloc(void) {
    int seqs[512], n = job_list(seqs, 512), seq = n ? seqs[n - 1] + 1 : 1, tries;
    for (tries = 0; tries < 64; tries++, seq++) {
        char p[MAX_PATH];
        int fd;
        job_path(p, sizeof(p), seq, "job");
        fd = open(p, O_CREAT | O_EXCL | O_WRONLY, 0644);
        if (fd >= 0) {
            close(fd);
            if ((fd = out_keep(seq)) >= 0) close(fd);
            return seq;
        }
    }
    return -1;
}

/* Jobs join the queue one at a time, each saved under its number before the next takes one. Delete holds this while it
 * decides on a clean-up uninstall and queues it, so a job added meanwhile comes after that uninstall. */
static int add_fd = -1, add_held;
static void add_lock(void) {
    if (add_held++) return;
    if ((add_fd = open(ADD_LOCK, O_CREAT | O_RDWR | O_CLOEXEC, 0644)) >= 0)
        while (flock(add_fd, LOCK_EX) != 0 && errno == EINTR)
            ;
}

static void add_unlock(void) {
    if (--add_held) return;
    if (add_fd >= 0) close(add_fd);
    add_fd = -1;
}

static int count_state(const char *s1, const char *s2) {
    int seqs[512], n = job_list(seqs, 512), i, c = 0;
    qjob j;
    for (i = 0; i < n; i++)
        if (job_load(seqs[i], &j) == 0 && (!strcmp(j.state, s1) || (s2 && !strcmp(j.state, s2))))
            c++;
    return c;
}

/* A job is at work on id: its folder may be half there. */
int queue_running(const char *id) {
    int seqs[512], n = job_list(seqs, 512), i;
    qjob j;
    for (i = 0; i < n; i++)
        if (job_load(seqs[i], &j) == 0 && !strcmp(j.state, "running") && !strcmp(j.id, id)) return 1;
    return 0;
}

/* id has a job in the queue, in any state: one to resume or delete. */
int queue_has(const char *id) {
    int seqs[512], n = job_list(seqs, 512), i;
    qjob j;
    for (i = 0; i < n; i++)
        if (job_load(seqs[i], &j) == 0 && !strcmp(j.id, id)) return 1;
    return 0;
}

/* The queue's job that this process is, when that is id's uninstall. Else 0: run from a shell, or by another job's hook. */
int queue_uninstalling(const char *id) {
    const char *s = getenv("NEMESIS_JOB");
    qjob j;
    return s && atoi(s) > 0 && job_load(atoi(s), &j) == 0 && !strcmp(j.action, "uninstall") && !strcmp(j.id, id) ? j.seq : 0;
}

/* The job waiting right behind seq, when it is an uninstall: its seq and package. Else 0: one of another kind keeps
 * its turn, and what is behind it too. */
int queue_behind(int seq, char *id, size_t cap) {
    int seqs[512], n = job_list(seqs, 512), i;
    qjob j;
    for (i = 0; i < n; i++) {
        if (seqs[i] <= seq) continue;
        if (job_load(seqs[i], &j) != 0) return 0; /* being added: not known yet what it is */
        if (strcmp(j.state, "queued")) continue;
        if (strcmp(j.action, "uninstall")) return 0;
        snprintf(id, cap, "%s", j.id);
        return j.seq;
    }
    return 0;
}

/* Job seq, id's uninstall, goes with the running one. -1: it was cancelled; a job added since may have its number. */
int queue_take(int seq, const char *id) {
    qjob j;
    if (job_load(seq, &j) != 0 || strcmp(j.action, "uninstall") || strcmp(j.id, id) || strcmp(j.state, "queued")) return -1;
    snprintf(j.state, sizeof(j.state), "running");
    return job_save(&j);
}

/* A taken one gets its own turn after all. */
void queue_give_back(int seq) {
    qjob j;
    if (job_load(seq, &j) != 0 || strcmp(j.state, "running")) return;
    snprintf(j.state, sizeof(j.state), "queued");
    job_save(&j);
}

void queue_taken_done(int seq, int with) {
    qjob j;
    if (job_load(seq, &j) == 0) log_msg("queue: job %d %s %s rc=0, with job %d", seq, j.action, j.id, with);
    job_remove(seq);
}

/* ---- the tunnel ---- */

static int note_jobs(const char *note, const char *action, const char *state);
static void spawn_runner(void);

static int tunnel_fd = -1;
static int tunnel_bound;

/* The shim goes over the real file only: binding a symlink would cover its target. */
static void shim_bind(void) {
    struct stat a, b;
    if (lstat(SYS_REBOOT, &a) != 0 || !S_ISREG(a.st_mode)) return;
    if (stat("/system/bin", &b) == 0 && a.st_dev != b.st_dev) return; /* bound already */
    if (mount(REBOOT_SHIM, SYS_REBOOT, NULL, MS_BIND, NULL) == 0) tunnel_bound = 1;
    else log_msg("queue: reboot shim bind failed errno=%d", errno);
}

static void shim_unbind(void) {
    if (!tunnel_bound) return;
    if (umount2(SYS_REBOOT, MNT_DETACH) != 0)
        log_msg("queue: reboot shim unbind failed errno=%d", errno);
    tunnel_bound = 0;
}

static void tunnel_enter(const char *tag) {
    mkdir_p(QUEUE_DIR, 0755);
    /* CLOEXEC: a daemon a hook starts must not inherit job.lock and hang every later job (#123). */
    tunnel_fd = open(JOB_LOCK, O_CREAT | O_RDWR | O_CLOEXEC, 0644);
    if (tunnel_fd >= 0) {
        while (flock(tunnel_fd, LOCK_EX) != 0 && errno == EINTR) {
        }
    }
    shim_bind();
    setenv("NEMESIS_JOB", tag, 1);
}

static void tunnel_leave(void) {
    shim_unbind();
    unsetenv("NEMESIS_JOB");
    if (tunnel_fd >= 0) close(tunnel_fd);
    tunnel_fd = -1;
}

static void guard_exit(void) {
    tunnel_leave();
    if (note_jobs(LP_MISSING, "rebuild", "queued")) spawn_runner(); /* it asks for the restart then */
    drain_reboot();
}

void job_guard(const char *tag) {
    if (getenv("NEMESIS_JOB")) return;
    tunnel_enter(tag);
    atexit(guard_exit);
}

/* ---- reboot ---- */

void reboot_req_clear(void) {
    unlink(REBOOT_REQ);
}

void real_reboot(const char *val) {
    const char *arg;
    shim_unbind();
    lp_boot_asked();
    sync();
    log_msg("reboot %s", val);
    __system_property_set("sys.powerctl", val);
    sleep(10);
    /* init did not act (wedged or gone): go to the kernel. */
    arg = strchr(val, ',');
    if (!strcmp(val, "shutdown"))
        syscall(__NR_reboot, LINUX_REBOOT_MAGIC1, LINUX_REBOOT_MAGIC2, LINUX_REBOOT_CMD_POWER_OFF, NULL);
    else if (arg)
        syscall(__NR_reboot, LINUX_REBOOT_MAGIC1, LINUX_REBOOT_MAGIC2, LINUX_REBOOT_CMD_RESTART2, arg + 1);
    syscall(__NR_reboot, LINUX_REBOOT_MAGIC1, LINUX_REBOOT_MAGIC2, LINUX_REBOOT_CMD_RESTART, NULL);
}

/* reboot [-n] [-p] [reason], the toolbox syntax. Inside a job it only asks. */
int cmd_reboot(int argc, char **argv) {
    static char asked[160]; /* what this process asked for already */
    char val[96], tok[40] = "", line[160], old[160];
    const char *reason = NULL;
    int i, off = 0, have;
    for (i = 0; i < argc; i++) {
        if (!strcmp(argv[i], "-p")) off = 1;
        else if (argv[i][0] != '-') reason = argv[i];
    }
    if (off) snprintf(val, sizeof(val), "shutdown");
    else if (reason && *reason) snprintf(val, sizeof(val), "reboot,%s", reason);
    else snprintf(val, sizeof(val), "reboot");
    if (!getenv("NEMESIS_JOB")) {
        real_reboot(val);
        return 1;
    }
    have = read_file(REBOOT_REQ, old, sizeof(old)) > 0;
    /* A plain reboot does not replace an earlier recovery or shutdown request. */
    if (!strcmp(val, "reboot") && have && strncmp(old, "reboot ", 7))
        return 0;
    boot_token(tok, sizeof(tok));
    snprintf(line, sizeof(line), "%s %s\n", val, tok);
    /* LivePatch asks for each file it changed: the first time stands for the rest. */
    if (have && !strcmp(old, line) && !strcmp(asked, line)) return 0;
    mkdir_p(QUEUE_DIR, 0755);
    write_file(REBOOT_REQ, line, 0644);
    log_msg("queue: job %s asked for %s; deferred", getenv("NEMESIS_JOB"), val);
    fprintf(stderr, "reboot deferred until the install queue is done\n");
    snprintf(asked, sizeof(asked), "%s", line);
    return 0;
}

static int read_reply(const char *path, char *out, size_t cap, int seconds) {
    int i;
    for (i = 0; i < seconds; i++) {
        if (read_file(path, out, cap) > 0) return 0;
        sleep(1);
    }
    return -1;
}

/* The Manager's 25 s countdown; reply gets "no", "yes" or "" (silence). 1: a full partition left no room to ask, or
 * to write the answer (the reply file is there, empty). That is no yes: it may be a "no" that was lost. */
static int countdown(const char *name, char *reply, size_t cap) {
    char rp[MAX_PATH], *argv[20]; /* 6 fixed + 4 --es triples + NULL = 19 */
    int n = 0;
    mkdir_p(REBOOT_SESSION, 0777);
    chmod(REBOOT_SESSION, 0777);
    snprintf(rp, sizeof(rp), "%s/reply", REBOOT_SESSION);
    unlink(rp);
    reply[0] = 0;
    if (!is_dir(REBOOT_SESSION)) {
        log_msg("queue: no room to ask about the reboot");
        return 1;
    }
    argv[n++] = (char *)"am";
    argv[n++] = (char *)"start";
    argv[n++] = (char *)"-n";
    argv[n++] = (char *)MANAGER_DIALOG;
    argv[n++] = (char *)"-f";
    argv[n++] = (char *)"0x10000000";
    add_es(argv, &n, "nemesis_mode", "reboot_countdown");
    add_es(argv, &n, "nemesis_name", name);
    add_es(argv, &n, "session_dir", REBOOT_SESSION);
    argv[n++] = NULL;
    log_msg("queue: reboot countdown (%s)", name);
    spawn_am(argv);
    if (read_reply(rp, reply, cap, REBOOT_PROMPT_SEC) != 0 && is_file(rp)) {
        log_msg("queue: reboot countdown answered, but no room to write the answer");
        return 1;
    }
    log_msg("queue: reboot countdown reply '%.8s'", reply[0] ? reply : "(none)");
    return 0;
}

/* Reboots when a job asked for it and nothing else is queued. The Manager
 * counts down; "no" drops the request, "yes" or silence reboots. 1 = postponed. */
int drain_reboot(void) {
    char line[160], val[96], reply[32] = "";
    char *sp;
    if (read_file(REBOOT_REQ, line, sizeof(line)) <= 0) return 0;
    if (count_state("queued", "running") > 0) return 0;
    snprintf(val, sizeof(val), "%s", line);
    if ((sp = strchr(val, ' '))) *sp = 0;
    if ((sp = strchr(val, '\n'))) *sp = 0;
    if (!val[0]) snprintf(val, sizeof(val), "reboot");
    if (framework_up()) {
        if (countdown(val, reply, sizeof(reply)) || !strncmp(reply, "no", 2)) {
            log_msg("queue: user postponed %s", val);
            reboot_req_clear();
            return 1;
        }
        /* Work arrived during the countdown: finish it, then ask again. */
        if (count_state("queued", "running") > 0) return 0;
    }
    reboot_req_clear();
    real_reboot(val);
    return 0;
}

/* ---- boot scan ---- */

/* LivePatch's notes become jobs, one per package. Where there is one already it runs again, when it is to run at all:
 * state "queued". Returns how many wait for the runner now. */
static int note_jobs(const char *note, const char *action, const char *state) {
    char buf[2048], *p, *save = NULL;
    int seqs[512], n, i, lk, lost, run = 0;
    if (!is_file(note)) return 0;
    add_lock();
    lk = db_lock(LP_NOTES_LOCK); /* a package noted meanwhile would go with the note */
    if ((lost = read_file(note, buf, sizeof(buf)) < 0)) buf[0] = 0;
    n = job_list(seqs, 512);
    for (p = strtok_r(buf, "\n", &save); p; p = strtok_r(NULL, "\n", &save)) {
        pkg_rec rec;
        qjob j;
        int seq;
        for (i = 0; i < n && (job_load(seqs[i], &j) != 0 || strcmp(j.action, action) || strcmp(j.id, p)); i++) {}
        if (i < n) {
            if (strcmp(state, "queued") || !strcmp(j.state, "queued") || !strcmp(j.state, "running")) continue;
            j.rc = 0;
        } else {
            if ((seq = job_alloc()) < 0) {
                lost = 1;
                continue;
            }
            memset(&j, 0, sizeof(j));
            j.seq = seq;
            snprintf(j.action, sizeof(j.action), "%s", action);
            snprintf(j.id, sizeof(j.id), "%s", p);
            snprintf(j.name, sizeof(j.name), "%s", pkg_find(p, &rec) == 0 && rec.name[0] ? rec.name : p);
        }
        snprintf(j.state, sizeof(j.state), "%s", state);
        boot_token(j.boot, sizeof(j.boot));
        if (job_new(&j) != 0) {
            if (i == n) job_remove(j.seq);
            lost = 1; /* keep the note: the next look tries again */
            log_msg("queue: LivePatch: could not save the %s job of %s", action, p);
        } else {
            log_msg("queue: LivePatch: %s job %d of %s", action, j.seq, p);
            run += !strcmp(state, "queued");
        }
    }
    if (!lost) unlink(note);
    db_unlock(lk);
    add_unlock();
    return run;
}

/* A job that worked may have made room, or built it along: a rebuild that failed gets another turn. */
static void rebuild_again(void) {
    int seqs[512], n = job_list(seqs, 512), i;
    qjob j;
    for (i = 0; i < n; i++) {
        if (job_load(seqs[i], &j) != 0 || strcmp(j.action, "rebuild") || strcmp(j.state, "failed")) continue;
        snprintf(j.state, sizeof(j.state), "queued");
        boot_token(j.boot, sizeof(j.boot));
        j.rc = 0;
        job_save(&j);
    }
}

/* Jobs left queued or running by an earlier boot are interrupted; one that died
 * inside a hook may have half-applied its changes. */
void queue_scan_boot(void) {
    int seqs[512], n, i, cut = 0;
    char tok[40] = "", line[160];
    qjob j;
    mkdir_p(QUEUE_DIR, 0755);
    chmod(QUEUE_DIR, 0755);
    if (boot_token(tok, sizeof(tok)) != 0) {
        log_msg("queue: no boot token; boot scan skipped");
        return;
    }
    if (read_file(REBOOT_REQ, line, sizeof(line)) > 0 && !strstr(line, tok)) reboot_req_clear();
    n = job_list(seqs, 512);
    for (i = 0; i < n; i++) {
        char hook[MAX_PATH];
        if (job_load(seqs[i], &j) != 0) continue;
        if (strcmp(j.state, "queued") && strcmp(j.state, "running")) continue;
        if (!strcmp(j.boot, tok)) continue;
        job_path(hook, sizeof(hook), j.seq, "hook");
        if (is_file(hook)) j.unclean = 1;
        unlink(hook);
        snprintf(j.state, sizeof(j.state), "interrupted");
        job_save(&j);
        log_msg("queue: job %d (%s %s) interrupted by a reboot%s", j.seq, j.action, j.id,
                j.unclean ? " inside a hook" : "");
        cut++;
    }
    /* The cut-off job's live row is still in the session dir. This boot's runner scans before it writes one. */
    if (cut) {
        unlink(SESSION_DIR "/ui.job");
        ui_reset();
    }
    note_jobs(LP_DAMAGED, "repair", "interrupted");
    /* The power went before the uninstall ended. One that runs now sees to its own. */
    if (!count_state("running", NULL)) note_jobs(LP_MISSING, "rebuild", "interrupted");
}

/* ---- runner ---- */

static void spawn_runner(void) {
    pid_t pid = fork();
    if (pid < 0) return;
    if (pid == 0) {
        int fd;
        setsid();
        if (fork() != 0) _exit(0);
        fd = open("/dev/null", O_RDWR);
        if (fd >= 0) {
            dup2(fd, 0);
            dup2(fd, 1);
            dup2(fd, 2);
            if (fd > 2) close(fd);
        }
        unsetenv("NEMESIS_JOB");
        unsetenv("NEMESIS_PACKAGE");
        unsetenv("NEMESIS_SETTING");
        execl(BIN_PATH, "nemesis", "queue", "run", "--detach", (char *)NULL);
        _exit(127);
    }
    waitpid(pid, NULL, 0);
}

/* nemesis queue run, with or without --detach. */
static int is_runner(pid_t pid) {
    char path[64], buf[256], *a;
    int fd, n;
    snprintf(path, sizeof(path), "/proc/%d/cmdline", (int)pid);
    if ((fd = open(path, O_RDONLY | O_CLOEXEC)) < 0) return 0;
    n = (int)read(fd, buf, sizeof(buf) - 1);
    close(fd);
    if (n <= 0) return 0;
    buf[n] = 0;
    if (!strstr(buf, "nemesis")) return 0;
    a = buf + strlen(buf) + 1;
    if (a >= buf + n || strcmp(a, "queue")) return 0;
    a += strlen(a) + 1;
    return a < buf + n && !strcmp(a, "run");
}

static int held = -1, next_seq;

/* Wipe, which holds job.lock already: the runner is between jobs or counting down to a reboot. It is stopped, and
 * run.lock stays held so no other starts until the wipe exits; left running, it would run the next job on what the
 * wipe removed, or reboot when the countdown's answer folder goes. 0 lets the queue go on (a wipe that stopped). */
void queue_hold(int on) {
    int tries, seqs[512], n, i;
    qjob j;
    if (!on) {
        if (held < 0) return;
        /* The job the runner had taken up next never started (job.lock was the wipe's): it waits its turn again. */
        if (next_seq && job_load(next_seq, &j) == 0 && !strcmp(j.state, "running")) {
            snprintf(j.state, sizeof(j.state), "queued");
            job_save(&j);
        }
        close(held);
        held = -1;
        if (count_state("queued", NULL)) spawn_runner(); /* a pending reboot alone is asked for as the wipe exits */
        return;
    }
    if ((held = open(RUN_LOCK, O_CREAT | O_RDWR | O_CLOEXEC, 0644)) < 0) return;
    for (tries = 0; flock(held, LOCK_EX | LOCK_NB) != 0; tries++) {
        DIR *d;
        struct dirent *e;
        if (tries == 30 || !(d = opendir("/proc"))) {
            log_msg("queue: the runner did not stop");
            close(held);
            held = -1;
            return;
        }
        while ((e = readdir(d))) {
            pid_t pid = (pid_t)atoi(e->d_name);
            if (pid > 1 && pid != getpid() && is_runner(pid) && kill(pid, SIGKILL) == 0)
                log_msg("queue: runner pid=%d stopped", (int)pid);
        }
        closedir(d);
        usleep(100000);
        n = job_list(seqs, 512);
        for (i = 0; i < n; i++)
            if (job_load(seqs[i], &j) == 0 && !strcmp(j.state, "running")) next_seq = seqs[i];
    }
}

/* One line per finished job, for whoever runs or follows the queue from a shell. */
static void report_job(int seq, const char *action, const char *id, int ok, int rc) {
    char tail[600], p[MAX_PATH];
    if (ok) {
        printf("%d %s %s: ok\n", seq, action, id);
    } else {
        job_path(p, sizeof(p), seq, "out");
        last_line(p, 0, tail, sizeof(tail)); /* its error */
        printf("%d %s %s: failed rc=%d%s%s\n", seq, action, id, rc, tail[0] ? ": " : "", tail);
    }
    fflush(stdout);
}

static int unsaved; /* the job that failed and could not be marked so: the runner stops rather than run it again */

/* A failed job for what j has just tried again goes, with its row: j has done it, or says now why not. One for a newer
 * version stays. */
static void drop_older(const qjob *j, int rc) {
    int seqs[512], n = job_list(seqs, 512), i;
    qjob k;
    for (i = 0; i < n; i++) {
        if (seqs[i] == j->seq || job_load(seqs[i], &k) != 0 || strcmp(k.state, "failed") || strcmp(k.action, j->action) ||
            strcmp(k.id, j->id))
            continue;
        if (!strcmp(k.ver, j->ver) ||
            (rc == 0 && ver_valid(j->ver) && (!k.ver[0] || (ver_valid(k.ver) && ver_cmp(k.ver, j->ver) < 0))))
            job_remove(seqs[i]);
    }
}

static int run_job(qjob *j) {
    char seqs[16], out[MAX_PATH], ui[160];
    int list[512], n, i, fd, full, try = j->try;
    pid_t pid;
    int st, rc = 1;
    j->try = 0; /* the answer is for this run: another may find more to ask about */
    snprintf(seqs, sizeof(seqs), "%d", j->seq);
    snprintf(j->state, sizeof(j->state), "running");
    boot_token(j->boot, sizeof(j->boot));
    job_save(j);
    snprintf(ui, sizeof(ui), "%d %s\n", j->seq, j->id);
    write_file(SESSION_DIR "/ui.job", ui, 0644);
    fd = out_keep(j->seq);
    /* Not started on a full partition: it would fail part-way, with nothing written of why. */
    full = !room();
    if (full) {
        rc = 6;
        if (fd >= 0) write(fd, NO_ROOM "\n", strlen(NO_ROOM "\n"));
        log_msg("queue: job %d not started: no free space", j->seq);
    } else {
        tunnel_enter(seqs);
        /* Not before: another install of it may have ended while this one waited for the lock. */
        if (!strcmp(j->action, "install") && !j->first && pkg_find(j->id, NULL) != 0) {
            j->first = 1;
            job_save(j);
        }
    }
    pid = full ? -1 : fork();
    if (pid == 0) {
        char *argv[9];
        int n = 0;
        if (fd >= 0) {
            dup2(fd, 1);
            dup2(fd, 2);
            if (fd > 2) close(fd);
        }
        argv[n++] = (char *)"nemesis";
        if (!strcmp(j->action, "uninstall") || !strcmp(j->action, "restore")) {
            argv[n++] = j->action;
            argv[n++] = j->id;
        } else if (!strcmp(j->action, "repair") || !strcmp(j->action, "rebuild")) {
            argv[n++] = (char *)"livepatch";
            argv[n++] = j->action;
            argv[n++] = j->id;
        } else {
            argv[n++] = (char *)"install";
            /* Installed by now (an update, or a resumed install): replace in place. Looked up again: first stays 1
             * for a retry, also when the package has got in meanwhile. */
            if (pkg_find(j->id, NULL) == 0) argv[n++] = (char *)"--update";
            if (j->risk) argv[n++] = (char *)"--accept-risk";
            if (try) argv[n++] = (char *)"--try-anyway";
            argv[n++] = j->zip;
        }
        argv[n++] = NULL;
        execv(BIN_PATH, argv);
        _exit(127);
    }
    if (fd >= 0) close(fd);
    if (pid > 0) {
        while (waitpid(pid, &st, 0) < 0 && errno == EINTR) {
        }
        rc = WIFEXITED(st) ? WEXITSTATUS(st) : 1;
    }
    job_path(out, sizeof(out), j->seq, "hook");
    unlink(out);
    /* An uninstall that died had others with it: they get their own turn. */
    n = job_list(list, 512);
    for (i = 0; i < n; i++)
        if (list[i] != j->seq) queue_give_back(list[i]);
    note_jobs(LP_MISSING, "rebuild", "queued"); /* while j has its number */
    if (rc == 0) {
        job_remove(j->seq);
    } else {
        snprintf(j->state, sizeof(j->state), "failed");
        j->rc = rc;
        if (job_save(j) != 0) unsaved = j->seq;
    }
    drop_older(j, rc);
    /* Its result saved first: a wipe that takes job.lock next takes a job still "running" for one that never started.
     * What it prints after: the reader of a pipe it writes to may have stopped. */
    tunnel_leave();
    log_msg("queue: job %d %s %s rc=%d", j->seq, j->action, j->id, rc);
    if (rc == 0) rebuild_again();
    report_job(j->seq, j->action, j->id, rc == 0, rc);
    return rc;
}

static int next_queued(qjob *j) {
    int seqs[512], n = job_list(seqs, 512), i;
    for (i = 0; i < n; i++)
        if (job_load(seqs[i], j) == 0 && !strcmp(j->state, "queued")) return 0;
    return -1;
}

/* Following a runner that holds run.lock: its job rows and status line, until it lets go. */
static void queue_follow(int fd) {
    static struct { int seq, done; char action[16], id[MAX_ID], state[16]; } t[512];
    int nt = 0, seqs[512], n, i, k, alive;
    char st[200], last[200] = "", *nl;
    qjob j;
    printf("the queue is already running; following it\n");
    fflush(stdout);
    for (;;) {
        if (read_file(UI_STATUS, st, sizeof(st)) > 0) {
            if ((nl = strchr(st, '\n'))) *nl = 0;
            if (st[0] && strcmp(st, last)) {
                printf("  %s\n", st);
                fflush(stdout);
                snprintf(last, sizeof(last), "%s", st);
            }
        }
        n = job_list(seqs, 512);
        for (i = 0; i < n; i++) {
            if (job_load(seqs[i], &j) != 0) continue;
            for (k = 0; k < nt && t[k].seq != j.seq; k++) {
            }
            if (k == nt) {
                if (nt >= 512) continue;
                memset(&t[nt], 0, sizeof(t[0]));
                t[nt].seq = j.seq;
                snprintf(t[nt].action, sizeof(t[0].action), "%s", j.action);
                snprintf(t[nt].id, sizeof(t[0].id), "%s", j.id);
                if (strcmp(j.state, "queued") && strcmp(j.state, "running")) t[nt].done = 1; /* failed before we came */
                nt++;
            }
            if (!t[k].done && strcmp(j.state, t[k].state)) {
                if (!strcmp(j.state, "failed") || !strcmp(j.state, "interrupted")) {
                    report_job(j.seq, j.action, j.id, 0, j.rc);
                    t[k].done = 1;
                } else if (!strcmp(j.state, "running")) {
                    printf("%d %s %s: running\n", j.seq, j.action, j.id);
                    fflush(stdout);
                }
                snprintf(t[k].state, sizeof(t[0].state), "%s", j.state);
            }
        }
        for (k = 0; k < nt; k++) { /* a job that finished well is removed; so is one deleted while queued */
            if (t[k].done) continue;
            for (alive = 0, i = 0; i < n && !alive; i++) alive = seqs[i] == t[k].seq;
            if (!alive) {
                if (!strcmp(t[k].state, "running")) report_job(t[k].seq, t[k].action, t[k].id, 1, 0);
                else printf("%d %s %s: left the queue (deleted, or it ran between two checks)\n", t[k].seq, t[k].action, t[k].id);
                fflush(stdout);
                t[k].done = 1;
            }
        }
        if (flock(fd, LOCK_EX | LOCK_NB) == 0) return;
        sleep(1);
    }
}

/* What the queue left: jobs still in it and a pending reboot. */
static void queue_summary(void) {
    int seqs[512], n = job_list(seqs, 512), i, left = 0;
    qjob j;
    for (i = 0; i < n; i++)
        if (job_load(seqs[i], &j) == 0) {
            if (!left++) printf("left in the queue:\n");
            printf("  %d %s %s %s rc=%d%s\n", j.seq, j.state, j.action, j.id, j.rc, j.unclean ? " (stopped inside a script)" : "");
        }
    if (!left) printf("queue empty\n");
    if (is_file(REBOOT_REQ)) printf("reboot pending: the Manager is counting it down, or it applies at the next boot\n");
    fflush(stdout);
}

/* detach: return at once when another runner has the queue (spawn_runner's own runner). Otherwise
 * follow that runner from the shell, then run what it left and report the queue. */
static int queue_run(int detach) {
    /* CLOEXEC: a daemon a job starts must not inherit run.lock and block every later runner. */
    int fd = open(RUN_LOCK, O_CREAT | O_RDWR | O_CLOEXEC, 0644), seqs[512], n, i;
    qjob j;
    if (fd < 0) return 1;
    if (flock(fd, LOCK_EX | LOCK_NB) != 0) {
        if (detach) return 0; /* another runner owns the queue and will pick our job up */
        queue_follow(fd);
    }
    signal(SIGHUP, SIG_IGN);
    signal(SIGPIPE, SIG_IGN);
    unsetenv("NEMESIS_JOB");
    note_jobs(LP_MISSING, "rebuild", "queued"); /* of an uninstall from a shell that is not over yet: this runner waits for it */
    queue_scan_boot();
    /* Holding run.lock, any "running" job is left over from a runner that died. */
    n = job_list(seqs, 512);
    for (i = 0; i < n; i++)
        if (job_load(seqs[i], &j) == 0 && !strcmp(j.state, "running")) {
            snprintf(j.state, sizeof(j.state), "interrupted");
            job_save(&j);
        }
    for (;;) {
        while (!unsaved && next_queued(&j) == 0) run_job(&j);
        if (unsaved) log_msg("queue: job %d could not be marked failed; the queue stops", unsaved);
        if (!detach && is_file(REBOOT_REQ) && count_state("queued", "running") == 0) {
            printf("reboot requested: asking on the head unit's screen\n");
            fflush(stdout);
        }
        drain_reboot();
        if (unsaved || next_queued(&j) != 0) break;
    }
    unlink(SESSION_DIR "/ui.job");
    if (!detach) queue_summary();
    close(fd);
    return 0;
}

/* ---- commands ---- */

static int queue_add(int argc, char **argv) {
    const char *zip = NULL;
    int i, move = 0, moved, risk = 0, seq;
    ini_file ini;
    pkg_meta m;
    struct stat st;
    struct statfs fs;
    char dst[MAX_PATH];
    qjob j;
    for (i = 0; i < argc; i++) {
        if (!strcmp(argv[i], "--move")) move = 1;
        else if (!strcmp(argv[i], "--accept-risk")) risk = 1;
        else if (argv[i][0] != '-') zip = argv[i];
    }
    if (!zip || stat(zip, &st) != 0 || !S_ISREG(st.st_mode)) {
        fprintf(stderr, "usage: nemesis queue add [--accept-risk] [--move] <zip>\n");
        return 1;
    }
    if (load_zip_meta(zip, &ini, &m) != 0) return 1;
    ini_free(&ini);
    /* The zip, its extracted copy, and room for the install itself: all on NEMESIS storage. */
    mkdir_p(QUEUE_ZIPS, 0755);
    if (statfs(QUEUE_ZIPS, &fs) == 0 &&
        (unsigned long long)fs.f_bavail * fs.f_bsize < (unsigned long long)st.st_size * 3) {
        fprintf(stderr, "not enough free space in NEMESIS storage for %s\n", m.id);
        return 6;
    }
    seq = job_alloc();
    if (seq < 0) {
        fprintf(stderr, "queue: no free job slot\n");
        return 1;
    }
    job_path(dst, sizeof(dst), seq, "zip");
    moved = move && rename(zip, dst) == 0;
    /* On disk before the job is saved and before a moved zip's original goes: a power cut soon after queueing would
     * leave an empty zip. */
    if ((!moved && copy_file(zip, dst, 0644) != 0) || fsync_path(dst) != 0) {
        fprintf(stderr, "queue: could not copy %s\n", zip);
        /* A moved zip is the caller's only copy: it goes back, or out of the job names, where the next job would take
         * its place. If neither works, its job slot stays taken. */
        if (moved && rename(dst, zip) != 0) {
            char kept[MAX_PATH];
            int k, fd = -1;
            /* Its name taken with O_EXCL first, as job slots are: rename() would replace a zip an earlier job kept. */
            for (k = 0; k < 100 && fd < 0; k++) {
                if (k) snprintf(kept, sizeof(kept), "%s/kept-%08d-%d.zip", QUEUE_ZIPS, seq, k);
                else snprintf(kept, sizeof(kept), "%s/kept-%08d.zip", QUEUE_ZIPS, seq);
                fd = open(kept, O_CREAT | O_EXCL | O_WRONLY, 0644);
                if (fd < 0 && errno != EEXIST) break;
            }
            if (fd >= 0) {
                close(fd);
                if (rename(dst, kept) == 0) {
                    job_path(dst, sizeof(dst), seq, "job");
                    unlink(dst);
                    snprintf(dst, sizeof(dst), "%s", kept);
                } else {
                    unlink(kept);
                }
            }
            fprintf(stderr, "queue: the zip is left at %s\n", dst);
            return 1;
        }
        job_remove(seq);
        return 1;
    }
    if (move && !moved) unlink(zip);
    chmod(dst, 0644);
    memset(&j, 0, sizeof(j));
    j.seq = seq;
    snprintf(j.action, sizeof(j.action), "install");
    snprintf(j.id, sizeof(j.id), "%s", m.id);
    snprintf(j.name, sizeof(j.name), "%s", m.name[0] ? m.name : m.id);
    snprintf(j.zip, sizeof(j.zip), "%s", dst);
    /* Not a download, which is gone from there; nor a name that would add lines of its own. */
    if (!move && !strchr(zip, '\n')) snprintf(j.from, sizeof(j.from), "%s", zip);
    snprintf(j.ver, sizeof(j.ver), "%s", m.pkg_ver);
    snprintf(j.state, sizeof(j.state), "queued");
    boot_token(j.boot, sizeof(j.boot));
    j.risk = risk;
    if (job_new(&j) != 0) {
        save_failed();
        job_remove(seq);
        return 1;
    }
    printf("queued %d %s\n", seq, m.id);
    fflush(stdout);
    spawn_runner();
    return 0;
}

/* action: uninstall, restore or repair. */
int queue_installed(const char *action, const char *id) {
    pkg_rec rec;
    qjob j;
    int seq;
    if (!id || pkg_find(id, &rec) != 0) {
        fprintf(stderr, "not installed: %s\n", id ? id : "");
        return 1;
    }
    add_lock();
    seq = job_alloc();
    if (seq < 0) {
        add_unlock();
        return 1;
    }
    memset(&j, 0, sizeof(j));
    j.seq = seq;
    snprintf(j.action, sizeof(j.action), "%s", action);
    snprintf(j.id, sizeof(j.id), "%s", id);
    snprintf(j.name, sizeof(j.name), "%s", rec.name[0] ? rec.name : id);
    snprintf(j.state, sizeof(j.state), "queued");
    boot_token(j.boot, sizeof(j.boot));
    if (job_new(&j) != 0) {
        save_failed();
        job_remove(seq);
        add_unlock();
        return 1;
    }
    add_unlock();
    printf("queued %d %s\n", seq, id);
    fflush(stdout);
    spawn_runner();
    return 0;
}

/* seq, or "all" for every interrupted job. Failed jobs may be retried one by one. */
static int queue_resume(int argc, char **argv) {
    const char *which = NULL;
    int i, risk = 0, try = 0, seqs[512], n, hit = 0;
    qjob j;
    for (i = 0; i < argc; i++) {
        if (!strcmp(argv[i], "--accept-risk")) risk = 1;
        else if (!strcmp(argv[i], "--try-anyway")) try = 1;
        else which = argv[i];
    }
    if (!which) return 1;
    n = job_list(seqs, 512);
    for (i = 0; i < n; i++) {
        int all = !strcmp(which, "all");
        if (!all && seqs[i] != atoi(which)) continue;
        if (job_load(seqs[i], &j) != 0) continue;
        if (strcmp(j.state, "interrupted") && (all || strcmp(j.state, "failed"))) continue;
        snprintf(j.state, sizeof(j.state), "queued");
        boot_token(j.boot, sizeof(j.boot));
        j.rc = 0;
        j.unclean = 0;
        if (risk) j.risk = 1;
        j.try = try;
        job_save(&j);
        hit++;
    }
    if (!hit) {
        fprintf(stderr, "queue: nothing to resume\n");
        return 1;
    }
    spawn_runner();
    return 0;
}

/* Another job of id waits or runs: what the package has in place is that job's to replace. */
static int other_job(const char *id, int seq) {
    int seqs[512], n = job_list(seqs, 512), i;
    qjob j;
    for (i = 0; i < n; i++)
        if (seqs[i] != seq && job_load(seqs[i], &j) == 0 && !strcmp(j.id, id) && strcmp(j.action, "rebuild") &&
            (!strcmp(j.state, "queued") || !strcmp(j.state, "running")))
            return 1;
    return 0;
}

/* An install whose package is not registered: it stopped before that, or a power cut took the entry back. What it put
 * in place goes. Once its folder is made, its files, Android apps, services and LivePatch patches may be in place too:
 * the package is registered again and uninstalled by a job of its own, as any package is. -1: it could not be. */
static int discard_install(const qjob *j) {
    char p[MAX_PATH], err[128];
    ini_file ini;
    pkg_meta m;
    pkg_rec rec;
    int files;
    snprintf(p, sizeof(p), "%s/%s", NEMESIS_APPS, j->id);
    if ((files = is_dir(p))) {
        memset(&rec, 0, sizeof(rec));
        snprintf(rec.id, sizeof(rec.id), "%s", j->id);
        snprintf(rec.name, sizeof(rec.name), "%s", j->name[0] ? j->name : j->id);
        snprintf(rec.types, sizeof(rec.types), "application");
        snprintf(p, sizeof(p), "%s/%s/NEMESIS.data", NEMESIS_APPS, j->id);
        if (ini_load(&ini, p) == 0) {
            if (meta_parse(&ini, &m, err, sizeof(err)) == 0) snprintf(rec.types, sizeof(rec.types), "%s", m.types);
            ini_free(&ini);
        }
        if (pkg_upsert(&rec) != 0) {
            fprintf(stderr, "queue: cannot register %s to uninstall what it left (disk full?)\n", j->id);
            return -1;
        }
        log_msg("queue: %s was not registered; it is again, to be uninstalled", j->id);
    }
    lp_discard(j->id); /* once registered, pkg/<id> stays for the uninstall */
    if (files && queue_installed("uninstall", j->id) != 0) { /* not registered again, so the next Delete starts over */
        fprintf(stderr, "queue: cannot queue the uninstall of %s (disk full?)\n", j->id);
        if (pkg_remove(j->id) != 0)
            fprintf(stderr, "queue: %s shows as installed: uninstall it when there is space\n", j->id);
        return -1;
    }
    return 0;
}

static int queue_delete(const char *which) {
    int seqs[512], n = job_list(seqs, 512), i, hit = 0;
    char stage[MAX_PATH];
    qjob j;
    if (!which) return 1;
    for (i = 0; i < n; i++) {
        int all = !strcmp(which, "all");
        if (!all && seqs[i] != atoi(which)) continue;
        if (job_load(seqs[i], &j) != 0) j.action[0] = j.state[0] = 0;
        if (!strcmp(j.state, "running")) {
            if (!all) {
                fprintf(stderr, "queue: job %d is running\n", seqs[i]);
                return 2;
            }
            continue;
        }
        if (all && strcmp(j.state, "interrupted") && strcmp(j.state, "failed")) continue;
        if (strcmp(j.action, "repair") && j.id[0] && other_job(j.id, seqs[i])) {
            job_remove(seqs[i]);
            hit++;
            continue;
        }
        /* What its LivePatch work left shares tmp/ and the table with the job that runs: not beside it. */
        if (strcmp(j.action, "repair") && (!strcmp(j.state, "interrupted") || !strcmp(j.state, "failed") || lp_is_off(j.id)) &&
            lp_job_wait(0) != 0) {
            fprintf(stderr, "queue: another job is running; remove job %d when it is done\n", seqs[i]);
            if (!all) return 2;
            continue;
        }
        /* The zip it unpacked: no other job of the package needs it. An install from the shell has no row in the queue,
         * so while a job runs it stays. */
        if (!strcmp(j.action, "install") && j.id[0] && lp_job_wait(0) == 0) {
            snprintf(stage, sizeof(stage), "%s/%s", STAGE_DIR, j.id);
            rm_rf(stage);
        }
        if (!strcmp(j.action, "install") && (!strcmp(j.state, "interrupted") || !strcmp(j.state, "failed")) &&
            pkg_find(j.id, NULL) != 0) {
            if (discard_install(&j) != 0) {
                if (!all) return 1;
                continue;
            }
            job_remove(seqs[i]);
            hit++;
            continue;
        }
        job_remove(seqs[i]);
        hit++;
        /* Delete on a damaged output uninstalls the package; a stopped job's ports go to the cache. */
        if (!strcmp(j.action, "repair")) {
            if (pkg_find(j.id, NULL) == 0) queue_installed("uninstall", j.id);
        } else if ((!strcmp(j.state, "interrupted") || !strcmp(j.state, "failed") || lp_is_off(j.id)) && lp_discard(j.id))
            queue_installed("repair", j.id); /* it stays, and its patches were off already */
    }
    return hit ? 0 : 1;
}

static int queue_list(void) {
    int seqs[512], n = job_list(seqs, 512), i;
    qjob j;
    for (i = 0; i < n; i++)
        if (job_load(seqs[i], &j) == 0)
            printf("%d %s %s %s rc=%d unclean=%d\n", j.seq, j.state, j.action, j.id, j.rc, j.unclean);
    if (is_file(REBOOT_REQ)) printf("reboot requested\n");
    fflush(stdout);
    return 0;
}

int cmd_queue(int argc, char **argv) {
    const char *op = argc > 0 ? argv[0] : "";
    mkdir_p(QUEUE_DIR, 0755);
    chmod(QUEUE_DIR, 0755);
    if (!strcmp(op, "add") || !strcmp(op, "delete")) { /* one at a time: add_lock() */
        int r;
        add_lock();
        r = !strcmp(op, "add") ? queue_add(argc - 1, argv + 1) : queue_delete(argc > 1 ? argv[1] : NULL);
        add_unlock();
        return r;
    }
    if (!strcmp(op, "uninstall") || !strcmp(op, "restore")) return queue_installed(op, argc > 1 ? argv[1] : NULL);
    if (!strcmp(op, "resume")) return queue_resume(argc - 1, argv + 1);
    if (!strcmp(op, "list")) return queue_list();
    /* From a job's own hook, following would wait on the runner that waits on the hook. */
    if (!strcmp(op, "run")) return queue_run((argc > 1 && !strcmp(argv[1], "--detach")) || getenv("NEMESIS_JOB"));
    fprintf(stderr, "usage: nemesis queue add|uninstall|restore|resume|delete|list|run ...\n");
    return 1;
}
