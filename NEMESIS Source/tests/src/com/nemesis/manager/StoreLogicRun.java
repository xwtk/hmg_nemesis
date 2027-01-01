package com.nemesis.manager;

import java.util.ArrayList;
import java.util.List;

/** Host driver for UpdateRule, StoreList, DepPlan, Space, ShotRule and DownloadRule. Not packaged into the Manager APK. */
public class StoreLogicRun {
    private static int failed;
    private static final long DAY = UpdateRule.PERIOD_MS;
    private static final long NOW = 1790000000000L;

    public static void main(String[] args) {
        versions();
        newYear();
        dueWithGoodClock();
        dueWithBadClock();
        listParsing();
        nativeParsing();
        unsafePathsDropped();
        wrongTypeGivesNothing();
        compatNames();
        searchMatchesNameAndDescription();
        defaultFilterHidesPartialAndNone();
        sorting();
        portalSections();
        dateSortsToTheSecond();
        reasonsAndInstalled();
        updatesPicksNewest();
        depPlanOrder();
        downloads();
        wholeCatalogState();
        installedNames();
        space();
        screenshots();
        if (failed != 0) {
            System.err.println("FAIL: " + failed + " store logic checks");
            System.exit(1);
        }
        System.out.println("ALL STORE LOGIC TESTS PASSED");
    }

    private static void screenshots() {
        check(ShotRule.shown(true, false), "a page from the Store has the screenshots");
        check(!ShotRule.shown(false, false), "a page from My Packages, Services or Storage does not");
        check(!ShotRule.shown(false, true) && !ShotRule.shown(true, true), "nor one of a package on a USB drive");
        check(ShotRule.divide(1920, 720, true) == 1 && ShotRule.divide(1280, 720, true) == 1 && ShotRule.divide(960, 360, true) == 1, "whole at the size of a screen");
        check(ShotRule.divide(1922, 720, true) == 2 && ShotRule.divide(1280, 1500, true) == 4, "a larger one is read smaller");
        check(ShotRule.divide(640, 240, false) == 1 && ShotRule.divide(960, 360, false) == 1, "a small one whole");
        check(ShotRule.divide(1920, 720, false) == 2 && ShotRule.divide(1280, 720, false) == 2, "a large one in its place is read smaller");
        check(ShotRule.MOST * 960 * 360 * 2 <= ShotRule.SMALL_BYTES, "all small ones of a page fit in memory at once");
        check(3 * 1920 * 720 * 2 <= ShotRule.LARGE_BYTES, "three large ones fit in memory at once");
        check(ShotRule.ahead(0, 1, 5) == 1 && ShotRule.ahead(3, -1, 5) == 2, "the next one the way they go is loaded early");
        check(ShotRule.ahead(4, 1, 5) == 3 && ShotRule.ahead(0, -1, 5) == 1, "at an end the one beside it");
        check(ShotRule.ahead(0, 1, 1) == -1, "nothing with a single one");
        try {
            check(ShotRule.read(new java.io.ByteArrayInputStream(new byte[20000]), 20000).length == 20000, "a file up to the limit");
        } catch (java.io.IOException e) {
            check(false, "a file up to the limit");
        }
        try {
            ShotRule.read(new java.io.ByteArrayInputStream(new byte[20001]), 20000);
            check(false, "one over the limit is given up");
        } catch (java.io.IOException e) {
            check(true, "one over the limit is given up");
        }
    }

    private static void newYear() {
        check(UpdateRule.newYear(2027, 0, 1, 0), "due on January 1");
        check(!UpdateRule.newYear(2027, 0, 1, 2027), "not again once answered");
        check(UpdateRule.newYear(2028, 0, 1, 2027), "due again the next year");
        check(!UpdateRule.newYear(2027, 0, 2, 0) && !UpdateRule.newYear(2027, 1, 1, 0)
                && !UpdateRule.newYear(2026, 11, 31, 0), "on that day only");
        check(!UpdateRule.newYear(2015, 0, 1, 0), "not by the unit's clock without real time");
        check("1.18".equals(UpdateRule.shown("1.18.0")) && "1.18".equals(UpdateRule.shown("1.18")), "1.18.0 reads 1.18");
        check("1.18.1".equals(UpdateRule.shown("1.18.1")) && "1.18.10".equals(UpdateRule.shown("1.18.10"))
                && "2.0".equals(UpdateRule.shown("2.0")) && UpdateRule.shown(null) == null, "other versions as they are");
    }

    private static void versions() {
        check(StoreList.isLegacy("1.0") && !StoreList.isLegacy("1.1") && !StoreList.isLegacy(""), "legacy descriptor");
        StoreList.Entry old = new StoreList.Entry();
        old.compat = StoreList.FULL;
        old.legacy = true;
        check(StoreList.shade(old) == StoreList.PARTIAL, "legacy is never green");
        check(StoreList.hiddenCount(java.util.Collections.singletonList(old)) == 0, "legacy stays listed");
        old.compat = StoreList.NONE;
        check(StoreList.shade(old) == StoreList.NONE, "legacy keeps red");
        check(StoreList.shade(StoreList.FULL, true) == StoreList.PARTIAL && StoreList.shade(StoreList.FULL, false) == StoreList.FULL,
                "the same without a row");
        check(UpdateRule.networkAllowed(false, 1, null), "Wi-Fi by default");
        check(UpdateRule.networkAllowed(false, 7, "bnep0"), "Bluetooth hotspot by default");
        check(UpdateRule.networkAllowed(false, 9, "usb0"), "USB hotspot by default");
        check(UpdateRule.networkAllowed(false, -1, "rndis0"), "USB tether with no active type");
        check(UpdateRule.networkAllowed(false, 0, "usb0"), "USB hotspot reported as mobile");
        check(UpdateRule.networkAllowed(false, 0, "eth0"), "USB Ethernet hotspot reported as mobile");
        check(UpdateRule.networkAllowed(false, 5, "wlan0"), "the route decides, not hipri");
        check(!UpdateRule.networkAllowed(false, 1, "rmnet0"), "SIM route is off even with Wi-Fi active");
        check(!UpdateRule.networkAllowed(false, -1, "rmnet0"), "SIM interface is off");
        check(!UpdateRule.networkAllowed(false, 0, "odd0"), "unknown name on mobile is off");
        check(UpdateRule.networkAllowed(false, 1, "odd0"), "unknown name on Wi-Fi is on");
        check(!UpdateRule.networkAllowed(false, -1, null), "no route is off");
        check(UpdateRule.networkAllowed(true, 0, "rmnet0"), "Use built-in modem allows the SIM");
        String routes = "Iface\tDestination\tGateway\nwlan0\t0001A8C0\t00000000\nrmnet0\t00000000\t0101A8C0\n";
        check("rmnet0".equals(UpdateRule.defaultRouteIface(routes)), "default route interface");
        check(UpdateRule.defaultRouteIface("Iface\tDestination\nwlan0\t0001A8C0\n") == null, "no default route");
        String metrics = "rmnet0\t00000000\t01\t0003\t0\t0\t100\t00000000\nusb0\t00000000\t01\t0003\t0\t0\t5\t00000000\n";
        check("usb0".equals(UpdateRule.defaultRouteIface(metrics)), "lowest metric default route");
        check(UpdateRule.specMatch("any", "") && UpdateRule.specMatch("", null), "any spec");
        check(UpdateRule.specMatch(">=1.2", "1.10") && !UpdateRule.specMatch(">=1.2", "1.1"), "at least");
        check(UpdateRule.specMatch("<=2.0", "2") && !UpdateRule.specMatch("<=2.0", "2.1"), "at most");
        check(UpdateRule.specMatch("1.0-2.0", "1.5") && !UpdateRule.specMatch("1.0-2.0", "2.1"), "range");
        check(UpdateRule.specMatch("1.0", "1.0.0") && !UpdateRule.specMatch("1.0", ""), "exact");
        check(UpdateRule.compare("1.16.1", "1.16") > 0, "1.16.1 is newer than 1.16");
        check(UpdateRule.compare("1.16", "1.15") > 0, "1.16 is newer than 1.15");
        check(UpdateRule.compare("1.9", "1.10") < 0, "numeric, not text");
        check(UpdateRule.compare("1.16", "1.16.0") == 0, "missing part is zero");
        check(UpdateRule.compare(null, "") == 0, "null and empty are equal");
    }

    private static void dueWithGoodClock() {
        check(UpdateRule.due(NOW, 0, 5, 0), "never checked is due");
        check(!UpdateRule.due(NOW, NOW - DAY + 1, 5, 0), "under a day is not due");
        check(UpdateRule.due(NOW, NOW - DAY, 5, 0), "exactly a day is due");
        check(UpdateRule.due(NOW, NOW + 1000, 5, 0), "last check in the future is due");
    }

    private static void dueWithBadClock() {
        long bad = UpdateRule.CLOCK_SANE_MS - 1;
        check(!UpdateRule.clockSane(bad), "2015 clock is not sane");
        check(UpdateRule.due(bad, NOW, 100, 0), "no elapsed mark is due");
        check(!UpdateRule.due(bad, NOW, 100 + DAY - 1, 100), "elapsed under a day is not due");
        check(UpdateRule.due(bad, NOW, 100 + DAY, 100), "elapsed of a day is due");
        check(UpdateRule.due(bad, NOW, 50, 100), "elapsed went back: new boot, due");
    }

    private static final String LIST = "[nemesis]\ntype=list\n"
            + "[package.0]\npath=a/one.zip\nname=\"One\"\nshort-desc=first thing\npublished=2026-01-02\n"
            + "[package.1]\npath=two.zip\nname=Two\npublished=2026-03-01 # note\n"
            + "[package.2]\npath=three.zip\n";

    private static void listParsing() {
        List<StoreList.Entry> l = StoreList.parseList(LIST);
        check(l.size() == 3, "three rows");
        check("a/one.zip".equals(l.get(0).path), "path kept");
        check("One".equals(l.get(0).name), "quotes removed");
        check("2026-03-01".equals(l.get(1).published), "comment removed");
        check("three.zip".equals(l.get(2).name), "name falls back to the path");
    }

    private static void nativeParsing() {
        java.util.Map<String, java.util.Map<String, String>> m = StoreList.parseNative(
                "\uFEFF[app.0]\ncomponent=a.b/.Main\ncomponent=a.b/.Other\n[service.0]\nname=watch\n"
                + "[nemesis]\nlong-desc=\"one\n[app.1]\nkind=sh\"\nnote=x # y\nq=\"say \\\"hi\\\" \\\\\" tail\nlone\n=v\n"
                + "[service.0]\nkind=instance\nname=other\n[app.0]\nkind=sh\n");
        check(m != null && "a.b/.Main".equals(m.get("app.0").get("component")), "a key's first value counts");
        check("watch".equals(m.get("service.0").get("name")) && "instance".equals(m.get("service.0").get("kind")),
                "a section given again adds to the first");
        check("sh".equals(m.get("app.0").get("kind")), "a repeated app section keeps both halves");
        check(m.get("app.1") == null && "one\n[app.1]\nkind=sh".equals(m.get("nemesis").get("long-desc")),
                "a quoted value runs across lines");
        check("x # y".equals(m.get("nemesis").get("note")) && "say \"hi\" \\".equals(m.get("nemesis").get("q")),
                "\" #\" stays in a value, escapes in quotes");
        check(m.get("nemesis").size() == 3, "a line without a key is skipped");
        check(StoreList.parseNative("[app.0]\nkind=\"open\n") == null, "an unterminated quote is refused");
    }

    private static void unsafePathsDropped() {
        check(!StoreList.relOk("/etc/passwd"), "absolute path refused");
        check(!StoreList.relOk("a/../../b.zip"), "dot-dot refused");
        check(!StoreList.relOk(""), "empty refused");
        check(StoreList.relOk("a/b.zip"), "relative accepted");
        List<StoreList.Entry> l = StoreList.parseList("[nemesis]\ntype=list\n"
                + "[package.0]\npath=../x.zip\n[package.1]\npath=ok.zip\n");
        check(l.size() == 1 && "ok.zip".equals(l.get(0).path), "bad path dropped, next row kept");
    }

    private static void wrongTypeGivesNothing() {
        check(StoreList.parseList("[nemesis]\ntype=tool\n[package.0]\npath=x.zip\n").isEmpty(),
                "not a list");
        check(StoreList.parseList(null).isEmpty(), "null text");
    }

    private static void compatNames() {
        check(StoreList.compatOf("full") == StoreList.FULL, "full");
        check(StoreList.compatOf("partial") == StoreList.PARTIAL, "partial");
        check(StoreList.compatOf("incompatible") == StoreList.NONE, "incompatible");
        check(StoreList.compatOf(null) == StoreList.UNKNOWN, "missing is unknown");
    }

    private static StoreList.Entry row(String name, String date, int compat) {
        StoreList.Entry e = new StoreList.Entry();
        e.name = name;
        e.published = date;
        e.compat = compat;
        return e;
    }

    private static void dateSortsToTheSecond() {
        java.util.ArrayList<StoreList.Entry> all = new java.util.ArrayList<StoreList.Entry>();
        all.add(row("A", "2026-11-01 10:00:05", StoreList.FULL));
        all.add(row("B", "2026-11-01 10:00:09", StoreList.FULL));
        all.add(row("C", "2026-11-01", StoreList.FULL));
        java.util.List<StoreList.Entry> l = StoreList.view(all, "", true, StoreList.NEWEST);
        check("B".equals(l.get(0).name) && "A".equals(l.get(1).name) && "C".equals(l.get(2).name), "date sorts to the second, newest first");
    }

    private static void searchMatchesNameAndDescription() {
        StoreList.Entry e = row("Maps", "", StoreList.FULL);
        e.shortDesc = "Navigation helper";
        check(StoreList.matches(e, "MAP"), "name, any case");
        check(StoreList.matches(e, "navig"), "description");
        check(!StoreList.matches(e, "radio"), "no match");
        check(StoreList.matches(e, "  "), "blank matches all");
        e.id = "nav.maps";
        check(StoreList.matches(e, "NAV.M"), "package id");
        StoreList.Entry u = row("U", "", StoreList.FULL);
        u.isInstalled = true;
        u.installed = "1.0.6";
        u.version = "1.0.7";
        check(StoreList.isUpdate(u), "newer than installed is an update");
        u.locked = true;
        check(!StoreList.isUpdate(u), "locked is not");
        u.locked = false;
        u.version = "1.0.6";
        check(!StoreList.isUpdate(u), "same version is not");
        u.isInstalled = false;
        u.version = "1.0.7";
        check(!StoreList.isUpdate(u), "not installed is not");
    }

    private static List<StoreList.Entry> sample() {
        List<StoreList.Entry> all = new ArrayList<StoreList.Entry>();
        all.add(row("Beta", "2026-02-01", StoreList.FULL));
        all.add(row("alpha", "2026-03-01", StoreList.UNKNOWN));
        all.add(row("Gamma", "2026-01-01", StoreList.PARTIAL));
        all.add(row("Delta", "2026-04-01", StoreList.NONE));
        return all;
    }

    private static void defaultFilterHidesPartialAndNone() {
        List<StoreList.Entry> all = sample();
        check(StoreList.hiddenCount(all) == 2, "two hidden");
        check(StoreList.view(all, "", false, StoreList.NEWEST).size() == 2, "default shows two");
        check(StoreList.view(all, "", true, StoreList.NEWEST).size() == 4, "show all shows four");
    }

    private static void sorting() {
        List<StoreList.Entry> all = sample();
        List<StoreList.Entry> v = StoreList.view(all, "", true, StoreList.NEWEST);
        check("Delta".equals(v.get(0).name), "date descending: newest first");
        v = StoreList.view(all, "", true, StoreList.OLDEST);
        check("Gamma".equals(v.get(0).name), "date ascending: oldest first");
        v = StoreList.view(all, "", true, StoreList.AZ);
        check("alpha".equals(v.get(0).name), "name ascending ignores case");
        v = StoreList.view(all, "", true, StoreList.ZA);
        check("Gamma".equals(v.get(0).name), "name descending");
        long[] n = {1, 999, 1000, 1099, 1100, 1999, 15249, 100000, 999999, 1000000, 2390000};
        String[] says = {"1", "999", "1k", "1k", "1.1k", "1.9k", "15.2k", "100k", "999.9k", "1M", "2.3M"};
        for (int i = 0; i < n.length; i++) check(says[i].equals(StoreList.count(n[i])), n[i] + " downloads in short");
        check(!StoreList.counted(all), "no counts: nothing to sort by");
        v = StoreList.view(all, "", true, StoreList.NEWEST);
        String newest = names(v);
        check(newest.equals(names(StoreList.view(all, "", true, StoreList.MOST))), "as many each: the newest first");
        v.get(1).downloads = 5000000000L;
        v.get(2).downloads = 7;
        check(StoreList.counted(all), "counts");
        String second = v.get(1).name, third = v.get(2).name, first = v.get(0).name;
        check(names(StoreList.view(all, "", true, StoreList.MOST)).startsWith(second + " " + third + " " + first), "most downloads, then the newest");
        check(names(StoreList.view(all, "", true, StoreList.FEWEST)).endsWith(third + " " + second), "fewest downloads");
    }

    private static String names(List<StoreList.Entry> rows) {
        StringBuilder sb = new StringBuilder();
        for (StoreList.Entry e : rows) sb.append(sb.length() > 0 ? " " : "").append(e.name);
        return sb.toString();
    }

    private static void portalSections() {
        List<StoreList.Entry> all = sample();
        for (int i = 1; i < 31; i++) all.add(row("n" + i, "2026-05-01", StoreList.FULL));
        for (StoreList.Entry e : all) e.id = e.name;
        all.get(5).locked = true; // n2
        StoreList.Section s = new StoreList.Section();
        s.packages.addAll(java.util.Arrays.asList("n3", "gone", "Delta", "n2", "Beta", "n1", "alpha"));
        s.count = 3;
        s.view = "list";
        check("n3 Beta n1".equals(names(StoreList.of(s, all))),
                "a section: its own order, filled up past what is gone, locked or not for this unit");
        s.count = 0;
        check(StoreList.of(s, all).isEmpty(), "a section that shows none");
        s.count = 30;
        for (int i = 4; i < 31; i++) s.packages.add("n" + i);
        check(StoreList.of(s, all).size() == 30, "rows: as many as the section says");
        s.view = "something new";
        check(!s.rows() && StoreList.of(s, all).size() == 20, "a look not known here is cards, and those have a limit");
        check(StoreList.first(0) == 0 && StoreList.first(4) == 4 && StoreList.first(5) == 5, "a short section shows all its rows");
        check(StoreList.first(6) == 4 && StoreList.first(11) == 4, "a longer one its first four, and Show More");
    }

    private static void reasonsAndInstalled() {
        String out = "compat=partial\ndep-missing a\nos=any\nos X not in Y\nmodel m not in n\n";
        check("Made for software Y. This unit runs X.\nMade for n. This car is m.".equals(StoreList.reasons(out)), "readable reasons only");
        check("Software odd".equals(StoreList.reasons("os odd\n")), "an unknown reason wording stays as it came");
        check("".equals(StoreList.reasons(null)), "no reasons");
        check("It needs a newer version of NEMESIS.".equals(StoreList.reasons(
                "compat=incompatible\nPackage \"Soft Horn\" requires newer version of NEMESIS.\n")), "too new for this NEMESIS");
        check("changelog is over 64 characters".equals(StoreList.invalid("invalid package metadata: changelog is over 64 characters")),
                "what is wrong in a zip's NEMESIS.data");
        check(StoreList.invalid("invalid package metadata: no NEMESIS.data") == null
                && StoreList.invalid("missing zip or package: /storage/usb0/a.zip") == null && StoreList.invalid(null) == null,
                "a zip that is missing or no package has nothing wrong in it");
    }

    private static StoreList.Entry update(String id, String have, String ver, String zip) {
        StoreList.Entry e = row(id, "", StoreList.FULL);
        e.id = id;
        e.isInstalled = true;
        e.installed = have;
        e.version = ver;
        e.localZip = zip;
        return e;
    }

    private static void updatesPicksNewest() {
        List<StoreList.Entry> all = new ArrayList<StoreList.Entry>();
        // Several versions on one USB drive, one of them older than the installed one
        all.add(update("a", "1.0", "1.1", "/usb/a.zip"));
        all.add(update("a", "1.0", "1.1", "/usb/copy.zip"));
        all.add(update("a", "1.0", "0.9", "/usb/back.zip"));
        all.add(update("b", "1.0", "2.0", "/usb/b.zip"));
        all.add(update("b", "1.0", "3.0", "/usb/b3.zip"));
        all.add(update("same", "1.0", "1.0", ""));
        all.add(update("older", "2.0", "1.0", ""));
        StoreList.Entry locked = update("locked", "1.0", "2.0", "");
        locked.locked = true;
        all.add(locked);
        StoreList.Entry red = update("red", "1.0", "2.0", "");
        red.compat = StoreList.NONE;
        all.add(red);
        StoreList.Entry fresh = update("fresh", "", "2.0", "");
        fresh.isInstalled = false;
        all.add(fresh);
        List<StoreList.Entry> u = StoreList.updates(all);
        check(u.size() == 2, "only real updates");
        check(StoreList.sameFile("/mnt/media_rw/usb0/a.zip", "/storage/usb0/a.zip"), "one file at both places of a drive");
        check(!StoreList.sameFile("/mnt/media_rw/usb0/a.zip", "/storage/usb0/b.zip"), "another file on it");
        check(!StoreList.sameFile("/data/a.zip", "/storage/usb0/a.zip"), "a file that is not on it");
        java.util.Set<String> busy = new java.util.HashSet<String>();
        check(StoreList.fresh(all, busy) == 1, "one package on the drive is not installed");
        all.add(fresh);
        check(StoreList.fresh(all, busy) == 1, "two copies of it count once");
        StoreList.Entry unread = update("unread", "", "", "");
        unread.isInstalled = false;
        unread.compat = StoreList.UNKNOWN;
        all.add(unread);
        StoreList.Entry other = update("other", "", "1.0", "");
        other.isInstalled = false;
        other.compat = StoreList.NONE;
        all.add(other);
        check(StoreList.fresh(all, busy) == 1, "not a damaged one, nor one for another unit");
        busy.add("fresh");
        check(StoreList.fresh(all, busy) == 0, "not one on its way in");
        check("/usb/a.zip".equals(u.get(0).localZip), "the first of two alike");
        check("3.0".equals(u.get(1).version), "newest wins");
        // The Store's marker uses the same rule, so it cannot show what Package Manager leaves out.
        check(!StoreList.isUpdate(red) && !StoreList.isUpdate(locked) && StoreList.isUpdate(u.get(1)),
                "Store marker matches Package Manager");
        // Several versions of one package on a USB drive: the Store's own one is found under the newest.
        List<StoreList.Entry> stick = new ArrayList<StoreList.Entry>();
        stick.add(update("a", "1.0", "3.0", "/usb/a3.zip"));
        stick.add(update("a", "1.0", "2.0", "/usb/a2.zip"));
        stick.add(update("b", "2.0", "2.0", "/usb/b2.zip"));
        StoreList.Entry not = update("c", "1.0", "2.0", "/usb/c2.zip");
        not.compat = StoreList.NONE;
        stick.add(not);
        StoreList.Entry same = StoreList.sameUpdate(stick, "a", "2.0");
        check(same != null && "/usb/a2.zip".equals(same.localZip), "the same version, with a newer one beside it");
        check(StoreList.sameUpdate(stick, "a", "2.5") == null, "only the very same version");
        check(StoreList.sameUpdate(stick, "b", "2.0") == null, "not one that is installed by now");
        check(StoreList.sameUpdate(stick, "c", "2.0") == null, "not one for another unit");
    }

    private static StoreList.Entry dep(String id, String ver, String depends) {
        StoreList.Entry e = new StoreList.Entry();
        e.id = id;
        e.version = ver;
        e.depends = depends;
        return e;
    }

    private static void depPlanOrder() {
        final java.util.Map<String, String> have = new java.util.HashMap<String, String>();
        have.put("old", "1.0");
        have.put("ok", "2.0");
        have.put("bad", "1.5");
        final java.util.Map<String, StoreList.Entry> store = new java.util.HashMap<String, StoreList.Entry>();
        store.put("a", dep("a", "1.0", "b, self"));
        store.put("b", dep("b", "1.0", "a"));
        store.put("old", dep("old", "2.0", ""));
        DepPlan.Source s = new DepPlan.Source() {
            public String installed(String id) {
                return have.get(id);
            }

            public StoreList.Entry find(String id, String spec) {
                StoreList.Entry e = store.get(id);
                return e != null && UpdateRule.specMatch(spec, e.version) ? e : null;
            }
        };
        DepPlan p = DepPlan.of("self", "a, ok@>=1, old@>=2", s);
        check(p.steps.size() == 3 && p.missing.isEmpty(), "a, b and old are steps; no loop");
        check("b".equals(p.steps.get(0).id) && "a".equals(p.steps.get(1).id), "dependencies first");
        p = DepPlan.of("self", "none, nine@>=9, ok@>=9, old@>=9", s);
        check(p.steps.isEmpty() && p.missing.size() == 4, "nothing in any Store");
        check("none".equals(p.missing.get(0)), "missing, any version");
        check("nine (need >=9)".equals(p.missing.get(1)), "missing, needs a version");
        check("ok (have 2.0, need >=9)".equals(p.missing.get(2)), "installed too old");
        p = DepPlan.of("self", "!ok, !bad@>=2, !absent, !old@<=1.0", s);
        check(p.steps.isEmpty() && p.missing.isEmpty(), "! items are not dependencies");
        check(p.conflicts.size() == 2 && p.conflicts.contains("ok") && p.conflicts.contains("old"), "installed conflicts only");
        List<String> u = DepPlan.unmet("noise\ndep-missing a\ndep-version b have 1.0 need >=2\ndep-version c have unknown need 1\n");
        check(u.size() == 3 && "a".equals(u.get(0)) && "b (have 1.0, need >=2)".equals(u.get(1))
                && "c (have no version, need 1)".equals(u.get(2)), "native dep lines");
        List<String> x = DepPlan.excluding("noise\nconflict a|A one\nconflict b|B\nconflict c|\n", java.util.Collections.singleton("b"));
        check(x.size() == 2 && "A one".equals(x.get(0)) && "c".equals(x.get(1)), "installed ones that exclude it, but not one on its way out");
        List<String> n = DepPlan.needs(" a@>=1.0, !b, c ,, d@any");
        check(n.size() == 3 && "a".equals(n.get(0)) && "c".equals(n.get(1)) && "d".equals(n.get(2)), "needs: ids, no conflicts");
        check(DepPlan.needs(null).isEmpty(), "needs: none");
        check("a b c".equals(ordered("a:", "b:", "c:!a")), "update all: no needs, the order stays");
        check("b a c".equals(ordered("a:b@>=1", "b:", "c:b")), "update all: what is needed goes first, the rest stay");
        check("c b a d".equals(ordered("a:b", "b:c", "c:", "d:")), "update all: needs of needs");
        check("z y x".equals(ordered("x:y", "z:", "y:z")), "update all: a need that has one further down");
        check("c+b a".equals(ordered("a:c", "b:c@>=2+c:")), "update all: what went in along with another counts");
        check("b a".equals(ordered("a:b", "b:a")), "update all: two that need each other, once each");
    }

    /** What Update All makes of these, each "id:depends" with what goes in before it after a +. */
    private static String ordered(String... groups) {
        List<List<StoreList.Entry>> all = new ArrayList<List<StoreList.Entry>>();
        for (String g : groups) {
            List<StoreList.Entry> one = new ArrayList<StoreList.Entry>();
            for (String s : g.split("\\+")) one.add(0, dep(s.substring(0, s.indexOf(':')), "1.0", s.substring(s.indexOf(':') + 1)));
            all.add(one);
            DepPlan.order(all);
        }
        StringBuilder out = new StringBuilder();
        for (List<StoreList.Entry> g : all) {
            out.append(out.length() > 0 ? " " : "");
            for (int i = 0; i < g.size(); i++) out.append(i > 0 ? "+" : "").append(g.get(i).id);
        }
        return out.toString();
    }

    private static void wholeCatalogState() {
        List<StoreList.Entry> rows = new ArrayList<StoreList.Entry>();
        rows.add(dep("a", "2.0", "x@>=1,\ny"));
        rows.add(dep("b", "1.0", ""));
        rows.add(dep("c", "1.0", ""));
        rows.get(1).os = "A, B";
        new PkgList("a|A|1|tool|1.0|d|/data/a.png\nc|C|0|tool|1.0\nnoise\n").onto(rows, true);
        StoreList.Entry a = rows.get(0);
        check(a.isInstalled && a.locked && "1.0".equals(a.installed) && "/data/a.png".equals(a.favicon), "installed row");
        check(!rows.get(1).isInstalled && rows.get(2).isInstalled && "".equals(rows.get(2).favicon), "other rows");
        List<StoreList.Entry> copy = StoreList.copy(rows);
        PkgList.NONE.onto(rows, true);
        check(!a.isInstalled && "".equals(a.installed) && copy.get(0).isInstalled, "uninstall clears, a copy keeps");
        PkgList bad = new PkgList("a|A|0|application|||| 1\nc|C|0|tool|1.0|d||0\n");
        bad.onto(rows, true);
        a.compat = StoreList.FULL;
        check(!a.isInstalled && rows.get(2).isInstalled, "a damaged package is to be installed again");
        check(!StoreList.isUpdate(a) && bad.of("a") != null, "no update of it is offered, and it stays listed");
        PkgList.NONE.onto(rows, true);
        a.descriptor = "1.2";
        rows.get(2).models = "m\t1";
        check("any\tany\tx@>=1, y\t1.2\nA, B\tany\t\t\nany\tm 1\t\t\n".equals(StoreList.batchText(rows)),
                "one tab-separated line per row, tabs and newlines in values become spaces");
        rows.get(2).compat = StoreList.FULL;
        StoreList.applyVerdicts(rows, "compat=full\n--\ncompat=incompatible\nos X not in A, B\n--\n");
        check(a.compat == StoreList.FULL && "".equals(a.reasons), "first verdict");
        check(rows.get(1).compat == StoreList.NONE && "Made for software A, B. This unit runs X.".equals(rows.get(1).reasons), "second verdict");
        check(rows.get(2).compat == StoreList.FULL, "a row with no block keeps its verdict");
        check(!a.tooNew && !rows.get(1).tooNew, "neither needs a newer NEMESIS");
        StoreList.applyVerdicts(rows, "compat=full\n--\ncompat=incompatible\nPackage \"\" requires newer version of NEMESIS.\n--\n");
        check(!a.tooNew && rows.get(1).tooNew && rows.get(1).compat == StoreList.NONE, "the second one does now");
        a.installed = rows.get(1).installed = "0.1";
        a.isInstalled = rows.get(1).isInstalled = true;
        a.version = rows.get(1).version = "0.2";
        check(StoreList.isUpdate(a) && !StoreList.isUpdate(rows.get(1)), "which is no update to offer");
        StoreList.judge(a, "id=a\ndetailed-desc=This one requires newer version of NEMESIS.\ncompat=full\n");
        check(a.compat == StoreList.FULL && !a.tooNew && a.reasons.length() == 0, "its own words on that do not count");
        StoreList.applyVerdicts(rows, "compat=unknown\n--\n");
        check(a.compat == StoreList.UNKNOWN, "no verdict");
    }

    private static void installedNames() {
        StoreList.rememberName("pipe", "Left|Right 100%");
        check("Left|Right 100%".equals(StoreList.nameOf("pipe")), "a name is remembered by its id");
        check("Plain 50%".equals(StoreList.unescape("Plain 50%")) && "nobody".equals(StoreList.nameOf("nobody")),
                "a bare % stays, an id without a name stays the id");
    }

    private static void space() {
        Space s = Space.parse("nemesis: noise\ncache|500|0\nnemesis|10|300\npackage|b|0|40\npackage|a|70|40\npackage|c|5|900\nodd|x|1|2\n");
        check(s != null && s.cache[Space.DATA] == 500 && s.nemesis[Space.OWN] == 300 && s.packages.size() == 3, "storage report");
        check("[c, a, b]".equals(s.largest(Space.OWN).toString()), "largest first, the same size by id");
        check("[a, c]".equals(s.largest(Space.DATA).toString()), "a package with nothing there is left out");
        check(s.rest(Space.DATA, 1000) == 415 && s.rest(Space.OWN, 1000) == 0, "the rest is never below nothing");
        check(Space.parse("nemesis: daemon not running (euid=10057)\n") == null && Space.parse("") == null, "no report");
        check("7%".equals(Space.percent(7, 100)) && "<1%".equals(Space.percent(1, 1000)) && "0%".equals(Space.percent(0, 100)), "percent");
    }

    private static void downloads() {
        String zip = "store-package-123-1.zip", sha = "", other;
        for (int i = 0; i < 64; i++) sha += "abcdef0123456789".charAt(i % 16);
        other = "f" + sha.substring(1);
        String part = DownloadRule.part(zip, " " + sha.toUpperCase() + " ");
        check(part.equals(zip + "." + sha + ".part"), "a half file has the checksum in its name");
        check(!part.equals(DownloadRule.part(zip, other)), "another version's is another file");
        check(DownloadRule.partOf(part, zip) && DownloadRule.partOf(DownloadRule.part(zip, other), zip), "both are halves of that download");
        check(!DownloadRule.partOf(part, "store-package-23-1.zip") && !DownloadRule.partOf(part, "store-package-123-11.zip"), "not of another one");
        check(!DownloadRule.partOf("store-package-123-10.zip." + sha + ".part", "store-package-123-1.zip"), "nor the tenth's of the first");
        check(!DownloadRule.partOf(zip, zip), "a whole file is no half");
        check(DownloadRule.lasting(part) && !DownloadRule.lasting(zip + ".123456789.part") && !DownloadRule.lasting(zip), "only those are kept");

        check(DownloadRule.continues(206, null) && DownloadRule.continues(200, " Bytes"), "a server that can continue");
        check(!DownloadRule.continues(200, null) && !DownloadRule.continues(200, "none"), "one that cannot");
        check(DownloadRule.fits("bytes 100-199/200", 100) && DownloadRule.fits("bytes 100-199/*", 100), "the rest that was asked for");
        check(!DownloadRule.fits("bytes 0-199/200", 100) && !DownloadRule.fits("bytes 1000-1999/2000", 100) && !DownloadRule.fits(null, 100), "another part");

        long room = DownloadRule.ROOM, keep = DownloadRule.KEEP_MS;
        check(DownloadRule.keep(NOW, NOW - keep + 1, room), "a stopped download keeps its file");
        check(!DownloadRule.keep(NOW, NOW - keep, room), "not for longer than that");
        check(!DownloadRule.keep(NOW, NOW, room - 1), "nor when room is short");
        check(!DownloadRule.keep(NOW, 1420070400000L, room), "nor one from before the unit knew the time");
        check(!DownloadRule.keep(NOW, NOW + keep, room), "nor one from a clock that was ahead");
        check(DownloadRule.keep(1420070400000L, NOW, room) && !DownloadRule.keep(1420070400000L, NOW, room - 1), "without the time only the room counts");

        int tries = 0;
        for (long last = 0; DownloadRule.pause(tries) >= 0; tries++) {
            check(DownloadRule.pause(tries) >= last && DownloadRule.pause(tries) > 0, "each pause is as long as the one before or longer");
            last = DownloadRule.pause(tries);
        }
        check(tries == 6, "it gives up in the end");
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
