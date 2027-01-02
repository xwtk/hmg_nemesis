package com.nemesis.manager;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** The native install queue, read straight from its 0644 job files. */
final class Queue {
    static final String DIR = "/data/nemesis/queue";
    static final String SESSION = "/data/nemesis/usb-session";

    static final class Job {
        int seq;
        String action = "";
        String id = "";
        String name = "";
        String state = "";
        /** The zip it was given, when that is not one of ours. */
        String from = "";
        /** The version of that; null from a NEMESIS that does not say. */
        String version;
        int rc;
        boolean unclean;

        boolean active() {
            return "queued".equals(state) || "running".equals(state);
        }
    }

    private Queue() {
    }

    /** All jobs in seq order. */
    static List<Job> list() {
        List<Job> out = new ArrayList<Job>();
        String[] names = new File(DIR).list();
        if (names == null) return out;
        Arrays.sort(names);
        for (int i = 0; i < names.length; i++) {
            if (!names[i].endsWith(".job")) continue;
            Map<String, String> m = Cli.fields(read(new File(DIR, names[i]), 4096));
            Job j = new Job();
            try {
                j.seq = Integer.parseInt(names[i].substring(0, names[i].length() - 4));
                j.rc = Integer.parseInt(or(m.get("rc"), "0"));
            } catch (NumberFormatException e) {
                continue;
            }
            j.action = or(m.get("action"), "");
            // nemesis makes the file first and fills it in once it has copied the zip.
            if (j.action.length() == 0) continue;
            j.id = or(m.get("id"), "");
            j.name = or(m.get("name"), j.id);
            j.state = or(m.get("state"), "");
            j.from = or(m.get("from"), "");
            j.version = m.get("ver");
            j.unclean = "1".equals(m.get("unclean"));
            out.add(j);
        }
        return out;
    }

    /** Something is being installed or uninstalled, or waits for it. */
    static boolean busy() {
        for (Job j : list()) if (j.active()) return true;
        return false;
    }

    /** The same, for one package. */
    static boolean busy(String id) {
        for (Job j : list()) if (j.active() && j.id.equals(id)) return true;
        return false;
    }

    /** The packages that a job is putting in or taking off now: what they open can be away. A repair leaves it in place. */
    static Set<String> replaced() {
        Set<String> ids = new HashSet<String>();
        for (Job j : list()) if ("running".equals(j.state) && !"repair".equals(j.action)) ids.add(j.id);
        return ids;
    }

    /** Another one each time something was installed, updated or uninstalled: that changes the folder of the packages. */
    static String moved() {
        return new File("/data/nemesis/apps").lastModified() + " " + new File("/data/nemesis/packages.db").lastModified()
                + " " + Watch.apps;
    }

    /** The seq the runner is on now, or -1. ui.job is "<seq> <id>". */
    static int runningSeq() {
        String s = firstLine(new File(SESSION, "ui.job"));
        if (s == null) return -1;
        try {
            return Integer.parseInt(s.split("\\s+")[0]);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** An Android app can be away for now: something is busy, or an install or restore was cut off by a restart or
     *  failed. An update uninstalls the package's app first, and Retry installs it again. */
    static boolean unfinished() {
        for (Job j : list()) if (j.active() || "install".equals(j.action) || "restore".equals(j.action)) return true;
        return false;
    }

    /** What the job printed. */
    static File out(Job j) {
        // Not in the unit's language: Arabic would write the number in its own digits.
        return new File(DIR, String.format(Locale.US, "%08d.out", j.seq));
    }

    /** The last line of what a command or a job printed: why it failed. */
    static String lastLine(String text) {
        String[] lines = text.trim().split("\n");
        for (int i = lines.length - 1; i >= 0; i--) {
            String ln = lines[i].trim();
            if (ln.length() > 0) return ln;
        }
        return "";
    }

    static String firstLine(File f) {
        String s = read(f, 1024);
        if (s.length() == 0) return null;
        int nl = s.indexOf('\n');
        return (nl >= 0 ? s.substring(0, nl) : s).trim();
    }

    /** The end of the file when it is longer than cap. */
    static String read(File f, int cap) {
        try {
            FileInputStream in = new FileInputStream(f);
            try {
                long skip = f.length() - cap;
                if (skip > 0) in.skip(skip);
                byte[] buf = new byte[cap];
                int n, len = 0;
                while (len < cap && (n = in.read(buf, len, cap - len)) > 0) len += n;
                return new String(buf, 0, len, "UTF-8");
            } finally {
                in.close();
            }
        } catch (Throwable t) {
            return "";
        }
    }

    private static String or(String v, String d) {
        return v == null || v.length() == 0 ? d : v;
    }
}
