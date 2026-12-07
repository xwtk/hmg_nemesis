package com.hkmc.micom;

/** Compile-only stand-in for the head unit's own class (automotive.jar): only what ParkGuard calls. Never packaged. */
public class VehicleInfoManager {
    public VehicleInfoManager(android.content.Context context) {
    }

    /** registers the listener; SystemService.addListener answers at once with the current gear */
    public void addListener(VehicleInfoListener listener) {
    }

    /** km/h */
    public int getVehicleSpeed() {
        return -1;
    }
}
