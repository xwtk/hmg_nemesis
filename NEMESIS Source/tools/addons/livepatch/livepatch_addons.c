/* bin/livepatch of projection.carplay-ultra and projection.ev-routing: projection.carplay-aa's livepatch.c with three more
 * kinds, patched the way its recv kind is: ultra (libCarPlayCore, on top of carplay-aa's core patch), session
 * (libiap2session) and client (libiap2client). A fourth, aa (libautoreceiver_infobank), only changes code in place.
 *
 *   livepatch check|locate <file> <kind>       0 stock, 10 already, 1 refuse
 *   livepatch apply  <src> <dst> <kind>
 *
 * Each site is found by a byte window that matches exactly once (and by its exported function where it has one), and
 * must hold the stock instructions. The caves (gen_caves.py) go in a new LOAD after the library, their tables are filled
 * with the located addresses. A separate binary: the caves are GPL-3.0-or-later. */
#define main livepatch_main
#include "livepatch.c"
#undef main
#include "caves_gen.h"

#define DT_RELSZ 18
#define COUNT(a) ((int)(sizeof(a) / sizeof((a)[0])))

static int refuse(const char *kind, const char *why, uint32_t at)
{
    fprintf(stderr, "livepatch: %s: %s (0x%x)\n", kind, why, at);
    return ST_REFUSE;
}

/* ---------- sites ---------- */

struct site {
    const char *name;
    int32_t back;     /* site = where the window starts + back */
    const char *win;  /* hex, ?? = any byte (branches and literal offsets move with the code) */
    const char *fn;   /* exported function the site is in, or NULL */
    uint32_t fn_off;  /* the site's offset in it */
};

/* the one place in the executable LOAD where the window matches */
static int find_win(const struct image *im, const char *win, uint32_t *va)
{
    uint32_t n = (uint32_t)strlen(win) / 2, s, k;
    int pat[32], found = 0;
    struct load L;
    if (n > 32 || nth_load(im, 0, &L) != 0 || L.off != 0 || L.va != 0 || L.filesz > im->n)
        return -1;
    for (k = 0; k < n; k++) {
        char t[3] = {win[2 * k], win[2 * k + 1], 0};
        pat[k] = t[0] == '?' ? -1 : (int)strtol(t, NULL, 16);
    }
    for (s = 0; s + n <= L.filesz; s += 2) {
        for (k = 0; k < n && (pat[k] < 0 || im->b[s + k] == pat[k]); k++)
            ;
        if (k < n)
            continue;
        if (found++)
            return -1;
        *va = s;
    }
    return found ? 0 : -1;
}

static int locate_sites(const struct image *im, const char *kind, const struct site *S, int n, uint32_t *out)
{
    int i;
    for (i = 0; i < n; i++) {
        uint32_t v, sz, hit;
        if (find_win(im, S[i].win, &hit) != 0)
            return refuse(kind, S[i].name, 0);
        out[i] = hit + (uint32_t)S[i].back;
        if (S[i].fn && (sym_by_name(im, S[i].fn, &v, &sz) != 0 || (v & ~1u) + S[i].fn_off != out[i]))
            return refuse(kind, S[i].name, out[i]);
        if (out[i] + 32 > im->n)
            return refuse(kind, S[i].name, out[i]);
    }
    return ST_STOCK;
}

static int bytes_at(const struct image *im, uint32_t at, const char *hex)
{
    uint32_t k;
    for (k = 0; hex[2 * k]; k++) {
        char t[3] = {hex[2 * k], hex[2 * k + 1], 0};
        if (at + k >= im->n || im->b[at + k] != strtol(t, NULL, 16))
            return 0;
    }
    return 1;
}

/* the literal a Thumb ldr loads: T1, or T2 with a positive offset */
static int lit_of(const struct image *im, uint32_t at, uint32_t *lit)
{
    uint32_t h1 = r16(im->b + at), h2 = r16(im->b + at + 2);
    if ((h1 & 0xF800) == 0x4800)
        *lit = ((at + 4) & ~3u) + (h1 & 0xff) * 4;
    else if (h1 == 0xF8DF)
        *lit = ((at + 4) & ~3u) + (h2 & 0xfff);
    else
        return -1;
    return 0;
}

/* ---------- caves ---------- */

/* The library is ours if its last program header is an R|X LOAD that starts with the headers (as recv's) and has the
 * cave's marker after its table. */
static int cave_there(const struct image *im, const char *marker, uint32_t marker_at)
{
    uint32_t phoff = r32(im->b + 28), n = r16(im->b + 44), base;
    const uint8_t *p;
    if (n < 2 || phoff + n * 32 > im->n)
        return 0;
    p = im->b + phoff + (n - 1) * 32;
    base = r32(p + 4);
    marker_at += base + n * 32;
    return r32(p) == PT_LOAD && (r32(p + 24) & PF_X) && base == r32(p + 8) && base == phoff &&
           marker_at + strlen(marker) < im->n && memcmp(im->b + marker_at, marker, strlen(marker) + 1) == 0;
}

/* relocate the program headers to a new LOAD after the library and put the cave behind them (patch_recv's layout) */
static int add_cave(struct image *im, const uint8_t *cave, uint32_t len, uint32_t *at)
{
    uint32_t phoff = r32(im->b + 28), n = r16(im->b + 44), i, base, filesz, end = (uint32_t)im->n, loads = 0;
    uint32_t shend = r32(im->b + 32) + (uint32_t)r16(im->b + 46) * r16(im->b + 48);
    struct load L;
    uint8_t *b, *p;
    for (i = 0; nth_load(im, (int)i, &L) == 0; i++, loads++)
        if (L.va + L.memsz > end)
            end = L.va + L.memsz;
    if (loads != 2 || n > 15)
        return -1;
    base = page_up(end > shend ? end : shend);
    filesz = (n + 1) * 32 + len;
    b = (uint8_t *)realloc(im->b, base + filesz);
    if (!b)
        return -1;
    im->b = b;
    memset(b + im->n, 0, base + filesz - im->n);
    memcpy(b + base, b + phoff, n * 32);
    for (i = 0; i < n; i++)
        if (r32(b + base + i * 32) == PT_PHDR) {
            p = b + base + i * 32;
            w32(p + 4, base);
            w32(p + 8, base);
            w32(p + 12, base);
            w32(p + 16, (n + 1) * 32);
            w32(p + 20, (n + 1) * 32);
        }
    p = b + base + n * 32;
    w32(p, PT_LOAD);
    w32(p + 4, base);
    w32(p + 8, base);
    w32(p + 12, base);
    w32(p + 16, filesz);
    w32(p + 20, filesz);
    w32(p + 24, PF_R | PF_X);
    w32(p + 28, ELF_PAGE);
    w32(b + 28, base);
    put16(b + 44, (uint16_t)(n + 1));
    *at = base + (n + 1) * 32;
    memcpy(b + *at, cave, len);
    im->n = base + filesz;
    return parse_elf(im);
}

static int branch_to(struct image *im, uint32_t site, uint32_t target)
{
    return enc_wide(site, target, 0, im->b + site);
}

/* ---------- ultra: libCarPlayCore ---------- */

#define SETUP_FN "AirPlayReceiverSessionSetup"
enum { U_INFO, U_COMMAND, U_SEND, U_F_B6D0, U_F_D59C, U_F_F014, U_LOG_CMP, U_STREAM, U_SETUP, U_LOG_INIT, U_LOG_FLAG,
       U_LOG_PRINT, U_N };
static const struct site ultra_sites[U_N] = {
    {"INFO", 0, "????????079b0546002b45d1d9f80400", NULL, 0}, /* bl AirPlayCopyServerInfo */
    {"COMMAND", 12, "06f29c4138460023????????81460028", NULL, 0},
    {"SEND", 0, "1f9830b1dff8????784401683229????", NULL, 0},
    {"F_B6D0", 0, "4ef2cf53cff6ff731f9340f2c31447e4", NULL, 0},
    {"F_D59C", 12, "08bd00bfd02301004c2d01002de9f041", NULL, 0},
    {"F_F014", 0, "f0b5d0f8e41387b0064600200d9f0e9d", NULL, 0},
    {"LOG_CMP", 0, "1e2b834681971c913d92????????1f9f", SETUP_FN, 0x24},
    {"STREAM", 0, "??4878440668322e????????099a149d501ca842", SETUP_FN, 0x848},
    {"SETUP", 0, "dff8????784403681e2b????????013305d11e21", SETUP_FN, 0x1560},
    {"LOG_INIT", 0, "1e21????????0028????????2868dbe932671428", SETUP_FN, 0x167a},
    {"LOG_FLAG", 0, "00211c9a0391dff8????dff8????dff8", SETUP_FN, 0x1694},
    {"LOG_PRINT", 12, "f8360492cde90067029479441e227b44", SETUP_FN, 0x16b0},
};

/* ultra.bin's table: word i at ULTRA_CALLS + 4 * i = the address - (cave + ULTRA_CALLS) */
#define ULTRA_CALLS 0xbc
enum { T_PLT, T_GOT, T_SYM, T_SITE };
struct call { int kind; const char *name; int site; uint32_t add; };
#define P(n) {T_PLT, n, 0, 0}
#define G(n) {T_GOT, n, 0, 0}
#define AT(s, a) {T_SITE, NULL, s, a} /* odd: Thumb code */
static const struct call ultra_calls[] = {
    {T_SYM, "AirPlayCopyServerInfo", 0, 0}, AT(U_INFO, 5), AT(U_SETUP, 7),
    {T_SYM, "gLogCategory_AirPlayReceiverCore", 0, 0},
    G("kCFLDictionaryKeyCallBacksCFLTypes"), G("kCFLDictionaryValueCallBacksCFLTypes"), G("kCFLArrayCallBacksCFLTypes"),
    P("CFDictionaryGetValue"), P("CFDictionarySetValue"), P("CFRelease"), P("CFBinaryPlistV0CreateWithData"),
    P("CFArrayGetCount"), P("CFArrayGetValueAtIndex"), P("CFEqual"), P("CFArrayCreateMutable"), P("CFArrayAppendValue"),
    P("CFDictionaryCreateMutable"), P("CFDictionarySetInt64"), P("CFStringGetCStringPtr"), P("CFStringCreateWithCString"),
    P("LogPrintF"), P("CFGetTypeID"), P("CFArrayGetTypeID"), P("CFStringGetTypeID"), P("CFDictionaryGetTypeID"),
    P("CFBinaryPlistV0Create"), P("free"), P("CFDictionaryApplyFunction"),
    AT(U_STREAM, 5), AT(U_STREAM, 13), AT(U_F_F014, 1), AT(U_F_D59C, 1), P("CFDictionaryGetInt64"),
    AT(U_COMMAND, 9), AT(U_F_B6D0, 1), AT(U_SEND, 1),
    P("dispatch_get_global_queue"), P("dispatch_async_f"), P("dispatch_sync_f"), P("HTTPMessageCreate"),
    P("HTTPHeader_InitRequest"), P("HTTPHeader_AddFieldF"), P("HTTPMessageSetBodyPtr"), P("HTTPClientSendMessage"),
    P("CFRetain"), P("malloc"), P("memcpy"),
};

/* the GOT slot relocated against a symbol */
static int find_got(const struct image *im, const char *name, uint32_t *va)
{
    uint32_t rel, sz, str, sym, i, ro, yo, no;
    int found = 0;
    if (dyn_find(im, DT_REL, &rel) || dyn_find(im, DT_RELSZ, &sz) || dyn_find(im, DT_STRTAB, &str) ||
        dyn_find(im, DT_SYMTAB, &sym) || va_ok(im, rel, &ro) || va_ok(im, sym, &yo) || sz > im->n - ro)
        return -1;
    for (i = 0; i + 8 <= sz; i += 8) {
        uint32_t s = r32(im->b + ro + i + 4) >> 8;
        if (s == 0 || s >= (im->n - yo) / 16 || va_ok(im, str + r32(im->b + yo + s * 16), &no) != 0 ||
            strcmp((char *)im->b + no, name) != 0)
            continue;
        if (found && *va != r32(im->b + ro + i))
            return -1;
        *va = r32(im->b + ro + i);
        found = 1;
    }
    return found ? 0 : -1;
}

static int patch_ultra(struct image *im, uint32_t *s)
{
    uint32_t call[COUNT(ultra_calls)], sz, info, lit_setup, lit_stream, at, w;
    int i;
    if (cave_there(im, "eppultra1", ULTRA_TABLE + 8 * 4))
        return ST_ALREADY;
    if (locate_sites(im, "ultra", ultra_sites, U_N, s) != ST_STOCK)
        return ST_REFUSE;
    for (i = 0; i < COUNT(ultra_calls); i++) {
        const struct call *c = &ultra_calls[i];
        int rc = 0;
        if (c->kind == T_PLT)
            rc = find_plt(im, c->name, &call[i]);
        else if (c->kind == T_GOT)
            rc = find_got(im, c->name, &call[i]);
        else if (c->kind == T_SYM)
            rc = sym_by_name(im, c->name, &call[i], &sz) != 0 || call[i] == 0;
        else
            call[i] = s[c->site] + c->add;
        if (rc != 0)
            return refuse("ultra", c->name, 0);
    }
    /* stock instructions: bl AirPlayCopyServerInfo; mov r9, r0 + cmp r0, #0; ldr r0 + add r0, pc; ldr.w r0;
     * cmp r3, #30; movs r1, #30; movs r1, #0; movs r2, #30 */
    if (dec_bl(s[U_INFO], r16(im->b + s[U_INFO]), r16(im->b + s[U_INFO] + 2), 1, &info) != 0 || info != (call[0] & ~1u) ||
        !bytes_at(im, s[U_COMMAND], "81460028") ||
        !bytes_at(im, s[U_STREAM] + 1, "487844") || lit_of(im, s[U_STREAM], &lit_stream) != 0 ||
        !bytes_at(im, s[U_SETUP], "dff8") || (im->b[s[U_SETUP] + 3] & 0xf0) != 0 || lit_of(im, s[U_SETUP], &lit_setup) != 0 ||
        !bytes_at(im, s[U_LOG_CMP], "1e2b") || !bytes_at(im, s[U_LOG_INIT], "1e21") ||
        !bytes_at(im, s[U_LOG_FLAG], "0021") || !bytes_at(im, s[U_LOG_PRINT], "1e22"))
        return refuse("ultra", "not the stock instructions", s[U_INFO]);
    if (add_cave(im, ultra_cave, sizeof ultra_cave, &at) != 0)
        return refuse("ultra", "no room for the cave", 0);
    for (i = 0; i < COUNT(ultra_calls); i++)
        w32(im->b + at + ULTRA_CALLS + 4 * i, call[i] - (at + ULTRA_CALLS));
    {
        /* ultra.S: INFO_RET, INFO_CALL, SETUP_LIT, SETUP_RET, STREAM_LIT, STREAM_PC, STREAM_RET, COMMAND_RET */
        const uint32_t t[8] = {s[U_INFO] + 5, call[0] | 1, lit_setup, s[U_SETUP] + 5, lit_stream, s[U_STREAM] + 6,
                               s[U_STREAM] + 5, s[U_COMMAND] + 5};
        w = at + ULTRA_TABLE;
        for (i = 0; i < 8; i++)
            w32(im->b + w + 4 * i, t[i] - w);
    }
    if (branch_to(im, s[U_INFO], at + GATE_INFO_AT) || branch_to(im, s[U_SETUP], at + GATE_SETUP_AT) ||
        branch_to(im, s[U_STREAM], at + GATE_STREAM_AT) || branch_to(im, s[U_COMMAND], at + GATE_COMMAND_AT))
        return refuse("ultra", "branch out of range", at);
    im->b[s[U_LOG_CMP]] = 50;
    im->b[s[U_LOG_INIT]] = 50;
    im->b[s[U_LOG_FLAG]] = 1;
    im->b[s[U_LOG_PRINT]] = 50;
    return ST_STOCK;
}

/* ---------- session, client: libiap2session, libiap2client ---------- */

/* What EV Routing's libcarplayev.so takes from these libraries is checked here, or found and put in the session cave's
 * header: a library where any of it can't be found is refused, whatever its build. */

/* ThumbExpandImm */
static uint32_t t32_imm(uint16_t h1, uint16_t h2)
{
    uint32_t v = ((uint32_t)(h1 >> 10 & 1) << 11) | ((uint32_t)(h2 >> 12 & 7) << 8) | (h2 & 0xff), x, r;
    if (v >> 10 == 0) {
        x = v & 0xff;
        return (v >> 8 & 3) == 0 ? x : (v >> 8 & 3) == 1 ? x * 0x10001u : (v >> 8 & 3) == 2 ? x * 0x1000100u : x * 0x1010101u;
    }
    x = 0x80 | (v & 0x7f);
    r = v >> 7;
    return (x >> r) | (x << (32 - r));
}

/* add.w rd, rn, #imm (T3, flags not set) */
static int add_w(const struct image *im, uint32_t at, uint32_t *rd, uint32_t *rn, uint32_t *imm)
{
    uint16_t h1 = r16(im->b + at), h2 = r16(im->b + at + 2);
    if ((h1 & 0xFBF0) != 0xF100 || (h2 & 0x8000))
        return -1;
    *rd = h2 >> 8 & 15;
    *rn = h1 & 15;
    *imm = t32_imm(h1, h2);
    return 0;
}

/* an exported function's code: its address (Thumb bit clear) and size, inside the image */
static int fn_code(const struct image *im, const char *name, uint32_t *at, uint32_t *size)
{
    if (sym_by_name(im, name, at, size) != 0 || !(*at & 1) || *size < 8)
        return -1;
    *at &= ~1u;
    return *at + *size <= im->n ? 0 : -1;
}

/* the control session's mutex: iAP2ControlVehicleStatusUpdatesAfterStart takes the control session from
 * iAP2SessionGetControlContext (mov rC, r0), builds rM = rC + a (+ b) with add.w, and pthread_mutex_lock(rM) */
static int find_mutex(const struct image *im, uint32_t *off)
{
    uint32_t fn, sz, ctx, csz, lock, at, t, rc = 16, rm, d, n, imm, adds = 0, ctx_at = 0, lock_at = 0;
    if (fn_code(im, "iAP2ControlVehicleStatusUpdatesAfterStart", &fn, &sz) != 0 ||
        fn_code(im, "iAP2SessionGetControlContext", &ctx, &csz) != 0 || find_plt(im, "pthread_mutex_lock", &lock) != 0)
        return -1;
    for (at = fn; at + 4 <= fn + sz && !lock_at; at += 2) {
        uint16_t h1 = r16(im->b + at), h2 = r16(im->b + at + 2);
        if (!ctx_at && dec_bl(at, h1, h2, 1, &t) == 0 && t == ctx) { /* bl iAP2SessionGetControlContext; mov rC, r0 */
            uint32_t k;
            for (k = at + 4; k < at + 12 && k + 2 <= fn + sz && rc == 16; k += 2)
                if ((r16(im->b + k) & 0xFFF8) == 0x4600)
                    rc = r16(im->b + k) & 7, ctx_at = k - 4;
            if (rc == 16)
                return -1;
        } else if (ctx_at && dec_bl(at, h1, h2, 2, &t) == 0 && t == lock)
            lock_at = at;
    }
    if (!ctx_at || !lock_at || (r16(im->b + lock_at - 2) & 0xFFC7) != 0x4600) /* mov r0, rM */
        return -1;
    rm = r16(im->b + lock_at - 2) >> 3 & 15;
    *off = 0;
    for (at = ctx_at + 4; at + 4 <= lock_at; at += 2)
        if (add_w(im, at, &d, &n, &imm) == 0 && d == rm) {
            if (n != (adds ? rm : rc))
                return -1;
            *off += imm;
            adds++;
        }
    return adds < 1 || adds > 2 || *off & 3 || *off >= 0x1000000 ? -1 : 0;
}

/* the session handle in a session: iAP2SessCtrlSendPowerSourceUpdate's iAP2SessionGetControlContext(session->handle) */
static int find_handle(const struct image *im, uint32_t *off)
{
    uint32_t fn, sz, ctx, csz, at, t, k;
    if (fn_code(im, "iAP2SessCtrlSendPowerSourceUpdate", &fn, &sz) != 0 ||
        fn_code(im, "iAP2SessionGetControlContext", &ctx, &csz) != 0)
        return -1;
    for (at = fn; at + 2 <= fn + 16 && at + 2 <= fn + sz; at += 2) {
        uint16_t h = r16(im->b + at);
        if ((h & 0xF83F) != 0x6800) /* ldr r0, [r0, #imm] */
            continue;
        for (k = at + 2; k <= at + 4 && k + 4 <= fn + sz; k += 2)
            if (dec_bl(k, r16(im->b + k), r16(im->b + k + 2), 1, &t) == 0 && t == ctx) {
                *off = (h >> 6 & 31) * 4;
                return 0;
            }
        return -1;
    }
    return -1;
}

/* the relocation type at va (DT_REL), 0 if none */
static int rel_type(const struct image *im, uint32_t va)
{
    uint32_t rel, sz, ro, i;
    if (dyn_find(im, DT_REL, &rel) || dyn_find(im, DT_RELSZ, &sz) || va_ok(im, rel, &ro) || sz > im->n - ro)
        return -1;
    for (i = 0; i + 8 <= sz; i += 8)
        if (r32(im->b + ro + i) == va)
            return (int)(r32(im->b + ro + i + 4) & 0xff);
    return 0;
}

#define R_ARM_RELATIVE 23
#define PARAM 24 /* libcarplayev.so's parameter entry */
#define INIT_FN "_Z38iAP2ControlIden_InitBeforeCreatePacketP20iAP2ControlSession_t"
#define SUPPORT_FN "iAP2ControlIden_SetSupportFlagCtrlSessMsg"

/* The skip of a parameter no table entry has, in iAP2SessionPacketParseParamListNew: str r0, [sp]; ldr r1, [sp, #0x2c]; ldr r0,
 * [sp, #0x28]; movw r2, #0x4c5; mov r3, r7 (the log call's arguments). There r0 = the parameter's id ([sp, #0x48], from
 * iAP2SessionPacketGetParam), r10 = its data (GetParam's result: after the 4-byte header), [sp, #0x4c] = its length (the
 * header's length - 4), r7 = the message's name (the caller's sixth argument, [sp, #0x8c] at entry). */
#define PARSE_FN "iAP2SessionPacketParseParamListNew"
/* The StartRouteGuidanceUpdate parameter table (4 entries) is used by three functions, each by a literal (ldr rN, [pc, #x];
 * add rN, pc) and a count: SetStartGuidanceUpdateParam (cmp r3, #4), SetComponentListParam (movs r3, #4; the parcel's table)
 * and StartGuidanceUpdate (movs r1, #4; the packet's). They get the copy of 6 entries (session.S RGINIT) and 6. */
#define RG_TABLE "iAP2StartSetRouteGuidanceControl"
#define RG_ENTRIES 6

enum { S_PACKET, S_GROUP13, S_SKIP, S_TBL_PARAM, S_TBL_LIST, S_TBL_START, S_N };
static const struct site session_sites[S_N] = {
    {"PACKET", -4, "85b00d460646119fddf83c90", "iAP2SessionPacketMakePacketUsingParamListNew", 0},
    /* add.w r0, r4; add.w r2, r0; [str r5, [r2, #12]; mov r0, r4]; add.w r4, r4 */
    {"GROUP13", 8, "04f5????00f5????d560204604f5????", INIT_FN, 0x1e},
    {"SKIP", 0, "00900b990a9840f2c5423b46", PARSE_FN, 0x24a},
    /* ldr r4, [pc]; movs r3, #0; add r4, pc; movs r5, #24; mla r0, r5, r3, r4; ldrh r6, [r0, #2]; cmp r6, r1; bne; strh r2, [r0];
     * pop; adds r3, #1; cmp r3, #4; bne; pop */
    {"TBL_PARAM", 0, "??4c00237c44182505fb034046888e4201d1028070bd0133042bf5d170bd",
     "iAP2ControlRouteSetStartGuidanceUpdateParam", 2},
    /* ldr r1, [pc]; ldr r2, [pc]; add r1, pc; str r1, [sp]; movs r3, #4; mov r1, r4; mov r0, r7; add r2, pc */
    {"TBL_LIST", 0, "??49??4a794400910423214638467a44", "iAP2ControlRouteSetComponentListParam", 0x4c},
    /* ldr r0, [pc]; ldr r2, [pc]; ldr r3, [pc]; ldr r4, [sp, #0x40]; movs r1, #4; add r0, pc; add r2, pc; add r3, pc; str r0..r4 */
    {"TBL_START", 0, "??48??4a??4b109c042178447a447b4401900291039204930094", "iAP2ControlRouteStartGuidanceUpdate", 0x46},
};

/* the message handlers {name, id, label, arg, notify, reply}: 33 is a second 0x5202 the dispatcher never reaches */
#define HANDLERS "iAP2CtlHandleMsgFuncList"
#define AVAILABILITY 0x4300
#define SPARE 33

/* n zeroed words after the writable LOAD's data, in its last page: its memsz grows, the file doesn't */
static int add_words(struct image *im, uint32_t n, uint32_t *va)
{
    struct load L;
    uint32_t end;
    if (nth_load(im, 1, &L) != 0 || !(L.flags & PF_W))
        return -1;
    end = (L.va + L.memsz + 3) & ~3u;
    if (end + 4 * n > page_up(L.va + L.memsz))
        return -1;
    w32(im->b + L.phdr_off + 20, end + 4 * n - L.va);
    *va = end;
    return 0;
}

/* iAP2StartSetRouteGuidanceControl: 4 entries of 24 bytes {u16 used, u16 id, u16 type, ...}: ids 0 3 1 2, types 5 10 12 12 */
static int find_rg_table(const struct image *im, uint32_t *va)
{
    static const uint8_t ids[4] = {0, 3, 1, 2}, types[4] = {5, 10, 12, 12};
    uint32_t sz, off, i;
    if (sym_by_name(im, RG_TABLE, va, &sz) != 0 || sz != 96 || (*va & 3) || va_ok(im, *va, &off) != 0 || off + 96 > im->n)
        return -1;
    for (i = 0; i < 4; i++)
        if (r16(im->b + off + i * 24 + 2) != ids[i] || r16(im->b + off + i * 24 + 4) != types[i])
            return -1;
    return 0;
}

/* a use of the table: the ldr at `ldr` (T1, in the site's function) loads a literal that, added to the pc of the add rN, pc at
 * `add`, is the table, and nothing else in the function loads that literal; `count` is the stock count (4) */
static int rg_use_ok(const struct image *im, const char *fn, uint32_t ldr, uint32_t add, uint32_t count, uint32_t table)
{
    uint32_t lit, f, sz, at, users = 0;
    uint16_t h = r16(im->b + ldr), a = r16(im->b + add);
    if (lit_of(im, ldr, &lit) != 0 || (h & 0xF800) != 0x4800 || (a & 0xFF78) != 0x4478 ||
        (uint32_t)((h >> 8) & 7) != (uint32_t)((a & 7) | (a >> 4 & 8)) || lit + 4 > im->n ||
        r32(im->b + lit) + add + 4 != table || im->b[count] != RG_ENTRIES - 2 || fn_code(im, fn, &f, &sz) != 0 ||
        ldr < f || add >= f + sz)
        return 0;
    for (at = f; at + 2 <= f + sz; at += 2) {
        uint32_t l;
        uint16_t x = r16(im->b + at);
        if (((x & 0xF800) == 0x4800 && lit_of(im, at, &l) == 0 && l == lit) ||
            (x == 0xF8DF && lit_of(im, at, &l) == 0 && l == lit))
            users++;
    }
    return users == 1;
}

static int patch_session(struct image *im, uint32_t *s)
{
    uint32_t at, w, h, sz, spare, slots, mutex, handle, support, v, f, rg, lit[3];
    static const char *const tbl_fn[3] = {"iAP2ControlRouteSetStartGuidanceUpdateParam", "iAP2ControlRouteSetComponentListParam",
                                          "iAP2ControlRouteStartGuidanceUpdate"};
    uint32_t ldr[3], add[3], cnt[3];
    int i;
    if (cave_there(im, "eppsession1", SESSION_TABLE + 24))
        return ST_ALREADY;
    if (locate_sites(im, "session", session_sites, S_N, s) != ST_STOCK)
        return ST_REFUSE;
    if (!bytes_at(im, s[S_PACKET], "2de9f04f")) /* stmdb sp!, {r4-r11, lr} */
        return refuse("session", "not the stock instruction", s[S_PACKET]);
    if (!bytes_at(im, s[S_GROUP13], "d5602046")) /* str r5, [r2, #12]; mov r0, r4 */
        return refuse("session", "not the stock instructions", s[S_GROUP13]);
    if (sym_by_name(im, SUPPORT_FN, &support, &sz) != 0 || !(support & 1))
        return refuse("session", SUPPORT_FN, 0);
    if (find_mutex(im, &mutex) != 0)
        return refuse("session", "no control session mutex in iAP2ControlVehicleStatusUpdatesAfterStart", 0);
    if (find_handle(im, &handle) != 0)
        return refuse("session", "no session handle in iAP2SessCtrlSendPowerSourceUpdate", 0);
    if (sym_by_name(im, "iAP2IdenInfoMsgList", &v, &sz) != 0 || sz != 24 * PARAM ||
        sym_by_name(im, "iAP2VehicleStatusSendList", &v, &sz) != 0 || sz != 12 * PARAM)
        return refuse("session", "not the parameter lists libcarplayev.so knows", 0);
    if (sym_by_name(im, HANDLERS, &h, &sz) != 0 || sz % 24 || sz < (SPARE + 1) * 24 || va_ok(im, h + SPARE * 24, &spare) != 0 ||
        r32(im->b + spare - 24 + 4) != 0x5202 || r32(im->b + spare + 4) != 0x5202 || r32(im->b + spare + 12) != 0 ||
        r32(im->b + spare + 20) != 0 || rel_type(im, h + SPARE * 24 + 16) != R_ARM_RELATIVE)
        return refuse("session", "not the stock message handlers", h);
    /* the skip's registers and stack slots, in the function as the cave expects it: ldr r7, [sp, #0x8c] (the name) at the start,
     * ldr r2, [sp, #0x4c] (the length) and ldr r0, [sp, #0x48] (the id) at the loop's head, mov r10, r0 (GetParam's result) */
    if (fn_code(im, PARSE_FN, &f, &sz) != 0 || !bytes_at(im, f + 0xe, "239f") || !bytes_at(im, f + 0x11e, "139a") ||
        !bytes_at(im, f + 0x12c, "1298") || !bytes_at(im, f + 0x20a, "8246") || s[S_SKIP] != f + 0x24a)
        return refuse("session", "not the parameter loop libcarplayev.so reads from", s[S_SKIP]);
    if (find_rg_table(im, &rg) != 0)
        return refuse("session", "no " RG_TABLE " (4 entries)", 0);
    ldr[0] = s[S_TBL_PARAM], add[0] = s[S_TBL_PARAM] + 4, cnt[0] = s[S_TBL_PARAM] + 0x18;
    ldr[1] = s[S_TBL_LIST] + 2, add[1] = s[S_TBL_LIST] + 0xe, cnt[1] = s[S_TBL_LIST] + 8;
    ldr[2] = s[S_TBL_START], add[2] = s[S_TBL_START] + 0xa, cnt[2] = s[S_TBL_START] + 8;
    for (i = 0; i < 3; i++)
        if (!rg_use_ok(im, tbl_fn[i], ldr[i], add[i], cnt[i], rg) || lit_of(im, ldr[i], &lit[i]) != 0)
            return refuse("session", "not the stock use of " RG_TABLE, ldr[i]);
    /* the slots (3 words), then the copy of the table (6 entries) */
    if (add_words(im, 3 + RG_ENTRIES * 6, &slots) != 0)
        return refuse("session", "no room for the slots", 0);
    if (add_cave(im, session_cave, sizeof session_cave, &at) != 0)
        return refuse("session", "no room for the cave", 0);
    w = at + SESSION_TABLE;
    w32(im->b + w, s[S_PACKET] + 5 - w);
    w32(im->b + w + 4, support - w);
    w32(im->b + w + 8, s[S_GROUP13] + 5 - w);
    w32(im->b + w + 12, s[S_SKIP] + 5 - w);
    w32(im->b + w + 16, rg - w);
    w32(im->b + w + 20, slots + 12 - w);
    w = at + HEADER_AT;
    w32(im->b + w + 12, slots - w);
    w32(im->b + w + 16, mutex);
    w32(im->b + w + 20, handle);
    if (branch_to(im, s[S_PACKET], at + SESSION_AT) || branch_to(im, s[S_GROUP13], at + GROUP13_AT) ||
        branch_to(im, s[S_SKIP], at + SKIPPARAM_AT))
        return refuse("session", "branch out of range", at);
    for (i = 0; i < 3; i++) { /* the literal reaches the copy, the count is 6 */
        w32(im->b + lit[i], slots + 12 - (add[i] + 4));
        im->b[cnt[i]] = RG_ENTRIES;
    }
    w32(im->b + spare + 4, AVAILABILITY);
    w32(im->b + spare + 16, (at + AVAILABILITY_AT) | 1); /* R_ARM_RELATIVE: the load base is added */
    return ST_STOCK;
}

static const struct site client_sites[1] = {
    {"FT_VERSION", 0, "8df865604e464ff00309ffe73846????", NULL, 0}, /* strb.w r6, [sp, #0x65] */
};

/* libcarplayev.so finds a client's session at +0x14: iAP2ClientSendPowerSourceUpdate passes it on from there */
static int client_session_ok(const struct image *im)
{
    uint32_t fn, sz, at, n = 0, imm = 0;
    if (fn_code(im, "iAP2ClientSendPowerSourceUpdate", &fn, &sz) != 0)
        return 0;
    for (at = fn; at + 2 <= fn + sz; at += 2)
        if ((r16(im->b + at) & 0xF807) == 0x6800) { /* ldr r0, [rN, #imm] */
            n++;
            imm = (r16(im->b + at) >> 6 & 31) * 4;
        }
    return n == 1 && imm == 0x14;
}

static int patch_client(struct image *im, uint32_t *s)
{
    uint32_t at, w;
    if (cave_there(im, "eppclient1", CLIENT_TABLE + 4))
        return ST_ALREADY;
    if (locate_sites(im, "client", client_sites, 1, s) != ST_STOCK)
        return ST_REFUSE;
    if (!client_session_ok(im))
        return refuse("client", "no session at +0x14 in iAP2ClientSendPowerSourceUpdate", 0);
    if (add_cave(im, client_cave, sizeof client_cave, &at) != 0)
        return refuse("client", "no room for the cave", 0);
    w = at + CLIENT_TABLE;
    w32(im->b + w, s[0] + 5 - w);
    if (branch_to(im, s[0], at + GATE_FT_AT))
        return refuse("client", "branch out of range", at);
    return ST_STOCK;
}

/* ---------- aa: libautoreceiver_infobank ---------- */

/* Android Auto's energy model sensor (23), for epp.ev.Aa in HKMC_GPM:
 * - SensorType_IsValid takes types up to 23 (stock 21), so the phone's request parses;
 * - handleSensorRequest answers a registered type it has no case for with 0 (stock -9);
 * - reportDiagnosticsData(this, data, len), which nothing in the firmware calls, queues the bytes as they are: a branch to
 *   the function sendSensorBatch queues with. The marker Aa.java looks for is in the code that no longer runs. */
#define AA_MARKER "eppaaev1"
enum { A_VALID, A_REPLY, A_REPORT, A_N };
static const struct site aa_sites[A_N] = {
    {"VALID", 2, "013814288cbf002001207047", "_Z18SensorType_IsValidi", 2},
    /* movs r6, #0; mvn r7, #8; mov r0, r4; mov r1, r7; bl sendSensorResponse; cbz r6 */
    {"REPLY", 2, "00266ff0080720463946????????1eb1", NULL, 0},
    /* push.w {r4-r8, lr}; ldr r3; mov r7, r2; ldr r2; add r3, pc; ldr r3, [r3, r2]; mov r6, r0 */
    {"REPORT", 0, "2de9f041??4b1746??4a7b449b580646", "_ZN12SensorSource21reportDiagnosticsDataEPhj", 0},
};

static int aa_there(const struct image *im)
{
    uint32_t at, sz;
    return sym_by_name(im, aa_sites[A_REPORT].fn, &at, &sz) == 0 && (at & ~1u) + 12 <= im->n &&
           memcmp(im->b + (at & ~1u) + 4, AA_MARKER, 8) == 0;
}

/* sendSensorBatch: movw r1, #0x8003 ... mov r0, r4; adds r1, r1, r3; subs r2, r2, r3; bl queue(this, data, len) */
static int find_queue(const struct image *im, uint32_t *queue)
{
    uint32_t fn, sz, at;
    int type = 0;
    if (fn_code(im, "_ZN12SensorSource15sendSensorBatchERK11SensorBatch", &fn, &sz) != 0)
        return -1;
    for (at = fn; at + 10 <= fn + sz; at += 2) {
        type |= bytes_at(im, at, "48f20301");
        if (type && bytes_at(im, at, "2046c918d21a"))
            return dec_bl(at + 6, r16(im->b + at + 6), r16(im->b + at + 8), 1, queue);
    }
    return -1;
}

static int patch_aa(struct image *im, uint32_t *s)
{
    uint32_t fn, sz, queue;
    if (aa_there(im))
        return ST_ALREADY;
    if (locate_sites(im, "aa", aa_sites, A_N, s) != ST_STOCK)
        return ST_REFUSE;
    if (fn_code(im, "_ZN12SensorSource19handleSensorRequestERK13SensorRequest", &fn, &sz) != 0 || s[A_REPLY] < fn ||
        s[A_REPLY] >= fn + sz)
        return refuse("aa", "not in handleSensorRequest", s[A_REPLY]);
    if (find_queue(im, &queue) != 0)
        return refuse("aa", "no queue call in sendSensorBatch", 0);
    im->b[s[A_VALID]] = 22;                                      /* cmp r0, #22 (the type - 1) */
    put16(im->b + s[A_REPLY], 0x2700);                           /* movs r7, #0 */
    put16(im->b + s[A_REPLY] + 2, 0xBF00);                       /* nop */
    if (branch_to(im, s[A_REPORT], queue))
        return refuse("aa", "branch out of range", queue);
    memcpy(im->b + s[A_REPORT] + 4, AA_MARKER, 8);
    return ST_STOCK;
}

static const struct {
    const char *kind;
    const struct site *sites;
    int n;
    int (*patch)(struct image *, uint32_t *);
} KINDS[] = {{"ultra", ultra_sites, U_N, patch_ultra},
             {"session", session_sites, S_N, patch_session},
             {"client", client_sites, 1, patch_client},
             {"aa", aa_sites, A_N, patch_aa}};

int main(int argc, char **argv)
{
    const char *cmd = argc > 1 ? argv[1] : "", *kind = argc > 3 ? argv[argc - 1] : "";
    int apply = argc == 5 && strcmp(cmd, "apply") == 0, locate = argc == 4 && strcmp(cmd, "locate") == 0;
    uint32_t sites[U_N];
    struct image im;
    int k, i, st;
    for (k = 0; k < COUNT(KINDS) && strcmp(kind, KINDS[k].kind) != 0; k++)
        ;
    if (k == COUNT(KINDS) || !(apply || locate || (argc == 4 && strcmp(cmd, "check") == 0)))
        return livepatch_main(argc, argv);
    if (load_image(argv[2], &im) != 0)
        return ST_REFUSE;
    /* check builds the patched copy too, so what it accepts is what apply can write */
    st = parse_elf(&im) != 0 ? refuse(kind, "not a 32-bit ARM library", 0) : KINDS[k].patch(&im, sites);
    if (st == ST_STOCK && locate)
        for (i = 0; i < KINDS[k].n; i++)
            printf("%s %s 0x%x\n", kind, KINDS[k].sites[i].name, sites[i]);
    if (st == ST_STOCK && apply && wr_file(argv[3], im.b, im.n) != 0) {
        remove(argv[3]);
        st = refuse(kind, "cannot write the output", 0);
    }
    free(im.b);
    return st;
}
