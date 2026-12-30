package com.nemesis.manager;

import java.util.List;

/** Host driver for FeedbackRule. Not packaged into the Manager APK. */
public class FeedbackLogicRun {
    private static int failed;
    private static final long NOW = 1790000000000L;

    public static void main(String[] args) {
        waitRule();
        storeRule();
        disabledBlocks();
        givenVersions();
        giveOnce();
        sentAndErase();
        dismissed();
        fields();
        roundTrip();
        corruptDecode();
        if (failed != 0) {
            System.err.println("FAIL: " + failed + " feedback logic checks");
            System.exit(1);
        }
        System.out.println("ALL FEEDBACK LOGIC TESTS PASSED");
    }

    private static void waitRule() {
        FeedbackRule.State s = new FeedbackRule.State();
        long at = NOW - FeedbackRule.WAIT_MS;
        check(s.eligible("a", "1.0", false, at, NOW), "eligible at 5 hours");
        check(!s.eligible("a", "1.0", false, at + 1, NOW), "not eligible under 5 hours");
        check(!s.eligible("a", "1.0", true, at, NOW), "damaged is not eligible");
        check(!s.eligible("a", "", false, at, NOW), "empty version is not eligible");
        check(!s.eligible("a", null, false, at, NOW), "null version is not eligible");
        check(!s.eligible("", "1.0", false, at, NOW), "empty id is not eligible");
        check(!s.eligible("a", "1.0", false, 0, NOW), "installedAt 0 is not eligible");
        check(!s.eligible("a", "1.0", false, at, at - 1), "future installedAt is not eligible");
        check(!s.eligible("a", "1.0", false, UpdateRule.CLOCK_SANE_MS - 1, NOW),
                "unsane installedAt is not eligible");
        check(!s.eligible("a", "1.0", false, at, UpdateRule.CLOCK_SANE_MS - 1),
                "unsane now is not eligible");
        check(s.eligible("a", "1.0", false, at, NOW + 1), "later now is still eligible");
    }

    private static void storeRule() {
        check(FeedbackRule.inStore("1.0.5", "1.0.5"), "the Store's version");
        check(FeedbackRule.inStore("1.0.4", "1.0.5"), "an earlier one of the Store");
        check(!FeedbackRule.inStore("1.0.10", "1.0.9"), "newer than the Store's: not published");
        check(!FeedbackRule.inStore("1.0.5", null) && !FeedbackRule.inStore("1.0.5", ""), "not in the Store");
    }

    private static void disabledBlocks() {
        FeedbackRule.State s = new FeedbackRule.State();
        s.enabled = false;
        long at = NOW - FeedbackRule.WAIT_MS;
        check(!s.canReview("a", "1.0"), "disabled cannot review");
        check(!s.eligible("a", "1.0", false, at, NOW), "disabled not eligible");
        check(s.give("a", "A", "1.0", FeedbackRule.UP, "", "", NOW) == null, "disabled gives nothing");
        check(s.pendingCount() == 0 && s.given.isEmpty(), "disabled stores nothing");
    }

    private static void givenVersions() {
        FeedbackRule.State s = new FeedbackRule.State();
        FeedbackRule.Item first = s.give("a", "A", "2.0", FeedbackRule.UP, "", "", NOW);
        check(first != null && "2.0".equals(s.given.get("a")), "give records reviewed version");
        check(!s.canReview("a", "2.0"), "same version blocked");
        check(!s.canReview("a", "1.9"), "older version blocked");
        check(s.canReview("a", "2.1"), "newer version allowed");
        long at = NOW - FeedbackRule.WAIT_MS;
        check(!s.eligible("a", "2.0", false, at, NOW), "same version not eligible");
        check(!s.eligible("a", "1.0", false, at, NOW), "older version not eligible");
        check(s.eligible("a", "2.1", false, at, NOW), "newer version eligible");
        check(s.canReview("b", "1.0"), "other package allowed");
    }

    private static void giveOnce() {
        FeedbackRule.State s = new FeedbackRule.State();
        FeedbackRule.Item first = s.give("a", "A", "2.0", FeedbackRule.UP, "", "", NOW);
        FeedbackRule.Item second = s.give("a", "A", "2.0", FeedbackRule.DOWN, "crashed", "  broke  ", NOW + 1);
        check(first != null && second == null, "same id+version refused once given");
        check(s.pendingCount() == 1 && s.pending.get(0) == first, "first pending item is unchanged");
        check(FeedbackRule.UP.equals(first.rating) && "".equals(first.reason) && "".equals(first.comment),
                "first rating and empty details kept");

        FeedbackRule.State s2 = new FeedbackRule.State();
        s2.given.put("b", "1.0");
        FeedbackRule.Item up = s2.give("b", "B", "2.0", FeedbackRule.UP, "", "", NOW);
        FeedbackRule.Item again = s2.give("b", "B", "2.0", FeedbackRule.UP, "", "", NOW + 1);
        check(up != null && again == null, "newer version accepted once");
        check(s2.pendingCount() == 1 && s2.pending.get(0) == up, "pending keeps the first item");
        check(s2.give("b", "B", "1.5", FeedbackRule.DOWN, "", "", NOW) == null, "older give rejected");
    }

    private static void sentAndErase() {
        FeedbackRule.State s = new FeedbackRule.State();
        FeedbackRule.Item a = s.give("a", "A", "1.0", FeedbackRule.DOWN, "crashed", "", NOW);
        FeedbackRule.Item b = s.give("b", "B", "1.0", FeedbackRule.DOWN, "", "", NOW);
        s.sent(a.key);
        check(s.pendingCount() == 1 && s.pending.get(0) == b, "sent removes only its key");
        check("1.0".equals(s.given.get("a")) && "1.0".equals(s.given.get("b")),
                "sent keeps reviewed versions");
        s.sent("missing");
        check(s.pendingCount() == 1, "unknown key changes nothing");
        s.erase();
        check(s.pendingCount() == 0 && s.given.isEmpty(), "erase clears pending and given");
        check(s.enabled, "erase keeps enabled");

        FeedbackRule.State off = new FeedbackRule.State();
        off.enabled = false;
        off.given.put("x", "1");
        off.erase();
        check(!off.enabled, "erase keeps disabled off");
    }

    /** The X of a package lasts until it is uninstalled, the X of the bar for good. */
    private static void dismissed() {
        FeedbackRule.State s = new FeedbackRule.State();
        long at = NOW - FeedbackRule.WAIT_MS;
        s.dismissed.add("a|%\n");
        s.barClosed = true;
        s = FeedbackRule.State.decode(s.encode());
        check(s.dismissed.size() == 1 && s.barClosed, "dismissals round trip");
        check(!s.eligible("a|%\n", "1.0", false, at, NOW), "dismissed is not eligible");
        check(!s.eligible("a|%\n", "2.0", false, at, NOW), "a newer version is not asked about either");
        check(s.eligible("b", "1.0", false, at, NOW), "other package still eligible");
        check(!s.installed(java.util.Arrays.asList("a|%\n", "b")), "still installed: nothing changes");
        check(!s.eligible("a|%\n", "1.0", false, at, NOW), "still dismissed while installed");
        check(s.installed(java.util.Arrays.asList("b")), "uninstalled: forgotten");
        check(s.eligible("a|%\n", "1.0", false, at, NOW), "asked about again after a reinstall");
        s.dismissed.add("b");
        s.erase();
        check(s.dismissed.isEmpty() && s.barClosed, "erase forgets the packages, and the bar stays closed");
        check(!FeedbackRule.State.decode("v1\nenabled=1\nd=\nd=%ZZ\n").barClosed
                && FeedbackRule.State.decode("v1\nd=\nd=%ZZ\n").dismissed.isEmpty(), "corrupt dismissals are dropped");
    }

    private static void fields() {
        FeedbackRule.State s = new FeedbackRule.State();
        FeedbackRule.Item badRating = s.give("a", "A", "1.0", "meh", "", "", NOW);
        check(badRating == null && s.pendingCount() == 0 && !s.given.containsKey("a"),
                "bad rating rejected");
        FeedbackRule.Item good = s.give("a", "A", "1.0", FeedbackRule.DOWN, "bogus", "  hi  ", NOW);
        check(good != null, "known details accepted");
        check("".equals(good.reason), "unknown reason dropped");
        check("hi".equals(good.comment), "comment trimmed");
        FeedbackRule.Item valid = s.give("b", "B", "1.0", FeedbackRule.DOWN, "hard_to_use", "", NOW);
        check("hard_to_use".equals(valid.reason), "known reason kept");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 300; i++) sb.append("\uD83D\uDE00");
        FeedbackRule.Item longComment = s.give("c", "C", "1.0", FeedbackRule.DOWN, "",
                " " + sb.toString() + " ", NOW);
        String c = longComment.comment;
        check(c.codePointCount(0, c.length()) == FeedbackRule.MAX_CUSTOM, "comment cut to 256 code points");
        check(c.length() == 2 * FeedbackRule.MAX_CUSTOM, "surrogate pairs are not split");
        check(FeedbackRule.REASONS.length == 4 && "not_working".equals(FeedbackRule.REASONS[0])
                && "unit_issues".equals(FeedbackRule.REASONS[3]), "predefined reasons");
    }

    private static void roundTrip() {
        FeedbackRule.State a = new FeedbackRule.State();
        String gid = "g|id%\t\n\r";
        String gver = "v|1%2\t\r\n";
        a.given.put(gid, gver);
        String pid = "p|id%";
        a.given.put(pid, "1.0");
        FeedbackRule.Item it = a.give(pid, "Name | 100%\n\t\uD83D\uDE00", "2.0|\u03B2%", FeedbackRule.DOWN,
                "unit_issues", " c | 50% \n\t\u4E2D\u6587\uD83D\uDE00 ", NOW);
        check(it != null, "special field item created");
        String text = a.encode();
        check(text.startsWith("v1\n") && !text.contains("\r") && text.endsWith("\n"), "versioned line format");
        FeedbackRule.State b = FeedbackRule.State.decode(text);
        check(b.enabled, "default enabled round trip");
        check(b.given.size() == 2, "given count round trip");
        check(gver.equals(b.given.get(gid)), "given id and version with specials round trip");
        check("2.0|\u03B2%".equals(b.given.get(pid)), "package given round trip");
        check(b.pendingCount() == 1, "pending count round trip");
        FeedbackRule.Item got = b.pending.get(0);
        check(it.key.equals(got.key), "key round trip");
        check(pid.equals(got.id), "id round trip");
        check("Name | 100%\n\t\uD83D\uDE00".equals(got.name), "name round trip");
        check("2.0|\u03B2%".equals(got.version), "version round trip");
        check(FeedbackRule.DOWN.equals(got.rating), "rating round trip");
        check("unit_issues".equals(got.reason), "reason round trip");
        check("c | 50% \n\t\u4E2D\u6587\uD83D\uDE00".equals(got.comment),
                "comment with pipe percent tab CR LF UTF-8 round trip");
        check(got.at == NOW, "time round trip");
        a.enabled = false;
        FeedbackRule.State off = FeedbackRule.State.decode(a.encode());
        check(!off.enabled, "disabled flag round trip");
        FeedbackRule.State empty = new FeedbackRule.State();
        FeedbackRule.State emptyBack = FeedbackRule.State.decode(empty.encode());
        check(emptyBack.enabled && emptyBack.given.isEmpty() && emptyBack.pendingCount() == 0,
                "empty state round trip");
    }

    private static void corruptDecode() {
        FeedbackRule.State fresh = FeedbackRule.State.decode(null);
        check(fresh.enabled && fresh.given.isEmpty() && fresh.pendingCount() == 0,
                "null decodes to fresh state");
        check(FeedbackRule.State.decode("").enabled, "empty decodes to fresh state");
        FeedbackRule.State garbage = FeedbackRule.State.decode("not a state\np=x\ty\n");
        check(garbage.enabled && garbage.given.isEmpty() && garbage.pendingCount() == 0,
                "unknown text decodes to fresh state");
        FeedbackRule.State unknown = FeedbackRule.State.decode("v2\nenabled=0\n");
        check(unknown.enabled && unknown.given.isEmpty() && unknown.pendingCount() == 0,
                "unknown version decodes to fresh state");

        StringBuilder sb = new StringBuilder("v1\nenabled=1\n");
        sb.append("g=bad\n");
        sb.append("g=\tmissing-id\n");
        sb.append("p=only\tthree\n");
        sb.append("p=bad%ZZ\tid\tname\t1.0\tup\tr\tc\t123\n");
        sb.append("p=k\tid\tname\t1.0\tsideways\tr\tc\t123\n");
        sb.append("p=k\tid\tname\t1.0\tup\tr\tc\tnotanumber\n");
        sb.append("p=k\tid\tname\t1.0\tup\tr\tc\t123\textra\n");
        sb.append("bogus line\n");
        sb.append("g=ok%7Cid\tok%25ver\n");
        sb.append("p=k%7C1\tp\tP\t1.0\tdown\tcrashed\tfine\t").append(NOW).append('\n');
        sb.append("g=late\tval\n");
        FeedbackRule.State parsed = FeedbackRule.State.decode(sb.toString());
        check(parsed.enabled, "corrupt lines keep enabled");
        check(parsed.given.size() == 2 && "ok%ver".equals(parsed.given.get("ok|id"))
                && "val".equals(parsed.given.get("late")), "valid given survives corrupt lines");
        check(parsed.pendingCount() == 1, "only the valid pending survives corrupt lines");
        FeedbackRule.Item got = parsed.pending.get(0);
        check("k|1".equals(got.key) && "p".equals(got.id) && "P".equals(got.name)
                && "1.0".equals(got.version) && FeedbackRule.DOWN.equals(got.rating)
                && "crashed".equals(got.reason) && "fine".equals(got.comment)
                && got.at == NOW, "valid pending line survives corrupt lines");
        FeedbackRule.State v1 = FeedbackRule.State.decode("v1\n");
        check(v1.enabled && v1.given.isEmpty() && v1.pendingCount() == 0, "v1 alone is a fresh state");
        FeedbackRule.State crlf = FeedbackRule.State.decode("v1\r\nenabled=0\r\n");
        check(!crlf.enabled, "CRLF lines decode");
    }

    private static void check(boolean cond, String msg) {
        if (cond) {
            System.out.println("OK: " + msg);
            return;
        }
        failed++;
        System.err.println("FAIL: " + msg);
    }
}
