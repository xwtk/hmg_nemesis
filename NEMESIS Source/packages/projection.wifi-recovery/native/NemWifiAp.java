package com.daudio.app.phoneprojection.wireless.service;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * projection.wifi-recovery: the projection access point (and the phone on it) comes back when client Wi-Fi is turned off.
 * Shipped as smali in files/porter/delta (contributed on feature/epp-ewf, compiled against the unit's framework, which
 * has the OEM WifiManager calls the SDK lacks).
 *
 * wlan0 is either the access point wireless CarPlay and Android Auto use, or a Wi-Fi client. To join
 * a network, the Wi-Fi settings turn the access point off (setWifiApEnabled, which also saves
 * wifi_ap_on=0) and turn client Wi-Fi on; nothing turns the access point on again when client Wi-Fi
 * goes off, until the next boot. This remembers that the projection access point (apMode 2, the one
 * setWifiApEnabledForConnectivity starts; the owner's hotspot is another) went down for client Wi-Fi,
 * and starts it again once client Wi-Fi is off. An access point turned off on its own, or the owner's
 * hotspot, is left as it is. Armed once from WirelessPhoneProjectionService (onBind, onStartCommand).
 *
 * The session on the access point ends with it, and the phone doesn't start a new one by itself: the
 * phone that was projecting is handed to the service first (onChangeWiFiAPConnection, as the stock
 * "Hotspot, continue" flow does), so its onWiFiConnectivityAP connects it again once the access point
 * is up.
 */
public final class NemWifiAp extends BroadcastReceiver {
    static final String TAG = "NemWifiAp";
    static final String AP_ACTION = "android.net.wifi.WIFI_AP_STATE_CHANGED";
    static final int AP_DISABLING = 10, AP_DISABLED = 11, AP_ENABLED = 13;
    static final int CLIENT_DISABLED = 1, CLIENT_ENABLING = 2, CLIENT_ENABLED = 3;
    /** apMode of the projection access point (WifiService.setWifiApEnabledForConnectivity) */
    static final int AP_MODE_CONNECTIVITY = 2;
    /** client Wi-Fi coming on this soon after the projection access point went down took its place */
    static final long DISPLACED_WINDOW_MS = 30000;
    static final long DELAY_MS = 1500;

    private static boolean armed;
    /** the access point up now (or last) was the projection one */
    private static boolean projectionUp;
    /** when the projection access point last went down (elapsedRealtime), 0 for not */
    private static long projectionDownAt;
    /** it went down for client Wi-Fi: start it again when client Wi-Fi goes off */
    private static boolean displaced;
    /** the WirelessPhoneProjectionService that armed this */
    private static Context service;
    /** Bluetooth address of the phone projecting when the access point went down */
    private static String phone;

    public static void arm(Context c) {
        synchronized (NemWifiAp.class) {
            if (armed || c == null) return;
            armed = true;
        }
        if (c.getClass().getName().endsWith(".WirelessPhoneProjectionService")) service = c;
        try {
            Context app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
            WifiManager wm = (WifiManager) app.getSystemService(Context.WIFI_SERVICE);
            projectionUp = wm.isWifiApEnabled() && wm.getWifiApMode() == AP_MODE_CONNECTIVITY;
            IntentFilter f = new IntentFilter(WifiManager.WIFI_STATE_CHANGED_ACTION);
            f.addAction(AP_ACTION);
            app.registerReceiver(new NemWifiAp(), f);
            Log.i(TAG, "armed (projection access point " + (projectionUp ? "up" : "down") + ")");
        } catch (Throwable t) {
            Log.e(TAG, "not armed: " + t);
        }
    }

    @Override
    public void onReceive(final Context ctx, Intent i) {
        if (isInitialStickyBroadcast()) return; // the state at registration, not a change
        int st = i.getIntExtra(WifiManager.EXTRA_WIFI_STATE, -1);
        try {
            if (AP_ACTION.equals(i.getAction())) {
                if (st == AP_ENABLED) {
                    WifiManager wm = (WifiManager) ctx.getSystemService(Context.WIFI_SERVICE);
                    projectionUp = wm.getWifiApMode() == AP_MODE_CONNECTIVITY;
                    displaced = false;
                    Log.i(TAG, "access point up (" + (projectionUp ? "projection" : "hotspot") + ")");
                } else if ((st == AP_DISABLING || st == AP_DISABLED) && projectionUp) {
                    projectionUp = false;
                    projectionDownAt = SystemClock.elapsedRealtime();
                    phone = projectingPhone();
                    Log.i(TAG, "projection access point down" + (phone != null ? " (phone " + phone + ")" : ""));
                }
                return;
            }
            if (st == CLIENT_ENABLING || st == CLIENT_ENABLED) {
                if (!displaced && projectionDownAt != 0 && SystemClock.elapsedRealtime() - projectionDownAt < DISPLACED_WINDOW_MS) {
                    displaced = true;
                    Log.i(TAG, "client Wi-Fi took the projection access point's place: it comes back when client Wi-Fi is off");
                }
                return;
            }
            if (st != CLIENT_DISABLED || !displaced) return;
        } catch (Throwable t) {
            Log.e(TAG, "state: " + t);
            return;
        }
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            public void run() {
                restore(ctx);
            }
        }, DELAY_MS);
    }

    static void restore(Context ctx) {
        try {
            WifiManager wm = (WifiManager) ctx.getSystemService(Context.WIFI_SERVICE);
            displaced = false;
            projectionDownAt = 0;
            if (wm.isWifiApEnabled()) {
                Log.i(TAG, "client Wi-Fi off: an access point is already up (mode " + wm.getWifiApMode() + ")");
                return;
            }
            String p = phone;
            phone = null;
            if (p != null) reconnectWhenUp(p);
            boolean r = wm.setWifiApEnabledForConnectivity(wm.getWifiApConfiguration(), true);
            Log.i(TAG, "client Wi-Fi off: projection access point started again: " + r);
        } catch (Throwable t) {
            Log.e(TAG, "restore failed: " + t);
        }
    }

    /** the projection device's Bluetooth address (WPPDeviceStatusInfo.mBtAddress), null for none */
    static String projectingPhone() {
        try {
            if (service == null) return null;
            for (Field f : service.getClass().getDeclaredFields()) {
                if (!f.getType().getName().endsWith(".WPPDeviceStatusInfo")) continue;
                f.setAccessible(true);
                Object info = f.get(service);
                if (info == null) return null;
                Field a = info.getClass().getDeclaredField("mBtAddress");
                a.setAccessible(true);
                String s = (String) a.get(info);
                return s == null || s.length() == 0 ? null : s;
            }
        } catch (Throwable t) {
            Log.e(TAG, "projection device: " + t);
        }
        return null;
    }

    /** onChangeWiFiAPConnection(address, connectPP, popup): connect the phone again once the access point is up */
    static void reconnectWhenUp(String address) {
        try {
            Method m = service.getClass().getMethod("b", String.class, boolean.class, boolean.class);
            m.invoke(service, address, true, false);
            Log.i(TAG, "phone " + address + " connects again once the access point is up");
        } catch (Throwable t) {
            Log.e(TAG, "reconnect not set: " + t);
        }
    }
}
