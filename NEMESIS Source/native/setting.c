/* A package's settings: the [setting.N] sections of its NEMESIS.data, the file their values are in, and telling the
 * package when one changes. The Manager and the package itself change them through here, so both see the same values.
 * The format: examples/package-settings/README.md. Host-tested in tests/setting_host_test.c. */
#include "nemesis.h"

#include <ctype.h>
#include <poll.h>
#include <regex.h>
#include <signal.h>
#include <sys/file.h>
#include <sys/inotify.h>
#include <sys/prctl.h>
#include <sys/wait.h>
#include <time.h>

#ifndef SETTING_SH
#define SETTING_SH "/system/bin/sh"
#define SETTING_AM "/system/bin/am"
/* How long the package's scripts may take: told of a change, reading the values back, a button's. */
#define TELL_SEC 10
#define READ_SEC 5
#define RUN_SEC 60
#endif

#define SET_MAX 256
#define SET_KEY_MAX 32
#define SET_CHOICES 32
/* 255 characters of up to 3 bytes. The root daemon takes no longer argument (SU_MAX_ARG). */
#define SET_CHARS 255
#define SET_VAL (SET_CHARS * 3 + 1)
/* How long a change waits for the one before it. */
#define LOCK_SEC 15

enum { T_CHECKBOX, T_CHOICE, T_MULTI, T_SLIDER, T_NUMBER, T_TEXT, T_APP, T_COLOR, T_INFO, T_HIDDEN,
       T_BUTTON, T_HEADING, T_PAGE, /* no value from here on */
       T_UNKNOWN }; /* of a newer NEMESIS: it has a value, and the Manager does not show it */
static const char *const TYPES[T_UNKNOWN] = {"checkbox", "choice", "multi", "slider", "number", "text", "app", "color",
                                             "info", "hidden", "button", "heading", "page"};

enum { F_KEY, F_TYPE, F_TITLE, F_SUMMARY, F_CHOICES, F_MIN, F_MAX, F_STEP, F_UNIT, F_HINT, F_SECRET, F_PAGE, F_APPLIES,
       F_BUTTON, F_CONFIRM, /* `list` prints up to here */
       F_DEFAULT, F_SHOW_IF, F_PATTERN, F_RUN, F_COUNT };
static const char *const FIELDS[F_COUNT] = {"key", "type", "title", "summary", "choices", "min", "max", "step", "unit",
                                            "hint", "secret", "page", "applies", "button", "confirm",
                                            "default", "show-if", "pattern", "run"};

typedef struct {
    int no, type;
    const char *f[F_COUNT]; /* into the ini_file; "" when it is not there */
    char def[SET_VAL], val[SET_VAL];
} setting;

static int has_value(const setting *s) {
    return s->type < T_BUTTON || s->type == T_UNKNOWN;
}

/* Its value is the owner's to change, not the package's own. */
static int owners(const setting *s) {
    return has_value(s) && s->type != T_INFO && s->type != T_HIDDEN && s->type != T_UNKNOWN;
}

static setting *find_key(setting *s, int n, const char *key) {
    int i;
    for (i = 0; i < n; i++)
        if (*key && !strcmp(s[i].f[F_KEY], key)) return &s[i];
    return NULL;
}

static size_t chars(const char *s) {
    size_t n = 0;
    for (; *s; s++) n += ((unsigned char)*s & 0xC0) != 0x80;
    return n;
}

static int plain_text(const char *s) {
    for (; *s; s++)
        if ((unsigned char)*s < 32 || *s == 127) return 0;
    return 1;
}

/* The bytes of a space at s, or of what looks like one or turns the text around it. 0: it is something else. */
static int gap(const char *s) {
    const unsigned char *p = (const unsigned char *)s;
    if (*p && (*p <= 32 || *p == 127)) return 1;
    if (p[0] == 0xC2 && p[1] >= 0x80 && p[1] <= 0xA0) return 2;
    if (p[0] == 0xE2 && p[1] == 0x80 && ((p[2] >= 0x80 && p[2] <= 0x8B) || (p[2] >= 0xA8 && p[2] <= 0xAF))) return 3;
    if (p[0] == 0xE2 && p[1] == 0x81 && (p[2] == 0x9F || p[2] == 0xA0)) return 3;
    return !strncmp(s, "\xE3\x80\x80", 3) || !strncmp(s, "\xEF\xBB\xBF", 3) ? 3 : 0;
}

/* in without the spaces at its ends. The bytes left, from *in on. */
static size_t trimmed(const char **in) {
    const char *p, *end;
    int g;
    while ((g = gap(*in)) > 0) *in += g;
    for (p = end = *in; *p; )
        if ((g = gap(p)) > 0) p += g;
        else end = ++p;
    return (size_t)(end - *in);
}

static int blank(const char *s) {
    return trimmed(&s) == 0;
}

/* For the screen: any number of spaces and line breaks in a row are one space. */
static void squeeze(const char *in, char *out, size_t cap) {
    size_t n = 0, len = trimmed(&in);
    const char *end = in + len;
    int g;
    while (in < end && n + 1 < cap) {
        if ((g = gap(in)) == 0) out[n++] = *in++;
        else if (in += g, !gap(in)) out[n++] = ' ';
    }
    out[n] = 0;
}

static int utf8_ok(const char *s) {
    const unsigned char *p = (const unsigned char *)s;
    while (*p) {
        int more = *p < 0x80 ? 0 : *p >= 0xC2 && *p < 0xE0 ? 1 : (*p & 0xF0) == 0xE0 ? 2 : *p >= 0xF0 && *p < 0xF5 ? 3 : -1;
        if (more < 0 || (*p == 0xED && p[1] >= 0xA0) || (*p == 0xF0 && p[1] < 0x90) || (*p == 0xF4 && p[1] > 0x8F))
            return 0;
        for (p++; more > 0; more--)
            if ((*p++ & 0xC0) != 0x80) return 0;
    }
    return 1;
}

/* The next part of a list with sep between its parts, in out. 0 at the end; *p starts at the list. */
static int part(const char **p, char sep, char *out, size_t cap) {
    const char *s = *p, *e;
    size_t n;
    if (!s || !*s) return 0;
    e = strchr(s, sep);
    n = e ? (size_t)(e - s) : strlen(s);
    *p = e ? e + 1 : NULL;
    while (n && *s == ' ') s++, n--;
    while (n && s[n - 1] == ' ') n--;
    if (n >= cap) n = cap - 1;
    memcpy(out, s, n);
    out[n] = 0;
    return 1;
}

static int in_list(const char *list, char sep, const char *word) {
    char w[SET_VAL];
    while (part(&list, sep, w, sizeof(w)))
        if (!strcmp(w, word)) return 1;
    return 0;
}

/* ---- numbers: whole ones of 10^-dec, so 0.1 stays 0.1 ---- */

static int decimals(const setting *s) {
    const char *p = strchr(s->f[F_STEP], '.');
    return p ? (int)strlen(p + 1) : 0;
}

static int num(const char *s, int dec, long long *out) {
    long long v = 0;
    int neg = *s == '-', digits = 0, frac = -1;
    for (s += neg; *s; s++) {
        if ((*s == '.' || *s == ',') && frac < 0) {
            frac = 0;
            continue;
        }
        if (!isdigit((unsigned char)*s) || ++digits > 12) return -1;
        if (frac == dec) {
            if (*s != '0') return -1;
            continue;
        }
        if (frac >= 0) frac++;
        v = v * 10 + (*s - '0');
    }
    if (!digits) return -1;
    for (frac = frac < 0 ? 0 : frac; frac < dec; frac++) v *= 10;
    *out = neg ? -v : v;
    return 0;
}

static void num_text(long long v, int dec, char *out, size_t cap) {
    long long one = 1, a = v < 0 ? -v : v;
    int i;
    for (i = 0; i < dec; i++) one *= 10;
    if (dec) snprintf(out, cap, "%s%lld.%0*lld", v < 0 ? "-" : "", a / one, dec, a % one);
    else snprintf(out, cap, "%lld", v);
}

/* ---- does a value fit? ---- */

static int fit_number(const setting *s, const char *in, char *out, char *why, size_t wcap) {
    const char *lo = s->f[F_MIN], *hi = s->f[F_MAX], *step = *s->f[F_STEP] ? s->f[F_STEP] : "1";
    int dec = decimals(s);
    long long v = 0, a = 0, b = 0, st = 1;
    int bad = num(in, dec, &v) != 0;
    if (*lo) num(lo, dec, &a);
    if (*hi) num(hi, dec, &b);
    num(step, dec, &st);
    if (bad || (*lo && v < a) || (*hi && v > b)) {
        if (*lo && *hi) snprintf(why, wcap, "enter a number from %s to %s", lo, hi);
        else if (*lo || *hi) snprintf(why, wcap, "enter a number, %s %s", *lo ? "at least" : "at most", *lo ? lo : hi);
        else snprintf(why, wcap, "enter a number");
        return -1;
    }
    if ((v - a) % st) {
        snprintf(why, wcap, "enter a number in steps of %s", step);
        return -1;
    }
    num_text(v, dec, out, SET_VAL);
    return 0;
}

static int fit_text(const setting *s, const char *in, char *out, char *why, size_t wcap) {
    size_t n = chars(in), lo = (size_t)atoi(s->f[F_MIN]), hi = *s->f[F_MAX] ? (size_t)atoi(s->f[F_MAX]) : SET_CHARS;
    regex_t re;
    snprintf(out, SET_VAL, "%s", in);
    if (!*in && !*s->f[F_DEFAULT]) return 0; /* back to nothing entered */
    if (n < lo || n > hi) {
        if (lo == hi) snprintf(why, wcap, "enter %d characters", (int)lo);
        else if (lo) snprintf(why, wcap, "enter %d to %d characters", (int)lo, (int)hi);
        else snprintf(why, wcap, "enter at most %d characters", (int)hi);
        return -1;
    }
    if (*s->f[F_PATTERN] && regcomp(&re, s->f[F_PATTERN], REG_EXTENDED | REG_NOSUB) == 0) {
        int no = regexec(&re, in, 0, NULL, 0);
        regfree(&re);
        if (no) {
            if (*s->f[F_HINT]) snprintf(why, wcap, "it should look like this: %s", s->f[F_HINT]);
            else snprintf(why, wcap, "it does not have the right form");
            return -1;
        }
    }
    return 0;
}

/* The word of one choice, "word:Label" or only a word. */
static void word_of(char *choice) {
    choice[strcspn(choice, ":")] = 0;
}

/* The ticked ones, in the order of choices=, each once. Words that are not among them are left out. */
static int pick_multi(const setting *s, const char *in, char *out, char *why, size_t wcap) {
    const char *p;
    char w[SET_VAL];
    int n = 0, lo = atoi(s->f[F_MIN]), hi = *s->f[F_MAX] ? atoi(s->f[F_MAX]) : SET_CHOICES;
    out[0] = 0;
    for (p = s->f[F_CHOICES]; part(&p, '|', w, sizeof(w)); ) {
        word_of(w);
        if (!in_list(in, ',', w)) continue;
        if (n++) strcat(out, ",");
        strcat(out, w);
    }
    if (n < lo || n > hi) {
        snprintf(why, wcap, "choose at %s %d", n < lo ? "least" : "most", n < lo ? lo : hi);
        return -1;
    }
    return 0;
}

static int fit_multi(const setting *s, const char *in, char *out, char *why, size_t wcap) {
    const char *p = in;
    char w[SET_VAL];
    while (part(&p, ',', w, sizeof(w))) {
        const char *q = s->f[F_CHOICES];
        char c[256];
        int known = !*w;
        while (!known && part(&q, '|', c, sizeof(c))) {
            word_of(c);
            known = !strcmp(c, w);
        }
        if (!known) {
            snprintf(why, wcap, "\"%.60s\" is not one of the choices", w);
            return -1;
        }
    }
    return pick_multi(s, in, out, why, wcap);
}

/* in as it is kept, in out (SET_VAL): without spaces at its ends. Else -1, and why, in words for the owner. */
static int fit(const setting *s, const char *in, char *out, char *why, size_t wcap) {
    const char *p;
    char w[256], text[SET_VAL];
    size_t len = trimmed(&in);
    if (len < sizeof(text)) {
        memcpy(text, in, len);
        text[len] = 0;
    }
    if (len >= sizeof(text) || chars(text) > SET_CHARS) {
        snprintf(why, wcap, "enter at most %d characters", SET_CHARS);
        return -1;
    }
    in = text;
    if (!plain_text(in) || !utf8_ok(in)) {
        snprintf(why, wcap, "it has to be one line of text, in UTF-8");
        return -1;
    }
    switch (s->type) {
    case T_CHECKBOX:
        if (!strcmp(in, "1") || !strcasecmp(in, "on") || !strcasecmp(in, "true") || !strcasecmp(in, "yes")) p = "1";
        else if (!strcmp(in, "0") || !strcasecmp(in, "off") || !strcasecmp(in, "false") || !strcasecmp(in, "no")) p = "0";
        else break;
        strcpy(out, p);
        return 0;
    case T_CHOICE:
    case T_COLOR:
        for (p = s->f[F_CHOICES]; part(&p, '|', w, sizeof(w)); ) {
            word_of(w);
            if (s->type == T_COLOR ? strcasecmp(w, in) : strcmp(w, in)) continue;
            strcpy(out, w);
            return 0;
        }
        break;
    case T_MULTI:
        return fit_multi(s, in, out, why, wcap);
    case T_SLIDER:
    case T_NUMBER:
        return fit_number(s, in, out, why, wcap);
    case T_TEXT:
        return fit_text(s, in, out, why, wcap);
    case T_APP:
        for (p = in; *p && (isalnum((unsigned char)*p) || *p == '_' || *p == '.'); p++) {}
        if (*p || (*in && !strchr(in, '.'))) {
            snprintf(why, wcap, "that is not the package name of an app");
            return -1;
        }
        /* fall through */
    default:
        snprintf(out, SET_VAL, "%s", in);
        return 0;
    }
    snprintf(why, wcap, "\"%.60s\" is not one of the choices", in);
    return -1;
}

/* ---- the descriptor ---- */

static int key_ok(const char *k) {
    size_t n = strlen(k);
    return n && n <= SET_KEY_MAX && k[0] != '-' &&
           strspn(k, "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_-") == n;
}

/* A script inside the package. */
static int rel_path_ok(const char *p) {
    return *p && *p != '/' && !strstr(p, "..") && plain_text(p);
}

#define LABEL_CHARS 64
/* What a slider can still be set to with a finger and its two buttons. */
#define SLIDER_STEPS 1000
#define PATTERN_MAX 500 /* the unit itself gives up a little further on */

static int choices_ok(const setting *s, char *why, size_t wcap) {
    const char *p = s->f[F_CHOICES];
    char c[256], words[SET_CHOICES][64], *label;
    size_t all = 0;
    int n = 0, i;
    while (part(&p, '|', c, sizeof(c))) {
        if (n == SET_CHOICES) {
            snprintf(why, wcap, "it has more than %d choices", SET_CHOICES);
            return 0;
        }
        label = strchr(c, ':');
        if (label && blank(label + 1)) label = NULL;
        if (label && chars(label + 1) > LABEL_CHARS) {
            snprintf(why, wcap, "the name of choice %d is over %d characters", n + 1, LABEL_CHARS);
            return 0;
        }
        word_of(c);
        if (!*c || strlen(c) > 63 || strpbrk(c, " ,=\"") || !plain_text(c) || !label ||
            (s->type == T_COLOR && (c[0] != '#' || strlen(c) != 7 || strspn(c + 1, "0123456789abcdefABCDEF") != 6))) {
            snprintf(why, wcap, "bad choice %d, want %s:Name", n + 1, s->type == T_COLOR ? "#rrggbb" : "word");
            return 0;
        }
        for (i = 0; i < n; i++)
            if (!strcmp(words[i], c)) {
                snprintf(why, wcap, "it has the choice %s twice", c);
                return 0;
            }
        strcpy(words[n++], c);
        all += strlen(c) + 1;
    }
    if (!n) snprintf(why, wcap, "choices= is missing");
    if (s->type == T_MULTI && all > SET_VAL) {
        snprintf(why, wcap, "the words of its choices are over %d bytes together", SET_VAL);
        return 0;
    }
    return n > 0;
}

static int range_ok(const setting *s, char *why, size_t wcap) {
    const char *lo = s->f[F_MIN], *hi = s->f[F_MAX], *st = s->f[F_STEP];
    int dec = decimals(s);
    long long a = 0, b = 0, step = 1;
    why[0] = 0;
    if (s->type == T_TEXT || s->type == T_MULTI) {
        int l = atoi(lo), h = *hi ? atoi(hi) : l > 0 ? l : 1, most = s->type == T_TEXT ? SET_CHARS : SET_CHOICES;
        if (strspn(lo, "0123456789") != strlen(lo) || strspn(hi, "0123456789") != strlen(hi) || l > h || h < 1 || h > most)
            snprintf(why, wcap, "min and max are not from 0 to %d", most);
        return !why[0];
    }
    if (strchr(lo, ',') || strchr(hi, ',') || strchr(st, ','))
        snprintf(why, wcap, "min, max and step are written with a point, not a comma");
    else if (dec > 3 || (*st && (num(st, dec, &step) != 0 || step <= 0))) snprintf(why, wcap, "bad step=%s", st);
    else if (*lo && num(lo, dec, &a) != 0) snprintf(why, wcap, "min=%s does not go with its step", lo);
    else if (*hi && num(hi, dec, &b) != 0) snprintf(why, wcap, "max=%s does not go with its step", hi);
    else if (*lo && *hi && a >= b) snprintf(why, wcap, "min is not below max");
    else if (s->type == T_SLIDER && (!*lo || !*hi)) snprintf(why, wcap, "a slider needs min= and max=");
    else if (s->type == T_SLIDER && (b - a) % step) snprintf(why, wcap, "max is not a whole number of steps from min");
    else if (s->type == T_SLIDER && (b - a) / step > SLIDER_STEPS)
        snprintf(why, wcap, "a slider has at most %d steps, use a larger step= or a number", SLIDER_STEPS);
    return !why[0];
}

/* How long *p is, up to its end or a ), once each {n} is written out, which is what regcomp does. PATTERN_MAX + 1: longer. */
static int spelled(const char **p) {
    int all = 0, last = 0, n;
    while (**p && **p != ')') {
        char c = *(*p)++;
        if (c == '{' && isdigit((unsigned char)**p)) {
            const char *most = *p + strcspn(*p, ",}");
            n = atoi(*most == ',' && isdigit((unsigned char)most[1]) ? most + 1 : *p);
            if (n > PATTERN_MAX) n = PATTERN_MAX + 1;
            if (n > 1) all += last * (n - 1), last *= n;
            *p += strcspn(*p, "}");
            if (**p) (*p)++;
        } else if (c == '(') {
            all += last = spelled(p);
            if (**p) (*p)++;
        } else {
            if (c == '\\' && **p) (*p)++;
            if (c == '[') { /* a ] at its beginning is one of the characters */
                *p += **p == '^';
                *p += **p == ']';
                *p += strcspn(*p, "]");
                if (**p) (*p)++;
            }
            all += last = 1;
        }
        if (all > PATTERN_MAX) all = PATTERN_MAX + 1;
        if (last > all) last = all;
    }
    return all;
}

static int pattern_ok(const char *p) {
    regex_t re;
    const char *c = p;
    if (spelled(&c) > PATTERN_MAX || regcomp(&re, p, REG_EXTENDED | REG_NOSUB) != 0) return 0;
    regfree(&re);
    return 1;
}

/* show-if=key=value|value or key!=value|value, taken apart. */
static int show_if(const setting *s, char *key, size_t kcap, int *not, const char **vals) {
    const char *c = s->f[F_SHOW_IF], *eq = strchr(c, '=');
    size_t n;
    if (!eq || eq == c) return -1;
    *not = eq[-1] == '!';
    n = (size_t)(eq - c) - (size_t)*not;
    if (!n || n >= kcap) return -1;
    memcpy(key, c, n);
    key[n] = 0;
    *vals = eq + 1;
    return 0;
}

static int one_ok(setting *s, setting *all, int n, char *why, size_t wcap) {
    static const char *const applies[] = {"", "now", "connect", "service", "restart"};
    static const struct {
        int field, most;
    } text[] = {{F_TITLE, 64}, {F_SUMMARY, 256}, {F_UNIT, 16}, {F_HINT, 64}, {F_BUTTON, 16}, {F_CONFIRM, 256}};
    char key[SET_KEY_MAX + 1];
    const char *v, *a = s->f[F_APPLIES];
    size_t i;
    int not;
    setting *o;
    why[0] = 0;
    if (!key_ok(s->f[F_KEY]) && (*s->f[F_KEY] || s->type != T_HEADING))
        snprintf(why, wcap, "bad or missing key=, 1 to %d of a-z A-Z 0-9 _ -", SET_KEY_MAX);
    else if ((o = find_key(all, n, s->f[F_KEY])) != NULL && o != s) snprintf(why, wcap, "its key is there twice");
    if (why[0]) return 0;
    if (s->type == T_UNKNOWN) { /* nothing here knows its fields */
        if (fit(s, s->f[F_DEFAULT], s->def, key, sizeof(key)) != 0) s->def[0] = 0;
        return 1;
    }
    if (s->type != T_HIDDEN && blank(s->f[F_TITLE])) snprintf(why, wcap, "title= is missing");
    for (i = 0; !why[0] && i < sizeof(text) / sizeof(text[0]); i++)
        if (chars(s->f[text[i].field]) > (size_t)text[i].most)
            snprintf(why, wcap, "%s is over %d characters", FIELDS[text[i].field], text[i].most);
    if (why[0]) return 0;
    for (i = 0; i < sizeof(applies) / sizeof(applies[0]) && strcmp(a, applies[i]); i++) {}
    if (i == sizeof(applies) / sizeof(applies[0])) {
        snprintf(why, wcap, "applies=%.40s is not now, connect, service or restart", a);
        return 0;
    }
    if (*s->f[F_PAGE] && (!(o = find_key(all, n, s->f[F_PAGE])) || o->type != T_PAGE || s->type == T_PAGE)) {
        snprintf(why, wcap, s->type == T_PAGE ? "a page cannot be on another page" : "page=%.40s is no setting of type page",
                 s->f[F_PAGE]);
        return 0;
    }
    if (*s->f[F_SHOW_IF] &&
        (show_if(s, key, sizeof(key), &not, &v) != 0 || !(o = find_key(all, n, key)) || o == s || !has_value(o))) {
        snprintf(why, wcap, "show-if=%.60s does not name another setting's value", s->f[F_SHOW_IF]);
        return 0;
    }
    if ((s->type == T_CHOICE || s->type == T_COLOR || s->type == T_MULTI) && !choices_ok(s, why, wcap)) return 0;
    if ((s->type == T_SLIDER || s->type == T_NUMBER || s->type == T_TEXT || s->type == T_MULTI) && !range_ok(s, why, wcap))
        return 0;
    if (s->type == T_TEXT && *s->f[F_PATTERN] && !pattern_ok(s->f[F_PATTERN])) {
        snprintf(why, wcap, "pattern= is no regular expression, or over %d characters with its {} written out", PATTERN_MAX);
        return 0;
    }
    if (s->type == T_BUTTON && !rel_path_ok(s->f[F_RUN])) {
        snprintf(why, wcap, "run= is not a script in the package");
        return 0;
    }
    if (!has_value(s)) return 1;
    v = s->f[F_DEFAULT];
    if (!*v) { /* what it is without default= */
        const char *first = s->f[F_CHOICES];
        s->val[0] = 0;
        if (s->type == T_CHECKBOX) strcpy(s->val, "0");
        else if (s->type == T_SLIDER || s->type == T_NUMBER)
            snprintf(s->val, sizeof(s->val), "%s", *s->f[F_MIN] ? s->f[F_MIN] : "0");
        else if ((s->type == T_CHOICE || s->type == T_COLOR) && part(&first, '|', s->val, sizeof(s->val)))
            word_of(s->val);
        v = s->val;
    }
    if (fit(s, v, s->def, key, sizeof(key)) != 0) {
        snprintf(why, wcap, "default=%.60s does not fit it", v);
        return 0;
    }
    strcpy(s->val, s->def);
    return 1;
}

/* The settings ini declares, by their numbers. How many, or -1 and what is wrong with one. They point into ini. */
static int set_load(const ini_file *ini, setting **out, char *err, size_t ecap) {
    setting *s = calloc(SET_MAX, sizeof(*s));
    int slot[SET_MAX], i, j, n = 0;
    char why[160];
    *out = NULL;
    if (!s) return -1;
    memset(slot, 0, sizeof(slot));
    for (i = 0; i < ini->n; i++) {
        const char *sec = ini->items[i].section, *no = sec + 8;
        if (strncmp(sec, "setting.", 8)) continue;
        j = atoi(no);
        if (!*no || strspn(no, "0123456789") != strlen(no) || strlen(no) > 3 || j >= SET_MAX) {
            snprintf(err, ecap, "[%.40s]: settings are numbered 0 to %d", sec, SET_MAX - 1);
            free(s);
            return -1;
        }
        slot[j] = 1;
    }
    for (i = 0; i < SET_MAX; i++) {
        if (!slot[i]) continue;
        slot[i] = n;
        s[n].no = i;
        for (j = 0; j < F_COUNT; j++) s[n].f[j] = "";
        n++;
    }
    for (i = 0; i < ini->n; i++) {
        setting *t;
        if (strncmp(ini->items[i].section, "setting.", 8)) continue;
        t = &s[slot[atoi(ini->items[i].section + 8)]];
        for (j = 0; j < F_COUNT; j++)
            if (!strcmp(ini->items[i].key, FIELDS[j]) && !*t->f[j]) t->f[j] = ini->items[i].val;
    }
    for (i = 0; i < n; i++)
        for (s[i].type = 0; s[i].type < T_UNKNOWN && strcmp(s[i].f[F_TYPE], TYPES[s[i].type]); s[i].type++) {}
    for (i = 0; i < n; i++)
        if (!*s[i].f[F_TYPE] || !one_ok(&s[i], s, n, why, sizeof(why))) {
            snprintf(err, ecap, "[setting.%d] %.40s: %s", s[i].no, s[i].f[F_KEY], *s[i].f[F_TYPE] ? why : "type= is missing");
            free(s);
            return -1;
        }
    *out = s;
    return n;
}

static int receiver_ok(const char *r) {
    const char *slash = strchr(r, '/');
    return slash && slash != r && slash[1] && !strchr(slash + 1, '/') &&
           strspn(r, "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789._$/") == strlen(r);
}

/* Install looks here first: 0, or -1 and what is wrong with the package's settings. */
int settings_check(const ini_file *ini, char *err, size_t ecap) {
    static const char *const scripts[] = {"changed", "read"};
    setting *s;
    const char *v;
    size_t i;
    int n = set_load(ini, &s, err, ecap);
    free(s);
    if (n < 0) return -1;
    for (i = 0; i < 2; i++) {
        v = ini_get(ini, "settings", scripts[i]);
        if (v && *v && !rel_path_ok(v)) {
            snprintf(err, ecap, "[settings] %s= is not a script in the package", scripts[i]);
            return -1;
        }
    }
    v = ini_get(ini, "settings", "receiver");
    if (v && *v && !receiver_ok(v)) {
        snprintf(err, ecap, "[settings] receiver= is not a component, like com.example/.SettingReceiver");
        return -1;
    }
    return 0;
}

static int shown(setting *s, int n, setting *t, int depth) {
    char key[SET_KEY_MAX + 1], w[SET_VAL];
    const char *vals, *p;
    setting *o;
    int not, hit = 0;
    if (t->type == T_HIDDEN || t->type == T_UNKNOWN) return 0;
    if (!*t->f[F_SHOW_IF] || depth > SET_MAX || show_if(t, key, sizeof(key), &not, &vals) != 0 || !(o = find_key(s, n, key)))
        return 1;
    /* What hangs on a setting that does not show itself does not show either. */
    if (o->type != T_HIDDEN && !shown(s, n, o, depth + 1)) return 0;
    hit = o->type != T_MULTI && !*o->val && !*vals;
    for (p = vals; !hit && part(&p, '|', w, sizeof(w)); )
        hit = o->type == T_MULTI ? in_list(o->val, ',', w) : !strcmp(o->val, w);
    return hit != not;
}

/* ---- the values file ---- */

/* Every setting's value is in it, so a service or an app needs nothing else to read them. The #changed line names those
 * that are not at the default: an update may bring other defaults, and only they keep their value. */

static void set_path(char *out, size_t cap, const char *id, const char *kind) {
    snprintf(out, cap, "%s/%s%s%s", SETTINGS_DIR, *kind ? "." : "", id, kind);
}

static char *file_text(const char *path) {
    struct stat st;
    char *b;
    if (stat(path, &st) != 0 || !(b = malloc((size_t)st.st_size + 1))) return NULL;
    if (read_file(path, b, (size_t)st.st_size + 1) >= 0) return b;
    free(b);
    return NULL;
}

/* Takes over each key=value line of text that names a setting and fits it. V_CHANGED: only those of its #changed line. */
enum { V_FILE, V_CHANGED, V_SCRIPT };
static void vals_take(setting *s, int n, char *text, int from) {
    char *line, *sv = NULL, *eq, *changed = NULL, out[SET_VAL], why[160];
    setting *t;
    for (line = strtok_r(text, "\r\n", &sv); line; line = strtok_r(NULL, "\r\n", &sv)) {
        if (!strncmp(line, "#changed ", 9)) changed = line + 9;
        if (*line == '#' || !(eq = strchr(line, '='))) continue;
        *eq = 0;
        t = find_key(s, n, line);
        if (!t || !has_value(t) || (from == V_CHANGED && (!changed || !in_list(changed, ' ', line))))
            continue;
        if (fit(t, eq + 1, out, why, sizeof(why)) == 0) strcpy(t->val, out);
        /* A version with other choices: the ticked ones it still has stay ticked. */
        else if (from == V_CHANGED && t->type == T_MULTI && pick_multi(t, eq + 1, out, why, sizeof(why)) == 0 && *out)
            strcpy(t->val, out);
        else if (from != V_FILE) log_msg("setting %s: %.80s left out, %s", line, atoi(t->f[F_SECRET]) ? "***" : eq + 1, why);
    }
}

static void vals_read(const char *id, setting *s, int n, int from) {
    char p[MAX_PATH], *text;
    int i;
    for (i = 0; i < n; i++) strcpy(s[i].val, s[i].def);
    set_path(p, sizeof(p), id, "");
    if (!(text = file_text(p))) return;
    vals_take(s, n, text, from);
    free(text);
}

static int vals_write(const char *id, const setting *s, int n) {
    size_t cap = 256 + (size_t)n * (2 * SET_KEY_MAX + SET_VAL + 4), at;
    char p[MAX_PATH], *b = malloc(cap);
    int i, rc;
    if (!b) return -1;
    at = (size_t)snprintf(b, cap, "# %s: written by NEMESIS. To change one: nemesis setting set %s <key> <value>\n#changed", id, id);
    for (i = 0; i < n; i++)
        if (has_value(&s[i]) && strcmp(s[i].val, s[i].def)) at += (size_t)snprintf(b + at, cap - at, " %s", s[i].f[F_KEY]);
    at += (size_t)snprintf(b + at, cap - at, "\n");
    for (i = 0; i < n; i++)
        if (has_value(&s[i])) at += (size_t)snprintf(b + at, cap - at, "%s=%s\n", s[i].f[F_KEY], s[i].val);
    mkdir_p(SETTINGS_DIR, 0755);
    set_path(p, sizeof(p), id, "");
    write_protect(p, 0);
    rc = write_whole(p, b, 0644);
    write_protect(p, 1); /* only this changes it, not a script of any package */
    free(b);
    return rc;
}

static void drop_files(const char *id) {
    static const char *const kinds[] = {"", ".boot", ".lock", ".due", ".tell"};
    char p[MAX_PATH];
    size_t i;
    for (i = 0; i < sizeof(kinds) / sizeof(kinds[0]); i++) {
        set_path(p, sizeof(p), id, kinds[i]);
        if (!i) write_protect(p, 0);
        unlink(p);
    }
}

/* A new version is in: what the owner changed stays where it still fits, the rest is at this version's defaults. 1: it
 * had no values before. */
int settings_sync(const char *id, const ini_file *ini) {
    char err[200], p[MAX_PATH];
    setting *s;
    int n = set_load(ini, &s, err, sizeof(err)), i, any = 0, first, lk;
    if (n < 0) { /* an old version put back: what it cannot read stays for the next one */
        log_msg("settings of %s: left as they are, %s", id, err);
        return 0;
    }
    set_path(p, sizeof(p), id, "");
    for (i = 0; i < n; i++) any |= has_value(&s[i]);
    mkdir_p(SETTINGS_DIR, 0755);
    lk = db_lock(SETTINGS_DIR "/.lock"); /* a change that began before the job may be saving */
    first = !is_file(p);
    if (any) {
        vals_read(id, s, n, V_CHANGED);
        if (vals_write(id, s, n) != 0) log_msg("settings of %s: not written errno=%d", id, errno);
    } else {
        drop_files(id);
    }
    db_unlock(lk);
    free(s);
    return first;
}

/* The first values are in, with those its postinstall brought over: they are what counts now, and wait for no restart. */
void settings_begin(const char *id) {
    char p[MAX_PATH];
    set_path(p, sizeof(p), id, ".boot");
    unlink(p);
}

/* Its package is no longer listed by now, so nothing saves them again. */
void settings_drop(const char *id) {
    int lk = db_lock(SETTINGS_DIR "/.lock");
    drop_files(id);
    db_unlock(lk);
}

/* ---- what waits for a restart: its value when it was first changed after this start ---- */

static char *boot_vals(const char *id) {
    char p[MAX_PATH], tok[64] = "", *b;
    set_path(p, sizeof(p), id, ".boot");
    b = file_text(p);
    if (b && boot_token(tok, sizeof(tok)) == 0 && !strncmp(b, tok, strlen(tok))) return b;
    free(b);
    return NULL;
}

/* key's line in text, its value in out. */
static int line_of(const char *text, const char *key, char *out, size_t cap) {
    size_t n = strlen(key), len;
    const char *p;
    for (p = text; p && *p; p = strchr(p, '\n'), p = p ? p + 1 : NULL) {
        if (strncmp(p, key, n) || p[n] != '=') continue;
        p += n + 1;
        len = strcspn(p, "\n");
        if (len >= cap) len = cap - 1;
        memcpy(out, p, len);
        out[len] = 0;
        return 1;
    }
    return 0;
}

static void boot_note(const char *id, const setting *s) {
    char p[MAX_PATH], tok[64] = "", was[SET_VAL], *b, *t;
    size_t cap;
    if (strcmp(s->f[F_APPLIES], "restart") || boot_token(tok, sizeof(tok)) != 0) return;
    b = boot_vals(id);
    if (!b || !line_of(b, s->f[F_KEY], was, sizeof(was))) {
        cap = (b ? strlen(b) : strlen(tok) + 1) + strlen(s->f[F_KEY]) + strlen(s->val) + 3;
        if ((t = malloc(cap)) != NULL) {
            if (b) snprintf(t, cap, "%s%s=%s\n", b, s->f[F_KEY], s->val);
            else snprintf(t, cap, "%s\n%s=%s\n", tok, s->f[F_KEY], s->val);
            set_path(p, sizeof(p), id, ".boot");
            write_whole(p, t, 0644);
            free(t);
        }
    }
    free(b);
}

/* ---- the package's scripts ---- */

/* Changes of one package go one after another, each told before the next is saved. */
static int set_lock(const char *id) {
    char p[MAX_PATH];
    int i, fd;
    mkdir_p(SETTINGS_DIR, 0755);
    set_path(p, sizeof(p), id, ".lock");
    for (i = 0; i < LOCK_SEC; i += 3)
        if ((fd = db_lock(p)) >= 0) return fd;
    return -1;
}

/* Called by an install script, or by a script of tell(), which holds that lock. What such a one sets is only saved: it
 * knows of it. Not so a button's (1). */
static int inside(void) {
    const char *p = getenv("NEMESIS_SETTING");
    return p && atoi(p) > 1 && pid_alive((pid_t)atoi(p));
}

static long now_ms(void) {
    struct timespec t;
    clock_gettime(CLOCK_MONOTONIC, &t);
    return t.tv_sec * 1000L + t.tv_nsec / 1000000L;
}

/* What a process left running by a script still prints goes nowhere, slowly: not into a file, and not to its caller. */
static void drain(int fd) {
    char b[4096];
    int i;
    if (fork() != 0) return;
    setsid();
    dup2(fd, 0);
    for (i = 1; i < 64; i++) close(i);
    fcntl(0, F_SETFL, 0);
    while (read(0, b, sizeof(b)) > 0) usleep(10000);
    _exit(0);
}

/* A script of the package, with a and b as $1 and $2 (a button's: b is NULL), for at most sec seconds. The first of what
 * it prints is in out. -1: it took too long. */
static int run_for(const char *id, const char *rel, const char *a, const char *b, int sec, char *out, size_t cap) {
    char root[MAX_PATH], path[MAX_PATH], me[16], buf[4096];
    long end = now_ms() + sec * 1000L;
    size_t len = 0;
    ssize_t n = 0;
    pid_t pid;
    int st = 0, got, fds[2], i;
    out[0] = 0;
    snprintf(root, sizeof(root), "%s/%s", NEMESIS_APPS, id);
    snprintf(path, sizeof(path), "%s/%s", root, rel);
    if (!is_file(path)) {
        snprintf(out, cap, "%s is missing", rel);
        return 127;
    }
    snprintf(me, sizeof(me), "%d", b ? (int)getpid() : 1);
    fflush(stdout);
    fflush(stderr);
    if (pipe(fds) != 0) return 127;
    pid = fork();
    if (pid == 0) {
        setpgid(0, 0);
        dup2(open("/dev/null", O_RDONLY), 0);
        dup2(fds[1], 1);
        dup2(1, 2);
        for (i = 3; i < 64; i++) close(i);
        if (chdir(root) != 0) _exit(127);
        setenv("PATH", NEMESIS_PATH, 1);
        setenv("LD_LIBRARY_PATH", "/vendor/lib:/system/lib", 1);
        if (!inside()) setenv("NEMESIS_SETTING", me, 1);
        setenv("NEMESIS_PACKAGE", id, 1);
        execl(SETTING_SH, "sh", path, a, b, (char *)NULL);
        _exit(127);
    }
    close(fds[1]);
    fcntl(fds[0], F_SETFL, O_NONBLOCK);
    do {
        got = pid < 0 ? -1 : waitpid(pid, &st, WNOHANG);
        for (i = 0; i < 16 && (n = read(fds[0], buf, sizeof(buf))) > 0; i++) { /* a full pipe */
            if ((size_t)n > cap - 1 - len) n = (ssize_t)(cap - 1 - len);
            memcpy(out + len, buf, (size_t)n);
            len += (size_t)n;
        }
        if (got == 0) usleep(10000);
    } while (got == 0 && now_ms() < end);
    out[len] = 0;
    if (got == 0) {
        kill(-pid, SIGKILL);
        kill(pid, SIGKILL);
        waitpid(pid, &st, 0);
    }
    if (read(fds[0], buf, sizeof(buf)) != 0) drain(fds[0]);
    close(fds[0]);
    if (pid < 0) return 127;
    return got == 0 ? -1 : WIFEXITED(st) ? WEXITSTATUS(st) : 1;
}

/* Why a script that did not end with 0 says it failed, on one line. */
static void script_why(int rc, int sec, char *out, size_t cap) {
    out[strcspn(out, "\r\n")] = 0;
    if (rc == -1) snprintf(out, cap, "it did not answer within %d seconds", sec);
    else if (!*out) snprintf(out, cap, "its script ended with %d", rc);
}

/* ---- nemesis setting ... ---- */

typedef struct {
    ini_file ini;
    setting *s;
    int n;
} decl;

static void decl_free(decl *d) {
    free(d->s);
    ini_free(&d->ini);
}

/* Asked before the lock is taken, or a wrong id would leave a lock file. */
static int installed(const char *id) {
    if (id && *id && *id != '.' && !strchr(id, '/') && pkg_find(id, NULL) == 0) return 1;
    fprintf(stderr, "package not installed: %s\n", id ? id : "");
    return 0;
}

/* The settings of an installed package with their values. An update moves its folder aside before the new one is in. */
static int decl_open(const char *id, decl *d) {
    char p[MAX_PATH], err[200] = "";
    memset(d, 0, sizeof(*d));
    if (!installed(id)) return -1;
    snprintf(p, sizeof(p), "%s/%s/NEMESIS.data", NEMESIS_APPS, id);
    if (!is_file(p)) snprintf(p, sizeof(p), "%s/.%s.old/NEMESIS.data", NEMESIS_APPS, id);
    if (ini_load(&d->ini, p) != 0 || (d->n = set_load(&d->ini, &d->s, err, sizeof(err))) < 0) {
        fprintf(stderr, "cannot read the settings of %s%s%s\n", id, *err ? ": " : "", err);
        decl_free(d);
        return -1;
    }
    vals_read(id, d->s, d->n, V_FILE);
    return 0;
}

/* am crashes with 500 arguments, three for each setting. */
#define TELL_MAX 100
#define AM_FIRST 6

/* s for am, whose Java crashes on a character of four bytes, such as an emoji: as two of three bytes each. */
static char *java_text(const char *s) {
    const unsigned char *p = (const unsigned char *)s;
    char *out = malloc(strlen(s) * 3 / 2 + 1), *o = out;
    int i;
    if (!out) return NULL;
    while (*p) {
        unsigned c = (p[0] & 7u) << 18 | (p[0] < 0xF0 ? 0 : (p[1] & 63u) << 12 | (p[2] & 63u) << 6 | (p[3] & 63u));
        if (*p < 0xF0) {
            *o++ = (char)*p++;
            continue;
        }
        c -= 0x10000;
        for (i = 0; i < 2; i++) {
            unsigned half = i ? 0xDC00 | (c & 0x3FF) : 0xD800 | c >> 10;
            *o++ = (char)(0xE0 | half >> 12);
            *o++ = (char)(0x80 | (half >> 6 & 63));
            *o++ = (char)(0x80 | (half & 63));
        }
        p += 4;
    }
    *o = 0;
    return out;
}

/* The keys the package's app has yet to be told of, one on a line. */
static void due_add(const char *id, setting *const *ch, int n) {
    char p[MAX_PATH], b[SET_MAX * (SET_KEY_MAX + 1) + 1] = "";
    int i, fd;
    size_t len = 0;
    for (i = 0; i < n; i++) len += (size_t)snprintf(b + len, sizeof(b) - len, "%s\n", ch[i]->f[F_KEY]);
    set_path(p, sizeof(p), id, ".due");
    if ((fd = open(p, O_WRONLY | O_CREAT | O_APPEND, 0644)) < 0) return;
    flock(fd, LOCK_EX);
    if (write(fd, b, len) != (ssize_t)len) log_msg("settings of %s: broadcast not noted errno=%d", id, errno);
    close(fd);
}

static char *due_take(const char *id) {
    char p[MAX_PATH], *b;
    int fd;
    set_path(p, sizeof(p), id, ".due");
    if ((fd = open(p, O_WRONLY)) < 0) return NULL;
    flock(fd, LOCK_EX);
    b = file_text(p);
    if (b && ftruncate(fd, 0) != 0) b[0] = 0;
    close(fd);
    return b;
}

/* -f: also an app that was never opened, and not behind what Android sends at its start. */
static void am(char **argv, int k) {
    static const char *const first[] = {"am", "broadcast", "-f", "0x10000020", "-a", "com.nemesis.action.SETTING_CHANGED"};
    pid_t pid = fork();
    int i;
    if (pid == 0) {
        for (i = 0; i < AM_FIRST; i++) argv[i] = (char *)first[i];
        argv[k] = NULL;
        alarm(20);
        execv(SETTING_AM, argv);
        _exit(127);
    }
    if (pid > 0) waitpid(pid, NULL, 0);
}

/* The changed settings as string extras. am takes a second or more on the unit: not waited for. Two at once can arrive in
 * the wrong order, so one sends at a time, all that is due, with the values as they are by then. */
static void broadcast(const char *id, const char *receiver) {
    char *argv[AM_FIRST + 6 + 3 * TELL_MAX], p[MAX_PATH], *keys, *v;
    decl d;
    int k, i, lk;
    if (fork() != 0) return;
    setsid();
    for (i = 0; i < 64; i++) close(i);
    open("/dev/null", O_RDWR);
    dup2(0, 1);
    dup2(0, 2);
    for (i = 0; i < 60 && !framework_up(); i++) sleep(1); /* it looks down while an app is installed (pm_install_apk) */
    if (i == 60) _exit(0);
    alarm(60);
    set_path(p, sizeof(p), id, ".tell");
    lk = open(p, O_CREAT | O_RDONLY | O_CLOEXEC, 0644);
    if (lk < 0 || flock(lk, LOCK_EX) != 0 || !(keys = due_take(id)) || !*keys || decl_open(id, &d) != 0) _exit(0);
    alarm(0);
    argv[AM_FIRST] = (char *)"-n";
    argv[AM_FIRST + 1] = (char *)receiver;
    argv[AM_FIRST + 2] = (char *)"--es";
    argv[AM_FIRST + 3] = (char *)"nemesis.id";
    argv[AM_FIRST + 4] = (char *)id;
    for (i = 0, k = AM_FIRST + 5; i < d.n; i++) {
        if (!has_value(&d.s[i]) || !in_list(keys, '\n', d.s[i].f[F_KEY]) || !(v = java_text(d.s[i].val))) continue;
        argv[k++] = (char *)"--es";
        argv[k++] = (char *)d.s[i].f[F_KEY];
        argv[k++] = v;
        if (k < AM_FIRST + 5 + 3 * TELL_MAX) continue;
        am(argv, k);
        k = AM_FIRST + 5;
    }
    if (k > AM_FIRST + 5) am(argv, k);
    _exit(0);
}

static const char *script_of(const decl *d, const char *key) {
    const char *v = ini_get(&d->ini, "settings", key);
    return v && *v ? v : NULL;
}

/* 1 when the package has anything to set or to show. For pkg-info. */
int settings_any(const char *id) {
    char p[MAX_PATH], err[200];
    ini_file ini;
    setting *s;
    int n, i, any = 0;
    snprintf(p, sizeof(p), "%s/%s/NEMESIS.data", NEMESIS_APPS, id);
    if (!is_file(p)) snprintf(p, sizeof(p), "%s/.%s.old/NEMESIS.data", NEMESIS_APPS, id);
    if (ini_load(&ini, p) != 0) return 0;
    n = set_load(&ini, &s, err, sizeof(err));
    for (i = 0; i < n; i++) any |= s[i].type != T_HIDDEN && s[i].type != T_UNKNOWN;
    free(s);
    ini_free(&ini);
    return any;
}

/* Saves ch over what the file has by now, under a lock of its own: a script of the package may be saving as well. */
static int save(const char *id, setting *const *ch, int nch) {
    decl now;
    int lk = db_lock(SETTINGS_DIR "/.lock"), i, rc;
    if (decl_open(id, &now) != 0) {
        db_unlock(lk);
        return -1;
    }
    for (i = 0; i < nch; i++) {
        setting *t = find_key(now.s, now.n, ch[i]->f[F_KEY]);
        if (!t) continue;
        boot_note(id, t);
        strcpy(t->val, ch[i]->val);
    }
    rc = vals_write(id, now.s, now.n);
    db_unlock(lk);
    decl_free(&now);
    return rc;
}

static int tell(const char *id, const decl *d, setting *const *ch, int n) {
    const char *script = script_of(d, "changed"), *receiver = script_of(d, "receiver");
    char out[256], why[256] = "";
    int i, rc, service = 0;
    for (i = 0; i < n; i++) {
        service |= !strcmp(ch[i]->f[F_APPLIES], "service");
        if (!script) continue; /* or it hung: not once more for each of the others */
        rc = run_for(id, script, ch[i]->f[F_KEY], ch[i]->val, TELL_SEC, out, sizeof(out));
        if (rc == 0) continue;
        script_why(rc, TELL_SEC, out, sizeof(out));
        log_msg("setting %s %s: %s rc=%d %s", id, ch[i]->f[F_KEY], script, rc, out);
        if (!*why) snprintf(why, sizeof(why), "%s", out);
        if (rc == -1) script = NULL;
    }
    if (service) svc_restart_running(id);
    if (receiver) {
        due_add(id, ch, n);
        broadcast(id, receiver);
    }
    if (!*why) return 0;
    fprintf(stderr, "Saved, but the package could not apply it: %s\n", why);
    return 2;
}

static int refuse(const char *why) {
    fprintf(stderr, "Not changed: %s\n", why);
    return 1;
}

/* Another package asks. Its settings are for the owner and the package itself to change (su.c caller_note). */
static int stranger(const char *id) {
    const char *who = getenv("NEMESIS_PACKAGE");
    if (!who || (!strncmp(who, "uid:", 4) ? pkg_app_is(strtoul(who + 4, NULL, 10), id) : !strcmp(who, id))) return 0;
    log_msg("settings of %s: not for %s to change", id, who);
    return 1;
}

/* A job of this package runs, and this is not one of its own scripts. */
static int busy(const char *id) {
    return queue_running(id) && !getenv("NEMESIS_JOB");
}
#define STRANGER "only the package itself and the owner can change its settings"
#define BUSY "the package is being installed, updated or removed. Try again when that is done"

/* key's new value into d, NULL for its default; ch gathers those that differ. */
static int put(decl *d, const char *id, const char *key, const char *val, setting **ch, int *n) {
    setting *t = find_key(d->s, d->n, key);
    char out[SET_VAL], why[300];
    int i;
    if (!t || !has_value(t)) {
        snprintf(why, sizeof(why), "%s has no setting %.40s", id, key);
        return refuse(why);
    }
    if (!val) strcpy(out, t->def);
    else if (fit(t, val, out, why, sizeof(why)) != 0) return refuse(why);
    if (!strcmp(out, t->val)) return 0;
    strcpy(t->val, out);
    for (i = 0; i < *n && ch[i] != t; i++) {}
    if (i == *n) ch[(*n)++] = t;
    return 0;
}

/* kv: key, value, key, value...; NULL: every setting of the owner's goes back to its default, or only `key`. */
static int change(const char *id, char **kv, int nkv, const char *key, int quiet) {
    decl d;
    setting *ch[SET_MAX];
    int i, n = 0, lk = -1, rc = 0, in = inside();
    if (!installed(id)) return 1;
    if (stranger(id)) return refuse(STRANGER);
    if (busy(id)) return refuse(BUSY);
    if (!in && (lk = set_lock(id)) < 0) return refuse("the package is still busy with the last change");
    if (decl_open(id, &d) != 0) {
        db_unlock(lk);
        return 1;
    }
    if (kv) {
        for (i = 0; !rc && i < nkv; i += 2) rc = put(&d, id, kv[i], kv[i + 1], ch, &n);
    } else if (key) {
        rc = put(&d, id, key, NULL, ch, &n);
    } else {
        for (i = 0; i < d.n; i++)
            if (owners(&d.s[i])) put(&d, id, d.s[i].f[F_KEY], NULL, ch, &n);
    }
    if (!rc && n) {
        if (save(id, ch, n) != 0) {
            log_msg("settings of %s: not written errno=%d", id, errno);
            rc = refuse("it could not be saved, the unit's storage may be full");
        } else {
            for (i = 0; i < n; i++) /* not a package's own, which may change all the time */
                if (owners(ch[i])) log_msg("setting %s %s=%s", id, ch[i]->f[F_KEY], atoi(ch[i]->f[F_SECRET]) ? "***" : ch[i]->val);
            if (!quiet && !in && !queue_running(id)) rc = tell(id, &d, ch, n);
        }
    }
    db_unlock(lk);
    decl_free(&d);
    if (rc == 0 && !getenv("NEMESIS_SETTING")) printf("ok\n"); /* what a script of the package prints is for the owner */
    return rc;
}

/* Their file is gone, by hand or with a damaged storage: it comes back with the defaults. */
static void fill(const char *id) {
    char p[MAX_PATH];
    decl d;
    int lk, i, any = 0;
    set_path(p, sizeof(p), id, "");
    if (is_file(p) || geteuid() != 0 || pkg_find(id, NULL) != 0) return;
    mkdir_p(SETTINGS_DIR, 0755);
    lk = db_lock(SETTINGS_DIR "/.lock");
    if (!is_file(p) && decl_open(id, &d) == 0) {
        for (i = 0; i < d.n; i++) any |= has_value(&d.s[i]);
        if (any && vals_write(id, d.s, d.n) == 0) log_msg("settings of %s: their file was gone, all are at the defaults", id);
        decl_free(&d);
    }
    db_unlock(lk);
}

/* [settings] read=: the package keeps the values itself as well, and prints them as they are now. */
static void read_back(const char *id) {
    decl d;
    setting *ch[SET_MAX];
    const char *script;
    char *out, *had = NULL;
    int lk, rc, i, n = 0;
    if (busy(id) || inside() || (lk = set_lock(id)) < 0) return;
    if (decl_open(id, &d) != 0) {
        db_unlock(lk);
        return;
    }
    script = script_of(&d, "read");
    out = malloc(64 << 10);
    if (script && out) {
        rc = run_for(id, script, "", "", READ_SEC, out, 64 << 10);
        if (rc == 0) {
            had = malloc((size_t)(d.n + 1) * SET_VAL);
            for (i = 0; had && i < d.n; i++) strcpy(had + (size_t)i * SET_VAL, d.s[i].val);
            vals_take(d.s, d.n, out, V_SCRIPT);
            for (i = 0; had && i < d.n; i++)
                if (strcmp(had + (size_t)i * SET_VAL, d.s[i].val)) ch[n++] = &d.s[i];
            if (n) save(id, ch, n);
        } else {
            script_why(rc, READ_SEC, out, 256);
            log_msg("settings of %s: %s rc=%d %s", id, script, rc, out);
        }
    }
    free(had);
    free(out);
    decl_free(&d);
    db_unlock(lk);
}

/* A [key] block for each setting that shows, its fields escaped as in pkg-list. */
static int list(const char *id, int fresh) {
    decl d;
    char text[2048], esc[2048 * 3 + 1], was[SET_VAL], *boot;
    int i, j;
    if (!installed(id)) return 1;
    fill(id);
    if (fresh) read_back(id);
    if (decl_open(id, &d) != 0) return 1;
    boot = boot_vals(id);
    printf("busy=%d\n", busy(id));
    for (i = 0; i < d.n; i++) {
        setting *s = &d.s[i], *pg;
        pg = find_key(d.s, d.n, s->f[F_PAGE]);
        if (!shown(d.s, d.n, s, 0) || (pg && !shown(d.s, d.n, pg, 0))) continue;
        printf("[%s]\n", s->f[F_KEY]);
        for (j = F_TYPE; j < F_DEFAULT; j++) {
            if (!*s->f[j]) continue;
            squeeze(s->f[j], text, sizeof(text));
            meta_escape_field(text, esc, sizeof(esc));
            printf("%s=%s\n", FIELDS[j], esc);
        }
        if (!has_value(s)) continue;
        meta_escape_field(s->val, esc, sizeof(esc));
        printf("value=%s\n", esc);
        if (owners(s) && strcmp(s->val, s->def)) printf("changed=1\n");
        if (boot && line_of(boot, s->f[F_KEY], was, sizeof(was)) && strcmp(was, s->val)) printf("pending=1\n");
    }
    fflush(stdout);
    free(boot);
    decl_free(&d);
    return 0;
}

static int get(const char *id, const char *key) {
    decl d;
    const setting *s;
    int rc = 1;
    if (decl_open(id, &d) != 0) return 1;
    s = find_key(d.s, d.n, key);
    if (s && has_value(s)) {
        printf("%s\n", s->val);
        rc = 0;
    } else {
        fprintf(stderr, "%s has no setting %s\n", id, key);
    }
    decl_free(&d);
    return rc;
}

/* A button's script. What it prints is shown under the button. */
static int run_button(const char *id, const char *key) {
    decl d;
    const setting *s;
    char out[256];
    int rc = 1;
    const char *why = stranger(id) ? STRANGER : busy(id) ? BUSY : NULL;
    if (why) {
        fprintf(stderr, "Not done: %s\n", why);
        return 1;
    }
    if (decl_open(id, &d) != 0) return 1;
    s = find_key(d.s, d.n, key);
    if (s && s->type == T_BUTTON) {
        rc = run_for(id, s->f[F_RUN], key, NULL, RUN_SEC, out, sizeof(out));
        log_msg("setting %s %s: %s rc=%d", id, key, s->f[F_RUN], rc);
        if (rc) script_why(rc, RUN_SEC, out, sizeof(out));
        out[strcspn(out, "\r\n")] = 0;
        printf("%s\n", *out ? out : "ok");
        if (rc < 0) rc = 1;
    } else {
        fprintf(stderr, "%s has no button %s\n", id, key);
    }
    decl_free(&d);
    return rc;
}

/* Whole lines of text that were not in had, without the comments. */
static int print_new(const char *text, const char *had) {
    const char *p, *e, *h;
    size_t n;
    for (p = text; *p; p = *e ? e + 1 : e) {
        e = p + strcspn(p, "\n");
        n = (size_t)(e - p);
        if (!n || *p == '#') continue;
        for (h = had; h && *h && (strncmp(h, p, n) || (h[n] && h[n] != '\n')); h = strchr(h, '\n'), h = h ? h + 1 : NULL) {}
        if (h && *h) continue;
        if (fwrite(p, 1, n, stdout) != n || fputc('\n', stdout) == EOF) return -1;
    }
    return fflush(stdout) == 0 ? 0 : -1;
}

/* For a service: prints every key=value, then each one again as it changes, until the service or the package is gone.
 * It runs as whoever asks: main() does not hand it to the daemon, whose answers come at the end. */
int settings_watch(const char *id) {
    char p[MAX_PATH], ev[4096], *had = NULL, *now;
    struct pollfd pf[2];
    int fd = inotify_init();
    if (!id || !*id || *id == '.' || strchr(id, '/')) {
        fprintf(stderr, "usage: nemesis setting watch <package-id>\n");
        return 1;
    }
    signal(SIGPIPE, SIG_IGN);
    prctl(PR_SET_PDEATHSIG, SIGTERM); /* the service's shell is stopped by its pid only */
    set_path(p, sizeof(p), id, "");
    fill(id);
    if (fd < 0 || inotify_add_watch(fd, SETTINGS_DIR, IN_MOVED_TO | IN_DELETE) < 0) {
        fprintf(stderr, "cannot watch %s\n", SETTINGS_DIR);
        return 1;
    }
    for (;;) {
        now = file_text(p);
        if (!now && !had) {
            fprintf(stderr, "%s has no settings\n", id);
            close(fd);
            return 1;
        }
        if (!now || print_new(now, had) != 0) break;
        free(had);
        had = now;
        pf[0].fd = fd;
        pf[0].events = POLLIN;
        pf[1].fd = 1;
        pf[1].events = 0; /* POLLERR: nobody reads this any more */
        while (poll(pf, 2, -1) < 0 && errno == EINTR) {}
        if (pf[1].revents) break;
        if (read(fd, ev, sizeof(ev)) <= 0) break;
    }
    if (now != had) free(now);
    free(had);
    close(fd);
    return 0;
}

int cmd_setting(int argc, char **argv) {
    const char *op = argc > 0 ? argv[0] : "";
    int opt = argc > 1 && argv[1][0] == '-', quiet = opt && !strcmp(argv[1], "--quiet");
    const char *id = argc > 1 + opt ? argv[1 + opt] : NULL;
    int rest = argc - 2 - opt;
    char **kv = argv + 2 + opt;
    if (id && opt && !quiet && strcmp(argv[1], "--read")) id = NULL;
    if (id && !strcmp(op, "list") && rest == 0) return list(id, opt && !quiet);
    if (id && !strcmp(op, "get") && rest == 1) return get(id, kv[0]);
    if (id && !strcmp(op, "set") && rest >= 2 && rest % 2 == 0) return change(id, kv, rest, NULL, quiet);
    if (id && !strcmp(op, "reset") && (rest == 0 || rest == 1)) return change(id, NULL, 0, rest ? kv[0] : NULL, quiet);
    if (id && !strcmp(op, "run") && rest == 1) return run_button(id, kv[0]);
    fprintf(stderr, "usage: nemesis setting list [--read] <package-id>\n"
                    "       nemesis setting get <package-id> <key>\n"
                    "       nemesis setting set [--quiet] <package-id> <key> <value> [<key> <value>]...\n"
                    "       nemesis setting reset [--quiet] <package-id> [<key>]\n"
                    "       nemesis setting run <package-id> <key>\n"
                    "       nemesis setting watch <package-id>\n");
    return 1;
}
