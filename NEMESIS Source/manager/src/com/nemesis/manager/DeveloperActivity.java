package com.nemesis.manager;

import android.content.Intent;
import android.os.Bundle;

import java.util.ArrayList;
import java.util.List;

/** Hidden Developer options: opened by ten taps on About's version, or from Settings while one is on. */
public class DeveloperActivity extends Page {
    /** Extra: the section whose rail/back the page belongs to (About by default, Settings from its indicator). */
    static final String SECTION = "developer_section";
    /** What `nemesis dev status` said last, so the page opens with it; null until then. */
    private static DevStatus dev;
    /** Diagnostic bundle is being written. */
    private boolean saving;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        open(getIntent().getIntExtra(SECTION, ABOUT), true, getString(R.string.developer), 0, R.layout.list);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (rows == null) return;
        show();
        reload();
    }

    private void reload() {
        final int g = ++gen;
        background(new Runnable() {
            public void run() {
                final DevStatus d = DevStatus.parse(Cli.run("dev", "status"));
                post(g, new Runnable() {
                    public void run() {
                        dev = d;
                        show();
                    }
                });
            }
        });
    }

    private Runnable reloadAfter() {
        return new Runnable() {
            public void run() {
                reload();
            }
        };
    }

    private void show() {
        final DevStatus d = dev;
        boolean known = d != null;
        List<Row> out = new ArrayList<Row>();

        out.add(Row.head(getString(R.string.dev_sec_restart)));
        out.add(toggle(Row.tall(getString(R.string.wifi), getString(R.string.dev_wifi_sum)),
                "dev-wifi", known ? Boolean.valueOf(d.wifiOn()) : null, "confirm_dev_wifi", "wifi"));
        out.add(toggle(Row.tall(getString(R.string.adb_usb), getString(R.string.dev_adb_usb_sum)),
                "dev-adb-usb", known ? Boolean.valueOf(d.adbUsbOn()) : null, "confirm_dev_adb_usb", "adb-usb"));
        out.add(toggle(Row.tall(getString(R.string.adb_tcp), getString(R.string.dev_adb_wifi_sum)),
                "dev-adb-tcp", known ? Boolean.valueOf(d.adbTcpOn()) : null, "confirm_dev_adb_wifi", "adb-tcp"));

        out.add(Row.head(getString(R.string.dev_sec_logs)));
        out.add(recordRow(d));
        out.add(toggle(Row.tall(getString(R.string.dev_logcat), getString(R.string.dev_logcat_sum)),
                "dev-logcat", known ? Boolean.valueOf(d.logcatOn()) : null, null, "logcat"));

        Row bundle = Row.tall(getString(R.string.dev_bundle), getString(R.string.dev_bundle_sum));
        bundle.act(getString(saving ? R.string.dev_saving : R.string.save), Btn.PLAIN,
                saving ? null : new Runnable() {
                    public void run() {
                        bundle();
                    }
                });
        out.add(bundle);

        out.add(Row.tall(getString(R.string.dev_system_status), getString(R.string.dev_system_status_sum))
                .more(new Runnable() {
                    public void run() {
                        startActivity(new Intent(DeveloperActivity.this, DevStatusActivity.class)
                                .putExtra(SECTION, section));
                    }
                }));

        Row self = Row.tall(getString(R.string.dev_selftest), getString(R.string.dev_selftest_sum));
        self.act(getString(R.string.run), Btn.PLAIN, new Runnable() {
            public void run() {
                selfTest();
            }
        });
        out.add(self);

        out.add(Row.head(getString(R.string.sec_manager)));
        Row reset = Row.tall(getString(R.string.dev_reset), getString(R.string.dev_reset_sum));
        reset.act(getString(R.string.reset), Btn.PLAIN, new Runnable() {
            public void run() {
                ask("confirm_dev_reset");
            }
        });
        out.add(reset);

        rows.show(out);
    }

    /** A setting: on asks its question first, off runs at once. logcat has no question. */
    private Row toggle(Row r, final String key, final Boolean on, final String confirm, final String flag) {
        r = trouble(r, key);
        final boolean now = on != null && on.booleanValue();
        if (on != null) r.box(now);
        r.tap(new Runnable() {
            public void run() {
                if (now) {
                    cli(key, R.string.off_fail, reloadAfter(), "dev", flag, "off");
                } else if (confirm != null) {
                    wrong.remove(key);
                    ask(confirm);
                } else {
                    cli(key, R.string.dev_on_fail, reloadAfter(), "dev", flag, "on");
                }
            }
        });
        return r;
    }

    private Row recordRow(DevStatus d) {
        String state = d == null ? DevStatus.OFF : d.recordState();
        String summary;
        int color = 0;
        if ("recording".equals(state)) {
            String name = DevStatus.basename(d.streamPath);
            summary = name.length() > 0 ? getString(R.string.dev_record_to).replace("%s", name)
                    : getString(R.string.dev_record_on);
        } else if ("waiting".equals(state)) {
            summary = getString(R.string.dev_record_waiting);
        } else if ("low_space".equals(state)) {
            summary = getString(R.string.dev_record_low);
            color = R.color.warn;
        } else {
            summary = getString(R.string.dev_record_sum);
        }
        Row r = Row.tall(getString(R.string.dev_record), summary);
        r.summaryColor = color;
        return toggle(r, "dev-stream", d == null ? null : Boolean.valueOf(d.streamOn()),
                "confirm_dev_record", "stream");
    }

    private void bundle() {
        if (saving) return;
        saving = true;
        show();
        background(new Runnable() {
            public void run() {
                final Cli.Result r = Cli.exec("dev", "bundle");
                ui(new Runnable() {
                    public void run() {
                        saving = false;
                        show();
                        String saved = Cli.fields(r.out).get("saved");
                        if (r.rc == 0 && saved != null && saved.length() > 0) {
                            note(getString(R.string.dev_bundle_saved).replace("%s", DevStatus.basename(saved)), false, false);
                        } else {
                            String why = Queue.lastLine(r.out);
                            note(why.length() > 0 ? why : getString(R.string.result_fail), true, false);
                        }
                    }
                });
            }
        });
    }

    private void selfTest() {
        background(new Runnable() {
            public void run() {
                final Cli.Result r = Cli.exec("livepatch", "selftest");
                ui(new Runnable() {
                    public void run() {
                        if (r.rc == 0) {
                            note(getString(R.string.dev_selftest_ok), false, false);
                        } else {
                            String why = Queue.lastLine(r.out);
                            note(why.length() > 0 ? why : getString(R.string.dev_selftest_fail), true, false);
                        }
                    }
                });
            }
        });
    }
}
