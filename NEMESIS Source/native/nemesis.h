#ifndef NEMESIS_H
#define NEMESIS_H

#include <errno.h>
#include <fcntl.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <sys/types.h>
#include <unistd.h>

#define NEMESIS_VERSION "1.18.1"
#define NEMESIS_ROOT "/data/nemesis"
#define NEMESIS_APPS "/data/nemesis/apps"
#define NEMESIS_TMP "/data/local/tmp/nemesis"
#define NEMESIS_LOGS "/data/nemesis/logs"
#define NEMESIS_LOGFILE "/data/nemesis/nemesis.log"
#define NEMESIS_BINDIR "/data/nemesis/bin"
#define NEMESIS_PATH "/data/nemesis/bin:/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin"
#define PACKAGES_DB "/data/nemesis/packages.db"
#define SERVICES_DB "/data/nemesis/services.db"
/* Held while packages.db or services.db is read, changed and written (db.c). */
#define DB_LOCK "/data/nemesis/db.lock"
#define PIDS_DIR "/data/nemesis/pids"
#define SESSION_DIR "/data/nemesis/usb-session"
/* Live install/uninstall UI, written by hooks via `nemesis ui`, polled by the
 * Manager popup. In SESSION_DIR because that dir is world-rwx, so the app uid
 * can read them on both the USB and in-app paths. */
#define UI_STATUS SESSION_DIR "/ui.status"
#define UI_PROGRESS SESSION_DIR "/ui.progress"
#define UI_ERROR SESSION_DIR "/ui.error"
#define USB0 "/storage/usb0"
#define USB0_MNT "/mnt/media_rw/usb0"
#define LOCKED_ID "usb-handler"
#define MONITOR_ID "nemesis.update-monitor"
/* Holds the boot_id of the boot that already announced Android up. */
#define ANDROID_UP_MARK NEMESIS_ROOT "/android-up"
#define ANDROID_UP_SEC 5
#define MANAGER_EVENTS "com.nemesis.manager/.EventReceiver"
#define BIN_PATH "/system/xbin/nemesis"
#define INSTALL_RECOVERY "/system/etc/install-recovery.sh"
#define QB_RUNTIME "/system/etc/qb_runtime.sh"
#define QB_MARKER "NEMESIS_QB_HOOK"
#define MANAGER_PKG "com.nemesis.manager"
#define MANAGER_DIALOG "com.nemesis.manager/.DialogActivity"
#define MANAGER_MAIN "com.nemesis.manager/.MainActivity"
#define MANAGER_STICK "com.nemesis.manager/.StickService"
#define MANAGER_PKGMGR "com.nemesis.manager/.PackageManagerActivity"
#define MANAGER_APK "/system/app/NEMESIS.apk"
#define CACERTS_DIR "/system/etc/security/cacerts"
#define OWNED_CACERTS "/data/nemesis/owned-cacerts"
#define UPDATE_DIR "/data/nemesis/update"
#define CORE_ID "nemesis.core"
#define WD_PIDFILE "/data/nemesis/watchdog.pid"
#define SM_PIDFILE "/data/nemesis/svcmgr.pid"
#define SU_SOCK_DEV "/dev/nemesis.sock"
#define SU_SOCK_DATA "/data/nemesis/root.sock"
/* The values of each package's settings, a file per package (setting.c). */
#define SETTINGS_DIR NEMESIS_ROOT "/settings"
/* Install queue: <seq>.job/.zip/.out/.hook, read directly by the Manager. */
#define QUEUE_DIR "/data/nemesis/queue"
#define REBOOT_REQ QUEUE_DIR "/reboot.req"
/* Queued zips and the install stage are bulky: they live in storage, the job files and locks do not. */
#define QUEUE_ZIPS NEMESIS_ROOT "/queue-zips"
#define STAGE_DIR NEMESIS_ROOT "/stage"
/* apps, logs and LivePatch's bulk are links into this bind of /oem_data/nemesis (storage.c). */
#define STORAGE_DIR NEMESIS_ROOT "/storage"
#define STORAGE_SRC "/oem_data/nemesis"
/* The Manager's downloads; Portal.java names the same path. */
#define STORAGE_DL STORAGE_DIR "/downloads"

#define MAX_PATH 512
#define MAX_LINE 1024
#define MAX_ID 96
#define MAX_NAME 128
#define MAX_QNAME 192
#define RESTART_LIMIT 5
/* A restarted service that stays up this long is healthy again. */
#define SVC_STABLE_SEC 10
/* A log past this many bytes is rotated in place; the previous content is kept
 * as `<path>.1`, so a log costs at most two files of this size. */
#define LOG_MAX_BYTES (2 * 1024 * 1024)
/* After a failed rotation (for example a full partition), wait this long before
 * trying the copy again. */
#define LOG_RETRY_SEC 30
#define USB_PROMPT_SEC 60
#define META_SHORT_MAX 64
#define META_DETAIL_MAX 256
#define META_LIST_MAX 1024
#define META_VERSION "1.3"
/* Package versions known to break this NEMESIS, in depends= form (id@spec, comma-separated).
 * hmgapi 1.0.99.9 is HMG-API 1.1.0-rc.9. */
#define NEMESIS_BLACKLIST "hmgapi@<=1.0.99.9"
#define BLACKLIST_MSG "Package \"%s\" (%s) is blocked from installing as it is known to cause issues with " \
    "current version of NEMESIS which may render the HU inoperable. Install a newer version of this package to continue."
/* A package's NEMESIS.data; 256 settings take about 40 KB. */
#define META_FILE_MAX 65536
#define FAVICON_MAX (256 * 1024)
#define COMPAT_FULL 0
#define COMPAT_PARTIAL 1
#define COMPAT_NONE 2

typedef struct {
    char section[80];
    char key[80];
    char val[2048];
} ini_kv;

typedef struct {
    ini_kv *items;
    int n, cap;
    char err[96];
} ini_file;

typedef struct {
    char id[MAX_ID];
    char name[MAX_NAME];
    int locked;
    char types[80];
} pkg_rec;

typedef struct {
    char qname[MAX_QNAME];
    char kind[16];
    char path[MAX_PATH];
    char uid[16];
    char mode[16];
} svc_rec;

int log_msg(const char *fmt, ...);
int ensure_dirs(void);
int mkdir_p(const char *path, mode_t mode);
int is_dir(const char *path);
int is_file(const char *path);
int path_exists(const char *path);
int copy_file(const char *src, const char *dst, mode_t mode);
int copy_tree(const char *src, const char *dst);
int rm_rf(const char *path);
void write_protect(const char *path, int on);
int rm_contents(const char *path);
int storage_up(void);
void storage_wipe(void);
int read_file(const char *path, char *buf, size_t cap);
void last_line(const char *path, long from, char *out, size_t cap);
int write_file(const char *path, const char *data, mode_t mode);
int fsync_path(const char *path);
int append_file(const char *path, const char *data);
int log_append(const char *path, const char *data);
int log_bound(const char *path);
int remount_system(int rw);
int run_cmd(const char *cmd);
/* Combined stdout+stderr in out. Returns the process exit status. */
int run_cmd_capture(const char *cmd, char *out, size_t cap);
void purge_manager_dalvik(void);
int run_script(const char *script, const char *cwd, const char *uid_name);
int pid_alive(pid_t pid);
int proc_cmdline_has(pid_t pid, const char *needle);
int write_pidfile(const char *path, pid_t pid);
pid_t read_pidfile(const char *path);
/* 1 if pidfile still refers to this process (start time, or cmdline for old files). */
int pidfile_is(const char *path, const char *needle);
int pidfile_lock(const char *path);
/* Seconds since pid started, or -1. */
long proc_age_sec(pid_t pid);
/* Whole seconds of the monotonic clock: setting the date does not move it. */
long mono_now(void);
long long mono_ms(void);
void rest_ms(long ms);
int usb0_mounted(void);
/* Per-boot random token, 32 hex chars. */
int boot_token(char *out, size_t cap);
int framework_up(void);
int detach_daemon(void);
void daemon_ready(void);
void qname_join(char *out, size_t cap, const char *id, const char *local);
int qname_split(const char *qname, char *id, size_t idcap, char *local, size_t lcap);
void pid_path_for(char *out, size_t cap, const char *qname);

typedef struct {
    char meta_ver[16];
    char id[MAX_ID];
    char name[MAX_NAME];
    char types[80];
    char pkg_ver[32];
    char short_desc[META_SHORT_MAX * 4 + 1];
    char detailed_desc[META_DETAIL_MAX * 4 + 1];
    /* What this version changed, one line like short-desc. Older NEMESIS ignores the key. */
    char changelog[META_SHORT_MAX * 4 + 1];
    char depends[512];
    char os[META_LIST_MAX + 1];
    char models[META_LIST_MAX + 1];
    /* 1.2: image path under the package root. */
    char favicon[160];
} pkg_meta;

/* Fills `ver` with the installed version of `id`; returns 1 when installed. */
typedef int (*meta_lookup_fn)(const char *id, char *ver, size_t cap);

int meta_parse(const ini_file *ini, pkg_meta *m, char *err, size_t ecap);
int meta_list_next(const char **p, char *out, size_t cap);
int meta_list_match(const char *list, const char *value);
int type_has(const char *types, const char *want);
int meta_depends_on(const char *deps, const char *id);
const char *meta_dep_spec(const char *deps, const char *id, char *spec, size_t cap);
const char *meta_conflict_spec(const char *deps, const char *id, char *spec, size_t cap);
int meta_deps_unmet(const pkg_meta *m, meta_lookup_fn lookup, char *reasons, size_t cap);
int meta_too_new(const pkg_meta *m);
int meta_blacklisted(const char *id, const char *ver);
int meta_sys_remount(const char *cmd, int *rw);
void meta_own_mount(char *cmd);
int meta_compat(const pkg_meta *m, const char *os_id, const char *model,
                meta_lookup_fn lookup, char *reasons, size_t cap);
const char *compat_name(int c);
void meta_escape_field(const char *in, char *out, size_t cap);
int meta_pkg_line(const char *line, pkg_rec *p);
int ver_valid(const char *v);
int ver_cmp(const char *a, const char *b);
int dep_spec_match(const char *spec, const char *have);
int dep_split(const char *item, char *id, size_t idcap, char *spec, size_t scap);
int glob_match(const char *pat, const char *s);
int meta_syswrite(const char *text, size_t n, const char *version);
int zip_syswrite(const char *zip, const char *version);

int ini_load(ini_file *ini, const char *path);
int ini_load_mem(ini_file *ini, const char *text);
void ini_free(ini_file *ini);
const char *ini_get(const ini_file *ini, const char *sec, const char *key);
int ini_has_section(const ini_file *ini, const char *sec);

enum { VERIFY_OK = 1, VERIFY_BAD = 2, VERIFY_NONE = 4 };
int verify_rejected(const char *odex, char **out);
int verify_filter(const char *odex, char *list, int what);
void verify_except(char *list, const char *other);
int verify_loaded(const char *odex, const char *jar);
int manifest_uses(const unsigned char *x, size_t len, const char *lib);

int zip_check(const char *zip);
int zip_extract(const char *zip, const char *dest);
int zip_extract_file(const char *zip, const char *member, char *out, size_t cap);
int zip_extract_bin(const char *zip, const char *member, unsigned char *out, size_t cap, size_t *len);

int pkg_list_load(pkg_rec **out, int *n);
int pkg_find(const char *id, pkg_rec *out);
int pkg_save_all(pkg_rec *list, int n);
int pkg_upsert(const pkg_rec *p);
int pkg_remove(const char *id);
void pkg_logs_sweep(void);
size_t pkg_apks(const char *id, char *out, size_t cap);
void pkg_android_apps(char *out, size_t cap);
int app_listed(const char *apkid);
int pkg_app_is(unsigned long uid, const char *id);
long modem_tick(void);
int svc_list_load(svc_rec **out, int *n);
int svc_save_all(svc_rec *list, int n);
int svc_remove_prefix(const char *id);

/* db.c */
int db_lock(const char *lock_path);
void db_unlock(int fd);
int db_write(const char *path, const char *text);
int write_whole(const char *path, const char *text, mode_t mode);
int set_mode(const char *path, mode_t mode);
int svc_list_put(svc_rec **list, int n, const char *id, const svc_rec *add, int nadd);

int cmd_install(int argc, char **argv);
int cmd_uninstall(int argc, char **argv);
int cmd_restore(const char *id);
int cmd_ui(int argc, char **argv);
void ui_reset(void);
int ui_put(const char *path, const char *line);
void ui_say(const char *line);
void ui_fix(const char *line);
int cmd_wipe(int argc, char **argv);
int cmd_pkg_info(const char *arg);
int cmd_compat(const char *arg);
int cmd_pkg_list(void);
int cmd_pkg_launch(const char *id);
int seed_core_packages(void);
int load_zip_meta(const char *zip, ini_file *ini, pkg_meta *m);
int pkg_compat(const pkg_meta *m, char *reasons, size_t cap);
int package_root(const char *stage, char *out, size_t cap);
int replace_keep_attrs(const char *src, const char *dst);
int qb_rewrite(const char *hook);
void stop_daemons(void);
int cmd_update(int argc, char **argv);
int cmd_usb_install(int argc, char **argv); /* USB first-install bootstrap (install.c) */
/* For the USB handler: its start, and 1 when zip is the stick package the USB installer has just installed. */
void usb_installed_start(void);
int usb_installed_stick(const char *zip);
/* 1: a power cut stopped a NEMESIS update; `nemesis update --finish` sees to it. */
int update_cut(void);
/* 1: the last update left a mix that could be neither finished nor put back; the same version may go in again. */
int update_unfinished(void);
const char *update_refusal(void);
int cacerts_install(const char *dir);
int cmd_cacerts_install(const char *dir);
int cmd_usb_info(int list);
int cmd_compat_check(int argc, char **argv);
int cmd_compat_batch(int argc, char **argv);
int cmd_blacklist(int argc, char **argv);
int cmd_conflicts(int argc, char **argv);
int cacerts_remove_owned(const char *only);
void md5_file_hex(const char *path, char out[33]);
void md5_str_hex(const char *s, char out[33]);

int cmd_service(int argc, char **argv);
int cmd_watchdog(void);
int cmd_livepatch(int argc, char **argv);
int cmd_storage(int argc, char **argv);
void lp_outputs(void (*each)(const char *path, const char *const *ids, int n));
int cmd_health(void);
void svc_health_print(void);
int cmd_boot_apply(int test);
int lp_waits(void);
int lp_uses(const char *id);
void lp_boot_ok(void);
void lp_boot_asked(void);
int lp_wrapper_install(void);
void lp_wrapper_first_start(void);
int lp_any_bound(void);
int system_server_running(void);
int stock_app_process(const char *path);
int lp_wrapper_remove(void);
int lp_check(const ini_file *ini, const char *id);
#define LP_AGAIN 2 /* lp_prepare: an uninstall came in behind this one that takes steps off it: take it along, call again */
#define LP_UNSURE 3 /* lp_prepare: all of it is built, but uses factory code that differs here: the user decides (lp_try) */
int lp_prepare(const char *id, const ini_file *ini, const char *name, const char *version, const char *stage);
void lp_try(const char *id, int accept);
int lp_commit(const char *id);
void lp_swap_flush(void);
void lp_finish_remove(const char *id);
int lp_is_off(const char *id);
int lp_discard(const char *id);
int lp_job_wait(int sec);
/* LivePatch's notes for the queue, a package id per line. damaged: an output of it is (boot-apply). missing: an
 * uninstall had no room to build a file that it changes too. */
#define LP_DAMAGED NEMESIS_ROOT "/livepatch/damaged"
#define LP_MISSING NEMESIS_ROOT "/livepatch/missing"
#define LP_NOTES_LOCK NEMESIS_ROOT "/livepatch/notes.lock" /* from reading a note to writing or removing it */
void lp_hook_watch(const char *hook, int after);
void lp_step_aside(const char *why);
void lp_step_back(const char *why);
int lp_aside_active(void);
void lp_restart_list(const char *svcs);
int lp_props_check(const ini_file *ini, const char *id);
int cmd_prop(int argc, char **argv);
void lp_props_remove(const char *id);
int lp_props_install(const ini_file *ini, const char *id);
void lp_props_boot(void);
int cmd_svcmgr(void);
int svc_start(const char *qname);
int svc_start_ex(const char *qname, int manual);
void svc_forget(const char *qname);
void svc_installing(const char *qname);
int svc_stop(const char *qname);
int svc_status(const char *qname);
void svc_restart_running(const char *id);

int settings_check(const ini_file *ini, char *err, size_t ecap);
int settings_sync(const char *id, const ini_file *ini);
void settings_begin(const char *id);
void settings_drop(const char *id);
int settings_any(const char *id);
int settings_watch(const char *id);
int cmd_setting(int argc, char **argv);

int cmd_root(int argc, char **argv);
int cmd_remount(int argc, char **argv);
int cmd_log(int argc, char **argv);
int cmd_usb_handler(void);
int spawn_am(char *const argv[]);
void add_es(char **argv, int *n, const char *key, const char *val);

/* wake.c */
void wake_mounts(void);
void wake_dir(const char *dir);
void wake_child(void);
void wake_fd(int fd);
void wake_unsure(const char *why);
int wake_sure(void);
int wake_wait(long ms);

int cmd_queue(int argc, char **argv);
int cmd_reboot(int argc, char **argv);
/* Takes the job tunnel for this process unless it already runs inside a job. */
void job_guard(const char *tag);
void queue_hold(int on);
void real_reboot(const char *val);
void reboot_req_clear(void);
int drain_reboot(void);
void queue_scan_boot(void);
int queue_running(const char *id);
int queue_has(const char *id);
int queue_uninstalling(const char *id);
int queue_behind(int seq, char *id, size_t cap);
int queue_take(int seq, const char *id);
void queue_give_back(int seq);
void queue_taken_done(int seq, int with);
int queue_installed(const char *action, const char *id);

/* The uninstall job at work (pkg.c), for lp_prepare. */
const char *uninstall_with(int i);
int uninstall_joined(void);
int uninstall_waits(const char *id);

int cmd_ota_block(int argc, char **argv);
int cmd_selinux(int argc, char **argv);
int cmd_adb(int argc, char **argv);
void host_state_restore(void);
void host_state_boot_apply(void);
void host_state_android_up(void);

int become_root(void);
int su_listen(int fds[2]);
void su_serve(const int fds[2], int nfds);
int su_client_main(int argc, char **argv);
void caller_note(pid_t pid);
int su_ping(void);
int su_ping_tries(int tries);

#endif
