package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;

public class Cli {
    public static class Result {
        public int rc;
        public String out;

        Result(int rc, String out) {
            this.rc = rc;
            this.out = out != null ? out : "";
        }
    }

    interface Lines {
        void line(String s);
    }

    public static Result exec(String... args) {
        return exec(null, args);
    }

    /** Same as exec, and each output line also goes to cb as it arrives. */
    public static Result exec(Lines cb, String... args) {
        Process p = null;
        try {
            String[] cmd = new String[args.length + 1];
            cmd[0] = "/system/xbin/nemesis";
            System.arraycopy(args, 0, cmd, 1, args.length);
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            p = pb.start();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            ByteArrayOutputStream line = new ByteArrayOutputStream();
            InputStream in = p.getInputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
                if (cb == null) continue;
                for (int i = 0; i < n; i++) {
                    if (buf[i] != '\n') {
                        line.write(buf[i]);
                        continue;
                    }
                    cb.line(line.toString("UTF-8"));
                    line.reset();
                }
            }
            int rc = p.waitFor();
            return new Result(rc, bos.toString("UTF-8"));
        } catch (Exception e) {
            return new Result(1, "ERR " + e.getMessage());
        } finally {
            if (p != null) {
                close(p.getInputStream());
                close(p.getOutputStream());
                close(p.getErrorStream());
            }
        }
    }

    private static void close(Closeable c) {
        try {
            c.close();
        } catch (IOException ignored) {
        }
    }

    public static String run(String... args) {
        return exec(args).out;
    }

    /** As much as is shown of what a script printed. */
    private static final int SAID = 4000;

    /** Launch. When all it does is open a screen of an app Android has, the screen is opened from here, without
     *  pkg-launch and the start of am; anything else, and a screen this app may not open, goes through pkg-launch. */
    static Result launch(Context c, String id) {
        Intent screen = AppList.screen(c, id);
        if (screen != null) {
            try {
                c.startActivity(screen);
                return new Result(0, "");
            } catch (RuntimeException e) {
                // Not exported, say: am opens it as root.
            }
        }
        return launch(id);
    }

    /** pkg-launch, with only what the package's script printed, or why it did not launch: without nemesis's own ok
     *  line and am's word that the app was open already. am ends well also when there is no such screen. */
    static Result launch(String id) {
        Result r = exec("pkg-launch", id);
        StringBuilder sb = new StringBuilder();
        for (String line : r.out.replace("ok launched " + id, "").split("\n"))
            if (!line.startsWith("Warning: Activity not started")) sb.append(line).append('\n');
        String s = sb.toString().trim();
        if (s.length() > SAID) {
            // Its end, from a whole line on when there is one.
            int from = s.length() - SAID, line = s.indexOf('\n', from);
            s = "\u2026\n" + s.substring(line < 0 ? from : line + 1);
        }
        return new Result(r.rc == 0 && noScreen(s) ? 1 : r.rc, s);
    }

    /** am's answer says that nothing was opened. */
    static boolean noScreen(String out) {
        return ("\n" + out).contains("\nError: Activity");
    }

    /** key=value lines from usb-info and pkg-info. */
    public static java.util.Map<String, String> fields(String out) {
        java.util.HashMap<String, String> m = new java.util.HashMap<String, String>();
        if (out == null) return m;
        String[] lines = out.split("\n");
        for (int i = 0; i < lines.length; i++) {
            int eq = lines[i].indexOf('=');
            if (eq > 0) m.put(lines[i].substring(0, eq).trim(), lines[i].substring(eq + 1).trim());
        }
        return m;
    }

    public static int runRc(String... args) {
        return exec(args).rc;
    }
}
