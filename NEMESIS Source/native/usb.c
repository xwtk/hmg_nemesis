#include "nemesis.h"

#include <dirent.h>
#include <signal.h>
#include <string.h>
#include <sys/mount.h>
#include <sys/stat.h>
#include <sys/system_properties.h>
#include <sys/wait.h>

int cmd_remount(int argc, char **argv) {
    int rw = 1, bypass = 0, i;
    for (i = 0; i < argc; i++) {
        if (!strcmp(argv[i], "ro") || !strcmp(argv[i], "readonly")) rw = 0;
        else if (!strcmp(argv[i], "rw") || !strcmp(argv[i], "readwrite")) rw = 1;
        else if (!strcmp(argv[i], "--bypass-livepatch")) bypass = 1;
        else {
            fprintf(stderr, "usage: nemesis remount [rw|ro] [--bypass-livepatch]\n");
            return 1;
        }
    }
    /* A writer that asks for it gets the real directories under LivePatch's read-only farms. Any `ro`
     * puts them back (nothing to do when none stepped aside), so a plain `ro` can't leave them down. */
    if (rw && bypass) lp_step_aside("nemesis remount rw --bypass-livepatch");
    /* A pre-1.2 package's hook (pkg.c run_hook_script) gets the real dirs too, and its hook end rebuilds the farms. */
    else if (rw && getenv("NEMESIS_LEGACY_HOOK")) lp_step_aside("a pre-1.2 package hook");
    if (!rw) lp_step_back("nemesis remount ro");
    if (remount_system(rw) != 0) {
        fprintf(stderr, "remount /system %s failed\n", rw ? "rw" : "ro");
        return 1;
    }
    printf("remount /system %s ok\n", rw ? "rw" : "ro");
    fflush(stdout);
    return 0;
}

/* The words joined with spaces, whatever their length; NULL when there is no memory for them. */
static char *join_words(int argc, char **argv) {
    size_t n = 1;
    int i;
    char *s, *p;
    for (i = 0; i < argc; i++) n += strlen(argv[i]) + 1;
    if (!(s = p = malloc(n))) return NULL;
    for (i = 0; i < argc; i++) {
        size_t L = strlen(argv[i]);
        if (i) *p++ = ' ';
        memcpy(p, argv[i], L);
        p += L;
    }
    *p = 0;
    return s;
}

int cmd_root(int argc, char **argv) {
    uid_t uid = 0;
    gid_t gid = 0;
    int i, have_c = 0;
    char *cmd = NULL;
    for (i = 0; i < argc; i++) {
        if (!strcmp(argv[i], "-c") && i + 1 < argc) {
            have_c = 1;
            cmd = join_words(argc - i - 1, argv + i + 1);
            break;
        }
        if (!strcmp(argv[i], "--system")) {
            uid = 1000;
            gid = 1000;
            continue;
        }
        if (argv[i][0] >= '0' && argv[i][0] <= '9' && !strchr(argv[i], '/')) {
            uid = (uid_t)atoi(argv[i]);
            gid = uid;
            continue;
        }
        if (!have_c) {
            have_c = 1;
            cmd = join_words(argc - i, argv + i);
            break;
        }
    }
    if (have_c && !cmd) {
        fprintf(stderr, "nemesis: no memory for the command\n");
        return 1;
    }
    if (uid == 0 && have_c && cmd[0]) {
        int rw = 1;
        if (meta_sys_remount(cmd, &rw)) {
            if (rw && getenv("NEMESIS_LEGACY_HOOK")) lp_step_aside("a pre-1.2 package hook");
            if (!rw) lp_step_back("root -c mount -o remount,ro");
            return remount_system(rw) == 0 ? 0 : 1;
        }
        meta_own_mount(cmd);
    }
    if (setgid(gid) != 0 || setuid(uid) != 0) {
        fprintf(stderr, "nemesis: cannot switch to uid %d\n", (int)uid);
        return 1;
    }
    setenv("PATH", NEMESIS_PATH, 1);
    if (have_c && cmd[0]) {
        execl("/system/bin/sh", "sh", "-c", cmd, (char *)NULL);
        /* E2BIG: longer than the kernel takes in one argument (128 KB) */
        fprintf(stderr, "nemesis: cannot run the command: %s\n", strerror(errno));
        return 127;
    }
    execl("/system/bin/sh", "sh", (char *)NULL);
    return 127;
}

/* The last 128 KB: a whole large log takes the Manager a long time to show. */
static void print_tail(FILE *f) {
    char buf[4096];
    long skip = 0;
    size_t n;
    if (fseek(f, 0, SEEK_END) == 0) {
        long sz = ftell(f);
        if (sz > 128 * 1024) skip = sz - 128 * 1024;
        fseek(f, skip, SEEK_SET);
    }
    if (skip) printf("… (truncated)\n");
    while ((n = fread(buf, 1, sizeof(buf), f)) > 0) fwrite(buf, 1, n, stdout);
    fflush(stdout);
}

int cmd_log(int argc, char **argv) {
    if (argc < 1) {
        fprintf(stderr, "usage: nemesis log dump|logcat|dmesg|service ...\n");
        return 1;
    }
    if (!strcmp(argv[0], "dump")) {
        char path[MAX_PATH];
        FILE *f;
        snprintf(path, sizeof(path), "%s", NEMESIS_LOGFILE);
        f = fopen(path, "r");
        if (!f) {
            snprintf(path, sizeof(path), "%s/nemesis.log", NEMESIS_TMP);
            f = fopen(path, "r");
        }
        if (!f) {
            printf("(no log yet)\n");
            fflush(stdout);
            return 0;
        }
        print_tail(f);
        fclose(f);
        return 0;
    }
    if (!strcmp(argv[0], "logcat")) {
        char *nargs[32];
        int i, n = 0;
        nargs[n++] = (char *)"logcat";
        for (i = 1; i < argc && n < 31; i++) nargs[n++] = argv[i];
        nargs[n] = NULL;
        execv("/system/bin/logcat", nargs);
        return 127;
    }
    if (!strcmp(argv[0], "dmesg")) {
        char *nargs[32];
        int i, n = 0;
        nargs[n++] = (char *)"dmesg";
        for (i = 1; i < argc && n < 31; i++) nargs[n++] = argv[i];
        nargs[n] = NULL;
        execv("/system/bin/dmesg", nargs);
        execv("/system/bin/toolbox", nargs);
        return 127;
    }
    if (!strcmp(argv[0], "service")) {
        char path[MAX_PATH];
        FILE *f;
        if (argc < 2) {
            fprintf(stderr, "usage: nemesis log service <package-id>/<name>\n");
            return 1;
        }
        {
            char id[MAX_ID], local[MAX_NAME];
            qname_split(argv[1], id, sizeof(id), local, sizeof(local));
            snprintf(path, sizeof(path), "%s/%s/%s.log", NEMESIS_LOGS, id, local);
        }
        f = fopen(path, "r");
        if (!f) return 0;
        print_tail(f);
        fclose(f);
        return 0;
    }
    fprintf(stderr, "unknown log source %s\n", argv[0]);
    return 1;
}

/* ---- Whether Android is there ----
 * sys.boot_completed alone does not say: NEMESIS clears it for every APK install (pm_install_apk) while Android is up, and
 * it stays 1 when Android goes down after it was up. */

/* 0: none. When /proc cannot be read, 1, as if it ran. */
static pid_t system_server_pid(void) {
    DIR *d = opendir("/proc");
    struct dirent *de;
    pid_t pid, found = 0;
    if (!d) return 1;
    while (!found && (de = readdir(d)))
        if ((pid = (pid_t)atoi(de->d_name)) > 0 && proc_cmdline_has(pid, "system_server")) found = pid;
    closedir(d);
    return found;
}

int system_server_running(void) {
    return system_server_pid() != 0;
}

static struct {
    pid_t server;    /* of the Android that is up, 0 = none is */
    int went;        /* one was up, and went down */
    long down_since; /* mono_now(), 0 = it is up */
} android;

/* An Android that starts again is up once its boot animation has ended, or after this long at the latest. */
#define RESTART_SEC 90

static int restarting(pid_t server) {
    char anim[PROP_VALUE_MAX] = "";
    return __system_property_get("service.bootanim.exit", anim) > 0 && anim[0] == '0' && proc_age_sec(server) < RESTART_SEC;
}

static int android_up(void) {
    if (android.server && proc_cmdline_has(android.server, "system_server")) return 1;
    if (android.server) {
        log_msg("usb: Android went down");
        android.went = 1;
    }
    android.server = framework_up() ? system_server_pid() : 0;
    if (android.went && android.server && restarting(android.server)) android.server = 0;
    if (android.server) android.down_since = 0;
    else if (!android.down_since) android.down_since = mono_now();
    return android.server != 0;
}

/* HU 260507 healthy boot: handler at 2.8 s, system_server at 6.2 s; the odexed bootclasspath means
 * zygote never compiles first, so system_server is up within seconds or not at all. ~6x margin. */
#define GONE_SEC 20

/* What to make of an android_up() that says no: it is not on its way up either. */
static int android_gone(void) {
    return mono_now() - android.down_since >= GONE_SEC && !system_server_running();
}

/* This drive is handled without Android, as its NEMESIS.emergency asks for: nobody is asked or told. */
static int recovery;

/* No shell reads what `am` gets (its script passes "$@" on), so a name may have any other character. */
static void sanitize_extra(char *s) {
    char *p;
    if (!s) return;
    for (p = s; *p; p++)
        if ((unsigned char)*p < 32) *p = '_';
}

/* Bound wait: never stall USB Handler on a wedged Activity Manager. */
int spawn_am(char *const argv[]) {
    pid_t pid = fork();
    int st;
    if (pid < 0) return -1;
    if (pid == 0) {
        alarm(8);
        execv("/system/bin/am", argv);
        _exit(127);
    }
    waitpid(pid, &st, 0);
    return 0;
}

void add_es(char **argv, int *n, const char *key, const char *val) {
    if (!val || !val[0]) return;
    argv[(*n)++] = (char *)"--es";
    argv[(*n)++] = (char *)key;
    argv[(*n)++] = (char *)val;
}

static int spawn_manager(void) {
    char *argv[8];
    int n = 0;
    argv[n++] = (char *)"am";
    argv[n++] = (char *)"start";
    argv[n++] = (char *)"-n";
    argv[n++] = (char *)MANAGER_MAIN;
    argv[n++] = (char *)"-f";
    argv[n++] = (char *)"0x10000000"; /* FLAG_ACTIVITY_NEW_TASK */
    argv[n++] = NULL;
    return spawn_am(argv);
}

#define REPLY SESSION_DIR "/reply" /* the popup's answer */

/* ver and have: the drive's version and the installed one, for an installed package's question; else NULL. */
static int am_dialog(const char *mode, const char *path, const char *id, const char *name,
                     const char *ver, const char *have) {
    char m[64], pth[MAX_PATH], pidv[MAX_ID], nm[MAX_NAME], v[32], h[32];
    char *argv[32];
    int n = 0;
    snprintf(m, sizeof(m), "%s", mode ? mode : "");
    snprintf(pth, sizeof(pth), "%s", path ? path : "");
    snprintf(pidv, sizeof(pidv), "%s", id ? id : "");
    snprintf(nm, sizeof(nm), "%s", name ? name : "");
    snprintf(v, sizeof(v), "%s", ver ? ver : "");
    snprintf(h, sizeof(h), "%s", have ? have : "");
    sanitize_extra(m);
    sanitize_extra(pth);
    sanitize_extra(pidv);
    sanitize_extra(nm);
    sanitize_extra(v);
    sanitize_extra(h);
    log_msg("usb prompt %s", m);
    chmod(SESSION_DIR, 0777);
    unlink(REPLY);
    argv[n++] = (char *)"am";
    argv[n++] = (char *)"start";
    argv[n++] = (char *)"-n";
    argv[n++] = (char *)MANAGER_DIALOG;
    add_es(argv, &n, "nemesis_mode", m);
    add_es(argv, &n, "nemesis_path", pth);
    add_es(argv, &n, "nemesis_id", pidv);
    add_es(argv, &n, "nemesis_name", nm);
    add_es(argv, &n, "nemesis_version", v);
    add_es(argv, &n, "nemesis_installed", h);
    add_es(argv, &n, "session_dir", SESSION_DIR);
    argv[n++] = NULL;
    return spawn_am(argv);
}

/* The handler sleeps until something is told (wake.c). Under that lies a look at the drive every USB_LOOK_MS while it waits
 * for what nothing tells of, or for an answer in the first minute, and every USB_REST_MS otherwise, in case something was not
 * told. */
#define USB_LOOK_MS 1000
#define USB_REST_MS 10000
/* The least time between two looks: a drive that is written to all the time gets USB_QUICK_MAX quick ones, then one every
 * USB_LOOK_MS. */
#define USB_QUICK_MS 200
#define USB_QUICK_MAX 10
#define REPLY_REST_MS 100 /* usb-session also holds a running job's progress */

static int rel_ok(const char *rel) {
    const char *p;
    if (!rel || !*rel) return 0;
    if (rel[0] == '/' || rel[0] == '\\') return 0;
    if (strstr(rel, "..")) return 0;
    for (p = rel; *p; p++) {
        if (*p == ';' || *p == '|' || *p == '&' || *p == '`' || *p == '$' ||
            *p == '\'' || *p == '"' || *p == '\n' || *p == '\r' ||
            *p == '(' || *p == ')' || *p == '<' || *p == '>')
            return 0;
    }
    return 1;
}

static void log_handled(const char *type, const char *rel, const char *reply) {
    char line[MAX_LINE];
    log_msg("usb-handler handled insertion result=%s", reply ? reply : "");
    snprintf(line, sizeof(line), "handled type=%s path=%s reply=%s\n",
             type ? type : "", rel ? rel : "", reply ? reply : "");
    mkdir_p(NEMESIS_LOGS, 0755);
    log_append(NEMESIS_LOGS "/usb-session.log", line);
}

/* ---- Which drive it is ---- */

typedef struct {
    int first; /* seen at USB0_MNT */
    unsigned long long dev;
    unsigned long long ino;
    unsigned long long size;
    unsigned long mtime;
} usb_ident;

/* The descriptor. The car mounts a stick at USB0_MNT and shows the same files at USB0 a moment later, as another
 * device with other inodes: looked at where it was first, it stays the same one. FAT has no inode numbers: the kernel
 * makes one up at each mount, which tells the same stick put in again, and another if it had to forget the file for
 * lack of memory. It does not forget one that is watched. */
static int usb_ident_of(usb_ident *id) {
    const char *at = USB0_MNT "/NEMESIS.data";
    struct stat st;
    id->first = is_file(at);
    if (!id->first) at = USB0 "/NEMESIS.data";
    wake_dir(at);
    if (stat(at, &st) != 0) return -1;
    id->dev = (unsigned long long)st.st_dev;
    id->ino = (unsigned long long)st.st_ino;
    id->size = (unsigned long long)st.st_size;
    id->mtime = (unsigned long)st.st_mtime;
    return 0;
}

/* Whether cur is the stick of last. With only one of them seen at USB0_MNT it is: on its way in or out. */
static int usb_same(const usb_ident *cur, usb_ident *last) {
    if (cur->first != last->first) {
        if (cur->first) *last = *cur;
        return 1;
    }
    return cur->dev == last->dev && cur->ino == last->ino && cur->size == last->size && cur->mtime == last->mtime;
}

/* This insertion, all zero once the drive or its descriptor is gone. */
static struct {
    int handled;
    int again;      /* it has to be asked about once more */
    int have_ident; /* last is the descriptor that was asked about */
    usb_ident last;
    int waiting; /* for Android, and the log says so */
    long long first_raw; /* when it was first seen only at USB0_MNT */
    long long first_no_type;
} seen;

/* Another descriptor is on the drive than the one that was looked at, or none. */
static int drive_changed(void) {
    usb_ident cur;
    return seen.have_ident && (usb_ident_of(&cur) != 0 || !usb_same(&cur, &seen.last));
}

/* The answer to the popup, or -1 and in out why there is none. A question stays on the screen until it is answered, so it is
 * waited for that long; a note is left after USB_PROMPT_SEC. */
static int wait_reply(char *out, size_t cap, int question) {
    long long end = mono_ms() + USB_PROMPT_SEC * 1000;
    const char *why = NULL;
    while (!why) {
        long left = (long)(end - mono_ms());
        long ms = left > 0 && left < USB_LOOK_MS ? left : left > 0 || !wake_sure() ? USB_LOOK_MS : USB_REST_MS;
        wake_dir(SESSION_DIR);
        if (!usb0_mounted()) why = "unmount";
        /* Empty: the writer has created the file but not filled it yet. */
        else if (is_file(REPLY) && read_file(REPLY, out, cap) > 0) {
            if (!question || strncmp(out, "ok", 2)) return 0;
            unlink(REPLY); /* a note's OK: the one before this question */
        } else if (drive_changed()) why = "changed";
        else if (!android_up()) why = "android down";
        else if (left <= 0 && !question) why = "timeout";
        else if (wake_wait(ms)) rest_ms(REPLY_REST_MS);
    }
    snprintf(out, cap, "%s", why);
    log_msg("usb prompt: no answer (%s)", why);
    /* The question is gone from the screen, or it is not about what is on the drive now. */
    seen.again = question || !strcmp(why, "changed");
    return -1;
}

/* The Manager's Yes/No; in recovery it is a yes. */
static int usb_ask(const char *mode, const char *path, const char *id, const char *name,
                   const char *ver, const char *have, char *reply, size_t cap) {
    int early;
    if (recovery) {
        snprintf(reply, cap, "recovery");
        log_msg("android down; auto-confirm %s", mode);
        return 1;
    }
    /* Nobody has read it before `am` has ended: a yes or no by then is for the popup before it, and may have closed this
     * one. So it is asked again. The Manager's word that it shows the drive itself counts at once. */
    do {
        am_dialog(mode, path, id, name, ver, have);
        early = read_file(REPLY, reply, cap) > 0 && (!strncmp(reply, "yes", 3) || !strncmp(reply, "no", 2));
    } while (early);
    return wait_reply(reply, cap, 1) == 0 && !strncmp(reply, "yes", 3);
}

static int usb_confirm(const char *mode, const char *path, const char *id,
                       const char *name, char *reply, size_t cap) {
    return usb_ask(mode, path, id, name, NULL, NULL, reply, cap);
}

static void usb_notify(const char *mode, const char *path, const char *id,
                       const char *name, char *reply, size_t cap) {
    if (recovery) {
        snprintf(reply, cap, "skip-ui");
        log_msg("android down; skip UI %s", mode);
        return;
    }
    am_dialog(mode, path, id, name, NULL, NULL);
    wait_reply(reply, cap, 0);
}

/* The HU has one USB port. */
static const char *usb_roots[] = {USB0, USB0_MNT};
#define N_USB_ROOTS 2

static int usb_meta_path(char *out, size_t cap) {
    int i;
    for (i = 0; i < N_USB_ROOTS; i++) {
        snprintf(out, cap, "%s/NEMESIS.data", usb_roots[i]);
        if (is_file(out)) return 0;
    }
    return -1;
}

static const char *usb_root_for(const char *meta) {
    int i;
    if (!meta) return USB0;
    for (i = 0; i < N_USB_ROOTS; i++) {
        size_t n = strlen(usb_roots[i]);
        if (!strncmp(meta, usb_roots[i], n) && meta[n] == '/') return usb_roots[i];
    }
    return USB0;
}

/* Flag file on the stick root: lets the handler act while Android is down. */
static int usb_emergency(const char *root) {
    char path[MAX_PATH];
    snprintf(path, sizeof(path), "%s/NEMESIS.emergency", root);
    return is_file(path);
}

static void do_execute(const char *full, const char *root) {
    int rc = run_script(full, root, "root");
    char nreply[128], extra[64];
    seen.have_ident = usb_ident_of(&seen.last) == 0; /* it may write to its own drive */
    log_msg("execute %s rc=%d", full, rc);
    snprintf(extra, sizeof(extra), "%d", rc);
    usb_notify(rc == 0 ? "result_ok" : "result_fail", full, extra, extra, nreply, sizeof(nreply));
}

static void do_install(const char *full, char *reply, size_t cap) {
    char info_id[MAX_ID] = "", info_name[MAX_NAME] = "", info_ver[32] = "";
    char nreply[128], meta_ver[16] = "";
    pkg_rec rec;
    int inst, locked = 0;
    ini_file zini;
    char text[META_FILE_MAX + 2];
    memset(&zini, 0, sizeof(zini));
    if (zip_extract_file(full, "NEMESIS.data", text, sizeof(text)) == 0 && ini_load_mem(&zini, text) == 0) {
        const char *v = ini_get(&zini, "nemesis", "id");
        const char *n = ini_get(&zini, "nemesis", "name");
        snprintf(info_id, sizeof(info_id), "%s", v ? v : "");
        snprintf(info_name, sizeof(info_name), "%s", n ? n : info_id);
        v = ini_get(&zini, "nemesis", "package-version");
        snprintf(info_ver, sizeof(info_ver), "%s", v ? v : "");
        v = ini_get(&zini, "nemesis", "version");
        snprintf(meta_ver, sizeof(meta_ver), "%s", v ? v : "");
        ini_free(&zini);
    }
    /* The Manager's install_blocked popup says why; install refuses it anyway (exit 27). */
    if (info_id[0] && !recovery && meta_blacklisted(info_id, info_ver)) {
        log_msg("usb install %s %s: blacklisted", info_id, info_ver);
        usb_notify("install_blocked", full, info_id, info_name, reply, cap);
        return;
    }
    inst = info_id[0] && pkg_find(info_id, &rec) == 0;
    if (inst) locked = rec.locked;
    if (inst && locked) {
        usb_notify("forbidden", full, info_id, info_name, reply, cap);
        return;
    }
    /* One that needs a newer NEMESIS would only be refused (exit 24): that popup says so too. */
    if (!recovery && ver_cmp(meta_ver, META_VERSION) > 0) {
        log_msg("usb install %s: needs a newer NEMESIS (version=%s)", info_id, meta_ver);
        usb_notify("install_blocked", full, info_id, info_name, reply, cap);
        return;
    }
    /* Android is down: no dialog, keep the recovery update. */
    if (inst && recovery) {
        char cmd[MAX_PATH + 64];
        int rc;
        snprintf(cmd, sizeof(cmd), "%s install --update --force '%s'", BIN_PATH, full);
        rc = run_cmd(cmd);
        if (reply && cap) snprintf(reply, cap, "recovery");
        usb_notify(rc == 0 ? "result_ok" : "result_fail", full, info_id, info_name,
                   nreply, sizeof(nreply));
        return;
    }
    /* Installed, Android up: replace in place, so packages depending on this one stay valid. The question
     * names both versions, as the drive's may be older. */
    if (inst) {
        char have[32] = "", path[MAX_PATH];
        ini_file iini;
        snprintf(path, sizeof(path), "%s/%s/NEMESIS.data", NEMESIS_APPS, info_id);
        if (ini_load(&iini, path) == 0) {
            const char *v = ini_get(&iini, "nemesis", "package-version");
            snprintf(have, sizeof(have), "%s", v ? v : "");
        }
        ini_free(&iini);
        if (!usb_ask("confirm_reinstall", full, info_id, info_name, info_ver, have, reply, cap)) return;
    } else if (!usb_confirm("confirm_install", full, info_id, info_name, reply, cap)) {
        return;
    }
    if (zip_syswrite(full, meta_ver) &&
        !usb_confirm("confirm_syswrite", full, info_id, info_name, reply, cap))
        return;
    /* Copied into the queue, so the stick may come out; Package Manager shows
     * the progress, the risk prompt and any block reason. */
    {
        char cmd[MAX_PATH + 64], out[256], idv[MAX_ID];
        char *argv[16];
        int n = 0, rc;
        snprintf(cmd, sizeof(cmd), "%s queue add '%s'", BIN_PATH, full);
        rc = run_cmd_capture(cmd, out, sizeof(out));
        log_msg("usb install %s: queue rc=%d %s", info_id, rc, out);
        if (rc != 0) {
            usb_notify("result_fail", full, info_id, info_name, nreply, sizeof(nreply));
            return;
        }
        snprintf(idv, sizeof(idv), "%s", info_id);
        sanitize_extra(idv);
        argv[n++] = (char *)"am";
        argv[n++] = (char *)"start";
        argv[n++] = (char *)"-n";
        argv[n++] = (char *)MANAGER_PKGMGR;
        argv[n++] = (char *)"-f";
        argv[n++] = (char *)"0x10000000";
        add_es(argv, &n, "focus_id", idv);
        argv[n++] = NULL;
        spawn_am(argv);
    }
}

/* type=update: a NEMESIS core update zip. Runs before any other type.
 * Same or older than the running core: report, do not prompt (the same is fine after an unfinished one). */
static void do_update(const char *full, char *reply, size_t cap) {
    ini_file zi;
    pkg_meta m;
    char cmd[MAX_PATH + 64], nreply[128];
    int rc, newer;
    if (load_zip_meta(full, &zi, &m) != 0) {
        usb_notify("invalid", full, "", "", reply, cap);
        return;
    }
    ini_free(&zi);
    if (strcmp(m.id, CORE_ID) || !m.pkg_ver[0]) {
        log_msg("usb update: %s is not a NEMESIS update", full);
        usb_notify("invalid", full, "", "", reply, cap);
        return;
    }
    newer = ver_cmp(m.pkg_ver, NEMESIS_VERSION);
    /* The stick the USB installer has just installed this NEMESIS from: its own screen has said so. */
    if (newer == 0 && !update_unfinished() && usb_installed_stick(full)) {
        log_msg("usb update: %s was installed from this stick; nothing to report", m.pkg_ver);
        snprintf(reply, cap, "installed");
        return;
    }
    if (newer < 0 || (newer == 0 && !update_unfinished())) {
        log_msg("usb update: %s is not newer than %s", m.pkg_ver, NEMESIS_VERSION);
        usb_notify("up_to_date", full, CORE_ID, NEMESIS_VERSION, reply, cap);
        if (recovery) snprintf(reply, cap, "up-to-date");
        return;
    }
    if (!usb_confirm("confirm_update", full, CORE_ID, m.pkg_ver, reply, cap)) return;
    log_msg("usb update: installing %s", m.pkg_ver);
    snprintf(cmd, sizeof(cmd), "%s update '%s'", BIN_PATH, full);
    rc = run_cmd(cmd);
    if (rc == 20 && !recovery) {
        char rreply[128];
        if (!usb_confirm("confirm_risk", full, CORE_ID, m.pkg_ver, rreply, sizeof(rreply))) {
            log_msg("usb update: compatibility risk not accepted (%s)", rreply);
            return;
        }
        snprintf(cmd, sizeof(cmd), "%s update --accept-risk '%s'", BIN_PATH, full);
        rc = run_cmd(cmd);
    }
    /* On success the unit is rebooting by now. */
    log_msg("usb update: rc=%d", rc);
    usb_notify(rc == 0 ? "result_ok" : "result_fail", full, CORE_ID, m.pkg_ver, nreply, sizeof(nreply));
}

/* type=list: the Manager looks at what the stick holds (usb-info) and asks about it. */
static void do_list(const char *meta, char *reply, size_t cap) {
    char *argv[] = {(char *)"am", (char *)"startservice", (char *)"-n", (char *)MANAGER_STICK, NULL};
    spawn_am(argv);
    snprintf(reply, cap, "manager");
    log_msg("usb list: the Manager looks at %s", meta);
}

/* usb-info: what the Manager needs to know about the stick, key=value.
 * --list prints the descriptor itself. */
int cmd_usb_info(int list) {
    char meta[MAX_PATH];
    ini_file ini;
    const char *type, *rel, *root;
    if (!usb0_mounted() || usb_meta_path(meta, sizeof(meta)) != 0) {
        printf("mounted=%d\n", usb0_mounted() ? 1 : 0);
        fflush(stdout);
        return 1;
    }
    root = usb_root_for(meta);
    if (list) {
        char buf[4096];
        size_t n;
        FILE *f = fopen(meta, "r");
        if (!f) return 1;
        while ((n = fread(buf, 1, sizeof(buf), f)) > 0) fwrite(buf, 1, n, stdout);
        fclose(f);
        fflush(stdout);
        return 0;
    }
    printf("mounted=1\nmeta=%s\nroot=%s\n", meta, root);
    if (ini_load(&ini, meta) != 0) {
        fflush(stdout);
        return 1;
    }
    type = ini_get(&ini, "nemesis", "type");
    rel = ini_get(&ini, "nemesis", "path");
    printf("type=%s\n", type ? type : "");
    if (update_unfinished()) printf("unfinished=1\n");
    if (rel && rel_ok(rel)) printf("path=%s/%s\n", root, rel);
    ini_free(&ini);
    fflush(stdout);
    return 0;
}

/* ---- Android down: NEMESIS mounts the stick itself ----
 * vold mounts usb0 only when system_server asks, so with the zygote dead an emergency stick was never
 * mounted. Once Android is gone, the handler puts the port back in host mode and mounts the stick at USB0
 * as vold would; a stick without NEMESIS.emergency is unmounted at once.
 * shortcut: if Android comes up while NEMESIS holds the stick, vold may fsck and mount over it;
 * emergency sticks end in a reboot, revisit if one is meant to run while Android boots. */

/* How long a stick that is only at USB0_MNT is given to show up at USB0, where the Manager can read it too. */
#define PUBLIC_MOUNT_SEC 3

static char self_dev[64]; /* block device NEMESIS mounted at USB0, "" = none */
static char tried_dev[64]; /* already probed this insertion */

/* /dev/block/sdX1, or sdX for a stick with no partition table. Internal storage is mmcblk, the
 * CD drive tcr0, so sd* is the USB port. */
static int usb_block_dev(char *out, size_t cap) {
    DIR *d = opendir("/sys/block");
    struct dirent *de;
    int rc = -1;
    if (!d) return -1;
    while (rc && (de = readdir(d))) {
        char part[MAX_PATH];
        if (strncmp(de->d_name, "sd", 2)) continue;
        snprintf(part, sizeof(part), "/sys/block/%s/%s1", de->d_name, de->d_name);
        snprintf(out, cap, "/dev/block/%s%s", de->d_name, is_dir(part) ? "1" : "");
        rc = 0;
    }
    closedir(d);
    return rc;
}

/* A device-mode USB config persisted in /data turns VBUS off until Android's USB service switches
 * back to host, so a dead zygote leaves the stick unpowered. host,adb is default.prop's setting.
 * A PC attached in device mode (USB adb) keeps the port. */
static void usb_host_mode(void) {
    static int done;
    char mode[PROP_VALUE_MAX] = "", state[32] = "";
    if (done) return;
    done = 1;
    __system_property_get("sys.usb.mode", mode);
    if (!strcmp(mode, "usb_host")) return;
    read_file("/sys/class/android_usb/android0/state", state, sizeof(state));
    if (!strncmp(state, "CONFIGURED", 10)) return;
    log_msg("usb: android down, port in %s mode; switching to host", mode[0] ? mode : "unknown");
    __system_property_set("sys.usb.config", "host,adb");
}

static void usb_self_mount(void) {
    static const char *const fs[] = {"vfat", "texfat", "tntfs"}; /* what the HU's vold mounts */
    char dev[64];
    int i;
    if (usb_block_dev(dev, sizeof(dev)) != 0) {
        tried_dev[0] = 0;
        usb_host_mode();
        return;
    }
    if (!strcmp(dev, tried_dev) || !path_exists(dev)) return; /* ueventd may not have made the node yet */
    snprintf(tried_dev, sizeof(tried_dev), "%s", dev);
    mkdir_p(USB0, 0755);
    for (i = 0; i < 3; i++)
        if (mount(dev, USB0, fs[i], MS_NOSUID | MS_NODEV | MS_NOATIME | MS_SYNCHRONOUS, NULL) == 0) break;
    if (i == 3) {
        log_msg("usb: android down, cannot mount %s as vfat, texfat or tntfs (last errno=%d)", dev, errno);
        return;
    }
    if (!usb_emergency(USB0)) {
        umount(USB0);
        log_msg("usb: android down, %s has no NEMESIS.emergency; left unmounted", dev);
        return;
    }
    snprintf(self_dev, sizeof(self_dev), "%s", dev);
    log_msg("usb: android down, mounted %s (%s) at %s", dev, fs[i], USB0);
}

/* The stick NEMESIS mounted was pulled out. */
static void usb_self_release(void) {
    char dev[64];
    if (!self_dev[0] || (usb_block_dev(dev, sizeof(dev)) == 0 && !strcmp(dev, self_dev))) return;
    umount2(USB0, MNT_DETACH);
    log_msg("usb: released %s", self_dev);
    self_dev[0] = 0;
}

/* ---- What is on the drive, and what comes of it ---- */

/* How long a descriptor without type= counts as a copy that is not finished. */
#define TYPE_WAIT_MS 2000

enum { DRIVE_OUT, DRIVE_PLAIN, DRIVE_DONE, DRIVE_WAITS, DRIVE_NEW };
enum { K_BAD, K_UPDATE, K_LIST, K_EXECUTE, K_INSTALL, K_OPEN };

typedef struct {
    char meta[MAX_PATH];
    ini_file ini;
    const char *root, *type, *rel; /* type and rel: in ini, "" when it could not be read */
} drive;

/* Mounted by vold, or by NEMESIS itself once Android is gone. */
static int drive_mounted(void) {
    int up = android_up(); /* at every look: it says since when Android is down */
    usb_self_release();
    if (usb0_mounted()) return 1;
    if (up || !android_gone()) return 0;
    usb_self_mount();
    return usb0_mounted();
}

static int drive_gone(int what, const char *why) {
    if (seen.handled) log_msg("usb-handler rearm (%s)", why);
    memset(&seen, 0, sizeof(seen));
    return what;
}

static int drive_waits(const char *why) {
    if (!seen.waiting) log_msg("usb: %s", why);
    seen.waiting = 1;
    return DRIVE_WAITS;
}

/* What is on the drive now. DRIVE_NEW: d says what to do about it. The caller frees d->ini. */
static int drive_look(drive *d) {
    usb_ident cur;
    const char *type;
    int known;
    memset(d, 0, sizeof(*d));
    if (!drive_mounted()) return drive_gone(DRIVE_OUT, "unmounted");
    if (usb_meta_path(d->meta, sizeof(d->meta)) != 0) return drive_gone(DRIVE_PLAIN, "descriptor gone");
    known = usb_ident_of(&cur) == 0;
    if (seen.handled) {
        if (!known || (seen.have_ident && usb_same(&cur, &seen.last))) return DRIVE_DONE;
        log_msg("usb-handler rearm (descriptor changed)");
        seen.handled = 0;
    }
    if (known) seen.last = cur;
    seen.have_ident = known;
    d->root = usb_root_for(d->meta);
    if (!strcmp(d->root, USB0_MNT)) {
        if (!seen.first_raw) seen.first_raw = mono_ms();
        if (mono_ms() - seen.first_raw < PUBLIC_MOUNT_SEC * 1000) return DRIVE_WAITS;
    }
    /*
     * Android down: act only for a stick that carries NEMESIS.emergency.
     * Anything else waits for Android and is then prompted as usual, so a
     * stick left plugged in does not run again on the next boot.
     */
    recovery = !android_up();
    if (recovery && !usb_emergency(d->root))
        return drive_waits("android down, no NEMESIS.emergency; waiting for Android");
    /* It was up, so it may be back in a moment, and the drive's question is then asked. */
    if (recovery && android.went && !android_gone()) return drive_waits("Android went down; waiting for it");
    d->type = d->rel = "";
    /* Read at USB0_MNT if it is there: written there, it would keep its old size at USB0 for up to 10 s. */
    if (ini_load(&d->ini, USB0_MNT "/NEMESIS.data") == 0 || ini_load(&d->ini, d->meta) == 0) {
        type = ini_get(&d->ini, "nemesis", "type");
        if (type && *type) {
            d->type = type;
            d->rel = ini_get(&d->ini, "nemesis", "path");
        } else {
            /* Incomplete copy: wait rather than locking this insertion as invalid. */
            if (!seen.first_no_type) seen.first_no_type = mono_ms();
            if (mono_ms() - seen.first_no_type < TYPE_WAIT_MS) return DRIVE_WAITS;
        }
        seen.first_no_type = 0;
    }
    /* The Manager shows what is on it, so this needs Android, even on an emergency stick. */
    if (recovery && !type_has(d->type, "update") && type_has(d->type, "list"))
        return drive_waits("type=list waits for Android");
    if (seen.waiting) log_msg("usb: %s; handling stick", recovery ? "NEMESIS.emergency found" : "android up");
    seen.waiting = 0;
    return DRIVE_NEW;
}

/* K_BAD: nothing NEMESIS knows, a path it must not follow, or a file that is not there. full: that path. */
static int drive_kind(const drive *d, const char *full) {
    int k = type_has(d->type, "update") ? K_UPDATE
          : type_has(d->type, "list") ? K_LIST
          : !strcmp(d->type, "execute") ? K_EXECUTE
          : !strcmp(d->type, "install") ? K_INSTALL
          : !strcmp(d->type, "open") ? K_OPEN : K_BAD;
    if (k == K_BAD || k == K_LIST || k == K_OPEN) return k;
    if (rel_ok(d->rel) && is_file(full)) return k;
    log_msg("usb: path=%s is not a file on the drive", d->rel ? d->rel : "");
    return K_BAD;
}

static void do_open(char *reply, size_t cap) {
    if (recovery) {
        snprintf(reply, cap, "skip-ui");
        log_msg("android down; cannot open Manager");
        return;
    }
    spawn_manager();
    snprintf(reply, cap, "opened");
    log_msg("open manager spawned");
}

/* Asks about it and does what it says. Then it is not looked at again until its descriptor changes or it comes out. */
static void drive_handle(const drive *d) {
    char reply[128] = "", full[MAX_PATH];
    int kind;
    mkdir_p(SESSION_DIR, 0755);
    chmod(SESSION_DIR, 0777);
    if (*d->type) log_msg("usb descriptor %s type=%s", d->meta, d->type);
    snprintf(full, sizeof(full), "%s/%s", d->root, d->rel ? d->rel : "");
    kind = drive_kind(d, full);
    if (kind == K_UPDATE) do_update(full, reply, sizeof(reply));
    else if (kind == K_LIST) do_list(d->meta, reply, sizeof(reply));
    else if (kind == K_INSTALL) do_install(full, reply, sizeof(reply));
    else if (kind == K_OPEN) do_open(reply, sizeof(reply));
    else if (kind == K_BAD) usb_notify("invalid", d->meta, "", "", reply, sizeof(reply));
    else if (usb_confirm("confirm_execute", full, "", "", reply, sizeof(reply))) do_execute(full, d->root);
    seen.handled = !seen.again;
    seen.again = 0;
    log_handled(type_has(d->type, "update") ? "update" : type_has(d->type, "list") ? "list" : d->type, d->rel, reply);
}

static struct {
    int quick;  /* looks in a row that something told asked for, less than USB_LOOK_MS apart */
    int rested; /* the clock alone led to the last look, after a whole USB_REST_MS */
    int in;     /* what that look is compared with */
} pace;

/* Until the next look. what: what the last one found. */
static void usb_rest(int what) {
    int told, in = what != DRIVE_OUT, untold = pace.rested && in != pace.in;
    long ms = USB_LOOK_MS;
    long long from;
    pace.rested = 0;
    pace.in = in;
    if (untold) {
        if (wake_wait(0)) return;
        wake_unsure("a drive came or went untold");
    }
    /* Its question may have been open for a while. */
    if (what == DRIVE_NEW) {
        pace.quick = 0;
        rest_ms(USB_QUICK_MS);
        return;
    }
    if (pace.quick > 1) rest_ms(pace.quick > USB_QUICK_MAX ? USB_LOOK_MS : USB_QUICK_MS);
    if (what != DRIVE_WAITS && android_up() && !self_dev[0] && wake_sure()) ms = USB_REST_MS;
    from = mono_ms();
    told = wake_wait(ms);
    pace.quick = told && mono_ms() - from < USB_LOOK_MS ? pace.quick + 1 : 0;
    pace.rested = !told && ms == USB_REST_MS;
}

int cmd_usb_handler(void) {
    drive d;
    int what;
    signal(SIGHUP, SIG_IGN);
    signal(SIGPIPE, SIG_IGN);
    ensure_dirs();
    log_msg("usb-handler start (android %s)", framework_up() ? "up" : "down");
    usb_installed_start();
    wake_mounts();
    for (;;) {
        /* Before the look, so that what happens during it is told. */
        wake_dir(USB0);
        wake_dir(USB0_MNT);
        set_mode(SESSION_DIR, 0777);
        what = drive_look(&d);
        if (what == DRIVE_NEW) drive_handle(&d);
        ini_free(&d.ini);
        usb_rest(what);
    }
}
