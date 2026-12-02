package com.hkmc.micom;

/**
 * Compile-only stand-in for the head unit's own class (automotive.jar, on the boot class path): only what
 * cp-climate's ParkGuard overrides. Never packaged; the car's class is used at run time.
 */
public class VehicleInfoListener {
    public VehicleInfoListener() {
    }

    /** 0 P, 5 D, 6 N, 7 R, 0xff none (DiPO's own listener, LocationInfoManager) */
    public void onGearStatus(int gear) {
    }

    /** km/h */
    public void onVehicleSpeedChanged(int speed) {
    }
}
