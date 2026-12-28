package com.nemesis.manager;

import java.util.List;

/** Host driver for TapUnlock and DevStatus. Not packaged into the Manager APK. */
public class DevModeRun {
    private static int failed;

    public static void main(String[] args) {
        tenTapsReveal();
        countdownStartsAtFourth();
        gapResets();
        gapClearsCountdown();
        revealStartsOver();
        resetStartsOver();
        statusParses();
        recordStateFollowsStream();
        basename();
        afterRestartKeys();
        if (failed != 0) {
            System.err.println("FAIL: " + failed + " dev-mode checks");
            System.exit(1);
        }
        System.out.println("ALL DEV MODE TESTS PASSED");
    }

    private static void check(boolean ok, String what) {
        if (!ok) {
            failed++;
            System.err.println("FAIL: " + what);
        }
    }

    private static void tenTapsReveal() {
        TapUnlock t = new TapUnlock();
        for (int i = 1; i <= 9; i++) check(t.tap(i * 100L) == i, "tap " + i + " counts");
        check(t.tap(1000L) == 0, "tenth tap reveals");
    }

    private static void countdownStartsAtFourth() {
        TapUnlock t = new TapUnlock();
        for (int i = 0; i < 3; i++) check(!t.countdown(i), "no countdown at " + i);
        check(t.countdown(4), "countdown at 4");
        check(t.countdown(9), "countdown at 9");
        check(!t.countdown(10), "no countdown at 10");
        check(t.remaining(4) == 6, "6 more after 4");
        check(t.remaining(9) == 1, "1 more after 9");
        check(t.remaining(0) == 10, "10 from zero");
    }

    private static void gapResets() {
        TapUnlock t = new TapUnlock();
        check(t.tap(1000L) == 1, "first");
        check(t.tap(1000L + TapUnlock.GAP_MS) == 2, "exactly 2 s stays in the run");
        check(t.tap(1000L + 2 * TapUnlock.GAP_MS + 1) == 1, "more than 2 s starts over");
    }

    private static void gapClearsCountdown() {
        TapUnlock t = new TapUnlock();
        for (int i = 0; i < 4; i++) t.tap(i * 100L);
        check(t.countdown(4), "at 4");
        check(t.tap(400L + TapUnlock.GAP_MS + 1) == 1, "gap clears a partial count");
    }

    private static void revealStartsOver() {
        TapUnlock t = new TapUnlock();
        for (int i = 1; i <= 9; i++) t.tap(i * 100L);
        check(t.tap(1000L) == 0, "reveals");
        check(t.tap(1100L) == 1, "next tap starts at 1");
    }

    private static void resetStartsOver() {
        TapUnlock t = new TapUnlock();
        t.tap(0L);
        t.tap(10L);
        t.tap(20L);
        t.reset();
        check(t.tap(40L) == 1, "reset drops the count");
    }

    private static void statusParses() {
        String out = "wifi=on\nadb_usb=off\nadb_tcp=on\nlogcat=on\nstream=on\n"
                + "stream_state=recording\nstream_path=/storage/usb0/NEMESIS-logs-20261228-091500\n"
                + "active=on\n";
        DevStatus s = DevStatus.parse(out);
        check(s.wifiOn(), "wifi on");
        check(!s.adbUsbOn(), "adb usb off");
        check(s.adbTcpOn(), "adb tcp on");
        check(s.logcatOn(), "logcat on");
        check(s.streamOn(), "stream on");
        check(s.active, "active on");
        check("recording".equals(s.recordState()), "recording state");
        check("/storage/usb0/NEMESIS-logs-20261228-091500".equals(s.streamPath), "stream path kept");

        DevStatus empty = DevStatus.parse(null);
        check(!empty.active && !empty.streamOn() && !empty.wifiOn(), "null is all off");
        check(DevStatus.OFF.equals(empty.recordState()), "null stream is off");

        DevStatus spaced = DevStatus.parse(" wifi = on \n active = off \n");
        check(spaced.wifiOn() && !spaced.active, "spaces trimmed, explicit active kept");

        DevStatus inferred = DevStatus.parse("wifi=on\n");
        check(inferred.active, "active inferred when the key is missing");
    }

    private static void recordStateFollowsStream() {
        check(DevStatus.OFF.equals(DevStatus.parse("stream=off\nstream_state=recording\n").recordState()),
                "off wins over state");
        check("waiting".equals(DevStatus.parse("stream=on\nstream_state=waiting\n").recordState()), "waiting");
        check("recording".equals(DevStatus.parse("stream=on\nstream_state=recording\n").recordState()), "recording");
        check("low_space".equals(DevStatus.parse("stream=on\nstream_state=low_space\n").recordState()), "low space");
        check("waiting".equals(DevStatus.parse("stream=on\nstream_state=off\n").recordState()), "on without state waits");
    }

    private static void basename() {
        check("NEMESIS-diag-20261228-091500".equals(
                DevStatus.basename("/storage/usb0/NEMESIS-diag-20261228-091500")), "full path");
        check("b".equals(DevStatus.basename("/a/b/")), "trailing slash");
        check("file.txt".equals(DevStatus.basename("file.txt")), "bare name");
        check("".equals(DevStatus.basename("")), "empty");
        check("".equals(DevStatus.basename("/")), "root");
        check("".equals(DevStatus.basename(null)), "null");
    }

    private static void afterRestartKeys() {
        DevStatus s = DevStatus.parse("wifi=on\nadb_usb=off\nadb_tcp=on\nlogcat=on\nstream=on\n");
        List<String> keys = s.afterRestartKeys();
        check(keys.size() == 3, "three after-restart keys");
        check("wifi".equals(keys.get(0)) && "adb_tcp".equals(keys.get(1)) && "logcat".equals(keys.get(2)),
                "after-restart key order");
        DevStatus none = DevStatus.parse("stream=on\nactive=on\n");
        check(none.afterRestartKeys().isEmpty(), "no after-restart keys");
    }
}
