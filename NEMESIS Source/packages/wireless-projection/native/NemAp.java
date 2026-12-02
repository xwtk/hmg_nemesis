/*
 * EWF's root helper for the projection access point (#143). svc/fw.sh runs it the way am and settings run:
 *   CLASSPATH=<package>/bin/nemap.jar app_process /system/bin NemAp sync|up
 * It calls the system Wi-Fi service directly, by reflection, so it needs no SDK and is the same on every image.
 * Build: native/build.sh (writes bin/nemap.jar).
 *
 * The images keep two networks in the AP configuration: the owner's hotspot (SSID, preSharedKey) and the
 * projection one (ConnectivitySSID, ConnectivityPSK). CarPlay and Android Auto always tell the phone the
 * projection one. The EV6/Ioniq 5 framework broadcasts it for the projection AP; the Hyundai/Kia main images'
 * framework (Sonata, Elantra, K5, Ioniq...) always broadcasts the hotspot's, so the phone looks for a network
 * that isn't there.
 *   sync  makes the projection network the hotspot's (only run on those images; the hotspot is left as the
 *         owner set it)
 *   up    starts the projection AP when it is off and client Wi-Fi is off (a shutdown saved it as off)
 * Prints one line when it changed something, nothing otherwise. Exit 1 if the Wi-Fi service fails.
 */
import java.lang.reflect.Method;
import java.util.BitSet;

public final class NemAp {
    static final int WIFI_DISABLED = 1, AP_DISABLED = 11, AP_FAILED = 14;
    static final int WPA2_PSK = 4; // WifiConfiguration.KeyMgmt
    static Class<?> iface, conf;
    static Object wifi;

    public static void main(String[] a) {
        String cmd = a.length > 0 ? a[0] : "";
        try {
            iface = Class.forName("android.net.wifi.IWifiManager");
            conf = Class.forName("android.net.wifi.WifiConfiguration");
            Object b = Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "wifi");
            wifi = Class.forName("android.net.wifi.IWifiManager$Stub").getMethod("asInterface", Class.forName("android.os.IBinder"))
                    .invoke(null, b);
            if (wifi == null)
                throw new IllegalStateException("no wifi service");
            if (cmd.equals("sync"))
                sync();
            else if (cmd.equals("up"))
                up();
            else {
                System.err.println("usage: NemAp sync|up");
                System.exit(2);
            }
        } catch (Throwable t) {
            Throwable c = t.getCause() != null ? t.getCause() : t; // reflection wraps the service's exception
            System.err.println("NemAp " + cmd + ": " + c);
            System.exit(1);
        }
    }

    static Object call(String name, Class<?>[] types, Object... args) throws Exception {
        Method m = iface.getMethod(name, types);
        return m.invoke(wifi, args);
    }

    static Object get(Object c, String f) throws Exception {
        return conf.getField(f).get(c);
    }

    static void sync() throws Exception {
        Object c = call("getWifiApConfiguration", new Class<?>[0]);
        if (c == null)
            return;
        String ssid = (String) get(c, "SSID"), psk = (String) get(c, "preSharedKey");
        BitSet km = (BitSet) get(c, "allowedKeyManagement");
        // the phone is given a WPA2 network; an open hotspot can't stand in for it
        if (ssid == null || ssid.length() == 0 || psk == null || psk.length() < 8 || km == null || !km.get(WPA2_PSK))
            return;
        if (ssid.equals(get(c, "ConnectivitySSID")) && psk.equals(get(c, "ConnectivityPSK")))
            return;
        conf.getField("ConnectivitySSID").set(c, ssid);
        conf.getField("ConnectivityPSK").set(c, psk);
        call("setWifiApConfiguration", new Class<?>[] {conf}, c);
        System.out.println("projection network set to the hotspot's (" + ssid + ")");
    }

    static void up() throws Exception {
        int client = (Integer) call("getWifiEnabledState", new Class<?>[0]);
        int ap = (Integer) call("getWifiApEnabledState", new Class<?>[0]);
        if (client != WIFI_DISABLED || (ap != AP_DISABLED && ap != AP_FAILED))
            return; // client Wi-Fi has wlan0, or the AP is up or on its way
        Object c = call("getWifiApConfiguration", new Class<?>[0]);
        call("setWifiApEnabledForConnectivity", new Class<?>[] {conf, boolean.class}, c, true);
        System.out.println("projection AP started (it was saved as off at shutdown)");
    }
}
