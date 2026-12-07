/* Run the nav_bridge host-test vectors against the cave bytes of a patched library, so the
 * code that ships is the code that is tested. ARM only: elsewhere the cave cannot execute. */
#define HOST_TEST
#define LIVEPATCH
#include "nav_bridge.c"
#include <sys/mman.h>

int nav_selftest(const uint8_t *code, uint32_t n, uint32_t fn_off);

/* 0 pass, -1 vectors failed, -2 cannot map executable memory, -3 not ARM */
int nav_selftest(const uint8_t *code, uint32_t n, uint32_t fn_off)
{
#if defined(__arm__)
	void *m;
	int rc;

	if (fn_off >= n)
		return -1;
	m = mmap(NULL, n, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
	if (m == MAP_FAILED)
		return -2;
	memcpy(m, code, n);
	if (mprotect(m, n, PROT_READ | PROT_EXEC) != 0) {
		munmap(m, n);
		return -2;
	}
	__builtin___clear_cache((char *)m, (char *)m + n);
	g_nav = (int (*)(void *, int, const uint8_t *, int, turn_fn, dist_fn, str_init_fn,
			 str_fini_fn, volatile uint32_t *))((uintptr_t)m + fn_off + 1);
	rc = nav_harness();
	munmap(m, n);
	return rc ? -1 : 0;
#else
	(void)code;
	(void)n;
	(void)fn_off;
	return -3;
#endif
}
