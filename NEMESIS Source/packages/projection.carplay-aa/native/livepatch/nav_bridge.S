.syntax unified
.thumb
.arch armv7-a

/* Addresses are thumb (bit 0 set). table holds target - table, so adding
 * the runtime address of table survives the loader sliding the library.
 * endpoint+0x2c holds the INavigationStatusCallbacks base, 16 bytes into
 * NavigationStatusCallbacks, so turn and distance go through the
 * non-virtual thunks that subtract 16, as the stock vtable call does. */
.equ FN_TURN, 0x000a71c9
.equ FN_DIST, 0x000a7113
.equ FN_INIT, 0x000a6bf9
.equ FN_FINI, 0x000a6bd9
.equ FN_BACK, 0x000b681d

.section .text.cave, "ax", %progbits
.global cave_entry
.type cave_entry, %function
.thumb_func
cave_entry:
	push	{r0, r1, r2, r3, r5, r6, r7, r8, r12, lr}
	mov	r0, r4
	mov	r1, r2
	mov	r2, r6
	mov	r3, r5
	adr	r12, table
	ldr	r5, [r12, #0]
	add	r5, r5, r12
	ldr	r6, [r12, #4]
	add	r6, r6, r12
	ldr	r7, [r12, #8]
	add	r7, r7, r12
	ldr	r8, [r12, #12]
	add	r8, r8, r12
	/* ninth argument: the cave's state word, in the library's writable segment. lr is free
	 * (saved above); the pad word keeps sp 8-byte aligned. */
	ldr	lr, [r12, #32]
	add	lr, lr, r12
	str	lr, [sp, #-8]!
	push	{r5, r6, r7, r8}
	bl	nav_bridge
	add	sp, #24
	mov	r4, r0
	pop	{r0, r1, r2, r3, r5, r6, r7, r8, r12, lr}
	adr	r3, table
	ldr	r5, [r3, #16]
	add	r5, r5, r3
	bx	r5

.align 2
table:
	/* patch_nav_bridge.py fills these with target - table. Gas R_ARM_REL32
	 * subtracts the place twice, so the words are not left to the linker. */
	.word 0
	.word 0
	.word 0
	.word 0
	.word 0
	.ascii "navbridge1\0"
	.align 2
	/* table + 32: the state word's address minus table, filled like the five above */
	.word 0
.section .note.GNU-stack, "", %progbits
