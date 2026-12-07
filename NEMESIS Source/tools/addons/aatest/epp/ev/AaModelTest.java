package epp.ev;

import java.io.File;
import java.io.FileOutputStream;

import org.egmp.carplay.ev.app.AaData;
import org.egmp.carplay.ev.app.RoadModel;
import org.egmp.carplay.ev.app.VehicleSource;
import org.json.JSONObject;

/** AaModel's numbers from a fixed reading, and the learning file two apps share. Run: README.md */
public class AaModelTest {
    static int fails;

    static void check(String what, boolean ok) {
        if (!ok) fails++;
        System.out.println((ok ? "ok   " : "FAIL ") + what);
    }

    static void learned(String what, double[] scales, double road) {
        check(String.format("%s: road %.3f (overall %.3f)", what, scales[1], scales[0]), Math.abs(scales[1] - road) < 0.02 && scales[0] >= 0.9);
    }

    public static void main(String[] a) throws Exception {
        VehicleSource.Snapshot s = AaData.snapshot(Profile.JSON, 60, 250, 800);
        byte[] f = AaModel.frame(s, 0.172);
        check("frame: " + f.length + " B, type 0x8003, field 23", (f[0] & 255) == 0x80 && f[1] == 3 && (f[2] & 255) == 0xba && f[3] == 1);
        double k = RoadModel.factor(0.172);
        check("110 km/h costs the mean consumption", Math.abs(RoadModel.whPerM(k, RoadModel.REF_MPS) - 0.172) < 1e-6);
        for (int v = 50; v <= 130; v += 20) System.out.printf("     %d km/h: %.0f Wh/km%n", v, 1000 * RoadModel.whPerM(k, v / 3.6));
        JSONObject ch = new JSONObject(new String(s.charging, "UTF-8")).getJSONObject("vehicle_parameters");
        double t = AaModel.seconds(ch.getJSONArray("vehicle_energy_axis_wh"), ch.getJSONArray("vehicle_charge_axis_w"), 7400, 59200, 350000 * .95) / 60;
        check(String.format("10-80 %% at 350 kW: %.1f min (Hyundai says 18)", t), t > 13 && t < 22);
        double city = 110, highway = 1000 * RoadModel.whPerM(k, 100 / 3.6);
        learned("city only: the highway stays the profile's", AaData.learn(35, city), 1.0);
        learned("highway as expected", AaData.learn(100, highway), 1.0);
        learned("highway 15 % above", AaData.learn(100, highway * 1.15), 1.15);
        learned("highway 5 % below", AaData.learn(100, highway * 0.95), 0.95);
        learned("highway 25 % below: no lower than 0.9", AaData.learn(100, highway * 0.75), 0.90);
        learned("highway 15 % above, then city", AaData.learn(100, highway * 1.15, 35, city), 1.15);
        File c = File.createTempFile("evcal", ".json");
        c.delete();
        double[] km = AaData.shared(c);
        check("both apps' drives add up: " + Math.round(km[0]) + " then " + Math.round(km[1]) + " km", km[0] > 100 && km[1] > 1.9 * km[0]);
        c.delete();
        if (a.length > 0) {
            FileOutputStream o = new FileOutputStream(a[0]);
            o.write(f, 2, f.length - 2);
            o.close();
        }
        System.exit(fails == 0 ? 0 : 1);
    }
}
