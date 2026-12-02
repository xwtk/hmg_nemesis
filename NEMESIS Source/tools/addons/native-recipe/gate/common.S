@ Enhanced Phone Projection gates: a hook site's b.w comes here first. Every register and the flags
@ are kept; the setting (gate.c) picks where to go on: the mod's code, as the site went before, or
@ the site's stock instructions (stock_* below) and back after the site.
@ Every library address the gate code uses is a word the recipe resolves (rel32): JUMP and LADR leave
@ rw_<n>_<SYM> (the word) and ra_<n>_<SYM> (its pc-relative base, + 4) for tools/addongate.py, so the
@ code works wherever the library's code is in another build (anchors: tools/recipelocate.py).
    .syntax unified
    .thumb
    .text

    .global epp_sys
    .type epp_sys, %function
epp_sys:                      @ long epp_sys(a, b, c, nr)
    push {r7}
    mov r7, r3
    svc #0
    pop {r7}
    bx lr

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

@ JUMP sym: on to a library address; every register and the flags are kept
    .macro JUMP sym
    push {r0, r1}
    ldr r0, 1f
ra_\@_\sym:
2:  add r0, pc
    str r0, [sp, #4]
    pop {r0, pc}
    .p2align 2
rw_\@_\sym:
1:  .word (\sym) - (2b + 4)
    .endm

@ LADR reg, sym: reg = a library address; the flags are kept
    .macro LADR reg, sym
    ldr \reg, 1f
ra_\@_\sym:
2:  add \reg, pc
    b 3f
    .p2align 2
rw_\@_\sym:
1:  .word (\sym) - (2b + 4)
3:
    .endm
