package com.nemesis.manager;

import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.SystemClock;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Advanced: the factory's service menus and Wi-Fi settings, the packages' services, and ADB. */
public class ToolsActivity extends Page {
    private static final String ENGINEERING = "-n com.hkmc.system.app.engineering/.EngineeringModeMainActivity";
    private static final String DEALER = "-n com.hkmc.system.app.engineering/.DealerModeActivity";
    private static final String WIFI_SETTINGS = "-a android.net.wifi.PICK_WIFI_NETWORK";
    private static final String FLAG_PREFS = "flags";
    private static final String KEY_WIFI_WARNED = "wifi_warned_boot";

    /** `nemesis adb status` as it was read last, so the page opens with it; null until then. */
    private static Map<String, String> adb;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        open(TOOLS, false, getString(R.string.advanced), 0, R.layout.list);
    }

    @Override
    boolean ready() {
        return true;
    }

    /** Also after an ADB question closes. */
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
                final Map<String, String> f = Cli.fields(Cli.run("adb", "status"));
                post(g, new Runnable() {
                    public void run() {
                        adb = f;
                        show();
                    }
                });
            }
        });
    }

    private void show() {
        List<Row> out = new ArrayList<Row>();
        out.add(trouble(Row.tall(getString(R.string.engineering), ""), ENGINEERING)
                .icon(Icons.RES + R.drawable.ic_home_engineering).more(component(ENGINEERING)));
        out.add(trouble(Row.tall(getString(R.string.dealer), ""), DEALER)
                .icon(Icons.RES + R.drawable.ic_home_dealer).more(component(DEALER)));
        boolean has = wifiSeen || (wifiSeen = hasWifi());
        Row wifi = trouble(Row.tall(getString(R.string.wifi), has ? "" : getString(R.string.wifi_none)), WIFI_SETTINGS)
                .icon(Icons.RES + R.drawable.ic_home_wifi);
        out.add(!has ? wifi : wifi.more(new Runnable() {
            public void run() {
                openWifi();
            }
        }));
        out.add(Row.tall(getString(R.string.services), "").icon(Icons.RES + R.drawable.ic_home_services)
                .more(new Runnable() {
            public void run() {
                ServiceActivity.open(ToolsActivity.this);
            }
        }));
        out.add(Row.head(getString(R.string.debugging)));
        boolean known = adb != null, usb = known && "on".equals(adb.get("usb")), tcp = known && "on".equals(adb.get("tcp"));
        String ip = known ? adb.get("ip") : null;
        Row onUsb = Row.tall(getString(R.string.adb_usb), getString(R.string.adb_usb_sum));
        Row onTcp = Row.tall(getString(R.string.adb_tcp), !tcp ? getString(R.string.adb_tcp_sum)
                : ip == null || ip.length() == 0 ? getString(R.string.adb_tcp_no_ip)
                : getString(R.string.adb_tcp_at).replace("%s", ip));
        out.add(!known ? onUsb : trouble(onUsb, "usb-off").box(usb).tap(adb(usb, "confirm_adb_usb", "usb-off")));
        out.add(!known ? onTcp : trouble(onTcp, "tcp-off").box(tcp).tap(adb(tcp, "confirm_adb_tcp", "tcp-off")));
        rows.show(out);
    }

    /** On through its question, off at once. */
    private Runnable adb(final boolean on, final String question, final String off) {
        return new Runnable() {
            public void run() {
                if (!on) {
                    wrong.remove(off);
                    ask(question);
                    return;
                }
                cli(off, R.string.off_fail, new Runnable() {
                    public void run() {
                        reload();
                    }
                }, "adb", off);
            }
        };
    }

    /** First press on Wi-Fi while it is off warns that wireless projection needs a reboot afterwards.
     * Shown once per boot: the warning is keyed on the boot token, not a permanent flag. */
    private void openWifi() {
        SharedPreferences prefs = getSharedPreferences(FLAG_PREFS, MODE_PRIVATE);
        String boot = bootToken();
        if (wifiOff() && !boot.equals(prefs.getString(KEY_WIFI_WARNED, ""))) {
            prefs.edit().putString(KEY_WIFI_WARNED, boot).commit();
            ask("wifi_warn");
            return;
        }
        component(WIFI_SETTINGS).run();
    }

    /** A value that stays fixed within a boot and changes across reboots: the kernel
     * boot_id, falling back to the boot wall-clock if that cannot be read. */
    private static String bootToken() {
        String id = Queue.firstLine(new File("/proc/sys/kernel/random/boot_id"));
        return id != null && id.length() > 0 ? id : Long.toString(System.currentTimeMillis() - SystemClock.elapsedRealtime());
    }

    private boolean wifiOff() {
        try {
            WifiManager wm = (WifiManager) getSystemService(WIFI_SERVICE);
            return wm != null && !wm.isWifiEnabled();
        } catch (Throwable t) {
            return false;
        }
    }

    /** Once seen it counts as there: wlan0 goes away when Wi-Fi is turned off, and the row is how it comes back on. */
    private static boolean wifiSeen;

    /** Any Wi-Fi feature Android declares (some units have only the factory's module or hotspot one), or wlan0 up. */
    private boolean hasWifi() {
        PackageManager pm = getPackageManager();
        return pm.hasSystemFeature("android.hardware.wifi") || pm.hasSystemFeature("com.hkmc.software.wifi.module")
                || pm.hasSystemFeature("com.hkmc.software.wifihotspot") || new File("/sys/class/net/wlan0").exists();
    }

    /** Its row says when it did not open. */
    private void opened(String key, boolean ok) {
        if (ok) wrong.remove(key);
        else wrong.put(key, getString(R.string.open_fail));
        show();
    }

    private Runnable component(final String component) {
        return new Runnable() {
            public void run() {
                opened(component, true);
                background(new Runnable() {
                    public void run() {
                        Cli.Result r = Cli.exec("root", "-c", "am start " + component);
                        if (r.rc == 0 && !Cli.noScreen(r.out)) return;
                        ui(new Runnable() {
                            public void run() {
                                opened(component, false);
                            }
                        });
                    }
                });
            }
        };
    }
}
