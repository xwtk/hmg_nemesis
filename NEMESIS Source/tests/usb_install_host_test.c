/* install.c on the host: what the USB installer's screen says about the stick, and when. Build: make test-usb-install
 * The stick is a folder here, a second passes with each sleep, and copying the package fails, which ends the run. */
#include "../native/nemesis.h"
#undef USB0
#undef USB0_MNT
#define STICK "out/usb-install/usb0"
#define USB0 "out/usb-install/fuse"
#define USB0_MNT STICK

/* tars, then lists: today's names and those of older firmware */
static const char *const stock[] = {"new_system_package_A.tar",      "system_package_B.tar",
                                    "NEW_TarList.txt_encrypted",     "NEW_TarList.txt_encrypted.rsa",
                                    "TarList.txt_encrypted",         "TarList.txt_encrypted.rsa",
                                    "2022_Ioniq_5_GEN.ver"};
#define TARS 2
#define STOCK 7

static int failed, passed, now, mount_at, with_pkg, in_child, moved, list_early;
static char seen[4096]; /* what happened, in order */

static void event(const char *what) {
    size_t n = strlen(seen);
    snprintf(seen + n, sizeof(seen) - n, "%s%s", n ? " > " : "", what);
}

static void put(const char *name) {
    char p[256];
    FILE *f;
    snprintf(p, sizeof(p), "%s/%s", STICK, name);
    if ((f = fopen(p, "w")) != NULL) fclose(f);
}

static void plug(void) {
    int i;
    if (now != mount_at) return;
    mkdir(STICK, 0755);
    for (i = 0; i < STOCK; i++) put(stock[i]);
    put("NEMESIS.data");
    if (with_pkg) put("NEMESIS-core.zip");
}

static unsigned tick(unsigned s) {
    while (s--) {
        now++;
        plug();
    }
    return 0;
}

static int move(const char *from, const char *to) {
    if (!strstr(seen, "move")) event("move");
    if (moved++ < TARS && !strstr(from, "system_package_")) list_early = 1;
    return rename(from, to);
}

/* All stock files moved, tars first, and NEMESIS's own left where they are. */
static int moved_right(void) {
    char p[256];
    int i;
    for (i = 0; i < STOCK; i++) {
        snprintf(p, sizeof(p), "%s/NEMESIS-used/%s", STICK, stock[i]);
        if (access(p, F_OK) != 0) return 0;
    }
    return moved == STOCK && !list_early && access(STICK "/NEMESIS-core.zip", F_OK) == 0 &&
           access(STICK "/NEMESIS.data", F_OK) == 0;
}

/* The screen raised beside the wait; run_sh gets -1 and runs nothing. */
static pid_t beside(void) {
    in_child++;
    return -1;
}

/* What install.c asks of the rest of NEMESIS */
int log_msg(const char *fmt, ...) { return 0; }
int read_file(const char *p, char *b, size_t n) { return -1; }
int is_file(const char *p) { return access(p, F_OK) == 0; }
int mkdir_p(const char *p, mode_t m) { return strncmp(p, "out/", 4) ? 0 : mkdir(p, m); }
int usb0_mounted(void) { return now >= mount_at; }
int copy_file(const char *a, const char *b, mode_t m) { return -1; }
int write_file(const char *p, const char *data, mode_t m) {
    const char *detail = strchr(data, '\n');
    char line[256];
    if (!strstr(p, "NEMESIS-status")) return 0;
    snprintf(line, sizeof(line), "%.*s", (int)strcspn(detail + 1, "\n"), detail + 1);
    event(line);
    return 0;
}
int spawn_am(char *const av[]) {
    event(av[0]);
    return 0;
}
/* not reached: the copy fails first */
int run_cmd_capture(const char *c, char *o, size_t n) { return -1; }
int ver_valid(const char *v) { return 0; }
int ver_cmp(const char *a, const char *b) { return 0; }
void ini_free(ini_file *i) {}
int zip_check(const char *z) { return -1; }
int load_zip_meta(const char *z, ini_file *i, pkg_meta *m) { return -1; }
int cmd_update(int c, char **v) { return 1; }
const char *update_refusal(void) { return ""; }
void real_reboot(const char *v) {}
int __system_property_set(const char *n, const char *v) { return 0; }

#define sleep tick
#define rename move
#define fork beside
#ifndef INSTALL_C
#define INSTALL_C "../native/install.c"
#endif
#include INSTALL_C
#undef sleep
#undef rename
#undef fork

static void run(const char *what, int at, int pkg, const char *want) {
    if (system("rm -rf out/usb-install && mkdir -p out/usb-install") != 0) exit(2);
    now = in_child = moved = list_early = 0;
    seen[0] = '\0';
    mount_at = at;
    with_pkg = pkg;
    plug();
    cmd_usb_install(0, NULL);
    if (!strcmp(seen, want) && (pkg ? moved_right() : !moved)) {
        passed++;
        return;
    }
    failed++;
    fprintf(stderr, "FAIL: %s\n  got  %s\n  want %s\n  %d files moved%s\n", what, seen, want, moved,
            list_early ? ", a list before the tars" : "");
}

#define COPY "move > Copying the NEMESIS package from the USB stick > am > Could not read the package from the USB stick > am"
#define WAIT "Waiting for a USB stick with the NEMESIS package"
#define NOPKG "No NEMESIS package found on the USB stick"

int main(void) {
    run("in at the start: said before the files are moved, and nothing before the move waits for am", 0, 1,
        "USB stick detected > " COPY);
    run("mounted later: said before the files are moved", 7, 1, WAIT " > USB stick detected > " COPY);
    run("a stick without the package", 0, 0, "USB stick detected > " NOPKG " > " NOPKG " > am");
    run("no stick", 100000, 0,WAIT " > No USB stick detected > am");
    if (in_child != 1) {
        failed++;
        fprintf(stderr, "FAIL: the screen is raised once beside the wait, not %d times\n", in_child);
    }
    printf("usb-install: %d passed, %d failed\n", passed, failed);
    return failed != 0;
}
