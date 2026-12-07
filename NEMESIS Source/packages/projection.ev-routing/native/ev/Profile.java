package epp.ev;

import org.json.JSONArray;
import org.json.JSONObject;

/** The released mod's profile.json, as text; forCar makes it this car's. */
final class Profile {
    private Profile() {}

    /**
     * The profile with this car's name and battery: the charging curve's energy axis is scaled to the car's capacity (no
     * car signal gives the curve itself), and a plug-in hybrid's is capped at AC charging, with no DC. null if the car
     * doesn't plug in or didn't give its battery's capacity.
     */
    static String forCar(Car car) throws Exception {
        if (!car.plugs() || car.capacityWh < 1000 || car.capacityWh > 200000) return null;
        JSONObject p = new JSONObject(JSON);
        String name = car.name.length() > 0 ? car.name : "Electric vehicle";
        JSONObject v = new JSONObject();
        v.put("default_display_name", name);
        v.put("display_name", name);
        p.put("vehicle", v);
        p.put("profile_id", "car");
        JSONObject battery = p.getJSONObject("battery");
        double k = car.capacityWh / (double) battery.getInt("maximum_energy_wh");
        battery.put("maximum_energy_wh", car.capacityWh);
        JSONObject cp = p.getJSONObject("charging_contract").getJSONObject("vehicle_parameters");
        scale(cp.getJSONArray("vehicle_energy_axis_wh"), k, car.capacityWh);
        scale(cp.getJSONArray("energy_w_per_h"), k, -1);
        // the market's ports (CarPlay's ConnectorType), DC first
        JSONArray connectors = p.getJSONArray("connectors");
        String[] ports = car.carplayConnectors();
        connectors.getJSONObject(0).put("type", ports[0]);
        connectors.getJSONObject(1).put("type", ports[1]);
        if (car.engine == Car.PHEV) {
            int ac = connectors.getJSONObject(1).getInt("maximum_power_w");
            for (int i = 0; i < connectors.length(); i++) connectors.getJSONObject(i).put("maximum_power_w", ac);
            JSONArray w = cp.getJSONArray("vehicle_charge_axis_w");
            for (int i = 0; i < w.length(); i++) w.put(i, Math.min(w.getInt(i), ac));
        }
        return p.toString();
    }

    /** each value times k, the last set to last (when not -1) so the axis ends at the battery's capacity */
    private static void scale(JSONArray a, double k, int last) throws Exception {
        for (int i = 0; i < a.length(); i++) a.put(i, (int) Math.round(a.getDouble(i) * k));
        if (last >= 0) a.put(a.length() - 1, last);
    }

    static final String JSON = "{\n"
            + "  \"schema_version\": 1,\n"
            + "  \"profile_id\": \"hyundai.ioniq6.us.77kwh.awd20\",\n"
            + "  \"profile_version\": 1,\n"
            + "  \"vehicle\": {\n"
            + "    \"manufacturer\": \"Hyundai\",\n"
            + "    \"model\": \"Ioniq 6\",\n"
            + "    \"market\": \"US\",\n"
            + "    \"default_display_name\": \"Hyundai Ioniq 6\",\n"
            + "    \"display_name\": \"Hyundai Ioniq 6\"\n"
            + "  },\n"
            + "  \"battery\": {\n"
            + "    \"minimum_energy_wh\": 0,\n"
            + "    \"maximum_energy_wh\": 74000\n"
            + "  },\n"
            + "  \"connectors\": [\n"
            + "    {\n"
            + "      \"type\": \"ccs1\",\n"
            + "      \"maximum_power_w\": 233000\n"
            + "    },\n"
            + "    {\n"
            + "      \"type\": \"j1772\",\n"
            + "      \"maximum_power_w\": 10900\n"
            + "    }\n"
            + "  ],\n"
            + "  \"charging_contract\": {\n"
            + "    \"model_id\": 12582922,\n"
            + "    \"vehicle_parameters\": {\n"
            + "      \"vehicle_energy_axis_wh\": [\n"
            + "        0,\n"
            + "        7400,\n"
            + "        33300,\n"
            + "        37000,\n"
            + "        51800,\n"
            + "        59200,\n"
            + "        62900,\n"
            + "        66600,\n"
            + "        70300,\n"
            + "        72520,\n"
            + "        74000\n"
            + "      ],\n"
            + "      \"vehicle_charge_axis_w\": [\n"
            + "        205000,\n"
            + "        221000,\n"
            + "        233000,\n"
            + "        186000,\n"
            + "        184000,\n"
            + "        158000,\n"
            + "        122000,\n"
            + "        63000,\n"
            + "        40000,\n"
            + "        23000,\n"
            + "        12000\n"
            + "      ],\n"
            + "      \"energy_w_per_h\": [\n"
            + "        0,\n"
            + "        3500,\n"
            + "        7050,\n"
            + "        10800,\n"
            + "        14450,\n"
            + "        17900,\n"
            + "        21600,\n"
            + "        25200,\n"
            + "        28850,\n"
            + "        32550,\n"
            + "        36200,\n"
            + "        39750,\n"
            + "        43400,\n"
            + "        47250,\n"
            + "        50700,\n"
            + "        54650,\n"
            + "        58250,\n"
            + "        62100,\n"
            + "        65750,\n"
            + "        69550,\n"
            + "        73650\n"
            + "      ],\n"
            + "      \"efficiency_factor\": 0.95\n"
            + "    }\n"
            + "  },\n"
            + "  \"consumption_contract\": {\n"
            + "    \"model_id\": 12582921,\n"
            + "    \"vehicle_parameters\": {\n"
            + "      \"vehicle_auxiliary_power_w\": 400.0,\n"
            + "      \"vehicle_consumption_values_wh_per_m\": [\n"
            + "        0.1961,\n"
            + "        0.1586,\n"
            + "        0.16808,\n"
            + "        0.18609,\n"
            + "        0.14973,\n"
            + "        0.14973,\n"
            + "        0.1593,\n"
            + "        0.17852,\n"
            + "        0.19714,\n"
            + "        0.22481\n"
            + "      ],\n"
            + "      \"vehicle_altitude_gain_consumption_wh_per_m\": 6.29,\n"
            + "      \"vehicle_altitude_loss_consumption_wh_per_m\": 4.24\n"
            + "    }\n"
            + "  }\n"
            + "}\n";
}
