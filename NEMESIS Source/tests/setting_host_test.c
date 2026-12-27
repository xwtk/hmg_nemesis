/* setting.c on the host: what a package may declare, which values fit, and what happens around a change: the file, the
 * package's scripts, its services and its app. Build and run: make test-setting
 * The tree is under /tmp/nemesis-setting-test. As `<this program> setting ...` it is the command itself, for the scripts. */
#include "../native/nemesis.h"

#include <stdarg.h>
#include <sys/wait.h>

#define T "/tmp/nemesis-setting-test"
#undef NEMESIS_APPS
#undef SETTINGS_DIR
#undef NEMESIS_PATH
#define NEMESIS_APPS T "/apps"
#define SETTINGS_DIR T "/settings"
#define NEMESIS_PATH getenv("PATH")
#define SETTING_SH "/bin/sh"
#define SETTING_AM T "/am"
#define TELL_SEC 1
#define READ_SEC 1
#define RUN_SEC 1

static int t_boot_token(char *out, size_t cap) {
    return read_file(T "/boot", out, cap) > 0 ? 0 : -1;
}

static int t_framework_up(void) {
    return !is_file(T "/down");
}

#define LOG T "/log"
static int t_log_msg(const char *fmt, ...) {
    va_list ap;
    FILE *f = fopen(LOG, "a");
    if (!f) return -1;
    va_start(ap, fmt);
    vfprintf(f, fmt, ap);
    va_end(ap);
    fputc('\n', f);
    return fclose(f);
}

/* On the unit nemesis is root's. Here anybody may run the test. */
static uid_t t_geteuid(void) {
    return 0;
}

#define boot_token t_boot_token
#define framework_up t_framework_up
#define log_msg t_log_msg
#define geteuid t_geteuid
#include "../native/setting.c"
#undef boot_token
#undef framework_up
#undef log_msg
#undef geteuid

#define ID "a.b"
#define FILE_OF SETTINGS_DIR "/" ID

static int fails, checks;

#define CHECK(cond, ...)                                         \
    do {                                                         \
        checks++;                                                \
        if (!(cond)) {                                           \
            fails++;                                             \
            fprintf(stderr, "FAIL %s:%d: ", __FILE__, __LINE__); \
            fprintf(stderr, __VA_ARGS__);                        \
            fputc('\n', stderr);                                 \
        }                                                        \
    } while (0)

/* ---- the rest of nemesis ---- */

int pkg_find(const char *id, pkg_rec *out) {
    (void)out;
    return strcmp(id, ID) ? -1 : 0;
}

/* App 10057 came with another package. */
int pkg_app_is(unsigned long uid, const char *id) {
    (void)id;
    return uid != 10057;
}

int queue_running(const char *id) {
    (void)id;
    return is_file(T "/busy");
}

void svc_restart_running(const char *id) {
    append_file(T "/restarts", id);
    append_file(T "/restarts", "\n");
}

int storage_up(void) {
    return 0;
}

/* ---- helpers ---- */

static void put_file(const char *path, const char *text, mode_t mode) {
    if (write_file(path, text, mode) != 0) perror(path);
}

static char *slurp(const char *path) {
    static char b[8][8192];
    static int k;
    k = (k + 1) % 8;
    read_file(path, b[k], sizeof(b[k]));
    return b[k];
}

static int line_in(const char *path, const char *line) {
    char *b = slurp(path), *sv = NULL, *l;
    for (l = strtok_r(b, "\n", &sv); l; l = strtok_r(NULL, "\n", &sv))
        if (!strcmp(l, line)) return 1;
    return 0;
}

/* The values file, written past nemesis: not possible where the file system can protect it (ext4, and the test is root). */
static void put_values(const char *text) {
    write_protect(FILE_OF, 0);
    if (text) put_file(FILE_OF, text, 0644);
    else unlink(FILE_OF);
}

/* `nemesis setting <args>`, in a process of its own; its output in T/out. */
static int run(const char *args) {
    char cmd[1024];
    int st;
    snprintf(cmd, sizeof(cmd), "\"$NEMESIS_TEST\" setting %s > " T "/out 2>&1", args);
    st = system(cmd);
    return WIFEXITED(st) ? WEXITSTATUS(st) : -1;
}

/* Another version goes in. */
static void update(const char *text) {
    ini_file ini;
    char err[256] = "";
    put_file(NEMESIS_APPS "/" ID "/NEMESIS.data", text, 0644);
    CHECK(ini_load_mem(&ini, text) == 0 && settings_check(&ini, err, sizeof(err)) == 0, "package: %s", err);
    settings_sync(ID, &ini);
    ini_free(&ini);
}

static void package(const char *text) {
    settings_drop(ID);
    update(text);
}

/* ---- the tests ---- */

/* What a first install brings over is how things are, not a change that waits for a restart. An update's is one. */
static void test_first(void) {
    static const char text[] = "[setting.0]\nkey=size\ntype=number\ntitle=Size\ndefault=100\napplies=restart\n";
    ini_file ini;
    CHECK(ini_load_mem(&ini, text) == 0, "ini");
    settings_drop(ID);
    put_file(NEMESIS_APPS "/" ID "/NEMESIS.data", text, 0644);
    CHECK(settings_sync(ID, &ini) == 1, "it had none before");
    CHECK(run("set " ID " size 80") == 0, "%s", slurp(T "/out"));
    settings_begin(ID);
    CHECK(run("list " ID) == 0 && line_in(T "/out", "value=80") && !line_in(T "/out", "pending=1"), "%s", slurp(T "/out"));
    CHECK(run("set " ID " size 90") == 0 && run("list " ID) == 0 && line_in(T "/out", "pending=1"), "%s", slurp(T "/out"));
    CHECK(run("set " ID " size 80") == 0 && run("list " ID) == 0 && !line_in(T "/out", "pending=1"), "%s", slurp(T "/out"));
    CHECK(settings_sync(ID, &ini) == 0 && line_in(FILE_OF, "size=80"), "an update: %s", slurp(FILE_OF));
    ini_free(&ini);
}

static void test_declared(void) {
    static const struct {
        const char *text, *err; /* NULL: fine */
    } t[] = {
        {"[nemesis]\nid=a", NULL},
        {"[setting.0]\nkey=a\ntype=checkbox\ntitle=A", NULL},
        {"[setting.0]\nkey=a\ntype=checkbox", "title= is missing"},
        {"[setting.0]\nkey=a\ntitle=A", "type= is missing"},
        {"[setting.0]\ntype=checkbox\ntitle=A", "bad or missing key="},
        {"[setting.0]\nkey=a.b\ntype=checkbox\ntitle=A", "bad or missing key="},
        {"[setting.0]\ntype=heading\ntitle=A\n[setting.1]\ntype=heading\ntitle=B", NULL},
        {"[setting.0]\nkey=a\ntype=checkbox\ntitle=A\n[setting.1]\nkey=a\ntype=text\ntitle=B", "twice"},
        {"[setting.255]\nkey=a\ntype=checkbox\ntitle=A", NULL},
        {"[setting.256]\nkey=a\ntype=checkbox\ntitle=A", "numbered 0 to 255"},
        {"[setting.x]\nkey=a\ntype=checkbox\ntitle=A", "numbered 0 to 255"},
        {"[setting.0]\nkey=a\ntype=checkbox\ntitle=A\ndefault=maybe", "default=maybe"},
        {"[setting.0]\nkey=a\ntype=checkbox\ntitle=A\napplies=soon", "applies=soon"},
        {"[setting.0]\nkey=a\ntype=choice\ntitle=A", "choices= is missing"},
        {"[setting.0]\nkey=a\ntype=choice\ntitle=A\nchoices=x:X|y:Y", NULL},
        {"[setting.0]\nkey=a\ntype=choice\ntitle=A\nchoices=x:X|y", "bad choice 2"},
        {"[setting.0]\nkey=a\ntype=choice\ntitle=A\nchoices=x y:X", "bad choice 1"},
        {"[setting.0]\nkey=a\ntype=choice\ntitle=A\nchoices=x:X|x:Y", "x twice"},
        {"[setting.0]\nkey=a\ntype=choice\ntitle=A\nchoices=x:X\ndefault=y", "default=y"},
        {"[setting.0]\nkey=a\ntype=color\ntitle=A\nchoices=#ff0000:Red", NULL},
        {"[setting.0]\nkey=a\ntype=color\ntitle=A\nchoices=red:Red", "#rrggbb:Name"},
        {"[setting.0]\nkey=a\ntype=multi\ntitle=A\nchoices=x:X|y:Y\nmin=1", "default="},
        {"[setting.0]\nkey=a\ntype=multi\ntitle=A\nchoices=x:X|y:Y\nmin=1\ndefault=y", NULL},
        {"[setting.0]\nkey=a\ntype=slider\ntitle=A\nmin=0", "needs min= and max="},
        {"[setting.0]\nkey=a\ntype=slider\ntitle=A\nmin=0\nmax=10\nstep=3", "whole number of steps"},
        {"[setting.0]\nkey=a\ntype=slider\ntitle=A\nmin=5\nmax=5", "not below"},
        {"[setting.0]\nkey=a\ntype=slider\ntitle=A\nmin=-1\nmax=1\nstep=0.25", NULL},
        {"[setting.0]\nkey=a\ntype=slider\ntitle=A\nmin=0.5\nmax=2", "min=0.5"},
        {"[setting.0]\nkey=a\ntype=number\ntitle=A\nstep=0", "bad step"},
        {"[setting.0]\nkey=a\ntype=number\ntitle=A\nstep=0.0001", "bad step"},
        {"[setting.0]\nkey=a\ntype=number\ntitle=A\nmin=5\ndefault=4", "default=4"},
        {"[setting.0]\nkey=a\ntype=text\ntitle=A\nmin=4\nmax=3", "min and max"},
        {"[setting.0]\nkey=a\ntype=text\ntitle=A\nmax=900", "min and max"},
        {"[setting.0]\nkey=a\ntype=text\ntitle=A\npattern=[", "pattern="},
        {"[setting.0]\nkey=a\ntype=text\ntitle=A\npattern=((a{200}){2,200}){200}", "over 500 characters"},
        {"[setting.0]\nkey=a\ntype=text\ntitle=A\npattern=x(y|(ab{3}c){10}){20}", "over 500 characters"},
        {"[setting.0]\nkey=a\ntype=text\ntitle=A\npattern=(.{1,250}){2}", NULL},
        {"[setting.0]\nkey=a\ntype=text\ntitle=A\npattern=(.{1,250}){2}.", "over 500 characters"},
        {"[setting.0]\nkey=a\ntype=text\ntitle=A\npattern=^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$", NULL},
        {"[setting.0]\nkey=a\ntype=text\ntitle=A\npattern=^[^]@({]{1,64}@[]a-z.]{1,64}\\({0,1}$", NULL},
        {"[setting.0]\nkey=a\ntype=text\ntitle=A\npattern=^[0-9]{1,3}(\\.[0-9]{1,3}){3}$", NULL},
        {"[setting.0]\nkey=a\ntype=slider\ntitle=A\nmin=0,5\nmax=2,5\nstep=0.5", "not a comma"},
        {"[setting.0]\nkey=a\ntype=slider\ntitle=A\nmin=0\nmax=2\nstep=1,0", "not a comma"},
        {"[setting.0]\nkey=a\ntype=slider\ntitle=A\nmin=.\nmax=2", "min=."},
        {"[setting.0]\nkey=a\ntype=slider\ntitle=A\nmin=0\nmax=1000", NULL},
        {"[setting.0]\nkey=a\ntype=slider\ntitle=A\nmin=0\nmax=1001", "at most 1000 steps"},
        {"[setting.0]\nkey=a\ntype=slider\ntitle=A\nmin=0\nmax=10\nunit=12345678901234567", "unit is over 16"},
        {"[setting.0]\nkey=a\ntype=checkbox\ntitle=\"  \n \xE3\x80\x80\xC2\xA0\"", "title= is missing"},
        {"[setting.0]\nkey=a\ntype=choice\ntitle=A\nchoices=x:X|y:\xC2\xA0", "bad choice 2"},
        {"[setting.0]\nkey=a\ntype=choice\ntitle=A\nchoices=x:12345678901234567890123456789012345678901234567890123456789012345", "over 64"},
        {"[setting.0]\nkey=a\ntype=text\ntitle=A\nmin=4", NULL},
        {"[setting.0]\nkey=a\ntype=button\ntitle=A", "run="},
        {"[setting.0]\nkey=a\ntype=button\ntitle=A\nrun=/system/bin/reboot", "run="},
        {"[setting.0]\nkey=a\ntype=button\ntitle=A\nrun=../x.sh", "run="},
        {"[setting.0]\nkey=a\ntype=button\ntitle=A\nrun=x.sh", NULL},
        {"[setting.0]\nkey=a\ntype=checkbox\ntitle=A\npage=p", "page=p"},
        {"[setting.0]\nkey=a\ntype=checkbox\ntitle=A\npage=p\n[setting.1]\nkey=p\ntype=page\ntitle=P", NULL},
        {"[setting.0]\nkey=q\ntype=page\ntitle=A\npage=p\n[setting.1]\nkey=p\ntype=page\ntitle=P", "another page"},
        {"[setting.0]\nkey=a\ntype=checkbox\ntitle=A\nshow-if=b=1", "show-if=b=1"},
        {"[setting.0]\nkey=a\ntype=checkbox\ntitle=A\nshow-if=a=1", "show-if=a=1"},
        {"[setting.0]\nkey=a\ntype=checkbox\ntitle=A\nshow-if=b\n[setting.1]\nkey=b\ntype=hidden", "show-if=b"},
        {"[setting.0]\nkey=a\ntype=checkbox\ntitle=A\nshow-if=b!=1\n[setting.1]\nkey=b\ntype=hidden", NULL},
        /* of a newer NEMESIS: not refused, and not shown */
        {"[setting.0]\nkey=a\ntype=dial\nturns=3\napplies=later", NULL},
        {"[settings]\nchanged=scripts/x.sh\nread=/x.sh", "[settings] read="},
        {"[settings]\nreceiver=com.example/.R", NULL},
        {"[settings]\nreceiver=com.example.R; reboot", "[settings] receiver="},
    };
    size_t i;
    for (i = 0; i < sizeof(t) / sizeof(t[0]); i++) {
        ini_file ini;
        char err[256] = "";
        int rc;
        CHECK(ini_load_mem(&ini, t[i].text) == 0, "ini %d", (int)i);
        rc = settings_check(&ini, err, sizeof(err));
        if (t[i].err) CHECK(rc != 0 && strstr(err, t[i].err), "%s\n  gave: %s", t[i].text, rc ? err : "ok");
        else CHECK(rc == 0, "%s\n  refused: %s", t[i].text, err);
        ini_free(&ini);
    }
}

static void test_fits(void) {
    static const struct {
        const char *decl, *in, *out; /* out NULL: refused, and why holds err */
        const char *err;
    } t[] = {
        {"type=checkbox", "on", "1", NULL},
        {"type=checkbox", "0", "0", NULL},
        {"type=checkbox", "2", NULL, "not one of the choices"},
        {"type=choice\nchoices=car:Car|km:Km", "km", "km", NULL},
        {"type=choice\nchoices=car:Car|km:Km", "Km", NULL, "\"Km\" is not one of the choices"},
        {"type=color\nchoices=#FF0000:Red|#00ff00:Green", "#ff0000", "#FF0000", NULL},
        {"type=multi\nchoices=a:A|b:B|c:C", "c,a,c", "a,c", NULL},
        {"type=multi\nchoices=a:A|b:B|c:C", "", "", NULL},
        {"type=multi\nchoices=a:A|b:B|c:C", "a,d", NULL, "\"d\" is not"},
        {"type=multi\nchoices=a:A|b:B|c:C\nmax=2", "a,b,c", NULL, "choose at most 2"},
        {"type=multi\nchoices=a:A|b:B|c:C\nmin=1\ndefault=a", "", NULL, "choose at least 1"},
        {"type=slider\nmin=0\nmax=100\nstep=5", "35", "35", NULL},
        {"type=slider\nmin=0\nmax=100\nstep=5", "36", NULL, "steps of 5"},
        {"type=slider\nmin=0\nmax=100\nstep=5", "105", NULL, "from 0 to 100"},
        {"type=slider\nmin=-6\nmax=6\nstep=0.5", "-0.5", "-0.5", NULL},
        {"type=slider\nmin=-6\nmax=6\nstep=0.5", "-0", "0.0", NULL},
        {"type=slider\nmin=1\nmax=2\nstep=0.1", "1,3", "1.3", NULL},
        {"type=number", "007", "7", NULL},
        {"type=number", "-12", "-12", NULL},
        {"type=number", "", NULL, "enter a number"},
        {"type=number", "1.5", NULL, "enter a number"},
        {"type=number", "1.0", "1", NULL},
        {"type=number", "12e3", NULL, "enter a number"},
        {"type=number", "9999999999999", NULL, "enter a number"},
        {"type=number\nmin=10", "9", NULL, "at least 10"},
        {"type=number\nmax=10", "11", NULL, "at most 10"},
        {"type=number\nmin=3\nstep=2", "5", "5", NULL},
        {"type=number\nmin=3\nstep=2", "4", NULL, "steps of 2"},
        {"type=text", "", "", NULL},
        {"type=text\nmin=4\nmax=8", "", "", NULL},
        {"type=text\nmin=4\nmax=8\ndefault=abcd", "", NULL, "enter 4 to 8 characters"},
        {"type=text\nmin=4\nmax=8", "abc", NULL, "enter 4 to 8 characters"},
        {"type=text\nmin=4\nmax=4", "\xEA\xB0\x80\xEB\x82\x98\xEB\x8B\xA4\xEB\x9D\xBC", "\xEA\xB0\x80\xEB\x82\x98\xEB\x8B\xA4\xEB\x9D\xBC", NULL},
        {"type=text\nmax=3", "abcd", NULL, "at most 3 characters"},
        {"type=text", "$(reboot) `x` \"q\" 'q' a=b|c", "$(reboot) `x` \"q\" 'q' a=b|c", NULL},
        {"type=text", "two\nlines", NULL, "one line"},
        {"type=text\npattern=^[0-9]{1,3}(\\.[0-9]{1,3}){3}$\nhint=192.168.1.20", "10.0.0.1", "10.0.0.1", NULL},
        {"type=text\npattern=^[0-9]{1,3}(\\.[0-9]{1,3}){3}$\nhint=192.168.1.20", "10.0.0", NULL, "look like this: 192.168.1.20"},
        {"type=app", "com.example.app", "com.example.app", NULL},
        {"type=app", "", "", NULL},
        {"type=app", "com.example/.Main", NULL, "package name"},
        {"type=info", "Connected, 5 GHz", "Connected, 5 GHz", NULL},
        {"type=hidden", "x", "x", NULL},
        {"type=dial", "x", "x", NULL},
    };
    size_t i;
    for (i = 0; i < sizeof(t) / sizeof(t[0]); i++) {
        ini_file ini;
        setting *s;
        char text[512], err[256] = "", out[SET_VAL] = "", why[200] = "";
        int rc;
        snprintf(text, sizeof(text), "[setting.0]\nkey=a\ntitle=A\n%s\n", t[i].decl);
        CHECK(ini_load_mem(&ini, text) == 0 && set_load(&ini, &s, err, sizeof(err)) == 1, "%s: %s", t[i].decl, err);
        if (!s) continue;
        rc = fit(s, t[i].in, out, why, sizeof(why));
        if (t[i].out) CHECK(rc == 0 && !strcmp(out, t[i].out), "%s <- '%s' gave '%s' %s", t[i].decl, t[i].in, out, why);
        else CHECK(rc != 0 && strstr(why, t[i].err), "%s <- '%s' gave '%s' %s", t[i].decl, t[i].in, out, why);
        free(s);
        ini_free(&ini);
    }
}

#define V1 "[nemesis]\nid=a.b\n" \
    "[setting.0]\nkey=units\ntype=choice\ntitle=Units\nchoices=car:Car|km:Km|mi:Mi\n" \
    "[setting.1]\nkey=voice\ntype=checkbox\ntitle=Voice\ndefault=1\n" \
    "[setting.2]\nkey=gain\ntype=slider\ntitle=Gain\nmin=0\nmax=100\nstep=5\ndefault=50\napplies=service\n" \
    "[setting.3]\nkey=what\ntype=multi\ntitle=What\nchoices=a:A|b:B|c:C\ndefault=a,b\napplies=restart\n" \
    "[setting.4]\nkey=name\ntype=text\ntitle=Name\nshow-if=what=b|c\n" \
    "[setting.5]\nkey=deep\ntype=text\ntitle=Deep\nshow-if=name!=\n" \
    "[setting.6]\nkey=hud\ntype=hidden\n" \
    "[setting.7]\nkey=hudpos\ntype=checkbox\ntitle=Hud\nshow-if=hud=1\n" \
    "[setting.8]\nkey=clear\ntype=button\ntitle=Clear\nbutton=Clear\nrun=clear.sh\n" \
    "[setting.9]\nkey=pin\ntype=text\ntitle=Pin\nsecret=1\n"

static void test_file(void) {
    ini_file ini;
    package(V1);
    CHECK(line_in(FILE_OF, "units=car") && line_in(FILE_OF, "voice=1") && line_in(FILE_OF, "what=a,b") &&
          line_in(FILE_OF, "name=") && !strstr(slurp(FILE_OF), "clear"), "every value is in the file:\n%s", slurp(FILE_OF));
    CHECK(run("set " ID " units km voice off") == 0, "set: %s", slurp(T "/out"));
    CHECK(line_in(FILE_OF, "units=km") && line_in(FILE_OF, "voice=0") && line_in(FILE_OF, "#changed units voice"), "%s", slurp(FILE_OF));
    CHECK(run("get " ID " units") == 0 && line_in(T "/out", "km"), "get: %s", slurp(T "/out"));
    CHECK(run("set " ID " gain 60 units furlong") == 1 && strstr(slurp(T "/out"), "Not changed: \"furlong\" is not"), "%s", slurp(T "/out"));
    CHECK(line_in(FILE_OF, "gain=50") && line_in(FILE_OF, "units=km"), "one that does not fit: nothing is saved");
    CHECK(run("set " ID " clear 1") == 1 && run("get " ID " nope") == 1 && run("get x units") == 1, "no such setting");
    CHECK(run("set x units km") == 1 && line_in(T "/out", "package not installed: x") && run("reset x") == 1 &&
          run("list --read x") == 1 && access(SETTINGS_DIR "/.x.lock", F_OK) != 0, "not installed, and no lock is left: %s", slurp(T "/out"));
    CHECK(run("set " ID " name 'a=b #c  $(x)'") == 0 && line_in(FILE_OF, "name=a=b #c  $(x)"), "%s", slurp(FILE_OF));
    CHECK(run("get " ID " name") == 0 && line_in(T "/out", "a=b #c  $(x)"), "%s", slurp(T "/out"));

    /* a value nobody knows, a damaged line: the default */
    put_values("#changed gain units\ngain=9999\nunits=km\nrubbish\nvoice");
    CHECK(run("get " ID " gain") == 0 && line_in(T "/out", "50"), "%s", slurp(T "/out"));
    put_values(NULL);
    CHECK(run("get " ID " gain") == 0 && line_in(T "/out", "50"), "without a file: %s", slurp(T "/out"));

    CHECK(run("set " ID " units mi voice 0 gain 100 name x") == 0, "%s", slurp(T "/out"));
    CHECK(run("reset " ID " name") == 0 && line_in(FILE_OF, "name=") && line_in(FILE_OF, "units=mi"), "reset one");

    /* The next version: another default for what (not touched) and units (changed), a shorter gain, voice is gone. */
    update("[nemesis]\nid=a.b\n"
           "[setting.0]\nkey=units\ntype=choice\ntitle=Units\nchoices=car:Car|km:Km|mi:Mi\ndefault=km\n"
           "[setting.2]\nkey=gain\ntype=slider\ntitle=Gain\nmin=0\nmax=50\nstep=5\ndefault=25\n"
           "[setting.3]\nkey=what\ntype=multi\ntitle=What\nchoices=a:A|b:B|c:C\ndefault=c\n");
    CHECK(line_in(FILE_OF, "units=mi") && line_in(FILE_OF, "gain=25") && line_in(FILE_OF, "what=c") &&
          !strstr(slurp(FILE_OF), "voice") && line_in(FILE_OF, "#changed units"), "after an update:\n%s", slurp(FILE_OF));
    CHECK(run("reset " ID) == 0 && line_in(FILE_OF, "units=km") && line_in(FILE_OF, "#changed"), "reset all:\n%s", slurp(FILE_OF));

    /* What is still there of a list of several stays ticked; when nothing is, it is the default. */
    CHECK(run("set " ID " what a,b") == 0, "%s", slurp(T "/out"));
    update("[setting.0]\nkey=what\ntype=multi\ntitle=What\nchoices=d:D|b:B\ndefault=d\n");
    CHECK(line_in(FILE_OF, "what=b"), "b is still there: %s", slurp(FILE_OF));
    update("[setting.0]\nkey=what\ntype=multi\ntitle=What\nchoices=d:D|e:E\ndefault=d\n");
    CHECK(line_in(FILE_OF, "what=d"), "none is: %s", slurp(FILE_OF));

    /* An old version put back that breaks a rule of today: what the owner chose waits for the next one. */
    CHECK(ini_load_mem(&ini, "[setting.0]\nkey=what\ntype=multi\ntitle=What\n") == 0, "ini");
    settings_sync(ID, &ini);
    ini_free(&ini);
    CHECK(line_in(FILE_OF, "what=d"), "it stays: %s", slurp(FILE_OF));

    CHECK(ini_load_mem(&ini, "[nemesis]\nid=a.b\n") == 0, "ini");
    settings_sync(ID, &ini);
    ini_free(&ini);
    CHECK(!is_file(FILE_OF) && access(SETTINGS_DIR "/." ID ".lock", F_OK) != 0, "a version without settings leaves no file");

    /* What no longer fits is named in the log, but not a secret one. */
    package("[setting.0]\nkey=pin\ntype=text\ntitle=Pin\nsecret=1\n");
    CHECK(run("set " ID " pin hunter2") == 0, "%s", slurp(T "/out"));
    unlink(LOG);
    update("[setting.0]\nkey=pin\ntype=text\ntitle=Pin\nsecret=1\nmax=4\n");
    CHECK(strstr(slurp(LOG), "pin: *** left out") && !strstr(slurp(LOG), "hunter2"), "log: %s", slurp(LOG));
}

static void test_list(void) {
    package(V1);
    CHECK(run("list " ID) == 0, "%s", slurp(T "/out"));
    CHECK(line_in(T "/out", "busy=0") && line_in(T "/out", "[units]") && line_in(T "/out", "choices=car:Car%7Ckm:Km%7Cmi:Mi"),
          "%s", slurp(T "/out"));
    CHECK(line_in(T "/out", "[name]") && !line_in(T "/out", "[deep]") && !line_in(T "/out", "[hud]") &&
          !line_in(T "/out", "[hudpos]") && line_in(T "/out", "[clear]"), "show-if: %s", slurp(T "/out"));
    CHECK(!strstr(slurp(T "/out"), "changed=1") && !strstr(slurp(T "/out"), "clear.sh"), "%s", slurp(T "/out"));
    CHECK(run("set " ID " name x hud 1") == 0 && run("list " ID) == 0 && line_in(T "/out", "[deep]") &&
          line_in(T "/out", "[hudpos]") && line_in(T "/out", "changed=1"), "%s", slurp(T "/out"));
    CHECK(run("set " ID " what a") == 0 && run("list " ID) == 0 && !line_in(T "/out", "[name]") &&
          !line_in(T "/out", "[deep]"), "deep hangs on name, which is gone: %s", slurp(T "/out"));
    CHECK(line_in(T "/out", "pending=1"), "waits for a restart: %s", slurp(T "/out"));
    CHECK(run("set " ID " what a,b") == 0 && run("list " ID) == 0 && !line_in(T "/out", "pending=1"), "back as it was at the start");
    CHECK(run("set " ID " what c") == 0, "set");
    put_file(T "/boot", "second", 0644);
    CHECK(run("list " ID) == 0 && !line_in(T "/out", "pending=1"), "the unit has restarted");
    CHECK(run("reset " ID) == 0 && run("list " ID) == 0 && line_in(T "/out", "pending=1"), "a default is a change too");
    CHECK(line_in(FILE_OF, "hud=1") && !line_in(T "/out", "changed=1"), "the package's own stays: %s", slurp(FILE_OF));
    package("[setting.0]\nkey=m\ntype=checkbox\ntitle=M\n[setting.1]\nkey=p\ntype=page\ntitle=P\nshow-if=m=1\n"
            "[setting.2]\nkey=in\ntype=checkbox\ntitle=In\npage=p\n");
    CHECK(run("list " ID) == 0 && !line_in(T "/out", "[in]"), "its page does not show: %s", slurp(T "/out"));
    CHECK(run("set " ID " m 1") == 0 && run("list " ID) == 0 && line_in(T "/out", "[in]"), "%s", slurp(T "/out"));
    /* Any number of spaces and line breaks is one space on the screen, and none at the ends of a value. */
    package("[setting.0]\nkey=t\ntype=text\ntitle=\" A\n\n\t  B\xE3\x80\x80 C \"\nsummary=\"x\n\n\n\ny\"\n");
    CHECK(run("set " ID " t '   a  b\xC2\xA0 '") == 0 && run("list " ID) == 0 && line_in(T "/out", "title=A B C") &&
          line_in(T "/out", "summary=x y") && line_in(FILE_OF, "t=a  b"), "%s", slurp(T "/out"));
    CHECK(run("set " ID " t \"$(for i in 1 2 3 4 5 6 7 8 9; do echo '                                                  '; done | tr '\\n' ' ')\"") == 0 &&
          line_in(FILE_OF, "t="), "only spaces are nothing: %s", slurp(FILE_OF));
    put_values(NULL);
    CHECK(run("list " ID) == 0 && line_in(FILE_OF, "t="), "the file comes back");
    package(V1);
    put_file(T "/busy", "", 0644);
    CHECK(run("list " ID) == 0 && line_in(T "/out", "busy=1"), "%s", slurp(T "/out"));
    CHECK(run("set " ID " units mi") == 1 && strstr(slurp(T "/out"), "is being installed"), "%s", slurp(T "/out"));
    setenv("NEMESIS_JOB", "3", 1);
    CHECK(run("set " ID " units mi") == 0 && line_in(FILE_OF, "units=mi"), "a hook of the job may: %s", slurp(T "/out"));
    unsetenv("NEMESIS_JOB");
    unlink(T "/busy");
}

#define WITH(s) V1 "[settings]\n" s "\n"

static void test_told(void) {
    int i, st, n = 0;
    char cmd[64];
    package(WITH("changed=changed.sh"));
    put_file(NEMESIS_APPS "/" ID "/changed.sh", "echo \"$1=$2 $PWD\" >> \"$TOP/told\"\n", 0755);
    CHECK(run("set " ID " name 'a \"b\" $(c)' voice 0") == 0, "%s", slurp(T "/out"));
    CHECK(strstr(slurp(T "/told"), "name=a \"b\" $(c) ") && strstr(slurp(T "/told"), "/apps/" ID "\nvoice=0 "), "told: %s", slurp(T "/told"));
    unlink(T "/told");
    CHECK(run("set " ID " voice 0") == 0 && !is_file(T "/told"), "the same value again is no change");
    CHECK(run("set --quiet " ID " voice 1") == 0 && line_in(FILE_OF, "voice=1") && !is_file(T "/told"), "--quiet");
    unlink(T "/restarts");
    CHECK(run("set " ID " gain 60 what c") == 0 && !strcmp(slurp(T "/restarts"), ID "\n"), "one restart: %s", slurp(T "/restarts"));
    unlink(T "/restarts");
    CHECK(run("set " ID " voice 0") == 0 && !is_file(T "/restarts"), "none for one that does not ask for it");

    put_file(NEMESIS_APPS "/" ID "/changed.sh", "echo 'No phone is connected.'; echo more; exit 3\n", 0755);
    CHECK(run("set " ID " units km") == 2 && line_in(FILE_OF, "units=km") &&
          line_in(T "/out", "Saved, but the package could not apply it: No phone is connected."), "%s", slurp(T "/out"));
    put_file(NEMESIS_APPS "/" ID "/changed.sh", "echo x >> \"$TOP/told\"; sleep 5 & sleep 5\n", 0755);
    unlink(T "/told");
    CHECK(run("set " ID " units mi voice 1 name hangs") == 2 && strstr(slurp(T "/out"), "did not answer within 1 second"), "%s", slurp(T "/out"));
    CHECK(!strcmp(slurp(T "/told"), "x\n") && line_in(FILE_OF, "name=hangs"), "all saved, and it hangs only once: %s", slurp(T "/told"));
    unlink(NEMESIS_APPS "/" ID "/changed.sh");
    CHECK(run("set " ID " units km") == 2 && strstr(slurp(T "/out"), "changed.sh is missing"), "%s", slurp(T "/out"));

    /* It turns the change down by setting another value, and is not called for that. */
    put_file(NEMESIS_APPS "/" ID "/changed.sh",
             "echo x >> \"$TOP/told\"\n[ $1 = gain ] && \"$NEMESIS_TEST\" setting set " ID " gain 40\nexit 0\n", 0755);
    unlink(T "/told");
    CHECK(run("set " ID " gain 90") == 0 && line_in(FILE_OF, "gain=40") && !strcmp(slurp(T "/told"), "x\n"), "%s\n%s",
          slurp(FILE_OF), slurp(T "/told"));

    /* Set by an install script: only saved, also when no job of the queue runs. Not so by what such a one left running. */
    put_file(NEMESIS_APPS "/" ID "/changed.sh", "echo x >> \"$TOP/told\"\n", 0755);
    unlink(T "/told");
    unlink(T "/restarts");
    snprintf(cmd, sizeof(cmd), "%d", (int)getpid());
    setenv("NEMESIS_SETTING", cmd, 1);
    CHECK(run("set " ID " gain 15") == 0 && line_in(FILE_OF, "gain=15") && !is_file(T "/told") && !is_file(T "/restarts") &&
          !*slurp(T "/out"), "an install script: %s", slurp(T "/out"));
    setenv("NEMESIS_SETTING", "2147483000", 1);
    CHECK(run("set " ID " gain 20") == 0 && is_file(T "/told") && is_file(T "/restarts"), "its nemesis is gone: %s", slurp(T "/out"));
    unsetenv("NEMESIS_SETTING");

    /* Many at once: each is saved, and the last one told of a setting is the one in the file. */
    put_file(NEMESIS_APPS "/" ID "/changed.sh", "echo \"$1=$2\" >> \"$TOP/told\"\n", 0755);
    unlink(T "/told");
    run("reset " ID);
    unlink(T "/told");
    for (i = 0; i < 12; i++)
        if (fork() == 0) {
            snprintf(cmd, sizeof(cmd), "set " ID " %s %d", i % 2 ? "name" : "deep", i);
            execlp("/bin/sh", "sh", "-c", "\"$NEMESIS_TEST\" setting $1 > /dev/null 2>&1", "sh", cmd, (char *)NULL);
            _exit(1);
        }
    while (wait(&st) > 0) n += st == 0;
    {
        char last[2][64] = {"", ""}, *b = slurp(T "/told"), *sv = NULL, *l;
        for (l = strtok_r(b, "\n", &sv); l; l = strtok_r(NULL, "\n", &sv))
            snprintf(last[*l == 'n'], sizeof(last[0]), "%s", l);
        CHECK(n == 12 && line_in(FILE_OF, last[0]) && line_in(FILE_OF, last[1]), "%d ended well; told %s %s, saved:\n%s", n,
              last[0], last[1], slurp(FILE_OF));
    }
}

/* Only the owner and the package itself change them. */
static void test_whose(void) {
    static const char *const other[] = {"a.c", "a", "a.b.c", "", "uid:10057"}, *const ok[] = {ID, "uid:10058"};
    size_t i;
    package(WITH("changed=changed.sh"));
    put_file(NEMESIS_APPS "/" ID "/changed.sh", "echo \"$NEMESIS_PACKAGE\" > \"$TOP/told\"\n", 0755);
    for (i = 0; i < sizeof(other) / sizeof(other[0]); i++) {
        run("reset " ID);
        unlink(T "/told");
        setenv("NEMESIS_PACKAGE", other[i], 1);
        CHECK(run("set " ID " units km") == 1 && line_in(FILE_OF, "units=car") && !is_file(T "/told") &&
              line_in(T "/out", "Not changed: only the package itself and the owner can change its settings"), "set by '%s': %s",
              other[i], slurp(T "/out"));
        CHECK(run("set --quiet " ID " units km") == 1 && line_in(FILE_OF, "units=car"), "quietly by '%s'", other[i]);
        CHECK(run("get " ID " units") == 0 && line_in(T "/out", "car") && run("list " ID) == 0, "read by '%s'", other[i]);
        unsetenv("NEMESIS_PACKAGE");
        run("set " ID " units km");
        setenv("NEMESIS_PACKAGE", other[i], 1);
        CHECK(run("reset " ID) == 1 && run("reset " ID " units") == 1 && line_in(FILE_OF, "units=km"), "reset by '%s'", other[i]);
        CHECK(run("run " ID " clear") == 1 && strstr(slurp(T "/out"), "Not done: only the package itself"), "button by '%s'", other[i]);
        unsetenv("NEMESIS_PACKAGE");
    }
    for (i = 0; i < sizeof(ok) / sizeof(ok[0]); i++) {
        run("reset " ID);
        setenv("NEMESIS_PACKAGE", ok[i], 1);
        CHECK(run("set " ID " units km") == 0 && line_in(FILE_OF, "units=km"), "set by '%s': %s", ok[i], slurp(T "/out"));
        CHECK(!strcmp(slurp(T "/told"), ID "\n"), "its script is its own: %s", slurp(T "/told"));
        unsetenv("NEMESIS_PACKAGE");
    }
}

/* Not even root writes the file past nemesis, where the file system can do that. */
static void test_protected(void) {
    int fd;
    package(V1);
    if ((fd = open(FILE_OF, O_WRONLY)) >= 0) {
        close(fd);
        printf("not checked here: the protected file (needs ext4 and root)\n");
        return;
    }
    CHECK(system("echo units=mi 2>/dev/null >> " FILE_OF) != 0 && system("rm -f " FILE_OF " 2>/dev/null") != 0 &&
          system("mv " FILE_OF " " T "/x 2>/dev/null") != 0 && line_in(FILE_OF, "units=car"), "%s", slurp(FILE_OF));
    CHECK(run("set " ID " units km") == 0 && line_in(FILE_OF, "units=km"), "%s", slurp(T "/out"));
    CHECK(system("rm -f " FILE_OF " 2>/dev/null") != 0, "protected again");
    settings_drop(ID);
    CHECK(!is_file(FILE_OF), "an uninstall takes it");
}

static void test_app(void) {
    static char text[16384] = "[settings]\nreceiver=com.example/.R\n", vals[4096];
    int i;
    package(WITH("receiver=com.example/.R"));
    put_file(T "/am", "#!/bin/sh\nfor a; do echo \"[$a]\"; done > \"$TOP/sent.new\"; mv \"$TOP/sent.new\" \"$TOP/sent\"\n", 0755);
    CHECK(run("set " ID " name '-n x y' voice 0") == 0, "%s", slurp(T "/out"));
    for (i = 0; i < 200 && !is_file(T "/sent"); i++) usleep(10000);
    CHECK(strstr(slurp(T "/sent"), "[broadcast]\n[-f]\n[0x10000020]\n[-a]\n[com.nemesis.action.SETTING_CHANGED]\n[-n]\n[com.example/.R]\n"
                 "[--es]\n[nemesis.id]\n[" ID "]\n[--es]\n[voice]\n[0]\n[--es]\n[name]\n[-n x y]\n"), "sent: %s", slurp(T "/sent"));

    /* am crashes on a character of four bytes: it gets the two halves Java makes of it. */
    unlink(T "/sent");
    CHECK(run("set " ID " name '\xF0\x9F\x9A\x97 \xE4\xB8\xAD'") == 0 && line_in(FILE_OF, "name=\xF0\x9F\x9A\x97 \xE4\xB8\xAD"), "%s", slurp(T "/out"));
    for (i = 0; i < 200 && !is_file(T "/sent"); i++) usleep(10000);
    CHECK(line_in(T "/sent", "[\xED\xA0\xBD\xED\xBA\x97 \xE4\xB8\xAD]"), "sent: %s", slurp(T "/sent"));
    CHECK(run("set " ID " name '\xF0\x9F'") == 1 && run("set " ID " name '\xFF'") == 1 &&
          run("set " ID " name '\xF0\x80\x80\x80'") == 1 && run("set " ID " name '\xF4\x90\x80\x80'") == 1, "no text in UTF-8");

    /* While an app is installed Android looks down (pm_install_apk): it is told afterwards. */
    unlink(T "/sent");
    put_file(T "/down", "", 0644);
    CHECK(run("set " ID " name later") == 0, "%s", slurp(T "/out"));
    usleep(300000);
    CHECK(!is_file(T "/sent"), "not yet");
    unlink(T "/down");
    for (i = 0; i < 300 && !is_file(T "/sent"); i++) usleep(10000);
    CHECK(line_in(T "/sent", "[later]"), "sent: %s", slurp(T "/sent"));

    /* The first one is still being sent when the other two are saved. The app still hears the last value last. */
    put_file(T "/am", "#!/bin/sh\nfor a; do :; done\nif [ \"$a\" = 10 ]; then\n  : > \"$TOP/sending\"\n"
                      "  until [ -f \"$TOP/saved\" ]; do sleep 0.01; done\nfi\necho \"$a\" >> \"$TOP/order\"\n", 0755);
    run("set " ID " gain 10");
    for (i = 0; i < 300 && !is_file(T "/sending"); i++) usleep(10000);
    run("set " ID " gain 20");
    run("set " ID " gain 30");
    put_file(T "/saved", "", 0644);
    for (i = 0; i < 300 && strlen(slurp(T "/order")) < 6; i++) usleep(10000);
    usleep(200000);
    CHECK(!strcmp(slurp(T "/order"), "10\n30\n"), "one after another, as it is by then, and only once: %s", slurp(T "/order"));

    /* More than one call of am can take. */
    for (i = 0; i < 150; i++) {
        snprintf(text + strlen(text), sizeof(text) - strlen(text), "[setting.%d]\nkey=m%d\ntype=checkbox\ntitle=M\n", i, i);
        snprintf(vals + strlen(vals), sizeof(vals) - strlen(vals), "m%d=1\n", i);
    }
    package(text);
    put_values(vals);
    put_file(T "/am", "#!/bin/sh\necho $# >> \"$TOP/parts\"\n", 0755);
    CHECK(run("reset " ID) == 0, "%s", slurp(T "/out"));
    for (i = 0; i < 200 && strlen(slurp(T "/parts")) < 8; i++) usleep(10000);
    CHECK(line_in(T "/parts", "310") && line_in(T "/parts", "160"), "in two parts: %s", slurp(T "/parts"));
}

static void test_read(void) {
    package(WITH("read=read.sh\nchanged=changed.sh"));
    put_file(NEMESIS_APPS "/" ID "/changed.sh", "echo x >> \"$TOP/told\"\n", 0755);
    put_file(NEMESIS_APPS "/" ID "/read.sh", "echo units=mi; echo gain=7; echo nope=1; echo voice=off\n", 0755);
    unlink(T "/told");
    CHECK(run("list " ID) == 0 && line_in(FILE_OF, "units=car"), "only when asked");
    CHECK(run("list --read " ID) == 0 && line_in(T "/out", "value=mi") && line_in(FILE_OF, "units=mi") &&
          line_in(FILE_OF, "voice=0") && line_in(FILE_OF, "gain=50") && !is_file(T "/told"), "%s", slurp(FILE_OF));
    put_file(NEMESIS_APPS "/" ID "/read.sh", "echo units=km; exit 1\n", 0755);
    CHECK(run("list --read " ID) == 0 && line_in(FILE_OF, "units=mi"), "it failed: what is known stays");
    put_file(NEMESIS_APPS "/" ID "/read.sh", "echo units=km; sleep 5\n", 0755);
    CHECK(run("list --read " ID) == 0 && line_in(T "/out", "value=mi"), "it hangs: what is known shows");
}

static void test_button(void) {
    int i;
    package(V1);
    put_file(NEMESIS_APPS "/" ID "/clear.sh", "echo \"Cleared 3 files, $1.\"; echo more\n", 0755);
    CHECK(run("run " ID " clear") == 0 && line_in(T "/out", "Cleared 3 files, clear.") && !line_in(T "/out", "more"), "%s", slurp(T "/out"));
    put_file(NEMESIS_APPS "/" ID "/clear.sh", "\"$NEMESIS_TEST\" setting set " ID " name x; echo All good\n", 0755);
    CHECK(run("run " ID " clear") == 0 && line_in(T "/out", "All good") && line_in(FILE_OF, "name=x"),
          "nothing of nemesis itself: %s", slurp(T "/out"));

    /* What a button sets is told like any other change, once. */
    package(WITH("changed=changed.sh"));
    put_file(NEMESIS_APPS "/" ID "/clear.sh", "\"$NEMESIS_TEST\" setting set " ID " gain 5; echo \"$1 $#\"\n", 0755);
    put_file(NEMESIS_APPS "/" ID "/changed.sh", "echo \"$1=$2\" >> \"$TOP/told\"; \"$NEMESIS_TEST\" setting set " ID " voice 0\n", 0755);
    unlink(T "/told");
    unlink(T "/restarts");
    CHECK(run("run " ID " clear") == 0 && line_in(T "/out", "clear 1") && line_in(FILE_OF, "gain=5") && line_in(FILE_OF, "voice=0") &&
          !strcmp(slurp(T "/told"), "gain=5\n") && !strcmp(slurp(T "/restarts"), ID "\n"), "%s\n%s", slurp(T "/out"), slurp(T "/told"));
    put_file(NEMESIS_APPS "/" ID "/clear.sh", "exit 4\n", 0755);
    CHECK(run("run " ID " clear") == 4 && strstr(slurp(T "/out"), "ended with 4"), "%s", slurp(T "/out"));
    CHECK(run("run " ID " units") == 1, "no button");

    /* It never stops printing, and leaves something running that does not either: neither holds anything up or fills a file. */
    put_file(NEMESIS_APPS "/" ID "/clear.sh", "echo Started\n(while :; do echo y || exit; done) &\necho $! > \"$TOP/left\"\n", 0755);
    CHECK(run("run " ID " clear") == 0 && line_in(T "/out", "Started") && !line_in(T "/out", "y"), "%s", slurp(T "/out"));
    i = atoi(slurp(T "/left"));
    usleep(300000);
    CHECK(i > 1 && kill(i, 0) == 0, "what it left still runs");
    if (i > 1) kill(i, SIGKILL);
    put_file(NEMESIS_APPS "/" ID "/clear.sh", "while :; do echo y; done\n", 0755);
    CHECK(run("run " ID " clear") == 1 && line_in(T "/out", "it did not answer within 1 seconds"), "%s", slurp(T "/out"));
}

/* Until T/watch holds text, for at most 3 s. */
static int comes(const char *text) {
    int i;
    for (i = 0; i < 300; i++) {
        if (strstr(slurp(T "/watch"), text)) return 1;
        usleep(10000);
    }
    return 0;
}

static int ends(pid_t pid) {
    int i, st;
    for (i = 0; i < 300; i++) {
        if (waitpid(pid, &st, WNOHANG) == pid) return 1;
        usleep(10000);
    }
    kill(pid, SIGKILL);
    waitpid(pid, &st, 0);
    return 0;
}

static pid_t watcher(const char *sh) {
    pid_t pid = fork();
    if (pid == 0) {
        execlp("/bin/sh", "sh", "-c", sh, (char *)NULL);
        _exit(1);
    }
    return pid;
}

static void test_watch(void) {
    pid_t pid;
    package(V1);
    unlink(T "/watch");
    pid = watcher("exec \"$NEMESIS_TEST\" setting watch " ID " > \"$TOP/watch\"");
    CHECK(comes("units=car\nvoice=1\n"), "every value first: %s", slurp(T "/watch"));
    put_file(T "/watch.mark", "", 0644);
    run("set " ID " units km");
    CHECK(comes("units=km\n") && !strstr(strstr(slurp(T "/watch"), "pin="), "voice"), "then what changed: %s", slurp(T "/watch"));
    unlink(NEMESIS_APPS "/" ID "/NEMESIS.data");
    settings_drop(ID);
    CHECK(ends(pid), "ends with the package");
    CHECK(run("watch " ID) == 1 && line_in(T "/out", ID " has no settings"), "and says so when there is nothing: %s", slurp(T "/out"));

    package(V1);
    pid = watcher("\"$NEMESIS_TEST\" setting watch " ID " | { read a; read b; echo \"$a $b\" > \"$TOP/watch\"; }");
    CHECK(ends(pid) && comes("units=car voice=1"), "ends when nobody reads on: %s", slurp(T "/watch"));

    /* As a service: its shell alone is stopped, and the watch and the loop behind it end as well. */
    unlink(T "/watch");
    pid = watcher("\"$NEMESIS_TEST\" setting watch " ID " | { while read a; do echo \"$a\" >> \"$TOP/watch\"; done; "
                  "echo over >> \"$TOP/watch\"; }; echo not here");
    CHECK(comes("units=car"), "%s", slurp(T "/watch"));
    kill(pid, SIGTERM); /* as svc_stop: mksh waits for its pipeline and takes only the second */
    usleep(200000);
    kill(pid, SIGKILL);
    CHECK(ends(pid) && comes("over"), "stopped with its service: %s", slurp(T "/watch"));
}

int main(int argc, char **argv) {
    static char me[MAX_PATH], top[MAX_PATH];
    if (argc > 2 && !strcmp(argv[1], "setting")) {
        if (!strcmp(argv[2], "watch")) return settings_watch(argc > 3 ? argv[3] : NULL);
        return cmd_setting(argc - 2, argv + 2);
    }
    rm_rf(T);
    mkdir_p(NEMESIS_APPS "/" ID, 0755);
    if (!realpath(argv[0], me) || !realpath(T, top)) return 1;
    setenv("NEMESIS_TEST", me, 1);
    setenv("TOP", top, 1);
    put_file(T "/boot", "first", 0644);
    test_declared();
    test_first();
    test_fits();
    test_file();
    test_list();
    test_told();
    test_whose();
    test_protected();
    test_app();
    test_read();
    test_button();
    test_watch();
    printf("setting: %d checks, %d failed\n", checks, fails);
    return fails != 0;
}
