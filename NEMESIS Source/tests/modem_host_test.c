/*
 * Host test for native/modem.c against tests/fake_iptables.py. Host only: the 260507 lab's kernel
 * has no netfilter. Run tests/modem_host_test.sh, which sets the paths below to a temp dir.
 */
#include "../native/modem.c"

#include <stdarg.h>
#include <time.h>

static char dir[512];
static int fails, logs, ipt_runs, fail_reads;

int read_file(const char *path, char *buf, size_t cap) {
    FILE *f = fopen(path, "rb");
    size_t n;
    buf[0] = 0;
    if (!f) return -1;
    n = fread(buf, 1, cap - 1, f);
    buf[n] = 0;
    fclose(f);
    return (int)n;
}

int run_cmd(const char *cmd) {
    int st;
    if (strstr(cmd, "iptables")) ipt_runs++;
    st = system(cmd);
    return WIFEXITED(st) ? WEXITSTATUS(st) : 1;
}

int run_cmd_capture(const char *cmd, char *out, size_t cap) {
    FILE *p = popen(cmd, "r");
    char rest[4096];
    size_t n = 0;
    if (strstr(cmd, "iptables")) ipt_runs++;
    out[0] = 0;
    if (fail_reads && strstr(cmd, " -S")) { /* as iptables when it cannot read the table */
        fail_reads--;
        if (p) pclose(p);
        snprintf(out, cap, "iptables: Resource temporarily unavailable.\n");
        return 4;
    }
    if (!p) return -1;
    n = fread(out, 1, cap - 1, p);
    out[n] = 0;
    while (fread(rest, 1, sizeof(rest), p) > 0) {
    }
    return pclose(p);
}

long mono_now(void) {
    struct timespec t;
    clock_gettime(CLOCK_MONOTONIC, &t);
    return (long)t.tv_sec;
}

int log_msg(const char *fmt, ...) {
    va_list ap;
    logs++;
    va_start(ap, fmt);
    fputs("  log: ", stdout);
    vprintf(fmt, ap);
    putchar('\n');
    va_end(ap);
    return 0;
}

static int booted;
int framework_up(void) {
    return booted;
}

void pkg_android_apps(char *out, size_t cap) {
    char p[600];
    snprintf(p, sizeof(p), "%s/apps", dir);
    read_file(p, out, cap);
}

static void put(const char *name, const char *text) {
    char p[600];
    FILE *f;
    snprintf(p, sizeof(p), "%s/%s", dir, name);
    f = fopen(p, "w");
    fputs(text, f);
    fclose(f);
}

static const char *dump(int v6, const char *chain) {
    static char out[8192];
    char cmd[256];
    snprintf(cmd, sizeof(cmd), "%s -S %s 2>/dev/null", ipt_bin[v6], chain);
    run_cmd_capture(cmd, out, sizeof(out));
    return out;
}

static void check(int ok, const char *what) {
    printf("%s: %s\n", ok ? "OK" : "FAIL", what);
    if (!ok) fails++;
}

int main(void) {
    snprintf(dir, sizeof(dir), "%s", getenv("W"));
    put("packages.list", "com.a 10050 0 /data/data/com.a default 3003\n"
                         "com.nemesis.manager 10209 0 /data/data/com.nemesis.manager default 3003\n"
                         "com.sys 1000 0 /data/data/com.sys platform none\n");
    put("apps", "com.a\ncom.sys\ncom.missing\ncom.a\n");

    modem_tick();
    check(!dump(0, "NEM_MODEM_APPS")[0] && !strstr(dump(0, "OUTPUT"), "NEM_MODEM"),
          "nothing written before Android finished booting (netd is setting up its own rules)");
    booted = 1;
    modem_tick();
    booted = 0; /* NEMESIS clears sys.boot_completed around pm install; that must not take the rules down */
    check(strstr(dump(0, "OUTPUT"), "-A OUTPUT -j NEM_MODEM\n") != NULL, "modem off: OUTPUT jumps to NEM_MODEM");
    check(strstr(dump(0, "NEM_MODEM"), "-A NEM_MODEM -o rmnet+ -j NEM_MODEM_APPS") != NULL
              && strstr(dump(0, "NEM_MODEM"), "-A NEM_MODEM -o ppp+ -j NEM_MODEM_APPS") != NULL,
          "the modem's interfaces lead to the app rules");
    check(strstr(dump(0, "NEM_MODEM"), "-A NEM_MODEM -o clat+ -j NEM_MODEM_APPS") != NULL,
          "so does IPv4 over a modem that only has IPv6");
    check(!strcmp(dump(0, "NEM_MODEM_APPS"), "-N NEM_MODEM_APPS\n"
                                              "-A NEM_MODEM_APPS -m owner --uid-owner 10050 -j REJECT\n"
                                              "-A NEM_MODEM_APPS -m owner --uid-owner 10209 -j REJECT\n"),
          "a package's app and the Manager, once each; no system uid, no unknown app");
    check(strstr(dump(1, "NEM_MODEM_APPS"), "--uid-owner 10050") != NULL, "the same for IPv6");

    {
        int before = logs;
        modem_tick();
        check(logs == before, "rules in place: a tick reads the table and changes nothing");
    }

    {
        char cmd[700];
        snprintf(cmd, sizeof(cmd), "%s -D OUTPUT -j NEM_MODEM", ipt_bin[0]);
        run_cmd(cmd);
    }
    modem_tick();
    check(strstr(dump(0, "OUTPUT"), "-A OUTPUT -j NEM_MODEM\n") != NULL, "a jump the stock firewall took out comes back");

    {
        /* netd's and other packages' chains share the table: they must not change the count, and a table
         * bigger than the buffer is still checked (chain by chain). iptables lists user chains by name, so
         * A_FILL comes before NEM_MODEM: a cut listing would miss the rules. */
        FILE *f;
        char p[600], cmd[700];
        int i, before;
        snprintf(p, sizeof(p), "%s/4.json", dir);
        f = fopen(p, "r");
        if (f) {
            static char t[1 << 20];
            size_t n = fread(t, 1, sizeof(t) - 1, f);
            fclose(f);
            t[n] = 0;
            f = fopen(p, "w");
            fprintf(f, "{\"oem_out\": [\"-o rmnet+ -j ACCEPT\"], \"A_FILL\": [");
            for (i = 0; i < 1500; i++) fprintf(f, "%s\"-m owner --uid-owner %d -j RETURN\"", i ? ", " : "", 20000 + i);
            fprintf(f, "], %s", t + 1);
            fclose(f);
        }
        before = logs;
        modem_tick();
        check(logs == before, "a table bigger than the buffer, rules in place: nothing rewritten");
        snprintf(cmd, sizeof(cmd), "%s -D OUTPUT -j NEM_MODEM", ipt_bin[0]);
        run_cmd(cmd);
        modem_tick();
        check(strstr(dump(0, "OUTPUT"), "-A OUTPUT -j NEM_MODEM\n") != NULL,
              "a table bigger than the buffer: a jump taken out still comes back");
    }

    put("apps", "");
    modem_tick();
    check(!strcmp(dump(0, "NEM_MODEM_APPS"), "-N NEM_MODEM_APPS\n"
                                              "-A NEM_MODEM_APPS -m owner --uid-owner 10209 -j REJECT\n"),
          "package uninstalled: only the Manager is left");

    put("network.xml", "<map>\n    <boolean name=\"use_telematics\" value=\"true\" />\n</map>\n");
    modem_tick();
    check(!dump(0, "NEM_MODEM")[0] && !dump(0, "NEM_MODEM_APPS")[0] && !strstr(dump(0, "OUTPUT"), "NEM_MODEM"),
          "modem on: chains and jump gone");
    check(!dump(1, "NEM_MODEM")[0], "modem on: IPv6 gone too");
    {
        int before;
        modem_tick(); /* sees that nothing is left */
        before = ipt_runs;
        modem_tick();
        modem_tick();
        check(ipt_runs == before, "modem on, nothing left to take out: later ticks run no iptables");
    }

    put("network.xml", "<map>\n    <boolean name=\"use_telematics\" value=\"false\" />\n</map>\n");
    modem_tick();
    check(strstr(dump(0, "OUTPUT"), "-A OUTPUT -j NEM_MODEM\n") != NULL, "modem off again: rules back");

    /* a listing that fails is not a table without the chains: the next tick still takes them out */
    put("network.xml", "<map>\n    <boolean name=\"use_telematics\" value=\"true\" />\n</map>\n");
    fail_reads = 2;
    modem_tick();
    check(dump(0, "NEM_MODEM")[0] && dump(1, "NEM_MODEM")[0], "modem on, the tables could not be read: nothing taken out yet");
    modem_tick();
    check(!dump(0, "NEM_MODEM")[0] && !dump(1, "NEM_MODEM")[0], "the next tick reads them and takes the rules out");

    if (fails) {
        printf("FAIL: %d modem checks\n", fails);
        return 1;
    }
    printf("ALL MODEM TESTS PASSED\n");
    return 0;
}
