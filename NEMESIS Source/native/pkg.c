#include "nemesis.h"

#include <dirent.h>
#include <signal.h>
#include <strings.h>
#include <sys/syscall.h>
#include <sys/system_properties.h>
#include <sys/xattr.h>
#include <time.h>

static int damaged(const char *id);

static int pkg_id_ok(const char *id) {
    size_t i, n;
    if (!id || !*id) return 0;
    n = strlen(id);
    if (n > 64) return 0;
    /* A leading - would read as an option to uninstall. */
    if (id[0] == '.' || id[0] == '-') return 0;
    if (strstr(id, "..")) return 0;
    for (i = 0; i < n; i++) {
        char c = id[i];
        if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') ||
            (c >= '0' && c <= '9') || c == '.' || c == '_' || c == '-')
            continue;
        return 0;
    }
    return 1;
}

int pkg_list_load(pkg_rec **out, int *n) {
    FILE *f;
    char line[MAX_LINE];
    pkg_rec *list = NULL;
    int cap = 0, cnt = 0;
    *out = NULL;
    *n = 0;
    f = fopen(PACKAGES_DB, "r");
    if (!f) return 0;
    while (fgets(line, sizeof(line), f)) {
        pkg_rec p;
        size_t L = strlen(line);
        while (L && (line[L - 1] == '\n' || line[L - 1] == '\r')) line[--L] = 0;
        if (!line[0] || line[0] == '#') continue;
        if (meta_pkg_line(line, &p) != 0) continue;
        if (cnt >= cap) {
            cap = cap ? cap * 2 : 8;
            list = realloc(list, (size_t)cap * sizeof(pkg_rec));
        }
        list[cnt++] = p;
    }
    fclose(f);
    *out = list;
    *n = cnt;
    return 0;
}

int pkg_find(const char *id, pkg_rec *out) {
    pkg_rec *list = NULL;
    int n = 0, i, found = 0;
    pkg_list_load(&list, &n);
    for (i = 0; i < n; i++) {
        if (!strcmp(list[i].id, id)) {
            if (out) *out = list[i];
            found = 1;
            break;
        }
    }
    free(list);
    return found ? 0 : -1;
}

/* DB_LOCK around a read, change and write of packages.db or services.db, so one process can't write back
 * a list loaded before another one's change. */
static int db_hold(void) {
    int fd = db_lock(DB_LOCK);
    if (fd < 0) log_msg("db lock not held: %s", strerror(errno));
    return fd;
}

int pkg_save_all(pkg_rec *list, int n) {
    size_t cap = (size_t)n * (sizeof(pkg_rec) + 16) + 1, used = 0;
    char *text;
    int i;
    mkdir_p(NEMESIS_ROOT, 0755);
    text = malloc(cap);
    if (!text) return -1;
    text[0] = 0;
    for (i = 0; i < n; i++)
        used += snprintf(text + used, cap - used, "%s|%s|%d|%s\n", list[i].id, list[i].name, list[i].locked,
                         list[i].types);
    i = db_write(PACKAGES_DB, text);
    free(text);
    return i;
}

int pkg_upsert(const pkg_rec *p) {
    pkg_rec *list = NULL;
    int n = 0, i, found = 0, lk = db_hold();
    pkg_list_load(&list, &n);
    for (i = 0; i < n; i++) {
        if (!strcmp(list[i].id, p->id)) {
            list[i] = *p;
            found = 1;
            break;
        }
    }
    if (!found) {
        list = realloc(list, (size_t)(n + 1) * sizeof(pkg_rec));
        list[n++] = *p;
    }
    i = pkg_save_all(list, n);
    free(list);
    db_unlock(lk);
    return i;
}

int pkg_remove(const char *id) {
    pkg_rec *list = NULL;
    int n = 0, i, w = 0, lk = db_hold();
    pkg_list_load(&list, &n);
    for (i = 0; i < n; i++) {
        if (!strcmp(list[i].id, id)) continue;
        list[w++] = list[i];
    }
    i = pkg_save_all(list, w);
    free(list);
    db_unlock(lk);
    return i;
}

static int parse_svc_line(const char *line, svc_rec *s) {
    char buf[MAX_LINE];
    char *f[5];
    int i;
    snprintf(buf, sizeof(buf), "%s", line);
    f[0] = buf;
    for (i = 1; i < 5; i++) {
        f[i] = strchr(f[i - 1], '|');
        if (!f[i]) return -1;
        *f[i]++ = 0;
    }
    memset(s, 0, sizeof(*s));
    snprintf(s->qname, sizeof(s->qname), "%s", f[0]);
    snprintf(s->kind, sizeof(s->kind), "%s", f[1]);
    snprintf(s->path, sizeof(s->path), "%s", f[2]);
    snprintf(s->uid, sizeof(s->uid), "%s", f[3]);
    snprintf(s->mode, sizeof(s->mode), "%s", f[4]);
    return s->qname[0] ? 0 : -1;
}

int svc_list_load(svc_rec **out, int *n) {
    FILE *f;
    char line[MAX_LINE];
    svc_rec *list = NULL;
    int cap = 0, cnt = 0;
    *out = NULL;
    *n = 0;
    f = fopen(SERVICES_DB, "r");
    if (!f) return 0;
    while (fgets(line, sizeof(line), f)) {
        svc_rec s;
        size_t L = strlen(line);
        while (L && (line[L - 1] == '\n' || line[L - 1] == '\r')) line[--L] = 0;
        if (!line[0] || line[0] == '#') continue;
        if (parse_svc_line(line, &s) != 0) continue;
        if (cnt >= cap) {
            cap = cap ? cap * 2 : 8;
            list = realloc(list, (size_t)cap * sizeof(svc_rec));
        }
        list[cnt++] = s;
    }
    fclose(f);
    *out = list;
    *n = cnt;
    return 0;
}

int svc_save_all(svc_rec *list, int n) {
    size_t cap = (size_t)n * (sizeof(svc_rec) + 16) + 1, used = 0;
    char *text;
    int i;
    mkdir_p(NEMESIS_ROOT, 0755);
    text = malloc(cap);
    if (!text) return -1;
    text[0] = 0;
    for (i = 0; i < n; i++)
        used += snprintf(text + used, cap - used, "%s|%s|%s|%s|%s\n", list[i].qname, list[i].kind, list[i].path,
                         list[i].uid, list[i].mode);
    i = db_write(SERVICES_DB, text);
    free(text);
    return i;
}

int svc_remove_prefix(const char *id) {
    svc_rec *list = NULL;
    int n = 0, i, w = 0, lk = db_hold();
    char prefix[MAX_ID + 2];
    snprintf(prefix, sizeof(prefix), "%s/", id);
    svc_list_load(&list, &n);
    for (i = 0; i < n; i++) {
        if (!strncmp(list[i].qname, prefix, strlen(prefix)) || !strcmp(list[i].qname, id)) {
            svc_forget(list[i].qname);
            continue;
        }
        list[w++] = list[i];
    }
    i = svc_save_all(list, w);
    free(list);
    db_unlock(lk);
    return i;
}

static int hook_path(char *out, size_t cap, const char *root, const char *rel) {
    if (!rel || !*rel || !strcmp(rel, "N/A")) {
        out[0] = 0;
        return 0;
    }
    if (rel[0] == '/') {
        snprintf(out, cap, "%s", rel);
        return 1;
    }
    snprintf(out, cap, "%s/%s", root, rel);
    return 1;
}

/* True when rel has a ".." component. Absolute paths stay allowed. */
static int path_has_dotdot(const char *rel) {
    const char *p;
    if (!rel) return 0;
    for (p = rel; *p; ) {
        const char *e = strchr(p, '/');
        size_t n = e ? (size_t)(e - p) : strlen(p);
        if (n == 2 && p[0] == '.' && p[1] == '.') return 1;
        if (!e) break;
        p = e + 1;
    }
    return 0;
}

static int manifest_paths_ok(const ini_file *ini) {
    static const char *hooks[] = {"preinstall", "postinstall", "preuninstall", "postuninstall"};
    char sec[32];
    size_t k;
    int i;
    for (k = 0; k < sizeof(hooks) / sizeof(hooks[0]); k++)
        if (path_has_dotdot(ini_get(ini, "nemesis", hooks[k]))) return 0;
    for (i = 0; i < 32; i++) {
        snprintf(sec, sizeof(sec), "app.%d", i);
        if (path_has_dotdot(ini_get(ini, sec, "path"))) return 0;
        snprintf(sec, sizeof(sec), "service.%d", i);
        if (path_has_dotdot(ini_get(ini, sec, "path"))) return 0;
    }
    return 1;
}

int load_zip_meta(const char *zip, ini_file *ini, pkg_meta *m) {
    char text[META_FILE_MAX + 2], err[256];
    int rc;
    memset(ini, 0, sizeof(*ini));
    rc = zip_extract_file(zip, "NEMESIS.data", text, sizeof(text));
    if (rc != 0) {
        if (rc != -2) fprintf(stderr, "invalid package metadata: no NEMESIS.data\n"); /* -2: zip.c said what is damaged */
        return -1;
    }
    if (strlen(text) > META_FILE_MAX) {
        fprintf(stderr, "invalid package metadata: NEMESIS.data is over %d KB\n", META_FILE_MAX / 1024);
        return -1;
    }
    if (ini_load_mem(ini, text) != 0) {
        fprintf(stderr, "invalid package metadata: %s\n", ini->err[0] ? ini->err : "parse error");
        return -1;
    }
    if (meta_parse(ini, m, err, sizeof(err)) != 0) {
        fprintf(stderr, "invalid package metadata: %s\n", err);
        ini_free(ini);
        return -1;
    }
    if (!pkg_id_ok(m->id)) {
        fprintf(stderr, "invalid package id\n");
        ini_free(ini);
        return -1;
    }
    if (!manifest_paths_ok(ini)) {
        fprintf(stderr, "invalid package metadata: a path contains ..\n");
        ini_free(ini);
        return -1;
    }
    if (settings_check(ini, err, sizeof(err)) != 0) {
        fprintf(stderr, "invalid package metadata: %s\n", err);
        ini_free(ini);
        return -1;
    }
    return 0;
}

/* Metadata from dir/NEMESIS.data. */
static int meta_in(const char *dir, pkg_meta *m) {
    char path[MAX_PATH], err[128];
    ini_file ini;
    int rc;
    snprintf(path, sizeof(path), "%s/NEMESIS.data", dir);
    if (ini_load(&ini, path) != 0) {
        memset(m, 0, sizeof(*m));
        return -1;
    }
    rc = meta_parse(&ini, m, err, sizeof(err));
    ini_free(&ini);
    return rc;
}

/* Metadata of an installed package, from apps/<id>/NEMESIS.data. */
static int installed_meta(const char *id, pkg_meta *m) {
    char dir[MAX_PATH];
    snprintf(dir, sizeof(dir), "%s/%s", NEMESIS_APPS, id);
    return meta_in(dir, m);
}

static int installed_version(const char *id, char *ver, size_t cap) {
    pkg_meta m;
    if (pkg_find(id, NULL) != 0 || damaged(id)) return 0; /* a damaged one is no dependency, whatever the version */
    if (installed_meta(id, &m) == 0) snprintf(ver, cap, "%s", m.pkg_ver);
    else if (cap) ver[0] = 0;
    return 1;
}

/* Listed, but its NEMESIS.data is gone or cannot be read. Not while a job has the folder moved aside: read again
 * after that check, as the job may have ended in between. */
static int damaged(const char *id) {
    pkg_meta m;
    return installed_meta(id, &m) != 0 && !queue_running(id) && installed_meta(id, &m) != 0;
}

/* The version an update set aside and did not get to replace (kept_dir). One the blacklist names does not go back. */
static int kept_meta(const char *id, pkg_meta *m) {
    char name[MAX_ID + 8];
    snprintf(name, sizeof(name), ".%s.old", id);
    return installed_meta(name, m) == 0 && !meta_blacklisted(id, m->pkg_ver) ? 0 : -1;
}

static void device_ids(char *os_id, size_t ocap, char *model, size_t mcap) {
    char v[PROP_VALUE_MAX];
    os_id[0] = model[0] = 0;
    if (__system_property_get("ro.build.product", v) > 0) snprintf(os_id, ocap, "%s", v);
    if (__system_property_get("ro.mobis.targetdir", v) > 0 && v[0]) {
        char *slash;
        size_t n = strlen(v);
        while (n > 1 && v[n - 1] == '/') v[--n] = 0;
        slash = strrchr(v, '/');
        snprintf(model, mcap, "%s", slash ? slash + 1 : v);
        return;
    }
    {
        DIR *d = opendir("/system/onebin");
        struct dirent *e;
        int hits = 0;
        char path[MAX_PATH];
        if (!d) return;
        while ((e = readdir(d)) != NULL) {
            if (e->d_name[0] == '.') continue;
            snprintf(path, sizeof(path), "/system/onebin/%s", e->d_name);
            if (!is_dir(path)) continue;
            if (!hits++) snprintf(model, mcap, "%s", e->d_name);
        }
        closedir(d);
        if (hits != 1) model[0] = 0;
    }
}

int pkg_compat(const pkg_meta *m, char *reasons, size_t cap) {
    char os_id[PROP_VALUE_MAX], model[128];
    device_ids(os_id, sizeof(os_id), model, sizeof(model));
    return meta_compat(m, os_id, model, installed_version, reasons, cap);
}

/* The packages one uninstall takes off: its own, then those whose uninstalls wait right behind it in the queue (a wipe:
 * all of them). LivePatch works out once what is left, so it rebuilds nothing that the next one would take off again. */
typedef struct {
    char id[MAX_ID];
    int seq;   /* its job; 0: none */
    int begun; /* its preuninstall ran: it goes along */
} going;
static going *group;
static int group_n;
static int group_lp; /* how many of them LivePatch works with */
static int group_no; /* the job that cannot come along, so nor can what is behind it */

static int group_add(const char *id, int seq) {
    going *g = realloc(group, (group_n + 1) * sizeof(*g));
    if (!g) return -1;
    group = g;
    memset(&g[group_n], 0, sizeof(*g));
    snprintf(g[group_n].id, sizeof(g[0].id), "%s", id);
    g[group_n++].seq = seq;
    return 0;
}

static int group_has(const char *id) {
    int i;
    for (i = 0; i < group_n; i++)
        if (!strcmp(group[i].id, id)) return 1;
    return 0;
}

/*
 * Installed packages (other than `id`) whose depends= name `id`. With `newver`
 * set, only those whose version spec `newver` would not satisfy are listed.
 * With `say`, prints "dependent <id>|<name>" per hit; returns the count.
 * Those being uninstalled before it do not count.
 */
static int print_dependents(const char *id, const char *newver, int say) {
    pkg_rec *list = NULL;
    int n = 0, i, hits = 0;
    pkg_list_load(&list, &n);
    for (i = 0; i < n; i++) {
        pkg_meta m;
        char spec[64];
        if (!strcmp(list[i].id, id) || group_has(list[i].id)) continue;
        if (installed_meta(list[i].id, &m) != 0) continue;
        if (!meta_dep_spec(m.depends, id, spec, sizeof(spec))) continue;
        if (newver && dep_spec_match(spec, newver)) continue;
        if (say) printf("dependent %s|%s\n", list[i].id, list[i].name);
        hits++;
    }
    free(list);
    fflush(stdout);
    return hits;
}

/*
 * Installed packages that cannot sit next to `m`, whichever side declared it.
 * Prints "conflict <id>|<name>" per hit; returns the count.
 */
static int print_conflicts(const pkg_meta *m) {
    pkg_rec *list = NULL;
    int n = 0, i, hits = 0;
    pkg_list_load(&list, &n);
    for (i = 0; i < n; i++) {
        pkg_meta o;
        char spec[64], have[32] = "";
        int theirs;
        if (!strcmp(list[i].id, m->id)) continue;
        theirs = installed_meta(list[i].id, &o) == 0;
        if (theirs) snprintf(have, sizeof(have), "%s", o.pkg_ver);
        if ((meta_conflict_spec(m->depends, list[i].id, spec, sizeof(spec)) &&
             dep_spec_match(spec, have)) ||
            (theirs && meta_conflict_spec(o.depends, m->id, spec, sizeof(spec)) &&
             dep_spec_match(spec, m->pkg_ver))) {
            printf("conflict %s|%s\n", list[i].id, list[i].name);
            hits++;
        }
    }
    free(list);
    fflush(stdout);
    return hits;
}

static int safe_pkg_name(const char *s, char *out, size_t cap) {
    size_t i;
    if (!s || !*s || !out || cap < 2) return -1;
    for (i = 0; s[i]; i++) {
        char c = s[i];
        int ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') ||
                 (c >= '0' && c <= '9') || c == '.' || c == '_';
        if (!ok || i + 1 >= cap) return -1;
    }
    snprintf(out, cap, "%s", s);
    return 0;
}

/* package= wins. Otherwise the package half of component=pkg/class. */
static int android_pkg_id(const ini_file *ini, const char *sec, char *out, size_t cap) {
    const char *pkg = ini_get(ini, sec, "package");
    const char *comp = ini_get(ini, sec, "component");
    char tmp[160];
    const char *slash;
    if (pkg && *pkg) return safe_pkg_name(pkg, out, cap);
    if (!comp) return -1;
    slash = strchr(comp, '/');
    if (!slash || slash == comp || (size_t)(slash - comp) >= sizeof(tmp)) return -1;
    memcpy(tmp, comp, (size_t)(slash - comp));
    tmp[slash - comp] = 0;
    return safe_pkg_name(tmp, out, cap);
}

/* packages.list, which Package Manager rewrites before pm install or uninstall returns: 1 listed,
 * 0 not, -1 unreadable. Reading it takes no time next to a pm run. */
int app_listed(const char *apkid) {
    char line[512];
    size_t l = strlen(apkid);
    int bol = 1, found = 0;
    FILE *f = fopen("/data/system/packages.list", "r");
    if (!f) return -1;
    while (!found && fgets(line, sizeof(line), f)) {
        found = bol && !strncmp(line, apkid, l) && line[l] == ' ';
        bol = strchr(line, '\n') != NULL;
    }
    fclose(f);
    return found;
}

/* pm exits 0 whether or not it has the app: its text decides. */
static int pm_has_app(const char *apkid) {
    char cmd[256], out[256];
    snprintf(cmd, sizeof(cmd), "/system/bin/pm path %s", apkid);
    run_cmd_capture(cmd, out, sizeof(out));
    return strstr(out, "package:") != NULL;
}

/* The Android package name of each [app.N] kind=apk of an installed package, one per line; how much was written. */
size_t pkg_apks(const char *id, char *out, size_t cap) {
    char meta[MAX_PATH];
    ini_file ini;
    size_t o = 0;
    int j;
    out[0] = 0;
    snprintf(meta, sizeof(meta), "%s/%s/NEMESIS.data", NEMESIS_APPS, id);
    if (!is_file(meta) || ini_load(&ini, meta) != 0) return 0;
    for (j = 0; j < 32; j++) {
        char sec[32], apkid[160];
        const char *kind;
        snprintf(sec, sizeof(sec), "app.%d", j);
        kind = ini_has_section(&ini, sec) ? ini_get(&ini, sec, "kind") : NULL;
        if (!kind || strcmp(kind, "apk") || android_pkg_id(&ini, sec, apkid, sizeof(apkid)) != 0) continue;
        if (o + strlen(apkid) + 2 <= cap) o += (size_t)snprintf(out + o, cap - o, "%s\n", apkid);
    }
    ini_free(&ini);
    return o;
}

/* The same of every installed package (modem.c). */
void pkg_android_apps(char *out, size_t cap) {
    pkg_rec *list = NULL;
    int n = 0, i;
    size_t o = 0;
    out[0] = 0;
    pkg_list_load(&list, &n);
    for (i = 0; i < n; i++) o += pkg_apks(list[i].id, out + o, cap - o);
    free(list);
}

/* 0: an app with this uid came with another package, and not with id. */
int pkg_app_is(unsigned long uid, const char *id) {
    pkg_rec *list = NULL;
    int n = 0, i, ours = 0, any = 0;
    pkg_list_load(&list, &n);
    for (i = 0; i < n && !ours; i++) {
        char apps[2048], p[MAX_PATH], *a, *sv = NULL;
        struct stat st;
        pkg_apks(list[i].id, apps, sizeof(apps));
        for (a = strtok_r(apps, "\n", &sv); a; a = strtok_r(NULL, "\n", &sv)) {
            snprintf(p, sizeof(p), "/data/data/%s", a);
            if (stat(p, &st) != 0 || st.st_uid % 100000 != uid % 100000) continue;
            any = 1;
            ours |= !strcmp(list[i].id, id);
        }
    }
    free(list);
    return ours || !any;
}

static int shell_quoted_ok(const char *s) {
    if (!s || !*s) return 0;
    if (strchr(s, '\'') || strchr(s, '\n') || strchr(s, '\r')) return 0;
    return 1;
}

/* Returns the number of apps Package Manager still lists afterwards. pm
 * prints Failure for a package that was never installed, so Failure alone
 * proves nothing: `pm path` decides then. Success with the app gone from
 * packages.list needs no second pm run (an updated factory app stays listed).
 * With Android down nothing is checked. */
static int pm_uninstall_apks(const ini_file *ini, const char *root) {
    int i, left = 0, up = framework_up();
    (void)root;
    for (i = 0; i < 32; i++) {
        char sec[32], apkid[160], cmd[256], out[256];
        const char *kind;
        snprintf(sec, sizeof(sec), "app.%d", i);
        if (!ini_has_section(ini, sec)) continue;
        kind = ini_get(ini, sec, "kind");
        if (!kind || strcmp(kind, "apk")) continue;
        if (android_pkg_id(ini, sec, apkid, sizeof(apkid)) != 0) continue;
        /* The Android package name, not the apk path. */
        snprintf(cmd, sizeof(cmd), "/system/bin/pm uninstall %s", apkid);
        run_cmd_capture(cmd, out, sizeof(out));
        if (!up || (strstr(out, "Success") && app_listed(apkid) == 0)) continue;
        if (pm_has_app(apkid)) {
            log_msg("pm uninstall left %s installed", apkid);
            fprintf(stderr, "pm uninstall failed: %s\n", apkid);
            left++;
        }
    }
    return left;
}

static char pm_why[MAX_PATH + 16]; /* why the last app did not go in */

/*
 * KitKat pm prints Success/Failure and almost always exits 0. Trust the text.
 *
 * HMG PackageManagerService.installNewPackageLI: when sys.boot_completed is 1,
 * only allowlisted OEM signers may install. Anything else returns -104, which
 * pm labels INSTALL_PARSE_FAILED_INCONSISTENT_CERTIFICATES even when that
 * package was never installed. Clear the property for the install only, then
 * put the previous value back. BOOT_COMPLETED is a one-shot broadcast; this
 * does not rebroadcast it.
 */
static int pm_install_apk(const char *apk, const char *apkid) {
    char cmd[MAX_PATH + 80];
    char out[768];
    char prev[96];
    char pathout[256];
    char *said;
    int cleared = 0;
    int ok;

    prev[0] = 0;
    if (__system_property_get("sys.boot_completed", prev) > 0 && prev[0] == '1') {
        if (__system_property_set("sys.boot_completed", "0") == 0) {
            cleared = 1;
            log_msg("pm: cleared sys.boot_completed for install");
        } else {
            log_msg("pm: WARN could not clear sys.boot_completed");
        }
    }

    snprintf(cmd, sizeof(cmd), "/system/bin/pm install -r \"%s\"", apk);
    run_cmd_capture(cmd, out, sizeof(out));
    ok = strstr(out, "Success") != NULL;

    /* A real replace with a different signer also returns -104. Only uninstall
     * when pm path shows the package is already on the unit. */
    if (!ok && apkid && *apkid && strstr(out, "INCONSISTENT_CERTIFICATES")) {
        snprintf(cmd, sizeof(cmd), "/system/bin/pm path %s", apkid);
        run_cmd_capture(cmd, pathout, sizeof(pathout));
        if (strstr(pathout, "package:")) {
            log_msg("pm: %s present with a different signer; uninstalling", apkid);
            snprintf(cmd, sizeof(cmd), "/system/bin/pm uninstall %s", apkid);
            run_cmd_capture(cmd, pathout, sizeof(pathout));
            snprintf(cmd, sizeof(cmd), "/system/bin/pm install -r \"%s\"", apk);
            run_cmd_capture(cmd, out, sizeof(out));
            ok = strstr(out, "Success") != NULL;
        }
    }

    if (cleared) {
        if (__system_property_set("sys.boot_completed", prev) != 0)
            log_msg("pm: WARN could not restore sys.boot_completed=%s", prev);
    }

    if (ok) return 0;
    /* pm names the file first, then says "Failure [INSTALL_FAILED_...]". */
    said = strstr(out, "Failure");
    snprintf(pm_why, sizeof(pm_why), "%s", said ? said : out[0] ? out : "no answer");
    pm_why[strcspn(pm_why, "\n")] = 0;
    log_msg("pm install failed %s: %s", apk, pm_why);
    return 1;
}

static int install_apks(const ini_file *ini, const char *root) {
    int i, rc = 0;
    for (i = 0; i < 32; i++) {
        char sec[32], apk[MAX_PATH], apkid[160];
        const char *kind, *path;
        snprintf(sec, sizeof(sec), "app.%d", i);
        if (!ini_has_section(ini, sec)) continue;
        kind = ini_get(ini, sec, "kind");
        path = ini_get(ini, sec, "path");
        if (!kind || strcmp(kind, "apk") || !path) continue;
        snprintf(apk, sizeof(apk), "%s/%s", root, path);
        if (!is_file(apk)) {
            snprintf(pm_why, sizeof(pm_why), "missing apk %s", apk);
            log_msg("%s", pm_why);
            rc = 1;
            continue;
        }
        apkid[0] = 0;
        android_pkg_id(ini, sec, apkid, sizeof(apkid));
        ui_say("Installing the app");
        if (pm_install_apk(apk, apkid[0] ? apkid : NULL) != 0) {
            /* Android is down during recovery installs. A booted unit must not
             * record the package when Package Manager rejected the apk. */
            if (framework_up()) rc = 1;
        }
    }
    return rc;
}

static int register_services(const ini_file *ini, const char *id, const char *root) {
    svc_rec *list = NULL, add[32];
    int n = 0, i, nadd = 0;
    int lk = db_hold();
    svc_list_load(&list, &n);
    for (i = 0; i < 32; i++) {
        char sec[32], qn[MAX_QNAME], resolved[MAX_PATH];
        const char *local, *kind, *path, *uid, *mode;
        svc_rec s;
        snprintf(sec, sizeof(sec), "service.%d", i);
        if (!ini_has_section(ini, sec)) continue;
        local = ini_get(ini, sec, "name");
        kind = ini_get(ini, sec, "kind");
        path = ini_get(ini, sec, "path");
        uid = ini_get(ini, sec, "uid");
        mode = ini_get(ini, sec, "mode");
        if (!local || !*local) continue;
        qname_join(qn, sizeof(qn), id, local);
        svc_forget(qn);
        svc_installing(qn);
        memset(&s, 0, sizeof(s));
        snprintf(s.qname, sizeof(s.qname), "%s", qn);
        snprintf(s.kind, sizeof(s.kind), "%s", kind ? kind : "sh");
        if (path && path[0] == '/') snprintf(resolved, sizeof(resolved), "%s", path);
        else if (path) snprintf(resolved, sizeof(resolved), "%s/%s", root, path);
        else resolved[0] = 0;
        snprintf(s.path, sizeof(s.path), "%s", resolved);
        snprintf(s.uid, sizeof(s.uid), "%s", uid ? uid : "root");
        snprintf(s.mode, sizeof(s.mode), "%s", mode ? mode : "background");
        add[nadd++] = s;
    }
    n = svc_list_put(&list, n, id, add, nadd);
    i = n < 0 ? -1 : svc_save_all(list, n);
    free(list);
    db_unlock(lk);
    return i;
}

static int start_pkg_services(const char *id) {
    svc_rec *list = NULL;
    int n = 0, i;
    char prefix[MAX_ID + 2];
    snprintf(prefix, sizeof(prefix), "%s/", id);
    svc_list_load(&list, &n);
    for (i = 0; i < n; i++) {
        if (!strncmp(list[i].qname, prefix, strlen(prefix))) svc_start(list[i].qname);
    }
    free(list);
    return 0;
}

static int stop_pkg_services(const char *id) {
    svc_rec *list = NULL;
    int n = 0, i;
    char prefix[MAX_ID + 2];
    snprintf(prefix, sizeof(prefix), "%s/", id);
    svc_list_load(&list, &n);
    for (i = 0; i < n; i++) {
        if (!strncmp(list[i].qname, prefix, strlen(prefix))) svc_stop(list[i].qname);
    }
    free(list);
    return 0;
}

/* A job's row in the Manager shows the last line the job printed, so the reason it failed has to be that line. out_at
 * and out_since pick up what a step printed, when the output goes to a file, as a queued job's does. */
static long out_at(void) {
    struct stat st;
    fflush(stdout);
    return fstat(1, &st) == 0 && S_ISREG(st.st_mode) ? (long)st.st_size : -1;
}

/* ": <the last line printed since at, without its date>", or nothing. */
static const char *out_since(long at) {
    static char s[400];
    char line[390] = "";
    int date = 0;
    fflush(stdout);
    if (at >= 0) last_line("/proc/self/fd/1", at, line, sizeof(line));
    sscanf(line, "%*4d-%*2d-%*2d %*2d:%*2d:%*2d %n", &date);
    snprintf(s, sizeof(s), "%s%s", line[date] ? ": " : "", line + date);
    return s;
}

static char hook_why[480]; /* how the last script ended: "preuninstall exited 1: <its last line>" */
static int unrecorded; /* do_fresh_install stopped because the package lists could not be saved */

/* A package below descriptor 1.2 predates LivePatch: its hooks write /system and expect `remount rw`
 * to make it writable. For them a plain remount rw also steps LivePatch's read-only farms aside
 * (NEMESIS_LEGACY_HOOK, usb.c), and they are rebuilt from the real dirs once the hook is done. */
static void ui_hold(void);

static int run_hook_script(const ini_file *ini, const char *script, const char *root, const char *key) {
    const char *v = ini_get(ini, "nemesis", "version"), *id = ini_get(ini, "nemesis", "id");
    int legacy = ver_cmp(v && *v ? v : "1.0", "1.2") < 0, rc;
    char me[16];
    long at;
    snprintf(me, sizeof(me), "%d", (int)getpid());
    if (legacy) setenv("NEMESIS_LEGACY_HOOK", "1", 1);
    setenv("NEMESIS_PACKAGE", id ? id : "", 1);
    setenv("NEMESIS_SETTING", me, 1); /* the settings it sets are only saved (setting.c inside) */
    lp_hook_watch(key, 0);
    at = out_at();
    rc = run_script(script, root, "root");
    unsetenv("NEMESIS_PACKAGE");
    unsetenv("NEMESIS_SETTING");
    snprintf(hook_why, sizeof(hook_why), "%s exited %d%s", key, rc, out_since(at));
    ui_hold();
    if (!legacy) {
        lp_hook_watch(key, 1);
        return rc;
    }
    unsetenv("NEMESIS_LEGACY_HOOK");
    /* Writing /system is what such a hook is for, and a rebuilt farm looks changed: nothing to report. */
    lp_hook_watch(key, 2);
    if (lp_aside_active()) lp_step_back("a pre-1.2 package hook");
    return rc;
}

/* say: 0 leaves the job's line as it is. */
static int run_named_hook(const ini_file *ini, const char *root, const char *key, int say) {
    char script[MAX_PATH], line[64];
    const char *rel = ini_get(ini, "nemesis", key);
    if (!hook_path(script, sizeof(script), root, rel)) return 0;
    snprintf(line, sizeof(line), "Running the %s script", key);
    if (say) ui_say(line);
    log_msg("hook %s -> %s", key, script);
    return run_hook_script(ini, script, root, key);
}

/* After an uninstall (not an update): the package's service logs (the Logs page's rows),
 * its LivePatch job log and porter reports. Call once id is unregistered. */
static void remove_pkg_logs(const char *id) {
    char p[MAX_PATH], pre[MAX_ID + 16];
    pkg_rec *list = NULL;
    int n = 0, i;
    DIR *d;
    struct dirent *e;
    snprintf(p, sizeof(p), "%s/%s", NEMESIS_LOGS, id);
    rm_rf(p);
    snprintf(p, sizeof(p), "%s/overrides/%s", NEMESIS_LOGS, id);
    rm_rf(p);
    snprintf(p, sizeof(p), "%s/livepatch-%s.log", NEMESIS_LOGS, id);
    unlink(p);
    /* porter-<id>-<app>.json: "porter-a-" also starts the reports of an installed "a-b" */
    snprintf(pre, sizeof(pre), "porter-%s-", id);
    pkg_list_load(&list, &n);
    d = opendir(NEMESIS_LOGS);
    while (d && (e = readdir(d)) != NULL) {
        size_t k = strlen(e->d_name);
        if (strncmp(e->d_name, pre, strlen(pre)) || k < 5 || strcmp(e->d_name + k - 5, ".json")) continue;
        for (i = 0; i < n; i++) {
            size_t l = strlen(list[i].id);
            if (l > strlen(id) && !strncmp(e->d_name + 7, list[i].id, l) && e->d_name[7 + l] == '-') break;
        }
        if (i < n) continue;
        snprintf(p, sizeof(p), "%s/%s", NEMESIS_LOGS, e->d_name);
        unlink(p);
    }
    if (d) closedir(d);
    free(list);
}

/* Log folders of packages that are gone: uninstall left them before 1.17.4, and the Logs page listed them by id.
 * The Manager's own folder and LivePatch's overrides/ stay, and so does a package whose folder or job is still there. */
void pkg_logs_sweep(void) {
    char p[MAX_PATH];
    pkg_rec *list = NULL;
    int n = 0, i;
    DIR *d;
    struct dirent *e;
    struct stat st;
    pkg_list_load(&list, &n);
    /* No list read: every folder would look gone. */
    d = n ? opendir(NEMESIS_LOGS) : NULL;
    while (d && (e = readdir(d)) != NULL) {
        const char *id = e->d_name;
        if (!pkg_id_ok(id) || !strcmp(id, "manager") || !strcmp(id, "overrides")) continue;
        snprintf(p, sizeof(p), "%s/%s", NEMESIS_LOGS, id);
        if (lstat(p, &st) != 0 || !S_ISDIR(st.st_mode)) continue;
        for (i = 0; i < n && strcmp(list[i].id, id); i++) {}
        if (i < n) continue;
        snprintf(p, sizeof(p), "%s/%s", NEMESIS_APPS, id);
        if (lstat(p, &st) == 0 || queue_running(id)) continue;
        log_msg("logs: %s is not installed, its logs removed", id);
        remove_pkg_logs(id);
    }
    if (d) closedir(d);
    free(list);
}

#define RESTORING "restore" /* in .<id>.old.for while that version goes back */
#define RESTORED "restored" /* it is back, but its postinstall failed: only a retry still wants the kept folder */

/* An update keeps the old version's folder here until the new one is in. Ids never start with a dot. */
static void kept_dir(const char *id, char *out, size_t cap) {
    snprintf(out, cap, "%s/.%s.old", NEMESIS_APPS, id);
}

/* Renamed first: a power cut leaves the kept folder whole or gone, never half of it. */
static void kept_drop(const char *kept) {
    char del[MAX_PATH];
    snprintf(del, sizeof(del), "%s.for", kept);
    unlink(del);
    snprintf(del, sizeof(del), "%s.del", kept);
    rm_rf(del);
    if (rename(kept, del) == 0) rm_rf(del);
    else rm_rf(kept);
}

/* Its manifest, when it can be read. */
static int uninstall_ini(const char *id, ini_file *ini, char *root, size_t cap) {
    char meta[MAX_PATH];
    snprintf(root, cap, "%s/%s", NEMESIS_APPS, id);
    snprintf(meta, sizeof(meta), "%s/NEMESIS.data", root);
    return is_file(meta) && ini_load(ini, meta) == 0;
}

/* A hook runs as its own package's job: cut off in it, that row says so. */
static void job_as(int seq) {
    char s[16];
    snprintf(s, sizeof(s), "%d", seq);
    if (seq) setenv("NEMESIS_JOB", s, 1);
}

/* Up to where nothing of the package has changed yet. force: carry on when preuninstall or pm uninstall fails. Without
 * it the package stays registered with its files, and its services run again. */
static int uninstall_begin(going *g, int allow_locked, int force) {
    pkg_rec rec;
    char root[MAX_PATH];
    ini_file ini;
    int rc = 0;
    if (pkg_find(g->id, &rec) != 0) {
        fprintf(stderr, "package not installed: %s\n", g->id);
        return 1;
    }
    if (rec.locked && !allow_locked) {
        fprintf(stderr, "package is locked: %s\n", g->id);
        return 2;
    }
    stop_pkg_services(g->id);
    if (uninstall_ini(g->id, &ini, root, sizeof(root))) {
        job_as(g->seq);
        rc = run_named_hook(&ini, root, "preuninstall", 1);
        job_as(group[0].seq);
        ini_free(&ini);
    }
    if (rc != 0 && !force) {
        log_msg("uninstall %s: %s", g->id, hook_why);
        start_pkg_services(g->id);
        fprintf(stderr, "uninstall failed: %s: %s\n", g->id, hook_why);
        return 5;
    }
    g->begun = 1;
    return 0;
}

/* The rest, once LivePatch has its patches off. */
static int uninstall_end(const going *g, int force) {
    char root[MAX_PATH], script[MAX_PATH], tmpun[MAX_PATH];
    ini_file ini;
    int have_ini = uninstall_ini(g->id, &ini, root, sizeof(root));
    ui_say("Removing the package");
    if (have_ini && pm_uninstall_apks(&ini, root) && !force) {
        log_msg("uninstall %s: apps still installed", g->id);
        ini_free(&ini);
        start_pkg_services(g->id);
        lp_swap_flush(); /* shortcut: its patches are already off; a retried uninstall finds nothing to port */
        return 5;
    }
    svc_remove_prefix(g->id);
    if (have_ini) {
        if (hook_path(script, sizeof(script), root, ini_get(&ini, "nemesis", "postuninstall")) && is_file(script)) {
            snprintf(tmpun, sizeof(tmpun), "%s/postun-%s.sh", NEMESIS_TMP, g->id);
            copy_file(script, tmpun, 0755);
            ui_say("Running the postuninstall script");
            job_as(g->seq);
            run_hook_script(&ini, tmpun, root, "postuninstall");
            job_as(group[0].seq);
            unlink(tmpun);
        }
        ini_free(&ini);
    }
    rm_rf(root);
    kept_dir(g->id, root, sizeof(root));
    kept_drop(root); /* an update a power cut stopped kept it */
    pkg_remove(g->id);
    lp_finish_remove(g->id);
    settings_drop(g->id);
    remove_pkg_logs(g->id);
    log_msg("uninstalled %s", g->id);
    return 0;
}

/* The uninstalls waiting right behind the group's last join its list, once nothing that stays needs them. One that
 * cannot come along keeps its turn, and fails or not by itself. Returns how many are new. */
static int group_look(void) {
    char id[MAX_ID];
    int n = 0, seq;
    if (!group_n || !group[0].seq) return 0;
    while ((seq = queue_behind(group[group_n - 1].seq, id, sizeof(id))) && seq != group_no) {
        pkg_rec rec;
        if (group_has(id) || pkg_find(id, &rec) != 0 || rec.locked || print_dependents(id, NULL, 0) > 0
            || group_add(id, seq) != 0) group_no = seq;
        else n++;
    }
    return n;
}

/* Those from i on stay, or get their own turn. */
static void group_cut(int i) {
    int k;
    for (k = i; k < group_n; k++) {
        if (!group[k].begun) continue;
        start_pkg_services(group[k].id);
        if (group[k].seq) queue_give_back(group[k].seq);
    }
    group_n = i;
}

/* Everything is ready: from here on they cannot be cancelled. Returns the first that was, or whose preuninstall fails;
 * group_n: none. */
static int group_begin(void) {
    int i;
    for (i = 1; i < group_n; i++) {
        if (group[i].begun) continue;
        if (queue_take(group[i].seq, group[i].id) != 0) break;
        if (uninstall_begin(&group[i], 0, 0) != 0) {
            queue_give_back(group[i].seq);
            break;
        }
        log_msg("uninstall %s: goes with job %d, %s", group[i].id, group[0].seq, group[0].id);
    }
    return i;
}

/* For lp_prepare: the i-th package that goes along. NULL: no more. */
const char *uninstall_with(int i) {
    return i + 1 < group_lp ? group[i + 1].id : NULL;
}

/* Did one come in while it waits for its ports? */
int uninstall_joined(void) {
    static time_t last;
    time_t now = time(NULL);
    if (now == last) return 0;
    last = now;
    return group_look() > 0;
}

/* Is id one that came in? */
int uninstall_waits(const char *id) {
    int i;
    for (i = group_lp; i < group_n; i++)
        if (!strcmp(group[i].id, id)) return 1;
    return 0;
}

/* The group's first has begun. The rest of each chain is re-ported while the old output stays mounted; the others wait
 * in the queue until that is done. id: the first's, not the list's own copy, which moves when one comes in. */
static int group_livepatch(const char *id) {
    const char *why;
    long at;
    int i, r;
    for (;;) {
        group_look();
        group_lp = group_n;
        at = out_at();
        if ((r = lp_prepare(id, NULL, NULL, NULL, NULL)) == LP_AGAIN) continue;
        group_n = group_lp; /* one that came in and shares nothing: its own turn is as good */
        if (r != 0) break;
        if ((i = group_begin()) == group_n) {
            if (lp_commit(id) == 0) return 0;
            break;
        }
        group_no = group[i].seq;
        group_cut(i);
    }
    why = out_since(at);
    group_cut(1);
    start_pkg_services(id);
    fprintf(stderr, "uninstall failed: %s: LivePatch could not re-port the other packages%s\n", id, why);
    return 5;
}

/* One package, and with it those waiting behind it in the queue. */
static int uninstall_now(const char *id, int force) {
    int i, rc;
    if (group_add(id, force ? 0 : queue_uninstalling(id)) != 0) return 1;
    if (group[0].seq && pkg_find(id, NULL) != 0) { /* a power cut came after it was gone and before its job was */
        lp_finish_remove(id);
        return 0;
    }
    if ((rc = uninstall_begin(&group[0], 0, force)) != 0 || (rc = group_livepatch(id)) != 0) return rc;
    for (i = 0; i < group_n; i++) {
        if ((rc = uninstall_end(&group[i], force)) != 0) break;
        if (i) queue_taken_done(group[i].seq, group[0].seq);
    }
    if (rc) group_cut(i ? i : 1); /* the failed one too: its own turn says why */
    if (rc && !i) fprintf(stderr, "uninstall failed: %s: Android app still installed\n", id); /* after what group_cut started */
    return i ? 0 : rc;
}

/* All that is written so far on the storage that dir is on, to be there after a power cut: once the lists have the
 * package, nothing would say that its files are empty. Not each file by itself: that takes longer. */
static void files_saved(const char *dir) {
    int fd = open(dir, O_RDONLY);
    if (fd < 0 || syscall(__NR_syncfs, fd) != 0) sync();
    if (fd >= 0) close(fd);
}

/* preinstall, then LivePatch (ported into livepatch/work/<id>), files, commit, postinstall. again: the
 * old version going back after a failed update, whose outputs are still there: no room to check for. */
static int do_fresh_install(const char *stage, ini_file *ini, const char *id, const char *name,
                            const char *version, const char *types, int locked, int again) {
    char dest[MAX_PATH];
    pkg_rec rec;
    int rc, first;
    unrecorded = 0;
    snprintf(dest, sizeof(dest), "%s/%s", NEMESIS_APPS, id);
    rc = run_named_hook(ini, stage, "preinstall", 1);
    if (rc != 0) {
        log_msg("install %s: %s", id, hook_why);
        fprintf(stderr, "install failed: %s: %s\n", id, hook_why);
        return rc;
    }
    if (!again && lp_check(ini, id) != 0) return 25;
    if ((rc = lp_prepare(id, ini, name, version, stage)) != 0) return rc == LP_UNSURE && !again ? 28 : 26;
    ui_say("Copying files");
    rm_rf(dest);
    mkdir_p(dest, 0755);
    if (copy_tree(stage, dest) != 0) {
        log_msg("copy tree failed %s -> %s", stage, dest);
        rm_rf(dest);
        return 1;
    }
    if (install_apks(ini, dest) != 0) {
        pm_uninstall_apks(ini, dest);
        rm_rf(dest);
        fprintf(stderr, "pm install failed: %s\n", pm_why);
        return 1;
    }
    if (lp_commit(id) != 0) {
        pm_uninstall_apks(ini, dest);
        rm_rf(dest);
        return 1;
    }
    files_saved(dest);
    memset(&rec, 0, sizeof(rec));
    snprintf(rec.id, sizeof(rec.id), "%s", id);
    snprintf(rec.name, sizeof(rec.name), "%s", name);
    rec.locked = locked;
    snprintf(rec.types, sizeof(rec.types), "%s", types);
    if (pkg_find(id, NULL) != 0) settings_drop(id); /* not an update: a file that is there is not the owner's */
    /* Missing from the lists, it is not installed (a full partition). Its files stay for a retry, as after a power
     * cut here; an update takes them off to put the old version back. */
    if (register_services(ini, id, dest) != 0 || pkg_upsert(&rec) != 0) {
        int e = errno;
        /* Not installed, so none of its services may run: svcmgr would start one in restart mode. If they cannot come
         * off the list either, they are marked stopped. */
        if (svc_remove_prefix(id) != 0) stop_pkg_services(id);
        log_msg("install %s: package list not saved: %s", id, strerror(e));
        fprintf(stderr, "install failed: %s: could not save the package list: %s\n", id, strerror(e));
        unrecorded = 1;
        return 1;
    }
    first = settings_sync(id, ini); /* before postinstall, which may read them or bring the owner's old ones over */
    rc = run_named_hook(ini, dest, "postinstall", 1);
    if (first) settings_begin(id);
    if (rc != 0) log_msg("install %s: %s", id, hook_why);
    lp_swap_flush();
    start_pkg_services(id);
    if (rc != 0) fprintf(stderr, "installed %s, but its %s\n", id, hook_why);
    return rc;
}

/* A failed update installs the old version again from its kept folder. Its LivePatch entries never left,
 * so nothing is ported. */
static int reinstall_kept(const char *kept, const char *id, int locked) {
    char meta[MAX_PATH], err[128];
    ini_file ini;
    pkg_meta m;
    int rc = -1;
    snprintf(meta, sizeof(meta), "%s/NEMESIS.data", kept);
    if (!is_file(meta) || ini_load(&ini, meta) != 0) return -1;
    if (meta_parse(&ini, &m, err, sizeof(err)) == 0)
        rc = do_fresh_install(kept, &ini, id, m.name, m.pkg_ver, m.types, locked, 1);
    ini_free(&ini);
    return rc;
}

/* stdout and stderr to /dev/null and back. log_msg still writes nemesis.log. The saved ones close on exec:
 * a process a script leaves running must not hold the caller's pipe open. */
static void out_hide(int *saved) {
    int fd, i;
    fflush(stdout);
    fflush(stderr);
    for (i = 0; i < 2; i++)
        if ((saved[i] = dup(i + 1)) >= 0) fcntl(saved[i], F_SETFD, FD_CLOEXEC);
    if (saved[0] < 0 || saved[1] < 0 || (fd = open("/dev/null", O_WRONLY)) < 0) return;
    dup2(fd, 1);
    dup2(fd, 2);
    close(fd);
}

static void out_back(const int *saved) {
    int i;
    fflush(stdout);
    fflush(stderr);
    for (i = 0; i < 2; i++)
        if (saved[i] >= 0) {
            dup2(saved[i], i + 1);
            close(saved[i]);
        }
}

/* Any spelling counts; it is renamed to NEMESIS.data, the only name readers of
 * apps/<id>/ open. `dir` is a freshly extracted stage. */
static int dir_has_meta(const char *dir) {
    DIR *d;
    struct dirent *e;
    char from[MAX_PATH], to[MAX_PATH];
    int found = 0;
    d = opendir(dir);
    if (!d) return 0;
    while ((e = readdir(d))) {
        if (!strcasecmp(e->d_name, "NEMESIS.data")) {
            found = 1;
            snprintf(from, sizeof(from), "%s/%s", dir, e->d_name);
            break;
        }
    }
    closedir(d);
    if (found) {
        snprintf(to, sizeof(to), "%s/NEMESIS.data", dir);
        if (strcmp(from, to) && rename(from, to) != 0) return 0;
    }
    return found;
}

/* Paths in NEMESIS.data are relative to the directory that contains it.
 * A zip of the folder, rather than of its contents, still installs. */
int package_root(const char *stage, char *out, size_t cap) {
    DIR *d;
    struct dirent *e;
    char child[MAX_PATH];
    int hits = 0;
    if (dir_has_meta(stage)) {
        snprintf(out, cap, "%s", stage);
        return 0;
    }
    d = opendir(stage);
    if (!d) return -1;
    while ((e = readdir(d))) {
        if (e->d_name[0] == '.') continue;
        if (!strcmp(e->d_name, "__MACOSX")) continue;
        snprintf(child, sizeof(child), "%s/%s", stage, e->d_name);
        if (!dir_has_meta(child)) continue;
        hits++;
        snprintf(out, cap, "%s", child);
    }
    closedir(d);
    return hits == 1 ? 0 : -1;
}

int cmd_install(int argc, char **argv) {
    int update = 0, i, locked_exist = 0, accept_risk = 0, compat, core = 0, force = 0, try = 0;
    const char *zip = NULL;
    char stage[MAX_PATH], stage_top[MAX_PATH], reasons[1024], line[160];
    const char *id;
    ini_file ini;
    pkg_meta meta;
    pkg_rec existing;
    char oldroot[MAX_PATH], kept[MAX_PATH];
    int have_existing, kept_stays = 0;
    for (i = 0; i < argc; i++) {
        if (!strcmp(argv[i], "--update")) update = 1;
        else if (!strcmp(argv[i], "--accept-risk")) accept_risk = 1;
        else if (!strcmp(argv[i], "--core")) core = 1;
        else if (!strcmp(argv[i], "--force")) force = 1;
        else if (!strcmp(argv[i], "--try-anyway")) try = 1;
        else if (argv[i][0] != '-') zip = argv[i];
    }
    if (!zip) {
        fprintf(stderr, "usage: nemesis install [--update] [--core] [--force] [--accept-risk] [--try-anyway] <zip>\n");
        return 1;
    }
    if (!is_file(zip)) {
        fprintf(stderr, "missing zip: %s\n", zip);
        return 1;
    }
    ensure_dirs();
    job_guard("install");
    ui_reset();
    if (load_zip_meta(zip, &ini, &meta) != 0) return 1;
    if (core) { /* in the popup of NEMESIS's update */
        snprintf(line, sizeof(line), "Updating %s", meta.name);
        ui_fix(line);
    }
    id = meta.id;
    /* Not a risk to accept, nor one --force skips: the HU may not start again. */
    if (!core && meta_blacklisted(id, meta.pkg_ver)) {
        const char *v = meta.pkg_ver[0] ? meta.pkg_ver : "no version";
        printf("blacklisted %s|%s|%s\n", id, meta.name, v);
        fflush(stdout);
        fprintf(stderr, BLACKLIST_MSG "\n", meta.name, v);
        ini_free(&ini);
        return 27;
    }
    have_existing = pkg_find(id, &existing) == 0;
    if (have_existing && existing.locked) locked_exist = 1;
    /* --core: a built-in package from a NEMESIS update; it may replace a
     * locked package and is locked itself. */
    if (have_existing && locked_exist && !core) {
        fprintf(stderr, "package is locked and cannot be updated: %s\n", id);
        ini_free(&ini);
        return 2;
    }
    if (have_existing && !update) {
        fprintf(stderr, "already installed: %s (pass --update)\n", id);
        ini_free(&ini);
        return 3;
    }
    if (have_existing && print_dependents(id, meta.pkg_ver[0] ? meta.pkg_ver : "0", 1) > 0) {
        fprintf(stderr, "update blocked: %s %s does not satisfy installed dependents\n",
                id, meta.pkg_ver[0] ? meta.pkg_ver : "(no version)");
        ini_free(&ini);
        return 21;
    }
    if (!core && print_conflicts(&meta) > 0) {
        fprintf(stderr, "install blocked: uninstall the packages %s is incompatible with\n", id);
        ini_free(&ini);
        return 23;
    }
    reasons[0] = 0;
    if (!core && meta_deps_unmet(&meta, installed_version, reasons, sizeof(reasons)) > 0) {
        printf("%s", reasons);
        fflush(stdout);
        fprintf(stderr, "install blocked: %s needs the dependencies above. "
                        "Install or update them, then install it again.\n", id);
        ini_free(&ini);
        return 22;
    }
    compat = pkg_compat(&meta, reasons, sizeof(reasons));
    /* Not a risk to accept: this binary would skip what the package asks for. */
    if (meta_too_new(&meta)) {
        printf("compat=incompatible\n%s", reasons);
        fflush(stdout);
        fprintf(stderr, "Package \"%s\" requires newer version of NEMESIS.\n", meta.name);
        ini_free(&ini);
        return 24;
    }
    if (compat == COMPAT_NONE && !accept_risk) {
        printf("compat=incompatible\n%s", reasons);
        fflush(stdout);
        fprintf(stderr, "package not marked compatible: %s (pass --accept-risk)\n", id);
        ini_free(&ini);
        return 20;
    }
    if (compat != COMPAT_FULL)
        log_msg("install %s: compat=%s%s", id, compat_name(compat), accept_risk ? " (risk accepted)" : "");
    snprintf(stage, sizeof(stage), "%s/%s", STAGE_DIR, id);
    snprintf(stage_top, sizeof(stage_top), "%s", stage);
    {
        /* Up to 1.17.3 the stage was NEMESIS_TMP/stage, and an old version's preuninstall may look
         * there for the new one to tell an update from an uninstall: keep that path working. */
        struct stat ls;
        if (lstat(NEMESIS_TMP "/stage", &ls) != 0 || !S_ISLNK(ls.st_mode)) {
            rm_rf(NEMESIS_TMP "/stage");
            if (symlink(STAGE_DIR, NEMESIS_TMP "/stage") != 0)
                log_msg("install %s: no link at %s/stage errno=%d", id, NEMESIS_TMP, errno);
        }
    }
    ui_say("Unpacking");
    rm_rf(stage);
    mkdir_p(stage, 0755);
    if ((i = zip_extract(zip, stage)) != 0) {
        if (i != -2) fprintf(stderr, "unzip failed\n");
        ini_free(&ini);
        rm_rf(stage);
        return 1;
    }
    {
        char pkgroot[MAX_PATH];
        if (package_root(stage, pkgroot, sizeof(pkgroot)) != 0) {
            fprintf(stderr, "invalid package metadata\n");
            ini_free(&ini);
            rm_rf(stage);
            return 1;
        }
        if (strcmp(pkgroot, stage))
            snprintf(stage, sizeof(stage), "%s", pkgroot);
    }
    snprintf(oldroot, sizeof(oldroot), "%s/%s", NEMESIS_APPS, id);
    kept_dir(id, kept, sizeof(kept));
    if (have_existing && update) {
        char oldmeta[MAX_PATH];
        ini_file oldini;
        int resumed;
        char zmd5[33], was[40] = "", forf[MAX_PATH];
        /* A run of this update that a power cut stopped kept the version from before it. What apps/<id> holds is
         * that run's, so it is removed, and the kept one stays the way back until the new version is in.
         * .<id>.old.for holds the md5 of the zip whose update kept the folder: only a run of that update resumes.
         * A folder an earlier job left behind is not the way back from this one, so it goes, unless apps/<id> holds
         * no version, or a restore did not finish there: then it is the only one left. */
        md5_file_hex(zip, zmd5);
        snprintf(forf, sizeof(forf), "%s.for", kept);
        read_file(forf, was, sizeof(was));
        was[strcspn(was, "\n")] = 0;
        snprintf(oldmeta, sizeof(oldmeta), "%s/NEMESIS.data", kept);
        resumed = is_file(oldmeta);
        snprintf(oldmeta, sizeof(oldmeta), "%s/NEMESIS.data", oldroot);
        if (strcmp(was, zmd5) && strcmp(was, RESTORING) && is_file(oldmeta)) resumed = 0;
        if (!resumed) kept_drop(kept);
        /* On storage before anything changes: without it, a run after a power cut would take this update's way
         * back for a leftover and delete it. */
        if ((!resumed || strcmp(was, zmd5)) && (write_file(forf, zmd5, 0644) != 0 || fsync_path(forf) != 0)) {
            log_msg("update %s: cannot write %s", id, forf);
            fprintf(stderr, "update failed: %s: cannot write %s\n", id, forf);
            ini_free(&ini);
            rm_rf(stage_top);
            return 1;
        }
        ui_say("Removing the old version");
        stop_pkg_services(id);
        if (is_file(oldmeta) && ini_load(&oldini, oldmeta) == 0) {
            /* Same rule as uninstall: a failed removal keeps the old version
             * working. --core and --force (recovery, Android down) carry on, and so does a resumed run. */
            int stop = !core && !force && !resumed;
            int hook = run_named_hook(&oldini, oldroot, "preuninstall", 0);
            int apks = hook && stop ? 0 : pm_uninstall_apks(&oldini, oldroot);
            if ((hook || apks) && stop) {
                const char *why = hook ? hook_why : "Android app still installed";
                log_msg("update %s: old version could not be removed: %s", id, why);
                ini_free(&oldini);
                ini_free(&ini);
                rm_rf(stage_top);
                start_pkg_services(id);
                fprintf(stderr, "update failed: %s: old version could not be removed: %s\n", id, why);
                return 5;
            }
            svc_remove_prefix(id);
            run_named_hook(&oldini, oldroot, "postuninstall", 0);
            ini_free(&oldini);
            if (!resumed && rename(oldroot, kept) != 0)
                log_msg("update %s: old version not kept errno=%d", id, errno);
        } else {
            svc_remove_prefix(id);
        }
        rm_rf(oldroot);
        log_msg("update replacing %s", id);
    }
    lp_try(id, try);
    i = do_fresh_install(stage, &ini, id, meta.name, meta.pkg_ver, meta.types, core, 0);
    /* Copied in but not recorded, the new version is not in either: it comes off, as when its copy fails. */
    if (i != 0 && unrecorded && have_existing) {
        pm_uninstall_apks(&ini, oldroot);
        rm_rf(oldroot);
    }
    ini_free(&ini);
    rm_rf(stage_top);
    /* The new version did not get in: the old one goes back. The new version's ports go to the cache. What this
     * prints stays out of the job's last line, which the Manager shows: why the update failed. */
    if (i != 0 && have_existing) {
        char left[MAX_PATH];
        int saved[2], r, deps = 0, off = 1;
        snprintf(left, sizeof(left), "%s/NEMESIS.data", oldroot);
        if (!is_file(left)) {
            out_hide(saved);
            ui_fix("Putting the old version back");
            lp_discard(id);
            r = reinstall_kept(kept, id, existing.locked);
            if (is_file(left)) { /* back, though its postinstall may have failed, as on any install */
                log_msg("update %s failed: the old version is installed again (rc=%d)", id, r);
                /* Not recorded either, so its services are off: the kept copy stays for a restore. */
                if (unrecorded) {
                    snprintf(left, sizeof(left), "%s.for", kept);
                    kept_stays = write_file(left, RESTORED, 0644) == 0;
                }
            } else {
                lp_discard(id); /* what that attempt left */
                rm_rf(oldroot); /* and in its folder, which has no NEMESIS.data: no version is installed there */
                log_msg("update %s failed, and the old version could not be installed again (rc=%d)", id, r);
                if ((deps = print_dependents(id, NULL, 0)) > 0) {
                    /* Packages built on it keep their base: it stays, patches and all. If the kept folder cannot
                     * move back, it stays where it is. */
                    if (rename(kept, oldroot) != 0) {
                        kept_stays = 1;
                        log_msg("update %s: the old version stays in %s errno=%d", id, kept, errno);
                    }
                } else {
                    /* Gone too: do not keep listing a package with no files, nor keep its patches mounted. */
                    ui_fix("Taking off the old version's changes");
                    off = lp_prepare(id, NULL, NULL, NULL, NULL) == 0 && lp_commit(id) == 0;
                    pkg_remove(id);
                    lp_finish_remove(id);
                    settings_drop(id);
                }
            }
            out_back(saved);
            if (deps)
                fprintf(stderr, "%s could not be installed again. Packages that depend on it keep its patches: "
                                "install it again\n", meta.name);
            if (!off) fprintf(stderr, "LivePatch could not take off the old version's patches\n");
        }
    }
    if (have_existing && !kept_stays) kept_drop(kept);
    if (i == 0) fprintf(stdout, "ok %s %s\n", have_existing ? "updated" : "installed", id);
    return i;
}

/* A damaged package gets the version back that a stopped update set aside. No zip or connection needed. */
int cmd_restore(const char *id) {
    pkg_rec rec;
    pkg_meta m;
    char root[MAX_PATH], kept[MAX_PATH], forf[MAX_PATH], was[40] = "", reasons[1024] = "";
    const char *why;
    int r, again;
    long at;
    if (!id || pkg_find(id, &rec) != 0) {
        fprintf(stderr, "package not installed: %s\n", id ? id : "");
        return 1;
    }
    ensure_dirs();
    job_guard("restore");
    ui_reset();
    snprintf(root, sizeof(root), "%s/%s", NEMESIS_APPS, id);
    kept_dir(id, kept, sizeof(kept));
    snprintf(forf, sizeof(forf), "%s.for", kept);
    read_file(forf, was, sizeof(was));
    /* a power cut stopped this, and apps/<id> may hold half of it; or its postinstall failed */
    again = !strcmp(was, RESTORING) || !strcmp(was, RESTORED);
    if (installed_meta(id, &m) == 0 && !again) {
        printf("ok %s is not damaged\n", id);
        return 0;
    }
    if (kept_meta(id, &m) != 0) {
        fprintf(stderr, "restore failed: no earlier version of %s is kept\n", rec.name);
        return 1;
    }
    /* Packages may have come and gone since. */
    if (print_conflicts(&m) > 0) {
        fprintf(stderr, "restore blocked: uninstall the packages %s is incompatible with\n", id);
        return 23;
    }
    if (meta_deps_unmet(&m, installed_version, reasons, sizeof(reasons)) > 0) {
        printf("%s", reasons);
        fflush(stdout);
        fprintf(stderr, "restore blocked: %s needs the dependencies above\n", id);
        return 22;
    }
    if (strcmp(was, RESTORING) && (write_file(forf, RESTORING, 0644) != 0 || fsync_path(forf) != 0)) {
        fprintf(stderr, "restore failed: %s: cannot write %s\n", id, forf);
        return 1;
    }
    stop_pkg_services(id);
    svc_remove_prefix(id);
    lp_discard(id);
    rm_rf(root);
    at = out_at();
    r = reinstall_kept(kept, id, rec.locked);
    if (unrecorded || installed_meta(id, &m) != 0) { /* still kept, for another try */
        why = out_since(at);
        lp_discard(id);
        rm_rf(root);
        log_msg("restore %s failed rc=%d", id, r);
        fprintf(stderr, "restore failed: %s could not be installed again%s\n", rec.name, why);
        return r ? r : 1;
    }
    if (r != 0) { /* in, as after any install whose postinstall fails; a retry does it over */
        write_file(forf, RESTORED, 0644);
        log_msg("restored %s %s, postinstall rc=%d", id, m.pkg_ver, r);
        fprintf(stderr, "%s %s is back, but its %s\n", rec.name, m.pkg_ver, hook_why);
        return r;
    }
    kept_drop(kept);
    log_msg("restored %s %s", id, m.pkg_ver);
    printf("ok restored %s\n", id);
    return 0;
}

int cmd_uninstall(int argc, char **argv) {
    const char *id = NULL;
    int i, force = 0, rc;
    for (i = 0; i < argc; i++) {
        if (!strcmp(argv[i], "--force")) force = 1;
        else if (argv[i][0] != '-') id = argv[i];
    }
    if (!id || !*id) {
        fprintf(stderr, "usage: nemesis uninstall [--force] <package-id>\n");
        return 1;
    }
    ensure_dirs();
    job_guard("uninstall");
    if (pkg_find(id, NULL) == 0 && print_dependents(id, NULL, 1) > 0) {
        fprintf(stderr, "uninstall blocked: other packages depend on %s\n", id);
        return 4;
    }
    ui_reset();
    rc = uninstall_now(id, force);
    if (rc == 0) {
        fprintf(stdout, "ok uninstalled %s\n", id);
        fflush(stdout);
    }
    return rc;
}

/* Clears the live-UI files so a run starts blank; the job and its hooks then populate them. */
void ui_reset(void) {
    unlink(UI_STATUS);
    unlink(UI_PROGRESS);
    unlink(UI_ERROR);
}

/* By rename: the Manager polls these, and a half-written file reads as none. The temp is per process, as a hook's
 * `nemesis ui status` can write while the job does. */
int ui_put(const char *path, const char *line) {
    char tmp[MAX_PATH];
    snprintf(tmp, sizeof(tmp), "%s.%d.tmp", path, (int)getpid());
    if (write_file(tmp, line, 0644) == 0 && rename(tmp, path) == 0) return 0;
    unlink(tmp);
    return 1;
}

static int ui_fixed;
static char ui_fixed_line[160];

static void ui_line(const char *line) {
    char l[160];
    snprintf(l, sizeof(l), "%s\n", line);
    ui_put(UI_STATUS, l);
}

/* After a hook: its own `nemesis ui status` stands only while it runs, not over the fixed line for good. */
static void ui_hold(void) {
    if (ui_fixed) ui_line(ui_fixed_line);
}

/* What the job is doing now, for its row in the Manager: up to 48 characters, no full stop. Plain words, but steps and
 * scripts by their real names: a picture of the screen has to tell a developer what ran. */
void ui_say(const char *line) {
    if (!ui_fixed) ui_line(line);
}

/* One line for all that follows, whatever its steps say; the bar starts over. */
void ui_fix(const char *line) {
    ui_fixed = 1;
    snprintf(ui_fixed_line, sizeof(ui_fixed_line), "%s", line);
    unlink(UI_PROGRESS);
    ui_line(line);
}

/* Hooks report install/uninstall progress the Manager popup polls:
 *   nemesis ui status <text>                 (one line under "Installing…")
 *   nemesis ui progress <type> <max> <cur>   (type 0=percent, 1=count)
 *   nemesis ui error <text>                  (shown if the op fails)
 *   nemesis ui clear                         (wipe all four)
 * An empty status/error text clears that one file. */
int cmd_ui(int argc, char **argv) {
    const char *sub = argc > 0 ? argv[0] : "";
    mkdir_p(SESSION_DIR, 0755);
    chmod(SESSION_DIR, 0777);
    if (!strcmp(sub, "status") || !strcmp(sub, "error")) {
        const char *path = !strcmp(sub, "status") ? UI_STATUS : UI_ERROR;
        char line[600];
        if (argc < 2 || !argv[1][0]) {
            unlink(path);
            return 0;
        }
        snprintf(line, sizeof(line), "%s\n", argv[1]);
        return ui_put(path, line);
    }
    if (!strcmp(sub, "progress")) {
        char line[64], *e1, *e2, *e3;
        long type, max, cur;
        if (argc < 4) {
            fprintf(stderr, "usage: nemesis ui progress <type> <max> <current>\n");
            return 1;
        }
        type = strtol(argv[1], &e1, 10);
        max = strtol(argv[2], &e2, 10);
        cur = strtol(argv[3], &e3, 10);
        if (*e1 || *e2 || *e3 || (type != 0 && type != 1)) {
            fprintf(stderr, "ui progress: type (0|1) max current must be integers\n");
            return 1;
        }
        snprintf(line, sizeof(line), "%ld %ld %ld\n", type, max, cur);
        return ui_put(UI_PROGRESS, line);
    }
    if (!strcmp(sub, "clear")) {
        ui_reset();
        return 0;
    }
    fprintf(stderr, "usage: nemesis ui status|progress|error|clear ...\n");
    return 1;
}

static void print_meta(const pkg_meta *m) {
    char esc[META_DETAIL_MAX * 12 + 1];
    printf("id=%s\nname=%s\nversion=%s\ntype=%s\ntypes=%s\npackage-version=%s\n",
           m->id, m->name, m->meta_ver, m->types, m->types, m->pkg_ver);
    meta_escape_field(m->short_desc, esc, sizeof(esc));
    printf("short-desc=%s\n", esc);
    meta_escape_field(m->detailed_desc, esc, sizeof(esc));
    printf("detailed-desc=%s\n", esc);
    meta_escape_field(m->changelog, esc, sizeof(esc));
    printf("changelog=%s\n", esc);
    printf("depends=%s\nos=%s\nmodels=%s\n", m->depends, m->os, m->models);
}

/* What pkg-list and pkg-info show of an installed package. An update moves its folder aside before the new
 * version goes in: until that is in, the unit has the version kept from before it. */
static int shown_meta(const char *id, pkg_meta *m) {
    char kept[MAX_PATH];
    if (installed_meta(id, m) == 0) return 0;
    kept_dir(id, kept, sizeof(kept));
    return meta_in(kept, m);
}

/* A file the Manager can open: the installed copy, the one an update kept until the new version is in, or one
 * read out of the zip. */
static void favicon_file(const pkg_meta *m, const char *zip, char *out, size_t cap) {
    out[0] = 0;
    if (!m->favicon[0]) return;
    if (!zip) {
        char kept[MAX_PATH];
        snprintf(out, cap, "%s/%s/%s", NEMESIS_APPS, m->id, m->favicon);
        if (is_file(out)) return;
        kept_dir(m->id, kept, sizeof(kept));
        snprintf(out, cap, "%s/%s", kept, m->favicon);
        if (!is_file(out)) out[0] = 0;
        return;
    }
    {
        unsigned char *buf = malloc(FAVICON_MAX);
        size_t len = 0;
        int fd, rc = buf ? zip_extract_bin(zip, m->favicon, buf, FAVICON_MAX, &len) : -1;
        if (rc == -2) log_msg("favicon %s of %s is over %d bytes", m->favicon, m->id, FAVICON_MAX);
        if (rc == 0) {
            mkdir_p(SESSION_DIR "/icons", 0755);
            chmod(SESSION_DIR "/icons", 0755);
            snprintf(out, cap, "%s/icons/%s.img", SESSION_DIR, m->id);
            fd = open(out, O_CREAT | O_TRUNC | O_WRONLY, 0644);
            if (fd < 0 || write(fd, buf, len) != (ssize_t)len) out[0] = 0;
            if (fd >= 0) close(fd);
            chmod(out, 0644);
        }
        free(buf);
    }
}

/* pkg-info <zip|installed-id>: descriptor fields, one key=value per line. */
int cmd_pkg_info(const char *arg) {
    ini_file ini;
    pkg_meta m, kept;
    pkg_rec rec;
    char reasons[1024], have[32];
    int inst, bad, c;
    if (!arg) return 1;
    if (is_file(arg)) {
        if (load_zip_meta(arg, &ini, &m) != 0) return 1;
        ini_free(&ini);
    } else if (pkg_find(arg, &rec) == 0) {
        if (shown_meta(arg, &m) != 0) {
            /* Damaged, with no kept folder to show either: its record is all there is to say. */
            memset(&m, 0, sizeof(m));
            snprintf(m.id, sizeof(m.id), "%s", rec.id);
            snprintf(m.name, sizeof(m.name), "%s", rec.name);
            snprintf(m.types, sizeof(m.types), "%s", rec.types);
        }
    } else {
        fprintf(stderr, "missing zip or package: %s\n", arg);
        return 1;
    }
    inst = pkg_find(m.id, &rec) == 0;
    print_meta(&m);
    {
        char fav[MAX_PATH];
        favicon_file(&m, is_file(arg) ? arg : NULL, fav, sizeof(fav));
        printf("favicon=%s\n", fav);
    }
    if (is_file(arg)) printf("syswrite=%d\n", zip_syswrite(arg, m.meta_ver));
    have[0] = 0;
    if (inst) installed_version(m.id, have, sizeof(have));
    bad = inst && damaged(m.id);
    printf("installed=%d\ninstalled-version=%s\nlocked=%d\ndamaged=%d\n", inst, have, inst ? rec.locked : 0, bad);
    if (inst && !is_file(arg) && settings_any(m.id)) printf("settings=1\n");
    if (bad && kept_meta(m.id, &kept) == 0) printf("kept=1\nkept-version=%s\n", kept.pkg_ver); /* for restore */
    if (m.meta_ver[0]) { /* empty: no descriptor to judge */
        c = pkg_compat(&m, reasons, sizeof(reasons));
        printf("compat=%s\n%s", compat_name(c), reasons);
    }
    fflush(stdout);
    /* For a zip: what else would stop installing it right now. */
    if (is_file(arg)) {
        if (inst) print_dependents(m.id, m.pkg_ver[0] ? m.pkg_ver : "0", 1);
        print_conflicts(&m);
    }
    return 0;
}

/* conflicts <id> [version]: "conflict <id>|<name>" for each installed package that names it as incompatible, before
 * there is a zip for pkg-info to read. Without a version, only those that take none of it. */
int cmd_conflicts(int argc, char **argv) {
    pkg_meta m;
    if (argc < 1) {
        fprintf(stderr, "usage: nemesis conflicts <package-id> [package-version]\n");
        return 1;
    }
    memset(&m, 0, sizeof(m));
    snprintf(m.id, sizeof(m.id), "%s", argv[0]);
    if (argc > 1) snprintf(m.pkg_ver, sizeof(m.pkg_ver), "%s", argv[1]);
    print_conflicts(&m);
    return 0;
}

/* blacklist: the list, one entry per line. blacklist <id> <version>: exit 1 and the
 * owner's message when that version is on it, else 0. */
int cmd_blacklist(int argc, char **argv) {
    const char *p = NEMESIS_BLACKLIST;
    char item[160];
    if (argc >= 2) {
        if (!meta_blacklisted(argv[0], argv[1])) return 0;
        printf(BLACKLIST_MSG "\n", argc > 2 ? argv[2] : argv[0], argv[1][0] ? argv[1] : "no version");
        return 1;
    }
    while (meta_list_next(&p, item, sizeof(item))) printf("%s\n", item);
    return 0;
}

static int descriptor_compat(const char *os, const char *models, const char *depends, const char *ver,
                             const char *os_id, const char *model, char *reasons, size_t cap) {
    pkg_meta m;
    memset(&m, 0, sizeof(m));
    snprintf(m.os, sizeof(m.os), "%s", os);
    snprintf(m.models, sizeof(m.models), "%s", models);
    snprintf(m.depends, sizeof(m.depends), "%s", depends);
    snprintf(m.meta_ver, sizeof(m.meta_ver), "%s", ver);
    return meta_compat(&m, os_id, model, installed_version, reasons, cap);
}

/* compat-check <os> <models> [depends] [version]: the same verdict for a descriptor the
 * Store got from the portal, before any zip is on the unit. version: the descriptor's own. */
int cmd_compat_check(int argc, char **argv) {
    char reasons[1024], os_id[PROP_VALUE_MAX], model[128];
    int c;
    if (argc < 2) {
        fprintf(stderr, "usage: nemesis compat-check <os> <models> [depends] [version]\n");
        return 1;
    }
    device_ids(os_id, sizeof(os_id), model, sizeof(model));
    c = descriptor_compat(argv[0], argv[1], argc > 2 ? argv[2] : "", argc > 3 ? argv[3] : "",
                          os_id, model, reasons, sizeof(reasons));
    printf("compat=%s\nos=%s\nmodel=%s\n%s", compat_name(c), os_id, model, reasons);
    fflush(stdout);
    return 0;
}

static void batch_one(const char *os, const char *models, const char *depends, const char *ver,
                      const char *os_id, const char *model) {
    char reasons[1024];
    int c = descriptor_compat(os, models, depends, ver, os_id, model, reasons, sizeof(reasons));
    /* a reason cut at the buffer's end has no newline of its own */
    printf("compat=%s\n%s%s--\n", compat_name(c), reasons,
           reasons[0] && reasons[strlen(reasons) - 1] != '\n' ? "\n" : "");
}

/* compat-batch (<os> <models> <depends>)... | -f <file>: compat-check for a whole Store list in one
 * process. The file has one "os<TAB>models<TAB>depends[<TAB>version]" line per row: the Manager's calls go
 * through the root daemon, which takes 32 arguments. Each verdict and its reason lines end with a "--" line. */
int cmd_compat_batch(int argc, char **argv) {
    char os_id[PROP_VALUE_MAX], model[128];
    int i;
    if (argc == 2 && !strcmp(argv[0], "-f")) {
        static char line[8192];
        FILE *f = fopen(argv[1], "r");
        if (!f) {
            fprintf(stderr, "cannot read %s\n", argv[1]);
            return 1;
        }
        device_ids(os_id, sizeof(os_id), model, sizeof(model));
        while (fgets(line, sizeof(line), f)) {
            char *models, *deps, *ver, *nl = strchr(line, '\n');
            int ch, cut = !nl && !feof(f);
            if (cut) /* longer than any descriptor allows: still one block for the row */
                while ((ch = fgetc(f)) != EOF && ch != '\n') {
                }
            line[strcspn(line, "\r\n")] = 0;
            models = strchr(line, '\t');
            deps = models ? strchr(models + 1, '\t') : NULL;
            if (cut || !deps) {
                printf("compat=unknown\n--\n");
                continue;
            }
            *models++ = 0;
            *deps++ = 0;
            ver = strchr(deps, '\t');
            if (ver) *ver++ = 0;
            batch_one(line, models, deps, ver ? ver : "", os_id, model);
        }
        fclose(f);
        fflush(stdout);
        return 0;
    }
    if (argc % 3) {
        fprintf(stderr, "usage: nemesis compat-batch (<os> <models> <depends>)... | -f <file>\n");
        return 1;
    }
    device_ids(os_id, sizeof(os_id), model, sizeof(model));
    for (i = 0; i < argc; i += 3) batch_one(argv[i], argv[i + 1], argv[i + 2], "", os_id, model);
    fflush(stdout);
    return 0;
}

/* compat <zip|installed-id>: full / partial / incompatible plus reason lines. */
int cmd_compat(const char *arg) {
    ini_file ini;
    pkg_meta m;
    char reasons[1024], os_id[PROP_VALUE_MAX], model[128];
    int c;
    if (!arg) {
        fprintf(stderr, "usage: nemesis compat <zip|package-id>\n");
        return 1;
    }
    if (is_file(arg)) {
        if (load_zip_meta(arg, &ini, &m) != 0) return 1;
        ini_free(&ini);
    } else if (pkg_find(arg, NULL) != 0 || installed_meta(arg, &m) != 0) {
        fprintf(stderr, "missing zip or package: %s\n", arg);
        return 1;
    }
    device_ids(os_id, sizeof(os_id), model, sizeof(model));
    c = meta_compat(&m, os_id, model, installed_version, reasons, sizeof(reasons));
    printf("compat=%s\nos=%s\nmodel=%s\n%s", compat_name(c), os_id, model, reasons);
    fflush(stdout);
    return 0;
}

/*
 * id|name|locked|types|package-version|short-desc|favicon|damaged. The first four fields
 * are what 1.15 Managers read; name and short-desc are percent-encoded (% | CR LF).
 */
int cmd_pkg_list(void) {
    pkg_rec *list = NULL;
    int n = 0, i;
    seed_core_packages();
    pkg_list_load(&list, &n);
    for (i = 0; i < n; i++) {
        pkg_meta m;
        char esc[META_SHORT_MAX * 12 + 1], name[MAX_NAME * 3];
        if (shown_meta(list[i].id, &m) != 0) memset(&m, 0, sizeof(m));
        char fav[MAX_PATH];
        /* The descriptor's name first: older versions cut a name at its bar when they rewrote the record. */
        meta_escape_field(m.name[0] ? m.name : list[i].name, name, sizeof(name));
        meta_escape_field(m.short_desc, esc, sizeof(esc));
        favicon_file(&m, NULL, fav, sizeof(fav));
        printf("%s|%s|%d|%s|%s|%s|%s|%d\n", list[i].id, name, list[i].locked, list[i].types,
               m.pkg_ver, esc, fav, damaged(list[i].id));
    }
    free(list);
    fflush(stdout);
    return 0;
}

int cmd_pkg_launch(const char *id) {
    pkg_rec rec;
    char root[MAX_PATH], meta[MAX_PATH];
    ini_file ini;
    int i, launched = 0;
    if (!id || !*id) {
        fprintf(stderr, "usage: nemesis pkg-launch <package-id>\n");
        return 1;
    }
    if (pkg_find(id, &rec) != 0) {
        fprintf(stderr, "package not installed: %s\n", id);
        return 1;
    }
    snprintf(root, sizeof(root), "%s/%s", NEMESIS_APPS, id);
    snprintf(meta, sizeof(meta), "%s/NEMESIS.data", root);
    if (!is_file(meta) || ini_load(&ini, meta) != 0) {
        fprintf(stderr, "missing package metadata: %s\n", id);
        return 1;
    }
    for (i = 0; i < 32; i++) {
        char sec[32], script[MAX_PATH], cmd[MAX_PATH + 80];
        const char *kind, *path, *comp, *pkg;
        snprintf(sec, sizeof(sec), "app.%d", i);
        if (!ini_has_section(&ini, sec)) continue;
        kind = ini_get(&ini, sec, "kind");
        path = ini_get(&ini, sec, "path");
        comp = ini_get(&ini, sec, "component");
        pkg = ini_get(&ini, sec, "package");
        if ((comp && *comp) || (pkg && *pkg)) {
            char apkid[160], apk[MAX_PATH];
            const char *shown = (comp && *comp) ? comp : pkg;
            if (!shell_quoted_ok(shown)) {
                fprintf(stderr, "activity launch failed: %s\n", id);
                ini_free(&ini);
                return 1;
            }
            /* A NEMESIS install while Android is down leaves the apk on disk
             * and never registers it. Launch is the next chance to install,
             * unless a queue job is at work on the package: its apps are the job's. */
            if (framework_up() && kind && !strcmp(kind, "apk") && path && *path &&
                android_pkg_id(&ini, sec, apkid, sizeof(apkid)) == 0 && app_listed(apkid) != 1 &&
                !pm_has_app(apkid)) {
                int saved[2], bad = 0, busy = queue_running(id);
                snprintf(apk, sizeof(apk), "%s/%s", root, path);
                out_hide(saved); /* its log lines stay in the log: the Manager shows what pkg-launch prints */
                if (!busy) bad = pm_install_apk(apk, apkid);
                /* A job that began meanwhile may have run its pm uninstall first: take the app back.
                 * If the package stays, the next launch installs it again. */
                if (!busy && !bad && (queue_running(id) || pkg_find(id, NULL) != 0)) {
                    busy = 1;
                    log_msg("launch %s: a job began during the install; %s taken back", id, apkid);
                    snprintf(cmd, sizeof(cmd), "/system/bin/pm uninstall %s >/dev/null 2>&1", apkid);
                    run_cmd(cmd);
                }
                out_back(saved);
                if (busy) {
                    fprintf(stderr, "package is busy: %s\n", id);
                    ini_free(&ini);
                    return 1;
                }
                if (bad) {
                    fprintf(stderr, "pm install failed: %s\n", pm_why);
                    ini_free(&ini);
                    return 1;
                }
            }
            /* The Manager shows pkg-launch output: only a script's own text is meant for it. */
            if (comp && *comp) {
                snprintf(cmd, sizeof(cmd),
                         "/system/bin/am start -n '%s' -f 0x10000000 >/dev/null", comp);
            } else {
                snprintf(cmd, sizeof(cmd),
                         "/system/bin/monkey -p '%s' -c android.intent.category.LAUNCHER 1 >/dev/null",
                         pkg);
            }
            if (run_cmd(cmd) != 0) {
                fprintf(stderr, "activity launch failed: %s\n", shown);
                ini_free(&ini);
                return 1;
            }
            launched = 1;
        } else if (kind && !strcmp(kind, "sh") && path && *path) {
            if (path[0] == '/') snprintf(script, sizeof(script), "%s", path);
            else snprintf(script, sizeof(script), "%s/%s", root, path);
            setenv("NEMESIS_PACKAGE", id, 1);
            run_script(script, root, "root");
            unsetenv("NEMESIS_PACKAGE");
            launched = 1;
        }
    }
    {
        svc_rec *list = NULL;
        int n = 0, j;
        char prefix[MAX_ID + 2];
        snprintf(prefix, sizeof(prefix), "%s/", id);
        svc_list_load(&list, &n);
        for (j = 0; j < n; j++) {
            if (strncmp(list[j].qname, prefix, strlen(prefix))) continue;
            if (!strcmp(list[j].kind, "instance")) {
                svc_start_ex(list[j].qname, 1);
                launched = 1;
            }
        }
        free(list);
    }
    ini_free(&ini);
    if (!launched) {
        fprintf(stderr, "package has nothing to launch: %s\n", id);
        return 1;
    }
    printf("ok launched %s\n", id);
    fflush(stdout);
    return 0;
}

static const char *USB_HANDLER_META =
    "[nemesis]\n"
    "version=" META_VERSION "\n"
    "id=usb-handler\n"
    "name=USB Handler\n"
    "type=service\n"
    "package-version=" NEMESIS_VERSION "\n"
    "short-desc=\"Runs NEMESIS packages and scripts from a USB stick.\"\n"
    "os=any\n"
    "models=any\n"
    "\n"
    "[service.0]\n"
    "name=usb-handler\n"
    "kind=sh\n"
    "path=svc/usb-handler.sh\n"
    "uid=root\n"
    "mode=restart\n";

static const char *USB_HANDLER_SH =
    "#!/system/bin/sh\n"
    "export PATH=/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin\n"
    "exec /system/xbin/nemesis usb-handler\n";

static const char *MONITOR_META =
    "[nemesis]\n"
    "version=" META_VERSION "\n"
    "id=" MONITOR_ID "\n"
    "name=Update Monitor\n"
    "type=service\n"
    "package-version=" NEMESIS_VERSION "\n"
    "short-desc=\"Asks the Manager to check for NEMESIS updates.\"\n"
    "os=any\n"
    "models=any\n"
    "\n"
    "[service.0]\n"
    "name=update-monitor\n"
    "kind=sh\n"
    "path=svc/update-monitor.sh\n"
    "uid=root\n"
    "mode=restart\n";

/* The Manager decides whether a check is due. Short sleeps, so a killed
 * instance leaves no long-lived sleep behind. */
static const char *MONITOR_SH =
    "#!/system/bin/sh\n"
    "export PATH=/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin\n"
    "while true; do\n"
    "    if [ \"$(getprop sys.boot_completed)\" = \"1\" ]; then\n"
    "        am broadcast -f 32 -a com.nemesis.manager.UPDATE_TICK -n " MANAGER_EVENTS " >/dev/null 2>&1\n"
    "    fi\n"
    "    n=0\n"
    "    while [ $n -lt 60 ]; do\n"
    "        sleep 60\n"
    "        n=$((n + 1))\n"
    "    done\n"
    "done\n";

static void seed_core(const char *id, const char *name, const char *svc,
                      const char *meta_text, const char *script) {
    char root[MAX_PATH], sh[MAX_PATH], meta[MAX_PATH], svcdir[MAX_PATH], q[MAX_PATH];
    char fp[MAX_PATH], failp[MAX_PATH];
    pkg_rec rec;
    ini_file ini;
    snprintf(root, sizeof(root), "%s/%s", NEMESIS_APPS, id);
    mkdir_p(root, 0755);
    snprintf(svcdir, sizeof(svcdir), "%s/svc", root);
    mkdir_p(svcdir, 0755);
    snprintf(meta, sizeof(meta), "%s/NEMESIS.data", root);
    snprintf(sh, sizeof(sh), "%s/%s.sh", svcdir, svc);
    /* Runs on every boot and every pkg-list: a truncating rewrite on a full partition left these empty. */
    write_whole(meta, meta_text, 0644);
    write_whole(sh, script, 0755);
    memset(&ini, 0, sizeof(ini));
    ini_load_mem(&ini, meta_text);
    register_services(&ini, id, root);
    ini_free(&ini);
    memset(&rec, 0, sizeof(rec));
    snprintf(rec.id, sizeof(rec.id), "%s", id);
    snprintf(rec.name, sizeof(rec.name), "%s", name);
    rec.locked = 1;
    snprintf(rec.types, sizeof(rec.types), "%s", "service");
    pkg_upsert(&rec);
    snprintf(q, sizeof(q), "%s/%s", id, svc);
    pid_path_for(fp, sizeof(fp), q);
    snprintf(failp, sizeof(failp), "%s.fails", fp);
    unlink(failp);
}

int seed_core_packages(void) {
    ensure_dirs();
    seed_core(LOCKED_ID, "USB Handler", "usb-handler", USB_HANDLER_META, USB_HANDLER_SH);
    seed_core(MONITOR_ID, "Update Monitor", "update-monitor", MONITOR_META, MONITOR_SH);
    return 0;
}

/* Replaces dst with a copy of src, keeping dst's owner, mode and SELinux label.
 * The copy is synced before the rename, so power loss leaves the old file or
 * the new one, never a truncated boot script. */
int replace_keep_attrs(const char *src, const char *dst) {
    char tmp[MAX_PATH], label[256];
    struct stat st, want, got;
    ssize_t n;
    int fd;
    if (stat(dst, &st) != 0 || stat(src, &want) != 0) return -1;
    n = lgetxattr(dst, "security.selinux", label, sizeof(label));
    errno = 0; /* the size check sets none, so it must not report this call's */
    snprintf(tmp, sizeof(tmp), "%s.nemesis-new", dst);
    unlink(tmp);
    if (copy_file(src, tmp, st.st_mode & 0777) != 0) goto fail;
    if (chown(tmp, st.st_uid, st.st_gid) != 0 || chmod(tmp, st.st_mode & 07777) != 0) goto fail;
    if (n > 0 && lsetxattr(tmp, "security.selinux", label, (size_t)n, 0) != 0) {
        /* Real units boot with SELinux disabled and refuse the write: the label means nothing there. */
        if (errno != EOPNOTSUPP) goto fail;
        log_msg("replace %s: label not kept errno=%d", dst, errno);
    }
    fd = open(tmp, O_RDONLY);
    if (fd < 0) goto fail;
    if (fsync(fd) != 0) {
        close(fd);
        goto fail;
    }
    close(fd);
    if (stat(tmp, &got) != 0 || got.st_size != want.st_size) goto fail;
    if (rename(tmp, dst) != 0) goto fail;
    return 0;
fail:
    log_msg("replace %s failed errno=%d", dst, errno);
    unlink(tmp);
    return -1;
}

/* Drops the marked block from qb_runtime.sh and, if hook is given, appends that
 * file. One replacement: there is no moment with the hook half gone. */
int qb_rewrite(const char *hook) {
    FILE *in, *out;
    char tmp[MAX_PATH], line[MAX_LINE], text[8192];
    int skip = 0, rc, found = 0, depth = 0, n = 0, bad = 0;
    char last = '\n';
    if (!is_file(QB_RUNTIME)) return 0;
    if (hook) {
        n = read_file(hook, text, sizeof(text));
        if (n <= 0 || n >= (int)sizeof(text) - 1) return -1;
    }
    ensure_dirs();
    snprintf(tmp, sizeof(tmp), "%s/qb_runtime.new", NEMESIS_TMP);
    in = fopen(QB_RUNTIME, "r");
    out = fopen(tmp, "w");
    if (!in || !out) {
        if (in) fclose(in);
        if (out) fclose(out);
        return -1;
    }
    while (fgets(line, sizeof(line), in)) {
        char *t = line;
        if (strstr(line, QB_MARKER)) {
            found = 1;
            skip = 1;
            depth = 0;
            continue;
        }
        if (skip) {
            while (*t == ' ' || *t == '\t') t++;
            if (t[0] == 'i' && t[1] == 'f' &&
                (t[2] == ' ' || t[2] == '\t' || t[2] == '['))
                depth++;
            if (t[0] == 'f' && t[1] == 'i' &&
                (t[2] == 0 || t[2] == '\n' || t[2] == '\r' || t[2] == ' ' ||
                 t[2] == '\t' || t[2] == ';' || t[2] == '#')) {
                depth--;
                if (depth <= 0) skip = 0;
            }
            continue;
        }
        if (fputs(line, out) == EOF) bad = 1;
        if (line[0]) last = line[strlen(line) - 1];
    }
    if (ferror(in)) bad = 1;
    fclose(in);
    if (hook) {
        /* No blank line: stripping must give back the file byte for byte. */
        if (last != '\n' && fputc('\n', out) == EOF) bad = 1;
        if (fputs(text, out) == EOF) bad = 1;
        if (text[n - 1] != '\n' && fputc('\n', out) == EOF) bad = 1;
    }
    if (fflush(out) != 0 || ferror(out)) bad = 1;
    if (fclose(out) != 0) bad = 1;
    if (bad) {
        unlink(tmp);
        return -1;
    }
    rc = (found || hook) ? replace_keep_attrs(tmp, QB_RUNTIME) : 0;
    unlink(tmp);
    return rc;
}

/* The watchdog and svcmgr respawn each other and write into /data/nemesis.
 * A wipe asked for over the root socket runs in a worker forked from the
 * watchdog, so killing the watchdog does not end the wipe. */
static int daemon_role(pid_t pid) {
    char path[64], buf[256];
    int fd, n, a1;
    snprintf(path, sizeof(path), "/proc/%d/cmdline", (int)pid);
    fd = open(path, O_RDONLY);
    if (fd < 0) return 0;
    n = (int)read(fd, buf, sizeof(buf) - 1);
    close(fd);
    if (n <= 0) return 0;
    buf[n] = 0;
    /* argv[0] then argv[1], NUL separated. */
    if (!strstr(buf, "nemesis")) return 0;
    a1 = (int)strlen(buf) + 1;
    if (a1 >= n) return 0; /* no argv[1] in what was read */
    if (!strcmp(buf + a1, "watchdog") || !strcmp(buf + a1, "svcmgr")) return 1;
    return 0;
}

/* Every watchdog and svcmgr, not only the ones in the pidfiles: an older
 * copy left by a restart would rewrite /data/nemesis after it is removed. */
void stop_daemons(void) {
    int round;
    for (round = 0; round < 3; round++) {
        DIR *d = opendir("/proc");
        struct dirent *e;
        int hit = 0;
        if (!d) return;
        while ((e = readdir(d))) {
            pid_t pid = (pid_t)atoi(e->d_name);
            if (pid <= 1 || pid == getpid() || pid == getppid()) continue;
            if (!pid_alive(pid) || !daemon_role(pid)) continue;
            kill(pid, SIGKILL);
            log_msg("stopped daemon pid=%d", (int)pid);
            hit++;
        }
        closedir(d);
        if (!hit) return;
        usleep(300000);
    }
}

static void wipe_say(const char *what, const pkg_rec *r) {
    fprintf(stdout, "wipe %s %s|%s\n", what, r->id, r->name);
    fflush(stdout);
}

/* Exit codes: 0 wiped (and rebooting), 1 core files left, 3 a package
 * uninstall failed and it is still installed, maybe with others past it. */
int cmd_wipe(int argc, char **argv) {
    pkg_rec *list = NULL;
    int n = 0, i, k, bad, confirm = 0, reboot = 1;
    for (i = 0; i < argc; i++) {
        if (!strcmp(argv[i], "--confirm")) confirm = 1;
        else if (!strcmp(argv[i], "--no-reboot")) reboot = 0;
    }
    if (!confirm) {
        fprintf(stderr, "usage: nemesis wipe --confirm [--no-reboot]\n");
        return 1;
    }
    ensure_dirs();
    job_guard("wipe");
    queue_hold(1);
    log_msg("wipe begin");
    /* packages.db is in install order. */
    pkg_list_load(&list, &n);
    for (i = 0; i < n && group_add(list[i].id, 0) == 0; i++) {}
    if (i < n) {
        free(list);
        queue_hold(0);
        return 1;
    }
    /* "wipe step ..." lines are the Manager's progress text. */
    if (n) wipe_say("step uninstall", &list[0]);
    for (i = 0; i < n && uninstall_begin(&group[i], 1, 0) == 0; i++) {}
    group_n = bad = i; /* those up to one that refuses go */
    if (i && group_livepatch(list[0].id) != 0) bad = i = 0;
    for (k = 0; k < i; k++) {
        if (k) wipe_say("step uninstall", &list[k]);
        if (uninstall_end(&group[k], 0) != 0 && bad == i) bad = k;
    }
    if (bad < n) {
        log_msg("wipe blocked by %s", list[bad].id);
        wipe_say("blocked", &list[bad]);
        free(list);
        queue_hold(0);
        return 3;
    }
    free(list);
    fprintf(stdout, "wipe step restore\n");
    fflush(stdout);
    /* Put OTA, SELinux and ADB back to what they were before NEMESIS touched them. */
    host_state_restore();
    stop_daemons();
    purge_manager_dalvik();
    if (remount_system(1) != 0)
        log_msg("wipe: remount /system rw failed errno=%d", errno);
    lp_wrapper_remove();
    unlink(MANAGER_APK);
    unlink(INSTALL_RECOVERY);
    cacerts_remove_owned(NULL);
    if (qb_rewrite(NULL) != 0) {
        /* The hook checks for the binary first, so it does nothing once NEMESIS is gone. */
        log_msg("wipe: could not remove the boot hook from %s errno=%d", QB_RUNTIME, errno);
        fprintf(stdout, "wipe warning boot hook stayed in %s\n", QB_RUNTIME);
        fflush(stdout);
    }
    unlink(BIN_PATH);
    log_msg("wipe: removing %s", NEMESIS_ROOT);
    fprintf(stdout, "wipe step remove\n");
    fflush(stdout);
    /* No log_msg past this point: it would recreate /data/nemesis. */
    storage_wipe();
    rm_rf(NEMESIS_ROOT);
    rm_rf(NEMESIS_TMP);
    purge_manager_dalvik();
    if (path_exists(BIN_PATH) || path_exists(MANAGER_APK) || path_exists(INSTALL_RECOVERY)) {
        fprintf(stderr, "wipe incomplete: /system stayed read-only\n");
        fprintf(stdout, "wipe incomplete\n");
        fflush(stdout);
        return 1;
    }
    fprintf(stdout, "ok wiped\n");
    fflush(stdout);
    /* Hook reboots folded into this one, or dropped with --no-reboot. */
    reboot_req_clear();
    if (reboot) {
        sleep(1);
        real_reboot("reboot");
    }
    return 0;
}
