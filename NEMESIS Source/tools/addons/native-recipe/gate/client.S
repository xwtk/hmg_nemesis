@ libiap2client: EV Routing's file transfer session version (link-ft-v2), gated by its state file.
#include "common.S"

    GATE gate_ft, epp_ev_on, ft_v2 + 1, ft_v1 + 1

ft_v2:                        @ the site as EV Routing patches it: version 2 (r9)
    strb.w r9, [sp, #0x65]
    JUMP FT_RET
ft_v1:                        @ stock: version 1 (r6)
    strb.w r6, [sp, #0x65]
    JUMP FT_RET
