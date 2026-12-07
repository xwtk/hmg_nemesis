/* The switches the caves check. A cave acts only while its feature is loaded in this process: epp.ultra.Ultra / epp.ev.Ev
 * writes /data/nemesis/epp/state/<name> when the app starts ("loaded <version>", "off" or "failed ..."), from the
 * EPP setting, so the app's and the library's halves change together (at the next start).
 * Runs inside the patched library's process: no globals, no libc, raw syscalls (common.S). A missing or unreadable
 * file means off: the stock instructions. */
long epp_sys(long a, long b, long c, long nr);

#define NR_READ 3
#define NR_OPEN 5
#define NR_CLOSE 6

static int loaded(const char *path) {
    char buf[8];
    static const char want[] = "loaded";
    long fd = epp_sys((long)path, 0, 0, NR_OPEN);
    if (fd < 0) return 0;
    long n = epp_sys(fd, (long)buf, sizeof buf, NR_READ);
    epp_sys(fd, 0, 0, NR_CLOSE);
    if (n < (long)sizeof want - 1) return 0;
    for (int i = 0; i < (int)sizeof want - 1; i++)
        if (buf[i] != want[i]) return 0;
    return 1;
}

#ifdef ULTRA
int epp_ultra_on(void) { return loaded("/data/nemesis/epp/state/cp-climate"); }
#else
int epp_ev_on(void) { return loaded("/data/nemesis/epp/state/egmp-carplay-ev-routing"); }
#endif
