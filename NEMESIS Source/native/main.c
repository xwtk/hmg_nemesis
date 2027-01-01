#include "nemesis.h"

#include <limits.h>
#include <sys/prctl.h>

#ifndef CAP_SYS_ADMIN
#define CAP_SYS_ADMIN 21
#endif
#define SU_FWD_MAX 33 /* argv[0] and the daemon's 32 arguments */

/* adbd drops every capability but setuid/setgid from its children's bounding set, so a setuid root
 * started from `adb shell` cannot mount: no reboot shim, no LivePatch views, no remount. The root
 * daemon was started by init and keeps them, so such a command runs there. Its cwd is not ours, so
 * a relative path to an existing file is passed as an absolute one. `setting` takes none, and its words may be the
 * names of files here. */
static int via_daemon(int argc, char **argv) {
    static char abs_buf[SU_FWD_MAX][PATH_MAX]; /* realpath() writes up to PATH_MAX */
    char *fwd[SU_FWD_MAX + 1];
    struct stat st;
    int i, k = 0, paths = strcmp(argv[1], "setting") != 0;
    if (argc > SU_FWD_MAX) { /* rather than run what is left of it */
        fprintf(stderr, "nemesis: more than %d arguments\n", SU_FWD_MAX - 1);
        return 1;
    }
    for (i = 0; i < argc; i++) {
        fwd[i] = argv[i];
        if (!paths || i < 2 || argv[i][0] == '/' || argv[i][0] == '-' || stat(argv[i], &st) != 0 || !S_ISREG(st.st_mode))
            continue;
        if (realpath(argv[i], abs_buf[k])) fwd[i] = abs_buf[k++];
    }
    fwd[argc] = NULL;
    return su_client_main(argc, fwd);
}

static int lacks_mount_cap(const char *op) {
    if (getenv("NEMESIS_VIA_DAEMON")) return 0;
    if (!strcmp(op, "watchdog") || !strcmp(op, "svcmgr") || !strcmp(op, "usb-handler")) return 0;
    return prctl(PR_CAPBSET_READ, CAP_SYS_ADMIN, 0, 0, 0) == 0;
}

static void usage(void) {
    fprintf(stderr,
            "nemesis install [--update] [--core] [--force] [--accept-risk] [--try-anyway] <zip>\n"
            "nemesis uninstall [--force] <package-id>\n"
            "nemesis restore <package-id>\n"
            "nemesis ui status|progress|error|clear ...\n"
            "nemesis pkg-list\n"
            "nemesis pkg-info <zip|package-id>\n"
            "nemesis compat <zip|package-id>\n"
            "nemesis pkg-launch <package-id>\n"
            "nemesis setting list|get|set|reset|run|watch <package-id> ...\n"
            "nemesis root [uid] [-c command]\n"
            "nemesis remount [rw|ro] [--bypass-livepatch]\n"
            "nemesis service start|status|stop|list <package-id>/<name>\n"
            "nemesis log dump|logcat|dmesg|service ...\n"
            "nemesis update [--force] [--accept-risk] [--no-reboot] <zip>\n"
            "nemesis update --finish\n"
            "nemesis cacerts-install <dir>\n"
            "nemesis usb-info [--list]\n"
            "nemesis compat-check <os> <models> [depends] [version]\n"
            "nemesis compat-batch (<os> <models> <depends>)... | -f <file>\n"
            "nemesis conflicts <package-id> [package-version]\n"
            "nemesis blacklist [<package-id> <package-version> [name]]\n"
            "nemesis version\n"
            "nemesis wipe --confirm [--no-reboot]\n"
            "nemesis queue add|uninstall|restore|resume|delete|list|run ...\n"
            "nemesis reboot [-p] [reason]\n"
            "nemesis ota-block on|off|status\n"
            "nemesis selinux on|off|status|cmdline\n"
            "nemesis prop get|set|del <key> [value]\n"
            "nemesis livepatch status|safe on|off|wrapper|unwrap|repair <id> [--all]|discard <id>|stock <target> <dest>|selftest\n"
            "nemesis health\n"
            "nemesis storage [clear-cache]\n"
            "nemesis adb usb-on|usb-off|tcp-on|tcp-off|status\n"
            "nemesis watchdog | svcmgr | usb-handler | ping\n");
}

int main(int argc, char **argv) {
    const char *op;
    if (argc < 2) {
        /* init runs the staged binary as the swverify oneshot service, at its path and with no
         * args; that invocation means "bootstrap NEMESIS from the USB". */
        if (argv[0] && strstr(argv[0], "/data/local/tmp/nemesis")) return cmd_usb_install(0, NULL);
        usage();
        return 1;
    }
    op = argv[1];
    if (!strcmp(op, "version")) {
        printf("%s\n", NEMESIS_VERSION);
        return 0;
    }
    if (!strcmp(op, "blacklist")) return cmd_blacklist(argc - 2, argv + 2);
    if (!strcmp(op, "boot-apply")) return cmd_boot_apply(argc > 2 && !strcmp(argv[2], "--test"));
    if (!strcmp(op, "setting") && argc > 2 && !strcmp(argv[2], "watch")) return settings_watch(argc > 3 ? argv[3] : NULL);
    if (!strcmp(op, "ping")) return su_ping_tries(3) == 0 ? 0 : 1;
    if (geteuid() != 0) {
        if (!strcmp(op, "watchdog") || !strcmp(op, "svcmgr") ||
            !strcmp(op, "usb-handler")) {
            if (!strcmp(op, "watchdog") && su_ping() == 0) return 0;
            fprintf(stderr, "nemesis: daemon not running (euid=%d)\n",
                    (int)geteuid());
            return 1;
        }
        return su_client_main(argc, argv);
    }
    if (lacks_mount_cap(op)) {
        if (su_ping_tries(3) == 0) return via_daemon(argc, argv);
        fprintf(stderr, "nemesis: this shell cannot mount and the root daemon is not running; "
                        "mounts will fail (run it from the Manager or reboot)\n");
    }
    if (getuid() != 0) caller_note(getpid());
    if (become_root() != 0) return 1;
    ensure_dirs();
    if (!strcmp(op, "install")) return cmd_install(argc - 2, argv + 2);
    if (!strcmp(op, "usb-install")) return cmd_usb_install(argc - 2, argv + 2);
    if (!strcmp(op, "uninstall")) return cmd_uninstall(argc - 2, argv + 2);
    if (!strcmp(op, "restore")) return cmd_restore(argc > 2 ? argv[2] : NULL);
    if (!strcmp(op, "ui")) return cmd_ui(argc - 2, argv + 2);
    if (!strcmp(op, "pkg-list")) return cmd_pkg_list();
    if (!strcmp(op, "pkg-info")) return cmd_pkg_info(argc > 2 ? argv[2] : NULL);
    if (!strcmp(op, "compat")) return cmd_compat(argc > 2 ? argv[2] : NULL);
    if (!strcmp(op, "pkg-launch")) return cmd_pkg_launch(argc > 2 ? argv[2] : NULL);
    if (!strcmp(op, "setting")) return cmd_setting(argc - 2, argv + 2);
    if (!strcmp(op, "root")) return cmd_root(argc - 2, argv + 2);
    if (!strcmp(op, "remount")) return cmd_remount(argc - 2, argv + 2);
    if (!strcmp(op, "service")) return cmd_service(argc - 2, argv + 2);
    if (!strcmp(op, "log")) return cmd_log(argc - 2, argv + 2);
    if (!strcmp(op, "update")) return cmd_update(argc - 2, argv + 2);
    if (!strcmp(op, "wipe")) return cmd_wipe(argc - 2, argv + 2);
    if (!strcmp(op, "queue")) return cmd_queue(argc - 2, argv + 2);
    if (!strcmp(op, "reboot")) return cmd_reboot(argc - 2, argv + 2);
    if (!strcmp(op, "usb-info")) return cmd_usb_info(argc > 2 && !strcmp(argv[2], "--list"));
    if (!strcmp(op, "compat-check")) return cmd_compat_check(argc - 2, argv + 2);
    if (!strcmp(op, "compat-batch")) return cmd_compat_batch(argc - 2, argv + 2);
    if (!strcmp(op, "conflicts")) return cmd_conflicts(argc - 2, argv + 2);
    if (!strcmp(op, "cacerts-install")) return cmd_cacerts_install(argc > 2 ? argv[2] : NULL);
    if (!strcmp(op, "ota-block")) return cmd_ota_block(argc - 2, argv + 2);
    if (!strcmp(op, "selinux")) return cmd_selinux(argc - 2, argv + 2);
    if (!strcmp(op, "prop")) return cmd_prop(argc - 2, argv + 2);
    if (!strcmp(op, "livepatch")) return cmd_livepatch(argc - 2, argv + 2);
    if (!strcmp(op, "health")) return cmd_health();
    if (!strcmp(op, "storage")) return cmd_storage(argc - 2, argv + 2);
    if (!strcmp(op, "adb")) return cmd_adb(argc - 2, argv + 2);
    /* A daemon restarted from inside a job must not defer everyone's reboots. */
    if (!strcmp(op, "watchdog") || !strcmp(op, "svcmgr") || !strcmp(op, "usb-handler")) {
        unsetenv("NEMESIS_JOB");
        unsetenv("NEMESIS_PACKAGE");
        unsetenv("NEMESIS_SETTING");
    }
    if (!strcmp(op, "watchdog")) return cmd_watchdog();
    if (!strcmp(op, "svcmgr")) return cmd_svcmgr();
    if (!strcmp(op, "usb-handler")) return cmd_usb_handler();
    usage();
    return 1;
}
