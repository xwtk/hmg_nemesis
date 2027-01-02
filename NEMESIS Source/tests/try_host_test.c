/* Try Anyway in livepatch.c on the host: what the porter is not sure of is never cached nor put in place unasked, an
 * answer counts for its app alone, and an uninstall forgets it. Build: make test-try
 * The porter and dexopt are stand-ins; the porter's own part is in porter/test/RefCheckTest.java. */
#include "../native/nemesis.h"
#undef NEMESIS_ROOT
#undef NEMESIS_LOGS
#define T "out/try-test"
#define NEMESIS_ROOT T "/data"
#define NEMESIS_LOGS NEMESIS_ROOT "/logs"
#define execl porter_stand_in
#define run_cmd dexopt_stand_in
static int porter_stand_in(const char *path, ...);
static int dexopt_stand_in(const char *cmd);
#include "../native/livepatch.c"

#define APP "/system/app/App.odex"
#define OV NEMESIS_ROOT "/overrides/a.b"

static int failed, passed;

static void check(int ok, const char *what) {
    if (ok) {
        passed++;
        return;
    }
    failed++;
    fprintf(stderr, "FAIL: %s\n", what);
}

int __system_property_set(const char *key, const char *value) { return key && value ? 0 : -1; }

static void put(const char *path, const char *text) {
    char dir[MAX_PATH];
    parent_of(path, dir, sizeof(dir));
    mkdir_p(dir, 0755);
    if (write_file(path, text, 0644) != 0) perror(path);
}

/* As small as dex_sig, dex_to_zip and dex_whole take: a dex, in an odex with odex set. */
static void put_dex(const char *path, int odex) {
    unsigned char b[40 + 112];
    FILE *f;
    memset(b, 0, sizeof(b));
    memcpy(b, "dey\n", 4);
    put32(b + 8, 40);
    put32(b + 12, 112);
    memcpy(b + 40, "dex\n035", 8);
    put32(b + 40 + 32, 112);
    if (!(f = fopen(path, "wb"))) return;
    fwrite(odex ? b : b + 40, odex ? sizeof(b) : 112, 1, f);
    fclose(f);
}

/* A build where one member differs: refused, asked about, or accepted by its .ref. */
static int porter_stand_in(const char *path, ...) {
    char line[16384], ref[MAX_PATH], *f[20], *c;
    int n;
    if (!path || chdir(getenv("TRY_CWD")) != 0) _exit(1); /* it was in LP_DIR, and the paths here are relative */
    while (fgets(line, sizeof(line), stdin)) {
        line[strcspn(line, "\n")] = 0;
        for (n = 0, c = line; c && n < 20; n++) {
            f[n] = c;
            if ((c = strchr(c, '\t'))) *c++ = 0;
        }
        if (n != 17) printf("R fail other %d fields\n", n);
        else {
            snprintf(ref, sizeof(ref), "%s/%s/k1.ref", f[13], f[1]);
            if (!is_file(ref) && strcmp(f[16], "1")) printf("R fail other refs differ: La/B;->c()V differs\n");
            else {
                if (!is_file(ref)) {
                    snprintf(ref, sizeof(ref), "%s/.try/%s/k1.ref", f[13], f[1]);
                    put(ref, TRY_MARK "La/B;->c()V is not the same on this build\n");
                    printf("D 1\n");
                }
                put_dex(f[6], 0);
                printf("R ok same\n");
            }
        }
        fflush(stdout);
    }
    _exit(0);
}

static int dexopt_stand_in(const char *cmd) {
    char odex[MAX_PATH];
    const char *p = strstr(cmd, "--preopt '");
    if (!p || sscanf(p, "--preopt '%*[^']' '%511[^']'", odex) != 1) return 1;
    put_dex(odex, 1);
    return 0;
}

static lp_step step;

static const char *key(const char *app) {
    static char k[80];
    char v[16];
    lp_step s = step;
    snprintf(s.app, sizeof(s.app), "%s", app);
    chain_key(&s, 1, "0123456789abcdef0123456789abcdef", k, sizeof(k), v, sizeof(v));
    return k;
}

/* One port of App in a worker: its state in the plan. */
static const char *port(int mode) {
    static lp_tgt tg;
    int ok, s;
    memset(&tg, 0, sizeof(tg));
    snprintf(tg.t, sizeof(tg.t), APP);
    snprintf(tg.md5, sizeof(tg.md5), "0123456789abcdef0123456789abcdef");
    tg.size = 4096;
    pn = 1;
    memset(&plan[0], 0, sizeof(plan[0]));
    snprintf(plan[0].target, sizeof(plan[0].target), APP);
    snprintf(plan[0].nkey, sizeof(plan[0].nkey), "%s", key("App"));
    snprintf(plan[0].nver, sizeof(plan[0].nver), "1");
    wk[0].ch[0] = step;
    wk[0].n = 1;
    if (wk_start(&wk[0], &tg, 0, "a.b", mode, 0) != 0) return "not started";
    s = wk_wait(mode, &ok, -1);
    if (wk_done(s, ok, mode, "a.b", T "/job.log") != 0) wk_kill(T "/job.log");
    return plan[0].state;
}

static int cached(const char *kind) {
    char p[MAX_PATH];
    cpath(kind, key("App"), p, sizeof(p));
    return is_file(p);
}

int main(void) {
    char was[80], other[80], cwd[MAX_PATH];
    if (system("rm -rf " T) != 0 || !getcwd(cwd, sizeof(cwd))) return 1;
    setenv("TRY_CWD", cwd, 1);
    lp_dirs();
    mkdir_p(NEMESIS_LOGS, 0755);
    put(LP_ENGINE "/porter.jar", "stand-in");
    put(T "/pack/ref/App.zip", "patch");
    snprintf(lower_dir, sizeof(lower_dir), T "/stock"); /* the job's view of /system */
    lower_refs = 1;
    mkdir_p(T "/stock/app", 0755);
    put_dex(T "/stock/app/App.odex", 1);
    step.kind = 2;
    snprintf(step.id, sizeof(step.id), "a.b");
    snprintf(step.app, sizeof(step.app), "App");
    snprintf(step.name, sizeof(step.name), "A");
    snprintf(step.dir, sizeof(step.dir), T "/pkg");
    snprintf(step.path, sizeof(step.path), T "/pack");
    snprintf(was, sizeof(was), "%s", key("App"));
    snprintf(other, sizeof(other), "%s", key("Other"));

    check(!strcmp(port(MODE_REPAIR), "failed"), "a repair has nobody to ask: it fails");
    check(!is_dir(OV "/.try"), "and leaves nothing to accept");

    check(!strcmp(port(MODE_INSTALL), "unsure"), "an install asks");
    check(is_file(OV "/.try/App/k1.ref") && !is_dir(OV "/App"), "what differs waits for the answer");
    check(!strcmp(key("App"), was), "and changes no key before it");
    check(!cached("dex"), "its dex is not cached");
    lp_discard("a.b");
    check(!cached("out"), "nor its output, by a Delete");

    port(MODE_INSTALL);
    lp_try("a.b", 0);
    check(!is_dir(OV), "without a yes it is forgotten");

    port(MODE_INSTALL);
    lp_try("a.b", 1);
    check(is_file(OV "/App/k1.ref") && !is_dir(OV "/.try"), "a yes keeps it");
    check(strcmp(key("App"), was) != 0, "the app is ported again");
    check(!strcmp(key("Other"), other), "the package's other apps are not");
    check(!strcmp(port(MODE_INSTALL), "done"), "and goes in");
    check(cached("dex"), "accepted, it is cached");
    check(!strcmp(port(MODE_REPAIR), "done"), "a repair takes it from then on");

    put(OV "/App/k2.ref", "");
    put(OV "/App/k3.smali", ".method c()V\n.end method\n");
    try_drop("a.b");
    check(!is_file(OV "/App/k1.ref"), "an uninstall forgets what was accepted");
    check(is_file(OV "/App/k2.ref") && is_file(OV "/App/k3.smali"), "but not a developer's overrides");
    unlink(OV "/App/k2.ref");
    unlink(OV "/App/k3.smali");
    check(!strcmp(key("App"), was) && !cached("dex"), "so a new install asks again");

    printf("try: %d passed, %d failed\n", passed, failed);
    return failed != 0;
}
