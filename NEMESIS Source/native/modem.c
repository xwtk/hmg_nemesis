#include "nemesis.h"

/* Manager's "Use built-in modem for network services", for apps: while it is off, the Android apps
 * that NEMESIS packages installed, and the Manager itself, get REJECT on the modem's interfaces.
 * Wi-Fi and hotspots are not touched. The watchdog calls modem_tick() every loop; it acts every
 * MODEM_SEC, and puts the rules back when the stock firewall or netd took them out.
 *   OUTPUT -> NEM_MODEM: one "-o <iface>+ -j NEM_MODEM_APPS" per modem interface name
 *   NEM_MODEM_APPS: one "-m owner --uid-owner <uid> -j REJECT" per app
 * The stock kernel has no xt_owner; xt_qtaguid provides the owner match (as for netd). */

/* tests/modem_host_test.sh sets these to a temp dir and tests/fake_iptables.py */
#ifndef MODEM_SEC
#define MODEM_SEC 10
#define MODEM_RETRY_SEC 300
#define MODEM_PREFS "/data/data/com.nemesis.manager/shared_prefs/network.xml"
#define PACKAGES_LIST "/data/system/packages.list"
#define IPT4 "/system/bin/iptables"
#define IPT6 "/system/bin/ip6tables"
#endif
#define MODEM_PREF_ON "name=\"use_telematics\" value=\"true\""
#define MANAGER_PKG "com.nemesis.manager"
#define MODEM_MAX_UIDS 64
#define FIRST_APP_UID 10000

/* the Manager's UpdateRule.SIM_IFACES. clat is what Android puts on top of a modem that only has IPv6: the apps'
 * IPv4 goes out there, and it is Android's own process that then uses the modem */
static const char *const sim_ifaces[] = { "rmnet", "ccmni", "pdp", "ppp", "wwan", "qmi", "cdma", "uwbr", "clat" };
#define N_IFACES ((int)(sizeof(sim_ifaces) / sizeof(sim_ifaces[0])))

static const char *const ipt_bin[2] = { IPT4, IPT6 };

/* uid of an Android package in packages.list ("name uid ..."), or -1 */
static int app_uid(const char *list, const char *pkg) {
    size_t l = strlen(pkg);
    const char *p = list;
    while (p && *p) {
        if (!strncmp(p, pkg, l) && p[l] == ' ') return atoi(p + l + 1);
        p = strchr(p, '\n');
        if (p) p++;
    }
    return -1;
}

/* Sorted, distinct app uids (never below FIRST_APP_UID: a system uid would block Android itself). */
static int wanted_uids(int *uids) {
    static char names[16384], list[262144];
    char *p, *nl;
    int n = 0, i, j;
    if (read_file(PACKAGES_LIST, list, sizeof(list)) <= 0) return 0;
    pkg_android_apps(names, sizeof(names) - sizeof(MANAGER_PKG) - 2);
    strcat(names, MANAGER_PKG "\n");
    for (p = names; *p && n < MODEM_MAX_UIDS; p = nl + 1) {
        int u;
        if (!(nl = strchr(p, '\n'))) break;
        *nl = 0;
        u = app_uid(list, p);
        if (u < FIRST_APP_UID) continue;
        for (i = 0; i < n && uids[i] < u; i++) {
        }
        if (i < n && uids[i] == u) continue;
        for (j = n; j > i; j--) uids[j] = uids[j - 1];
        uids[i] = u;
        n++;
    }
    return n;
}

/* Manager's switch, from its own preferences file (root reads it; no copy to keep in step). Off when absent. */
static int modem_allowed(void) {
    char buf[4096];
    return read_file(MODEM_PREFS, buf, sizeof(buf)) > 0 && strstr(buf, MODEM_PREF_ON) != NULL;
}

static int count_lines(const char *out, const char *line) {
    int n = 0;
    const char *p;
    for (p = out; (p = strstr(p, line)); p += strlen(line))
        if (p == out || p[-1] == '\n') n++;
    return n;
}

/* 1 when the chains and the OUTPUT jump hold n app rules; 0 when they hold something else;
 * -1 when NEM_MODEM does not exist; -2 when the table could not be read. One listing of the whole
 * table: one process every MODEM_SEC, not a shell and three. A table too big for the buffer is read
 * chain by chain, as before. */
static int rules_state(int v6, int n) {
    static char out[65536];
    char cmd[256];
    snprintf(cmd, sizeof(cmd), "exec %s -S", ipt_bin[v6]);
    run_cmd_capture(cmd, out, sizeof(out));
    if (strlen(out) >= sizeof(out) - 1) {
        snprintf(cmd, sizeof(cmd), "%s -S OUTPUT; %s -S NEM_MODEM; %s -S NEM_MODEM_APPS",
                 ipt_bin[v6], ipt_bin[v6], ipt_bin[v6]);
        run_cmd_capture(cmd, out, sizeof(out));
    }
    if (!count_lines(out, "-P OUTPUT ")) return -2; /* any good listing has OUTPUT's policy */
    if (!count_lines(out, "-N NEM_MODEM\n")) return -1;
    return count_lines(out, "-A OUTPUT -j NEM_MODEM\n") == 1
           && count_lines(out, "-A NEM_MODEM -o ") == N_IFACES
           && count_lines(out, "-A NEM_MODEM_APPS ") == n;
}

static void ipt(int v6, const char *args) {
    char cmd[256];
    snprintf(cmd, sizeof(cmd), "%s %s >/dev/null 2>&1", ipt_bin[v6], args);
    run_cmd(cmd);
}

static void rules_down(int v6) {
    int i;
    for (i = 0; i < 8; i++) ipt(v6, "-D OUTPUT -j NEM_MODEM");
    ipt(v6, "-F NEM_MODEM");
    ipt(v6, "-X NEM_MODEM");
    ipt(v6, "-F NEM_MODEM_APPS");
    ipt(v6, "-X NEM_MODEM_APPS");
}

static void rules_up(int v6, const int *uids, int n) {
    char a[160];
    int i;
    rules_down(v6);
    ipt(v6, "-N NEM_MODEM_APPS");
    for (i = 0; i < n; i++) {
        snprintf(a, sizeof(a), "-A NEM_MODEM_APPS -m owner --uid-owner %d -j REJECT", uids[i]);
        ipt(v6, a);
    }
    ipt(v6, "-N NEM_MODEM");
    for (i = 0; i < N_IFACES; i++) {
        snprintf(a, sizeof(a), "-A NEM_MODEM -o %s+ -j NEM_MODEM_APPS", sim_ifaces[i]);
        ipt(v6, a);
    }
    ipt(v6, "-I OUTPUT 1 -j NEM_MODEM");
}

void modem_tick(void) {
    static long next, retry_at[2];
    static char applied[2][MODEM_MAX_UIDS * 8 + 8];
    static int gone[2]; /* nothing to keep off and no NEM_MODEM left: no need to list the table */
    int uids[MODEM_MAX_UIDS], n = 0, v6, i;
    char want[sizeof(applied[0])];
    long now = mono_now();
    size_t o = 0;
    static int booted;
    /* KitKat's iptables takes no lock: writing while netd sets up its chains at boot can silently drop
     * netd's rules, which netd never restores. Start once Android has finished booting; stay on after
     * (NEMESIS clears sys.boot_completed for a moment around every pm install). */
    if (!booted && !(booted = framework_up())) return;
    if (now < next) return;
    next = now + MODEM_SEC;
    if (!modem_allowed()) n = wanted_uids(uids);
    want[0] = 0;
    for (i = 0; i < n; i++) o += snprintf(want + o, sizeof(want) - o, "%d,", uids[i]);
    for (v6 = 0; v6 < 2; v6++) {
        int st;
        if (!n && gone[v6]) continue;
        st = rules_state(v6, n);
        if (!n) {
            if (st >= 0) {
                rules_down(v6);
                log_msg("modem: apps may use the built-in modem (%s)", v6 ? "ipv6" : "ipv4");
            } else if (st == -1) {
                gone[v6] = 1;
            }
            applied[v6][0] = 0;
            continue;
        }
        gone[v6] = 0;
        if (st == 1 && !strcmp(applied[v6], want)) continue;
        if (!strcmp(applied[v6], want) && now < retry_at[v6]) continue;
        rules_up(v6, uids, n);
        snprintf(applied[v6], sizeof(applied[v6]), "%s", want);
        if (rules_state(v6, n) == 1) {
            retry_at[v6] = 0;
            log_msg("modem: %d app(s) kept off the built-in modem (%s, uids %s)", n, v6 ? "ipv6" : "ipv4", want);
        } else {
            /* shortcut: no owner match or no ip6tables gives a log line every MODEM_RETRY_SEC, not a fallback */
            retry_at[v6] = now + MODEM_RETRY_SEC;
            log_msg("modem: %s rules for uids %s did not take; retry in %ds", v6 ? "ipv6" : "ipv4", want,
                    MODEM_RETRY_SEC);
        }
    }
}
