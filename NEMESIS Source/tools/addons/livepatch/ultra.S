@ libCarPlayCore: CarPlay Ultra's code (ultra.bin, cp-climate 1.2.2's compiled code, GPL-3.0-or-later) and the gates of its
@ four sites. ultra.bin has its own table at ULTRA_TABLE (livepatch_addons.c, ultra_calls).
#include "common.S"
    .p2align 2
code:
    .incbin "ultra.bin"
    .p2align 2
    SYSCALL
    .equ INFO_RET, 0
    .equ INFO_CALL, 1
    .equ SETUP_LIT, 2
    .equ SETUP_RET, 3
    .equ STREAM_LIT, 4
    .equ STREAM_PC, 5
    .equ STREAM_RET, 6
    .equ COMMAND_RET, 7

    GATE gate_info, epp_ultra_on, code + 0x0 + 1, stock_info + 1
    GATE gate_setup, epp_ultra_on, code + 0x26 + 1, stock_setup + 1
    GATE gate_stream, epp_ultra_on, code + 0x46 + 1, stock_stream + 1
    GATE gate_command, epp_ultra_on, code + 0x74 + 1, stock_command + 1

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

    .p2align 2
    .global table
table:
    .space 8 * 4
    .asciz "eppultra1"
    .p2align 2
