/* The USB handler's loop on the host (native/usb.c): drives that go in and out, and when it asks. Build: make test-usb-handler
 * The drive is two folders, time passes only while the handler sleeps, and `am` writes down what it was to start. */
#include "../native/nemesis.h"

#include <dirent.h>
#include <setjmp.h>
#include <signal.h>
#include <stdarg.h>
#include <sys/mount.h>
#include <sys/system_properties.h>
#include <sys/wait.h>

#undef USB0
#undef USB0_MNT
#undef SESSION_DIR
#undef NEMESIS_LOGS
#define OUT "out/usb-handler"
#define USB0 OUT "/fuse"
#define USB0_MNT OUT "/raw"
#define SESSION_DIR OUT "/session"
#define NEMESIS_LOGS OUT "/logs"

static long long now;  /* ms */
static int booted, raw, fuse, server; /* booted: sys.boot_completed. server: system_server runs */
static int boot_anim, syswrite;
static const char *name = "A"; /* of the package on the drive */
static const char *meta_v = "1.2"; /* and the version of its NEMESIS.data */
static char named[64];         /* what the question calls it */
static int own_data; /* the drive's script writes to its own descriptor */
static int told, deaf, unsure, looks, waits; /* deaf: nothing is told */
static int answer_in;  /* ms from a question to the file with its answer, 0: nobody answers, -1: before `am` has ended */
static const char *answer;
static long long answer_at;
static char seen_text[4096], logged[8192];
static jmp_buf am_over, over;

static void note(const char *what) {
    size_t n = strlen(seen_text);
    snprintf(seen_text + n, sizeof(seen_text) - n, "%s%.1f %s", n ? " > " : "", (double)now / 1000, what);
}

/* ---- What happens, by the clock ---- */

enum { RAW, FUSE, FUSE_OFF, OFF, DATA, NO_DATA, BEHIND, FLAG, UP, DOWN, DIES, STARTS, AGAIN, FORGET, BACK, LOST, END };
typedef struct {
    int at, what; /* at: ms. AGAIN: a file on the drive is written, and every 50 ms from then on. FORGET: the kernel drops
                   * what it had read of it, and a file on FAT that is not watched gets another inode number. BACK: the
                   * drive came out and is in again, all between two looks. LOST: unmounted; in again its file has the same
                   * number, as on NTFS */
    const char *text;
} step;

static const step *script;
static long long server_from; /* when system_server last started */
static long long again;

/* A folder that is not mounted has another name. */
static void mounted(int *on, int now_on, const char *dir) {
    char off[64];
    snprintf(off, sizeof(off), "%s.off", dir);
    if (*on != now_on && rename(now_on ? off : dir, now_on ? dir : off) != 0) exit(2);
    *on = now_on;
}

static int places = 2; /* 1: written at USB0_MNT, and USB0 does not show it yet */
static void put(const char *name, const char *text) {
    char p[128], tmp[136];
    int i;
    FILE *f;
    for (i = 0; i < places; i++) {
        snprintf(p, sizeof(p), "%s%s/%s", i ? USB0 : USB0_MNT, (i ? fuse : raw) ? "" : ".off", name);
        snprintf(tmp, sizeof(tmp), "%s.new", p);
        if (!text) {
            unlink(p);
            continue;
        }
        if ((f = fopen(tmp, "w")) == NULL) exit(2);
        fputs(text, f);
        fclose(f);
        rename(tmp, p); /* another file each time: another inode */
    }
}

static ino_t watched;

static void other_numbers(int all) {
    static const char *const at[] = {USB0_MNT, USB0};
    int i;
    for (i = 0; i < 2; i++) {
        char p[128], cmd[600];
        struct stat st;
        snprintf(p, sizeof(p), "%s/NEMESIS.data", at[i]);
        snprintf(cmd, sizeof(cmd), "cp -p %s %s.new && mv %s.new %s", p, p, p, p);
        if (stat(p, &st) == 0 && (all || st.st_ino != watched) && system(cmd) != 0) exit(2);
    }
}

/* 1: something tells of it, a mount or a file on the drive. */
static int happen(const step *s) {
    switch (s->what) {
    case RAW: mounted(&raw, 1, USB0_MNT); return 1;
    case FUSE: mounted(&fuse, 1, USB0); return 1;
    case FUSE_OFF: mounted(&fuse, 0, USB0); return 1;
    case OFF:
        mounted(&raw, 0, USB0_MNT);
        mounted(&fuse, 0, USB0);
        put("NEMESIS.data", NULL);
        return 1;
    case DATA: put("NEMESIS.data", s->text); return raw || fuse;
    case NO_DATA: put("NEMESIS.data", NULL); return raw || fuse;
    case BEHIND:
        places = 1;
        put("NEMESIS.data", s->text);
        places = 2;
        return raw;
    case FLAG: put("NEMESIS.emergency", ""); return raw || fuse;
    case UP: booted = 1; boot_anim = 0; return 0;
    case DOWN: booted = 0; return 0;
    case DIES: server = 0; return 0; /* sys.boot_completed stays */
    case STARTS:
        server = boot_anim = 1;
        server_from = now;
        return 0;
    case AGAIN: again = now; return 1;
    case FORGET: other_numbers(0); return 0;
    case BACK: other_numbers(1); return 1;
    case LOST:
        mounted(&raw, 0, USB0_MNT);
        mounted(&fuse, 0, USB0);
        return 1;
    default: longjmp(over, 1);
    }
}

static void write_answer(void) {
    FILE *f = fopen(SESSION_DIR "/reply", "w");
    if (!f) exit(2);
    fputs(answer, f);
    fclose(f);
    answer_at = 0;
}

/* ms pass, or fewer when stop is set and something is told. */
static void pass(long ms, int stop) {
    long long end = now + ms;
    while (!(stop && told)) {
        long long t = script->at;
        int ans = answer_at && answer_at < t, wr = again && again + 50 < t && !ans;
        if (ans) t = answer_at;
        if (wr) t = again + 50;
        if (t > end) {
            now = end;
            return;
        }
        if (t > now) now = t;
        if (ans) {
            write_answer();
            told = !deaf;
        } else if (wr) {
            again = t;
            told = 1;
        } else if (happen(script++) && !deaf) {
            told = 1;
        }
    }
}

/* ---- wake.c ---- */

void rest_ms(long ms) { pass(ms, 0); }
void wake_mounts(void) {}
void wake_dir(const char *dir) {
    struct stat st;
    looks += !strcmp(dir, USB0);
    if (stat(dir, &st) == 0 && S_ISREG(st.st_mode)) watched = st.st_ino;
}
int wake_sure(void) { return !unsure; }
void wake_unsure(const char *why) { log_msg("unsure: %s", why); unsure = 1; }
int wake_wait(long ms) {
    int t;
    waits++;
    pass(ms, 1);
    t = told;
    told = 0;
    return t;
}

/* ---- What usb.c asks of the rest of NEMESIS ---- */

int log_msg(const char *fmt, ...) {
    size_t n = strlen(logged);
    va_list ap;
    va_start(ap, fmt);
    vsnprintf(logged + n, sizeof(logged) - n - 1, fmt, ap);
    va_end(ap);
    strcat(logged, "\n");
    return 0;
}
int framework_up(void) { return booted; }
int usb0_mounted(void) { return raw || fuse; }
int is_file(const char *p) {
    struct stat st;
    if (!strncmp(p, USB0 "/", strlen(USB0 "/")) && !fuse) return 0;
    if (!strncmp(p, USB0_MNT "/", strlen(USB0_MNT "/")) && !raw) return 0;
    return stat(p, &st) == 0 && S_ISREG(st.st_mode);
}
int is_dir(const char *p) { (void)p; return 0; }
int path_exists(const char *p) { (void)p; return 0; }
int mkdir_p(const char *p, mode_t m) { return mkdir(p, m); }
int set_mode(const char *p, mode_t m) { return chmod(p, m); }
int read_file(const char *p, char *b, size_t cap) {
    FILE *f = fopen(p, "r");
    size_t n;
    if (!f) return -1;
    n = fread(b, 1, cap - 1, f);
    b[n] = 0;
    fclose(f);
    return (int)n;
}
int log_append(const char *p, const char *line) {
    char b[256];
    (void)p;
    snprintf(b, sizeof(b), "[%.*s]", (int)strcspn(line, "\n"), line);
    note(b);
    return 0;
}
long mono_now(void) { return (long)(now / 1000); }
long long mono_ms(void) { return now; }
int ensure_dirs(void) { return 0; }
long proc_age_sec(pid_t pid) { (void)pid; return (long)((now - server_from) / 1000); }
int proc_cmdline_has(pid_t pid, const char *w) { (void)pid; (void)w; return server; }
int run_script(const char *s, const char *cwd, const char *uid) {
    (void)s;
    (void)cwd;
    (void)uid;
    note("run");
    if (own_data) put("NEMESIS.data", "[nemesis]\ntype=execute\npath=a.sh\nran=1\n");
    return 0;
}
int run_cmd(const char *c) { (void)c; note("update"); return 0; }
int run_cmd_capture(const char *c, char *o, size_t n) { (void)c; snprintf(o, n, "queued"); note("queue"); return 0; }
int zip_extract_file(const char *z, const char *m, char *o, size_t n) {
    (void)z;
    (void)m;
    snprintf(o, n, "[nemesis]\nid=a.b\nname=%s\npackage-version=1.0\nversion=%s\n", name, meta_v);
    return 0;
}
int load_zip_meta(const char *z, ini_file *i, pkg_meta *m) {
    (void)z;
    memset(i, 0, sizeof(*i));
    memset(m, 0, sizeof(*m));
    strcpy(m->id, CORE_ID);
    strcpy(m->pkg_ver, "9.0");
    return 0;
}
int pkg_find(const char *id, pkg_rec *r) { (void)id; (void)r; return -1; }
int zip_syswrite(const char *z, const char *v) { (void)z; (void)v; return syswrite; }
int update_unfinished(void) { return 0; }
int usb_installed_stick(const char *z) { (void)z; return 0; }
void usb_installed_start(void) {}
/* `nemesis remount`, `root`: not run here */
int remount_system(int rw) { (void)rw; return 0; }
void lp_step_aside(const char *w) { (void)w; }
void lp_step_back(const char *w) { (void)w; }
int qname_split(const char *q, char *a, size_t n, char *b, size_t m) { (void)q; (void)a; (void)n; (void)b; (void)m; return -1; }
int __system_property_set(const char *n, const char *v) { (void)n; (void)v; return 0; }
static int prop_get(const char *n, char *v) {
    if (strcmp(n, "service.bootanim.exit")) return __system_property_get(n, v);
    strcpy(v, boot_anim ? "0" : "1");
    return 1;
}

/* `am`: the question it was to show, by its nemesis_mode, or what else it starts. */
static int ran(char *const av[]) {
    const char *what = av[3];
    int i;
    for (i = 0; av[i]; i++) {
        if (!strcmp(av[i], "nemesis_mode")) what = av[i + 1];
        if (!strcmp(av[i], "nemesis_name")) snprintf(named, sizeof(named), "%s", av[i + 1]);
    }
    note(strrchr(what, '/') ? strrchr(what, '/') + 2 : what);
    if (answer_in > 0 && !strchr(what, '/')) answer_at = now + answer_in;
    if (answer_in < 0 && !strchr(what, '/')) {
        write_answer();
        if (strcmp(answer, "manager")) answer_in = 3400; /* the next one in its time */
    }
    return 0;
}

#define __system_property_get(n, v) prop_get(n, v)
#define fork() (setjmp(am_over) ? 4711 : 0)
#define alarm(s) ((void)0)
#define execv(p, av) (ran(av), longjmp(am_over, 1))
#define waitpid(p, st, f) ((void)(st))
#define opendir(p) (strcmp(p, "/proc") ? NULL : opendir(p))
#include "../native/usb.c"
#undef __system_property_get
#undef fork
#undef alarm
#undef execv
#undef waitpid
#undef opendir

static int failed, passed;
static const char *say = "yes"; /* the answer to every question */
static int say_in = 3400;       /* ms after it */

/* up: Android runs at the start. log: what the log has to say, if anything; "!x" that it does not say x. */
static void run(const char *name, int up, const step *s, const char *want, const char *log) {
    int ok;
    if (system("rm -rf " OUT " && mkdir -p " OUT "/raw.off/p " OUT "/fuse.off/p " OUT "/session && cd " OUT
               " && touch raw.off/a.sh fuse.off/a.sh raw.off/p/a.zip fuse.off/p/a.zip") != 0)
        exit(2);
    now = 1000;
    raw = fuse = 0;
    server = 1;
    booted = up;
    boot_anim = 0;
    answer = say;
    answer_in = say ? say_in : 0;
    answer_at = again = 0;
    told = unsure = looks = waits = 0;
    seen_text[0] = logged[0] = named[0] = 0;
    memset(&seen, 0, sizeof(seen));
    memset(&pace, 0, sizeof(pace));
    memset(&android, 0, sizeof(android));
    script = s;
    if (!setjmp(over)) cmd_usb_handler();
    ok = !strcmp(seen_text, want) && (!log || (*log == '!' ? !strstr(logged, log + 1) : !!strstr(logged, log)));
    if (ok) {
        passed++;
        return;
    }
    failed++;
    fprintf(stderr, "FAIL: %s\n  got  %s\n  want %s\n  the log should have \"%s\":\n%s", name, seen_text, want, log ? log : "",
            logged);
}

static void same(const char *got, const char *want) {
    if (!strcmp(got, want)) {
        passed++;
        return;
    }
    failed++;
    fprintf(stderr, "FAIL: got \"%s\", want \"%s\"\n", got, want);
}

static void at_most(int n, int got, const char *what) {
    if (got <= n) {
        passed++;
        return;
    }
    failed++;
    fprintf(stderr, "FAIL: %s: %d looks, at most %d wanted\n", what, got, n);
}

#define EXEC "[nemesis]\ntype=execute\npath=a.sh\n"
#define INST "[nemesis]\ntype=install\npath=p/a.zip\n"
#define DONE(type, path, reply) "[handled type=" type " path=" path " reply=" reply "]"

int main(void) {
    static step often[33];
    char want[1000] = "";
    int i, j;
    static const step in[] = {{5000, DATA, EXEC}, {5300, RAW, 0}, {5700, FUSE, 0}, {90000, END, 0}};
    static const step rawonly[] = {{5000, DATA, EXEC}, {5300, RAW, 0}, {30000, END, 0}};
    static const step two[] = {{5000, DATA, EXEC}, {5300, RAW, 0}, {5700, FUSE, 0}, {20300, OFF, 0},
                               {24000, DATA, INST}, {24300, RAW, 0}, {24700, FUSE, 0}, {40000, END, 0}};
    static const step pulled[] = {{5000, DATA, EXEC}, {5300, RAW, 0}, {5700, FUSE, 0}, {7300, OFF, 0},
                                  {8000, DATA, INST}, {8300, RAW, 0}, {8700, FUSE, 0}, {20000, END, 0}};
    static const step half[] = {{5000, DATA, "[nemesis]\n"}, {5300, RAW, 0}, {5400, FUSE, 0}, {6500, DATA, EXEC}, {30000, END, 0}};
    static const step stays_half[] = {{5000, DATA, "[nemesis]\n"}, {5300, RAW, 0}, {5400, FUSE, 0}, {20300, DATA, EXEC},
                                      {40000, END, 0}};
    static const step behind[] = {{5000, DATA, "[nemesis]\n"}, {5300, RAW, 0}, {5400, FUSE, 0}, {6500, BEHIND, EXEC}, {30000, END, 0}};
    static const step others[] = {{2000, RAW, 0}, {2100, FUSE, 0}, {4000, OFF, 0}, {6000, RAW, 0}, {6100, FUSE, 0}, {8000, OFF, 0},
                                  {10000, RAW, 0}, {10100, FUSE, 0}, {12000, OFF, 0}, {14000, RAW, 0}, {14100, FUSE, 0}, {16000, OFF, 0},
                                  {18000, DATA, EXEC}, {18300, RAW, 0}, {18700, FUSE, 0}, {40000, END, 0}};
    static const step late[] = {{5300, RAW, 0}, {5700, FUSE, 0}, {30300, DATA, EXEC}, {45300, NO_DATA, 0},
                                {50300, DATA, EXEC}, {60000, END, 0}};
    static const step boot[] = {{1000, DATA, EXEC}, {1000, RAW, 0}, {1000, FUSE, 0}, {12300, UP, 0}, {30000, END, 0}};
    static const step emergency[] = {{1000, DATA, EXEC}, {1000, FLAG, 0}, {5300, RAW, 0}, {5700, FUSE, 0}, {30000, END, 0}};
    static const step elist[] = {{1000, DATA, "[nemesis]\ntype=list\n"}, {1000, FLAG, 0}, {5300, RAW, 0}, {5700, FUSE, 0},
                                 {12300, UP, 0}, {30000, END, 0}};
    static const step pm[] = {{4000, DOWN, 0}, {5000, DATA, EXEC}, {5000, FLAG, 0}, {5300, RAW, 0}, {5700, FUSE, 0}, {20000, UP, 0},
                              {30000, END, 0}};
    static const step pm_between[] = {{5000, DATA, INST}, {5300, RAW, 0}, {5700, FUSE, 0}, {7000, DOWN, 0}, {20000, UP, 0}, {30000, END, 0}};
    static const step restarts[] = {{4000, DIES, 0}, {5000, DATA, EXEC}, {5000, FLAG, 0}, {5300, RAW, 0}, {5700, FUSE, 0}, {9000, STARTS, 0},
                                    {21300, UP, 0}, {40000, END, 0}};
    static const step no_anim[] = {{4000, DIES, 0}, {5000, DATA, EXEC}, {5300, RAW, 0}, {5700, FUSE, 0}, {9000, STARTS, 0}, {120000, END, 0}};
    static const step dies[] = {{4000, DIES, 0}, {5000, DATA, EXEC}, {5000, FLAG, 0}, {5300, RAW, 0}, {5700, FUSE, 0}, {90000, END, 0}};
    static const step left[] = {{5000, DATA, EXEC}, {5300, RAW, 0}, {5700, FUSE, 0}, {601000, END, 0}};
    static const step replaced[] = {{5000, DATA, EXEC}, {5300, RAW, 0}, {5700, FUSE, 0}, {7300, DATA, INST}, {9000, END, 0}};
    static const step gone_again[] = {{5000, DATA, EXEC}, {5300, RAW, 0}, {5700, FUSE, 0}, {7300, NO_DATA, 0}, {9300, DATA, INST}, {11000, END, 0}};
    static const step dies_asked[] = {{5000, DATA, EXEC}, {5000, FLAG, 0}, {5300, RAW, 0}, {5700, FUSE, 0}, {7300, DIES, 0}, {90000, END, 0}};
    static const step restarts_asked[] = {{5000, DATA, EXEC}, {5000, FLAG, 0}, {5300, RAW, 0}, {5700, FUSE, 0}, {7300, DIES, 0}, {9000, STARTS, 0},
                                          {21300, UP, 0}, {30000, END, 0}};
    static const step idle[] = {{601000, END, 0}};
    static const step stays_in[] = {{5000, DATA, EXEC}, {5300, RAW, 0}, {5700, FUSE, 0}, {21000, AGAIN, 0}, {81000, END, 0}};
    static const step forgot[] = {{5000, DATA, EXEC}, {5300, RAW, 0}, {5700, FUSE, 0}, {30000, FORGET, 0}, {60000, END, 0}};
    static const step back[] = {{5000, DATA, EXEC}, {5300, RAW, 0}, {5700, FUSE, 0}, {30000, BACK, 0}, {60000, END, 0}};
    static const step back_open[] = {{5000, DATA, EXEC}, {5300, RAW, 0}, {5700, FUSE, 0}, {7000, BACK, 0}, {60000, END, 0}};
    static const step lost[] = {{5000, DATA, EXEC}, {5300, RAW, 0}, {5700, FUSE, 0}, {7000, LOST, 0}, {7200, RAW, 0}, {7250, FUSE, 0},
                                {60000, END, 0}};
    static const step list_back[] = {{5000, DATA, "[nemesis]\ntype=list\n"}, {5300, RAW, 0}, {5700, FUSE, 0}, {7000, BACK, 0}, {60000, END, 0}};
    static const step half_lost[] = {{5000, DATA, EXEC}, {5300, RAW, 0}, {5700, FUSE, 0}, {6500, FUSE_OFF, 0}, {7500, FUSE, 0}, {60000, END, 0}};
    static const step forgot_open[] = {{5000, DATA, EXEC}, {5300, RAW, 0}, {5700, FUSE, 0}, {7000, FORGET, 0}, {60000, END, 0}};
#define ONE(name, text) static const step name[] = {{5000, DATA, text}, {5300, RAW, 0}, {5700, FUSE, 0}, {20000, END, 0}}
    ONE(inst, INST);
    ONE(list, "[nemesis]\ntype=list\n");
    ONE(open, "[nemesis]\ntype=open\n");
    ONE(update, "[nemesis]\ntype=update\npath=u.zip\n");
    ONE(no_script, "[nemesis]\ntype=execute\npath=b.sh\n");
    ONE(no_zip, "[nemesis]\ntype=install\npath=p/b.zip\n");
    ONE(outside, "[nemesis]\ntype=install\npath=../a.zip\n");
    ONE(odd, "[nemesis]\ntype=dance\n");
    static const step odd_left[] = {{5000, DATA, "[nemesis]\ntype=dance\n"}, {5300, RAW, 0}, {5700, FUSE, 0}, {90000, END, 0}};
#define RUNS "confirm_execute > 9.2 run > 9.2 result_ok > 12.7 " DONE("execute", "a.sh", "yes")

    run("a drive goes in: asked as soon as the Manager can read it", 1, in, "5.7 " RUNS, 0);
    own_data = 1;
    run("its script writes to its own descriptor: not asked again", 1, in, "5.7 " RUNS, "!changed");
    own_data = 0;
    run("it never shows up at usb0: asked after 3 s", 1, rawonly,
        "8.3 confirm_execute > 11.8 run > 11.8 result_ok > 15.3 " DONE("execute", "a.sh", "yes"), 0);
    run("two drives after each other", 1, two, "5.7 " RUNS " > 24.7 confirm_install > 28.2 queue > 28.2 PackageManagerActivity > "
        "28.2 " DONE("install", "p/a.zip", "yes"), "rearm (unmounted)");
    run("a descriptor that is still being copied", 1, half,
        "6.5 confirm_execute > 10.0 run > 10.0 result_ok > 13.5 " DONE("execute", "a.sh", "yes"), 0);
    run("completed at the first mount, while the second shows the old one", 1, behind,
        "6.5 confirm_execute > 10.0 run > 10.0 result_ok > 13.5 " DONE("execute", "a.sh", "yes"), 0);
    run("other drives went in and out just before: asked as soon", 1, others,
        "18.7 confirm_execute > 22.2 run > 22.2 result_ok > 25.7 " DONE("execute", "a.sh", "yes"), 0);
    run("one that stays incomplete, then is replaced", 1, stays_half, "7.4 invalid > 10.9 " DONE("", "", "yes") " > 20.3 confirm_execute > "
        "23.8 run > 23.8 result_ok > 27.3 " DONE("execute", "a.sh", "yes"), "rearm (descriptor changed)");
    run("a descriptor put on a drive that is in, taken off, and put on again", 1, late,
        "30.3 confirm_execute > 33.8 run > 33.8 result_ok > 37.3 " DONE("execute", "a.sh", "yes") " > 50.3 confirm_execute > "
        "53.8 run > 53.8 result_ok > 57.3 " DONE("execute", "a.sh", "yes"), "rearm (descriptor gone)");
    run("the unit is short of memory: still the same drive", 1, forgot, "5.7 " RUNS, "!rearm");
    run("the same drive out and in again between two looks: asked about again", 1, back, "5.7 " RUNS " > "
        "30.0 confirm_execute > 33.5 run > 33.5 result_ok > 37.0 " DONE("execute", "a.sh", "yes"), "rearm (descriptor changed)");
    run("the same while its question is open", 1, back_open, "5.7 confirm_execute > 7.1 " DONE("execute", "a.sh", "changed") " > "
        "7.3 confirm_execute > 10.8 run > 10.8 result_ok > 14.3 " DONE("execute", "a.sh", "yes"), "no answer (changed)");
    run("out for a moment while its question is open: one question more, and its answer counts", 1, lost,
        "5.7 confirm_execute > 7.1 " DONE("execute", "a.sh", "unmount") " > "
        "7.3 confirm_execute > 10.8 run > 10.8 result_ok > 14.3 " DONE("execute", "a.sh", "yes"), "no answer (unmount)");
    run("the same with type=list: handed over once more", 1, list_back,
        "5.7 StickService > 5.7 " DONE("list", "", "manager") " > 7.0 StickService > 7.0 " DONE("list", "", "manager"), 0);
    run("only USB0 goes for a moment: the question stays, and its answer counts", 1, half_lost, "5.7 " RUNS, "!no answer");
    run("short of memory while its question is open: the question stays", 1, forgot_open, "5.7 " RUNS, "!changed");
    run("in at start-up: waits for Android", 0, boot,
        "13.2 confirm_execute > 16.7 run > 16.7 result_ok > 20.2 " DONE("execute", "a.sh", "yes"), "android up; handling stick");
    run("an emergency drive with Android down: no question", 0, emergency, "5.7 run > 5.7 " DONE("execute", "a.sh", "recovery"), 0);
    run("an emergency drive with type=list still waits for Android", 0, elist, "12.9 StickService > 12.9 " DONE("list", "", "manager"),
        "!NEMESIS.emergency found");
    run("while an app is installed Android is still up: an emergency drive asks as well", 1, pm, "5.7 " RUNS, "!auto-confirm");
    syswrite = 1;
    run("an app is installed between two questions: the second is asked too", 1, pm_between, "5.7 confirm_install > 9.2 confirm_syswrite > "
        "12.7 queue > 12.7 PackageManagerActivity > 12.7 " DONE("install", "p/a.zip", "yes"), "!auto-confirm");
    syswrite = 0;
    run("Android restarts: the drive's question comes after it", 1, restarts,
        "21.7 confirm_execute > 25.2 run > 25.2 result_ok > 28.7 " DONE("execute", "a.sh", "yes"), "Android went down; waiting for it");
    run("Android restarts and never says that its animation has ended", 1, no_anim,
        "99.7 confirm_execute > 103.2 run > 103.2 result_ok > 106.7 " DONE("execute", "a.sh", "yes"), 0);
    run("Android is gone after it was up: an emergency drive runs", 1, dies, "25.7 run > 25.7 " DONE("execute", "a.sh", "recovery"), 0);
    run("type=install", 1, inst, "5.7 confirm_install > 9.2 queue > 9.2 PackageManagerActivity > 9.2 " DONE("install", "p/a.zip", "yes"), 0);
    name = "Tom & Jerry's (new) $1 | `x`";
    run("a name with any characters", 1, inst, "5.7 confirm_install > 9.2 queue > 9.2 PackageManagerActivity > 9.2 " DONE("install", "p/a.zip", "yes"), 0);
    same(named, name);
    name = "A";
    meta_v = "99.0";
    run("one that needs a newer NEMESIS: not asked, but said", 1, inst, "5.7 install_blocked > 9.2 " DONE("install", "p/a.zip", "yes"), "needs a newer NEMESIS (version=99.0)");
    meta_v = META_VERSION;
    run("the newest that this one reads", 1, inst, "5.7 confirm_install > 9.2 queue > 9.2 PackageManagerActivity > 9.2 " DONE("install", "p/a.zip", "yes"), 0);
    meta_v = "1.2";
    run("type=list", 1, list, "5.7 StickService > 5.7 " DONE("list", "", "manager"), 0);
    run("type=open", 1, open, "5.7 MainActivity > 5.7 " DONE("open", "", "opened"), 0);
    run("type=update without its zip", 1, update, "5.7 invalid > 9.2 " DONE("update", "u.zip", "yes"), 0);
    run("type=execute without its script: not asked, but said", 1, no_script, "5.7 invalid > 9.2 " DONE("execute", "b.sh", "yes"), "path=b.sh is not a file on the drive");
    run("type=install without its zip", 1, no_zip, "5.7 invalid > 9.2 " DONE("install", "p/b.zip", "yes"), 0);
    run("a path out of the drive", 1, outside, "5.7 invalid > 9.2 " DONE("install", "../a.zip", "yes"), 0);
    run("a type nobody knows", 1, odd, "5.7 invalid > 9.2 " DONE("dance", "", "yes"), 0);

    say = "no";
    run("No", 1, in, "5.7 confirm_execute > 9.2 " DONE("execute", "a.sh", "no"), 0);
    for (i = 0; i < 8; i++) {
        const step round[] = {{5000, DATA, EXEC}, {5300, RAW, 0}, {5700, FUSE, 0}, {9600, OFF, 0}};
        for (j = 0; j < 4; j++) {
            often[i * 4 + j] = round[j];
            often[i * 4 + j].at += i * 5000;
        }
        snprintf(want + strlen(want), sizeof(want) - strlen(want), "%s%.1f confirm_execute > %.1f " DONE("execute", "a.sh", "no"),
                 i ? " > " : "", i * 5 + 5.7, i * 5 + 9.2);
    }
    often[32].at = 60000;
    often[32].what = END;
    run("in and out again and again: each time asked as soon as the first", 1, often, want, 0);
    say = NULL;
    run("nobody answers for ten minutes: the question stays open", 1, left, "5.7 confirm_execute", 0);
    at_most(120, waits, "a question nobody answers for ten minutes");
    run("a note nobody closes: 60 s", 1, odd_left, "5.7 invalid > 65.7 " DONE("dance", "", "timeout"), 0);
    run("another descriptor while its question is open: that one is asked about", 1, replaced, "5.7 confirm_execute > 7.4 "
        DONE("execute", "a.sh", "changed") " > 7.6 confirm_install", "!rearm");
    run("its descriptor is taken off while its question is open, then another one is put on", 1, gone_again, "5.7 confirm_execute > 7.4 "
        DONE("execute", "a.sh", "changed") " > 9.3 confirm_install", 0);
    run("Android dies with the question of an emergency drive open: it runs", 1, dies_asked, "5.7 confirm_execute > 7.7 "
        DONE("execute", "a.sh", "android down") " > 27.9 run > 27.9 " DONE("execute", "a.sh", "recovery"), 0);
    run("Android restarts with a question open: asked again after it", 1, restarts_asked, "5.7 confirm_execute > 7.7 "
        DONE("execute", "a.sh", "android down") " > 21.9 confirm_execute", 0);
    run("pulled during its question, another one goes in", 1, pulled,
        "5.7 confirm_execute > 7.4 " DONE("execute", "a.sh", "unmount") " > 8.7 confirm_install", 0);
    say = "yes";
    say_in = 200000;
    run("answered after three minutes", 1, left, "5.7 confirm_execute > 205.8 run > 205.8 result_ok > 265.8 " DONE("execute", "a.sh", "yes"), 0);
    say_in = -1;
    say = "manager";
    run("the Manager shows the drive itself, and says so before `am` has ended", 1, in, "5.7 confirm_execute > 5.7 "
        DONE("execute", "a.sh", "manager"), 0);
    say = "yes";
    run("a second tap on the popup before it is no yes to this one, which is asked again", 1, in, "5.7 confirm_execute > 5.7 " RUNS, 0);
    say = "no";
    run("nor is a no", 1, in, "5.7 confirm_execute > 5.7 confirm_execute > 9.2 " DONE("execute", "a.sh", "no"), 0);
    say = "yes";
    say_in = 3400;
    say = "ok";
    run("nor is an OK, which only a note has", 1, left, "5.7 confirm_execute", 0);
    say = "yes";

    run("ten minutes with nothing in", 1, idle, "", "!unsure");
    at_most(61, looks, "ten minutes with nothing in");
    run("a drive that is written to for a minute", 1, stays_in, "5.7 " RUNS, "!unsure");
    at_most(90, looks, "a drive that is written to for a minute");

    deaf = 1;
    run("nothing is told of: found by the clock, then looked for as before", 1, two, "11.0 confirm_execute > 15.0 run > 15.0 result_ok > 19.0 "
        DONE("execute", "a.sh", "yes") " > 25.2 confirm_install > 29.2 queue > 29.2 PackageManagerActivity > 29.2 "
        DONE("install", "p/a.zip", "yes"), "unsure: a drive came or went untold");
    printf("usb-handler: %d passed, %d failed\n", passed, failed);
    return failed != 0;
}
