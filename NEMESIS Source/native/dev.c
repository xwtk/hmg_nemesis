/* Hidden Developer menu: Wi-Fi, ADB, large logcat buffers, USB log stream and
 * one-shot diagnostic bundle. No flag file under /data/nemesis/dev means off. */
#include "nemesis.h"

#include <signal.h>
#include <stdarg.h>
#include <sys/statvfs.h>
#include <sys/wait.h>
#include <time.h>

#ifndef DEV_MOUNTS
#define DEV_MOUNTS "/proc/mounts"
#endif
#ifndef DEV_KMSG
#define DEV_KMSG "/dev/kmsg"
#endif
#ifndef DEV_WLAN_PATH
#define DEV_WLAN_PATH "/sys/class/net/wlan0"
#endif

#define DEV_NEMESIS_LOG_ALT NEMESIS_TMP "/nemesis.log"

static const char *const dev_log_bufs[] = {"main", "system", "radio", "events", "crash"};

static int dev_bundle_write(const char *dir, const char *name, const char *text);
static int dev_mnt_usb(const char *mnt);

static const char *dev_onoff(int on) {
    return on ? "on" : "off";
}

static void dev_rtrim(char *s) {
    size_t n;
    if (!s) return;
    n = strlen(s);
    while (n > 0 && (s[n - 1] == '\n' || s[n - 1] == '\r' || s[n - 1] == ' ')) s[--n] = 0;
}

/* The USB stick's mount point. Prefer the /dev/block mount from /proc/mounts:
 * /storage/usb0 is left behind after an unmount, so an is_dir check alone can
 * pick the unit's own filesystem. */
static int dev_usb_root(char *out, size_t cap) {
    FILE *f = fopen(DEV_MOUNTS, "r");
    char line[1024], dev[128], mnt[MAX_PATH];
    if (f) {
        while (fgets(line, sizeof(line), f)) {
            if (sscanf(line, "%127s %511s", dev, mnt) != 2) continue;
            if (strncmp(dev, "/dev/block/", 11) != 0 || !dev_mnt_usb(mnt)) continue;
            snprintf(out, cap, "%s", mnt);
            fclose(f);
            return 0;
        }
        fclose(f);
    }
    if (is_dir(USB0)) {
        snprintf(out, cap, "%s", USB0);
        return 0;
    }
    if (is_dir(USB0_MNT)) {
        snprintf(out, cap, "%s", USB0_MNT);
        return 0;
    }
    snprintf(out, cap, "%s", USB0);
    return -1;
}

static int dev_free_at(const char *path, unsigned long long *out) {
    struct statvfs st;
    if (statvfs(path, &st) != 0) return -1;
    if (out)
        *out = (unsigned long long)st.f_bavail * (unsigned long long)(st.f_frsize ? st.f_frsize : st.f_bsize);
    return 0;
}

static int dev_worker_alive(void) {
    return pidfile_is(DEV_STREAM_PID, "stream-run");
}

static const char *dev_stream_state(int stream_on, char *path, size_t cap) {
    unsigned long long freeb;
    char root[MAX_PATH];
    if (path && cap) path[0] = 0;
    if (!stream_on) return "off";
    if (dev_worker_alive()) {
        if (path && cap && read_file(DEV_STREAM_PATH, path, cap) > 0) dev_rtrim(path);
        return "recording";
    }
    if (!usb0_mounted()) return "waiting";
    if (dev_usb_root(root, sizeof(root)) == 0 && dev_free_at(root, &freeb) == 0 && freeb < DEV_MIN_FREE)
        return "low_space";
    return "waiting";
}

static int dev_status(void) {
    int wifi = path_exists(DEV_WIFI_FLAG);
    int adb_usb = path_exists(DEV_ADB_USB_FLAG);
    int adb_tcp = path_exists(DEV_ADB_TCP_FLAG);
    int logcat = path_exists(DEV_LOGCAT_FLAG);
    int stream = path_exists(DEV_STREAM_FLAG);
    char path[MAX_PATH] = "";
    const char *state = dev_stream_state(stream, path, sizeof(path));
    printf("wifi=%s\n", dev_onoff(wifi));
    printf("adb_usb=%s\n", dev_onoff(adb_usb));
    printf("adb_tcp=%s\n", dev_onoff(adb_tcp));
    printf("logcat=%s\n", dev_onoff(logcat));
    printf("stream=%s\n", dev_onoff(stream));
    printf("stream_state=%s\n", state);
    printf("stream_path=%s\n", path);
    printf("active=%s\n", dev_onoff(wifi || adb_usb || adb_tcp || logcat || stream));
    fflush(stdout);
    return 0;
}

static int dev_persist(const char *flag) {
    if (mkdir_p(DEV_DIR, 0755) != 0) {
        fprintf(stderr, "dev: cannot create %s: %s\n", DEV_DIR, strerror(errno));
        return -1;
    }
    if (write_file(flag, "1\n", 0644) != 0) {
        fprintf(stderr, "dev: cannot write %s: %s\n", flag, strerror(errno));
        return -1;
    }
    return 0;
}

/* wlan0 goes away while Wi-Fi is off (ToolsActivity uses the same signal). */
static int dev_wifi_present(void) {
    return access(DEV_WLAN_PATH, F_OK) == 0;
}

static int dev_wifi(const char *arg) {
    int had;
    if (!arg || (strcmp(arg, "on") && strcmp(arg, "off"))) {
        fprintf(stderr, "usage: nemesis dev wifi on|off\n");
        return 1;
    }
    if (!strcmp(arg, "on")) {
        char out[256] = "";
        had = dev_wifi_present();
        int rc = run_cmd_capture("/system/bin/svc wifi enable", out, sizeof(out));
        if (rc != 0) {
            dev_rtrim(out);
            fprintf(stderr, "dev wifi on failed: %s\n", out[0] ? out : "svc wifi enable failed");
            log_msg("dev wifi on failed rc=%d: %s", rc, out);
            return 1;
        }
        if (dev_persist(DEV_WIFI_FLAG) != 0) return 1;
        if (had && !path_exists(DEV_WIFI_WAS_ON) && dev_persist(DEV_WIFI_WAS_ON) != 0)
            log_msg("dev wifi on: could not record prior Wi-Fi state");
        log_msg("dev wifi on");
        return 0;
    }
    run_cmd("/system/bin/svc wifi disable");
    unlink(DEV_WIFI_FLAG);
    unlink(DEV_WIFI_WAS_ON);
    log_msg("dev wifi off");
    return 0;
}

static int dev_adb(int tcp, const char *arg) {
    const char *flag = tcp ? DEV_ADB_TCP_FLAG : DEV_ADB_USB_FLAG;
    const char *name = tcp ? "tcp" : "usb";
    if (!arg || (strcmp(arg, "on") && strcmp(arg, "off"))) {
        fprintf(stderr, "usage: nemesis dev adb-%s on|off\n", name);
        return 1;
    }
    if (!strcmp(arg, "on")) {
        int rc = tcp ? host_adb_tcp_on() : host_adb_usb_on();
        if (rc != 0) {
            fprintf(stderr, "dev adb-%s on failed\n", name);
            return rc;
        }
        if (dev_persist(flag) != 0) return 1;
        log_msg("dev adb-%s on", name);
        return 0;
    }
    if (tcp)
        host_adb_tcp_off();
    else
        host_adb_usb_off();
    unlink(flag);
    log_msg("dev adb-%s off", name);
    return 0;
}

/* 0 when at least one buffer accepted the size: some builds have no crash buffer. */
static int dev_logcat_size(const char *size) {
    char cmd[128];
    size_t i;
    int ok = 0;
    for (i = 0; i < sizeof(dev_log_bufs) / sizeof(dev_log_bufs[0]); i++) {
        snprintf(cmd, sizeof(cmd), "/system/bin/logcat -b %s -G %s", dev_log_bufs[i], size);
        if (run_cmd(cmd) == 0) ok++;
        else log_msg("dev logcat -b %s -G %s failed", dev_log_bufs[i], size);
    }
    return ok > 0 ? 0 : 1;
}

static int dev_logcat(const char *arg) {
    if (!arg || (strcmp(arg, "on") && strcmp(arg, "off"))) {
        fprintf(stderr, "usage: nemesis dev logcat on|off\n");
        return 1;
    }
    if (!strcmp(arg, "on")) {
        if (dev_logcat_size("16M") != 0) {
            fprintf(stderr, "dev logcat on failed: logcat -G 16M failed\n");
            return 1;
        }
        if (dev_persist(DEV_LOGCAT_FLAG) != 0) return 1;
        log_msg("dev logcat on (16M per buffer)");
        return 0;
    }
    dev_logcat_size("256K");
    unlink(DEV_LOGCAT_FLAG);
    log_msg("dev logcat off (256K per buffer)");
    return 0;
}

static int dev_stream_start(void) {
    pid_t pid;
    mkdir_p(DEV_DIR, 0755);
    pid = fork();
    if (pid < 0) {
        log_msg("dev stream: fork failed: %s", strerror(errno));
        return -1;
    }
    if (pid == 0) {
        int fd = open("/dev/null", O_RDWR);
        int i;
        /* Release the caller's stdout pipe and watchdog sockets: the worker outlives both. */
        if (fd >= 0) {
            dup2(fd, 0);
            dup2(fd, 1);
            dup2(fd, 2);
            if (fd > 2) close(fd);
        }
        for (i = 3; i < 1024; i++) close(i);
        setsid();
        execl(BIN_PATH, "nemesis", "dev", "stream-run", (char *)NULL);
        _exit(127);
    }
    write_pidfile(DEV_STREAM_PID, pid);
    log_msg("dev stream started pid=%d", (int)pid);
    return 0;
}

static void dev_stream_stop(void) {
    pid_t pid;
    int i;
    if (pidfile_is(DEV_STREAM_PID, "stream-run")) {
        pid = read_pidfile(DEV_STREAM_PID);
        if (pid > 0) {
            if (kill(-pid, SIGTERM) != 0) kill(pid, SIGTERM);
            for (i = 0; i < 20 && pidfile_is(DEV_STREAM_PID, "stream-run"); i++) usleep(100000);
            if (pidfile_is(DEV_STREAM_PID, "stream-run")) {
                if (kill(-pid, SIGKILL) != 0) kill(pid, SIGKILL);
            }
        }
    }
    unlink(DEV_STREAM_PID);
    unlink(DEV_STREAM_PATH);
}

void dev_tick(void) {
    unsigned long long freeb;
    char root[MAX_PATH];
    if (!path_exists(DEV_STREAM_FLAG)) return;
    if (dev_worker_alive()) return;
    if (!usb0_mounted()) return;
    if (dev_usb_root(root, sizeof(root)) != 0 || dev_free_at(root, &freeb) != 0 || freeb < DEV_MIN_FREE) return;
    dev_stream_start();
}

static int dev_stream(const char *arg) {
    if (!arg || (strcmp(arg, "on") && strcmp(arg, "off"))) {
        fprintf(stderr, "usage: nemesis dev stream on|off\n");
        return 1;
    }
    if (!strcmp(arg, "on")) {
        if (dev_persist(DEV_STREAM_FLAG) != 0) return 1;
        dev_tick();
        log_msg("dev stream on");
        return 0;
    }
    unlink(DEV_STREAM_FLAG);
    dev_stream_stop();
    log_msg("dev stream off");
    return 0;
}

int dev_needs_android_up(void) {
    return path_exists(DEV_WIFI_FLAG) || path_exists(DEV_ADB_USB_FLAG) ||
           path_exists(DEV_ADB_TCP_FLAG) || path_exists(DEV_LOGCAT_FLAG);
}

void dev_android_up(void) {
    if (path_exists(DEV_WIFI_FLAG)) {
        if (dev_wifi_present() && !path_exists(DEV_WIFI_WAS_ON) && dev_persist(DEV_WIFI_WAS_ON) != 0)
            log_msg("dev boot: could not record Wi-Fi state");
        if (run_cmd("/system/bin/svc wifi enable") != 0) log_msg("dev boot: wifi enable failed");
    }
    if (path_exists(DEV_ADB_USB_FLAG)) host_adb_usb_on();
    if (path_exists(DEV_ADB_TCP_FLAG)) host_adb_tcp_on();
    if (path_exists(DEV_LOGCAT_FLAG)) {
        if (dev_logcat_size("16M") != 0) log_msg("dev boot: logcat sizes failed");
    }
}

void dev_restore(void) {
    int wifi = path_exists(DEV_WIFI_FLAG);
    int was_on = path_exists(DEV_WIFI_WAS_ON);
    int logcat = path_exists(DEV_LOGCAT_FLAG);
    dev_stream_stop();
    unlink(DEV_WIFI_FLAG);
    unlink(DEV_WIFI_WAS_ON);
    unlink(DEV_ADB_USB_FLAG);
    unlink(DEV_ADB_TCP_FLAG);
    unlink(DEV_LOGCAT_FLAG);
    unlink(DEV_STREAM_FLAG);
    rmdir(DEV_DIR);
    if (wifi && !was_on) run_cmd("/system/bin/svc wifi disable");
    if (logcat) dev_logcat_size("256K");
    log_msg("dev restore");
}

/* ---- stream worker ---- */

static volatile sig_atomic_t dev_stop_req;

static void dev_on_signal(int sig) {
    (void)sig;
    dev_stop_req = 1;
}

static void dev_stamp(char *out, size_t cap) {
    time_t t = time(NULL);
    struct tm tm;
    if (t > 0 && localtime_r(&t, &tm) && strftime(out, cap, "%Y%m%d-%H%M%S", &tm) > 0) return;
    snprintf(out, cap, "00000000-000000");
}

static int dev_path_join(char *out, size_t cap, const char *dir, const char *name) {
    int len = snprintf(out, cap, "%s/%s", dir, name);
    if (len < 0 || (size_t)len >= cap) {
        errno = ENAMETOOLONG;
        return -1;
    }
    return 0;
}

static int dev_make_dir(const char *root, const char *prefix, const char *stamp, char *out, size_t cap) {
    int n;
    for (n = 0; n < 500; n++) {
        int len;
        if (n == 0)
            len = snprintf(out, cap, "%s/%s%s", root, prefix, stamp);
        else
            len = snprintf(out, cap, "%s/%s%s-%d", root, prefix, stamp, n);
        if (len < 0 || (size_t)len >= cap) {
            errno = ENAMETOOLONG;
            return -1;
        }
        if (mkdir(out, 0755) == 0) return 0;
        if (errno != EEXIST) return -1;
    }
    errno = EEXIST;
    return -1;
}

static int dev_mnt_usb(const char *mnt) {
    const char *p = mnt;
    if (!strcmp(mnt, USB0) || !strcmp(mnt, USB0_MNT)) return 1;
    while ((p = strstr(p, "/usb")) != NULL) {
        if (p[4] >= '0' && p[4] <= '9') return 1;
        p++;
    }
    return 0;
}

static int dev_usb_mount(char *root, size_t rcap, char *block, size_t bcap) {
    FILE *f = fopen(DEV_MOUNTS, "r");
    char line[1024], dev[128], mnt[MAX_PATH];
    if (!f) return 0;
    while (fgets(line, sizeof(line), f)) {
        if (sscanf(line, "%127s %511s", dev, mnt) != 2) continue;
        if (strncmp(dev, "/dev/block/", 11) != 0) continue;
        if (!dev_mnt_usb(mnt)) continue;
        snprintf(root, rcap, "%s", mnt);
        snprintf(block, bcap, "%s", dev);
        fclose(f);
        return 1;
    }
    fclose(f);
    return 0;
}

static int dev_block_ok(const char *block) {
    struct stat st;
    return block && *block && stat(block, &st) == 0 && S_ISBLK(st.st_mode);
}

static void dev_err(const char *path, const char *fmt, ...) {
    char line[512], ts[24];
    time_t now = time(NULL);
    struct tm tm;
    va_list ap;
    size_t n;
    if (localtime_r(&now, &tm))
        strftime(ts, sizeof(ts), "%Y-%m-%d %H:%M:%S", &tm);
    else
        snprintf(ts, sizeof(ts), "?");
    n = (size_t)snprintf(line, sizeof(line), "%s ", ts);
    va_start(ap, fmt);
    vsnprintf(line + n, sizeof(line) - n, fmt, ap);
    va_end(ap);
    append_file(path, line);
}

static pid_t dev_spawn_logcat(const char *opath, const char *errpath, const char *buf, const char *verb) {
    pid_t pid = fork();
    if (pid != 0) return pid;
    {
        int fd = open(opath, O_WRONLY | O_CREAT | O_APPEND, 0644);
        int ef = open(errpath, O_WRONLY | O_CREAT | O_APPEND, 0644);
        if (fd >= 0) {
            dup2(fd, 1);
            if (fd > 2) close(fd);
        }
        if (ef >= 0) {
            dup2(ef, 2);
            if (ef > 2) close(ef);
        }
    }
    execl("/system/bin/logcat", "logcat", "-b", buf, "-v", verb, (char *)NULL);
    _exit(127);
}

static pid_t dev_spawn_dmesg(const char *kpath, const char *errpath) {
    pid_t pid = fork();
    if (pid != 0) return pid;
    {
        int fd = open(kpath, O_WRONLY | O_CREAT | O_APPEND, 0644);
        int ef = open(errpath, O_WRONLY | O_CREAT | O_APPEND, 0644);
        if (fd >= 0) {
            dup2(fd, 1);
            if (fd > 2) close(fd);
        }
        if (ef >= 0) {
            dup2(ef, 2);
            if (ef > 2) close(ef);
        }
    }
    execl("/system/bin/dmesg", "dmesg", (char *)NULL);
    execl("/system/bin/toolbox", "dmesg", (char *)NULL);
    _exit(127);
}

static void dev_dmesg_wait(const char *kpath, const char *errpath) {
    pid_t pid = dev_spawn_dmesg(kpath, errpath);
    int st;
    if (pid > 0)
        while (waitpid(pid, &st, 0) < 0 && errno == EINTR) {}
}

static pid_t dev_spawn_cat(const char *src, const char *kpath, const char *errpath) {
    pid_t pid = fork();
    if (pid != 0) return pid;
    {
        int fd = open(kpath, O_WRONLY | O_CREAT | O_APPEND, 0644);
        int ef = open(errpath, O_WRONLY | O_CREAT | O_APPEND, 0644);
        if (fd >= 0) {
            dup2(fd, 1);
            if (fd > 2) close(fd);
        }
        if (ef >= 0) {
            dup2(ef, 2);
            if (ef > 2) close(ef);
        }
    }
    execl("/system/bin/cat", "cat", src, (char *)NULL);
    _exit(127);
}

/* Copy bytes appended to src since *off into dst. A shrinking file (in-place
 * rotation) restarts both the offset and dst. */
static void dev_log_sync(const char *src, const char *dst, off_t *off) {
    int in, out;
    struct stat st;
    char buf[8192];
    ssize_t n;
    in = open(src, O_RDONLY);
    if (in < 0) return;
    if (fstat(in, &st) != 0) {
        close(in);
        return;
    }
    if (st.st_size < *off) *off = 0;
    out = open(dst, O_WRONLY | O_CREAT | (*off == 0 ? O_TRUNC : 0), 0644);
    if (out < 0) {
        close(in);
        return;
    }
    if (lseek(in, *off, SEEK_SET) == (off_t)-1 || lseek(out, *off, SEEK_SET) == (off_t)-1) {
        close(in);
        close(out);
        return;
    }
    while ((n = read(in, buf, sizeof(buf))) > 0) {
        if (write(out, buf, (size_t)n) != n) break;
        *off += n;
    }
    close(in);
    close(out);
}

static void dev_child_check(pid_t *pid, const char *name, const char *errpath) {
    int st;
    pid_t r;
    if (!pid || *pid <= 0) return;
    r = waitpid(*pid, &st, WNOHANG);
    if (r == 0) return;
    if (r < 0 && errno == EINTR) return;
    if (r > 0) dev_err(errpath, "%s exited\n", name);
    *pid = 0;
}

static int dev_stream_run(void) {
    static const char readme[] =
        "NEMESIS Developer log capture\n"
        "=============================\n"
        "files:\n"
        "  main.log    full main logcat buffer\n"
        "  system.log  full system logcat buffer\n"
        "  radio.log   full radio logcat buffer\n"
        "  events.log  full Android event buffer\n"
        "  crash.log   full crash logcat buffer\n"
        "  kernel.log  boot dmesg snapshot, then continuous /dev/kmsg stream\n"
        "  nemesis.log NEMESIS's own log, copied as it grows\n"
        " 09-errors.log capture errors\n"
        "\n"
        "Capture files are written only to this stick. There is no safe eject on this head unit:\n"
        "unplugging can lose the last couple of seconds and the newest file tail.\n"
        "Nothing was installed; NEMESIS keeps its normal log and small worker state files.\n";
    static const struct {
        const char *buf, *verb, *file;
    } lcs[] = {
        {"main", "threadtime", "main.log"},
        {"system", "threadtime", "system.log"},
        {"radio", "threadtime", "radio.log"},
        {"events", "time", "events.log"},
        {"crash", "threadtime", "crash.log"},
    };
    char stamp[32], root[MAX_PATH], block[128], out[MAX_PATH], errpath[MAX_PATH];
    char kpath[MAX_PATH], nlog_out[MAX_PATH], path[MAX_PATH + 2], started[MAX_PATH + 128], hdr[128];
    const char *nlog_src;
    off_t nlog_off = 0;
    pid_t pids[5], kmsg = 0;
    size_t i;
    int ticks = 15;

    if (getpgrp() != getpid()) setsid();
    signal(SIGTERM, dev_on_signal);
    signal(SIGINT, dev_on_signal);
    signal(SIGHUP, SIG_IGN);
    signal(SIGPIPE, SIG_IGN);
    if (!dev_usb_mount(root, sizeof(root), block, sizeof(block))) {
        log_msg("dev stream: no USB block device in %s", DEV_MOUNTS);
        return 1;
    }
    dev_stamp(stamp, sizeof(stamp));
    if (dev_make_dir(root, "NEMESIS-logs-", stamp, out, sizeof(out)) != 0) {
        log_msg("dev stream: cannot create folder under %s: %s", root, strerror(errno));
        return 1;
    }
    mkdir_p(DEV_DIR, 0755);
    write_pidfile(DEV_STREAM_PID, getpid());
    snprintf(path, sizeof(path), "%s\n", out);
    write_file(DEV_STREAM_PATH, path, 0644);
    if (dev_path_join(errpath, sizeof(errpath), out, "09-errors.log") != 0)
        return 1;
    write_file(errpath, "", 0644);
    if (dev_path_join(kpath, sizeof(kpath), out, "kernel.log") != 0) return 1;
    snprintf(started, sizeof(started), "started: %s\nrun as: uid=%d\nwriting to: %s\n", stamp, (int)getuid(), out);
    if (dev_bundle_write(out, "00-started.txt", started) != 0 ||
        dev_bundle_write(out, "00-README.txt", readme) != 0)
        return 1;

    for (i = 0; i < sizeof(lcs) / sizeof(lcs[0]); i++) {
        char opath[MAX_PATH];
        if (dev_path_join(opath, sizeof(opath), out, lcs[i].file) != 0) {
            pids[i] = 0;
            continue;
        }
        pids[i] = dev_spawn_logcat(opath, errpath, lcs[i].buf, lcs[i].verb);
        if (pids[i] < 0) {
            pids[i] = 0;
            dev_err(errpath, "logcat %s failed to start\n", lcs[i].buf);
        }
    }

    snprintf(hdr, sizeof(hdr), "=== kernel %s ===\n", stamp);
    append_file(kpath, hdr);
    dev_dmesg_wait(kpath, errpath);
    if (access(DEV_KMSG, R_OK) == 0) {
        snprintf(hdr, sizeof(hdr), "=== kernel stream %s ===\n", stamp);
        append_file(kpath, hdr);
        kmsg = dev_spawn_cat(DEV_KMSG, kpath, errpath);
        if (kmsg < 0) kmsg = 0;
    } else {
        dev_err(errpath, "%s not readable; kernel dmesg every 30 seconds\n", DEV_KMSG);
    }

    nlog_src = path_exists(NEMESIS_LOGFILE) ? NEMESIS_LOGFILE :
               path_exists(DEV_NEMESIS_LOG_ALT) ? DEV_NEMESIS_LOG_ALT : NEMESIS_LOGFILE;
    if (dev_path_join(nlog_out, sizeof(nlog_out), out, "nemesis.log") != 0) return 1;
    log_msg("dev stream start %s", out);

    for (;;) {
        unsigned long long freeb;
        if (dev_stop_req) break;
        if (!path_exists(DEV_STREAM_FLAG)) break;
        if (!dev_block_ok(block)) {
            dev_err(errpath, "USB block device gone; stopping\n");
            break;
        }
        if (dev_free_at(out, &freeb) == 0 && freeb < DEV_MIN_FREE) {
            dev_err(errpath, "low space (%llu bytes free); stopping\n", freeb);
            break;
        }
        for (i = 0; i < sizeof(lcs) / sizeof(lcs[0]); i++) dev_child_check(&pids[i], lcs[i].file, errpath);
        if (kmsg > 0) {
            pid_t had = kmsg;
            dev_child_check(&kmsg, "kmsg", errpath);
            if (!kmsg && had > 0) ticks = 0;
        }
        if (kmsg <= 0) {
            if (ticks == 0) {
                snprintf(hdr, sizeof(hdr), "=== kernel %s ===\n", stamp);
                append_file(kpath, hdr);
                dev_dmesg_wait(kpath, errpath);
                ticks = 15;
            }
            if (ticks > 0) ticks--;
        }
        dev_log_sync(nlog_src, nlog_out, &nlog_off);
        sync();
        sleep(2);
    }

    log_msg("dev stream stop %s", out);
    for (i = 0; i < sizeof(lcs) / sizeof(lcs[0]); i++)
        if (pids[i] > 0) kill(pids[i], SIGTERM);
    if (kmsg > 0) kill(kmsg, SIGTERM);
    usleep(150000);
    for (i = 0; i < sizeof(lcs) / sizeof(lcs[0]); i++) {
        if (pids[i] > 0) {
            kill(pids[i], SIGKILL);
            while (waitpid(pids[i], NULL, 0) < 0 && errno == EINTR) {}
        }
    }
    if (kmsg > 0) {
        kill(kmsg, SIGKILL);
        while (waitpid(kmsg, NULL, 0) < 0 && errno == EINTR) {}
    }
    dev_log_sync(nlog_src, nlog_out, &nlog_off);
    sync();
    unlink(DEV_STREAM_PATH);
    if (read_pidfile(DEV_STREAM_PID) == getpid()) unlink(DEV_STREAM_PID);
    return 0;
}

/* ---- diagnostic bundle ---- */

static int dev_bundle_write(const char *dir, const char *name, const char *text) {
    char path[MAX_PATH];
    if (dev_path_join(path, sizeof(path), dir, name) != 0 || write_file(path, text, 0644) != 0) {
        fprintf(stderr, "dev bundle: cannot write %s/%s: %s\n", dir, name, strerror(errno));
        return -1;
    }
    return 0;
}

static int dev_bundle_append(const char *dir, const char *name, const char *text) {
    char path[MAX_PATH];
    if (dev_path_join(path, sizeof(path), dir, name) != 0 || append_file(path, text) != 0) {
        fprintf(stderr, "dev bundle: cannot write %s/%s: %s\n", dir, name, strerror(errno));
        return -1;
    }
    return 0;
}

static int dev_bundle_cmd(const char *dir, const char *name, const char *cmd, int append) {
    char path[MAX_PATH], full[MAX_PATH * 3];
    int len;
    if (dev_path_join(path, sizeof(path), dir, name) != 0) {
        fprintf(stderr, "dev bundle: bad path %s/%s\n", dir, name);
        return -1;
    }
    len = snprintf(full, sizeof(full), "%s %s '%s' 2>&1", cmd, append ? ">>" : ">", path);
    if (len < 0 || (size_t)len >= sizeof(full)) {
        fprintf(stderr, "dev bundle: command too long for %s\n", name);
        return -1;
    }
    return run_cmd(full);
}

static int dev_bundle(void) {
    static const char readme[] =
        "NEMESIS developer diagnostic bundle\n"
        "===================================\n"
        "\n"
        "WARNING: this folder contains device identifiers: serial numbers,\n"
        "Wi-Fi network names, Bluetooth/Wi-Fi addresses and similar data.\n"
        "Review before sharing.\n"
        "\n"
        "00-started.txt      when and by what uid this bundle was made\n"
        "01-identity.txt     getprop output (identifiers)\n"
        "02-state.txt        NEMESIS version, health, lists and toggle states\n"
        "20-nemesis-log.txt  nemesis log dump\n"
        "21-logcat.txt       main logcat buffer\n"
        "22-events.txt       events buffer\n"
        "23-dmesg.txt        kernel ring buffer\n"
        "logs/               copy of /data/nemesis/logs, when present\n";
    static const struct {
        const char *name, *cmd;
    } state_cmds[] = {
        {"version", BIN_PATH " version"},
        {"health", BIN_PATH " health"},
        {"pkg-list", BIN_PATH " pkg-list"},
        {"service-list", BIN_PATH " service list"},
        {"livepatch", BIN_PATH " livepatch status"},
        {"selinux", BIN_PATH " selinux status"},
        {"ota-block", BIN_PATH " ota-block status"},
        {"adb", BIN_PATH " adb status"},
        {"dev", BIN_PATH " dev status"},
        {"usb-info", BIN_PATH " usb-info"},
    };
    char stamp[32], dir[MAX_PATH], started[256], hdr[128], logs[MAX_PATH], root[MAX_PATH];
    size_t i;
    if (!usb0_mounted()) {
        fprintf(stderr, "dev bundle: no USB stick mounted\n");
        return 1;
    }
    if (dev_usb_root(root, sizeof(root)) != 0) {
        fprintf(stderr, "dev bundle: cannot find the USB mount\n");
        return 1;
    }
    dev_stamp(stamp, sizeof(stamp));
    if (dev_make_dir(root, "NEMESIS-diag-", stamp, dir, sizeof(dir)) != 0) {
        fprintf(stderr, "dev bundle: cannot create folder under %s: %s\n", root, strerror(errno));
        return 1;
    }
    snprintf(started, sizeof(started), "started: %s\nuid: %d\n", stamp, (int)getuid());
    if (dev_bundle_write(dir, "00-README.txt", readme) != 0 ||
        dev_bundle_write(dir, "00-started.txt", started) != 0 ||
        dev_bundle_write(dir, "01-identity.txt",
                         "# WARNING: contains device serials and identifiers.\n"
                         "# getprop:\n\n") != 0 ||
        dev_bundle_write(dir, "02-state.txt", "") != 0)
        return 1;
    dev_bundle_cmd(dir, "01-identity.txt", "/system/bin/getprop", 1);
    for (i = 0; i < sizeof(state_cmds) / sizeof(state_cmds[0]); i++) {
        snprintf(hdr, sizeof(hdr), "== %s ==\n", state_cmds[i].name);
        if (dev_bundle_append(dir, "02-state.txt", hdr) != 0) return 1;
        dev_bundle_cmd(dir, "02-state.txt", state_cmds[i].cmd, 1);
    }
    dev_bundle_cmd(dir, "20-nemesis-log.txt", BIN_PATH " log dump", 0);
    dev_bundle_cmd(dir, "21-logcat.txt", "/system/bin/logcat -d -v time", 0);
    dev_bundle_cmd(dir, "22-events.txt", "/system/bin/logcat -b events -d -v time", 0);
    dev_bundle_cmd(dir, "23-dmesg.txt", "/system/bin/dmesg", 0);
    if (is_dir(NEMESIS_LOGS) && dev_path_join(logs, sizeof(logs), dir, "logs") == 0)
        copy_tree(NEMESIS_LOGS, logs);
    sync();
    printf("saved=%s\n", dir);
    fflush(stdout);
    return 0;
}

static void dev_usage(void) {
    fprintf(stderr, "usage: nemesis dev status|wifi on|off|adb-usb on|off|adb-tcp on|off|"
                    "logcat on|off|stream on|off|bundle\n");
}

int cmd_dev(int argc, char **argv) {
    const char *sub = argc > 0 ? argv[0] : "status";
    if (!strcmp(sub, "status")) return dev_status();
    if (!strcmp(sub, "wifi")) return dev_wifi(argc > 1 ? argv[1] : NULL);
    if (!strcmp(sub, "adb-usb")) return dev_adb(0, argc > 1 ? argv[1] : NULL);
    if (!strcmp(sub, "adb-tcp")) return dev_adb(1, argc > 1 ? argv[1] : NULL);
    if (!strcmp(sub, "logcat")) return dev_logcat(argc > 1 ? argv[1] : NULL);
    if (!strcmp(sub, "stream")) return dev_stream(argc > 1 ? argv[1] : NULL);
    if (!strcmp(sub, "bundle")) return dev_bundle();
    if (!strcmp(sub, "stream-run")) return dev_stream_run();
    dev_usage();
    return 1;
}
