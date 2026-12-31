#include "nemesis.h"

#include <dirent.h>
#include <fcntl.h>
#include <signal.h>
#include <stdarg.h>
#include <sys/file.h>
#include <sys/ioctl.h>
#include <sys/mount.h>
#include <sys/stat.h>
#include <sys/system_properties.h>
#include <sys/wait.h>
#include <time.h>
#ifdef __linux__
#include <linux/fs.h>
#endif

#ifndef BLKROSET
#define BLKROSET _IO(0x12, 93)
#endif

int log_msg(const char *fmt, ...) {
    char line[MAX_LINE];
    va_list ap;
    time_t t = time(NULL);
    struct tm tm;
    localtime_r(&t, &tm);
    int n = snprintf(line, sizeof(line), "%04d-%02d-%02d %02d:%02d:%02d ",
                     tm.tm_year + 1900, tm.tm_mon + 1, tm.tm_mday,
                     tm.tm_hour, tm.tm_min, tm.tm_sec);
    va_start(ap, fmt);
    vsnprintf(line + n, sizeof(line) - (size_t)n, fmt, ap);
    va_end(ap);
    size_t len = strlen(line);
    if (len + 1 < sizeof(line) && line[len - 1] != '\n') {
        line[len] = '\n';
        line[len + 1] = 0;
    }
    /* What a script behind a package's settings prints is shown to the owner. */
    if (!getenv("NEMESIS_SETTING")) fputs(line, stderr);
    mkdir_p(NEMESIS_ROOT, 0755);
    log_append(NEMESIS_LOGFILE, line);
    chmod(NEMESIS_LOGFILE, 0666);
    return 0;
}

int path_exists(const char *path) {
    struct stat st;
    return path && stat(path, &st) == 0;
}

int is_dir(const char *path) {
    struct stat st;
    return path && stat(path, &st) == 0 && S_ISDIR(st.st_mode);
}

int is_file(const char *path) {
    struct stat st;
    return path && stat(path, &st) == 0 && S_ISREG(st.st_mode);
}

int mkdir_p(const char *path, mode_t mode) {
    char tmp[MAX_PATH];
    size_t len;
    if (!path || !*path) return -1;
    snprintf(tmp, sizeof(tmp), "%s", path);
    len = strlen(tmp);
    if (len && tmp[len - 1] == '/') tmp[len - 1] = 0;
    for (char *p = tmp + 1; *p; p++) {
        if (*p == '/') {
            *p = 0;
            mkdir(tmp, mode);
            *p = '/';
        }
    }
    if (mkdir(tmp, mode) != 0 && errno != EEXIST) return -1;
    return 0;
}

/* Every nemesis call runs this: rewrite only on change, by rename, so a shell
 * reading the wrapper never sees it truncated. */
static void put_wrap(const char *path, const char *text) {
    char cur[2048], tmp[MAX_PATH];
    if (read_file(path, cur, sizeof(cur)) >= 0 && !strcmp(cur, text)) return;
    snprintf(tmp, sizeof(tmp), "%s.tmp", path);
    if (write_file(tmp, text, 0755) == 0) rename(tmp, path);
}

static void install_mount_wrap(void) {
    static const char wrap[] =
        "#!/system/bin/sh\n"
        "_a=\" $* \"\n"
        "case \"$_a\" in\n"
        "*remount*)\n"
        "  case \"$_a\" in\n"
        "  *'/system'*|*' / '*|*' /')\n"
        "    case \"$_a\" in\n"
        "    *[,\\ ]ro[,\\ ]*|*\\ -oro[,\\ ]*|*\\ -r\\ *) exec /system/xbin/nemesis remount ro ;;\n"
        "    esac\n"
        "    exec /system/xbin/nemesis remount rw\n"
        "    ;;\n"
        "  esac\n"
        "  ;;\n"
        "esac\n"
        "if [ -x /system/bin/mount ]; then exec /system/bin/mount \"$@\"; fi\n"
        "exec /system/bin/toolbox mount \"$@\"\n";
    mkdir_p(NEMESIS_BINDIR, 0755);
    put_wrap(NEMESIS_BINDIR "/mount", wrap);
}

/* Reboot catchers. bin/reboot is also bound over /system/bin/reboot while a
 * job runs; outside a job every one of them reboots for real. */
static void install_reboot_wraps(void) {
    static const char reboot_w[] =
        "#!/system/bin/sh\n"
        "[ -x /system/xbin/nemesis ] && exec /system/xbin/nemesis reboot \"$@\"\n"
        "case \"$1\" in\n"
        "-p) exec /system/bin/toolbox setprop sys.powerctl shutdown ;;\n"
        "'') exec /system/bin/toolbox setprop sys.powerctl reboot ;;\n"
        "esac\n"
        "exec /system/bin/toolbox setprop sys.powerctl \"reboot,$1\"\n";
    static const char setprop_w[] =
        "#!/system/bin/sh\n"
        "if [ -n \"$NEMESIS_JOB\" ] && [ \"$1\" = sys.powerctl ]; then\n"
        "  case \"$2\" in\n"
        "  shutdown*) exec /system/xbin/nemesis reboot -p ;;\n"
        "  reboot,*) exec /system/xbin/nemesis reboot \"${2#reboot,}\" ;;\n"
        "  *) exec /system/xbin/nemesis reboot ;;\n"
        "  esac\n"
        "fi\n"
        "exec /system/bin/setprop \"$@\"\n";
    static const char svc_w[] =
        "#!/system/bin/sh\n"
        "if [ -n \"$NEMESIS_JOB\" ] && [ \"$1\" = power ]; then\n"
        "  case \"$2\" in\n"
        "  reboot) shift 2; exec /system/xbin/nemesis reboot \"$@\" ;;\n"
        "  shutdown) exec /system/xbin/nemesis reboot -p ;;\n"
        "  esac\n"
        "fi\n"
        "exec /system/bin/svc \"$@\"\n";
    put_wrap(NEMESIS_BINDIR "/reboot", reboot_w);
    put_wrap(NEMESIS_BINDIR "/setprop", setprop_w);
    put_wrap(NEMESIS_BINDIR "/svc", svc_w);
}

int ensure_dirs(void) {
    /* HMG's init hands us umask 077, which turns mkdir(0755) into 0700 and
     * leaves /data/nemesis/apps unreadable by system — pm install then fails
     * with INSTALL_FAILED_INVALID_URI. */
    umask(0);
    mkdir_p(NEMESIS_ROOT, 0755);
    storage_up();
    mkdir_p(NEMESIS_APPS, 0755);
    mkdir_p(NEMESIS_TMP, 0755);
    mkdir_p(NEMESIS_LOGS, 0755);
    /* The Manager runs as its own uid and records crashes here. */
    mkdir_p(NEMESIS_LOGS "/manager", 0777);
    set_mode(NEMESIS_LOGS "/manager", 0777);
    mkdir_p(PIDS_DIR, 0755);
    mkdir_p(SESSION_DIR, 0755);
    mkdir_p(NEMESIS_BINDIR, 0755);
    set_mode(NEMESIS_APPS, 0755);
    set_mode(NEMESIS_TMP, 0777);
    set_mode(NEMESIS_LOGS, 0777);
    set_mode(SESSION_DIR, 0777);
    set_mode(NEMESIS_ROOT, 0755);
    set_mode(PACKAGES_DB, 0644);
    set_mode(SERVICES_DB, 0644);
    set_mode(NEMESIS_LOGFILE, 0666);
    set_mode(BIN_PATH, 04755);
    install_mount_wrap();
    install_reboot_wraps();
    return 0;
}

static void purge_dalvik_dir(const char *dir) {
    DIR *d = opendir(dir);
    struct dirent *de;
    if (!d) return;
    while ((de = readdir(d))) {
        if (!strstr(de->d_name, "NEMESIS") && !strstr(de->d_name, "nemesis")) continue;
        {
            char p[MAX_PATH];
            snprintf(p, sizeof(p), "%s/%s", dir, de->d_name);
            unlink(p);
        }
    }
    closedir(d);
}

void purge_manager_dalvik(void) {
    /* Overlay-installing /system/app/NEMESIS.apk does not invalidate Dalvik cache. */
    purge_dalvik_dir("/data/dalvik-cache");
    purge_dalvik_dir("/data/dalvik-cache/arm");
    purge_dalvik_dir("/cache/dalvik-cache");
    unlink("/data/dalvik-cache/system@app@NEMESIS.apk@classes.dex");
    unlink("/cache/dalvik-cache/system@app@NEMESIS.apk@classes.dex");
}

static unsigned long mnt_flags_from_opts(const char *opts, int rw) {
    unsigned long f = MS_REMOUNT;
    if (!rw) f |= MS_RDONLY;
    if (!opts) return f;
    /* Keep nosuid/nodev. Clearing MS_NOSUID on a locked Android mount EPERMs the
     * whole remount, including the ro→rw flip. SUID is ignored on nosuid; the
     * watchdog socket is the root channel. */
    if (strstr(opts, "nosuid")) f |= MS_NOSUID;
    if (strstr(opts, "nodev")) f |= MS_NODEV;
    if (strstr(opts, "noexec")) f |= MS_NOEXEC;
#ifdef MS_NOATIME
    if (strstr(opts, "noatime")) f |= MS_NOATIME;
#endif
#ifdef MS_RELATIME
    if (strstr(opts, "relatime")) f |= MS_RELATIME;
#endif
#ifdef MS_NODIRATIME
    if (strstr(opts, "nodiratime")) f |= MS_NODIRATIME;
#endif
#ifdef MS_SYNCHRONOUS
    if (strstr(opts, "sync") && !strstr(opts, "async")) f |= MS_SYNCHRONOUS;
#endif
    return f;
}

static void blk_set_rw(const char *dev) {
    int fd, ro = 0;
    if (!dev || strncmp(dev, "/dev/", 5) != 0) return;
    fd = open(dev, O_RDONLY);
    if (fd < 0) return;
    ioctl(fd, BLKROSET, &ro);
    close(fd);
}

static int probe_system_rw(void) {
    int fd = open("/system/xbin/.nemesis-rw", O_WRONLY | O_CREAT | O_TRUNC, 0644);
    if (fd < 0) return -1;
    close(fd);
    unlink("/system/xbin/.nemesis-rw");
    return 0;
}

static int remount_one(const char *dev, const char *mnt, const char *fstype,
                       const char *opts, int rw) {
    unsigned long flags = mnt_flags_from_opts(opts, rw);
    unsigned long minimal = MS_REMOUNT | (rw ? 0UL : MS_RDONLY);
    int e1 = 0, e2 = 0;
    blk_set_rw(dev);
    if (mount(dev, mnt, fstype, flags, NULL) == 0) return 0;
    e1 = errno;
    if (mount(dev, mnt, fstype, flags | MS_NOSUID | MS_NODEV, NULL) == 0) return 0;
    if (mount(dev, mnt, fstype, minimal | MS_NOSUID | MS_NODEV, NULL) == 0) return 0;
    if (mount(dev, mnt, fstype, minimal, NULL) == 0) return 0;
    e2 = errno;
    if (mount(dev, mnt, NULL, flags, NULL) == 0) return 0;
    log_msg("mount(%s -> %s remount %s) errno=%d/%d/%d",
            dev, mnt, rw ? "rw" : "ro", e1, e2, errno);
    return -1;
}

int remount_system(int rw) {
    char buf[512], dev[128], mnt[128], fstype[64], opts[256];
    FILE *f;
    int saw_system = 0, ok = 0;
    if (rw && probe_system_rw() == 0) return 0;
    f = fopen("/proc/mounts", "r");
    if (f) {
        while (fgets(buf, sizeof(buf), f)) {
            if (sscanf(buf, "%127s %127s %63s %255s", dev, mnt, fstype, opts) != 4) continue;
            if (strcmp(mnt, "/system") != 0) continue;
            saw_system = 1;
            if (remount_one(dev, mnt, fstype, opts, rw) == 0) ok = 1;
        }
        if (!saw_system) {
            rewind(f);
            while (fgets(buf, sizeof(buf), f)) {
                if (sscanf(buf, "%127s %127s %63s %255s", dev, mnt, fstype, opts) != 4) continue;
                if (strcmp(mnt, "/") != 0) continue;
                if (remount_one(dev, mnt, fstype, opts, rw) == 0) ok = 1;
            }
        }
        fclose(f);
    }
    if (rw) return probe_system_rw() == 0 ? 0 : 1;
    return ok ? 0 : 1;
}

int read_file(const char *path, char *buf, size_t cap) {
    FILE *f;
    size_t n;
    if (!buf || cap == 0) return -1;
    buf[0] = 0;
    f = fopen(path, "r");
    if (!f) return -1;
    n = fread(buf, 1, cap - 1, f);
    fclose(f);
    buf[n] = 0;
    return (int)n;
}

/* The last line past from that is not empty. */
void last_line(const char *path, long from, char *out, size_t cap) {
    char buf[2048], *e, *b;
    FILE *f = fopen(path, "r");
    long sz;
    size_t n;
    out[0] = 0;
    if (!f) return;
    fseek(f, 0, SEEK_END);
    sz = ftell(f);
    if (from < sz - (long)sizeof(buf) + 1) from = sz - (long)sizeof(buf) + 1;
    fseek(f, from, SEEK_SET);
    n = fread(buf, 1, sizeof(buf) - 1, f);
    fclose(f);
    buf[n] = 0;
    for (e = buf + n; e > buf && (e[-1] == '\n' || e[-1] == '\r' || e[-1] == ' '); e--) e[-1] = 0;
    b = strrchr(buf, '\n');
    snprintf(out, cap, "%s", b ? b + 1 : buf);
}

int write_file(const char *path, const char *data, mode_t mode) {
    int fd;
    size_t len = data ? strlen(data) : 0;
    fd = open(path, O_WRONLY | O_CREAT | O_TRUNC, mode);
    if (fd < 0) return -1;
    if (len && write(fd, data, len) != (ssize_t)len) {
        close(fd);
        return -1;
    }
    close(fd);
    chmod(path, mode);
    return 0;
}

int append_file(const char *path, const char *data) {
    int fd;
    size_t len = data ? strlen(data) : 0;
    fd = open(path, O_WRONLY | O_CREAT | O_APPEND, 0644);
    if (fd < 0) return -1;
    if (len) write(fd, data, len);
    close(fd);
    return 0;
}

/* Copy `path` from `budget` bytes before its end up to EOF into `tmp`: lines a
 * service appends (unlocked) during the copy are kept too, since the caller
 * empties the file next. Twice the budget at most: a writer faster than the
 * copy would keep it going until the partition is full. Returns 0 on success,
 * or the errno of the failing call (EIO for a short write that set no errno). */
static int copy_tail(const char *path, const char *tmp, size_t budget) {
    char buf[8192];
    struct stat st;
    size_t left = budget * 2;
    int in, out, err = 0;
    in = open(path, O_RDONLY);
    if (in < 0) return errno;
    if (fstat(in, &st) != 0) {
        err = errno;
        close(in);
        return err;
    }
    /* Keep the newest bytes. A failed seek would copy the wrong end, so stop. */
    if (st.st_size > (off_t)budget &&
        lseek(in, st.st_size - (off_t)budget, SEEK_SET) == (off_t)-1) {
        err = errno;
        close(in);
        return err;
    }
    out = open(tmp, O_WRONLY | O_CREAT | O_TRUNC, 0644);
    if (out < 0) {
        err = errno;
        close(in);
        return err;
    }
    while (left) {
        ssize_t n, w;
        n = read(in, buf, left < sizeof(buf) ? left : sizeof(buf));
        if (n < 0) {
            if (errno == EINTR) continue;
            err = errno;
            break;
        }
        if (n == 0) break;
        w = write(out, buf, (size_t)n);
        if (w != n) {
            /* A short write sets no errno. Do not read a stale one and mistake
             * it for ENOSPC, which would drop <path>.1 for no reason. */
            err = w < 0 ? errno : EIO;
            break;
        }
        left -= (size_t)n;
    }
    close(in);
    close(out);
    return err;
}

/* Move the last LOG_MAX_BYTES of a log to `<path>.1` (replacing the old one)
 * and empty the live file in place. Truncating rather than renaming is what
 * lets a writer that already holds the file open -- a service's stdout, a
 * shell `>>` -- keep appending from offset 0 instead of writing to a file it
 * no longer names.
 *
 * Returns 0 when the live file was emptied. A failed seek or a short write
 * leaves both the live log and `<path>.1` untouched. No space is different:
 * a full partition (/data for nemesis.log, oem_data for the rest) is what
 * this rotation exists to relieve, so `<path>.1` goes first, and if even
 * then the copy does not fit, the live log is emptied without one. */
static int rotate_prev(const char *path, int fd) {
    char prev[MAX_PATH + 8];
    char tmp[MAX_PATH + 8];
    int err;
    snprintf(prev, sizeof(prev), "%s.1", path);
    snprintf(tmp, sizeof(tmp), "%s.1.tmp", path);
    err = copy_tail(path, tmp, LOG_MAX_BYTES);
    if (err == ENOSPC) {
        unlink(prev);
        err = copy_tail(path, tmp, LOG_MAX_BYTES);
        if (err == ENOSPC) {
            unlink(tmp);
            return ftruncate(fd, 0);
        }
    }
    /* Replace <path>.1 only once the new copy is complete, so a failed
     * rotation cannot destroy the previous history either. */
    if (err || rename(tmp, prev) != 0) {
        unlink(tmp);
        return -1;
    }
    chmod(prev, 0644);
    /* The caller holds this fd under lock; emptying the file keeps any other
     * writer's O_APPEND fd (a service's stdout, a shell `>>`) on offset 0. */
    return ftruncate(fd, 0);
}

/* After a failed rotation, wait before copying again, so a full partition is
 * not asked for a megabyte per line or per Supervisor poll. `now < retry_at`
 * also covers a clock step back. One deadline per process is enough: each
 * writer process, and the Supervisor, is throttled on its own. 1: rotated. */
static int rotate_throttled(const char *path, int fd) {
    static time_t retry_at;
    time_t now = time(NULL);
    if (now < retry_at) return 0;
    if (rotate_prev(path, fd) == 0) return 1;
    retry_at = now + LOG_RETRY_SEC;
    return 0;
}

/* Append a line to a log, rotating it first when it has grown too large. Every
 * native writer of a log comes through here, so the lock on the log itself
 * serialises them; no separate lock file is needed. */
int log_append(const char *path, const char *data) {
    int fd;
    size_t len = data ? strlen(data) : 0;
    struct stat st;
    fd = open(path, O_WRONLY | O_CREAT | O_APPEND, 0644);
    if (fd < 0) return -1;
    flock(fd, LOCK_EX);
    if (fstat(fd, &st) == 0 && st.st_size > LOG_MAX_BYTES) {
        /* A failed rotation leaves the log over the cap. Keep the line. */
        rotate_throttled(path, fd);
    }
    if (len && write(fd, data, len) != (ssize_t)len) {
        flock(fd, LOCK_UN);
        close(fd);
        return -1;
    }
    flock(fd, LOCK_UN);
    close(fd);
    return 0;
}

/* Bound a log another process writes with its own fd (a service's stdout, a
 * script's `>>`). Those writers take no lock, so only the Supervisor calls
 * this; truncating in place keeps their append fd usable. 1: it was emptied. */
int log_bound(const char *path) {
    struct stat st;
    int fd, cut = 0;
    if (!path || !*path) return 0;
    if (stat(path, &st) != 0 || st.st_size <= LOG_MAX_BYTES) return 0;
    fd = open(path, O_WRONLY | O_APPEND);
    if (fd < 0) return 0;
    flock(fd, LOCK_EX);
    if (fstat(fd, &st) == 0 && st.st_size > LOG_MAX_BYTES) cut = rotate_throttled(path, fd);
    flock(fd, LOCK_UN);
    close(fd);
    return cut;
}

int copy_file(const char *src, const char *dst, mode_t mode) {
    char buf[8192];
    int in, out;
    ssize_t n;
    struct stat st;
    if (stat(src, &st) != 0) return -1;
    in = open(src, O_RDONLY);
    if (in < 0) return -1;
    out = open(dst, O_WRONLY | O_CREAT | O_TRUNC, mode ? mode : (st.st_mode & 0777));
    if (out < 0) {
        close(in);
        return -1;
    }
    while ((n = read(in, buf, sizeof(buf))) > 0) {
        if (write(out, buf, (size_t)n) != n) {
            close(in);
            close(out);
            return -1;
        }
    }
    close(in);
    close(out);
    if (mode) chmod(dst, mode);
    else chmod(dst, st.st_mode & 0777);
    return n < 0 ? -1 : 0;
}

static int copy_tree_inner(const char *src, const char *dst) {
    DIR *d = opendir(src);
    struct dirent *de;
    if (!d) return -1;
    mkdir_p(dst, 0755);
    while ((de = readdir(d))) {
        char sp[MAX_PATH], dp[MAX_PATH];
        struct stat st;
        if (!strcmp(de->d_name, ".") || !strcmp(de->d_name, "..")) continue;
        snprintf(sp, sizeof(sp), "%s/%s", src, de->d_name);
        snprintf(dp, sizeof(dp), "%s/%s", dst, de->d_name);
        if (lstat(sp, &st) != 0) continue;
        if (S_ISDIR(st.st_mode)) {
            if (copy_tree_inner(sp, dp) != 0) {
                closedir(d);
                return -1;
            }
        } else if (S_ISREG(st.st_mode)) {
            if (copy_file(sp, dp, st.st_mode & 0777) != 0) {
                closedir(d);
                return -1;
            }
        }
    }
    closedir(d);
    return 0;
}

int copy_tree(const char *src, const char *dst) {
    struct stat st;
    if (stat(src, &st) != 0) return -1;
    if (S_ISREG(st.st_mode)) return copy_file(src, dst, st.st_mode & 0777);
    return copy_tree_inner(src, dst);
}

/* on: not even root can write, move or delete the file, until this takes it off again. On a filesystem that has no such
 * mark the file stays as it is. */
void write_protect(const char *path, int on) {
    int fd = open(path, O_RDONLY | O_NOFOLLOW | O_CLOEXEC), was, now;
    if (fd < 0) return;
    if (ioctl(fd, FS_IOC_GETFLAGS, &was) == 0) {
        now = on ? was | FS_IMMUTABLE_FL : was & ~FS_IMMUTABLE_FL;
        if (now != was) ioctl(fd, FS_IOC_SETFLAGS, &now);
    }
    close(fd);
}

int rm_rf(const char *path) {
    struct stat st;
    if (!path || !*path || !strcmp(path, "/") || !strcmp(path, "/data")) return -1;
    if (lstat(path, &st) != 0) return 0;
    if (!S_ISDIR(st.st_mode) || S_ISLNK(st.st_mode)) {
        if (unlink(path) != 0 && errno == EPERM && S_ISREG(st.st_mode)) {
            write_protect(path, 0);
            unlink(path);
        }
        return 0;
    }
    rm_contents(path);
    rmdir(path);
    return 0;
}

/* Empties a directory, or the one a link points to; the link itself stays (storage.c). */
int rm_contents(const char *path) {
    DIR *d = opendir(path);
    struct dirent *de;
    if (!d) return -1;
    while ((de = readdir(d))) {
        char child[MAX_PATH];
        if (!strcmp(de->d_name, ".") || !strcmp(de->d_name, "..")) continue;
        snprintf(child, sizeof(child), "%s/%s", path, de->d_name);
        rm_rf(child);
    }
    closedir(d);
    return 0;
}

int run_cmd(const char *cmd) {
    pid_t pid;
    int st;
    if (!cmd || !*cmd) return 0;
    pid = fork();
    if (pid < 0) return -1;
    if (pid == 0) {
        execl("/system/bin/sh", "sh", "-c", cmd, (char *)NULL);
        _exit(127);
    }
    if (waitpid(pid, &st, 0) < 0) return -1;
    if (WIFEXITED(st)) return WEXITSTATUS(st);
    return 1;
}

int run_cmd_capture(const char *cmd, char *out, size_t cap) {
    int p[2];
    pid_t pid;
    int st, rc;
    size_t used = 0;
    if (out && cap) out[0] = 0;
    if (!cmd || !*cmd) return 0;
    if (pipe(p) != 0) return run_cmd(cmd);
    pid = fork();
    if (pid < 0) {
        close(p[0]);
        close(p[1]);
        return -1;
    }
    if (pid == 0) {
        close(p[0]);
        dup2(p[1], 1);
        dup2(p[1], 2);
        if (p[1] > 2) close(p[1]);
        execl("/system/bin/sh", "sh", "-c", cmd, (char *)NULL);
        _exit(127);
    }
    close(p[1]);
    for (;;) {
        char buf[512];
        ssize_t n = read(p[0], buf, sizeof(buf));
        if (n < 0) {
            if (errno == EINTR) continue;
            break;
        }
        if (n == 0) break;
        if (out && cap > 1 && used + 1 < cap) {
            size_t take = (size_t)n;
            if (used + take > cap - 1) take = cap - 1 - used;
            memcpy(out + used, buf, take);
            used += take;
            out[used] = 0;
        }
    }
    close(p[0]);
    rc = 1;
    if (waitpid(pid, &st, 0) >= 0 && WIFEXITED(st)) rc = WEXITSTATUS(st);
    return rc;
}

int run_script(const char *script, const char *cwd, const char *uid_name) {
    pid_t pid;
    int st, rc;
    char hook[MAX_PATH];
    uid_t uid = 0;
    gid_t gid = 0;
    if (!script || !*script || !strcmp(script, "N/A")) return 0;
    if (!is_file(script)) {
        log_msg("skip missing script %s", script);
        return 0;
    }
    if (uid_name && !strcmp(uid_name, "system")) {
        uid = 1000;
        gid = 1000;
    }
    chmod(script, 0755);
    /* A queued job marks its hooks, so a reboot mid-hook shows as unclean. */
    {
        const char *job = getenv("NEMESIS_JOB");
        hook[0] = 0;
        if (job && *job >= '0' && *job <= '9') {
            snprintf(hook, sizeof(hook), "%s/%08d.hook", QUEUE_DIR, atoi(job));
            write_file(hook, script, 0644);
        }
    }
    pid = fork();
    if (pid < 0) {
        if (hook[0]) unlink(hook);
        return -1;
    }
    if (pid == 0) {
        if (cwd && *cwd) chdir(cwd);
        setenv("PATH", NEMESIS_PATH, 1);
        setenv("LD_LIBRARY_PATH", "/vendor/lib:/system/lib", 1);
        if (uid && (setgid(gid) != 0 || setuid(uid) != 0)) {
            fprintf(stderr, "cannot switch to uid %d\n", (int)uid);
            _exit(126);
        }
        execl("/system/bin/sh", "sh", script, (char *)NULL);
        _exit(127);
    }
    rc = waitpid(pid, &st, 0) < 0 ? -1 : WIFEXITED(st) ? WEXITSTATUS(st) : 1;
    if (hook[0]) unlink(hook);
    return rc;
}

int pid_alive(pid_t pid) {
    char path[64], buf[256];
    char *rp;
    int fd, n;
    if (pid <= 0) return 0;
    /* Zombies still succeed kill(0); /proc/pid/stat state Z/X means dead. */
    if (kill(pid, 0) != 0 && errno != EPERM) return 0;
    snprintf(path, sizeof(path), "/proc/%d/stat", (int)pid);
    fd = open(path, O_RDONLY);
    if (fd < 0) return 1;
    n = (int)read(fd, buf, sizeof(buf) - 1);
    close(fd);
    if (n <= 0) return 1;
    buf[n] = 0;
    rp = strrchr(buf, ')');
    if (!rp || rp[1] != ' ' || !rp[2]) return 1;
    if (rp[2] == 'Z' || rp[2] == 'X') return 0;
    return 1;
}

int proc_cmdline_has(pid_t pid, const char *needle) {
    char path[64], buf[512];
    int fd, n, i;
    if (pid <= 0 || !needle || !needle[0]) return 0;
    snprintf(path, sizeof(path), "/proc/%d/cmdline", (int)pid);
    fd = open(path, O_RDONLY);
    if (fd < 0) return 0;
    n = (int)read(fd, buf, sizeof(buf) - 1);
    close(fd);
    if (n <= 0) return 0;
    for (i = 0; i < n; i++) if (buf[i] == '\0') buf[i] = ' ';
    buf[n] = 0;
    return strstr(buf, needle) != NULL;
}

/* starttime is field 22 of /proc/pid/stat (20th token after comm). */
static unsigned long proc_starttime(pid_t pid) {
    char path[64], buf[512], *rp;
    int fd, n, i;
    if (pid <= 0) return 0;
    snprintf(path, sizeof(path), "/proc/%d/stat", (int)pid);
    fd = open(path, O_RDONLY);
    if (fd < 0) return 0;
    n = (int)read(fd, buf, sizeof(buf) - 1);
    close(fd);
    if (n <= 0) return 0;
    buf[n] = 0;
    rp = strrchr(buf, ')');
    if (!rp) return 0;
    rp++;
    for (i = 0; i < 20; i++) {
        while (*rp == ' ') rp++;
        if (!*rp) return 0;
        if (i == 19) return strtoul(rp, NULL, 10);
        while (*rp && *rp != ' ') rp++;
    }
    return 0;
}

/* PIDs and start ticks repeat from boot to boot on this unit, so a pidfile
 * left in /data can name an unrelated live process. A random token kept in
 * tmpfs /dev changes on every boot and marks which boot wrote the file. */
#define BOOT_TOKEN "/dev/.nemesis-boot"

int boot_token(char *out, size_t cap) {
    char tmp[64], raw[16], b[40];
    int fd, i, n;
    if (cap < 33) return -1;
    out[0] = 0;
    if (read_file(BOOT_TOKEN, b, sizeof(b)) >= 32) {
        for (i = 0; i < 32 && b[i] && b[i] != '\n'; i++) out[i] = b[i];
        out[i] = 0;
        if (i == 32) return 0;
    }
    fd = open("/dev/urandom", O_RDONLY);
    if (fd < 0) return -1;
    n = (int)read(fd, raw, sizeof(raw));
    close(fd);
    if (n != (int)sizeof(raw)) return -1;
    for (i = 0; i < 16; i++) snprintf(b + i * 2, 3, "%02x", (unsigned char)raw[i]);
    b[32] = '\n';
    b[33] = 0;
    /* link() fails with EEXIST when another process won the race. */
    snprintf(tmp, sizeof(tmp), "%s.%d", BOOT_TOKEN, (int)getpid());
    if (write_file(tmp, b, 0644) == 0) {
        if (link(tmp, BOOT_TOKEN) != 0 && errno != EEXIST) {
            unlink(tmp);
            return -1;
        }
        unlink(tmp);
    }
    if (read_file(BOOT_TOKEN, b, sizeof(b)) < 32) return -1;
    for (i = 0; i < 32 && b[i] && b[i] != '\n'; i++) out[i] = b[i];
    out[i] = 0;
    return i == 32 ? 0 : -1;
}

int write_pidfile(const char *path, pid_t pid) {
    char b[96], tok[40];
    int fd, n, ok;
    unsigned long st = proc_starttime(pid);
    if (st && boot_token(tok, sizeof(tok)) == 0)
        snprintf(b, sizeof(b), "%d %lu %s\n", (int)pid, st, tok);
    else if (st)
        snprintf(b, sizeof(b), "%d %lu\n", (int)pid, st);
    else
        snprintf(b, sizeof(b), "%d\n", (int)pid);
    /* Written over, not emptied first: who reads it just then would take the process for gone and start another. */
    fd = open(path, O_WRONLY | O_CREAT, 0644);
    if (fd < 0) return -1;
    n = (int)strlen(b);
    ok = write(fd, b, n) == n && ftruncate(fd, n) == 0;
    fchmod(fd, 0644);
    close(fd);
    return ok ? 0 : -1;
}

pid_t read_pidfile(const char *path) {
    char b[96];
    if (read_file(path, b, sizeof(b)) < 0) return 0;
    return (pid_t)atoi(b);
}

int pidfile_is(const char *path, const char *needle) {
    char b[96], tok[40], *sp, *tp, *e;
    pid_t pid;
    unsigned long saved, now;
    if (read_file(path, b, sizeof(b)) < 0) return 0;
    pid = (pid_t)atoi(b);
    /* A stale file can name the PID this process now has. */
    if (pid == getpid()) return 0;
    if (!pid_alive(pid)) return 0;
    sp = strchr(b, ' ');
    saved = (sp && sp[1]) ? strtoul(sp + 1, &e, 10) : 0;
    tp = NULL;
    if (saved) {
        while (*e == ' ') e++;
        if (*e && *e != '\n') {
            tp = e;
            while (*e && *e != '\n' && *e != ' ') e++;
            *e = 0;
        }
    }
    now = proc_starttime(pid);
    if (saved && now && saved != now) return 0;
    if (tp && boot_token(tok, sizeof(tok)) == 0) {
        if (strcmp(tp, tok)) return 0;
        return saved == now;
    }
    /* Files without a token come from 1.15 or an earlier boot: the start
     * time alone is not proof, the command line must match too. */
    if (!needle || !needle[0]) return 0;
    return proc_cmdline_has(pid, needle);
}

long proc_age_sec(pid_t pid) {
    char b[64];
    unsigned long st;
    long hz;
    double up;
    if (pid <= 0 || !pid_alive(pid)) return -1;
    st = proc_starttime(pid);
    hz = sysconf(_SC_CLK_TCK);
    if (!st || hz <= 0) return -1;
    if (read_file("/proc/uptime", b, sizeof(b)) < 0) return -1;
    up = strtod(b, NULL);
    return (long)(up - (double)st / (double)hz);
}

long mono_now(void) {
    struct timespec t;
    clock_gettime(CLOCK_MONOTONIC, &t);
    return (long)t.tv_sec;
}

long long mono_ms(void) {
    struct timespec t;
    clock_gettime(CLOCK_MONOTONIC, &t);
    return (long long)t.tv_sec * 1000 + t.tv_nsec / 1000000;
}

/* All of ms, whatever signals come in between. */
void rest_ms(long ms) {
    struct timespec t;
    t.tv_sec = ms / 1000;
    t.tv_nsec = ms % 1000 * 1000000;
    while (nanosleep(&t, &t) != 0 && errno == EINTR) {}
}

int pidfile_lock(const char *path) {
    char lk[MAX_PATH];
    int fd;
    snprintf(lk, sizeof(lk), "%s.lock", path);
    fd = open(lk, O_CREAT | O_RDWR, 0644);
    if (fd < 0) return -1;
    if (flock(fd, LOCK_EX) != 0) {
        close(fd);
        return -1;
    }
    return fd;
}

int usb0_mounted(void) {
    char buf[4096];
    FILE *f = fopen("/proc/mounts", "r");
    if (!f) return 0;
    while (fgets(buf, sizeof(buf), f)) {
        /* The HU has one USB port. */
        if (strstr(buf, " " USB0 " ") || strstr(buf, " " USB0_MNT " ")) {
            fclose(f);
            return 1;
        }
    }
    fclose(f);
    return 0;
}

/* Leave the caller's process group so Android init oneshot services (flash_recovery,
 * qb_uid_check) cannot kill watchdog when their shell exits.
 * Parent blocks until the grandchild calls daemon_ready() (after setsid) and
 * returns 1. The daemon process returns 0. -1 if detach failed. */
static int ready_fd = -1;

int detach_daemon(void) {
    int p[2];
    pid_t pid;
    char c;
    int n;
    if (pipe(p) != 0) return -1;
    pid = fork();
    if (pid < 0) {
        close(p[0]);
        close(p[1]);
        return -1;
    }
    if (pid > 0) {
        close(p[1]);
        do {
            n = (int)read(p[0], &c, 1);
        } while (n < 0 && errno == EINTR);
        close(p[0]);
        waitpid(pid, NULL, 0);
        return n == 1 ? 1 : -1;
    }
    close(p[0]);
    if (setsid() < 0) {
        close(p[1]);
        _exit(1);
    }
    signal(SIGHUP, SIG_IGN);
    signal(SIGPIPE, SIG_IGN);
    pid = fork();
    if (pid < 0) {
        close(p[1]);
        _exit(1);
    }
    if (pid > 0) {
        close(p[1]);
        _exit(0);
    }
    umask(0);
    ready_fd = p[1];
    {
        int fd = open("/dev/null", O_RDWR);
        if (fd >= 0) {
            dup2(fd, 0);
            dup2(fd, 1);
            dup2(fd, 2);
            if (fd > 2) close(fd);
        }
    }
    return 0;
}

void daemon_ready(void) {
    if (ready_fd < 0) return;
    if (write(ready_fd, "1", 1) < 0) {
        /* parent already gone; keep running */
    }
    close(ready_fd);
    ready_fd = -1;
}

int framework_up(void) {
    char v[96];
    v[0] = 0;
    /* libc property lookup; no fork, so USB Handler cannot stall on getprop. */
    if (__system_property_get("sys.boot_completed", v) <= 0) return 0;
    return v[0] == '1';
}

void qname_join(char *out, size_t cap, const char *id, const char *local) {
    if (local && !strncmp(local, id, strlen(id)) && local[strlen(id)] == '/') {
        snprintf(out, cap, "%s", local);
        return;
    }
    snprintf(out, cap, "%s/%s", id, local ? local : "");
}

int qname_split(const char *qname, char *id, size_t idcap, char *local, size_t lcap) {
    const char *slash = qname ? strrchr(qname, '/') : NULL;
    if (!slash || slash == qname) {
        if (id) snprintf(id, idcap, "%s", qname ? qname : "");
        if (local) snprintf(local, lcap, "%s", qname ? qname : "");
        return -1;
    }
    size_t n = (size_t)(slash - qname);
    if (id) {
        if (n >= idcap) n = idcap - 1;
        memcpy(id, qname, n);
        id[n] = 0;
    }
    if (local) snprintf(local, lcap, "%s", slash + 1);
    return 0;
}

void pid_path_for(char *out, size_t cap, const char *qname) {
    char tmp[MAX_QNAME];
    size_t i;
    snprintf(tmp, sizeof(tmp), "%s", qname ? qname : "");
    for (i = 0; tmp[i]; i++) {
        if (tmp[i] == '/') tmp[i] = '+';
    }
    snprintf(out, cap, "%s/%s", PIDS_DIR, tmp);
}

int become_root(void) {
    if (geteuid() != 0) {
        fprintf(stderr, "nemesis: not SUID root (euid=%d)\n", (int)geteuid());
        return -1;
    }
    setgid(0);
    setuid(0);
    setenv("PATH", NEMESIS_PATH, 1);
    setenv("LD_LIBRARY_PATH", "/vendor/lib:/system/lib", 1);
    return 0;
}
