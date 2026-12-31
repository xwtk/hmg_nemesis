package com.nemesis.manager;

import android.content.Context;
import android.content.Intent;
import android.util.SparseArray;

import java.util.ArrayList;
import java.util.List;

/** Installs and updates that the Manager does itself. A yes works out what else goes in (InstallPlan), before anything is
 *  downloaded or changed, and asks again when that is more than was asked for. Then Downloads takes over. */
class InstallPopup extends Popup {
    /** Plans that wait for the user's yes to what else goes in, by the number in their question (PLAN). */
    private static final SparseArray<InstallPlan> PLANS = new SparseArray<InstallPlan>();
    private static final String PLAN = "nemesis_plan";
    private static int plans;

    InstallPopup(int text, int yes, int look) {
        super(text, yes, look);
    }

    /** Install or update `e`. The caller adds nemesis_mode. */
    static Intent intent(Context c, StoreList.Entry e) {
        Intent i = new Intent(c, DialogActivity.class);
        i.putExtra("nemesis_name", e.name);
        i.putExtra("nemesis_id", e.id);
        i.putExtra("nemesis_depends", e.depends);
        i.putExtra("nemesis_version", e.version);
        if (e.localZip.length() > 0) {
            i.putExtra("nemesis_path", e.localZip);
        } else {
            i.putExtra("nemesis_url", e.url);
            i.putExtra("nemesis_sha256", e.sha256);
            i.putExtra("nemesis_size", e.size);
        }
        if (e.isInstalled) i.putExtra("nemesis_replace", e.id);
        return i;
    }

    /** Update All's question: which packages, from and to which version. Only those are updated, each from where its
     *  row has it: the Store, or a USB drive. usb: they are the drive's own updates, not the Store's. */
    static Intent intentAll(Context c, List<StoreList.Entry> ups, boolean usb) {
        List<String> lines = new ArrayList<String>();
        String[] ids = new String[ups.size()], versions = new String[ids.length];
        boolean[] drive = new boolean[ids.length];
        for (int k = 0; k < ids.length; k++) {
            StoreList.Entry e = ups.get(k);
            lines.add(InstallPlan.named(c, R.string.update_line, e.name, e.version).replace("%i", e.installed));
            ids[k] = e.id;
            versions[k] = e.version;
            drive[k] = e.localZip.length() > 0;
        }
        Intent i = new Intent(c, DialogActivity.class);
        i.putExtra("nemesis_mode", "confirm_update_all");
        i.putExtra("nemesis_ids", ids);
        i.putExtra("nemesis_versions", versions);
        i.putExtra("nemesis_drive", drive);
        i.putExtra("nemesis_usb", usb);
        i.putExtra("nemesis_message", c.getString(R.string.confirm_update_all).replace("%d", String.valueOf(ups.size()))
                + "\n" + InstallPlan.bullets(lines));
        return i;
    }

    @Override
    void yes() {
        plan();
    }

    /** Makes the plan, which may ask the portal, then carries it out or asks about it. */
    final void plan() {
        final StoreList.Entry main = wanted();
        fetch = on.waitForPortal(R.string.working);
        Page.background(new Runnable() {
            public void run() {
                InstallPlan p;
                try {
                    p = make(on.getApplicationContext(), main);
                } catch (Throwable e) {
                    CrashLog.note("update.log", "install plan: " + e);
                    p = InstallPlan.refused(null);
                }
                final InstallPlan made = p;
                on.runOnUiThread(new Runnable() {
                    public void run() {
                        if (fetch.stop) return; // the user closed this popup
                        if (made.groups.isEmpty()) {
                            next("result_fail", made.refused);
                        } else if (made.ask != null) {
                            PLANS.put(++plans, made);
                            ask.putExtra(PLAN, plans);
                            next("confirm_deps", made.ask);
                        } else {
                            carryOut(made);
                        }
                    }
                });
            }
        });
    }

    InstallPlan make(Context app, StoreList.Entry main) {
        return InstallPlan.one(app, main, ask.getBooleanExtra("nemesis_risk", false));
    }

    /** The package that intent() was given. */
    private StoreList.Entry wanted() {
        StoreList.Entry e = new StoreList.Entry();
        e.id = extra("nemesis_id");
        e.name = extra("nemesis_name");
        e.version = extra("nemesis_version");
        e.localZip = extra("nemesis_path");
        e.url = ask.getStringExtra("nemesis_url");
        e.sha256 = ask.getStringExtra("nemesis_sha256");
        e.size = ask.getLongExtra("nemesis_size", -1);
        e.isInstalled = ask.hasExtra("nemesis_replace");
        e.depends = ask.getStringExtra("nemesis_depends");
        return e;
    }

    private String extra(String key) {
        String s = ask.getStringExtra(key);
        return s != null ? s : "";
    }

    /** Its downloads hand each zip to the queue, dependencies first. */
    final void carryOut(InstallPlan p) {
        int n = p.groups.size();
        if (p.left != null && p.ask == null) {
            next("result_ok", on.getResources().getQuantityString(R.plurals.updates_queued, n, n) + "\n\n" + p.left);
        } else if (here()) {
            List<StoreList.Entry> g = p.groups.get(0);
            on.done(p.all ? null : g.get(g.size() - 1).id);
        }
        // After that: Android drops a warning that Downloads sends to a popup closing behind a page.
        for (List<StoreList.Entry> g : p.groups) Downloads.start(on, g, p.risk);
    }

    /** The packages that intentAll() was given. */
    static final class All extends InstallPopup {
        All() {
            super(0, R.string.update, Btn.MAIN);
        }

        @Override
        InstallPlan make(Context app, StoreList.Entry main) {
            return InstallPlan.all(app, ask.getBooleanExtra("nemesis_usb", false), ask.getStringArrayExtra("nemesis_ids"),
                    ask.getStringArrayExtra("nemesis_versions"), ask.getBooleanArrayExtra("nemesis_drive"));
        }
    }

    /** More goes in than was asked for: this is what, and a yes installs it all. */
    static final class Planned extends InstallPopup {
        Planned() {
            super(0, R.string.install, Btn.MAIN);
        }

        private int number() {
            return ask.getIntExtra(PLAN, 0);
        }

        @Override
        void yes() {
            InstallPlan p = PLANS.get(number());
            if (p != null) carryOut(p);
            else on.close();
        }

        @Override
        boolean comesBack() {
            return true;
        }

        @Override
        void closed() {
            PLANS.remove(number());
        }
    }

    /** The USB handler has given up on this zip: from here this popup does the work, without a question. */
    static final class Blocked extends InstallPopup {
        Blocked() {
            super(0, 0, Btn.MAIN);
        }

        @Override
        void open() {
            reply("ok");
            ask.removeExtra("session_dir");
            plan();
        }
    }
}
