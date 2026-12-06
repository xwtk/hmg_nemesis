package epp.ev;

import java.util.Arrays;

import org.json.JSONArray;
import org.json.JSONObject;

/** Car (what the car says, as AA's fuel types and ports) and Profile.forCar (the profile made the car's). */
public final class CarTest {
    static int failed;

    static void check(String what, boolean ok, Object got) {
        if (!ok) failed++;
        System.out.println((ok ? "ok   " : "FAIL ") + what + (ok ? "" : ": " + got));
    }

    public static void main(String[] a) throws Exception {
        check("2 Wh a step: 38700 = 77.4 kWh", Car.wh(38700) == 77400, Car.wh(38700));
        check("6900 = 13.8 kWh", Car.wh(6900) == 13800, Car.wh(6900));
        check("nothing outside 1-200 kWh", Car.wh(0) == 0 && Car.wh(-1) == 0 && Car.wh(499) == 0 && Car.wh(100001) == 0, "");
        check("model codes", "Kia EV6".equals(Car.model("CVEV")) && "Hyundai IONIQ 6".equals(Car.model("CEEV"))
                && "Hyundai IONIQ 5".equals(Car.model("NEEV")) && "Kia Niro EV".equals(Car.model("DE22EV")), Car.model("CVEV"));
        check("not an EV code: no name", "".equals(Car.model("DEPEHEV")) && "".equals(Car.model("DL3")) && "".equals(Car.model("ECOKMC")), Car.model("DEPEHEV"));

        Car ev = new Car(Car.ELECTRIC, " EV6 ", 38700, "USA");
        check("EV plugs in, name trimmed", ev.plugs() && ev.known() && "EV6".equals(ev.name), ev);
        check("EV: electric", Arrays.equals(ev.fuels(), new int[]{10}), Arrays.toString(ev.fuels()));
        check("USA EV: J1772 + Combo 1", Arrays.equals(ev.connectors(), new int[]{1, 4}), Arrays.toString(ev.connectors()));
        check("EUR EV: Mennekes + Combo 2", Arrays.equals(new Car(Car.ELECTRIC, "", 38700, "EUR").connectors(), new int[]{2, 5}), "");
        check("CHN EV: GB/T once", Arrays.equals(new Car(Car.ELECTRIC, "", 38700, "CHN").connectors(), new int[]{9}), "");
        check("no market: the head unit's answer", new Car(Car.ELECTRIC, "", 38700, "").connectors() == null, "");
        Car phev = new Car(Car.PHEV, "Niro", 6900, "USA");
        check("PHEV: gasoline + electric, AC only", Arrays.equals(phev.fuels(), new int[]{1, 10}) && Arrays.equals(phev.connectors(), new int[]{1}), "");
        Car hev = new Car(Car.HEV_GASOLINE, "K5", -1, "KOR");
        check("HEV: gasoline, no ports, no profile", Arrays.equals(hev.fuels(), new int[]{1}) && hev.connectors() == null && Profile.forCar(hev) == null, "");
        Car unknown = new Car(Car.UNKNOWN, "", -1, "USA");
        check("unknown engine: the head unit's answers", !unknown.known() && unknown.fuels() == null && unknown.connectors() == null, "");
        check("EV without capacity: no profile", Profile.forCar(new Car(Car.ELECTRIC, "EV6", -1, "USA")) == null, "");

        JSONObject p = new JSONObject(Profile.forCar(ev));
        check("name is the car's", "EV6".equals(p.getJSONObject("vehicle").getString("display_name")) && !p.getJSONObject("vehicle").has("model"), p.getJSONObject("vehicle"));
        check("capacity is the car's", p.getJSONObject("battery").getInt("maximum_energy_wh") == 77400, p.getJSONObject("battery"));
        JSONArray axis = p.getJSONObject("charging_contract").getJSONObject("vehicle_parameters").getJSONArray("vehicle_energy_axis_wh");
        check("energy axis ends at the capacity", axis.getInt(axis.length() - 1) == 77400 && axis.getInt(1) == Math.round(7400 * 77400 / 74000.0), axis);
        JSONObject n = new JSONObject(Profile.forCar(new Car(Car.ELECTRIC, "", 38700, "USA")));
        check("no name: a plain one, not a model", "Electric vehicle".equals(n.getJSONObject("vehicle").getString("display_name")), n.getJSONObject("vehicle"));

        JSONObject q = new JSONObject(Profile.forCar(phev));
        JSONArray w = q.getJSONObject("charging_contract").getJSONObject("vehicle_parameters").getJSONArray("vehicle_charge_axis_w");
        boolean capped = true;
        for (int i = 0; i < w.length(); i++) capped &= w.getInt(i) <= 10900;
        JSONArray c = q.getJSONArray("connectors");
        check("PHEV: curve and DC at AC power", capped && c.getJSONObject(0).getInt("maximum_power_w") == 10900 && c.getJSONObject(1).getInt("maximum_power_w") == 10900, q);
        check("PHEV profile still loads", new org.egmp.carplay.ev.app.VehicleSource(null, Profile.forCar(phev)).dcW == 10900, "");
        check("EV profile loads", new org.egmp.carplay.ev.app.VehicleSource(null, Profile.forCar(ev)).dcW == 233000, "");

        System.out.println(failed == 0 ? "CarTest: all passed" : "CarTest: " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }
}
