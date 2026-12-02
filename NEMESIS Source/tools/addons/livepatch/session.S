@ libiap2session: iAP2SessionPacketMakePacketUsingParamListNew starts here. libcarplayev.so (EV Routing) finds this cave by
@ the function's branch, checks the header at +16 and puts its packet builder in the slot; until then it's the stock code.
    .syntax unified
    .thumb
    .section .text.cave, "ax"
    .p2align 2
    .global session
session:
    ldr.w ip, slot
    cmp.w ip, #0
    beq.w stock
    bx ip
    .p2align 2
header:                       @ libcarplayev.so reads these four words
    .word 0x56454731
    .word 1
    .word stock - session + 1
slot:
    .word 0
stock:                        @ the site's stock instruction, then on after it
    push.w {r4, r5, r6, r7, r8, r9, r10, r11, lr}
    adr.w r4, table           @ r4 is saved just above
    ldr.w ip, [r4]
    add ip, r4
    bx ip
    .p2align 2
    .global table
table:
    .space 4                  @ the function + 4
    .asciz "eppsession1"
    .p2align 2
