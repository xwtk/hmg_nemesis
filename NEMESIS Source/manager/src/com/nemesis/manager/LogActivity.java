package com.nemesis.manager;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One log at a time, at its end: NEMESIS's, logcat, or a package service's ("open" names it). */
public class LogActivity extends Page {
    private static final String NEMESIS = "nemesis";
    private static final String LOGCAT = "logcat";
    private static final File DIR = new File("/data/nemesis/logs");
    /** NEMESIS, LOGCAT, or "<pkg>/<svc>" of a per-service log. */
    private String current = NEMESIS;
    /** Package names by id, once read. */
    private Map<String, String> names = new HashMap<String, String>();

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (!open(LOGS, false, getString(R.string.logs), R.layout.log_tools, R.layout.log_body)) return;
        take(getIntent());
        if (saved != null) current = saved.getString("current", NEMESIS);
        boolean small = Ui.narrow(this);
        findViewById(R.id.btn_copy).setVisibility(small ? View.GONE : View.VISIBLE);
        findViewById(R.id.btn_clear).setVisibility(small ? View.GONE : View.VISIBLE);
        Btn menu = (Btn) findViewById(R.id.btn_menu);
        menu.setVisibility(small ? View.VISIBLE : View.GONE);
        menu.setText(Glyph.text(this, Glyph.MENU, 24, ""));
        ((Btn) findViewById(R.id.btn_copy)).setText(Glyph.text(this, Glyph.USB, 22, getString(R.string.copy_usb)));
        View.OnClickListener tools = new View.OnClickListener() {
            public void onClick(View v) {
                if (v.getId() == R.id.btn_source) sources();
                else if (v.getId() == R.id.btn_copy) copy();
                else if (v.getId() == R.id.btn_clear) askClear();
                else Ui.menu(v, new String[] {getString(R.string.copy_usb), getString(R.string.clear_log)}, -1, 240,
                        new Ui.Pick() {
                    public void at(int i) {
                        if (i == 0) copy();
                        else askClear();
                    }
                });
            }
        };
        for (int id : new int[] {R.id.btn_source, R.id.btn_copy, R.id.btn_clear, R.id.btn_menu})
            findViewById(id).setOnClickListener(tools);
        new Thread(new Runnable() {
            public void run() {
                final Map<String, String> m = new HashMap<String, String>();
                for (String[] p : PackageActivity.parseList(Cli.run("pkg-list"))) m.put(p[0], p[1]);
                ui(new Runnable() {
                    public void run() {
                        names = m;
                        name();
                    }
                });
            }
        }).start();
    }

    private void take(Intent i) {
        String key = i.getStringExtra("open");
        if (key != null) current = key;
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        take(i);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("current", current);
    }

    /** Also after the clear-log popup closes. */
    @Override
    protected void onResume() {
        super.onResume();
        if (findViewById(R.id.log_text) != null) load();
    }

    private void name() {
        ((Btn) findViewById(R.id.btn_source)).setText(Glyph.after(this, label(current), Glyph.DOWN, 22));
    }

    private String label(String key) {
        if (NEMESIS.equals(key)) return getString(R.string.log_nemesis);
        if (LOGCAT.equals(key)) return getString(R.string.log_logcat);
        String id = key.substring(0, key.indexOf('/')), name = names.get(id);
        int n = 0;
        for (String other : services()) if (other.startsWith(id + "/")) n++;
        return (name == null ? id : name) + (n > 1 ? ": " + key.substring(id.length() + 1) : "");
    }

    private void sources() {
        final List<String> keys = services();
        keys.add(0, NEMESIS);
        keys.add(1, LOGCAT);
        String[] items = new String[keys.size()];
        for (int i = 0; i < items.length; i++) items[i] = label(keys.get(i));
        Ui.menu(findViewById(R.id.btn_source), items, keys.indexOf(current), 350, new Ui.Pick() {
            public void at(int i) {
                current = keys.get(i);
                load();
            }
        });
    }

    private void askClear() {
        startActivity(new Intent(this, DialogActivity.class).putExtra("nemesis_mode", "confirm_clear_log")
                .putExtra("nemesis_id", current).putExtra("nemesis_message",
                        getString(R.string.confirm_clear_log).replace("%s", label(current))));
    }

    private void copy() {
        new Thread(new Runnable() {
            public void run() {
                final int msg = copyAll() ? R.string.copied : R.string.copy_fail;
                ui(new Runnable() {
                    public void run() {
                        Ui.toast(LogActivity.this, msg);
                    }
                });
            }
        }).start();
    }

    /** Empties one log: NEMESIS, LOGCAT or "<pkg>/<svc>". Writers append, so a running service keeps logging. */
    static boolean clear(String key) {
        if (LOGCAT.equals(key)) return Cli.runRc("log", "logcat", "-c") == 0;
        String script;
        if (NEMESIS.equals(key)) {
            script = "for f in /data/nemesis/nemesis.log /data/local/tmp/nemesis/nemesis.log; do"
                    + " [ -f $f ] && : > $f; done; true";
        } else if (key != null && key.matches("[A-Za-z0-9._-]+/[A-Za-z0-9._-]+") && !key.startsWith(".")) {
            String f = DIR + "/" + key + ".log";
            script = "[ -f " + f + " ] && : > " + f;
        } else {
            return false;
        }
        return Cli.runRc("root", "-c", script) == 0;
    }

    private void load() {
        name();
        final String src = current;
        new Thread(new Runnable() {
            public void run() {
                String dump;
                if (LOGCAT.equals(src)) {
                    dump = Cli.run("log", "logcat", "-d", "-v", "time", "-t", "1500");
                } else if (NEMESIS.equals(src)) {
                    dump = Cli.run("log", "dump");
                    if (dump == null || dump.trim().length() == 0) {
                        dump = readFile(new File("/data/nemesis/nemesis.log"));
                    }
                    if (dump == null || dump.trim().length() == 0) {
                        dump = readFile(new File("/data/local/tmp/nemesis/nemesis.log"));
                    }
                } else {
                    dump = Cli.run("log", "service", src);
                }
                if (dump == null || dump.trim().length() == 0) dump = getString(R.string.log_is_empty);
                final String text = dump;
                ui(new Runnable() {
                    public void run() {
                        if (!src.equals(current)) return;
                        ((TextView) findViewById(R.id.log_text)).setText(text);
                        final ScrollView sv = (ScrollView) findViewById(R.id.log_scroll);
                        sv.post(new Runnable() {
                            public void run() {
                                sv.fullScroll(View.FOCUS_DOWN);
                            }
                        });
                    }
                });
            }
        }).start();
    }

    /** "<pkg>/<svc>" for each .log under /data/nemesis/logs/<pkg>/<svc>.log, sorted. */
    static List<String> services() {
        List<String> out = new ArrayList<String>();
        File[] pkgs = DIR.listFiles();
        if (pkgs == null) return out;
        for (int i = 0; i < pkgs.length; i++) {
            File[] files = pkgs[i].listFiles();
            if (files == null) continue;
            for (int j = 0; j < files.length; j++) {
                String name = files[j].getName();
                if (!name.endsWith(".log")) continue;
                out.add(pkgs[i].getName() + "/" + name.substring(0, name.length() - 4));
            }
        }
        Collections.sort(out);
        return out;
    }

    static File file(String key) {
        return new File(DIR, key + ".log");
    }

    private boolean copyAll() {
        File dst = new File("/storage/usb0/NEMESIS-logs");
        boolean any = false;
        copyTree(DIR, dst);
        copyTree(new File("/data/local/tmp/nemesis/logs"), dst);
        if (copyFile(new File("/data/local/tmp/nemesis/nemesis.log"),
                new File(dst, "nemesis.log.tmp"))) any = true;
        if (copyFile(new File("/data/local/tmp/nemesis/nemesis.log.1"),
                new File(dst, "nemesis.log.tmp.1"))) any = true;
        /* The live daemon log, its rotated copy, and the package logs sit
         * beside logs/, not under it, so the tree walks above skip them. */
        File[] flat = new File("/data/nemesis").listFiles();
        if (flat != null) {
            for (int i = 0; i < flat.length; i++) {
                String n = flat[i].getName();
                if (!flat[i].isFile()) continue;
                if (!n.endsWith(".log") && !n.endsWith(".log.1")) continue;
                copyFile(flat[i], new File(dst, n));
            }
        }
        if (dst.isDirectory() && dst.list() != null && dst.list().length > 0) any = true;
        Cli.run("root", "-c", "sync"); // flushes the stick's directory entries and FAT, not just file data
        return any;
    }

    private void copyTree(File src, File dst) {
        if (src == null || !src.exists()) return;
        dst.mkdirs();
        File[] files = src.listFiles();
        if (files == null) return;
        for (int i = 0; i < files.length; i++) {
            File f = files[i];
            File t = new File(dst, f.getName());
            if (f.isDirectory()) copyTree(f, t);
            else copyFile(f, t);
        }
    }

    private boolean copyFile(File src, File dst) {
        try {
            if (!src.isFile()) return false;
            dst.getParentFile().mkdirs();
            FileInputStream in = new FileInputStream(src);
            FileOutputStream out = new FileOutputStream(dst);
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.getFD().sync(); // the data must reach the stick, not just this process's buffer
            in.close();
            out.close();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private String readFile(File src) {
        try {
            if (!src.isFile()) return "";
            FileInputStream in = new FileInputStream(src);
            byte[] buf = new byte[(int) src.length()];
            int n = in.read(buf);
            in.close();
            if (n <= 0) return "";
            return new String(buf, 0, n, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }
}
