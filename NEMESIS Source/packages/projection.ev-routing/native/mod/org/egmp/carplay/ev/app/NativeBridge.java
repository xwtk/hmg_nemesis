package org.egmp.carplay.ev.app;
/** SPDX-License-Identifier: GPL-3.0-or-later
 * Only loaded in Iap2ServerApp, after exact library-hash verification.
 * Byte arrays carry standard UTF-8, avoiding JNI modified-UTF-8 strings.
 */
public final class NativeBridge {
    private NativeBridge() {}
    public static void load(String path){System.load(path);}
    public static native int open();
    public static native void reset();
    public static native int configure(byte[] name,int dcW,int acW);
    /** The CarPlay theme asset id for the wireless transport component; empty for none. Before configure. */
    public static native int theme(byte[] id);
    /** The encoded CarPlayStartSession (0x4301) to answer CarPlayAvailability with; empty for off. Before configure. */
    public static native int startSession(byte[] message);
    /** 0 offers seen, 1 answers sent, 2 last send result, 3 last offer length, 16+i its parameter bytes */
    public static native int startSessionStatus(int which);
    /** The engine type in the vehicle information (0 gasoline, 1 diesel, 2 electric, 3 CNG; -1 none). Before configure. */
    public static native int engine(int type);
    /** The ConnectorType of the DC port (0 CCS1, 1 CCS2, 3 CHAdeMO, 5 GB/T DC, 7 NACS DC) and AC port (2 J1772, 4 Mennekes, 6 GB/T AC, 8 NACS AC) in the vehicle information. Before configure. */
    public static native int connectors(int dcType,int acType);
    /** Automatic battery preconditioning: 1 takes the RouteGuidanceUpdate parameters 22-26 the stock parser skips, 0 stops. -10 if bin/livepatch is absent. */
    public static native int precondition(int on);
    /** {change count, stop type (-1 none), DC 0/1, max power W, arrival Wh} of the next stop the phone reported. */
    public static native int[] rgEv();
    public static native void rgClear();
    public static native void shutdown();
    public static native int send(long clientHandle, int[] sample, byte[] charging, byte[] consumption);
    public static native int stop(long clientHandle);
}
