"""ultranames.py <recipe in> <recipe out>

Enhanced Phone Projection: cp-climate's native log lines (in its libCarPlayCore segment) say
"CarPlay Ultra:" instead of "cp-climate:". Each message is rewritten in place, no longer than it was
(the code points at the strings, so they can't move): "CarPlay Ultra" is 3 characters longer, so a
few words get shorter. Every printf conversion is kept, in order; anything else stops the build.
The Java side (hooks.jar) looks for "CarPlay Ultra" in these lines to copy them into its own log.
"""
import re
import sys

OLD, NEW = "cp-climate:", "CarPlay Ultra:"
# shortenings, tried in order until a message fits (meaning kept)
SHORTER = [
    ("experiment", "test"),
    (" (%d bytes)", " (%d B)"),
    ("(%d bytes, ", "(%d B, "),
    ("didn't parse", "invalid"),
    (" stream %d set up on port", " stream %d on port"),
    (" stream set up on port", " stream on port"),
    ("not set up: ", "failed: "),
    ("not opened (", "failed ("),
    (" reply has ", " reply: "),
    ("reply unchanged", "reply as is"),
    (" answered 200, %d bytes", ": 200, %d B"),
    (" answered 200", ": 200"),
    ("; LIVI's description instead", "; LIVI's instead"),
    ("instrument panel mode", "cluster panel mode"),
    ("answers to the phone", "answers to phone"),
    ("Ultra theme: ", "theme: "),
    ("answer not sent: ", "answer failed: "),
    ("video: answer failed", "video answer failed"),
    ("answers closed (%d sent, ", "answers closed (%d ok, "),
    ("video: answers closed", "video answers closed"),
]
CONV = re.compile(r"%[-+ #0]*\d*(?:\.\d+)?(?:hh|h|ll|l|z|j|t)?[diouxXeEfgGcsp%]")


def rewrite(old):
    new = old.replace(OLD, NEW, 1)
    for a, b in SHORTER:
        if len(new) <= len(old):
            break
        new = new.replace(a, b)
    if len(new) > len(old):
        raise SystemExit("doesn't fit (%d > %d): %s" % (len(new), len(old), old))
    if CONV.findall(new) != CONV.findall(old):
        raise SystemExit("conversions changed: %s -> %s" % (old, new))
    return new


def main():
    src, dst = sys.argv[1], sys.argv[2]
    text = open(src).read()
    m = re.search(r"^(segment \S+ )(\S+)$", text, re.M)
    seg = bytearray(bytes.fromhex(m.group(2)))
    n, i = 0, 0
    while True:
        i = seg.find(OLD.encode(), i)
        if i < 0:
            break
        s = i
        while s > 0 and 0x20 <= seg[s - 1] < 0x7F:
            s -= 1
        e = seg.find(b"\0", i)
        old = seg[s:e].decode()
        new = rewrite(old).encode()
        seg[s:e] = new + b"\0" * (e - s - len(new))  # NUL-padded to the old length
        n += 1
        i = e
    if n == 0:
        raise SystemExit("no cp-climate: messages found")
    out = text[:m.start(2)] + seg.hex() + text[m.end(2):]
    out = out.replace("\nid ", "\n# log messages say CarPlay Ultra (tools/ultranames.py)\nid ", 1)
    open(dst, "w").write(out)
    print("%s: %d messages renamed" % (dst, n))


if __name__ == "__main__":
    main()
