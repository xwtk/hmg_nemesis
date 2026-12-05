"""native.py ultra|ev <out file>
Builds an add-on's native code from its source and checks it against the file the package ships:
  ultra  livepatch/ultra/ (CarPlay Ultra's code, cp-climate 1.2.2) -> ultra.bin. The four entry stubs must stay at the
         offsets ultra.S's gates jump to, and the call table at ULTRA_CALLS (livepatch_addons.c), left zero (livepatch
         fills it on the unit). After replacing livepatch/ultra.bin: gen_caves.py, then bin/livepatch (README.md).
  ev     packages/projection.ev-routing/native/lib -> libcarplayev.so: the exported functions of files/libcarplayev.so
         and as many in all.
ultra.bin was built with another compiler, so its bytes differ; the code is the same (README.md). libcarplayev.so: NDK r21e's
clang and LLD gave the first files/libcarplayev.so byte for byte; the current one is NDK r27d's (-z max-page-size=4096).
  CLANG  an LLVM clang that targets ARM (default: clang), LLD (default: ld.lld), OBJCOPY, NM (default: llvm-objcopy, llvm-nm)
  JAVA_HOME  for jni.h
"""
import os
import subprocess
import sys
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
PK = os.path.join(HERE, "../../packages")
CLANG, LLD = os.environ.get("CLANG", "clang"), os.environ.get("LLD", "ld.lld")
OBJCOPY, NM = os.environ.get("OBJCOPY", "llvm-objcopy"), os.environ.get("NM", "llvm-nm")
ARM = ["--target=armv7a-linux-androideabi", "-mthumb", "-march=armv7-a", "-mfloat-abi=soft", "-Os", "-ffreestanding",
       "-fno-builtin", "-fno-stack-protector", "-fno-unwind-tables", "-fno-asynchronous-unwind-tables"]
# ultra.S: GATE ... code + offset; livepatch_addons.c: ULTRA_CALLS
STUBS = {"cpc_stub_info": 0x0, "cpc_stub_setup": 0x26, "cpc_stub_stream": 0x46, "cpc_stub_command": 0x74}
TABLE, TABLE_WORDS, SEG_VA = 0xbc, 47, 0x30000


def run(*a):
    return subprocess.run([str(x) for x in a], check=True, capture_output=True, text=True).stdout


def ultra(out):
    src = os.path.join(HERE, "livepatch/ultra")
    flags = ARM + ["-fPIC", "-fno-jump-tables", "-fvisibility=hidden", "-fno-common", "-Wall", "-Wextra", "-Werror", "-I", src]
    with tempfile.TemporaryDirectory() as w:
        run(CLANG, *flags, '-DVSPI_FILE="%s/vspi.bplist"' % src, "-c", src + "/seg.S", "-o", w + "/seg.o")
        run(CLANG, *flags, "-c", src + "/hooks.c", "-o", w + "/hooks.o")
        open(w + "/seg.ld", "w").write("ENTRY(cpc_stub_info)\nSECTIONS {\n  . = %#x;\n"
                                       "  .seg : { *(.text.entry) *(.text .text.*) *(.rodata .rodata.*) }\n"
                                       "  /DISCARD/ : { *(.ARM.exidx*) *(.ARM.attributes) *(.comment) *(.note*) }\n}\n" % SEG_VA)
        run(LLD, "-static", "--no-dynamic-linker", "-T", w + "/seg.ld", "-o", w + "/seg.elf", w + "/seg.o", w + "/hooks.o")
        assert "R_ARM" not in run("llvm-readelf" if "llvm" in OBJCOPY else "readelf", "-r", w + "/seg.elf"), "relocations"
        syms = {p[2]: int(p[0], 16) - SEG_VA for p in (l.split() for l in run(NM, w + "/seg.elf").splitlines()) if len(p) == 3}
        run(OBJCOPY, "-O", "binary", "-j", ".seg", w + "/seg.elf", out)
    code = open(out, "rb").read()
    bad = [n for n, at in STUBS.items() if syms.get(n) != at]
    bad += ["cpc_table"] if syms.get("cpc_table") != TABLE else []
    bad += ["table not zero"] if code[TABLE:TABLE + 4 * TABLE_WORDS].strip(b"\0") else []
    if bad:
        sys.exit("ultra.bin: %s moved; ultra.S and livepatch_addons.c would jump to the wrong place" % ", ".join(bad))
    print("ok   %s: %d bytes, stubs and table where livepatch expects them" % (out, len(code)))


def ev(out):
    src = os.path.join(PK, "projection.ev-routing/native/lib")
    jh = os.environ.get("JAVA_HOME") or os.path.dirname(os.path.dirname(os.path.realpath(run("which", "javac").strip())))
    inc = [p for p in (jh + "/include", jh + "/include/linux", jh + "/include/darwin") if os.path.isdir(p)]
    with tempfile.TemporaryDirectory() as w:
        open(w + "/dl.c", "w").write("void *dlopen(const char *p,int f){return 0;} void *dlsym(void *h,const char *s){return 0;}\n")
        run(CLANG, *ARM, "-fPIC", "-c", w + "/dl.c", "-o", w + "/dl.o")
        run(LLD, "-shared", "-soname", "libdl.so", "-o", w + "/libdl.so", w + "/dl.o")
        run(CLANG, *ARM, "-fPIC", "-fvisibility=hidden", "-I", src + "/compat", *["-I" + p for p in inc], "-Wall", "-Wextra",
            "-Werror", "-c", src + "/bridge_jni.c", "-o", w + "/bridge_jni.o")
        run(LLD, "-shared", "--no-undefined", "--hash-style=sysv", "-z", "now", "-soname", "libcarplayev.so", "--build-id=none",
            "-z", "max-page-size=4096", "-o", out, w + "/bridge_jni.o", w + "/libdl.so")
    ship = os.path.join(PK, "projection.ev-routing/files/libcarplayev.so")
    names = lambda f, *o: sorted(l.split()[-1] for l in run(NM, *o, "--defined-only", f).splitlines() if l.split())
    if set(names(ship, "-D")) - set(names(out, "-D")):   # a new export is fine, a lost one is not
        sys.exit("libcarplayev.so: an exported function of files/libcarplayev.so is missing")
    if len(names(out)) < len(names(ship)):   # by count: one internal function was renamed in the source
        sys.exit("libcarplayev.so: fewer functions than files/libcarplayev.so")
    print("ok   %s: the exports of files/libcarplayev.so, and %d more" % (out, len(names(out, "-D")) - len(names(ship, "-D"))))


if __name__ == "__main__":
    if len(sys.argv) != 3 or sys.argv[1] not in ("ultra", "ev"):
        sys.exit(__doc__)
    {"ultra": ultra, "ev": ev}[sys.argv[1]](sys.argv[2])
