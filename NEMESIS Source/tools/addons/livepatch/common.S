@ Shared by the caves. A patched site's b.w comes to a GATE first: every register and the flags are kept, and
@ the switch (gate.c) picks where to go on, the feature's code or the site's stock instructions.
@ Library addresses are in the cave's table: word i = target - table, filled by livepatch_addons.c.
    .syntax unified
    .thumb
    .section .text.cave, "ax"

    .macro GATE name, fn, on, off
    .global \name
\name:
    sub sp, sp, #8            @ slot for where to go
    push {r0-r12, lr}
    mrs r0, apsr
    push {r0, r1}
    bl \fn
    cmp r0, #0
    ldr r0, 1f
    ldr r1, 2f
    it eq
    moveq r0, r1
3:  add r0, pc
    str r0, [sp, #64]
    pop {r0, r1}
    msr APSR_nzcvq, r0
    pop {r0-r12, lr}
    ldr pc, [sp], #8
    .p2align 2
1:  .word (\on) - (3b + 4)
2:  .word (\off) - (3b + 4)
    .endm

@ JUMP i: on to table word i; every register and the flags are kept
    .macro JUMP i
    push {r0, r1, r2}
    adr.w r0, table
    ldr r1, [r0, #4 * \i]
    add r0, r1
    str r0, [sp, #8]
    pop {r0, r1, pc}
    .endm

@ LADR reg, i: reg (not r4) = the address in table word i; the flags are kept
    .macro LADR reg, i
    push {r4}
    adr.w r4, table
    ldr \reg, [r4, #4 * \i]
    add \reg, r4
    pop {r4}
    .endm

    .macro SYSCALL                @ long epp_sys(a, b, c, nr), for gate.c
    .global epp_sys
    .type epp_sys, %function
    .thumb_func
epp_sys:
    push {r7}
    mov r7, r3
    svc #0
    pop {r7}
    bx lr
    .endm
