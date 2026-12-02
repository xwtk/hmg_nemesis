"""build.py [ev] [ultra]   (default both)
Builds the add-ons' LivePatch packs, like the other projection.* packages: native/porter (full smali, not
published) and files/porter (fingerprint pack), from the stock reference smali, the package's own classes
(native/ev or native/ultra, Java; native/mod, smali) and direct calls to them in the stock methods below.
bin/livepatch is built separately (livepatch/, README.md).
  PACKAGES   packages directory (default ../../packages)
  UNIVERSAL  directory with ref/stock/<app>_smali and tgt/ev6_usa/system/app (default ~/universal; not published)
  PORTER_CP  the porter's classes, then smali, baksmali, dexlib2, smali-util, guava, antlr3-runtime and stringtemplate
  ANDROID_SDK, BUILD_TOOLS
"""
import os
import re
import shutil
import subprocess
import sys
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
PK = os.environ.get("PACKAGES", os.path.join(HERE, "../../packages"))
U = os.environ.get("UNIVERSAL", os.path.expanduser("~/universal"))
CP = os.environ["PORTER_CP"]
SDK = os.environ.get("ANDROID_SDK", "/usr/lib/android-sdk")
BT = os.environ.get("BUILD_TOOLS", SDK + "/build-tools/34.0.0")
JAR = SDK + "/platforms/android-34/android.jar"

EV, UL = "Lepp/ev/Ev;->", "Lepp/ultra/Ultra;->"
THIS = "    invoke-static/range {p0 .. p0}, "   # reaches p0 in any method without a free register
NONE = "    invoke-static {}, "
I2, DP = "com/tcc/iap2server/", "com/daudio/app/dipo/telechips/CarPlayService"
# class, method, call, "first" or "return" (before each return-void). None is a method the projection.* packages edit.
PACKS = {
    "ev": ("projection.ev-routing", "Iap2ServerApp", [
        (I2 + "Iap2SvcManager", "onCreate()V", THIS + EV + "boot(Landroid/content/Context;)V", "first"),
        (I2 + "Iap2Service", "onBind(Landroid/content/Intent;)Landroid/os/IBinder;", THIS + EV + "created(Ljava/lang/Object;)V", "first"),
        (I2 + "Iap2Service", "onStartCommand(Landroid/content/Intent;II)I", THIS + EV + "created(Ljava/lang/Object;)V", "first"),
        (I2 + "Iap2Service", "onDestroy()V", NONE + EV + "destroyed()V", "first"),
        (I2 + "Iap2InitInformationMsg", "writeToParcel(Landroid/os/Parcel;I)V", NONE + EV + "groups()V", "first"),
        (I2 + "Iap2InitInformationMsg", "updateEaNativeScenario()V", NONE + EV + "groups()V", "first"),
    ]),
    "ultra": ("projection.carplay-ultra", "HKMC_DiPO", [
        (DP, "onCreate()V", THIS + UL + "boot(Landroid/content/Context;)V", "first"),
        (DP, "onSessionStarted(I)V", THIS + UL + "sessionStarted(Ljava/lang/Object;)V", "return"),
        (DP, "onSessionFinalized(I)V", NONE + UL + "sessionFinalized()V", "return"),
    ]),
}
# what the Java needs from native/mod (smali) to compile
STUBS = {
    "ev": {"org/egmp/carplay/ev/app/AppProvider.java": "package org.egmp.carplay.ev.app; public final class AppProvider {"
           " public static void start(epp.ev.Mod m, epp.ev.Mod a, Object s, String p) throws Exception {} public static void stop() {} }",
           "org/egmp/carplay/ev/app/NativeBridge.java": "package org.egmp.carplay.ev.app; public final class NativeBridge {"
           " public static void load(String p) {} }"},
    "ultra": {"ioniq6/cpclimate/CpClimate.java": "package ioniq6.cpclimate; public final class CpClimate {"
              " public void appLoaded(epp.ultra.Mod m, epp.ultra.Mod a) throws Throwable {}"
              " public static void sessionStarted(Object s, ClassLoader c) {} public static void sessionFinalized() {} }"},
}


def run(*a):
    subprocess.run([str(x) for x in a], check=True)


def edit(path, key, call, where):
    t = open(path, encoding="utf-8").read()
    m = re.search(r"^\.method ([^\n]*) " + re.escape(key) + r"\n(.*?)^\.end method\n", t, re.M | re.S)
    assert m, key
    body = m.group(2)
    assert call not in body, key + ": already there"
    if where == "return":
        for l in body.split("\n"):  # the call passes p0: nothing may have written it
            w = l.split()
            assert not (len(w) > 1 and w[1].rstrip(",") == "p0" and re.match(r"(move|const|new-|iget|sget|aget|.*-to-|.*/2addr|add|sub|mul|div)", w[0])), key + ": " + l
        n = len(re.findall(r"^    return-void$", body, re.M))
        assert n, key + ": no return-void"
        body = re.sub(r"^    return-void$", lambda _: call + "\n\n    return-void", body, flags=re.M)
    else:
        pos, depth = 0, 0
        for l in body.splitlines(True):
            s = l.strip()
            if s.startswith(".annotation"):
                depth += 1
            elif s.startswith(".end annotation") or s.startswith(".end param"):
                depth = max(0, depth - 1)
            elif depth == 0 and s and not s.startswith(".") and not s.startswith("#"):
                break
            pos += len(l)
        body = body[:pos] + call + "\n\n" + body[pos:]
    open(path, "w", encoding="utf-8").write(t[:m.start(2)] + body + t[m.end(2):])
    print("  edited", path.split("/")[-1], key)


def build(k):
    pkg, app, sites = PACKS[k]
    d = os.path.join(PK, pkg)
    print(pkg)
    with tempfile.TemporaryDirectory() as w:
        for f, s in STUBS[k].items():
            os.makedirs(os.path.dirname(w + "/stub/" + f), exist_ok=True)
            open(w + "/stub/" + f, "w").write(s)
        src = [os.path.join(d, "native", k, f) for f in sorted(os.listdir(os.path.join(d, "native", k)))]
        os.makedirs(w + "/cls")
        run("javac", "--release", "8", "-nowarn", "-Xlint:-options", "-cp", JAR, "-d", w + "/cls", *src, *[w + "/stub/" + f for f in STUBS[k]])
        own = [os.path.join(dp, f) for dp, _, fn in os.walk(w + "/cls/epp") for f in fn]
        os.makedirs(w + "/dex")
        run(BT + "/d8", "--min-api", "17", "--lib", JAR, "--classpath", w + "/cls", "--release", "--output", w + "/dex", *own)
        run("java", "-cp", CP + ":/usr/share/java/jcommander.jar", "org.jf.baksmali.Main", "d", "-a", "17", "--debug-info", "false", "-o", w + "/own", w + "/dex/classes.dex")
        u = w + "/u"
        stock, patched = u + "/ref/stock/" + app + "_smali", u + "/ref/patched/" + app + "_smali"
        for t in (stock, patched):
            shutil.copytree(U + "/ref/stock/" + app + "_smali", t)
        for cls, key, call, where in sites:
            edit(os.path.join(patched, cls + ".smali"), key, call, where)
        for tree in (w + "/own", os.path.join(d, "native/mod")):
            for dp, _, fn in os.walk(tree):
                for f in fn:
                    to = os.path.join(patched, os.path.relpath(os.path.join(dp, f), tree))
                    assert not os.path.exists(to), to
                    os.makedirs(os.path.dirname(to), exist_ok=True)
                    shutil.copy(os.path.join(dp, f), to)
        for out in ("native/porter", "files/porter"):
            shutil.rmtree(os.path.join(d, out), ignore_errors=True)
        run("java", "-Xmx3g", "-cp", CP, "porter.Main", "pack", u, d + "/native/porter", U + "/tgt/ev6_usa/system/app", app)
        run("java", "-Xmx3g", "-cp", CP, "porter.Main", "convert", d + "/native/porter", d + "/files/porter", app)


for k in sys.argv[1:] or ["ev", "ultra"]:
    build(k)
