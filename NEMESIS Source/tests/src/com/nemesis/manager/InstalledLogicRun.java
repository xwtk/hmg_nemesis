package com.nemesis.manager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;

/** Host checks for Kept (when nemesis is asked again, and whose answer stands) and PkgList. Run by
 *  tests/installed_logic_test.py. */
public class InstalledLogicRun {
    private static int fails;

    private static void check(boolean ok, String what) {
        if (ok) return;
        fails++;
        System.err.println("FAIL: " + what);
    }

    /** Answers with how often it was asked, and "at" of its basis; null while mute. */
    private static class Said extends Kept<String> {
        volatile String basis = "a";
        volatile int asked;
        volatile boolean mute;
        volatile boolean holds = true;
        /** Not 0: the clock as it is set. */
        volatile long time;
        /** The next asking waits for this, once it has said so. */
        volatile CountDownLatch gate, in;

        Said() {
            super(5000);
        }

        String basis() {
            return basis;
        }

        boolean holds() {
            return holds;
        }

        long clock() {
            return time != 0 ? time : super.clock();
        }

        String ask() {
            int n;
            CountDownLatch wait;
            synchronized (this) {
                n = ++asked;
                wait = gate;
                gate = null;
            }
            String at = basis;
            boolean none = mute;
            if (wait != null) {
                in.countDown();
                try {
                    wait.await();
                } catch (InterruptedException e) {
                    return null;
                }
            }
            holds = true;
            return none ? null : n + at;
        }

        CountDownLatch gate() {
            in = new CountDownLatch(1);
            return gate = new CountDownLatch(1);
        }
    }

    private static Thread get(final Said s, final List<String> got) {
        Thread t = new Thread() {
            public void run() {
                String v = s.get();
                synchronized (got) {
                    got.add(v);
                }
            }
        };
        t.start();
        return t;
    }

    /** Until t waits for another one's answer. */
    private static void waits(Thread t) throws InterruptedException {
        while (t.getState() != Thread.State.TIMED_WAITING) Thread.sleep(1);
    }

    private static void onlyAfterAChange() {
        Said s = new Said();
        check(s.now() == null && s.left() == 0 && !s.failed() && s.owed(), "nothing is known at first, and it is due");
        s.claim();
        check(s.left() == -1 && !s.settled(), "not twice for one look");
        check("1a".equals(s.get()) && "1a".equals(s.now()) && s.left() == -1 && !s.owed() && s.settled(), "asked once");
        check("1a".equals(s.get()) && s.asked == 1, "nothing has changed: not asked again");
        s.basis = "b";
        check("1a".equals(s.now()) && s.left() == 0 && !s.owed() && !s.settled(), "due with a change, and the last one stands until then");
        check("2b".equals(s.get()) && s.left() == -1, "asked again");
        s.stale();
        check(s.left() == 0 && s.owed() && "2b".equals(s.now()), "due when told so");
        check("3b".equals(s.get()) && !s.owed(), "then asked again, with the same basis");
        s.holds = false;
        check(s.left() == -1, "the closer look is not for the main thread");
        check("4b".equals(s.get()) && "4b".equals(s.get()) && s.asked == 4, "get() looks closer");
    }

    private static void noAnswer() {
        Said s = new Said();
        s.time = 1000;
        s.get();
        s.mute = true;
        s.basis = "b";
        check(s.get() == null && "1a".equals(s.now()) && s.failed(), "no answer: the last one stands, and get() says so");
        check(s.left() == 5000 && s.owed(), "asked again after a while");
        s.time += 4000;
        check(s.left() == 1000, "that is nearer now");
        s.basis = "c";
        check(s.left() == 0, "at once when something has changed");
        s.basis = "b";
        s.time += 1000;
        check(s.left() == 0, "due");
        s.mute = false;
        check("3b".equals(s.get()) && !s.failed() && s.left() == -1, "it answers again");
        s.mute = true;
        s.stale();
        s.get();
        s.stale();
        check(s.left() == 0, "told so: at once also after no answer");
    }

    private static void oneAtATime() throws InterruptedException {
        Said s = new Said();
        List<String> got = new ArrayList<String>();
        CountDownLatch go = s.gate();
        Thread a = get(s, got);
        s.in.await();
        check(s.left() == -1 && !s.settled(), "one is on its way");
        Thread b = get(s, got), c = get(s, got);
        waits(b);
        waits(c);
        go.countDown();
        a.join();
        b.join();
        c.join();
        check(Arrays.asList("1a", "1a", "1a").equals(got) && s.asked == 1, "who comes meanwhile takes that one: " + got);

        got.clear();
        s.basis = "b";
        go = s.gate();
        a = get(s, got);
        s.in.await();
        s.basis = "c";
        b = get(s, got);
        waits(b);
        go.countDown();
        a.join();
        b.join();
        // Who asked first may come back with the newer one already
        check(got.contains("3c") && !got.contains(null) && s.asked == 3 && "3c".equals(s.now()),
                "what changed after it was asked for is not in it: " + got);

        got.clear();
        s.stale();
        go = s.gate();
        a = get(s, got);
        s.in.await();
        s.stale();
        go.countDown();
        a.join();
        check("4c".equals(s.now()) && s.left() == 0, "told so meanwhile: that answer shows, and one more is due");

        got.clear();
        s.mute = true;
        go = s.gate();
        a = get(s, got);
        s.in.await();
        b = get(s, got);
        waits(b);
        go.countDown();
        a.join();
        b.join();
        check(Arrays.asList(null, null).equals(got) && s.asked == 5, "no answer is one for all who waited: " + got);
    }

    private static void oneThatHangs() throws InterruptedException {
        Said s = new Said();
        s.time = 1000;
        List<String> got = new ArrayList<String>();
        CountDownLatch go = s.gate();
        Thread a = get(s, got);
        s.in.await();
        check(s.left() == -1, "waited for");
        s.time += Kept.LATE_MS;
        check(s.left() == 0, "not for ever");
        check("2a".equals(s.get()), "another one is asked for");
        go.countDown();
        a.join();
        check("2a".equals(s.now()) && Arrays.asList("2a").equals(got) && s.left() == -1, "the older answer comes too late: " + got);
    }

    private static final String LIST = "usb-handler|USB Handler|1|service|1.0|||0\r\n"
            + "demo.sound|Demo Sound|0|service, application|1.2|An%7Cequalizer|/x.png|0\nnemesis: warning\n\n"
            + "wifi|Wi%7CFi|0|application||||1\nold||0|livepatch\nbad|line\n";

    private static void aList() {
        PkgList l = new PkgList(LIST);
        check("[usb-handler, demo.sound, wifi, old]".equals(l.ids().toString()), "every listed id, NEMESIS's own too: " + l.ids());
        check(l.shown.size() == 3 && l.shown.get(0) == l.of("demo.sound"), "its own are not shown");
        check(l.of("usb-handler").locked && l.shown("usb-handler") == null && l.shown("wifi") != null && l.shown("x") == null,
                "nor have they a page");
        PkgList.Pkg p = l.of("demo.sound");
        check("Demo Sound".equals(p.name) && "1.2".equals(p.version) && "An|equalizer".equals(p.shortDesc) && "/x.png".equals(p.favicon)
                && p.app && !p.damaged, "its fields, decoded");
        check(l.of("wifi").damaged && "".equals(l.version("wifi")) && l.version("x") == null, "damaged, and no version is not none");
        check("old".equals(l.of("old").name) && !l.of("old").app && "".equals(l.of("old").favicon), "an older nemesis's short line");
        check(l.withApp().size() == 2 && Arrays.equals(new String[] {"wifi", "Wi|Fi", ""}, l.withApp().get(1)), "what the drawer can hold");
        check(!l.empty() && new PkgList(null).empty() && new PkgList("").empty() && new PkgList("nemesis: not found\n").empty()
                && new PkgList("a|b\n").empty(), "no line at all is a failed read");
        check(l.equals(new PkgList(LIST)) && !l.equals(PkgList.NONE), "equal by what it says");
        check(p.line.equals(new PkgList(LIST.replace("usb", "xsb")).of("demo.sound").line)
                && !p.line.equals(new PkgList(LIST.replace("1.2", "1.3")).of("demo.sound").line), "one package's line, to compare");
    }

    private static StoreList.Entry row(String id) {
        StoreList.Entry e = new StoreList.Entry();
        e.id = id;
        e.version = "2.0";
        e.favicon = "/drive.png";
        return e;
    }

    private static void ontoRows() {
        List<StoreList.Entry> rows = Arrays.asList(row("demo.sound"), row("usb-handler"), row("wifi"), row("new"));
        PkgList l = new PkgList(LIST);
        l.onto(rows, false);
        StoreList.Entry e = rows.get(0);
        check(e.isInstalled && "1.2".equals(e.installed) && e.opens && !e.locked && "/drive.png".equals(e.favicon), "installed; the drive's picture stays");
        check(rows.get(1).locked && rows.get(1).isInstalled, "NEMESIS's own");
        check(!rows.get(2).isInstalled && "".equals(rows.get(2).installed), "a damaged one is to be installed again");
        check(!rows.get(3).isInstalled, "not there");
        l.onto(rows, true);
        check("/x.png".equals(e.favicon) && "".equals(rows.get(3).favicon), "the installed one's picture, in the Store");
        PkgList.NONE.onto(rows, true);
        check(!e.isInstalled && "".equals(e.installed) && !e.opens && "".equals(e.favicon), "uninstall clears");
    }

    private static void olderIn() {
        PkgList l = new PkgList(LIST);
        StoreList.Entry e = row("demo.sound"), own = row("usb-handler"), bad = row("wifi"), not = row("new");
        List<StoreList.Entry> none = new ArrayList<StoreList.Entry>(), rows = Arrays.asList(own, bad, not, e);
        for (StoreList.Entry x : rows) x.compat = StoreList.FULL;
        check(StoreList.unseen(rows, l, none), "an update nobody has seen");
        check(!StoreList.unseen(rows, l, Arrays.asList(e)), "seen");
        check(!StoreList.unseen(Arrays.asList(own, bad, not), l, none), "NEMESIS's own, a damaged one and one that is not installed have none");
        StoreList.Entry before = row("demo.sound");
        before.version = "1.2";
        check(StoreList.unseen(rows, l, Arrays.asList(before)), "what was seen is what is in by now");
        e.compat = StoreList.NONE;
        check(!StoreList.unseen(rows, l, none), "not for this unit");
        e.compat = StoreList.FULL;
        e.version = "1.2";
        check(!StoreList.unseen(rows, l, none), "the same version");
    }

    public static void main(String[] args) throws Exception {
        onlyAfterAChange();
        noAnswer();
        oneAtATime();
        oneThatHangs();
        aList();
        ontoRows();
        olderIn();
        if (fails > 0) System.exit(1);
        System.out.println("installed logic: all checks passed");
    }
}
