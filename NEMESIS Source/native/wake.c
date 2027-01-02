/* What the USB handler, svcmgr and the watchdog sleep on, in place of looking every second or two. An event only says "look
 * again": the loop then looks at everything itself, and does so now and then without one. Host-tested in
 * tests/wake_host_test.c. */
#include "nemesis.h"

#include <poll.h>
#include <signal.h>
#include <sys/inotify.h>
#include <sys/prctl.h>
#include <time.h>

/* IN_ONESHOT: a file written all the time wakes a loop once per look, not once per write. */
#define WAKE_MASK (IN_CREATE | IN_MODIFY | IN_CLOSE_WRITE | IN_ATTRIB | IN_MOVE | IN_DELETE | IN_ONESHOT)

enum { FILES, MOUNTS, CHILD, GIVEN, SOURCES = GIVEN + 2 };
static int src[SOURCES] = {-1, -1, -1, -1, -1};
static int child_in = -1; /* the end the signal handler writes to */
static int unsure;

static int own(int fd) {
    if (fd < 0) return fd;
    fcntl(fd, F_SETFD, FD_CLOEXEC);
    fcntl(fd, F_SETFL, fcntl(fd, F_GETFL, 0) | O_NONBLOCK);
    return fd;
}

/* From here on wake_sure() is 0, and the loop looks as often as it did without events. */
void wake_unsure(const char *why) {
    if (!unsure) log_msg("wake: %s; looking by the clock", why);
    unsure = 1;
}

/* 1: all that was asked for below will be told. */
int wake_sure(void) {
    return !unsure;
}

/* A mount or an unmount. /proc/mounts is always readable; only POLLPRI and POLLERR mean that it changed. */
void wake_mounts(void) {
    if (src[MOUNTS] < 0 && (src[MOUNTS] = own(open("/proc/mounts", O_RDONLY))) < 0) wake_unsure("no /proc/mounts");
}

/* The next change in the folder dir (or to the file), one only: ask again before each look. One that is not there tells
 * nothing, its parent does. */
void wake_dir(const char *dir) {
    if (src[FILES] < 0 && !unsure && (src[FILES] = own(inotify_init())) < 0) wake_unsure("no inotify");
    if (src[FILES] >= 0 && inotify_add_watch(src[FILES], dir, WAKE_MASK) < 0 && (errno == ENOSPC || errno == ENOMEM))
        wake_unsure("no more inotify watches");
}

static void on_child(int sig) {
    int e = errno;
    (void)sig;
    if (write(child_in, "", 1) < 0) {
        /* full: it is told already */
    }
    errno = e;
}

/* The end of a child of this process, and of its parent. */
void wake_child(void) {
    struct sigaction sa;
    int p[2];
    if (src[CHILD] >= 0) return;
    if (pipe(p) != 0) {
        wake_unsure("no pipe");
        return;
    }
    src[CHILD] = own(p[0]);
    child_in = own(p[1]);
    /* Caught, not blocked: a service would inherit a blocked signal. */
    memset(&sa, 0, sizeof(sa));
    sa.sa_handler = on_child;
    sa.sa_flags = SA_RESTART | SA_NOCLDSTOP;
    if (sigaction(SIGCHLD, &sa, NULL) != 0 || prctl(PR_SET_PDEATHSIG, SIGCHLD) != 0) wake_unsure("no signal");
}

/* Something to read on fd, for the two sockets of the root channel. Who asked reads it, or it is told again at once. */
void wake_fd(int fd) {
    int i = src[GIVEN] < 0 ? GIVEN : GIVEN + 1;
    src[i] = fd;
}

/* Until something is told, 1, or ms have passed, 0. */
int wake_wait(long ms) {
    long long end = mono_ms() + ms;
    for (;;) {
        struct pollfd p[SOURCES];
        char buf[4096];
        long left = (long)(end - mono_ms());
        int i, told = 0;
        for (i = 0; i < SOURCES; i++) {
            p[i].fd = src[i];
            p[i].events = i == MOUNTS ? POLLPRI : POLLIN;
            p[i].revents = 0;
        }
        if (left < 0) left = 0;
        if (poll(p, SOURCES, (int)left) < 0 && errno != EINTR) {
            wake_unsure("no poll");
            rest_ms(left);
            return 0;
        }
        for (i = 0; i < SOURCES; i++) {
            if (!p[i].revents) continue;
            told = 1;
            if (i == FILES || i == CHILD)
                while (read(src[i], buf, sizeof(buf)) > 0) {}
            if (!(p[i].revents & (POLLNVAL | POLLHUP)) && (i == MOUNTS || !(p[i].revents & POLLERR))) continue;
            wake_unsure("a source of events is gone"); /* it would answer at once, for ever */
            close(src[i]);
            src[i] = -1;
        }
        if (told) return 1;
        if (mono_ms() >= end) return 0;
    }
}
