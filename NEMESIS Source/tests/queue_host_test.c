/* LivePatch's notes for the queue on the host: a package noted while the queue makes jobs of the note is not lost.
 * Build: make test-queue */
#include "../native/nemesis.h"
#undef NEMESIS_ROOT
#undef NEMESIS_LOGS
#undef QUEUE_DIR
#define T "out/queue-test"
#define NEMESIS_ROOT T "/data"
#define NEMESIS_LOGS NEMESIS_ROOT "/logs"
#define QUEUE_DIR T "/queue"
#include "../native/livepatch.c"
#define pkg_find noted_meanwhile
static int noted_meanwhile(const char *id, pkg_rec *rec);
#include "../native/queue.c"

static int failed, passed;
static pid_t writer;

static void check(int ok, const char *what) {
    if (ok) {
        passed++;
        return;
    }
    failed++;
    fprintf(stderr, "FAIL: %s\n", what);
}

int __system_property_set(const char *key, const char *value) { return key && value ? 0 : -1; }

/* note_jobs() asks for the name of what it has read: another process notes one more package just then. */
static int noted_meanwhile(const char *id, pkg_rec *rec) {
    (void)id;
    (void)rec;
    if (writer) return -1;
    if ((writer = fork()) == 0) {
        note_add(LP_MISSING, "c.d");
        _exit(0);
    }
    usleep(300000);
    return -1;
}

/* How many jobs rebuild id. */
static int jobs(const char *id) {
    int seqs[512], n = job_list(seqs, 512), i, c = 0;
    qjob j;
    for (i = 0; i < n; i++)
        if (job_load(seqs[i], &j) == 0 && !strcmp(j.action, "rebuild") && !strcmp(j.id, id) && !strcmp(j.state, "queued")) c++;
    return c;
}

int main(void) {
    char buf[64];
    if (system("rm -rf " T) != 0) return 1;
    lp_dirs();
    mkdir_p(NEMESIS_LOGS, 0755);
    mkdir_p(QUEUE_DIR, 0755);

    check(note_jobs(LP_MISSING, "rebuild", "queued") == 0, "no note, no job");
    note_add(LP_MISSING, "a.b");
    note_add(LP_MISSING, "a.b.c");
    note_add(LP_MISSING, "a.b");
    check(read_file(LP_MISSING, buf, sizeof(buf)) > 0 && !strcmp(buf, "a.b\na.b.c\n"), "a package is noted once");

    check(note_jobs(LP_MISSING, "rebuild", "queued") == 2, "each package gets a job");
    waitpid(writer, NULL, 0);
    check(read_file(LP_MISSING, buf, sizeof(buf)) > 0 && !strcmp(buf, "c.d\n"), "what was noted meanwhile is still noted");
    check(note_jobs(LP_MISSING, "rebuild", "queued") == 1, "and gets its job the next time");
    check(!is_file(LP_MISSING), "then the note is gone");
    check(jobs("a.b") == 1 && jobs("a.b.c") == 1 && jobs("c.d") == 1, "one job for each package");

    note_add(LP_MISSING, "a.b");
    check(note_jobs(LP_MISSING, "rebuild", "queued") == 0 && jobs("a.b") == 1, "one that waits already gets no second job");

    printf("queue: %d passed, %d failed\n", passed, failed);
    return failed != 0;
}
