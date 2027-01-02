package com.nemesis.manager;

import java.util.Arrays;
import java.util.List;

/** A yes runs one `nemesis` command. The popup closes when that has worked, and says why when it has not. */
class CommandPopup extends Popup {
    private final String[] args;

    CommandPopup(int text, int yes, int look, String... args) {
        super(text, yes, look);
        this.args = args;
    }

    /** Its yes answers that first-start question too, also when it is asked from Settings. */
    CommandPopup answers(String key) {
        answers = key;
        return this;
    }

    @Override
    void yes() {
        if (Arrays.asList(args).contains(null)) { // nobody said which one
            next("result_fail", null);
            return;
        }
        // Only a command that works answers it: after a failure the question is still open.
        if (answers != null) FirstRun.tried(answers);
        on.progress(doing());
        run(args);
    }

    /** What the card says meanwhile. */
    String doing() {
        return on.getString(R.string.working);
    }

    /** Through the queue, so it waits for any install and its reboot request is held. */
    static final class Uninstall extends CommandPopup {
        private volatile Feedback.Pending review;

        /** repair: from a damaged package's row. Dropping its repair uninstalls it, and the row goes with it. */
        Uninstall(String id, String repair) {
            super(R.string.confirm_uninstall, R.string.uninstall, Btn.RISK, "queue", repair != null ? "delete" : "uninstall",
                    id == null || repair == null ? id : repair);
        }

        @Override
        Cli.Result exec(String... args) {
            // Before the package goes, so it can still be reviewed.
            review = Feedback.uninstallPrompt(on.getApplicationContext(), id, name != null ? name : "");
            return super.exec(args);
        }

        @Override
        void ended(Cli.Result r) {
            if (r.rc != 0) {
                super.ended(r);
            } else if (review == null) {
                on.done(id);
            } else {
                ask.putExtra("nemesis_id", review.id).putExtra("nemesis_name", review.name)
                        .putExtra("nemesis_version", review.version);
                next("feedback_prompt", null);
            }
        }
    }

    static final class ClearLog extends CommandPopup {
        ClearLog(String id) {
            super(0, R.string.clear_log, Btn.RISK, id);
        }

        /** Its sender names the log. Never the red button under nothing at all. */
        @Override
        String text() {
            String own = super.text();
            return own.length() > 0 ? own : on.getString(R.string.confirm_clear_log).replace("\"%s\" ", "");
        }

        @Override
        Cli.Result exec(String... args) {
            return new Cli.Result(LogActivity.clear(id) ? 0 : 1, null);
        }
    }

    /** All of NEMESIS off the unit. It says what is being undone, and at the end nemesis restarts the unit. */
    static final class Wipe extends CommandPopup {
        Wipe() {
            super(R.string.wipe_q2, R.string.wipe_short, Btn.RISK, "wipe", "--confirm");
        }

        @Override
        String doing() {
            return step(super.doing());
        }

        private String step(String what) {
            return on.getString(R.string.wiping) + "\n\n" + what;
        }

        @Override
        Cli.Result exec(String... args) {
            Cli.Result r = Cli.exec(new Cli.Lines() {
                public void line(String s) {
                    final String now = stepIn(s.trim());
                    if (now != null) on.runOnUiThread(new Runnable() {
                        public void run() {
                            if (here()) on.progress(step(now));
                        }
                    });
                }
            }, args);
            // All it printed: why a package would not go
            if (r.rc != 0) CrashLog.note("update.log", "wipe rc=" + r.rc + " " + r.out);
            return r;
        }

        /** The text for a "wipe step ..." line, else null. */
        private String stepIn(String line) {
            String uninstall = "wipe step uninstall ";
            if (line.startsWith(uninstall))
                return on.getString(R.string.wipe_step_uninstall).replace("%s", InstallPlan.nameIn(line.substring(uninstall.length())));
            return line.equals("wipe step restore") ? on.getString(R.string.wipe_step_restore)
                    : line.equals("wipe step remove") ? on.getString(R.string.wipe_step_remove) : null;
        }

        @Override
        void ended(Cli.Result r) {
            // nemesis reboots the unit; this text shows until then.
            if (r.rc == 0) on.progress(on.getString(R.string.wipe_rebooting));
            else super.ended(r);
        }

        @Override
        String why(Cli.Result r) {
            List<String> blocked = InstallPlan.names(r.out, "wipe blocked ");
            return r.rc != 3 || blocked.isEmpty() ? null : on.getString(R.string.wipe_blocked).replace("%s", blocked.get(0));
        }
    }

    /** nemesis reboot syncs, and outside a job it is a real reboot. */
    static class Restart extends CommandPopup {
        Restart(int text, int yes, String... args) {
            super(text, yes, Btn.MAIN, args);
        }

        /** It cuts off an install or uninstall that is running. Downloads start again after it. */
        @Override
        String text() {
            return super.text() + (Queue.busy()
                    ? on.getString(R.string.reboot_busy).substring(on.getString(R.string.reboot_q).length()) : "");
        }

        @Override
        String doing() {
            return on.getString(R.string.rebooting);
        }

        @Override
        void ended(Cli.Result r) {
            if (r.rc != 0) next("result_fail", null);
        }
    }

    /** Out of safe mode, and the restart at once: until then what LivePatch changes stays off, with nothing to say so. */
    static final class SafeOff extends Restart {
        private boolean off;

        SafeOff() {
            super(0, R.string.health_safe_restart, "livepatch", "safe", "off");
        }

        @Override
        void ended(Cli.Result r) {
            if (off) {
                super.ended(r);
                return;
            }
            Watch.tell();
            off = r.rc == 0;
            if (off) run("reboot");
            else next("result_fail", why(r));
        }
    }
}
