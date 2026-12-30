/* Host test for `nemesis ota-block` (native/host.c) against a stand-in for pm that answers as Android 4.4's does. */
#include "../native/nemesis.h"

int fake_run(const char *cmd);
int fake_capture(const char *cmd, char *out, size_t cap);
#undef NEMESIS_ROOT
#define NEMESIS_ROOT "out/ota"
#define run_cmd fake_run
#define run_cmd_capture fake_capture
#include "../native/host.c"

static int listed;           /* what app_listed says of the update app */
static const char *lacks;    /* the part it does not have, or NULL */
static int down;             /* Android is not up: pm says so and exits 0 */
static int runs, wiped, fails;

/* ensure_dirs (util.c) mounts NEMESIS storage; storage.c needs the unit. */
int storage_up(void) {
    return 0;
}

int app_listed(const char *apkid) {
    return strcmp(apkid, "com.hkmc.system.app.OTAClient") ? 0 : listed;
}

int fake_run(const char *cmd) {
    if (strstr(cmd, "rm -rf /storage/upgrade/ota")) wiped++;
    return 0;
}

int fake_capture(const char *cmd, char *out, size_t cap) {
    runs++;
    out[0] = 0;
    if (down) {
        snprintf(out, cap, "Error: Could not access the Package Manager.  Is the system running?\n");
        return 0;
    }
    if (listed == 0 || (lacks && strstr(cmd, lacks))) return 137; /* it crashes, and says why in logcat only */
    snprintf(out, cap, "Component {x} new state: %s\n", strstr(cmd, "pm enable") ? "enabled" : "disabled");
    return 0;
}

static void check(int ok, const char *what) {
    if (!ok) fails++;
    printf("%s  %s\n", ok ? "ok  " : "FAIL", what);
}

static int ota(const char *sub) {
    char *argv[] = {(char *)sub};
    runs = wiped = 0;
    return cmd_ota_block(1, argv);
}

static const char *status(void) {
    static char said[32];
    int keep = dup(1), fd = open("out/ota/said", O_CREAT | O_TRUNC | O_WRONLY, 0644);
    fflush(stdout);
    dup2(fd, 1);
    ota("status");
    fflush(stdout);
    dup2(keep, 1);
    close(keep);
    close(fd);
    read_file("out/ota/said", said, sizeof(said));
    trimline(said);
    return said;
}

int main(void) {
    mkdir("out/ota", 0755);
    unlink(OTA_FLAG);

    listed = 1;
    check(!strcmp(status(), "off"), "a unit with the app: off at first");
    check(ota("on") == 0 && runs == 4 && wiped == 1 && !strcmp(status(), "on"), "on: all four parts, and what it downloaded");
    check(ota("off") == 0 && runs == 4 && !strcmp(status(), "off"), "off again");

    lacks = "TAppService";
    check(ota("on") == 0 && runs == 4 && !strcmp(status(), "on"), "an app without one part: the others are disabled");
    ota("off");
    lacks = "OTAClient"; /* every one */
    check(ota("on") == 1 && wiped == 0 && !strcmp(status(), "off"), "none of the parts: it failed, and is still off");
    lacks = NULL;

    down = 1;
    check(ota("on") == 1 && wiped == 0 && !strcmp(status(), "off"), "pm cannot reach Android but exits 0: it failed");
    down = 0;

    listed = 0;
    check(!strcmp(status(), "none"), "a unit without the app: none");
    check(ota("on") == 1 && runs == 0 && wiped == 0 && !strcmp(status(), "none"), "on there: refused, without a pm run");
    write_file(OTA_FLAG, "1\n", 0644);
    check(!strcmp(status(), "on"), "turned off before the app went: on, so it can be undone");
    unlink(OTA_FLAG);

    listed = -1;
    check(!strcmp(status(), "off") && ota("on") == 0, "the list of apps cannot be read: tried as before");
    unlink(OTA_FLAG);

    if (fails) printf("ota: %d FAILED\n", fails);
    else puts("ALL OTA TESTS PASSED");
    return fails != 0;
}
