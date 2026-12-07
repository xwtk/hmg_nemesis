package org.egmp.carplay.ev.app;

import java.io.File;

/** Reaches VehicleSource's and Calibration's package-private parts for AaModelTest. */
public class AaData {
    public static VehicleSource.Snapshot snapshot(String profile, double soc, int range, Integer aux) throws Exception {
        org.json.JSONObject p = new org.json.JSONObject(profile);
        return VehicleSource.encode(0, p.getJSONObject("battery").getInt("maximum_energy_wh"), p.getJSONObject("charging_contract").toString(),
                p.getJSONObject("consumption_contract").toString(), soc, range, aux, true);
    }

    /** drives km at whKm in one calibration, with the other app's copy loaded before; returns what the file then says */
    public static double[] shared(File f) {
        Calibration carplay = Calibration.load(f, 172, 74000), auto = Calibration.load(f, 172, 74000);
        drive(carplay, 90, 172);
        double one = Calibration.load(f, 172, 74000).km;
        drive(auto, 90, 172);
        return new double[]{one, Calibration.load(f, 172, 74000).km};
    }

    /** {overall scale, road scale} after 200 km at a speed and consumption, climate off */
    public static double[] learn(double... kmhWhKm) {
        Calibration c = new Calibration(null, 172, 74000);
        for (int i = 0; i < kmhWhKm.length; i += 2) drive(c, kmhWhKm[i], kmhWhKm[i + 1]);
        return new double[]{c.scale(), c.roadScale()};
    }

    private static void drive(Calibration c, double kmh, double whKm) {
        double soc = 100, wh = 0, odo = 1000;
        long t = 1;
        c.observe(t, null, null, 0); // a new drive
        for (int i = 0; odo < 1200; i++, t += 5000000000L) {
            odo += kmh * 5 / 3600;
            wh += kmh * 5 / 3600 * whKm;
            c.observe(t, soc - Math.floor(wh / 370) * 0.5, odo, 0);
        }
    }
}
