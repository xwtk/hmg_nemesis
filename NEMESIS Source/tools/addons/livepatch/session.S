@ libiap2session. The branch at iAP2SessionPacketMakePacketUsingParamListNew comes to session; entry 33 of
@ iAP2CtlHandleMsgFuncList (a second 0x5202, which the dispatcher never reaches) is CarPlayAvailability (0x4300) with
@ notify = availability. The branch at the skip of an unknown parameter in iAP2SessionPacketParseParamListNew comes to
@ skipparam. They go on to EV Routing's libcarplayev.so through three words livepatch adds to the library's zeroed data
@ (slots): the packet builder, the 0x4300 handler and the unknown parameter's. libcarplayev.so sets them; 0 = the stock
@ code / ignored / the stock log.
@ group13: iAP2ControlIden_InitBeforeCreatePacket also enables the vehicle status group (0x13).
@ rginit: iAP2StartSetRouteGuidanceControl (the StartRouteGuidanceUpdate parameters, 4 entries) has a copy of 6 entries, in
@ the zeroed data after the slots (livepatch points the three functions that use it at the copy): the stock entries, then
@ parameters 4 and 5 (void, not used until the parcel from Java has them). Made at the first packet or identification,
@ before any use; the stock table's entries carry relocated pointers, so the copy is made on the unit, not stored.
#include "common.S"

    .macro SLOT i             @ ip = slots[i]; the other registers and the flags are kept
    push {r4}
    adr.w r4, header
    ldr.w ip, [r4, #12]
    add ip, r4
    ldr.w ip, [ip, #4 * \i]
    pop {r4}
    .endm

    .macro RGINIT             @ every register is kept but ip and the flags
    push {r0-r5}
    adr.w r0, table
    ldr r1, [r0, #16]
    ldr r2, [r0, #20]
    add r1, r0                @ the stock table
    add r2, r0                @ its copy
    ldrh r3, [r2, #98]        @ entry 4's id: the last thing written
    cbnz r3, 9f
    movs r3, #6               @ 4 entries of 24 bytes, 4 words at a time
8:  ldmia r1!, {r0, r4, r5, ip}
    stmia r2!, {r0, r4, r5, ip}
    subs r3, #1
    bne 8b
    movs r0, #12
    str r0, [r2, #28]         @ entry 5: type 12 (void), id 5
    mov.w r0, #0x50000
    str r0, [r2, #24]
    movs r0, #12
    str r0, [r2, #4]          @ entry 4: type 12, id 4
    mov.w r0, #0x40000
    str r0, [r2]
9:  pop {r0-r5}
    .endm

    .p2align 2
header:                       @ libcarplayev.so finds it 24 bytes before session; livepatch fills the last three words
    .word 0x45564731              @ "1GVE"
    .word 4
    .word stock - session + 1
    .word 0                   @ slots - header
    .word 0                   @ the control session's mutex (iAP2ControlSessionDestroy)
    .word 0                   @ the session handle in a session (iAP2SessCtrlSendPowerSourceUpdate)
    .global session
session:
    RGINIT
    SLOT 0
    cmp.w ip, #0
    beq.w stock
    bx ip
stock:                        @ the site's stock instruction, then on after it
    push.w {r4, r5, r6, r7, r8, r9, r10, r11, lr}
    adr.w r4, table           @ r4 is saved just above
    ldr.w ip, [r4]
    add ip, r4
    bx ip

    .global availability
availability:                 @ notify(link, session, params, length)
    SLOT 1
    cmp.w ip, #0
    beq.w 1f
    bx ip
1:  movs r0, #0
    bx lr

    .global group13
group13:                      @ r4 = the control session; lr is saved by the function, the flags aren't used after
    str r5, [r2, #12]         @ the site's first stock instruction
    RGINIT
    push {r1, r2, r3, r4}
    LADR ip, 1
    mov r0, r4
    movs r1, #0x13
    movs r2, #1
    movs r3, #1
    blx ip                    @ iAP2ControlIden_SetSupportFlagCtrlSessMsg(session, 0x13, 1, 1)
    pop {r1, r2, r3, r4}
    mov r0, r4                @ the second
    JUMP 2

    .global skipparam
skipparam:                    @ r0 = the parameter's id, r7 = the message's name, r10 = its data, [sp, #0x4c] = its length
    SLOT 2                    @ (without the 4-byte header); the stock code overwrites r0-r3 next
    cmp.w ip, #0
    beq.w 1f
    push {r0, lr}
    mov r1, r0
    mov r0, r7
    mov r2, r10
    ldr r3, [sp, #0x4c + 8]
    blx ip                    @ slot 2 (name, id, data, length)
    pop {r0, lr}
1:  str r0, [sp]              @ the site's two stock instructions
    ldr r1, [sp, #0x2c]
    JUMP 3

    .p2align 2
    .global table
table:
    .space 24                 @ the function + 4, iAP2ControlIden_SetSupportFlagCtrlSessMsg, back after group13's site,
                              @ back after the skip, the stock table, its copy
    .asciz "eppsession1"
    .p2align 2
