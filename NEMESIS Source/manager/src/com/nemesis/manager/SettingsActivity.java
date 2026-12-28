package com.nemesis.manager;

import android.content.Intent;
import android.os.Bundle;

import java.util.ArrayList;
import java.util.List;

/** Settings: the Manager's own, the head unit's, and NEMESIS itself. */
public class SettingsActivity extends Page {
    /** What the unit said last, so the list opens with it; null until it has. */
    private static Boolean otaBlocked, selinuxOff;
    /** Only show the SELinux toggle when the unit actually boots enforcing. */
    private static boolean selinuxShow;
    /** Developer settings as last read; the Developer section shows while any is on. */
    private static DevStatus dev;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        open(SETTINGS, false, getString(R.string.settings), 0, R.layout.list);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (rows == null) return;
        show();
        refreshHostStatus();
    }

    private void refreshHostStatus() {
        final int g = ++gen;
        background(new Runnable() {
            public void run() {
                final boolean ota = "on".equals(Cli.run("ota-block", "status").trim());
                String se = Cli.run("selinux", "status").trim();
                final boolean off = "permissive".equals(se) || "disabled".equals(se);
                final boolean has = "enforcing".equals(Cli.run("selinux", "cmdline").trim());
                final DevStatus d = DevStatus.parse(Cli.run("dev", "status"));
                post(g, new Runnable() {
                    public void run() {
                        otaBlocked = ota;
                        selinuxOff = off;
                        selinuxShow = has;
                        dev = d;
                        show();
                    }
                });
            }
        });
    }

    private void show() {
        List<Row> out = new ArrayList<Row>();
        out.add(Row.head(getString(R.string.sec_manager)));
        out.add(Row.tall(getString(R.string.drawer), drawerSummary()).more(page(DrawerActivity.class)));
        out.add(Row.tall(getString(R.string.trigger_button), getString(R.string.trigger_sum).replace("%s", Trigger.label(this)))
                .more(new Runnable() {
            public void run() {
                ChoiceActivity.open(SettingsActivity.this, ChoiceActivity.TRIGGER);
            }
        }));
        out.add(Row.tall(getString(R.string.auto_launch), autoSummary()).more(page(AppsActivity.class)));

        out.add(Row.head(getString(R.string.sec_system)));
        final boolean modem = Portal.useTelematics(this);
        out.add(Row.tall(getString(R.string.use_telematics), getString(R.string.use_telematics_sum))
                .box(modem).tap(new Runnable() {
            public void run() {
                // Turning it on risks the vehicle's modem; DialogActivity sets it on yes.
                if (!modem) {
                    ask("confirm_modem");
                    return;
                }
                Portal.setUseTelematics(SettingsActivity.this, false);
                show();
            }
        }));
        Row ota = Row.tall(getString(R.string.block_ota), getString(R.string.block_ota_sum));
        out.add(otaBlocked == null ? ota : trouble(ota, "ota").box(otaBlocked)
                .tap(hostToggle(otaBlocked, "ota", "confirm_ota_block", "ota-block", "off")));
        if (selinuxShow) {
            out.add(trouble(Row.tall(getString(R.string.disable_selinux), getString(R.string.disable_selinux_sum)), "selinux")
                    .box(selinuxOff).tap(hostToggle(selinuxOff, "selinux", "confirm_selinux_off", "selinux", "on")));
        }

        out.add(Row.head(getString(R.string.title)));
        out.add(Row.tall(getString(R.string.reboot), getString(R.string.reboot_sum))
                .act(getString(R.string.reboot), Btn.PLAIN, popup("confirm_reboot")));
        Row wipe = Row.tall(getString(R.string.wipe), getString(R.string.wipe_sum))
                .act(getString(R.string.wipe_short), Btn.RISK, popup("wipe"));
        wipe.titleColor = R.color.risk;
        out.add(wipe);
        if (dev != null && dev.active) {
            out.add(Row.head(getString(R.string.developer)));
            out.add(Row.tall(getString(R.string.developer_options), devSummary(dev))
                    .more(new Runnable() {
                        public void run() {
                            startActivity(new Intent(SettingsActivity.this, DeveloperActivity.class)
                                    .putExtra(DeveloperActivity.SECTION, SETTINGS));
                        }
                    }));
        }
        rows.show(out);
    }

    /** "After restart: Wi-Fi, ADB over USB; recording logs to USB", from the settings that are on. */
    private String devSummary(DevStatus d) {
        List<String> after = new ArrayList<String>();
        for (String k : d.afterRestartKeys()) {
            after.add(getString("wifi".equals(k) ? R.string.wifi : "adb_usb".equals(k) ? R.string.adb_usb
                    : "adb_tcp".equals(k) ? R.string.adb_tcp : R.string.dev_indicator_logcat));
        }
        StringBuilder sb = new StringBuilder();
        if (!after.isEmpty()) {
            StringBuilder list = new StringBuilder(after.get(0));
            for (int i = 1; i < after.size(); i++) list.append(", ").append(after.get(i));
            sb.append(getString(R.string.dev_indicator_after).replace("%s", list));
        }
        if (d.streamOn()) {
            if (sb.length() > 0) sb.append("; ");
            sb.append(getString(R.string.dev_indicator_recording));
        }
        return sb.toString();
    }

    private Runnable page(final Class<?> cls) {
        return new Runnable() {
            public void run() {
                startActivity(new Intent(SettingsActivity.this, cls));
            }
        };
    }

    private Runnable popup(final String mode) {
        return new Runnable() {
            public void run() {
                ask(mode);
            }
        };
    }

    /** Turned on through a question, off at once. Off answers the first-start question too
     *  (DialogActivity records a yes). */
    private Runnable hostToggle(final boolean on, final String key, final String question, final String... off) {
        return new Runnable() {
            public void run() {
                if (!on) {
                    wrong.remove(key);
                    ask(question);
                    return;
                }
                FirstRun.answer(SettingsActivity.this, key, "no");
                cli(key, R.string.off_fail, new Runnable() {
                    public void run() {
                        refreshHostStatus();
                    }
                }, off);
            }
        };
    }

    private String drawerSummary() {
        DrawerConfig c = DrawerService.load(this);
        if (!c.on) return getString(R.string.off);
        int n = c.shortcuts.size();
        return DrawerActivity.areaLabel(this, c.edge, c.area) + ", "
                + (n == 0 ? getString(R.string.shortcuts_none) : getResources().getQuantityString(R.plurals.shortcuts, n, n));
    }

    /** "Hello Tool and Tilepad open when Android starts" */
    private String autoSummary() {
        List<String> names = new ArrayList<String>();
        for (String pkg : AutoLaunch.load(this)) {
            try {
                names.add(getPackageName().equals(pkg) ? getString(R.string.manager_name) : String.valueOf(
                        getPackageManager().getApplicationInfo(pkg, 0).loadLabel(getPackageManager())));
            } catch (Throwable gone) {
                // Uninstalled since: it opens nothing.
            }
        }
        if (names.isEmpty()) return getString(R.string.auto_launch_none);
        StringBuilder sb = new StringBuilder(names.get(0));
        for (int i = 1; i < names.size(); i++)
            sb.append(i < names.size() - 1 ? ", " : " " + getString(R.string.and) + " ").append(names.get(i));
        return getString(names.size() == 1 ? R.string.auto_launch_one : R.string.auto_launch_some).replace("%s", sb);
    }
}
