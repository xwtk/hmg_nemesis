/* update.c on the host: a NEMESIS update cut off at every step, then the next start. Build: make test-update
 * The tree is under out/update-test. Data that never reached storage is not covered: that needs a real power cut. */
#include "../native/nemesis.h"

#include <dirent.h>
#include <sys/wait.h>

#define T "out/update-test"
#undef NEMESIS_ROOT
#undef UPDATE_DIR
#undef BIN_PATH
#undef MANAGER_APK
#undef INSTALL_RECOVERY
#undef QB_RUNTIME
#undef CACERTS_DIR
#undef OWNED_CACERTS
#define NEMESIS_ROOT T "/data"
#define UPDATE_DIR NEMESIS_ROOT "/update"
#define BIN_PATH T "/system/nemesis"
#define MANAGER_APK T "/system/NEMESIS.apk"
#define INSTALL_RECOVERY T "/system/install-recovery.sh"
#define QB_RUNTIME T "/system/qb_runtime.sh"
#define CACERTS_DIR T "/system/cacerts"
#define OWNED_CACERTS NEMESIS_ROOT "/owned-cacerts"

#define ENGINE NEMESIS_ROOT "/livepatch/engine"
#define CA "00112233.0"
#define CA_BEFORE "aabbccdd.0" /* from an earlier update */
#define CUT 77

static int failed, passed, step_no, cut_at, migrate_rc, ro, compat_rc;
static char pkg_ver[32];

/* The power goes before step cut_at. */
static int cut_now(void) {
    return ++step_no == cut_at;
}

static void put(const char *path, const char *text) {
    if (write_file(path, text, 0644) != 0) perror(path);
}

static int has(const char *path, const char *text) {
    char b[256];
    return read_file(path, b, sizeof(b)) >= 0 && !strcmp(b, text);
}

/* A program that runs, with a tag that tells the versions apart. */
static void put_bin(const char *path, const char *tag) {
    int fd;
    copy_file("/bin/true", path, 0755);
    fd = open(path, O_WRONLY | O_APPEND);
    if (fd < 0 || write(fd, tag, 3) != 3) perror(path);
    close(fd);
}

static int bin_is(const char *path, const char *tag) {
    char b[4] = "";
    int fd = open(path, O_RDONLY), ok;
    ok = fd >= 0 && lseek(fd, -3, SEEK_END) > 0 && read(fd, b, 3) == 3 && !strcmp(b, tag);
    if (fd >= 0) close(fd);
    return ok;
}

/* ---- what update.c calls, each a place to cut it off ---- */

static int t_copy(const char *src, const char *dst, mode_t mode) {
    if (cut_now()) { /* half of it is there */
        put(dst, "\177EL");
        _exit(CUT);
    }
    return copy_file(src, dst, mode);
}

static int t_write(const char *path, const char *text, mode_t mode) {
    if (cut_now()) {
        put(path, "");
        _exit(CUT);
    }
    return write_file(path, text, mode);
}

/* db.c's: a temp file, then a rename. A cut leaves what was there. */
static int t_write_whole(const char *path, const char *text, mode_t mode) {
    if (cut_now()) _exit(CUT);
    return write_whole(path, text, mode);
}

static int t_rename(const char *a, const char *b) {
    if (cut_now()) _exit(CUT);
    return rename(a, b);
}

static int t_unlink(const char *p) {
    if (cut_now()) _exit(CUT);
    return unlink(p);
}

static int t_rm_rf(const char *dir) {
    if (is_dir(dir) && cut_now()) { /* part of it is gone */
        char p[MAX_PATH];
        snprintf(p, sizeof(p), "%s/core/NEMESIS.apk", dir);
        unlink(p);
        _exit(CUT);
    }
    return rm_rf(dir);
}

static void t_sync(void) {
    if (cut_now()) _exit(CUT);
}

static int t_run_cmd(const char *cmd) {
    if (cut_now()) _exit(CUT);
    if (strstr(cmd, " install ")) put(NEMESIS_ROOT "/core-package", "new");
    return 0;
}

static int t_run_script(const char *s, const char *cwd, const char *uid) {
    (void)s, (void)cwd, (void)uid;
    if (cut_now()) _exit(CUT);
    if (migrate_rc == 0) put(NEMESIS_ROOT "/migrated", "new");
    return migrate_rc;
}

/* The unit check: 3 and its message when the unit is refused, 0 when it is fine, else it could not run. */
static int t_run_cmd_capture(const char *cmd, char *out, size_t cap) {
    if (!strstr(cmd, "scripts/compat.sh")) return run_cmd_capture(cmd, out, cap);
    snprintf(out, cap, "%s", compat_rc == 3 ? "compat.sh: a line before\nThis unit is refused.\n" : "");
    return compat_rc;
}

int cmd_ui(int argc, char **argv) {
    if (argc == 2 && !strcmp(argv[0], "error")) put(T "/ui.error", argv[1]);
    return 0;
}

static int t_remount(int rw) {
    return rw && ro ? 1 : 0;
}

static int t_log(const char *fmt, ...) {
    (void)fmt;
    return 0;
}

static void t_none(void) {
}

static int t_fsync(int fd) {
    return fd < 0 ? -1 : 0;
}

int storage_up(void) {
    return 0;
}
int fsync_path(const char *p) {
    return path_exists(p) ? 0 : -1;
}
void job_guard(const char *tag) {
    (void)tag;
}
void reboot_req_clear(void) {
}
void real_reboot(const char *val) {
    put(T "/reboot", val);
}
int cmd_reboot(int argc, char **argv) {
    (void)argc, (void)argv;
    put(T "/reboot", "asked");
    return 0;
}
void stop_daemons(void) {
}
void lp_wrapper_first_start(void) {
    put(T "/wrapper", "");
}
int pkg_compat(const pkg_meta *m, char *reasons, size_t cap) {
    (void)m, (void)reasons, (void)cap;
    return COMPAT_FULL;
}
int package_root(const char *stage, char *out, size_t cap) {
    char p[MAX_PATH];
    snprintf(p, sizeof(p), "%s/NEMESIS.data", stage);
    snprintf(out, cap, "%s", stage);
    return is_file(p) ? 0 : -1;
}
int load_zip_meta(const char *zip, ini_file *ini, pkg_meta *m) {
    (void)zip;
    memset(ini, 0, sizeof(*ini));
    memset(m, 0, sizeof(*m));
    snprintf(m->id, sizeof(m->id), "%s", CORE_ID);
    snprintf(m->types, sizeof(m->types), "update");
    snprintf(m->pkg_ver, sizeof(m->pkg_ver), "%s", pkg_ver);
    return 0;
}
int replace_keep_attrs(const char *src, const char *dst) {
    if (cut_now()) _exit(CUT);
    return copy_file(src, dst, 0644);
}
int qb_rewrite(const char *hook) {
    (void)hook;
    if (cut_now()) _exit(CUT);
    put(QB_RUNTIME, "new");
    return 0;
}

static void make_stage(const char *stage);
int zip_extract(const char *zip, const char *dest) {
    (void)zip;
    if (cut_now()) {
        put(UPDATE_DIR "/stage.new/NEMESIS.data", "x");
        _exit(CUT);
    }
    make_stage(dest);
    return 0;
}

#define copy_file t_copy
#define write_file t_write
#define write_whole t_write_whole
#define rename t_rename
#define unlink t_unlink
#define rm_rf t_rm_rf
#define sync t_sync
#define run_cmd t_run_cmd
#define run_script t_run_script
#define run_cmd_capture t_run_cmd_capture
#define remount_system t_remount
#define log_msg t_log
#define ensure_dirs t_none
#define purge_manager_dalvik t_none
#define chown(p, u, g) 0
#define sleep(n) (void)(n)
#define fsync(fd) t_fsync(fd) /* thousands of them, and no real power cut here */
#include "../native/update.c"
#undef copy_file
#undef write_file
#undef write_whole
#undef rename
#undef unlink
#undef rm_rf
#undef sync
#undef sleep

/* ---- the unit ---- */

static void make_stage(const char *stage) {
    static const char *const f[] = {"core/NEMESIS.apk", "core/install-recovery.sh", "core/porter.jar",
                                    "core/porter.out", "core/qb_hook.sh", "core/cacerts/" CA,
                                    "core-packages/a.zip", "scripts/migrate.sh", "scripts/compat.sh", "NEMESIS.data",
                                    "core/nemesis"};
    char p[MAX_PATH], sums[2048] = "", md5[33];
    size_t i, n = 0;
    snprintf(p, sizeof(p), "%s/core/cacerts", stage);
    mkdir_p(p, 0755);
    snprintf(p, sizeof(p), "%s/core-packages", stage);
    mkdir_p(p, 0755);
    snprintf(p, sizeof(p), "%s/scripts", stage);
    mkdir_p(p, 0755);
    for (i = 0; i < sizeof(f) / sizeof(f[0]); i++) {
        snprintf(p, sizeof(p), "%s/%s", stage, f[i]);
        if (strcmp(f[i], "core/nemesis")) put(p, "new");
        else put_bin(p, "NEW");
        md5_file_hex(p, md5);
        n += (size_t)snprintf(sums + n, sizeof(sums) - n, "%s  %s\n", md5, f[i]);
    }
    snprintf(p, sizeof(p), "%s/MD5SUMS", stage);
    put(p, sums);
}

static void old_unit(void) {
    rm_rf(T);
    mkdir_p(CACERTS_DIR, 0755);
    mkdir_p(ENGINE, 0755);
    mkdir_p(UPDATE_DIR, 0755);
    put_bin(BIN_PATH, "OLD");
    put(MANAGER_APK, "old");
    put(INSTALL_RECOVERY, "old");
    put(QB_RUNTIME, "old");
    put(ENGINE "/porter.jar", "old");
    put(ENGINE "/porter.out", "old");
    put(UPDATE_DIR "/last-result", "ok 1 -> 2\n");
    put(CACERTS_DIR "/" CA_BEFORE, "before");
    put(OWNED_CACERTS, CA_BEFORE "\n");
    snprintf(pkg_ver, sizeof(pkg_ver), "99.0");
}

static int core_is(const char *bin, const char *text) {
    return bin_is(BIN_PATH, bin) && has(MANAGER_APK, text) && has(INSTALL_RECOVERY, text) && has(QB_RUNTIME, text) &&
           has(ENGINE "/porter.jar", text) && has(ENGINE "/porter.out", text);
}

static int all_old(void) {
    return core_is("OLD", "old") && !path_exists(CACERTS_DIR "/" CA) && !owned_has(CA);
}

static int all_new(void) {
    return core_is("NEW", "new") && has(CACERTS_DIR "/" CA, "new") && has(NEMESIS_ROOT "/core-package", "new") &&
           has(NEMESIS_ROOT "/migrated", "new");
}

/* A certificate is whole and on record, or not there; the one from before stays. */
static int ca_ok(void) {
    return has(CACERTS_DIR "/" CA_BEFORE, "before") && owned_has(CA_BEFORE) &&
           (!path_exists(CACERTS_DIR "/" CA) || (has(CACERTS_DIR "/" CA, "new") && owned_has(CA)));
}

/* A start that was cut off never loses the count of those before it. */
static int tries_ok(void) {
    return !path_exists(UPDATE_DIR "/finish-tries") || has(UPDATE_DIR "/finish-tries", "1\n");
}

static int clean(void) {
    return !update_cut() && !path_exists(UPDATE_DIR "/finish-tries") && !path_exists(MANAGER_APK ".nemesis-new") &&
           !path_exists(BIN_PATH ".nemesis-new");
}

/* Runs `nemesis update <arg>` as its own process with the power going at step `cut` (0: never). Its exit code. */
static int run(const char *arg, int cut) {
    pid_t pid;
    int st;
    fflush(stdout);
    fflush(stderr);
    if ((pid = fork()) == 0) {
        char *argv[] = {(char *)arg};
        int null = open("/dev/null", O_WRONLY);
        dup2(null, 1);
        dup2(null, 2);
        step_no = 0;
        cut_at = cut;
        _exit(cmd_update(1, argv));
    }
    waitpid(pid, &st, 0);
    return WIFEXITED(st) ? WEXITSTATUS(st) : -1;
}

static int update(int cut) {
    put(T "/u.zip", "zip");
    return run(T "/u.zip", cut);
}

static void check(int ok, const char *what, int a, int b) {
    if (ok) {
        passed++;
        return;
    }
    failed++;
    fprintf(stderr, "FAIL: %s (cut at step %d, then %d)\n", what, a, b);
}

/* Each step of the update, then each step of the start that finishes it. */
static void test_cuts(int rc) {
    const char *end = rc ? "the old version is back" : "the new version is in";
    int a, b, r, changed, steps = 0, second = 0;
    migrate_rc = rc;
    for (a = 1;; a++) {
        old_unit();
        r = update(a);
        if (r != CUT) {
            check(r == (rc ? 10 : 0), "an update nothing cuts off gives its own answer", a, 0);
            check(rc ? all_old() : all_new(), end, a, 0);
            check(clean(), "nothing is left for the next start", a, 0);
            break;
        }
        steps++;
        for (b = 0;; b++) { /* 0: the finishing is not cut off */
            if (b) {
                old_unit();
                update(a);
            }
            changed = bin_is(BIN_PATH, "NEW");
            if (b && !update_cut()) break;
            if (b && run("--finish", b) != CUT) break;
            check(tries_ok(), "the count of tries is whole", a, b);
            r = run("--finish", 0);
            second++;
            if (!changed) {
                check(r == 0 && all_old() && !update_cut(), "an update that changed nothing is dropped", a, b);
            } else if (rc) {
                check(all_old(), end, a, b);
            } else {
                check(r == 0 && all_new(), end, a, b);
            }
            check(clean() && ca_ok(), "no half file, nothing left to finish", a, b);
            check(!has(UPDATE_DIR "/last-result", "unfinished\n"), "it is not called unfinished", a, b);
        }
    }
    printf("migrate.sh rc=%d: %d cuts, %d with the next start\n", rc, steps, second);
    check(steps > 20, "the cuts cover the update", steps, 0);
    migrate_rc = 0;
}

/* What an updater up to 1.17.4 leaves: a stage, a backup without MD5SUMS, the binary in. */
static void cut_by_1174(void) {
    old_unit();
    make_stage(UPDATE_DIR "/stage");
    mkdir_p(UPDATE_DIR "/backup", 0700);
    put_bin(UPDATE_DIR "/backup/nemesis", "OLD");
    put(UPDATE_DIR "/backup/NEMESIS.apk", "old");
    put(UPDATE_DIR "/backup/version", "1.17.4\n");
    put_bin(BIN_PATH, "NEW");
}

#define UNFINISHED(want, what) check(update_unfinished() == (want), what, 0, 0)

static void test_1174(void) {
    cut_by_1174();
    check(run("--finish", 0) == 0 && all_new() && clean(), "an update 1.17.4 started is finished", 0, 0);
    check(has(UPDATE_DIR "/last-result", "ok 1.17.4 -> " NEMESIS_VERSION "\n"), "the result names both versions", 0, 0);
    check(has(T "/reboot", "asked"), "a new Manager asks for a restart", 0, 0);
    check(path_exists(T "/wrapper"), "the wrapper follows once it is finished", 0, 0);

    cut_by_1174();
    put(MANAGER_APK, "new");
    check(run("--finish", 0) == 0 && all_new() && !path_exists(T "/reboot"), "no restart when the Manager was in", 0, 0);

    cut_by_1174();
    migrate_rc = 1;
    check(run("--finish", 0) == 11 && bin_is(BIN_PATH, "NEW") && clean(), "a backup without MD5SUMS does not go back", 0, 0);
    check(has(UPDATE_DIR "/last-result", "unfinished\n") && !path_exists(T "/wrapper"), "and the update may run again", 0, 0);
    migrate_rc = 0;

    cut_by_1174();
    put(UPDATE_DIR "/stage/core/porter.jar", "");
    check(run("--finish", 0) == 0 && has(MANAGER_APK, "old") && clean(), "a damaged stage is not used", 0, 0);
    snprintf(pkg_ver, sizeof(pkg_ver), NEMESIS_VERSION);
    UNFINISHED(1, "the stick and the Manager may offer it again");
    check(update(0) == 0 && all_new(), "then the same version goes in again", 0, 0);
    UNFINISHED(0, "and no longer once it is in");
    check(update(0) == 9, "once it is in, it is up to date", 0, 0);
}

/* An update that stayed unfinished: the new binary, the old rest. */
static void half_unit(void) {
    old_unit();
    put_bin(BIN_PATH, "NEW");
    put(UPDATE_DIR "/last-result", "unfinished\n");
    snprintf(pkg_ver, sizeof(pkg_ver), NEMESIS_VERSION);
}

/* Repairing it fails: the half-done state is back, and it may be tried again, wherever the power went. */
static void test_repair(void) {
    int a, b, r, second = 0;
    half_unit();
    migrate_rc = 1;
    check(update(0) == 10 && core_is("NEW", "old"), "a failed repair puts the half-done state back", 0, 0);
    UNFINISHED(1, "a failed repair may be tried again");
    check(update(0) == 10, "and again", 0, 0);
    snprintf(pkg_ver, sizeof(pkg_ver), "99.0");
    check(update(0) == 10 && update_unfinished(), "a newer version that fails keeps it too", 0, 0);
    snprintf(pkg_ver, sizeof(pkg_ver), NEMESIS_VERSION);
    migrate_rc = 0;
    check(update(0) == 0 && all_new() && !update_unfinished(), "until one succeeds", 0, 0);
    migrate_rc = 1;
    check(run("--force", 0) == 1 && update(0) == 9, "then it is up to date", 0, 0);
    for (a = 1, r = CUT; r == CUT; a++) {
        half_unit();
        migrate_rc = 1;
        if ((r = update(a)) != CUT) break;
        for (b = 0;; b++) {
            if (b) {
                half_unit();
                update(a);
                if (!update_cut() || run("--finish", b) != CUT) break;
            }
            run("--finish", 0);
            second++;
            check(core_is("NEW", "old") && clean(), "the half-done state is back", a, b);
            check(update_unfinished(), "and still called unfinished", a, b);
        }
    }
    printf("failed repair: %d cuts, %d with the next start\n", a - 1, second);
    check(a > 20, "the cuts cover the repair", a, 0);
    migrate_rc = 0;
}

static void test_rest(void) {
    int i;
    old_unit();
    check(run("--finish", 0) == 0 && core_is("OLD", "old"), "nothing to finish", 0, 0);

    cut_by_1174();
    for (i = 0; i < 3; i++) check(run("--finish", 3) == CUT && update_cut(), "cut off again", i, 3);
    check(run("--finish", 0) == 0 && clean() && has(UPDATE_DIR "/last-result", "unfinished\n"), "three tries, then it stops", 3, 0);

    cut_by_1174();
    ro = 1;
    check(run("--finish", 0) == 11 && update_cut(), "/system read-only: the next start tries again", 0, 0);
    ro = 0;
    check(run("--finish", 0) == 0 && all_new(), "and finishes it", 0, 0);

    cut_by_1174(); /* the user is faster than the watchdog */
    snprintf(pkg_ver, sizeof(pkg_ver), NEMESIS_VERSION);
    check(update(0) == 9 && all_new() && clean(), "a new update finishes the one before it first", 0, 0);

    old_unit();
    ro = 1;
    check(update(0) == 10 && core_is("OLD", "old") && clean(), "/system read-only: nothing changed", 0, 0);
    ro = 0;
}

/* The update's check of the unit runs before anything changes. */
static void test_refused(void) {
    old_unit();
    compat_rc = 3;
    check(update(0) == 12 && all_old() && clean(), "a refused unit keeps all it had", 0, 0);
    check(has(T "/ui.error", "This unit is refused."), "its reason, the check's last line, goes to the Manager", 0, 0);
    check(!path_exists(UPDATE_DIR "/stage.new") && !path_exists(UPDATE_DIR "/backup") &&
              has(UPDATE_DIR "/last-result", "ok 1 -> 2\n"),
          "and nothing of the update is left", 0, 0);
    check(!path_exists(NEMESIS_ROOT "/migrated") && !path_exists(T "/reboot"), "migrate.sh never ran", 0, 0);
    half_unit();
    check(update(0) == 12 && core_is("NEW", "old") && update_unfinished(), "nor is an unfinished update touched", 0, 0);
    old_unit();
    compat_rc = 127; /* the check cannot run: migrate.sh still decides */
    migrate_rc = 1;
    check(update(0) == 10 && all_old(), "without the check, migrate.sh refuses as before", 0, 0);
    migrate_rc = 0;
    check(update(0) == 0 && all_new(), "and lets a fine unit through", 0, 0);
    compat_rc = 0;
}

int main(void) {
    test_refused();
    test_cuts(0);
    test_cuts(1);
    test_1174();
    test_repair();
    test_rest();
    rm_rf(T);
    printf("%d passed, %d failed\n", passed, failed);
    return failed ? 1 : 0;
}
