package epp.ev;

import java.io.ByteArrayOutputStream;

import org.egmp.carplay.ev.app.RoadModel;
import org.egmp.carplay.ev.app.VehicleSource;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Android Auto's energy model (SensorBatch field 23) from what CarPlay is sent: a Snapshot's energy and its charging and
 * consumption contracts. Protobuf, written by hand; the field numbers are in native/README.md.
 *
 * Energy, charge power and climate power go over as they are. Consumption can't: Apple takes ten Wh/m values, Google a road
 * load F = A + C v². RoadModel gives its shape; its size is set so that steady driving at 110 km/h costs whPerM
 * (VehicleSource.roadWhPerM: the mean of the ten, with the scale learned on faster roads).
 */
final class AaModel {
    static final int[] CHARGERS_W = {350000, 250000, 200000, 150000, 100000, 50000, 11000, 7000};

    private AaModel() {}

    /** the message as it goes out: type 0x8003 (sensor batch), then the batch */
    static byte[] frame(VehicleSource.Snapshot s, double whPerM) throws Exception {
        Out o = new Out();
        o.b.write(0x80);
        o.b.write(0x03);
        o.msg(23, model(s, whPerM));
        return o.b.toByteArray();
    }

    static Out model(VehicleSource.Snapshot s, double whPerM) throws Exception {
        JSONObject ch = new JSONObject(new String(s.charging, "UTF-8")).getJSONObject("vehicle_parameters");
        JSONArray e = ch.getJSONArray("vehicle_energy_axis_wh"), w = ch.getJSONArray("vehicle_charge_axis_w");
        double k = RoadModel.factor(whPerM);
        int max = s.values[1];

        Out m = new Out();
        Out battery = new Out();
        battery.msg(2, quantity(s.values[0]));
        battery.msg(3, quantity(s.values[2]));
        battery.msg(4, quantity(max));
        battery.real(6, 1.225f);
        m.msg(1, battery);

        Out road = new Out();
        road.msg(1, new Out().real(1, (float) (RoadModel.SHAPE_A * k)));
        road.msg(2, new Out().real(1, 0f));
        road.msg(3, new Out().real(1, (float) (RoadModel.SHAPE_C * k)));
        m.msg(2, road);

        Out drive = new Out();
        for (int v = 0; v <= 40; v += 5) {
            Out row = new Out().real(1, v);
            for (int p = 0; p <= 200000; p += 20000) row.msg(2, point(p, RoadModel.driveLoss(p, v)));
            drive.msg(7, row);
        }
        m.msg(3, drive);

        Out limits = new Out();
        for (int i = 0; i < e.length(); i++) limits.msg(1, new Out().num(1, e.getInt(i)).num(2, w.getInt(i)));
        m.msg(4, limits);

        Out pack = new Out();
        for (int p = 0; p <= 200000; p += 10000) pack.msg(4, point(p, RoadModel.packLoss(p)));
        m.msg(5, pack);

        // the live climate and accessory power, whatever the outside temperature
        for (int t = -30; t <= 50; t += 20) m.msg(7, new Out().real(1, t).msg(4, quantity((int) Math.round(s.auxiliaryW))));

        Out times = new Out();
        double eff = ch.getDouble("efficiency_factor");
        for (int c : CHARGERS_W) {
            Out t = new Out().num(1, c);
            // (Wh still to go to full, seconds that takes), from nearly empty to nearly full
            for (int pct = 95; pct >= 5; pct -= 5) {
                int left = (int) ((long) max * pct / 100);
                t.msg(2, new Out().num(1, left).num(2, (int) Math.round(seconds(e, w, max - left, max, c * eff))));
            }
            times.msg(1, t);
        }
        m.msg(8, times);
        return m;
    }

    /** from one energy to another at the lower of the car's curve and the charger */
    static double seconds(JSONArray e, JSONArray w, double from, double to, double charger) throws Exception {
        double s = 0, step = 100;
        for (double x = from; x < to; x += step) {
            double d = Math.min(step, to - x);
            s += d * 3600 / Math.min(charger, power(e, w, x + d / 2));
        }
        return s;
    }

    static double power(JSONArray e, JSONArray w, double x) throws Exception {
        for (int i = 1; i < e.length(); i++)
            if (x <= e.getDouble(i)) {
                double a = e.getDouble(i - 1), b = e.getDouble(i);
                return w.getDouble(i - 1) + (w.getDouble(i) - w.getDouble(i - 1)) * (x - a) / (b - a);
            }
        return w.getDouble(w.length() - 1);
    }

    static Out quantity(int v) {
        return new Out().num(1, v);
    }

    /** x is a sint32 (zigzag) */
    static Out point(int x, double y) {
        return new Out().num(1, (long) x << 1).msg(2, quantity((int) Math.round(y)));
    }

    static final class Out {
        final ByteArrayOutputStream b = new ByteArrayOutputStream();

        private void varint(long v) {
            for (; (v & ~0x7fL) != 0; v >>>= 7) b.write((int) (v & 0x7f | 0x80));
            b.write((int) v);
        }

        Out num(int field, long v) {
            varint(field << 3);
            varint(v);
            return this;
        }

        Out real(int field, float v) {
            varint(field << 3 | 5);
            int x = Float.floatToIntBits(v);
            for (int i = 0; i < 4; i++) b.write(x >>> 8 * i);
            return this;
        }

        Out msg(int field, Out m) {
            varint(field << 3 | 2);
            varint(m.b.size());
            byte[] x = m.b.toByteArray();
            b.write(x, 0, x.length);
            return this;
        }
    }
}
