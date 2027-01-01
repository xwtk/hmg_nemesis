package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Downloads and queued installs as rows: all of them in My Packages, a package's own on its page. */
final class Jobs {
    /** Why a failed job failed, by its output file: the rows are made with each look, so it is read once. */
    private static final Map<String, String> WHY = new HashMap<String, String>();
    /** nemesis install: LivePatch built it all and waits for a Try Anyway. */
    private static final int UNSURE = 28;
    /** And: it needs a newer NEMESIS. Retry works once that is there. */
    private static final int TOO_NEW = 24;

    private Jobs() {
    }

    /** The packages under way, or those that wait for the user (stopped). */
    static List<String> ids(Page p, boolean stopped) {
        return ids(p, Unit.jobs, stopped);
    }

    static List<String> ids(Context c, List<Queue.Job> jobs, boolean stopped) {
        List<String> out = new ArrayList<String>();
        for (Queue.Job j : jobs) if (j.active() != stopped) out.add(j.id);
        for (Downloads.Item it : downloads(c, jobs)) if ((it.state == Downloads.DL) != stopped) out.add(it.id);
        return out;
    }

    /** Whether e, on a USB drive, is what one that waits for the user installs. */
    static boolean stuck(Page p, StoreList.Entry e) {
        return stuck(p, Unit.jobs, e);
    }

    static boolean stuck(Context c, List<Queue.Job> jobs, StoreList.Entry e) {
        for (Queue.Job j : jobs) if (!j.active() && installs(e, j.id, j.from, j.version)) return true;
        for (Downloads.Item it : downloads(c, jobs))
            if (it.state != Downloads.DL && installs(e, it.id, it.local, it.version)) return true;
        return false;
    }

    /** The file's name is not enough: another one can be there by now, and other drives have the same names. */
    static boolean installs(StoreList.Entry e, String id, String from, String version) {
        return from.length() > 0 && StoreList.sameFile(from, e.localZip) && id.equals(e.id)
                && (version == null || version.equals(e.version));
    }

    /** Adds each to progress, or to stopped when it waits for the user. have: the ids installed now. */
    static void rows(Page p, Set<String> have, List<Row> progress, List<Row> stopped) {
        for (Downloads.Item it : downloads(p, Unit.jobs)) (it.state == Downloads.DL ? progress : stopped).add(download(p, it, have));
        Queue.Job running = Queue.running(Unit.jobs);
        for (Queue.Job j : Unit.jobs) (j.active() ? progress : stopped).add(job(p, j, j == running, have));
    }

    /** Those not in the queue yet: one being handed over is in both lists for a moment. */
    private static List<Downloads.Item> downloads(Context c, List<Queue.Job> jobs) {
        List<Downloads.Item> out = new ArrayList<Downloads.Item>();
        for (Downloads.Item it : Downloads.items(c)) {
            boolean handed = false;
            for (Queue.Job j : jobs) handed |= it.done && j.active() && j.id.equals(it.id);
            if (!handed) out.add(it);
        }
        return out;
    }

    private static Row row(String id, String name, String icon, String summary, boolean stopped) {
        Row r = new Row(Row.ROW, id, name, summary).icon(icon);
        // Why it stopped, in full
        r.tall = stopped;
        if (stopped) r.summaryColor = R.color.warn;
        return r;
    }

    /** The way out of a stopped one other than trying again. stays: a version is installed and is not touched. */
    private static void drop(Page p, Row r, boolean stays, Runnable run) {
        r.act(p.getString(stays ? R.string.dismiss : R.string.remove), Btn.PLAIN, run);
    }

    private static Row download(final Page p, final Downloads.Item it, Set<String> have) {
        final boolean stopped = it.state != Downloads.DL;
        int pct = -2;
        String s;
        if (it.state == Downloads.FAILED) {
            s = it.error;
        } else if (it.state == Downloads.INTERRUPTED) {
            s = p.getString(R.string.download_interrupted);
        } else if (it.state == Downloads.ASK) {
            s = p.getString(R.string.waiting_confirm);
        } else if (it.waits) {
            s = p.getString(it.offline ? R.string.waiting_online : R.string.waiting_retry);
        } else if (it.done) {
            s = p.getString(R.string.queued);
        } else if (!it.started) {
            s = p.getString(R.string.waiting_download);
        } else {
            long cur = it.fetch.got, max = it.fetch.size;
            pct = max > 0 ? (int) Math.min(100, cur * 100 / max) : -1;
            s = p.getString(R.string.downloading) + "  " + (max > 0 ? mb(cur) + " of " + mb(max) : mb(cur));
        }
        Row r = row(it.id, it.name, it.favicon.length() > 0 ? it.favicon : Icons.forId(it.id), s, stopped);
        r.from = it.local;
        r.version = it.version;
        r.pct = pct;
        if (pct >= 0) r.value = pct + "%";
        if (stopped) {
            r.act(p.getString(it.state == Downloads.ASK ? R.string.resume : R.string.retry), Btn.PLAIN, new Runnable() {
                public void run() {
                    if (it.state == Downloads.ASK) Downloads.ask(p, it);
                    else Downloads.resume(p, it.group);
                    p.poll();
                }
            });
        }
        Runnable drop = new Runnable() {
            public void run() {
                Downloads.drop(p, it.group);
                p.poll();
            }
        };
        if (stopped) drop(p, r, have.contains(it.id), drop);
        // Once handed to the queue the zip is not ours to cancel.
        else if (!it.done) r.act(Glyph.CLOSE, p.getString(R.string.cancel), drop);
        return r;
    }

    static String mb(long bytes) {
        if (bytes > 0 && bytes < 104858) return (bytes + 1023) / 1024 + " KB"; // not "0.0 MB"
        boolean gb = bytes >= 1L << 30;
        return String.format(java.util.Locale.US, gb ? "%.1f GB" : "%.1f MB", bytes / (gb ? 1073741824.0 : 1048576.0));
    }

    private static Row job(final Page p, final Queue.Job j, boolean running, Set<String> have) {
        boolean uninstall = "uninstall".equals(j.action);
        // rebuild: an uninstall had no room to build files that this package changes too
        final boolean repair = "repair".equals(j.action), rebuild = "rebuild".equals(j.action);
        boolean interrupted = "interrupted".equals(j.state), had = have.contains(j.id) && !j.first;
        String s, count = "";
        int pct = -2;
        boolean moving = false;
        if (repair && !j.active()) {
            s = p.getString(R.string.lp_damaged);
        } else if (interrupted) {
            s = p.getString(j.unclean ? R.string.interrupted_unclean : rebuild ? R.string.changes_missing : R.string.interrupted);
        } else if ("failed".equals(j.state)) {
            File f = Queue.out(j);
            String key = f.getPath() + f.lastModified() + j.rc + had;
            s = WHY.get(key);
            if (s == null) WHY.put(key, s = failReason(p, j, Queue.read(f, 65536), had));
        } else if (!running) {
            s = p.getString(uninstall ? R.string.queued_uninstall : R.string.queued);
        } else {
            String status = Queue.firstLine(new File(Queue.SESSION, "ui.status"));
            s = status != null && status.length() > 0 ? status : p.getString(uninstall ? R.string.uninstalling
                    : "restore".equals(j.action) ? R.string.restoring
                    : had ? R.string.updating : R.string.installing);
            moving = true;
            int[] at = progress(Queue.firstLine(new File(Queue.SESSION, "ui.progress")));
            pct = at == null ? -1 : at[0];
            count = count(at);
        }
        Row r = row(j.id, j.name, Icons.forId(j.id), s, !j.active());
        if (moving) r.summary = Dots.after(s, r.dots = Dots.now());
        r.from = j.from;
        r.version = j.version;
        r.pct = pct;
        r.value = count;
        // With its state: what went wrong with a button is not said of the job once that has moved on.
        final String seq = String.valueOf(j.seq), key = "job " + seq + j.state;
        if (!running) {
            p.trouble(r, key);
            // The other sign of a stopped one
            r.tall = !j.active();
        }
        if (!j.active()) {
            final boolean risk = j.rc == 20, unsure = j.rc == UNSURE;
            r.act(p.getString(unsure ? R.string.try_anyway : risk ? R.string.install_anyway : R.string.retry),
                    risk || unsure ? Btn.RISK : Btn.PLAIN, new Runnable() {
                public void run() {
                    if (unsure) p.startActivity(new Intent(p, DialogActivity.class).putExtra("nemesis_mode", "confirm_try")
                            .putExtra("nemesis_name", j.name).putExtra("nemesis_seq", seq));
                    else if (risk) p.cli(key, R.string.result_fail, null, "queue", "resume", seq, "--accept-risk");
                    else p.cli(key, R.string.result_fail, null, "queue", "resume", seq);
                }
            });
        }
        Runnable drop = new Runnable() {
            public void run() {
                if (repair) askRemove(p, j);
                else p.cli(key, R.string.result_fail, null, "queue", "delete", seq);
            }
        };
        if (!j.active()) drop(p, r, have.contains(j.id) && !repair, drop);
        else if (!"running".equals(j.state)) r.act(Glyph.CLOSE, p.getString(R.string.cancel), drop);
        return r;
    }

    /** Dropping a repair uninstalls the package, so that is asked first. */
    private static void askRemove(Page p, Queue.Job j) {
        p.startActivity(new Intent(p, DialogActivity.class).putExtra("nemesis_mode", "confirm_uninstall")
                .putExtra("nemesis_id", j.id).putExtra("nemesis_seq", String.valueOf(j.seq))
                .putExtra("nemesis_message", p.getString(R.string.confirm_uninstall).replace("%s", j.name)));
    }

    /** ui.progress is "type max cur": type 0 is a percent, else cur of max. {percent, cur, max}, with max 0
     *  for a percent; null when there is none. */
    static int[] progress(String line) {
        String[] t = line == null ? new String[0] : line.split("\\s+");
        if (t.length < 3) return null;
        try {
            int type = Integer.parseInt(t[0]), max = Integer.parseInt(t[1]), cur = Integer.parseInt(t[2]);
            if (type == 0) return new int[] {Math.max(0, Math.min(100, cur)), 0, 0};
            if (max <= 0) max = 1;
            cur = Math.max(0, Math.min(max, cur));
            return new int[] {(int) (cur * 100L / max), cur, max};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Those in words: "40%", or "3/12". */
    static String count(int[] at) {
        return at == null ? "" : at[2] == 0 ? at[0] + "%" : at[1] + "/" + at[2];
    }

    /** What failed, then why in a few words (the popups say it in full). had: the package was installed before. */
    private static String failReason(Page p, Queue.Job j, String out, boolean had) {
        if (j.rc == UNSURE) return p.getString(R.string.row_unsure);
        String what = p.getString("uninstall".equals(j.action) ? R.string.failed_uninstall
                : "restore".equals(j.action) ? R.string.failed_restore
                : "rebuild".equals(j.action) ? R.string.changes_missing : had ? R.string.failed_update : R.string.failed_install);
        List<String> deps = InstallPlan.names(out, "dependent "), conflicts = InstallPlan.names(out, "conflict "),
                unmet = DepPlan.unmet(out);
        String why;
        if (j.rc == 20) why = p.getString(R.string.row_risk);
        else if (j.rc == TOO_NEW) why = p.getString(R.string.row_too_new);
        else if (j.rc == 4 && !deps.isEmpty()) why = p.getString(R.string.row_needed_by).replace("%s", quoted(deps));
        else if (!conflicts.isEmpty()) why = p.getString(R.string.row_conflict).replace("%s", quoted(conflicts));
        else if (!deps.isEmpty()) why = p.getString(R.string.row_blocked).replace("%s", quoted(deps));
        else if (j.rc == 22 && !unmet.isEmpty()) why = p.getString(R.string.row_needs).replace("%s", TextUtils.join(", ", unmet));
        else why = Queue.lastLine(out);
        return why.length() > 0 ? what + ": " + unbroken(why) : what;
    }

    /** Where the row wraps, a quoted name stays in one piece. */
    private static String unbroken(String s) {
        StringBuilder sb = new StringBuilder(s);
        boolean in = false;
        for (int i = 0; i < sb.length(); i++) {
            if (sb.charAt(i) == '"') in = !in;
            else if (in && sb.charAt(i) == ' ') sb.setCharAt(i, '\u00a0');
        }
        return sb.toString();
    }

    private static String quoted(List<String> names) {
        StringBuilder sb = new StringBuilder();
        for (String n : names) sb.append(sb.length() > 0 ? ", \"" : "\"").append(n).append('"');
        return sb.toString();
    }

    /** An installed package's page, opened from the section on screen. */
    static void openPackage(Page p, String id) {
        p.startActivity(new Intent(p, PackageActivity.class).putExtra("nemesis_id", id).putExtra("section", p.section));
    }
}
