package com.tcc.iap2;
// Compile-only: names and signatures of the head unit's classes, which the unit supplies at run time. No code; never packaged.
public interface IIap2Listener extends android.os.IInterface {
    void connected(int component, String serial) throws android.os.RemoteException;
    void disconnected(int component) throws android.os.RemoteException;
    void notify(int what, int arg1, int arg2, Iap2NotiMsg msg) throws android.os.RemoteException;
    abstract class Stub extends android.os.Binder implements IIap2Listener {
        public Stub() { throw new RuntimeException(); }
        public android.os.IBinder asBinder() { throw new RuntimeException(); }
    }
}
