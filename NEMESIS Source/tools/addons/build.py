"""build.py [ev] [aa] [ultra]   (default all; ev and aa are projection.ev-routing's two apps)
Builds the add-ons' LivePatch packs, like the other projection.* packages: native/porter (full smali, not
published) and files/porter (fingerprint pack), from the stock reference smali, the package's own classes
(native/ev or native/ultra and native/mod, all Java) and direct calls to them in the stock methods below.
bin/livepatch is built separately (livepatch/, README.md); srccheck.py checks files/porter against the Java.
  PACKAGES   packages directory (default ../../packages)
  UNIVERSAL  directory with ref/stock/<app>_smali and tgt/ev6_usa/system/app (default ~/universal; not published)
  PORTER_CP  the porter's classes, then smali, baksmali, dexlib2, smali-util, guava, antlr3-runtime and stringtemplate
  ANDROID_SDK, BUILD_TOOLS (the glue's d8); native/mod's d8 is in ANDROID_SDK/build-tools/<MOD version>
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

EV, AA, UL = "Lepp/ev/Ev;->", "Lepp/ev/Aa;->", "Lepp/ultra/Ultra;->"
THIS = "    invoke-static/range {p0 .. p0}, "   # reaches p0 in any method without a free register
NONE = "    invoke-static {}, "
I2, DP = "com/tcc/iap2server/", "com/daudio/app/dipo/telechips/CarPlayService"
# class, method, call, "first", "return" (before each return-void) or "at:<label>" (before the first instruction after that
# label, as ":cond_7a": the call may be several lines, and may rewrite a register). None is a method the projection.* packages edit.
START = I2 + "Iap2Service$2"
STARTRG = "Iap2SvcStartRouteGuidanceUpdate([Ljava/lang/String;ZZ)Z"
PACKS = {
    "ev": ("projection.ev-routing", "Iap2ServerApp", [
        (I2 + "Iap2SvcManager", "onCreate()V", THIS + EV + "boot(Landroid/content/Context;)V", "first"),
        (I2 + "Iap2Service", "onBind(Landroid/content/Intent;)Landroid/os/IBinder;", THIS + EV + "created(Ljava/lang/Object;)V", "first"),
        (I2 + "Iap2Service", "onStartCommand(Landroid/content/Intent;II)I", THIS + EV + "created(Ljava/lang/Object;)V", "first"),
        (I2 + "Iap2Service", "onDestroy()V", NONE + EV + "destroyed()V", "first"),
        (I2 + "Iap2InitInformationMsg", "writeToParcel(Landroid/os/Parcel;I)V", NONE + EV + "groups()V", "first"),
        (I2 + "Iap2InitInformationMsg", "updateEaNativeScenario()V", NONE + EV + "groups()V", "first"),
        # automatic battery preconditioning (CarPlay): StartRouteGuidanceUpdate gets void parameters 4 and 5 for each component
        # (v4 is the item count, v0 the parcel, p2 and p3 the flags of parameters 1 and 2), the RouteGuidanceUpdate (0x78) is read,
        # and StopRouteGuidanceUpdate ends it
        (START, STARTRG, "    invoke-static {v4, p2, p3}, " + EV + "rgCount(IZZ)I\n\n    move-result v4", "at::cond_7a"),
        (START, STARTRG, "    invoke-static {v0}, " + EV + "rgParams(Landroid/os/Parcel;)V", "at::cond_ae"),
        (START, "Iap2SvcStopRouteGuidanceUpdate([Ljava/lang/String;)Z", NONE + EV + "rgStopped()V", "first"),
        (I2 + "Iap2HandleNoti", "sendEventToNotiHandler(IIILjava/lang/Object;)V", "    invoke-static/range {p1 .. p4}, " + EV + "noti(IIILjava/lang/Object;)V", "first"),
    ]),
    # p4 sensors, p6 fuel types, p7 EV connectors
    "aa": ("projection.ev-routing", "HKMC_GPM", [
        ("com/google/android/projection/protocol/SensorSource", "init(IJ[II[I[I)Z", "\n\n".join(
            ["    invoke-static/range {%s .. %s}, %s%s([I)[I\n\n    move-result-object %s" % (p, p, AA, f, p)
             for p, f in (("p4", "sensors"), ("p6", "fuels"), ("p7", "connectors"))] + [THIS + AA + "started(Ljava/lang/Object;)V"]), "first"),
        ("com/google/android/projection/protocol/SensorSource", "shutdown()V", THIS + AA + "stopped(Ljava/lang/Object;)V", "first"),
    ]),
    "ultra": ("projection.carplay-ultra", "HKMC_DiPO", [
        (DP, "onCreate()V", THIS + UL + "boot(Landroid/content/Context;)V", "first"),
        (DP, "onSessionStarted(I)V", THIS + UL + "sessionStarted(Ljava/lang/Object;)V", "return"),
        (DP, "onSessionFinalized(I)V", NONE + UL + "sessionFinalized()V", "return"),
    ]),
}
# native/mod as it was first built (javac --release, build-tools version of d8, d8 mode, min API), so a rebuild gives the
# classes in files/porter; the glue (native/ev, native/ultra) is built with BUILD_TOOLS, --release, API 17
MOD = {"ev": ("7", "34.0.0", "--debug", "18"), "aa": ("7", "34.0.0", "--debug", "18"), "ultra": ("8", "36.0.0", "--release", "19")}
# aa shares ev's sources: the classes that go in HKMC_GPM (with their inner classes)
ONLY = {"aa": ("epp/ev/Aa", "epp/ev/AaModel", "epp/ev/Car", "epp/ev/Mod", "epp/ev/Precondition", "epp/ev/Profile","org/egmp/carplay/ev/app/VehicleSource",
               "org/egmp/carplay/ev/app/Calibration", "org/egmp/carplay/ev/app/RoadModel")}
# compile-only signatures of the head unit's classes the mods call (not packaged)
STUBS = os.path.join(HERE, "stubs")


def run(*a):
    subprocess.run([str(x) for x in a], check=True)


def edit(path, key, call, where):
    t = open(path, encoding="utf-8").read()
    m = re.search(r"^\.method ([^\n]*) " + re.escape(key) + r"\n(.*?)^\.end method\n", t, re.M | re.S)
    assert m, key
    body = m.group(2)
    assert call not in body, key + ": already there"
    if where.startswith("at:"):
        lines = body.split("\n")
        at = [i for i, l in enumerate(lines) if l.strip() == where[3:]]
        assert len(at) == 1, key + ": " + where[3:]
        i = at[0] + 1
        while not lines[i].strip() or lines[i].strip().startswith((":", ".line")):
            i += 1
        assert not lines[i].strip().startswith("."), key + ": " + lines[i]
        lines[i:i] = call.split("\n") + [""]
        body = "\n".join(lines)
    elif where == "return":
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


def java(d):
    return [os.path.join(dp, f) for dp, _, fn in os.walk(d) for f in sorted(fn) if f.endswith(".java")]


def classes(root, top):
    return [os.path.join(dp, f) for dp, _, fn in os.walk(os.path.join(root, top)) for f in fn if f.endswith(".class")]


def compile_(k, d, w):
    """the glue's and native/mod's classes, as smali: w/own, w/mod"""
    release, bt, mode, api = MOD[k]
    src = java(os.path.join(d, "native", k)) + java(os.path.join(d, "native/mod")) + java(STUBS)
    if k == "aa":
        src += java(os.path.join(d, "native/ev"))
    keep = lambda cls, f: k not in ONLY or os.path.relpath(f, cls)[:-6].split("$")[0] in ONLY[k]
    for name, rel in (("glue", "8"), ("mod", release)):
        os.makedirs(w + "/" + name + "-cls")
        run("javac", "--release", rel, "-nowarn", "-Xlint:-options", "-cp", JAR, "-d", w + "/" + name + "-cls", *src)
    tops = sorted(t for t in os.listdir(w + "/mod-cls") if t not in ("epp", "com"))
    for name, d8, flags, top, out, bak in (
            ("glue", BT + "/d8", ["--release", "--min-api", "17"], ["epp"], "/own", ["-a", "17", "--debug-info", "false"]),
            ("mod", SDK + "/build-tools/" + bt + "/d8", [mode, "--min-api", api], tops, "/mod", [])):
        os.makedirs(w + "/" + name + "-dex")
        cls = w + "/" + name + "-cls"
        run(d8, *flags, "--lib", JAR, "--classpath", cls, "--output", w + "/" + name + "-dex", *[c for t in top for c in classes(cls, t) if keep(cls, c)])
        run("java", "-cp", CP + ":/usr/share/java/jcommander.jar", "org.jf.baksmali.Main", "d", *bak, "-o", w + out,
            w + "/" + name + "-dex/classes.dex")


def build(k):
    pkg, app, sites = PACKS[k]
    d = os.path.join(PK, pkg)
    print(pkg)
    with tempfile.TemporaryDirectory() as w:
        compile_(k, d, w)
        u = w + "/u"
        stock, patched = u + "/ref/stock/" + app + "_smali", u + "/ref/patched/" + app + "_smali"
        for t in (stock, patched):
            shutil.copytree(U + "/ref/stock/" + app + "_smali", t)
        for cls, key, call, where in sites:
            edit(os.path.join(patched, cls + ".smali"), key, call, where)
        for tree in (w + "/own", w + "/mod"):
            for dp, _, fn in os.walk(tree):
                for f in fn:
                    to = os.path.join(patched, os.path.relpath(os.path.join(dp, f), tree))
                    assert not os.path.exists(to), to
                    os.makedirs(os.path.dirname(to), exist_ok=True)
                    shutil.copy(os.path.join(dp, f), to)
        run("java", "-Xmx3g", "-cp", CP, "porter.Main", "pack", u, w + "/native", U + "/tgt/ev6_usa/system/app", app)
        run("java", "-Xmx3g", "-cp", CP, "porter.Main", "convert", w + "/native", w + "/files", app)
        for out in ("native", "files"):  # only this app's part: a package can have two
            to = os.path.join(d, out, "porter")
            for x in [os.path.join(dp, n) for dp, dn, fn in os.walk(to) for n in dn + fn if n.split(".")[0].split("_smali")[0] == app]:
                shutil.rmtree(x) if os.path.isdir(x) else os.remove(x) if os.path.exists(x) else None
            shutil.copytree(os.path.join(w, out), to, dirs_exist_ok=True)


if __name__ == "__main__":
    for k in sys.argv[1:] or list(PACKS):
        build(k)
