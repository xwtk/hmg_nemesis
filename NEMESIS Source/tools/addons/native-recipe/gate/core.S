@ libCarPlayCore: CarPlay Ultra's four hook sites (cp-climate's segment), gated by its state file.
#include "common.S"

    GATE gate_info, epp_ultra_on, ON_INFO, stock_info + 1
    GATE gate_setup, epp_ultra_on, ON_SETUP, stock_setup + 1
    GATE gate_stream, epp_ultra_on, ON_STREAM, stock_stream + 1
    GATE gate_command, epp_ultra_on, ON_COMMAND, stock_command + 1

stock_info:                   @ the site's bl AirPlayCopyServerInfo, back after the site
    LADR lr, INFO_RET
    JUMP INFO_CALL

stock_setup:                  @ the site's ldr.w r0, [pc, #lit]
    LADR r0, SETUP_LIT
    ldr r0, [r0]
    JUMP SETUP_RET

stock_stream:                 @ the site's ldr r0, [pc, #lit]; add r0, pc
    LADR r0, STREAM_LIT
    ldr r0, [r0]
    push {r1}
    LADR r1, STREAM_PC
    add.w r0, r0, r1
    pop {r1}
    JUMP STREAM_RET

stock_command:                @ the site's mov r9, r0; cmp r0, #0
    mov r9, r0
    cmp r0, #0
    JUMP COMMAND_RET
