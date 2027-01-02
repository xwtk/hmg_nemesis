/* Host stand-in for bionic's property API, so util.c links in host tests. */
#pragma once
#define PROP_VALUE_MAX 92
int __system_property_set(const char *n, const char *v);
static inline int __system_property_get(const char *n, char *v) {
    (void)n;
    v[0] = 0;
    return 0;
}
