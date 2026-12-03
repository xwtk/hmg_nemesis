@ libiap2session. The branch at iAP2SessionPacketMakePacketUsingParamListNew comes to session; entry 33 of
@ iAP2CtlHandleMsgFuncList (a second 0x5202, which the dispatcher never reaches) is CarPlayAvailability (0x4300) with
@ notify = availability. Both go on to EV Routing's libcarplayev.so through two words livepatch adds to the library's
@ zeroed data (slots): the packet builder and the 0x4300 handler. libcarplayev.so sets them; 0 = the stock code / ignored.
    .syntax unified
    .thumb
    .section .text.cave, "ax"

    .macro SLOT i             @ ip = slots[i]; the other registers and the flags are kept
    push {r4}
    adr.w r4, header
    ldr.w ip, [r4, #12]
    add ip, r4
    ldr.w ip, [ip, #4 * \i]
    pop {r4}
    .endm

    .p2align 2
header:                       @ libcarplayev.so finds it 16 bytes before session
    .word 0x45564731              @ "1GVE"
    .word 2
    .word stock - session + 1
    .word 0                   @ slots - header, filled by livepatch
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

    .p2align 2
    .global table
table:
    .space 4                  @ the function + 4
    .asciz "eppsession1"
    .p2align 2
