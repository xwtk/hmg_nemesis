package com.tcc.iap2;
// Compile-only: names and signatures of the head unit's classes, which the unit supplies at run time. No code; never packaged.
public interface IIap2Service extends android.os.IInterface {
    boolean Iap2SvcInit(IIap2Listener listener, Iap2ListenerInfo info) throws android.os.RemoteException;
    boolean Iap2SvcStopMain(IIap2Listener listener) throws android.os.RemoteException;
    abstract class Stub extends android.os.Binder implements IIap2Service {
        public static IIap2Service asInterface(android.os.IBinder b) { throw new RuntimeException(); }
    }
}
