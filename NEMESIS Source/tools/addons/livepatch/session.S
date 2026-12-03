@ libiap2session. The branch at iAP2SessionPacketMakePacketUsingParamListNew comes to session; entry 33 of
@ iAP2CtlHandleMsgFuncList (a second 0x5202, which the dispatcher never reaches) is CarPlayAvailability (0x4300) with
@ notify = availability. Both go on to EV Routing's libcarplayev.so through two words livepatch adds to the library's
@ zeroed data (slots): the packet builder and the 0x4300 handler. libcarplayev.so sets them; 0 = the stock code / ignored.
@ group13: iAP2ControlIden_InitBeforeCreatePacket also enables the vehicle status group (0x13).
#include "common.S"

    .macro SLOT i             @ ip = slots[i]; the other registers and the flags are kept
    push {r4}
    adr.w r4, header
    ldr.w ip, [r4, #12]
    add ip, r4
    ldr.w ip, [ip, #4 * \i]
    pop {r4}
    .endm

    .p2align 2
header:                       @ libcarplayev.so finds it 24 bytes before session; livepatch fills the last three words
    .word 0x45564731              @ "1GVE"
    .word 3
    .word stock - session + 1
    .word 0                   @ slots - header
    .word 0                   @ the control session's mutex (iAP2ControlSessionDestroy)
    .word 0                   @ the session handle in a session (iAP2SessCtrlSendPowerSourceUpdate)
    .global session
session:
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

    .p2align 2
    .global table
table:
    .space 12                 @ the function + 4, iAP2ControlIden_SetSupportFlagCtrlSessMsg, back after group13's site
    .asciz "eppsession1"
    .p2align 2
