package com.nemesis.manager;

import android.os.SystemClock;
import android.widget.TextView;

import java.io.File;
import java.util.Map;

/** NEMESIS's own update, downloaded or on a USB drive: the question, and how far it is. */
class UpdatePopup extends Popup {
    /** The USB handler waits a minute for its answer; this leaves room for the popup's own start. */
    private static final long HANDLER_WAITS_MS = 45000;
    /** Longest status line that fits on one line of the card. */
    private static final int STATUS_MAX = 48;
    /** The user is told of the risk here, and takes it. */
    private final boolean risk;

    UpdatePopup(int text, int yes, boolean risk) {
        super(text, yes, risk ? Btn.RISK : Btn.MAIN);
        this.risk = risk;
    }

    @Override
    String text() {
        return risk ? super.text() : core(text, name);
    }

    /** A text about NEMESIS's update to version v; it leaves the version out when that is not known. */
    final String core(int res, String v) {
        return v != null && v.length() > 0 ? on.getString(res).replace("%s", UpdateRule.shown(v))
                : on.getString(res).replace(" to %s", "").replace(" %s", "");
    }

    @Override
    void yes() {
        String zip = ask.getStringExtra("nemesis_path");
        if (asked()) {
            // Once the handler has stopped waiting, or the drive is out, this popup runs it, and the no keeps the handler
            // from running it too.
            boolean late = SystemClock.elapsedRealtime() - ask.getLongExtra(DialogActivity.ASKED, 0) > HANDLER_WAITS_MS
                    || zip == null || !new File(zip).exists();
            reply(late ? "no" : "yes");
            if (late) ask.removeExtra("session_dir");
        }
        follow();
        if (asked()) return;
        if (zip == null) next("result_fail", null);
        else if (risk) run("update", "--accept-risk", zip);
        else run("update", zip);
    }

    @Override
    void ended(Cli.Result r) {
        if (r.rc == 20) {
            next("confirm_update_risk", null);
        } else if (r.rc == 0) {
            // nemesis reboots the unit; this text shows until then.
            on.progress(on.getString(R.string.update_rebooting));
        } else if (r.rc == 9) {
            next("up_to_date", null);
        } else {
            CrashLog.note("update.log", "update rc=" + r.rc + " " + r.out);
            next("result_fail", null);
        }
    }

    /** Shows what the hooks tell of the update until something else is on the card. */
    private void follow() {
        final String base = core(R.string.update_running, name);
        // Leftovers of a job before: nemesis clears them too when it starts, this only wins the race.
        clearUi();
        on.progress(base);
        on.live(new Watch.Eye() {
            public void look() {
                String status = ui("status");
                if (status != null && status.length() > STATUS_MAX) status = status.substring(0, STATUS_MAX) + "…";
                boolean step = status != null && status.length() > 0;
                on.say(step ? base + "\n\n" + status : base);
                // The step under way, or the line it goes under while there is none, ends in moving dots
                TextView last = (TextView) on.findViewById(step ? R.id.detail : R.id.message);
                if (last != null && last.getText().length() > 0) last.setText(Dots.after(last.getText(), Dots.now()));
                int[] at = Jobs.progress(ui("progress"));
                on.bar(at == null ? -1 : at[0], at == null ? "" : at[2] == 0 ? at[0] + "%" : at[1] + "/" + at[2]);
            }
        });
    }

    /** Settings asks whether there is one: on the USB drive first, then the portal, where it is downloaded at once. */
    static final class Check extends UpdatePopup {
        Check() {
            super(0, 0, false);
        }

        @Override
        void open() {
            fetch = on.waitForPortal(R.string.checking_updates);
            Page.background(new Runnable() {
                public void run() {
                    if (onDrive()) return;
                    try {
                        File f = UpdateService.fetch(on.getApplicationContext(), new Runnable() {
                            public void run() {
                                on.runOnUiThread(new Runnable() {
                                    public void run() {
                                        if (here()) showDownload();
                                    }
                                });
                            }
                        }, fetch);
                        if (f == null) found("up_to_date", null, null, null);
                        else found("confirm_online_update", null, f.getPath(), UpdateService.zipVersion(f));
                    } catch (Portal.Cancelled e) {
                        // The user closed this popup.
                    } catch (Throwable e) {
                        CrashLog.note("update.log", "check failed: " + e);
                        found("result_fail", on.getString(Portal.connected(on) ? R.string.update_no_answer : R.string.update_offline),
                                null, null);
                    }
                }
            });
        }

        /** Whether a USB drive with NEMESIS on it is in, which is the answer then. */
        private boolean onDrive() {
            Cli.Result usb = Cli.exec("usb-info");
            Map<String, String> info = Cli.fields(usb.out);
            String zip = info.get("path");
            if (usb.rc != 0 || !"update".equals(info.get("type")) || zip == null) return false;
            Map<String, String> meta = Cli.fields(Cli.run("pkg-info", zip));
            String v = meta.get("package-version");
            int newer = v == null ? 0 : UpdateRule.compare(v, Ui.versionName(on));
            if (v == null || !"nemesis.core".equals(meta.get("id"))) found("invalid", null, null, null);
            else if (newer < 0 || newer == 0 && !"1".equals(info.get("unfinished"))) found("up_to_date", null, null, null);
            else found("confirm_update", null, zip, v);
            return true;
        }

        /** zip and version, when given, are the update's. */
        private void found(final String mode, final String words, final String zip, final String version) {
            on.runOnUiThread(new Runnable() {
                public void run() {
                    if (fetch.stop) return; // the user closed this popup
                    if (zip != null) ask.putExtra("nemesis_path", zip);
                    if (version != null) ask.putExtra("nemesis_name", version);
                    next(mode, words);
                }
            });
        }

        private void showDownload() {
            on.progress(core(R.string.update_downloading, fetch.version));
            on.mayLeave();
            on.live(new Watch.Eye() {
                public void look() {
                    long cur = fetch.got, max = fetch.size;
                    if (cur == 0) return;
                    on.bar(max > 0 ? (int) Math.min(100, cur * 100 / max) : -1, max > 0 ? Jobs.mb(cur) + " of " + Jobs.mb(max) : Jobs.mb(cur));
                }
            });
        }
    }
}
