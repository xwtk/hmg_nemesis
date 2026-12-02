@ libiap2client: the file transfer session is announced as version 2 (r9) instead of 1 (r6) while EV Routing is loaded.
#include "common.S"

    GATE gate_ft, epp_ev_on, ft_v2 + 1, ft_v1 + 1

ft_v2:
    strb.w r9, [sp, #0x65]
    JUMP 0
ft_v1:                        @ the stock instruction
    strb.w r6, [sp, #0x65]
    JUMP 0

    .p2align 2
    SYSCALL
    .p2align 2
    .global table
table:
    .space 4                  @ back after the site
    .asciz "eppclient1"
    .p2align 2
