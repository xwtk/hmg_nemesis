/* util.c's log rotation and last_line on the host. Build: make test-log
 * Not covered here: the no-space path (needs a full filesystem; checked on the unit). */
#include "../native/nemesis.h"

#include <sys/stat.h>
#include <sys/wait.h>

/* ensure_dirs (util.c) mounts NEMESIS storage; storage.c needs the unit. */
int storage_up(void) {
    return 0;
}

static int failed, passed;

static void check(int ok, const char *what) {
    if (ok) {
        passed++;
        return;
    }
    failed++;
    fprintf(stderr, "FAIL: %s\n", what);
}

static long long size_of(const char *p) {
    struct stat st;
    return stat(p, &st) == 0 ? (long long)st.st_size : -1;
}

/* A log just over the cap whose last bytes are `tail`. */
static void fill(const char *p, const char *tail) {
    static char block[65536];
    long long left = LOG_MAX_BYTES + 1000;
    int fd = open(p, O_WRONLY | O_CREAT | O_TRUNC, 0644);
    memset(block, 'x', sizeof(block));
    while (left > 0) {
        size_t n = left < (long long)sizeof(block) ? (size_t)left : sizeof(block);
        if (write(fd, block, n) != (ssize_t)n) break;
        left -= (long long)n;
    }
    if (write(fd, tail, strlen(tail)) < 0) perror("write");
    close(fd);
}

static int ends_with(const char *p, const char *s) {
    char buf[64];
    size_t n = strlen(s);
    int fd = open(p, O_RDONLY), ok;
    if (fd < 0 || lseek(fd, -(off_t)n, SEEK_END) < 0) {
        if (fd >= 0) close(fd);
        return 0;
    }
    ok = read(fd, buf, n) == (ssize_t)n && !memcmp(buf, s, n);
    close(fd);
    return ok;
}

/* last_line of text, from offset from on. */
static int last_is(const char *p, const char *text, long from, const char *want) {
    char got[64];
    write_file(p, text, 0644);
    last_line(p, from, got, sizeof(got));
    return !strcmp(got, want);
}

int main(void) {
    char dir[] = "/tmp/nemesis-log-XXXXXX", log[300], prev[300], tmp[300];
    int other;
    if (!mkdtemp(dir)) return 1;
    snprintf(log, sizeof(log), "%s/a.log", dir);
    snprintf(prev, sizeof(prev), "%s/a.log.1", dir);
    snprintf(tmp, sizeof(tmp), "%s/a.log.1.tmp", dir);

    /* Under the cap a line is just appended. */
    log_append(log, "one\n");
    check(size_of(log) == 4 && size_of(prev) == -1, "small log appended, no .1");
    check(log_bound(log) == 0 && size_of(log) == 4, "log_bound leaves a small log");

    /* Over the cap: the newest LOG_MAX_BYTES go to .1, the live log keeps only the new line. */
    fill(log, "OLD-END\n");
    log_append(log, "new\n");
    check(size_of(log) == 4, "live log emptied before the new line");
    check(size_of(prev) == LOG_MAX_BYTES, "the .1 copy holds the newest LOG_MAX_BYTES");
    check(ends_with(prev, "OLD-END\n"), ".1 ends with the newest old line");
    check(size_of(tmp) == -1, "no temp copy left");

    /* A service's O_APPEND fd keeps writing at the start after log_bound empties the file. */
    fill(log, "SVC\n");
    other = open(log, O_WRONLY | O_APPEND);
    check(log_bound(log) == 1, "log_bound says it emptied the log");
    check(size_of(log) == 0, "log_bound empties an over-cap log");
    check(write(other, "after\n", 6) == 6 && size_of(log) == 6, "service writes land at offset 0");
    close(other);
    check(ends_with(prev, "SVC\n"), "log_bound kept the old content in .1");

    /* A writer faster than the copy (1 MB blocks, 64 MB in all): the copy stops at twice the cap. */
    write_file(log, "", 0644);
    if ((other = fork()) == 0) {
        static char block[1 << 20];
        int fd = open(log, O_WRONLY | O_APPEND), k;
        memset(block, 'w', sizeof(block));
        for (k = 0; k < 64 && write(fd, block, sizeof(block)) == (ssize_t)sizeof(block); k++) {
        }
        _exit(0);
    }
    while (size_of(log) < 8LL << 20) usleep(1000);
    check(log_bound(log) == 1, "log_bound empties a log written fast");
    waitpid(other, NULL, 0);
    check(size_of(prev) >= LOG_MAX_BYTES && size_of(prev) <= 2LL * LOG_MAX_BYTES, "a fast writer's .1 is at most twice the cap");
    fill(log, "SVC\n");
    log_bound(log);

    /* A failed rotation (the temp copy cannot be created) keeps the log and the old .1, and the next
     * attempt waits LOG_RETRY_SEC even once the cause is gone. */
    fill(log, "KEEP\n");
    mkdir(tmp, 0755);
    log_bound(log);
    check(size_of(log) > LOG_MAX_BYTES && ends_with(log, "KEEP\n"), "failed rotation keeps the live log");
    check(ends_with(prev, "SVC\n"), "failed rotation keeps the previous .1");
    rmdir(tmp);
    log_bound(log);
    log_append(log, "line\n");
    check(size_of(log) > LOG_MAX_BYTES && ends_with(log, "line\n"), "no retry within LOG_RETRY_SEC, line kept");

    check(last_is(log, "one\ntwo\n", 0, "two"), "the last line");
    check(last_is(log, "one\ntwo \r\n\n  \n", 0, "two"), "blank ends are skipped");
    check(last_is(log, "only", 0, "only"), "a single line without its end");
    check(last_is(log, "one\ntwo\n", 8, ""), "nothing printed since");
    check(last_is(log, "one\ntwo\nthree\n", 4, "three"), "printed since");
    check(last_is(log, "one\n\n", 4, ""), "only blanks since");
    fill(log, "\nEND\n");
    last_line(log, 0, tmp, sizeof(tmp));
    check(!strcmp(tmp, "END"), "the end of a big file");
    unlink(log);
    last_line(log, 0, tmp, sizeof(tmp));
    check(!tmp[0], "no file, no line");

    unlink(prev);
    rmdir(dir);
    printf("%d passed, %d failed\n", passed, failed);
    return failed != 0;
}
