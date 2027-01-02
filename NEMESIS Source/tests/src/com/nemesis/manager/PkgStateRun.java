package com.nemesis.manager;

import java.util.HashMap;
import java.util.Map;

/** Host driver for PkgState: what a package's page shows in each state. Not packaged into the Manager APK. */
public class PkgStateRun {
    private static int failed;

    public static void main(String[] args) {
        notInstalled();
        onDrive();
        installed();
        otherVersion();
        damaged();
        jobs();
        texts();
        whichOne();
        fromList();
        if (failed != 0) {
            System.err.println("FAIL: " + failed + " package page checks");
            System.exit(1);
        }
        System.out.println("ALL PACKAGE PAGE TESTS PASSED");
    }

    private static void notInstalled() {
        PkgState.Known k = store("1.4");
        page(k, "1.4 (fits) ABOUT NEWS NEEDS | [INSTALL]", "not installed");
        k.shots = k.feedback = true;
        k.offer.shots = new String[] {"a"};
        page(k, "1.4 (fits) SHOTS ABOUT NEWS NEEDS FEEDBACK | [INSTALL]", "from the Store, with screenshots and feedback");
        k = store("1.4");
        k.offer.compat = StoreList.PARTIAL;
        k.offer.reasons = "Made for another one.";
        page(k, "1.4 (unsure) WARNING ABOUT NEWS NEEDS | [INSTALL]", "made for other software");
        check(!new PkgState(k).unfit && new PkgState(k).reasons.length() > 0, "which is not a no, and says why");
        k.offer.compat = StoreList.NONE;
        page(k, "1.4 (not) WARNING ABOUT NEWS NEEDS | ANYWAY", "not for this unit");
        k.offer.reasons = "";
        page(k, "1.4 (not) WARNING ABOUT NEWS NEEDS | ANYWAY", "nor without a reason");
        check(new PkgState(k).unfit, "which the warning says");
        newer(k);
        page(k, "1.4 (not) WARNING ABOUT NEWS NEEDS |", "one that needs a newer NEMESIS has no Install Anyway");
        check(new PkgState(k).unfit && NEWER.equals(new PkgState(k).reasons), "and says why");
        check(new PkgState(k).tooNew, "in the title, as that is all that is wrong");
        k.offer.reasons = "Made for a. This car is b.\n" + NEWER;
        check(new PkgState(k).unfit && !new PkgState(k).tooNew, "but not when it is for another car too");
        newer(k);
        k.details = PkgState.Details.LOADING;
        page(k, "1.4 () ABOUT NEWS NEEDS LOADING |", "nor a faint one, when its row told of that before");
        k = store("1.4");
        k.offer.legacy = true;
        page(k, "1.4 (unsure) WARNING ABOUT NEWS NEEDS | [INSTALL]", "one that does not say what it is for is never green");
        check(new PkgState(k).unsaid, "and is told so");
        k = store("1.4");
        k.offer.compat = StoreList.UNKNOWN;
        page(k, "1.4 () ABOUT NEWS NEEDS |", "no verdict, no Install");
        k.details = PkgState.Details.LOADING;
        page(k, "1.4 () ABOUT NEWS NEEDS LOADING | ([INSTALL])", "Install is faint while the details are on their way");
        k.offer.compat = StoreList.NONE;
        page(k, "1.4 () ABOUT NEWS NEEDS LOADING | ([INSTALL])", "also when the row had a verdict");
        k = store("1.4");
        k.details = PkgState.Details.FAILED;
        page(k, "1.4 (fits) FAILED ABOUT NEWS NEEDS |", "the details did not come");
        k.details = PkgState.Details.LOADING;
        page(k, "1.4 () ABOUT NEWS NEEDS LOADING | ([INSTALL])", "after Retry");
        page(new PkgState.Known("demo.trip"), "- () |", "nothing known of it");
    }

    private static void onDrive() {
        PkgState.Known k = store("1.0");
        k.offer.localZip = "/storage/usb0/a.zip";
        page(k, "1.0 (fits) ABOUT NEWS NEEDS | [INSTALL]", "on a drive, not installed");
        k.id = k.offer.name = k.offer.version = k.offer.changelog = k.offer.depends = "";
        k.offer.compat = StoreList.UNKNOWN;
        k.details = PkgState.Details.FAILED;
        page(k, "- () FAILED ABOUT |", "a zip that cannot be read");
        k = mine("0.9");
        k.offer = offer("1.0");
        k.offer.localZip = "/storage/usb0/a.zip";
        k.offer.changelog = "";
        page(k, "0.9 > 1.0 (fits) OTHER ABOUT NEEDS | UPDATE, UNINSTALL", "an update on a drive has its row also without a changelog");
        k.offer.version = "0.8";
        page(k, "0.9 (fits) OTHER ABOUT NEWS NEEDS | DOWNGRADE, UNINSTALL", "an older one");
        k.offer.version = "0.9";
        page(k, "0.9 (fits) ABOUT NEWS NEEDS | UNINSTALL", "the same one");
        k.offer.version = "";
        page(k, "0.9 (fits) ABOUT NEWS NEEDS | UNINSTALL", "one without a version");
        k = store("1.0");
        k.offer.localZip = "/storage/usb0/a.zip";
        newer(k);
        page(k, "1.0 (not) WARNING ABOUT NEWS NEEDS |", "one on a drive that needs a newer NEMESIS");
    }

    private static void installed() {
        PkgState.Known k = mine("1.2");
        page(k, "1.2 (fits) ABOUT NEWS NEEDS | UNINSTALL", "installed, the Store does not have it");
        k.offer = offer("1.2");
        page(k, "1.2 (fits) ABOUT NEWS NEEDS | UNINSTALL", "installed, up to date");
        k.details = PkgState.Details.LOADING;
        page(k, "1.2 (fits) ABOUT NEWS NEEDS LOADING | UNINSTALL", "its details are on their way");
        k.details = PkgState.Details.FAILED;
        page(k, "1.2 (fits) FAILED ABOUT NEWS NEEDS | UNINSTALL", "or did not come");
        k.details = PkgState.Details.KNOWN;
        k.have.put("type", "service, application");
        k.log = "demo.clock/keep";
        page(k, "1.2 (fits) ABOUT NEWS NEEDS | LAUNCH, UNINSTALL, LOG", "with an app and a log");
        k.app = "demo.app";
        page(k, "1.2 (fits) ABOUT NEWS NEEDS AUTO_LAUNCH | LAUNCH, UNINSTALL, LOG", "whose app opens by itself");
        k.settings = true;
        page(k, "1.2 (fits) SETTINGS AUTO_LAUNCH DETAILS ABOUT NEWS NEEDS | LAUNCH, UNINSTALL, LOG", "which goes with its settings");
        k.said = true;
        page(k, "1.2 (fits) SAID SETTINGS AUTO_LAUNCH DETAILS ABOUT NEWS NEEDS | LAUNCH, UNINSTALL, LOG", "and what its script said, above them");
        k = mine("1.2");
        k.have.put("locked", "1");
        page(k, "1.2 (fits) ABOUT NEWS NEEDS |", "a part of NEMESIS stays");
        k = mine("1.2");
        k.have.put("compat", "partial");
        k.reasons = "Made for another one.";
        page(k, "1.2 (unsure) WARNING ABOUT NEWS NEEDS | UNINSTALL", "installed, made for other software");
        k.have.put("compat", "incompatible");
        page(k, "1.2 (not) WARNING ABOUT NEWS NEEDS | UNINSTALL", "installed, not for this unit");
        k = mine("");
        k.have.put("version", "1.0");
        page(k, "- (unsure) WARNING ABOUT NEWS NEEDS | UNINSTALL", "one that says neither its version nor what it is for");
        k.have.put("package-version", "3");
        page(k, "3 (unsure) WARNING ABOUT NEWS NEEDS | UNINSTALL", "or only in its NEMESIS.data");
    }

    private static void otherVersion() {
        PkgState.Known k = mine("1.1");
        k.offer = offer("1.2");
        page(k, "1.1 > 1.2 (fits) OTHER ABOUT NEEDS | UPDATE, UNINSTALL", "an update tells its own news");
        k.offer.changelog = "";
        page(k, "1.1 > 1.2 (fits) ABOUT NEEDS | UPDATE, UNINSTALL", "or none");
        k.offer.compat = StoreList.NONE;
        k.offer.changelog = "News.";
        page(k, "1.1 > 1.2 (fits) OTHER WARNING ABOUT NEEDS | ANYWAY, UNINSTALL", "the tag is of the installed one, the warning and the button of the update");
        newer(k);
        k.have.put("type", "application");
        page(k, "1.1 > 1.2 (fits) OTHER WARNING ABOUT NEEDS | LAUNCH, UNINSTALL", "an update that needs a newer NEMESIS: only what the installed one has");
        k.offer.version = "1.0";
        page(k, "1.1 (fits) OTHER WARNING ABOUT NEWS NEEDS | LAUNCH, UNINSTALL", "nor is an older version that does offered");
        k = mine("1.1");
        k.offer = offer("1.2");
        k.have.put("compat", "partial");
        k.reasons = "Made for another one.";
        page(k, "1.1 > 1.2 (unsure) OTHER ABOUT NEEDS | UPDATE, UNINSTALL", "and the other way round");
        k.details = PkgState.Details.LOADING;
        page(k, "1.1 (unsure) WARNING ABOUT NEWS NEEDS LOADING | UNINSTALL", "no Update before its details are there");
        k.details = PkgState.Details.FAILED;
        page(k, "1.1 (unsure) WARNING FAILED ABOUT NEWS NEEDS | UNINSTALL", "nor when they did not come");
        k = mine("1.3");
        k.offer = offer("1.2");
        k.offer.published = "2026-12-01";
        k.offer.changelog = "";
        page(k, "1.3 (fits) OTHER ABOUT NEWS NEEDS | DOWNGRADE, UNINSTALL", "the Store has an older one");
        check(new PkgState(k).published.length() == 0, "whose date is not the installed one's");
        k.offer.version = "1.3";
        check(new PkgState(k).published.length() > 0, "the same version's is");
        k.offer.version = "1.4";
        k.offer.compat = StoreList.UNKNOWN;
        page(k, "1.3 (fits) ABOUT NEWS NEEDS | UNINSTALL", "a newer one without a verdict");
        k.offer.compat = StoreList.FULL;
        k.offer.locked = true;
        page(k, "1.3 (fits) ABOUT NEWS NEEDS | UNINSTALL", "a part of NEMESIS comes with NEMESIS");
    }

    private static void damaged() {
        PkgState.Known k = broken(false);
        page(k, "damaged () DAMAGED | UNINSTALL", "damaged, and nothing to repair it with");
        cure(k, PkgState.Cure.NONE);
        k.offer = offer("1.2");
        page(k, "damaged (fits) DAMAGED ABOUT NEWS NEEDS | [REINSTALL], UNINSTALL", "damaged, the Store has it");
        cure(k, PkgState.Cure.STORE);
        k.offer.localZip = "/storage/usb0/a.zip";
        cure(k, PkgState.Cure.DRIVE);
        k.offer.compat = StoreList.NONE;
        page(k, "damaged (not) DAMAGED WARNING ABOUT NEWS NEEDS | ANYWAY, UNINSTALL", "but one that is not for this unit");
        cure(k, PkgState.Cure.UNFIT); // the text does not say Reinstall over a button that does not
        newer(k);
        page(k, "damaged (not) DAMAGED WARNING ABOUT NEWS NEEDS | UNINSTALL", "or one that needs a newer NEMESIS");
        cure(k, PkgState.Cure.UNFIT);
        k.offer = offer("1.2");
        k.details = PkgState.Details.LOADING;
        page(k, "damaged () DAMAGED ABOUT NEWS NEEDS LOADING | ([REINSTALL]), UNINSTALL", "its details are on their way");
        k.details = PkgState.Details.FAILED;
        page(k, "damaged (fits) DAMAGED FAILED ABOUT NEWS NEEDS | UNINSTALL", "or did not come");
        cure(k, PkgState.Cure.NONE);
        k = broken(true);
        page(k, "damaged () DAMAGED | [RESTORE], UNINSTALL", "a cut-off update: the version before is there");
        k.offer = offer("1.2");
        page(k, "damaged (fits) DAMAGED ABOUT NEWS NEEDS | [REINSTALL], RESTORE, UNINSTALL", "Reinstall goes above Restore");
        k.offer.compat = StoreList.NONE;
        page(k, "damaged (not) DAMAGED WARNING ABOUT NEWS NEEDS | ANYWAY, RESTORE, UNINSTALL", "also the red one");
        newer(k);
        page(k, "damaged (not) DAMAGED WARNING ABOUT NEWS NEEDS | [RESTORE], UNINSTALL", "Restore is what is left when it needs a newer NEMESIS");
        k.offer.tooNew = false;
        k.details = PkgState.Details.FAILED;
        page(k, "damaged (not) DAMAGED WARNING FAILED ABOUT NEWS NEEDS | [RESTORE], UNINSTALL", "Restore is what is left without the details");
        k = broken(false);
        k.have.put("locked", "1");
        k.offer = offer("1.2");
        page(k, "damaged (fits) DAMAGED ABOUT NEWS NEEDS | [REINSTALL]", "a damaged part of NEMESIS");
        k.settings = true;
        page(k, "damaged (fits) DAMAGED ABOUT NEWS NEEDS | [REINSTALL]", "a damaged one has no settings");
    }

    private static void jobs() {
        PkgState.Known k = store("1.0");
        k.job = PkgState.Job.WAITS;
        page(k, "1.0 (fits) JOB ABOUT NEWS NEEDS | CANCEL", "waits to be installed");
        k.job = PkgState.Job.RUNS;
        page(k, "1.0 (fits) JOB ABOUT NEWS NEEDS | (BUSY)", "is being installed");
        k.job = PkgState.Job.STOPPED;
        page(k, "1.0 (fits) JOB ABOUT NEWS NEEDS |", "failed: what it needs is in its row");
        k = mine("1.1");
        k.offer = offer("1.2");
        k.log = "demo.clock/keep";
        k.job = PkgState.Job.WAITS;
        page(k, "1.1 > 1.2 (fits) JOB ABOUT NEWS NEEDS | CANCEL, LOG", "waits to be updated: its own news again");
        k.offer.compat = StoreList.NONE;
        page(k, "1.1 > 1.2 (fits) JOB ABOUT NEWS NEEDS | CANCEL, LOG", "and no warning of the update");
        k.job = PkgState.Job.STOPPED;
        page(k, "1.1 > 1.2 (fits) JOB ABOUT NEWS NEEDS | LOG", "the update failed");
        k = broken(true);
        k.offer = offer("1.2");
        k.job = PkgState.Job.RUNS;
        page(k, "1.2 (fits) JOB ABOUT NEWS NEEDS | (BUSY)", "damaged, and being repaired: not said again");
    }

    private static void texts() {
        PkgState.Known k = mine("1.2");
        k.offer = offer("1.2");
        k.have.put("detailed-desc", "Two%0Alines");
        k.have.put("depends", "demo.trip@>=1.2, demo.base ,,!demo.old@<=1.9,! demo.map@any");
        PkgState s = new PkgState(k);
        check(s.name.equals("Clock Helper") && s.about.equals("Two\nlines"), "the installed one's own words");
        check(s.needs.size() == 2 && s.needs.get(0)[1].equals(">=1.2") && s.needs.get(1)[1].equals(""), "what it needs");
        check(s.conflicts.size() == 2 && s.conflicts.get(0)[1].equals("<=1.9") && s.conflicts.get(1)[1].equals("any"), "what it cannot be with");
        k.have.remove("name");
        k.have.remove("detailed-desc");
        check(new PkgState(k).name.equals("demo.clock") && new PkgState(k).about.equals("Short."), "the short ones without");
        k.space = 5;
        k.offer.size = 7;
        check(new PkgState(k).size == 5, "the size of the folder when installed");
        k = store("1.2");
        k.offer.size = 7;
        k.offer.detailedDesc = "All 100%.";
        check(new PkgState(k).size == 7 && new PkgState(k).about.equals("All 100%."), "the Store's size and words when not");
    }

    /** Which one a page is about: the Store's or the one on a drive. */
    /** Before pkg-info has answered: an installed one never looks like one to be installed. */
    private static void fromList() {
        PkgList l = new PkgList("nemesis|NEMESIS|1|service|1.18.1|||0\ndemo.trip|Trip%7CLog|0|application|1.2|Writes it down||0\ndemo.clock|Clock|0|service|1.1|||1\n");
        PkgState.Known k = PkgState.Known.of("demo.trip", l.of("demo.trip"));
        page(k, "1.2 () ABOUT | LAUNCH, UNINSTALL", "as the list has it");
        check("Trip|Log".equals(new PkgState(k).name) && "Writes it down".equals(new PkgState(k).about), "by its name, and what it is for");
        k.offer = offer("1.4");
        k.details = PkgState.Details.LOADING;
        page(k, "1.2 () ABOUT LOADING | LAUNCH, UNINSTALL", "nothing to install while the Store's details are on their way");
        page(PkgState.Known.of("demo.clock", l.of("demo.clock")), "damaged () DAMAGED | UNINSTALL", "a damaged one is said to be damaged");
        page(PkgState.Known.of("nemesis", l.of("nemesis")), "1.18.1 () |", "a part of NEMESIS stays");
        check(PkgState.Known.of("demo.other", l.of("demo.other")).have == null, "one that is not in the list is not installed");
    }

    private static void whichOne() {
        PkgState.Known k = mine("1.1");
        StoreList.Entry store = offer("1.3"), stick = offer("1.2");
        check(PkgState.pick(k, null, null, true, false) == null && PkgState.pick(k, store, null, false, false) == store, "without a drive the Store's");
        check(PkgState.pick(k, null, stick, true, false) == stick && PkgState.pick(k, store, stick, false, false) == stick, "without the Store the drive's");
        check(PkgState.pick(k, store, stick, true, false) == store, "the newer one");
        stick.version = "1.3";
        check(PkgState.pick(k, store, stick, true, false) == stick, "as new, the drive's saves the download");
        stick.version = "1.4";
        check(PkgState.pick(k, store, stick, true, true) == store, "a page opened from an update in the Store is about that one");
        store.version = "1.1";
        check(PkgState.pick(k, store, stick, true, true) == stick, "but not when that is no update");
        store.version = "1.3";
        check(PkgState.pick(broken(false), store, stick, true, true) == stick, "nor for a damaged one");
        stick.tooNew = true;
        check(PkgState.pick(broken(false), store, stick, true, false) == store, "the drive's needs a newer NEMESIS: the Store's repairs it");
        check(PkgState.pick(broken(false), store, stick, false, false) == stick && PkgState.pick(broken(false), null, stick, true, false) == stick,
                "without the Store's the page says what is wrong with the drive's");
    }

    private static final String NEWER = "Requires a newer version of NEMESIS.";

    /** What nemesis says of k's offer. */
    private static void newer(PkgState.Known k) {
        StoreList.judge(k.offer, "compat=incompatible\nPackage \"Clock Helper\" requires newer version of NEMESIS.\n");
    }

    private static PkgState.Known store(String version) {
        PkgState.Known k = new PkgState.Known("demo.clock");
        k.offer = offer(version);
        k.details = PkgState.Details.KNOWN;
        return k;
    }

    private static StoreList.Entry offer(String version) {
        StoreList.Entry e = new StoreList.Entry();
        e.id = "demo.clock";
        e.name = "Clock Helper";
        e.version = version;
        e.compat = StoreList.FULL;
        e.shortDesc = "Short.";
        e.changelog = "News.";
        e.depends = "demo.base";
        return e;
    }

    private static PkgState.Known mine(String version) {
        PkgState.Known k = new PkgState.Known("demo.clock");
        Map<String, String> m = k.have = new HashMap<String, String>();
        m.put("installed", "1");
        m.put("installed-version", version);
        m.put("name", "Clock Helper");
        m.put("version", "1.3");
        m.put("compat", "full");
        m.put("short-desc", "Short.");
        m.put("changelog", "Own news.");
        m.put("depends", "demo.base");
        k.details = PkgState.Details.KNOWN;
        return k;
    }

    private static PkgState.Known broken(boolean kept) {
        PkgState.Known k = mine("");
        k.have.clear();
        k.have.put("installed", "1");
        k.have.put("damaged", "1");
        k.have.put("name", "Clock Helper");
        if (kept) k.have.put("kept", "1");
        return k;
    }

    private static void cure(PkgState.Known k, PkgState.Cure want) {
        check(new PkgState(k).cure == want, "repaired by " + want);
    }

    /** want: version (tag) rows | buttons from the top down; [] is what the page is for, () faint. */
    private static void page(PkgState.Known k, String want, String what) {
        PkgState s = new PkgState(k);
        StringBuilder sb = new StringBuilder(s.damaged ? "damaged" : s.version.length() == 0 ? "-" : s.version);
        if (s.newer.length() > 0) sb.append(" > ").append(s.newer);
        sb.append(" (").append(s.fit == StoreList.FULL ? "fits" : s.fit == StoreList.PARTIAL ? "unsure" : s.fit == StoreList.NONE ? "not" : "").append(")");
        for (PkgState.Part p : s.parts) sb.append(' ').append(p);
        sb.append(" |");
        String sep = " ";
        for (PkgState.Button b : new PkgState.Button[] {s.first, s.second, s.third, s.log}) if (b != null) {
            String t = b.main ? "[" + b.act + "]" : b.act.toString();
            sb.append(sep).append(b.on ? t : "(" + t + ")");
            sep = ", ";
        }
        String got = sb.toString();
        check(got.equals(want), what + (got.equals(want) ? "" : "\n      " + got + "\n  not " + want));
    }

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "OK: " : "FAIL: ") + what);
        if (!ok) failed++;
    }
}
