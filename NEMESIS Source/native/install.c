#include "nemesis.h"

#include <dirent.h>
#include <errno.h>
#include <signal.h>
#include <sys/system_properties.h>
#include <sys/wait.h>

/*
 * nemesis usb-install: first-install bootstrap for the USB Option 2 flow.
 *
 * The stock system-package extractor stages only this binary (as the init
 * swverify service /data/local/tmp/nemesis/nemesis) and the Installer app;
 * it does NOT carry a copy of NEMESIS. The real payload is an ordinary
 * type=update zip (tools/make_update_zip.py) left on the stick as a plain
 * file. The Installer app pokes com.hkmc.misc on boot, init runs this binary
 * as root, and it:
 *   1. waits (bounded) for the stick to mount, and says so as soon as it has,
 *   2. moves the stock (new_)system_package_*.tar on the stick, then their lists,
 *      into NEMESIS-used/ so the stock SW-upgrade scan stops re-applying them
 *      (each re-apply rewrites /data/app/NEMESIS-Installer.apk, which makes PM
 *      kill the status app),
 *   3. brings up the Installer's status screen when it is not up by itself,
 *   4. copies the zip to /data so the stick is no longer needed,
 *   5. installs it through the shared `nemesis update` path (verify MD5SUMS,
 *      ELF+run check, backup, atomic apply, QB hook, cacerts),
 *   6. deletes the copy, clears the swverify trigger, puts QuickBoot back,
 *      removes the Installer and this staged binary, and reboots.
 *
 * Reading the heavy payload in this stage (not during extraction) is deliberate:
 * it is the only stage where NEMESIS owns the screen, so the user is told
 * "do not remove the USB" with live status instead of guessing.
 */

#define INSTALLER_PKG "com.nemesis.installer"
#define INSTALLER_ACT INSTALLER_PKG "/.InstallerActivity"
#define INSTALLER_APK "/data/app/NEMESIS-Installer.apk"
#define STAGE_SELF    "/data/local/tmp/nemesis/nemesis" /* init runs the staged binary here */
#define RUNTIME_DIR   "/storage/upgrade"                /* 0777, so the app can read what root writes */
#define STATUS_FILE   RUNTIME_DIR "/NEMESIS-status"     /* <state>\n<detail>\n<boot id>\n<note>\n — the app polls this */
#define FRONT_FILE    RUNTIME_DIR "/NEMESIS-front"      /* the Installer's pid while its screen is in front */
#define USB_PKG_LOCAL UPDATE_DIR "/usb-package.zip"
#define USB_PKG_NAME  "NEMESIS-core.zip"                /* what make_nemesis_installer.py writes on the stick */
#define USED_DIR      "NEMESIS-used"                    /* where the stock tars go on the stick */
#define TRIGGER_PROP  "persist.sys.swverify"
#define MISC_OFF      "NEMESISSVCX"                     /* 11-char arg -> misc clears swverify + engineer mode */
#define QB_PROP       "persist.sys.QB.use.allow"        /* the ON poke turns QuickBoot off */
#define QB_NOTE       RUNTIME_DIR "/NEMESISQB"          /* was=<value>, by the Installer before its first poke */
#define NOSTICK_NOTE  NEMESIS_TMP "/usb-nostick"        /* the last start found no stick either */
#define MOVED_NOTE    NEMESIS_TMP "/usb-moved"          /* a start moved the stick's files and did not finish */
#define DONE_NOTE     UPDATE_DIR "/usb-installed"       /* <boot id>\n<stick package size>\n[next\n] — for the USB handler */
#define WAIT_USB_SECS 180                               /* bounded wait for the stick (mounts are fast normally) */
#define SHOW_SECS     15                                /* a result stays on screen this long before the Installer goes */
#define REFUSED_SECS  60                                /* a refusal has more to read */

static const char *const USB_ROOTS[] = {USB0, USB0_MNT};

/* boot_id: lets the app tell this start's status from one an earlier start left behind. */
static void boot_id(char *out, size_t cap) {
    char *nl;
    if (read_file("/proc/sys/kernel/random/boot_id", out, cap) < 0) return;
    nl = strchr(out, '\n');
    if (nl) *nl = '\0';
}

/* on_screen: the Installer says its screen is in front, and that process is still there. */
static int on_screen(void) {
    char pid[16], path[40], name[sizeof(INSTALLER_PKG) + 1];
    if (read_file(FRONT_FILE, pid, sizeof(pid)) <= 0 || atoi(pid) <= 0) return 0;
    snprintf(path, sizeof(path), "/proc/%d/cmdline", atoi(pid));
    return read_file(path, name, sizeof(name)) > 0 && !strcmp(name, INSTALLER_PKG);
}

/* say: record the current state for the log and the Installer's screen. The screen shows
 * detail as its main line and note, if any, smaller under it. */
static void say(const char *state, const char *detail, const char *note) {
    static char boot[64];
    char buf[1024]; /* what the Installer reads at most */
    if (!boot[0]) boot_id(boot, sizeof(boot));
    snprintf(buf, sizeof(buf), "%s\n%s\n%s\n%s\n", state, detail ? detail : "", boot, note ? note : "");
    write_file(STATUS_FILE, buf, 0644);
    log_msg("usb-install: %s%s%s", state, detail ? " - " : "", detail ? detail : "");
}

/* raise_screen: whenever it is not in front (not up yet, closed by the stock re-scan, or covered):
 * `am` starts a whole VM, so not while it is. Blocks for up to 8 s. */
static void raise_screen(void) {
    char *av[] = {"am", "start", "-n", INSTALLER_ACT, "-f", "0x10000000", NULL};
    if (!on_screen()) spawn_am(av);
}

static void status(const char *state, const char *detail, const char *note) {
    say(state, detail, note);
    raise_screen();
}

/* run_sh: a short root shell command (service call, pm). These return quickly. */
static int run_sh(const char *cmd) {
    pid_t pid = fork();
    int st;
    if (pid < 0) return -1;
    if (pid == 0) {
        execl("/system/bin/sh", "sh", "-c", cmd, (char *)NULL);
        _exit(127);
    }
    while (waitpid(pid, &st, 0) < 0 && errno == EINTR) {}
    return WIFEXITED(st) ? WEXITSTATUS(st) : -1;
}

/* find_pkg: the NEMESIS package on a mounted stick, by its known name. */
static int find_pkg(char *out, size_t cap) {
    size_t i;
    for (i = 0; i < sizeof(USB_ROOTS) / sizeof(USB_ROOTS[0]); i++) {
        char p[MAX_PATH];
        snprintf(p, sizeof(p), "%s/%s", USB_ROOTS[i], USB_PKG_NAME);
        if (is_file(p)) {
            snprintf(out, cap, "%s", p);
            return 0;
        }
    }
    return -1;
}

static int move_aside(const char *dir, const char *name) {
    char from[MAX_PATH], to[MAX_PATH];
    snprintf(from, sizeof(from), "%s/%s", dir, name);
    snprintf(to, sizeof(to), "%s/" USED_DIR "/%s", dir, name);
    return rename(from, to);
}

/* stock_file: a tar the stock SW-upgrade scan applies, or with list set a file that names them. Older
 * firmware (2021) goes by the names without new_ and NEW_, and by a .ver file. */
static int stock_file(const char *name, int list) {
    size_t n = strlen(name);
    if (!list) return !strncmp(name, "new_system_package_", 19) || !strncmp(name, "system_package_", 15);
    return !strncmp(name, "NEW_TarList.txt_encrypted", 25) || !strncmp(name, "TarList.txt_encrypted", 21) ||
           (n > 4 && !strcasecmp(name + n - 4, ".ver"));
}

/* stash_stock_tars: the stock SW-upgrade scan re-applies every system package tar at the top
 * of the stick, and each re-apply rewrites /data/app/NEMESIS-Installer.apk, so PM kills the status
 * app mid-install. Move them into USED_DIR, then the lists that name them, so the stick looks like
 * any other to the scan; the lists go last, so a scan reading one then finds no tars. Best-effort:
 * the vfat stick may be read-only to us (we only rely on being able to read it), so a failure is
 * logged, not fatal; the persisted swverify trigger still drives the install either way. */
static void stash_stock_tars(const char *zip) {
    char dir[MAX_PATH], p[MAX_PATH];
    char *slash;
    DIR *d;
    struct dirent *e;
    int done = 0, failed = 0, list;

    snprintf(dir, sizeof(dir), "%s", zip);
    slash = strrchr(dir, '/');
    if (!slash) return;
    *slash = '\0';
    snprintf(p, sizeof(p), "%s/" USED_DIR, dir);
    mkdir_p(p, 0755);
    for (list = 0; list < 2; list++) {
        d = opendir(dir);
        if (!d) break;
        while ((e = readdir(d)) != NULL) {
            if (!stock_file(e->d_name, list)) continue; /* tars: also .tar.bak from 1.18.0 */
            if (move_aside(dir, e->d_name) == 0)
                done++;
            else
                failed++;
        }
        closedir(d);
    }
    log_msg("usb-install: moved %d stock file(s) on the stick into %s%s", done, USED_DIR,
            failed ? " (some could not be moved)" : "");
    if (done) write_file(MOVED_NOTE, "1\n", 0644);
}

/* wait_pkg: the stick may not be mounted when init starts this. Poll for it, bounded, and say it is
 * there once it is mounted, before touching its files. Nothing here waits for `am`: a stick mounted
 * meanwhile would go unnoticed, and the stock scan would get to its tars first. */
static int wait_pkg(char *out, size_t cap) {
    int i, in, was = -1;
    for (i = 0; i < WAIT_USB_SECS; i++) {
        in = usb0_mounted();
        if (in && was != 1) say("starting", "USB stick detected", "Do not remove the USB stick.");
        if (find_pkg(out, cap) == 0) return 0;
        if (in && was != 1)
            say("waiting", "No NEMESIS package found on the USB stick", "Insert the stick with the NEMESIS package.");
        else if (!in && was != 0)
            say("waiting", "Waiting for a USB stick with the NEMESIS package", "Keep it inserted.");
        was = in;
        if (i == 0 && fork() == 0) {
            raise_screen();
            _exit(0);
        }
        sleep(1);
    }
    return -1;
}

/* clear_trigger: the ON poke set swverify=nemesis (persists and would re-fire this service) and
 * turned QuickBoot off. The 11-char misc arg clears the trigger; then make sure the property is
 * really gone, and put QuickBoot back as the Installer noted it (on without a note). With the
 * trigger off and no note there is nothing to undo: a second call must not turn QuickBoot on.
 * The value is kept for a later call: a poke that began during this one sets the trigger again
 * after the note is gone, and the app, having seen the note, wrote no new one. */
static void clear_trigger(void) {
    static const char *qb = "true";
    char note[64], set[PROP_VALUE_MAX];
    if (__system_property_get(TRIGGER_PROP, set) <= 0 && !is_file(QB_NOTE)) return;
    run_sh("service call com.hkmc.misc 6 s16 " MISC_OFF " >/dev/null 2>&1");
    __system_property_set(TRIGGER_PROP, "");
    if (read_file(QB_NOTE, note, sizeof(note)) > 0 && !strncmp(note, "was=", 4)) {
        char *v = note + 4, *nl = strchr(v, '\n');
        if (nl) *nl = '\0';
        if (!strcmp(v, "false"))
            qb = "false";
        else if (!*v)
            qb = "";
        else
            qb = "true";
    }
    __system_property_set(QB_PROP, qb);
    unlink(QB_NOTE);
}

/* remove_installer: done, or nothing to do. A stick with the tars put back brings it back.
 * The app pokes at every start broadcast. A start that began from a trigger left set runs ahead of
 * that broadcast, so the poke can land after clear_trigger, while the result is on screen: clear
 * again once the app is gone, and keep the staged binary until then, for a start cut off here. */
static void remove_installer(void) {
    run_sh("pm uninstall " INSTALLER_PKG " >/dev/null 2>&1");
    unlink(INSTALLER_APK);
    sleep(1); /* a poke the app had already sent */
    clear_trigger();
    unlink(STAGE_SELF); /* running from it is fine */
    unlink(NOSTICK_NOTE);
    unlink(MOVED_NOTE);
    unlink(USB_PKG_LOCAL); /* left by a start that stopped before installing */
}

/* installed_version: what the installed binary says it is, or "" when it does not answer. */
static void installed_version(char *out, size_t cap) {
    char *end;
    if (run_cmd_capture(BIN_PATH " version 2>/dev/null", out, cap) != 0) out[0] = '\0';
    for (end = out; *end && *end != '\n' && *end != '\r'; end++) {}
    *end = '\0';
    if (!ver_valid(out)) out[0] = '\0';
}

/* ---- the note for the USB handler ----
 * The stick's NEMESIS.data offers its package as an update too. The NEMESIS installed from it starts
 * while the result is still on screen, and again at the restart with the stick left in, and its USB
 * handler would answer the stick with "NEMESIS is up to date" both times. The note names the start
 * that installed and the size of the stick's package; it holds for that start and once in the next. */

static int read_note(char *boot, long long *size, int *next) {
    char note[128], mark[8] = "";
    if (read_file(DONE_NOTE, note, sizeof(note)) <= 0 || sscanf(note, "%63s %lld %7s", boot, size, mark) < 2)
        return -1;
    *next = !strcmp(mark, "next");
    return 0;
}

static void write_note(const char *boot, long long size, int next) {
    char note[128];
    snprintf(note, sizeof(note), "%s\n%lld\n%s", boot, size, next ? "next\n" : "");
    write_file(DONE_NOTE, note, 0644);
}

/* note_install: before the install, as the new NEMESIS is running when it returns. */
static void note_install(const char *zip) {
    char boot[64] = "";
    struct stat st;
    boot_id(boot, sizeof(boot));
    if (boot[0] && stat(zip, &st) == 0) write_note(boot, (long long)st.st_size, 0);
}

/* usb_installed_start: the USB handler starts. The first one of a later start than the note's takes
 * the note over as "next"; a start after that one drops it. */
void usb_installed_start(void) {
    char was[64], now[64] = "";
    long long size;
    int next;
    if (!is_file(DONE_NOTE)) return;
    boot_id(now, sizeof(now));
    if (read_note(was, &size, &next) != 0 || !now[0] || (next && strcmp(was, now)))
        unlink(DONE_NOTE);
    else if (strcmp(was, now))
        write_note(now, size, 1);
}

/* usb_installed_stick: 1 when zip is the package this NEMESIS was installed from, in this start or the
 * one before it. The start after the install is told so once, and only for as long as the installer
 * itself would wait for a stick: later than that the stick was put in again, and gets its answer. */
int usb_installed_stick(const char *zip) {
    char was[64], now[64] = "", up[32];
    long long size;
    int next;
    struct stat st;
    boot_id(now, sizeof(now));
    if (read_note(was, &size, &next) != 0 || strcmp(was, now) || stat(zip, &st) != 0 ||
        (long long)st.st_size != size)
        return 0;
    if (!next) return 1;
    unlink(DONE_NOTE);
    return read_file("/proc/uptime", up, sizeof(up)) > 0 && atoi(up) < WAIT_USB_SECS;
}

int cmd_usb_install(int argc, char **argv) {
    char zip[MAX_PATH], local[MAX_PATH], have[64] = "", detail[192];
    ini_file ini;
    pkg_meta m;
    int in, force, rc, n;
    char *uav[3];
    (void)argc;
    (void)argv;

    /* Outlive the caller: init's oneshot service and any stock re-scan must not cut this short. */
    setsid();
    signal(SIGHUP, SIG_IGN);
    signal(SIGTERM, SIG_IGN);
    signal(SIGPIPE, SIG_IGN);

    log_msg("usb-install: start (staged binary %s)", NEMESIS_VERSION);
    unlink(FRONT_FILE); /* an earlier start's; the screen writes it again when it comes up */
    if (wait_pkg(zip, sizeof(zip)) != 0) {
        in = usb0_mounted();
        clear_trigger(); /* nothing to retry now: do not re-fire every boot */
        if (is_file(NOSTICK_NOTE)) {
            /* Twice in a row: the owner may have given up, so stop coming back at every start. A stick
             * an earlier start moved the files of can no longer bring the installer back as it is. */
            status("nostick", in ? "No NEMESIS package found on the USB stick again" : "No USB stick detected again",
                   is_file(MOVED_NOTE)
                       ? "The installer removes itself. To install NEMESIS, move the files in NEMESIS-used on "
                         "the stick back to its top, insert it, wait a minute, then restart."
                       : "The installer removes itself. To install NEMESIS, insert the stick, wait a minute, "
                         "then restart.");
            sleep(SHOW_SECS);
            remove_installer();
        } else {
            write_file(NOSTICK_NOTE, "1\n", 0644);
            if (in)
                status("nostick", "No NEMESIS package found on the USB stick", "Copy it to the stick again, then restart.");
            else
                status("nostick", "No USB stick detected", "Insert it and restart.");
        }
        return 1;
    }
    unlink(NOSTICK_NOTE);
    /* The stock scan looks at the stick a few seconds after the start: beat it when we can. */
    stash_stock_tars(zip);

    status("copying", "Copying the NEMESIS package from the USB stick", "Do not remove the USB stick.");
    mkdir_p(UPDATE_DIR, 0755);
    if (copy_file(zip, USB_PKG_LOCAL, 0644) != 0) {
        /* A short copy means the stick was pulled: leave the trigger so a retry re-pokes. */
        status("failed", "Could not read the package from the USB stick", "Re-insert it and restart.");
        return 1;
    }
    snprintf(local, sizeof(local), "%s", USB_PKG_LOCAL);
    if ((rc = zip_check(local)) != 0) {
        /* Damaged on the stick or read wrong from it; the trigger stays, so the next start copies it again. */
        if (rc == -2)
            status("failed", "The NEMESIS package on the USB stick is damaged", "Copy it to the stick again, then restart.");
        else
            status("failed", "The USB package could not be read", NULL);
        return 1;
    }

    if (load_zip_meta(local, &ini, &m) != 0) {
        status("failed", "The USB package could not be read", NULL);
        return 1;
    }
    ini_free(&ini);
    if (strcmp(m.id, CORE_ID) != 0 || !m.pkg_ver[0]) {
        status("failed", "The file on the USB stick is not a NEMESIS package", NULL);
        return 1;
    }

    /* The staged binary carries the package's own version, so `nemesis update` alone would call any
     * install up to date: compare with the installed binary here. A fresh unit (no binary or no boot
     * hook), an older NEMESIS, or one that does not answer installs with --force; the same version
     * goes through the normal gate (rc 9, or finishing a cut-off update); a newer one is left alone. */
    if (is_file(BIN_PATH) && is_file(INSTALL_RECOVERY)) installed_version(have, sizeof(have));
    if (have[0] && ver_cmp(have, m.pkg_ver) > 0) {
        snprintf(detail, sizeof(detail), "The newer NEMESIS %s is already installed", have);
        rc = 7;
    } else {
        force = !have[0] || ver_cmp(have, m.pkg_ver) < 0;
        if (!have[0])
            snprintf(detail, sizeof(detail), "Installing NEMESIS %s", m.pkg_ver);
        else if (force)
            snprintf(detail, sizeof(detail), "Updating NEMESIS %s to %s", have, m.pkg_ver);
        else
            snprintf(detail, sizeof(detail), "Checking NEMESIS %s", m.pkg_ver);
        status("installing", detail, NULL); /* from the copy: the stick is no longer read */
        n = 0;
        uav[n++] = local;
        if (force) uav[n++] = "--force";
        uav[n++] = "--no-reboot";
        note_install(zip);
        rc = cmd_update(n, uav);
        if (rc != 0) unlink(DONE_NOTE);
        snprintf(detail, sizeof(detail), "NEMESIS %s is already installed", m.pkg_ver);
    }
    /* Whatever the result: a cut-off update finishes from its own stage, and a retry copies again. */
    unlink(USB_PKG_LOCAL);

    if (rc == 0) {
        clear_trigger();
        status("installed", "Restarting the head unit", NULL);
        sleep(3); /* let the screen show the result before the reboot */
        remove_installer();
        real_reboot("reboot");
        return 0;
    }
    if (rc == 9 || rc == 7) {
        /* 9 already up to date, 7 package older than installed: nothing to do. */
        status("already", detail, "Nothing was changed. You can take out the USB stick.");
        clear_trigger();
        sleep(SHOW_SECS);
        remove_installer();
        return 0;
    }
    if (rc == 12) {
        /* The update's own check refused this unit before anything changed: another start would only
         * refuse it again, so the reason stays up, then the installer goes. */
        status("failed", update_refusal(),
               is_file(MOVED_NOTE) ? "Nothing was changed. To try again, move the files in NEMESIS-used back to the "
                                     "top of the stick, insert it, wait a minute and restart."
                                   : "Nothing was changed. To try again, insert the stick, wait a minute and restart.");
        clear_trigger();
        sleep(REFUSED_SECS);
        remove_installer();
        return rc;
    }
    /* Any real failure (bad verify, remount, apply) leaves the unit as it was; the trigger stays so
     * a retry (stick still in, next boot) re-pokes. */
    status("failed", "Installation failed", "Re-insert the USB stick and restart to try again.");
    return rc ? rc : 1;
}
