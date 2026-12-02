"""addonhooks.py <stock dir> <out dir> <runtime smali dir> ev|ultra

An EPP add-on's hook calls (EPP's ADDONS.md), into a copy of the stock smali: only methods EPP leaves
stock, so the add-on's LivePatch step stacks on EPP's.

- ev: Iap2ServerApp, for EV Routing (egmp-carplay-ev-routing, switch ev_routing). EPP edits
  Iap2Service.onCreate and Iap2InitInformationMsg.checkSupportsFeatures, so their points come from the
  methods that run right after them: on_create's after hooks from the start of onBind / onStartCommand
  (once per service), check_supports_features' from the start of writeToParcel (onStartMain) and
  updateEaNativeScenario (initVariable).
- ultra: HKMC_DiPO, for CarPlay Ultra (cp-climate, switch carplay_ultra): CarPlayService onCreate and
  its session callbacks, none of which EPP edits.

The runtime classes (hmgapi.hook) go into the app. Each edit checks the method has the free registers
it needs and, for after calls, that the body never writes p0; it stops otherwise.
"""
import os
import re
import shutil
import sys

STOCK, PORTED, RUNTIME, WHICH = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]
MARK = "# EPP add-on hook"

BEFORE = "Lhmgapi/hook/Points;->before(Ljava/lang/String;Ljava/lang/Object;[Ljava/lang/Object;)V"
AFTER = "Lhmgapi/hook/Points;->after(Ljava/lang/String;Ljava/lang/Object;[Ljava/lang/Object;)V"
START = "Lhmgapi/hook/Runtime;->start(Landroid/content/Context;Ljava/lang/String;)V"
ONCE = "Lhmgapi/hook/Points;->afterOnce(Ljava/lang/String;Ljava/lang/Object;[Ljava/lang/Object;)V"

# opcodes whose first register is read, not written
READS_FIRST = re.compile(r"^(iput|sput|aput|if-|invoke|monitor-|fill-array-data|return|throw|filled-new-array|packed-switch|sparse-switch|check-cast)")


def path(app, cls, root):
    return os.path.join(root, app if root == PORTED else app + "_smali", cls + ".smali")


def load(app, cls):
    p = path(app, cls, PORTED)
    if not os.path.exists(p):
        os.makedirs(os.path.dirname(p), exist_ok=True)
        shutil.copy(path(app, cls, STOCK), p)
    return p


def params(sig, static):
    inner = re.match(r".*\((.*)\)", sig).group(1)
    n, i = (0 if static else 1), 0
    while i < len(inner):
        c = inner[i]
        if c in "JD":
            n += 2
        else:
            n += 1
        if c == "L":
            i = inner.index(";", i)
        elif c == "[":
            while inner[i] == "[":
                i += 1
            if inner[i] == "L":
                i = inner.index(";", i)
        i += 1
    return n


def method_span(lines, sig):
    for i, l in enumerate(lines):
        if l.startswith(".method ") and l.split()[-1] == sig:
            for j in range(i, len(lines)):
                if lines[j].startswith(".end method"):
                    return i, j
    raise SystemExit("no method " + sig)


def edit(app, cls, sig, need, entry, after_id=None):
    """entry: lines at the start; after_id: Points.after(id, this, null) before each return-void"""
    p = load(app, cls)
    lines = open(p).read().split("\n")
    a, b = method_span(lines, sig)
    head = lines[a]
    static = " static " in head + " "
    body = lines[a + 1:b]
    if any(MARK in l for l in body):
        raise SystemExit("%s %s: already has an add-on hook" % (cls, sig))
    regs = [l for l in body if l.strip().startswith((".registers", ".locals"))][0].split()
    n = int(regs[1])
    pc = params(sig, static)
    locals_ = n - pc if regs[0] == ".registers" else n
    total = n if regs[0] == ".registers" else n + pc
    # p registers in the call itself when they're v0-v15 (35c), else copied to v1 first
    make = entry if callable(entry) else None
    direct = total <= 16
    if make:
        entry = make(direct)
        need = max(need, 2 if direct else 3)
    if locals_ < need:
        # the hook runs before the body uses any local: more locals are free (p registers move with them)
        grow = need - locals_
        for i, l in enumerate(body):
            if l.strip().startswith((".locals", ".registers")):
                body[i] = l.replace("%s %d" % (regs[0], n), "%s %d" % (regs[0], n + grow))
                break
        n += grow
        locals_ += grow
        total += grow
        direct = total <= 16
        if make:
            entry = make(direct)
            need = max(need, 2 if direct else 3)
            if locals_ < need:
                raise SystemExit("%s %s: %d free registers, the hook needs %d" % (cls, sig, locals_, need))
        print("  %s %s: %s %d (was %d)" % (cls, sig, regs[0], n, n - grow))
    if locals_ < need:
        raise SystemExit("%s %s: %d free registers, the hook needs %d" % (cls, sig, locals_, need))
    if after_id:
        for l in body:
            t = l.strip()
            m = re.match(r"^(\S+)\s+p0\b", t)
            if m and not READS_FIRST.match(m.group(1)):
                raise SystemExit("%s %s: the body writes p0 (%s): no after call" % (cls, sig, t))
    # entry: before the first label or instruction
    k = 0
    while k < len(body):
        t = body[k].strip()
        if t.startswith(".param"):
            nxt = k + 1
            while nxt < len(body) and not body[nxt].strip():
                nxt += 1
            if nxt < len(body) and body[nxt].strip().startswith(".annotation"):
                while not body[k].strip().startswith(".end param"):
                    k += 1
            k += 1
            continue
        if t.startswith(".annotation"):
            while not body[k].strip().startswith(".end annotation"):
                k += 1
            k += 1
            continue
        if not t or t.startswith(("#", ".registers", ".locals", ".prologue", ".line", ".end param")):
            k += 1
            continue
        break
    out = body[:k] + ["    " + MARK] + ["    " + x for x in entry] + [""] + body[k:]
    if after_id:
        res = []
        for l in out:
            if l.strip() == "return-void":
                if direct:
                    res += ["    " + MARK + " (after)", "    const-string v0, \"%s\"" % after_id,
                            "    const/4 v1, 0x0", "    invoke-static {v0, p0, v1}, " + AFTER]
                else:
                    res += ["    " + MARK + " (after)", "    const-string v0, \"%s\"" % after_id,
                            "    move-object/from16 v1, p0", "    const/4 v2, 0x0",
                            "    invoke-static {v0, v1, v2}, " + AFTER]
            res.append(l)
        out = res
    lines[a + 1:b] = out
    open(p, "w").write("\n".join(lines))
    print("ok %s/%s %s" % (app, cls, sig))


def before(pid, args, extra=()):
    """Points.before(pid, this, args): args = [] or ['I'] (p1); extra lines go first. Returns a
    function of direct (p0/p1 usable in the call as they are)."""
    def make(direct):
        out = list(extra)
        if direct:
            if not args:
                return out + ["const-string v0, \"%s\"" % pid, "const/4 v1, 0x0", "invoke-static {v0, p0, v1}, " + BEFORE]
            return out + ["invoke-static {p1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;", "move-result-object v0",
                          "filled-new-array {v0}, [Ljava/lang/Object;", "move-result-object v1",
                          "const-string v0, \"%s\"" % pid, "invoke-static {v0, p0, v1}, " + BEFORE]
        if not args:
            return out + ["const-string v0, \"%s\"" % pid, "move-object/from16 v1, p0", "const/4 v2, 0x0",
                          "invoke-static {v0, v1, v2}, " + BEFORE]
        return out + ["move/from16 v1, p1", "invoke-static {v1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;",
                      "move-result-object v1", "filled-new-array {v1}, [Ljava/lang/Object;", "move-result-object v2",
                      "const-string v0, \"%s\"" % pid, "move-object/from16 v1, p0", "invoke-static {v0, v1, v2}, " + BEFORE]
    return make


def start(spec):
    """Runtime.start(this, "<mod id>:<switch key>")"""
    return ["move-object/from16 v0, p0", "const-string v1, \"%s\"" % spec, "invoke-static {v0, v1}, " + START]


def after_now(pid, once=False):
    """Points.after(pid, this, null) (or afterOnce) at the start of another method"""
    call = ONCE if once else AFTER
    def make(direct):
        if direct:
            return ["const-string v0, \"%s\"" % pid, "const/4 v1, 0x0", "invoke-static {v0, p0, v1}, " + call]
        return ["const-string v0, \"%s\"" % pid, "move-object/from16 v1, p0", "const/4 v2, 0x0", "invoke-static {v0, v1, v2}, " + call]
    return make


def runtime(app, gate_only=False):
    for dp, _, fs in os.walk(RUNTIME):
        for f in fs:
            rel = os.path.relpath(os.path.join(dp, f), RUNTIME)
            if gate_only and not rel.startswith("epp/"):
                continue
            to = os.path.join(PORTED, app, rel)
            os.makedirs(os.path.dirname(to), exist_ok=True)
            shutil.copy(os.path.join(dp, f), to)
    print("ok %s: runtime classes%s" % (app, " (gate)" if gate_only else ""))


if WHICH == "ev":
    I2 = "Iap2ServerApp"
    SVC = "com/tcc/iap2server/Iap2Service"
    INIT = "com/tcc/iap2server/Iap2InitInformationMsg"
    edit(I2, "com/tcc/iap2server/Iap2SvcManager", "onCreate()V", 2, start("egmp-carplay-ev-routing:ev_routing"))
    edit(I2, SVC, "onBind(Landroid/content/Intent;)Landroid/os/IBinder;", 2, after_now("iap2.service.on_create", True))
    edit(I2, SVC, "onStartCommand(Landroid/content/Intent;II)I", 2, after_now("iap2.service.on_create", True))
    edit(I2, SVC, "onDestroy()V", 2, before("iap2.service.on_destroy", []), "iap2.service.on_destroy")
    edit(I2, SVC, "receiveConnect(I)V", 2, before("iap2.service.receive_connect", ["I"]), "iap2.service.receive_connect")
    edit(I2, SVC, "receiveDisconnect(I)V", 2, before("iap2.service.receive_disconnect", ["I"]), "iap2.service.receive_disconnect")
    edit(I2, INIT, "writeToParcel(Landroid/os/Parcel;I)V", 2, after_now("iap2.init_info.check_supports_features"))
    edit(I2, INIT, "updateEaNativeScenario()V", 2, after_now("iap2.init_info.check_supports_features"))
    runtime(I2)
elif WHICH == "ultra":
    DP = "HKMC_DiPO"
    CPS = "com/daudio/app/dipo/telechips/CarPlayService"
    edit(DP, CPS, "onCreate()V", 2, start("cp-climate:carplay_ultra"))
    edit(DP, CPS, "onSessionStarted(I)V", 2, before("dipo.carplay.session_started", ["I"]), "dipo.carplay.session_started")
    edit(DP, CPS, "onSessionFinalized(I)V", 2, before("dipo.carplay.session_finalized", ["I"]), "dipo.carplay.session_finalized")
    runtime(DP)
else:
    raise SystemExit("ev or ultra")
