#include "nemesis.h"

#include <dirent.h>
#include <errno.h>
#include <signal.h>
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
 *   1. brings up the Installer's status screen,
 *   2. waits (bounded) for the stick to mount and the package to appear,
 *   3. renames the stock new_system_package_*.tar on the stick to *.tar.bak so
 *      the stock SW-upgrade scan stops re-applying them (each re-apply rewrites
 *      /data/app/NEMESIS-Installer.apk, which makes PM kill the status app),
 *   4. copies the zip to /data so the stick is no longer needed,
 *   5. installs it through the shared `nemesis update` path (verify MD5SUMS,
 *      ELF+run check, backup, atomic apply, QB hook, cacerts),
 *   6. clears the swverify trigger, removes the Installer, and reboots.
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
#define STATUS_FILE   RUNTIME_DIR "/NEMESIS-status"     /* <state>\n<detail>\n — the app polls this */
#define USB_PKG_LOCAL UPDATE_DIR "/usb-package.zip"
#define USB_PKG_NAME  "NEMESIS-core.zip"                /* what make_nemesis_installer.py writes on the stick */
#define TRIGGER_PROP  "persist.sys.swverify"
#define MISC_OFF      "NEMESISSVCX"                     /* 11-char arg -> misc clears swverify + engineer mode */
#define WAIT_USB_SECS 180                               /* bounded wait for the stick (mounts are fast normally) */

static const char *const USB_ROOTS[] = {USB0, USB0_MNT};

static int g_act_up = 0;

/* status: record the current state for the log and the Installer's screen, and raise the screen
 * the first time (and whenever it may have been closed by the stock re-scan). */
static void status(const char *state, const char *detail) {
    char buf[256];
    snprintf(buf, sizeof(buf), "%s\n%s\n", state, detail ? detail : "");
    write_file(STATUS_FILE, buf, 0644);
    log_msg("usb-install: %s%s%s", state, detail ? " - " : "", detail ? detail : "");
    {
        char *av[] = {"am", "start", "-n", INSTALLER_ACT, "-f", "0x10000000", NULL};
        spawn_am(av);
        g_act_up = 1;
    }
}

/* run_sh: a short root shell command (setprop, service call, pm). These return quickly. */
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

/* backup_stock_tars: the stock SW-upgrade scan re-applies every new_system_package_*.tar it finds
 * on the stick, and each re-apply rewrites /data/app/NEMESIS-Installer.apk, so PM kills the status
 * app mid-install. Rename them to *.tar.bak so the scan no longer matches. Best-effort: the vfat
 * stick may be read-only to us (we only rely on being able to read it), so a failure is logged, not
 * fatal — the persisted swverify trigger still drives the install either way. */
static void backup_stock_tars(const char *dir) {
    DIR *d = opendir(dir);
    struct dirent *e;
    int done = 0, failed = 0;
    if (!d) return;
    while ((e = readdir(d)) != NULL) {
        const char *nm = e->d_name;
        size_t len = strlen(nm);
        char from[MAX_PATH], to[MAX_PATH];
        if (strncmp(nm, "new_system_package_", 19) != 0) continue;
        if (len < 4 || strcmp(nm + len - 4, ".tar") != 0) continue; /* skip ones already .tar.bak */
        snprintf(from, sizeof(from), "%s/%s", dir, nm);
        snprintf(to, sizeof(to), "%s.bak", from);
        if (rename(from, to) == 0)
            done++;
        else
            failed++;
    }
    closedir(d);
    log_msg("usb-install: neutralised %d stock tar(s) on the stick%s", done,
            failed ? " (some could not be renamed)" : "");
}

/* wait_pkg: the stick may not be mounted when init starts this. Poll for it, bounded. */
static int wait_pkg(char *out, size_t cap) {
    int i;
    for (i = 0; i < WAIT_USB_SECS; i++) {
        if (find_pkg(out, cap) == 0) return 0;
        if (i == 0)
            status("waiting", "Waiting for a USB stick with the NEMESIS package. Keep it inserted.");
        sleep(1);
    }
    return -1;
}

/* clear_trigger: the ON poke set swverify=nemesis (persists and would re-fire this service). The
 * 11-char misc arg clears it; then make sure the property is really gone. */
static void clear_trigger(void) {
    run_sh("service call com.hkmc.misc 6 s16 " MISC_OFF " >/dev/null 2>&1; setprop " TRIGGER_PROP " ''");
}

/* remove_installer: so a stick left in does not re-trigger install on the next boot. */
static void remove_installer(void) {
    run_sh("pm uninstall " INSTALLER_PKG " >/dev/null 2>&1");
    unlink(INSTALLER_APK);
}

int cmd_usb_install(int argc, char **argv) {
    char zip[MAX_PATH], local[MAX_PATH];
    ini_file ini;
    pkg_meta m;
    int fresh, rc, n;
    char *uav[3];
    (void)argc;
    (void)argv;

    /* Outlive the caller: init's oneshot service and any stock re-scan must not cut this short. */
    setsid();
    signal(SIGHUP, SIG_IGN);
    signal(SIGTERM, SIG_IGN);
    signal(SIGPIPE, SIG_IGN);

    log_msg("usb-install: start (staged binary %s)", NEMESIS_VERSION);
    status("starting", "Preparing to install NEMESIS.");

    if (wait_pkg(zip, sizeof(zip)) != 0) {
        status("nostick", "No NEMESIS package found on the USB stick. Insert it and restart.");
        clear_trigger(); /* nothing to retry: do not re-fire every boot */
        return 1;
    }

    /* Stop the stock scan re-applying the tars (and so killing the status app) before we read on. */
    {
        char usb_dir[MAX_PATH];
        char *slash;
        snprintf(usb_dir, sizeof(usb_dir), "%s", zip);
        slash = strrchr(usb_dir, '/');
        if (slash) {
            *slash = '\0';
            backup_stock_tars(usb_dir);
        }
    }

    status("copying", "Copying the NEMESIS package from the USB stick.");
    mkdir_p(UPDATE_DIR, 0755);
    if (copy_file(zip, USB_PKG_LOCAL, 0644) != 0) {
        /* A short copy means the stick was pulled: leave the trigger so a retry re-pokes. */
        status("failed", "Could not read the package from the USB stick. Re-insert it and restart.");
        return 1;
    }
    snprintf(local, sizeof(local), "%s", USB_PKG_LOCAL);

    if (load_zip_meta(local, &ini, &m) != 0) {
        status("failed", "The USB package could not be read.");
        return 1;
    }
    ini_free(&ini);
    if (strcmp(m.id, CORE_ID) != 0) {
        status("failed", "The file on the USB stick is not a NEMESIS package.");
        return 1;
    }

    /* Fresh unit (no binary or no boot hook) installs regardless of version — the staged binary
     * carries the package's own version, so `nemesis update` would otherwise call it up to date.
     * An existing install goes through the normal version gate (upgrade, or "already current"). */
    fresh = !is_file(BIN_PATH) || !is_file(INSTALL_RECOVERY);
    status("installing", fresh ? "Installing NEMESIS. Do not remove the USB stick."
                               : "Updating NEMESIS. Do not remove the USB stick.");
    n = 0;
    uav[n++] = local;
    if (fresh) uav[n++] = "--force";
    uav[n++] = "--no-reboot";
    rc = cmd_update(n, uav);

    if (rc == 0) {
        clear_trigger();
        remove_installer();
        status("installed", "NEMESIS installed. Restarting.");
        sleep(2); /* let the screen show the result before the reboot */
        real_reboot("reboot");
        return 0;
    }
    if (rc == 9 || rc == 7) {
        /* 9 already up to date, 7 package older than installed: nothing to do. */
        status("already", "NEMESIS is already installed. Remove the USB stick and restart.");
        clear_trigger();
        return 0;
    }
    /* Any real failure (bad verify, remount, apply) leaves the unit as it was; the trigger stays so
     * a retry (stick still in, next boot) re-pokes. */
    status("failed", "Installation failed. Re-insert the USB stick and restart to try again.");
    return rc ? rc : 1;
}
