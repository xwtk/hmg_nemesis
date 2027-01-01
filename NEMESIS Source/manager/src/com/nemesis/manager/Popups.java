package com.nemesis.manager;

import android.content.Intent;

/** Every kind of popup, by the "nemesis_mode" that opens it. Those with more to them have a class of their own. */
final class Popups {
    private Popups() {
    }

    static Popup of(Intent ask) {
        String mode = ask.getStringExtra("nemesis_mode"), id = ask.getStringExtra("nemesis_id");
        // The USB handler asks and does the work itself; without it the yes does it here.
        boolean handler = ask.hasExtra("session_dir"), usb = ask.getBooleanExtra("nemesis_usb", false);
        switch (mode == null ? "invalid" : mode) {
            // Packages
            case "confirm_store_install":
                return install(usb ? R.string.confirm_install_named : R.string.confirm_store_install, R.string.install);
            case "confirm_store_update":
                return install(R.string.confirm_store_update, R.string.update);
            case "confirm_store_downgrade":
                return install(R.string.confirm_store_downgrade, R.string.downgrade);
            case "confirm_store_reinstall":
                return install(R.string.confirm_store_reinstall, R.string.reinstall);
            case "confirm_risk":
                return handler ? new UpdatePopup(R.string.confirm_risk, R.string.install_anyway, true)
                        : new InstallPopup(R.string.confirm_risk, R.string.install_anyway, Btn.RISK);
            case "confirm_deps":
                return new InstallPopup.Planned();
            case "confirm_update_all":
                return new InstallPopup.All();
            case "install_blocked":
                return new InstallPopup.Blocked();
            case "confirm_syswrite":
                return new SysWrite();
            case "confirm_install":
                String name = ask.getStringExtra("nemesis_name");
                return new Popup(name == null || name.length() == 0 ? R.string.confirm_install : R.string.confirm_install_named,
                        R.string.install);
            case "confirm_reinstall":
                return replace(ask.getStringExtra("nemesis_version"), ask.getStringExtra("nemesis_installed"));
            case "confirm_uninstall":
                return new CommandPopup.Uninstall(id, ask.getStringExtra("nemesis_seq"));
            case "confirm_try":
                return new CommandPopup(R.string.confirm_try, R.string.try_anyway, Btn.RISK,
                        "queue", "resume", ask.getStringExtra("nemesis_seq"), "--try-anyway");
            case "confirm_resume":
                return new Resume();
            case "pkg_updates":
                return new Count();
            case "confirm_setting":
            case "confirm_settings_reset":
                return new Setting("confirm_setting".equals(mode));

            // NEMESIS's own update
            case "update_check":
                return new UpdatePopup.Check();
            case "confirm_online_update":
                return new UpdatePopup(R.string.update_ready, R.string.update, false);
            case "confirm_update":
                return new UpdatePopup(R.string.confirm_update, R.string.update, false);
            case "confirm_update_risk":
                return new UpdatePopup(R.string.confirm_risk, R.string.install_anyway, true);

            // The unit and NEMESIS itself
            case "confirm_reboot":
                return new CommandPopup.Restart(R.string.reboot_q, R.string.reboot, "reboot");
            case "reboot_countdown":
                return new CountdownPopup();
            case "health_safe":
                return new CommandPopup.SafeOff();
            case "health_service":
                return new CommandPopup(0, R.string.start, Btn.MAIN, "service", "start", id);
            case "confirm_stop":
                return new CommandPopup(R.string.confirm_stop, R.string.stop, Btn.MAIN, "service", "stop", id);
            case "confirm_clear_log":
                return new CommandPopup.ClearLog(id);
            case "confirm_clear_cache":
                return new CommandPopup(0, R.string.clear_cache, Btn.MAIN, "storage", "clear-cache");
            case "confirm_ota_block":
                return new CommandPopup(R.string.confirm_block_ota, R.string.resume, Btn.MAIN, "ota-block", "on").answers("ota");
            case "confirm_selinux_off":
                return new CommandPopup(R.string.confirm_disable_selinux, R.string.resume, Btn.MAIN, "selinux", "off")
                        .answers("selinux");
            case "confirm_adb_usb":
                return new CommandPopup(R.string.confirm_adb_usb, R.string.turn_on, Btn.MAIN, "adb", "usb-on");
            case "confirm_adb_tcp":
                return new CommandPopup(R.string.confirm_adb_tcp, R.string.turn_on, Btn.MAIN, "adb", "tcp-on");
            case "confirm_execute":
                return new Popup(R.string.confirm_execute, R.string.run);
            case "wipe":
                return new Popup(R.string.wipe_q, R.string.resume, Btn.RISK) {
                    @Override
                    void yes() {
                        next("wipe2", null);
                    }
                };
            case "wipe2":
                return new CommandPopup.Wipe();

            // The internet
            case "confirm_modem":
                return new Popup(R.string.confirm_modem, R.string.resume) {
                    @Override
                    void yes() {
                        Portal.setUseTelematics(on, true);
                        on.close();
                    }
                };
            case "wifi_warn":
                return new Popup(R.string.wifi_warn, R.string.open) {
                    @Override
                    void yes() {
                        Page.background(new Runnable() {
                            public void run() {
                                Cli.runRc("root", "-c", "am start -a android.net.wifi.PICK_WIFI_NETWORK");
                            }
                        });
                        on.close();
                    }
                };

            // Feedback
            case "feedback_up":
                return new FeedbackPopup(R.string.feedback_confirm_up, R.string.feedback_send);
            case "feedback_prompt":
                return new FeedbackPopup.Prompt();
            case "feedback_down":
                return new FeedbackPopup.Why();
            case "feedback_custom":
                return new FeedbackPopup.Own();
            case "confirm_feedback_off":
                return new Popup(R.string.confirm_feedback_off, R.string.feedback_turn_off, Btn.RISK) {
                    @Override
                    void yes() {
                        Feedback.setEnabled(on, false);
                        on.close();
                    }
                };

            // Notes
            case "first_run_note":
                return new Popup(0);
            case "up_to_date":
                return new Popup(R.string.up_to_date);
            case "invalid":
                return new Popup(R.string.invalid);
            case "too_new":
                return new Popup(R.string.too_new);
            case "forbidden":
                return new Popup(R.string.forbidden);
            case "result_ok":
                return new Result(R.string.result_ok);
            default: // result_fail
                return new Result(R.string.result_fail);
        }
    }

    /** A question about one package, and under it what the page knew of it: its size, or what is new. */
    private static Popup install(int text, int yes) {
        return new InstallPopup(text, yes, Btn.MAIN) {
            @Override
            String text() {
                String note = ask.getStringExtra("nemesis_note");
                return note == null || note.length() == 0 ? super.text() : super.text() + "\n\n" + note;
            }
        };
    }

    /** The USB handler's question about a package that is installed as have. Either version may not be known. */
    private static Popup replace(String version, String have) {
        if (version == null || have == null || version.length() == 0 || have.length() == 0)
            return new Popup(R.string.confirm_store_update, R.string.update);
        int newer = UpdateRule.compare(version, have);
        return newer > 0 ? replace(R.string.confirm_store_update, R.string.update, R.string.reinstalled, version, have)
                : newer < 0 ? replace(R.string.confirm_store_downgrade, R.string.downgrade, R.string.reinstalled_older, version, have)
                : replace(R.string.confirm_store_reinstall, R.string.reinstall, R.string.reinstalled_same, version, have);
    }

    /** under: which version replaces which. */
    private static Popup replace(int text, int yes, final int under, final String version, final String have) {
        return new Popup(text, yes) {
            @Override
            String text() {
                return super.text() + "\n\n" + on.getString(under).replace("%i", have).replace("%s", version);
            }
        };
    }

    /** A package that writes to /system. A download has no handler waiting, so the question names its package. */
    private static final class SysWrite extends Popup {
        SysWrite() {
            super(R.string.confirm_store_install, R.string.install);
        }

        @Override
        String text() {
            return about(text, asked() ? null : name) + "\n\n" + on.getString(R.string.syswrite_note);
        }

        private long group() {
            return ask.getLongExtra("nemesis_group", 0);
        }

        @Override
        void yes() {
            if (asked()) {
                super.yes();
                return;
            }
            Downloads.allow(on, group());
            on.done(id);
        }

        @Override
        void no() {
            if (!asked()) Downloads.drop(on, group());
            super.no();
        }

        @Override
        boolean comesBack() {
            return true;
        }
    }

    private static final class Resume extends Popup {
        Resume() {
            super(R.string.confirm_resume, R.string.resume);
        }

        @Override
        String text() {
            for (Queue.Job j : Queue.list())
                if ("interrupted".equals(j.state) && j.unclean) return on.getString(R.string.confirm_resume_unclean);
            return super.text();
        }

        @Override
        void yes() {
            Page.background(new Runnable() {
                public void run() {
                    Cli.exec("queue", "resume", "all");
                }
            });
            Downloads.resumeAll(on);
            on.done(null);
        }
    }

    /** So many updates there are, or packages on a USB drive. */
    private static final class Count extends Popup {
        Count() {
            super(0, R.string.view);
            no = R.string.not_now;
        }

        private boolean usb() {
            return ask.getBooleanExtra("nemesis_usb", false);
        }

        @Override
        String text() {
            int count = ask.getIntExtra("nemesis_count", 0);
            boolean fresh = ask.getBooleanExtra("nemesis_new", false);
            if (count == 1) return on.getString(fresh ? R.string.usb_new_one : usb() ? R.string.usb_updates_one : R.string.pkg_updates_one);
            return on.getString(fresh ? R.string.usb_new_many : usb() ? R.string.usb_updates_many : R.string.pkg_updates_many)
                    .replace("%d", String.valueOf(count));
        }

        @Override
        void yes() {
            if (usb()) MainActivity.openUsb(on);
            else StoreActivity.openUpdates(on);
            on.close();
        }
    }

    /** A package's setting that asks before it runs, or all of them back to their defaults. */
    private static final class Setting extends Popup {
        private final boolean one;

        Setting(boolean one) {
            super(0, one ? R.string.run : R.string.reset);
            this.one = one;
        }

        @Override
        String label() {
            return one ? ask.getStringExtra("setting_button") : super.label();
        }

        @Override
        void yes() {
            PkgSettings s = PkgSettings.of(id);
            if (one) s.press(ask.getStringExtra("setting_key"));
            else s.reset();
            on.close();
        }
    }

    /** What came of it; a failure with the reason that the hooks left. */
    private static final class Result extends Popup {
        Result(int text) {
            super(text);
        }

        @Override
        String text() {
            String why = text == R.string.result_fail ? ui("error") : null;
            clearUi();
            return why == null || why.length() == 0 ? super.text() : super.text() + "\n" + why;
        }
    }
}
