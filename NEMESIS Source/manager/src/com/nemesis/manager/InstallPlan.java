package com.nemesis.manager;

import android.content.Context;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * An install, an update or Update all, worked out before anything is downloaded or changed: what goes in
 * along with it, and what forbids it. Asks the CLI and may ask the portal: not on the main thread.
 */
final class InstallPlan {
    /** One group for each package asked for, what it needs before it. Empty: nothing can be installed. */
    final List<List<StoreList.Entry>> groups = new ArrayList<List<StoreList.Entry>>();
    /** Why not, or null for no better reason than that it failed. */
    String refused;
    /** The question when more goes in than was asked for; null when there is nothing to ask. */
    String ask;
    /** Made for Update all. left: what to say of the packages it leaves out, or null. */
    boolean all;
    String left;
    /** The user accepted the risk of the package itself (not of what it needs). */
    boolean risk;

    private InstallPlan() {
    }

    static InstallPlan refused(String why) {
        InstallPlan p = new InstallPlan();
        p.refused = why;
        return p;
    }

    /** main: a Store row, or a zip on the stick, which is read here. */
    static InstallPlan one(Context c, StoreList.Entry main, boolean risk) {
        if (main.localZip.length() > 0) {
            Cli.Result info = Cli.exec("pkg-info", main.localZip);
            Map<String, String> m = Cli.fields(info.out);
            if (m.get("id") != null) main.id = m.get("id");
            if (main.name.length() == 0 && m.get("name") != null) main.name = m.get("name");
            main.depends = m.get("depends");
            main.version = m.get("package-version") != null ? m.get("package-version") : "";
            main.isInstalled = "1".equals(m.get("installed"));
            String clash = blocked(c, info.out, main.name);
            if (clash != null) return refused(clash);
        }
        String banned = blacklisted(main);
        if (banned != null) return refused(banned);
        PkgUpdates.Source source = new PkgUpdates.Source(c);
        DepPlan deps = DepPlan.of(main.id, main.depends, source);
        // Already downloading or queued from an earlier request: it installs first (Downloads.flush).
        Set<String> busy = Downloads.busy(c);
        for (int k = deps.steps.size() - 1; k >= 0; k--) if (busy.contains(deps.steps.get(k).id)) deps.steps.remove(k);
        for (StoreList.Entry e : deps.steps) {
            banned = blacklisted(e);
            if (banned != null) return refused(banned);
        }
        if (!deps.conflicts.isEmpty()) {
            List<String> names = new ArrayList<String>();
            for (String id : deps.conflicts) {
                String n = Cli.fields(Cli.run("pkg-info", id)).get("name");
                names.add(n != null ? n : id);
            }
            return refused(named(c, R.string.install_conflict, main.name, bullets(names)));
        }
        if (!deps.missing.isEmpty() && source.offline)
            return refused(c.getString(R.string.store_offline) + "\n\n" + c.getString(R.string.install_offline).replace("%s", main.name));
        if (!deps.missing.isEmpty()) return refused(named(c, R.string.deps_unmet, main.name, bullets(deps.missing)));
        InstallPlan p = new InstallPlan();
        p.risk = risk;
        p.add(deps.steps, main);
        if (!deps.steps.isEmpty()) p.ask = named(c, R.string.confirm_deps, main.name, bullets(lines(c, deps.steps)));
        return p;
    }

    /** Every update there is now, on a USB drive (usb) or in the Store, each as one press on Update would have it.
     *  named: the ids the question listed (null: all); one stuck under Needs attention is not in it. drive: which of
     *  them were the USB drive's copy of the Store's version. One that cannot be updated (a conflict, a missing need,
     *  blacklisted) is left out and named. */
    static InstallPlan all(Context c, boolean usb, String[] named, boolean[] drive) {
        InstallPlan p = new InstallPlan();
        p.all = true;
        Set<String> claimed = Downloads.busy(c);
        Set<String> asked = named == null ? null : new HashSet<String>(Arrays.asList(named)), local = new HashSet<String>();
        for (int k = 0; asked != null && drive != null && k < Math.min(named.length, drive.length); k++)
            if (drive[k]) local.add(named[k]);
        boolean busy = false;
        List<String> skipped = new ArrayList<String>(), extra = new ArrayList<String>();
        // The drive as it is now: it may be out since the question. With all of them on it the Store is not asked.
        Stick stick = usb || !local.isEmpty() ? Stick.read() : null;
        List<StoreList.Entry> there = usb ? stick.updates : asked != null && local.size() == asked.size() ? onDrive(local) : null;
        PkgUpdates.Found found = there == null ? PkgUpdates.find(c) : new PkgUpdates.Found();
        if (there != null) found.updates = there;
        PkgUpdates.Source source = new PkgUpdates.Source(c);
        for (StoreList.Entry main : found.updates) {
            if (asked != null && !asked.contains(main.id)) continue;
            // While the drive still has that copy, it goes in from there.
            StoreList.Entry here = usb || !local.contains(main.id) ? null : Stick.copyOf(main);
            if (here != null && new File(here.localZip).isFile()) main = here;
            if (claimed.contains(main.id)) {
                busy = true;
                continue;
            }
            String info = main.localZip.length() > 0 ? Cli.exec("pkg-info", main.localZip).out : "";
            // Another install can have ended since the stick was read, also while the question was up.
            Map<String, String> m = Cli.fields(info);
            String have = m.get("installed-version");
            if ("0".equals(m.get("installed")) || have != null && UpdateRule.compare(main.version, have) <= 0) continue;
            // A stick's zip: installed packages may not take this version (Update would say so).
            boolean bad = blocked(c, info, main.name) != null || blacklisted(main) != null;
            DepPlan deps = bad ? null : DepPlan.of(main.id, main.depends, source);
            if (deps != null) {
                bad = !deps.conflicts.isEmpty() || !deps.missing.isEmpty();
                for (int k = deps.steps.size() - 1; k >= 0 && !bad; k--) {
                    StoreList.Entry d = deps.steps.get(k);
                    if (claimed.contains(d.id) || d.id.equals(main.id)) deps.steps.remove(k);
                    else bad = blacklisted(d) != null;
                }
            }
            if (bad) {
                skipped.add(main.name);
                continue;
            }
            extra.addAll(lines(c, deps.steps));
            for (StoreList.Entry e : p.add(deps.steps, main)) claimed.add(e.id);
        }
        skipped.addAll(found.unread);
        if (p.groups.isEmpty()) {
            p.refused = found.silent || source.offline ? c.getString(R.string.store_offline) + "\n\n" + c.getString(R.string.details_failed_sum)
                    : skipped.isEmpty() ? c.getString(busy ? R.string.update_all_busy : R.string.updates_empty)
                    : c.getString(R.string.update_all_none).replace("%s", bullets(skipped));
            return p;
        }
        if (!skipped.isEmpty()) p.left = c.getString(R.string.update_all_skipped).replace("%s", bullets(skipped));
        if (!extra.isEmpty())
            p.ask = c.getString(R.string.update_all_deps).replace("%s", bullets(extra)) + (p.left != null ? "\n\n" + p.left : "");
        return p;
    }

    /** The USB drive's copies of the Store's updates of ids; null when one of them is not on it any more. */
    private static List<StoreList.Entry> onDrive(Set<String> ids) {
        List<StoreList.Entry> out = new ArrayList<StoreList.Entry>();
        for (StoreList.Entry up : PkgUpdates.left) {
            StoreList.Entry e = ids.contains(up.id) ? Stick.copyOf(up) : null;
            if (e != null) out.add(e);
        }
        return out.size() == ids.size() ? out : null;
    }

    private List<StoreList.Entry> add(List<StoreList.Entry> needs, StoreList.Entry main) {
        List<StoreList.Entry> g = new ArrayList<StoreList.Entry>(needs);
        g.add(main);
        groups.add(g);
        return g;
    }

    /** "Name 1.2", and the version it replaces. */
    private static List<String> lines(Context c, List<StoreList.Entry> needs) {
        List<String> out = new ArrayList<String>();
        for (StoreList.Entry e : needs) {
            String line = (e.name + " " + e.version).trim();
            out.add(e.isInstalled ? line + c.getString(R.string.deps_update_from).replace("%s", e.installed) : line);
        }
        return out;
    }

    /** NEMESIS's message when e's version is on its blacklist (nemesis blacklist), else null.
     *  No version known yet: the install checks the zip's own and refuses it (exit 27). */
    private static String blacklisted(StoreList.Entry e) {
        if (e.version == null || e.version.length() == 0) return null;
        Cli.Result r = Cli.exec("blacklist", e.id, e.version, e.name.length() > 0 ? e.name : e.id);
        String msg = r.out.trim();
        return r.rc == 1 && msg.length() > 0 ? msg : null;
    }

    /** Why the installed packages do not take this zip, from pkg-info's output; null when they do. */
    private static String blocked(Context c, String out, String name) {
        String conflicts = namesAfter(out, "conflict ");
        if (conflicts != null) return named(c, R.string.install_conflict, name, conflicts);
        String dependents = namesAfter(out, "dependent ");
        return dependents == null ? null : named(c, R.string.update_blocked, name, dependents);
    }

    static String named(Context c, int res, String name, String list) {
        return c.getString(res).replace("%n", name).replace("%s", list);
    }

    static String bullets(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (String s : items) sb.append("\n• ").append(s);
        return sb.toString();
    }

    /** The names in the "<prefix><id>|<name>" lines of native output. */
    static List<String> names(String out, String prefix) {
        List<String> names = new ArrayList<String>();
        for (String line : (out == null ? "" : out).split("\n")) {
            line = line.trim();
            if (line.startsWith(prefix)) names.add(nameIn(line.substring(prefix.length())));
        }
        return names;
    }

    /** The same as bullets, or null when there are none. */
    static String namesAfter(String out, String prefix) {
        List<String> names = names(out, prefix);
        return names.isEmpty() ? null : bullets(names);
    }

    /** The name in "<id>|<name>", or the id when it has none. */
    static String nameIn(String s) {
        int bar = s.indexOf('|');
        return bar < 0 ? s : bar + 1 < s.length() ? s.substring(bar + 1) : s.substring(0, bar);
    }
}
