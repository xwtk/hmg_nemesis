/* dev.c + host.c on the host: hidden Developer menu flags, boot apply, stream
 * states, restore and diagnostic bundle. All paths are under out/dev-test.
 * Build from "NEMESIS Source": cc -Wall -Wextra -o out/dev_host_test tests/dev_host_test.c */
#include "../native/nemesis.h"

#include <dirent.h>
#include <signal.h>
#include <stdarg.h>
#include <sys/statvfs.h>
#include <sys/wait.h>
#include <time.h>

#undef NEMESIS_ROOT
#undef NEMESIS_LOGS
#undef NEMESIS_LOGFILE
#undef NEMESIS_TMP
#undef USB0
#undef USB0_MNT
#undef BIN_PATH
#define NEMESIS_ROOT "out/dev-test/data/nemesis"
#define NEMESIS_LOGS NEMESIS_ROOT "/logs"
#define NEMESIS_LOGFILE NEMESIS_ROOT "/nemesis.log"
#define NEMESIS_TMP "out/dev-test/data/local/tmp/nemesis"
#define USB0 "out/dev-test/storage/usb0"
#define USB0_MNT "out/dev-test/mnt/media_rw/usb0"
#define BIN_PATH "echo"
#define DEV_MOUNTS "out/dev-test/mounts"
#define DEV_KMSG "out/dev-test/kmsg"
#define DEV_WLAN_PATH "out/dev-test/wlan0"
#define TEST_ADB_USB_FLAG NEMESIS_ROOT "/adb_usb_prev"
#define TEST_ADB_TCP_FLAG NEMESIS_ROOT "/adb_tcp_prev"

static pid_t test_fork(void);
static int test_kill(pid_t pid, int sig);
static void test_sync(void);
static int test_statvfs(const char *path, struct statvfs *buf);

#define fork() test_fork()
#define kill(p, s) test_kill((p), (s))
#define sync() test_sync()
#define statvfs(p, b) test_statvfs((p), (b))
#include "../native/host.c"
#include "../native/dev.c"
#undef fork
#undef kill
#undef sync
#undef statvfs

static int failed, passed;

static void check(int ok, const char *what) {
    if (ok) {
        passed++;
        return;
    }
    failed++;
    fprintf(stderr, "FAIL: %s\n", what);
}

/* ---- what dev.c and host.c call ---- */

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
    char *p;
    if (!path || !*path) return -1;
    snprintf(tmp, sizeof(tmp), "%s", path);
    len = strlen(tmp);
    if (len && tmp[len - 1] == '/') tmp[len - 1] = 0;
    for (p = tmp + 1; *p; p++) {
        if (*p == '/') {
            *p = 0;
            mkdir(tmp, mode);
            *p = '/';
        }
    }
    if (mkdir(tmp, mode) != 0 && errno != EEXIST) return -1;
    return 0;
}

int read_file(const char *path, char *buf, size_t cap) {
    FILE *f;
    size_t n;
    if (!buf || !cap) return -1;
    buf[0] = 0;
    f = fopen(path, "r");
    if (!f) return -1;
    n = fread(buf, 1, cap - 1, f);
    fclose(f);
    buf[n] = 0;
    return (int)n;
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
            char buf[4096];
            int in = open(sp, O_RDONLY);
            int out = open(dp, O_WRONLY | O_CREAT | O_TRUNC, 0644);
            ssize_t n;
            if (in < 0 || out < 0) {
                if (in >= 0) close(in);
                if (out >= 0) close(out);
                closedir(d);
                return -1;
            }
            while ((n = read(in, buf, sizeof(buf))) > 0) write(out, buf, (size_t)n);
            close(in);
            close(out);
        }
    }
    closedir(d);
    return 0;
}

int copy_tree(const char *src, const char *dst) {
    struct stat st;
    if (stat(src, &st) != 0) return -1;
    return S_ISREG(st.st_mode) ? 0 : copy_tree_inner(src, dst);
}

int log_msg(const char *fmt, ...) {
    va_list ap;
    va_start(ap, fmt);
    va_end(ap);
    return 0;
}

#define MAX_CMDS 256
static char cmds[MAX_CMDS][512];
static int ncmds;
static int cmd_rc, capture_rc;
static char capture_out[256];

static void record_cmd(const char *cmd) {
    if (ncmds < MAX_CMDS) snprintf(cmds[ncmds++], sizeof(cmds[0]), "%s", cmd);
}

static int cmd_has(const char *needle) {
    int i;
    for (i = 0; i < ncmds; i++)
        if (strstr(cmds[i], needle)) return 1;
    return 0;
}

static int cmd_index(const char *needle) {
    int i;
    for (i = 0; i < ncmds; i++)
        if (strstr(cmds[i], needle)) return i;
    return -1;
}

static int cmd_count(const char *needle) {
    int i, n = 0;
    for (i = 0; i < ncmds; i++)
        if (strstr(cmds[i], needle)) n++;
    return n;
}

/* Bundle commands are shell redirects; create the target file here. */
static void emulate_redir(const char *cmd) {
    const char *p = strstr(cmd, ">> '");
    int append = 1;
    const char *q;
    char path[MAX_PATH];
    size_t len;
    if (p)
        p += 4;
    else {
        p = strstr(cmd, "> '");
        append = 0;
        if (!p) return;
        p += 3;
    }
    q = strchr(p, '\'');
    if (!q) return;
    len = (size_t)(q - p);
    if (len >= sizeof(path)) return;
    memcpy(path, p, len);
    path[len] = 0;
    if (append)
        append_file(path, "");
    else
        write_file(path, "", 0644);
}

int run_cmd(const char *cmd) {
    record_cmd(cmd);
    emulate_redir(cmd);
    return cmd_rc;
}

int run_cmd_capture(const char *cmd, char *out, size_t cap) {
    record_cmd(cmd);
    if (out && cap) snprintf(out, cap, "%s", capture_out);
    return capture_rc;
}

static int fake_mounted;
static unsigned long long fake_free = DEV_MIN_FREE + 1;
static int fake_worker_alive;
static pid_t fake_worker_pid = 4242;
static int fork_calls;
static pid_t fake_fork_ret = 4321;
static int sync_calls;
static int kill_calls;
static int last_kill_sig;
static pid_t last_kill_pid;

int usb0_mounted(void) {
    return fake_mounted;
}

static int test_statvfs(const char *path, struct statvfs *buf) {
    (void)path;
    memset(buf, 0, sizeof(*buf));
    buf->f_frsize = 1;
    buf->f_bsize = 1;
    buf->f_bavail = (unsigned long)fake_free;
    return 0;
}

static void test_sync(void) {
    sync_calls++;
}

static pid_t test_fork(void) {
    fork_calls++;
    return fake_fork_ret;
}

static int test_kill(pid_t pid, int sig) {
    kill_calls++;
    last_kill_pid = pid;
    last_kill_sig = sig;
    if (sig == SIGTERM || sig == SIGKILL) fake_worker_alive = 0;
    return 0;
}

int pid_alive(pid_t pid) {
    (void)pid;
    return fake_worker_alive;
}

int pidfile_is(const char *path, const char *needle) {
    (void)path;
    (void)needle;
    return fake_worker_alive;
}

pid_t read_pidfile(const char *path) {
    (void)path;
    return fake_worker_pid;
}

int write_pidfile(const char *path, pid_t pid) {
    (void)path;
    fake_worker_pid = pid;
    fake_worker_alive = 1;
    return 0;
}

/* ---- test helpers ---- */

static void del_tree(const char *path) {
    struct stat st;
    if (lstat(path, &st) != 0) return;
    if (!S_ISDIR(st.st_mode) || S_ISLNK(st.st_mode)) {
        unlink(path);
        return;
    }
    {
        DIR *d = opendir(path);
        struct dirent *de;
        if (d) {
            while ((de = readdir(d))) {
                char child[MAX_PATH];
                if (!strcmp(de->d_name, ".") || !strcmp(de->d_name, "..")) continue;
                snprintf(child, sizeof(child), "%s/%s", path, de->d_name);
                del_tree(child);
            }
            closedir(d);
        }
    }
    rmdir(path);
}

static int dev_run(int argc, char **argv, char *out, size_t ocap, char *err, size_t ecap) {
    int saved_out = dup(1), saved_err = dup(2);
    int fo = open("out/dev-test/stdout", O_WRONLY | O_CREAT | O_TRUNC, 0644);
    int fe = open("out/dev-test/stderr", O_WRONLY | O_CREAT | O_TRUNC, 0644);
    int rc;
    fflush(stdout);
    fflush(stderr);
    if (fo >= 0) {
        dup2(fo, 1);
        close(fo);
    }
    if (fe >= 0) {
        dup2(fe, 2);
        close(fe);
    }
    rc = cmd_dev(argc, argv);
    fflush(stdout);
    fflush(stderr);
    dup2(saved_out, 1);
    close(saved_out);
    dup2(saved_err, 2);
    close(saved_err);
    if (out && ocap) {
        if (read_file("out/dev-test/stdout", out, ocap) < 0) out[0] = 0;
    }
    if (err && ecap) {
        if (read_file("out/dev-test/stderr", err, ecap) < 0) err[0] = 0;
    }
    return rc;
}

static int status_run(char *out, size_t cap) {
    char *args[] = {"status", NULL};
    return dev_run(1, args, out, cap, NULL, 0);
}

static int has_line(const char *text, const char *want) {
    size_t n = strlen(want);
    const char *p = text;
    while ((p = strstr(p, want))) {
        if ((p == text || p[-1] == '\n') && (p[n] == '\n' || p[n] == 0)) return 1;
        p++;
    }
    return 0;
}

static void put(const char *path, const char *text) {
    if (mkdir_p(DEV_DIR, 0755) != 0) return;
    write_file(path, text, 0644);
}

static int has_file_in(const char *dir, const char *name) {
    char p[MAX_PATH];
    snprintf(p, sizeof(p), "%s/%s", dir, name);
    return is_file(p);
}

static void read_file_in(const char *dir, const char *name, char *buf, size_t cap) {
    char p[MAX_PATH];
    snprintf(p, sizeof(p), "%s/%s", dir, name);
    if (read_file(p, buf, cap) < 0) buf[0] = 0;
}

static void reset_calls(void) {
    ncmds = 0;
    fork_calls = kill_calls = sync_calls = 0;
    last_kill_sig = 0;
    last_kill_pid = 0;
}

int main(void) {
    char out[2048], err[512];
    int rc;

    del_tree("out/dev-test");
    if (mkdir_p(NEMESIS_ROOT, 0755) != 0 || mkdir_p(USB0, 0755) != 0 ||
        mkdir_p(USB0_MNT, 0755) != 0 || mkdir_p(NEMESIS_TMP, 0755) != 0) {
        fprintf(stderr, "FAIL: cannot create out/dev-test\n");
        return 1;
    }
    write_file(DEV_MOUNTS, "/dev/block/sda1 out/dev-test/storage/usb0 vfat rw 0 0\n", 0644);
    cmd_rc = capture_rc = 0;
    capture_out[0] = 0;

    /* Defaults: all off, no boot work, no process spawned. */
    check(status_run(out, sizeof(out)) == 0 &&
              !strcmp(out, "wifi=off\nadb_usb=off\nadb_tcp=off\nlogcat=off\nstream=off\n"
                           "stream_state=off\nstream_path=\nactive=off\n"),
          "default status is all off");
    check(dev_needs_android_up() == 0, "no dev work at boot by default");
    reset_calls();
    dev_tick();
    host_state_android_up();
    check(fork_calls == 0 && ncmds == 0, "default boot: tick and android-up fork nothing");
    check(!path_exists(DEV_DIR), "default reads create no dev folder");

    /* Wi-Fi */
    capture_rc = 1;
    snprintf(capture_out, sizeof(capture_out), "svc: no wifi");
    {
        char *args[] = {"wifi", "on", NULL};
        rc = dev_run(2, args, out, sizeof(out), err, sizeof(err));
        check(rc != 0 && !path_exists(DEV_WIFI_FLAG) && strstr(err, "no wifi"),
              "wifi on failure prints reason and keeps flag off");
    }
    capture_rc = 0;
    capture_out[0] = 0;
    reset_calls();
    {
        char *args[] = {"wifi", "on", NULL};
        check(dev_run(2, args, NULL, 0, NULL, 0) == 0 && path_exists(DEV_WIFI_FLAG) &&
                  cmd_has("/system/bin/svc wifi enable"),
              "wifi on enables and persists");
        check(status_run(out, sizeof(out)) == 0 && has_line(out, "wifi=on") && has_line(out, "active=on"),
              "status shows wifi on and active");
        args[1] = "off";
        check(dev_run(2, args, NULL, 0, NULL, 0) == 0 && !path_exists(DEV_WIFI_FLAG) &&
                  cmd_has("/system/bin/svc wifi disable"),
              "wifi off disables and clears flag");
    }

    /* ADB USB */
    reset_calls();
    {
        char *args[] = {"adb-usb", "on", NULL};
        check(dev_run(2, args, NULL, 0, NULL, 0) == 0 && path_exists(DEV_ADB_USB_FLAG) &&
                  cmd_has("setprop persist.sys.usb.config adb"),
              "adb-usb on applies and persists");
        check(status_run(out, sizeof(out)) == 0 && has_line(out, "adb_usb=on") && has_line(out, "active=on"),
              "status shows adb_usb on");
        args[1] = "off";
        check(dev_run(2, args, NULL, 0, NULL, 0) == 0 && !path_exists(DEV_ADB_USB_FLAG) &&
                  !path_exists(TEST_ADB_USB_FLAG) && cmd_has("setprop persist.sys.usb.config host"),
              "adb-usb off restores and clears flags");
        /* Manual Advanced ADB off must clear the dev flag too. */
        args[1] = "on";
        dev_run(2, args, NULL, 0, NULL, 0);
        {
            char *adv[] = {"usb-off", NULL};
            cmd_adb(1, adv);
        }
        check(!path_exists(DEV_ADB_USB_FLAG) && !path_exists(TEST_ADB_USB_FLAG),
              "manual adb usb-off clears the dev flag");
    }

    /* ADB TCP */
    reset_calls();
    {
        char *args[] = {"adb-tcp", "on", NULL};
        check(dev_run(2, args, NULL, 0, NULL, 0) == 0 && path_exists(DEV_ADB_TCP_FLAG) &&
                  cmd_has("setprop service.adb.tcp.port 5555") && cmd_has("/system/bin/start adbd"),
              "adb-tcp on applies and persists");
        check(status_run(out, sizeof(out)) == 0 && has_line(out, "adb_tcp=on") && has_line(out, "active=on"),
              "status shows adb_tcp on");
        args[1] = "off";
        check(dev_run(2, args, NULL, 0, NULL, 0) == 0 && !path_exists(DEV_ADB_TCP_FLAG) &&
                  !path_exists(TEST_ADB_TCP_FLAG) && cmd_has("setprop service.adb.tcp.port -1"),
              "adb-tcp off restores and clears flags");
        args[1] = "on";
        dev_run(2, args, NULL, 0, NULL, 0);
        {
            char *adv[] = {"tcp-off", NULL};
            cmd_adb(1, adv);
        }
        check(!path_exists(DEV_ADB_TCP_FLAG) && !path_exists(TEST_ADB_TCP_FLAG),
              "manual adb tcp-off clears the dev flag");
    }

    /* logcat buffers */
    reset_calls();
    {
        char *args[] = {"logcat", "on", NULL};
        check(dev_run(2, args, NULL, 0, NULL, 0) == 0 && path_exists(DEV_LOGCAT_FLAG) &&
                  cmd_count("-G 16M") == 5 && cmd_has("/system/bin/logcat -b main -G 16M") &&
                  cmd_has("/system/bin/logcat -b crash -G 16M"),
              "logcat on sets 16M on all five buffers and persists");
        check(status_run(out, sizeof(out)) == 0 && has_line(out, "logcat=on") && has_line(out, "active=on"),
              "status shows logcat on");
        reset_calls();
        args[1] = "off";
        check(dev_run(2, args, NULL, 0, NULL, 0) == 0 && !path_exists(DEV_LOGCAT_FLAG) &&
                  cmd_count("-G 256K") == 5 && cmd_has("/system/bin/logcat -b events -G 256K"),
              "logcat off resets 256K on all buffers and clears flag");
    }

    /* Stream states: off -> waiting -> low_space -> recording -> off */
    fake_mounted = 0;
    fake_worker_alive = 0;
    fake_free = DEV_MIN_FREE + 1;
    reset_calls();
    {
        char *args[] = {"stream", "on", NULL};
        check(dev_run(2, args, NULL, 0, NULL, 0) == 0 && path_exists(DEV_STREAM_FLAG) &&
                  fork_calls == 0,
              "stream on without a stick waits");
        check(status_run(out, sizeof(out)) == 0 && has_line(out, "stream=on") &&
                  has_line(out, "stream_state=waiting") && has_line(out, "stream_path=") &&
                  has_line(out, "active=on"),
              "status shows waiting with empty stream_path");

        fake_mounted = 1;
        fake_free = 100ULL * 1024 * 1024;
        check(status_run(out, sizeof(out)) == 0 && has_line(out, "stream_state=low_space"),
              "status shows low_space under 256 MB");
        reset_calls();
        dev_tick();
        check(fork_calls == 0 && !fake_worker_alive, "dev_tick does not start under low space");

        fake_free = DEV_MIN_FREE + 1;
        dev_tick();
        check(fork_calls == 1 && fake_worker_alive, "dev_tick starts the worker when there is space");
        write_file(DEV_STREAM_PATH, USB0 "/NEMESIS-logs-x\n", 0644);
        check(status_run(out, sizeof(out)) == 0 && has_line(out, "stream_state=recording") &&
                  has_line(out, "stream_path=" USB0 "/NEMESIS-logs-x"),
              "status shows recording and the capture path");

        reset_calls();
        args[1] = "off";
        check(dev_run(2, args, NULL, 0, NULL, 0) == 0 && !path_exists(DEV_STREAM_FLAG) &&
                  !fake_worker_alive && kill_calls >= 1 && last_kill_sig == SIGTERM &&
                  last_kill_pid == -4321 && !path_exists(DEV_STREAM_PID) &&
                  !path_exists(DEV_STREAM_PATH),
              "stream off signals the process group and clears files");
        check(status_run(out, sizeof(out)) == 0 && has_line(out, "stream=off") &&
                  has_line(out, "stream_state=off") && has_line(out, "active=off"),
              "status returns to off");
    }

    /* Boot apply order: wifi, ADB USB/TCP, logcat big. */
    reset_calls();
    {
        int w, u, t, l;
        put(DEV_WIFI_FLAG, "1\n");
        put(DEV_ADB_USB_FLAG, "1\n");
        put(DEV_ADB_TCP_FLAG, "1\n");
        put(DEV_LOGCAT_FLAG, "1\n");
        check(dev_needs_android_up() == 1, "dev flags request android-up work");
        reset_calls();
        dev_android_up();
        w = cmd_index("/system/bin/svc wifi enable");
        u = cmd_index("setprop persist.sys.usb.config adb");
        t = cmd_index("setprop service.adb.tcp.port 5555");
        l = cmd_index("/system/bin/logcat -b main -G 16M");
        check(w >= 0 && u > w && t > u && l > t && cmd_count("-G 16M") == 5,
              "boot applies wifi, then ADB USB/TCP, then big logcat");
        reset_calls();
        host_state_android_up();
        check(fork_calls == 1, "host_state_android_up forks once for dev work");
    }
    unlink(DEV_WIFI_FLAG);
    unlink(DEV_ADB_USB_FLAG);
    unlink(DEV_ADB_TCP_FLAG);
    unlink(DEV_LOGCAT_FLAG);
    unlink(TEST_ADB_USB_FLAG);
    unlink(TEST_ADB_TCP_FLAG);
    reset_calls();
    dev_android_up();
    check(ncmds == 0, "boot apply does nothing with no flags");
    reset_calls();
    host_state_android_up();
    check(fork_calls == 0, "host_state_android_up forks nothing with no flags");

    /* Restore for wipe: stops worker, clears flags, disables Wi-Fi and resets logcat. */
    put(DEV_WIFI_FLAG, "1\n");
    put(DEV_ADB_USB_FLAG, "1\n");
    put(DEV_ADB_TCP_FLAG, "1\n");
    put(DEV_LOGCAT_FLAG, "1\n");
    put(DEV_STREAM_FLAG, "1\n");
    put(DEV_STREAM_PATH, USB0 "/NEMESIS-logs-y\n");
    fake_worker_alive = 1;
    fake_worker_pid = 5555;
    reset_calls();
    dev_restore();
    check(!path_exists(DEV_WIFI_FLAG) && !path_exists(DEV_ADB_USB_FLAG) &&
              !path_exists(DEV_ADB_TCP_FLAG) && !path_exists(DEV_LOGCAT_FLAG) &&
              !path_exists(DEV_STREAM_FLAG),
          "restore clears every dev flag");
    check(kill_calls >= 1 && last_kill_sig == SIGTERM && cmd_has("/system/bin/svc wifi disable") &&
              cmd_count("-G 256K") == 5,
          "restore stops the worker, disables Wi-Fi and resets logcat");

    reset_calls();
    put(DEV_ADB_USB_FLAG, "1\n");
    dev_restore();
    check(!cmd_has("svc wifi disable") && cmd_count("-G 256K") == 0,
          "restore leaves untouched features alone");
    unlink(TEST_ADB_USB_FLAG);
    /* Wi-Fi that was already on before the toggle stays on after restore. */
    put(DEV_WIFI_FLAG, "1\n");
    put(DEV_WIFI_WAS_ON, "1\n");
    reset_calls();
    dev_restore();
    check(!cmd_has("svc wifi disable") && !path_exists(DEV_WIFI_WAS_ON),
          "restore keeps Wi-Fi that was on before the dev toggle");

    /* host_state_restore runs dev_restore and the existing ADB restore. */
    reset_calls();
    {
        char *args[] = {"adb-usb", "on", NULL};
        dev_run(2, args, NULL, 0, NULL, 0);
        args[0] = "wifi";
        args[1] = "on";
        dev_run(2, args, NULL, 0, NULL, 0);
    }
    reset_calls();
    host_state_restore();
    check(!path_exists(DEV_ADB_USB_FLAG) && !path_exists(DEV_WIFI_FLAG) &&
              !path_exists(TEST_ADB_USB_FLAG) && cmd_has("svc wifi disable") &&
              cmd_has("setprop persist.sys.usb.config host"),
          "wipe restores dev Wi-Fi/ADB and Advanced ADB");

    /* Diagnostic bundle */
    {
        char *args[] = {"bundle", NULL};
        char *saved;
        fake_mounted = 1;
        mkdir_p(NEMESIS_LOGS "/a", 0755);
        write_file(NEMESIS_LOGS "/a/s.log", "svc\n", 0644);
        reset_calls();
        rc = dev_run(1, args, out, sizeof(out), err, sizeof(err));
        check(rc == 0 && !strncmp(out, "saved=" USB0 "/NEMESIS-diag-",
                                  strlen("saved=" USB0 "/NEMESIS-diag-")),
              "bundle prints saved=<USB0>/NEMESIS-diag-...");
        saved = out + 6;
        saved[strcspn(saved, "\n")] = 0;
        check(is_dir(saved), "bundle creates its folder");
        check(has_file_in(saved, "00-README.txt") && has_file_in(saved, "00-started.txt") &&
                  has_file_in(saved, "01-identity.txt") && has_file_in(saved, "02-state.txt") &&
                  has_file_in(saved, "20-nemesis-log.txt") && has_file_in(saved, "21-logcat.txt") &&
                  has_file_in(saved, "22-events.txt") && has_file_in(saved, "23-dmesg.txt") &&
                  has_file_in(saved, "logs/a/s.log"),
              "bundle creates all expected files and logs tree");
        read_file_in(saved, "00-README.txt", err, sizeof(err));
        check(strstr(err, "WARNING") && strstr(err, "serial"), "bundle README warns about identifiers");
        read_file_in(saved, "02-state.txt", err, sizeof(err));
        check(strstr(err, "== version ==") && strstr(err, "== dev ==") &&
                  strstr(err, "== usb-info =="),
              "bundle state file lists dev and host state sections");
        check(cmd_has("echo version") && cmd_has("echo dev status") && cmd_has("echo log dump") &&
                  cmd_has("/system/bin/logcat -b events -d -v time"),
              "bundle uses BIN_PATH and contract logcat commands");
        check(sync_calls >= 1, "bundle syncs at end");

        fake_mounted = 0;
        reset_calls();
        rc = dev_run(1, args, out, sizeof(out), err, sizeof(err));
        check(rc != 0 && strstr(err, "no USB") && !strstr(out, "saved="),
              "bundle without a stick fails with a reason");
    }

    del_tree("out/dev-test");
    if (failed) {
        printf("FAIL: %d dev checks\n", failed);
        return 1;
    }
    printf("ALL DEV TESTS PASSED (%d checks)\n", passed);
    return 0;
}
