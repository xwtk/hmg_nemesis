package com.nemesis.manager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Where a package stands, worked out once from what is known of it (Known): what its page says, in which order, and what
 *  there is to do with it. The page (PackageActivity) finds the words and draws it. No Android. */
final class PkgState {
    /** Its job in the queue, or its download: it can still be called back, it is at work, or it waits for the user. */
    enum Job { NONE, WAITS, RUNS, STOPPED }

    /** What the portal or the zip says of the offer, over what its row had: not asked for, on its way, there, or it did
     *  not come. */
    enum Details { NONE, LOADING, KNOWN, FAILED }

    /** What the page is made of, but for its left side and the facts at its end. OTHER: the version that is not the
     *  installed one. SETTINGS: with their head; DETAILS: the head of what comes after them. */
    enum Part { JOB, DAMAGED, SAID, OTHER, WARNING, FAILED, SETTINGS, AUTO_LAUNCH, DETAILS, SHOTS, ABOUT, NEWS, NEEDS, FEEDBACK, LOADING }

    enum Act { INSTALL, REINSTALL, ANYWAY, UPDATE, DOWNGRADE, RESTORE, LAUNCH, UNINSTALL, CANCEL, BUSY, LOG }

    /** What repairs a damaged one. UNFIT: there is only one that is not made for this unit, or needs a newer NEMESIS, and
     *  the warning tells of that. */
    enum Cure { NONE, STORE, DRIVE, UNFIT }

    static final class Button {
        final Act act;
        /** What the page is for. */
        final boolean main;
        /** false: shown faint. */
        final boolean on;

        Button(Act act, boolean main, boolean on) {
            this.act = act;
            this.main = main;
            this.on = on;
        }
    }

    /** What there is to go by. */
    static final class Known {
        /** "" for a zip on a USB drive that has not been read yet. */
        String id;
        /** pkg-info of the installed one; null when it is not installed. */
        Map<String, String> have;
        /** Why that one does not quite fit this unit. */
        String reasons = "";
        /** What the Store or a USB drive has to offer: what the page is about, or what goes over the installed one. Null
         *  when neither is known to have it. */
        StoreList.Entry offer;
        Details details = Details.NONE;
        Job job = Job.NONE;
        /** Its log, the last written one when it has several; and its Android app, when it has one that opens by itself. */
        String log, app;
        /** When this version was installed, and what its folder holds; 0 until that is added up. */
        long since, space;
        /** There is something its script said, a setting to show, feedback in the Store; and the page may have screenshots. */
        boolean said, settings, feedback, shots;

        Known(String id) {
            this.id = id;
        }

        /** What the list of packages says of it (p; null when it is not in there), until pkg-info has answered. */
        static Known of(String id, PkgList.Pkg p) {
            Known k = new Known(id);
            if (p == null) return k;
            k.have = new HashMap<String, String>();
            k.have.put("name", p.name);
            k.have.put("installed-version", p.version);
            k.have.put("short-desc", p.shortDesc);
            k.have.put("favicon", p.favicon);
            k.have.put("type", p.app ? "application" : "");
            k.have.put("locked", p.locked ? "1" : "0");
            k.have.put("damaged", p.damaged ? "1" : "0");
            return k;
        }

        /** Installed, but its files are missing or cannot be read: there is only its name. */
        boolean damaged() {
            return have != null && "1".equals(have.get("damaged"));
        }

        /** Installed, and not damaged. */
        boolean whole() {
            return have != null && !damaged();
        }

        /** The version from before a stopped update is still on the unit. */
        boolean kept() {
            return damaged() && "1".equals(have.get("kept"));
        }

        /** The installed version; "" while that cannot be told. */
        String version() {
            return have == null ? "" : get("installed-version", "");
        }

        String name() {
            return have != null ? get("name", id) : offer == null ? id : offer.name;
        }

        private String get(String key, String other) {
            return or(have.get(key), other);
        }
    }

    /** What it was worked out from. */
    final StoreList.Entry offer;
    /** Installed. A damaged one shows as what there is to repair it with. */
    final boolean in;
    final boolean loading;
    final String name;
    /** The version line, "" for none, and the newer one it can be replaced with, or "". */
    final String version, newer;
    /** It is said to be damaged: not while a job of it is there, which may be what repairs it. */
    final boolean damaged, kept;
    final Cure cure;
    /** The tag, one of StoreList's four. */
    final int fit;
    /** The warning: it is not made for this unit (else that is not sure), it does not say what it is made for, and why. */
    final boolean unfit, unsaid;
    /** Of an unfit one: the only reason is that NEMESIS is too old for it. */
    final boolean tooNew;
    final String reasons;
    final String about, news;
    /** {name, version spec} of each package it needs, and of each it cannot be installed with. */
    final List<String[]> needs = new ArrayList<String[]>(), conflicts = new ArrayList<String[]>();
    /** The offer's; "" when that is an older version, whose date is not the installed one's. */
    final String published;
    /** In bytes; 0 or less while that is not known. */
    final long size;
    final List<Part> parts = new ArrayList<Part>();
    /** From the top down, null for none; log is apart from them, over the list. */
    final Button first, second, third, log;

    PkgState(Known k) {
        StoreList.Entry e = offer = k.offer;
        loading = k.details == Details.LOADING;
        boolean failed = !loading && k.details == Details.FAILED, idle = k.job == Job.NONE;
        in = k.whole();
        name = k.name();
        damaged = k.damaged() && idle;
        kept = k.kept();
        String ver = in ? k.get("installed-version", k.get("package-version", "")) : e == null ? "" : e.version;
        // Over 0: the offer is an update of the installed one. Under 0: an older version.
        int than = e == null || !in || loading || failed ? 0 : StoreList.against(e, ver);
        version = damaged ? "" : ver;
        newer = than > 0 ? e.version : "";
        published = e == null || than < 0 ? "" : e.published;
        size = in ? k.space : e == null ? 0 : e.size;
        cure = e == null || failed || e.compat == StoreList.UNKNOWN ? Cure.NONE : e.compat == StoreList.NONE ? Cure.UNFIT
                : e.version.length() == 0 ? Cure.NONE : e.localZip.length() > 0 ? Cure.DRIVE : Cure.STORE;

        // The tag is about the installed one, the warning about what the page has a button for.
        int own = in ? StoreList.compatOf(k.have.get("compat")) : StoreList.UNKNOWN;
        boolean ownUnsaid = in && StoreList.isLegacy(k.have.get("version")), other = idle && than != 0;
        int c = in ? own : e == null || loading ? StoreList.UNKNOWN : e.compat;
        fit = StoreList.shade(c, in ? ownUnsaid : e != null && e.legacy);
        boolean mine = in && !other, theirs = !mine && e != null && !loading;
        int warned = mine ? own : theirs ? e.compat : StoreList.FULL;
        unfit = warned == StoreList.NONE;
        unsaid = mine ? ownUnsaid : theirs && e.legacy;
        reasons = warned == StoreList.FULL ? "" : mine ? k.reasons : e.reasons;
        tooNew = unfit && reasons.equals(StoreList.TOO_NEW);

        about = in ? StoreList.unescape(k.get("detailed-desc", k.get("short-desc", "")))
                : e == null ? "" : or(e.detailedDesc, e.shortDesc);
        news = in ? StoreList.unescape(k.get("changelog", "")) : e == null ? "" : e.changelog;
        depends(in ? k.get("depends", "") : e == null ? "" : e.depends);

        part(Part.JOB, !idle);
        part(Part.DAMAGED, damaged);
        part(Part.SAID, k.said);
        part(Part.OTHER, other && (than < 0 || e.localZip.length() > 0 || e.changelog.length() > 0));
        part(Part.WARNING, unfit || unsaid || reasons.length() > 0);
        part(Part.FAILED, failed);
        boolean settings = in && k.settings;
        part(Part.SETTINGS, settings);
        part(Part.AUTO_LAUNCH, settings && k.app != null);
        part(Part.DETAILS, settings);
        part(Part.SHOTS, k.shots && e != null && e.shots.length > 0);
        part(Part.ABOUT, about.length() > 0);
        // An update tells its own.
        part(Part.NEWS, news.length() > 0 && !(other && than > 0));
        part(Part.NEEDS, needs.size() + conflicts.size() > 0);
        part(Part.FEEDBACK, k.feedback);
        part(Part.AUTO_LAUNCH, !settings && k.app != null);
        part(Part.LOADING, loading && e != null);

        Button a = null, b = null, over = null;
        if (k.job == Job.WAITS) b = button(Act.CANCEL);
        else if (k.job == Job.RUNS) b = new Button(Act.BUSY, false, false);
        else if (idle && in) {
            // One that is not for this unit is red here too, as the question it leads to. One that nemesis would only refuse
            // has no button, here and below.
            if (than != 0 && !e.tooNew) over = button(e.compat == StoreList.NONE ? Act.ANYWAY : than > 0 ? Act.UPDATE : Act.DOWNGRADE);
            if (Arrays.asList(k.get("type", "").split("[,\\s]+")).contains("application")) a = button(Act.LAUNCH);
        } else if (idle && e != null && !e.tooNew && !failed && (loading || e.compat != StoreList.UNKNOWN)) {
            // Faint until it is known whether it fits this unit
            a = !loading && e.compat == StoreList.NONE ? button(Act.ANYWAY)
                    : new Button(k.damaged() ? Act.REINSTALL : Act.INSTALL, true, !loading);
        }
        if (idle && kept) {
            // Reinstall, when there is something to do it with, goes above it.
            over = a;
            a = new Button(Act.RESTORE, over == null, true);
        }
        if (idle && k.have != null && !"1".equals(k.have.get("locked"))) b = button(Act.UNINSTALL);
        first = over;
        second = a;
        third = b;
        log = k.log != null ? button(Act.LOG) : null;
    }

    private static Button button(Act act) {
        return new Button(act, false, true);
    }

    private void part(Part p, boolean there) {
        if (there) parts.add(p);
    }

    /** depends=: "id@spec" with commas between, a "!" before what it cannot be installed with. */
    private void depends(String all) {
        for (String item : all.split(",")) {
            item = item.trim();
            boolean not = item.startsWith("!");
            if (not) item = item.substring(1).trim();
            if (item.length() == 0) continue;
            int at = item.indexOf('@');
            (not ? conflicts : needs).add(new String[] {StoreList.nameOf((at < 0 ? item : item.substring(0, at)).trim()),
                    at < 0 ? "" : item.substring(at + 1).trim()});
        }
    }

    /** Of the Store's row and what a USB drive has (stick; null for none), the one a page is about. As new as the Store's,
     *  the drive's saves the download, unless it needs a newer NEMESIS; but a page opened from an update in the Store is
     *  about that one (fromStore). answers: the Store can be asked. */
    static StoreList.Entry pick(Known k, StoreList.Entry store, StoreList.Entry stick, boolean answers, boolean fromStore) {
        if (stick == null) return store;
        if (store == null || !answers) return stick;
        return stick.tooNew || UpdateRule.compare(stick.version, store.version) < 0
                || fromStore && !k.damaged() && UpdateRule.compare(store.version, k.version()) > 0 ? store : stick;
    }

    private static String or(String v, String other) {
        return v == null || v.length() == 0 ? other : v;
    }
}
