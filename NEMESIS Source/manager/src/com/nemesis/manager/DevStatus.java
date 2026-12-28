package com.nemesis.manager;

import java.util.ArrayList;
import java.util.List;

/** What `nemesis dev status` prints: the hidden developer settings. Host-tested. */
final class DevStatus {
    static final String OFF = "off", ON = "on";
    String wifi = OFF, adbUsb = OFF, adbTcp = OFF, logcat = OFF, stream = OFF;
    /** off, waiting, recording or low_space. */
    String streamState = OFF;
    String streamPath = "";
    boolean active;

    static DevStatus parse(String out) {
        DevStatus s = new DevStatus();
        if (out == null) return s;
        boolean activeSeen = false;
        for (String raw : out.split("\n")) {
            int eq = raw.indexOf('=');
            if (eq <= 0) continue;
            String k = raw.substring(0, eq).trim(), v = raw.substring(eq + 1).trim();
            if (k.equals("wifi")) s.wifi = v;
            else if (k.equals("adb_usb")) s.adbUsb = v;
            else if (k.equals("adb_tcp")) s.adbTcp = v;
            else if (k.equals("logcat")) s.logcat = v;
            else if (k.equals("stream")) s.stream = v;
            else if (k.equals("stream_state")) s.streamState = v;
            else if (k.equals("stream_path")) s.streamPath = v;
            else if (k.equals("active")) {
                s.active = ON.equals(v);
                activeSeen = true;
            }
        }
        if (!activeSeen) s.active = s.afterRestartOn() || s.streamOn();
        return s;
    }

    static boolean isOn(String flag) {
        return ON.equals(flag);
    }

    boolean wifiOn() {
        return isOn(wifi);
    }

    boolean adbUsbOn() {
        return isOn(adbUsb);
    }

    boolean adbTcpOn() {
        return isOn(adbTcp);
    }

    boolean logcatOn() {
        return isOn(logcat);
    }

    boolean streamOn() {
        return isOn(stream);
    }

    boolean afterRestartOn() {
        return wifiOn() || adbUsbOn() || adbTcpOn() || logcatOn();
    }

    /** Active keys among the After restart settings, in row order. */
    List<String> afterRestartKeys() {
        List<String> out = new ArrayList<String>();
        if (wifiOn()) out.add("wifi");
        if (adbUsbOn()) out.add("adb_usb");
        if (adbTcpOn()) out.add("adb_tcp");
        if (logcatOn()) out.add("logcat");
        return out;
    }

    /** off, waiting, recording or low_space, from the stream flag and its live state. */
    String recordState() {
        if (!streamOn()) return OFF;
        if ("low_space".equals(streamState)) return "low_space";
        if ("recording".equals(streamState)) return "recording";
        return "waiting";
    }

    /** The folder name at the end of path; "" when there is none. */
    static String basename(String path) {
        if (path == null) return "";
        int end = path.length();
        while (end > 0 && path.charAt(end - 1) == '/') end--;
        int at = path.lastIndexOf('/', end - 1);
        return path.substring(at + 1, end);
    }
}
