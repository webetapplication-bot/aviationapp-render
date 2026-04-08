package com.aviationapp.api;

import com.aviationapp.config.AppConfig;
import com.aviationapp.model.Aircraft;
import com.aviationapp.model.AircraftDetails;
import org.json.JSONArray;
import org.json.JSONObject;

public class AdsbLolClient {

    private final ApiClient apiClient;

    public AdsbLolClient() {
        this.apiClient = new ApiClient();
    }

    public void enrichAircraftDetails(Aircraft aircraft, AircraftDetails details) {
        if (aircraft == null || details == null) {
            return;
        }

        if (AppConfig.USE_MOCK_ENRICHMENT) {
            enrichWithMockData(details);
            return;
        }

        String icao24 = normalizeIcao(aircraft.getIcao24());
        if (icao24 == null) {
            return;
        }

        try {
            String url = AppConfig.ADSB_LOL_V2_BASE_URL + "/hex/" + icao24;
            String json = apiClient.get(url);

            JSONObject root = new JSONObject(json);
            JSONObject ac = extractAircraftObject(root);

            if (ac == null) {
                return;
            }

            String rawTypeCode = firstNonBlank(
                    readString(ac, "t"),
                    readString(ac, "typeCode"),
                    readString(ac, "dbType"),
                    readString(ac, "type")
            );

            if ("adsb_icao".equalsIgnoreCase(rawTypeCode)) {
                rawTypeCode = null;
            }

            String aircraftFamily = normalizeAircraftFamily(rawTypeCode);

            details.setAircraftType(aircraftFamily != null ? aircraftFamily : "N/A");
            details.setAircraftModel(rawTypeCode != null ? rawTypeCode : "N/A");

            details.setRegistration(firstNonBlank(
                    readString(ac, "reg"),
                    readString(ac, "registration"),
                    readString(ac, "r")
            ));

            String rawOperator = firstNonBlank(
                    readString(ac, "ownOp"),
                    readString(ac, "operator"),
                    readString(ac, "op"),
                    readString(ac, "airline"),
                    readString(ac, "company")
            );

            details.setOperator(rawOperator != null ? rawOperator : "N/A");
            details.setAirline(rawOperator != null ? rawOperator : "N/A");

            details.setAircraftCategory(null);

        } catch (Exception e) {
            System.err.println("ADS-B lol - impossible d'enrichir "
                    + aircraft.getDisplayCallsign() + " (" + aircraft.getIcao24() + ") : "
                    + e.getMessage());
        }
    }

    private JSONObject extractAircraftObject(JSONObject root) {
        if (root == null) {
            return null;
        }

        JSONArray acArray = root.optJSONArray("ac");
        if (acArray != null && !acArray.isEmpty()) {
            JSONObject first = acArray.optJSONObject(0);
            if (first != null) {
                return first;
            }
        }

        JSONArray aircraftArray = root.optJSONArray("aircraft");
        if (aircraftArray != null && !aircraftArray.isEmpty()) {
            JSONObject first = aircraftArray.optJSONObject(0);
            if (first != null) {
                return first;
            }
        }

        JSONObject aircraftObject = root.optJSONObject("aircraft");
        if (aircraftObject != null) {
            return aircraftObject;
        }

        return root;
    }

    private String normalizeAircraftFamily(String typeCode) {
        if (typeCode == null || typeCode.isBlank()) {
            return null;
        }

        String code = typeCode.trim().toUpperCase();

        if (code.startsWith("A")) {
            return "Airbus";
        }

        if (code.startsWith("B")) {
            return "Boeing";
        }

        if (code.startsWith("E")) {
            return "Embraer";
        }

        if (code.startsWith("CRJ")) {
            return "Bombardier CRJ";
        }

        if (code.startsWith("DH8") || code.startsWith("DHC")) {
            return "De Havilland";
        }

        if (code.startsWith("PC12") || code.startsWith("PC24")) {
            return "Pilatus";
        }

        if (code.startsWith("BE")) {
            return "Beechcraft";
        }

        if (code.startsWith("C")) {
            return "Cessna";
        }

        return code;
    }

    private String normalizeIcao(String icao24) {
        if (icao24 == null || icao24.isBlank()) {
            return null;
        }
        return icao24.trim().toLowerCase();
    }

    private String readString(JSONObject object, String key) {
        if (object == null || key == null || !object.has(key) || object.isNull(key)) {
            return null;
        }

        Object value = object.opt(key);
        if (value == null) {
            return null;
        }

        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }

        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }

        return null;
    }

    private void enrichWithMockData(AircraftDetails details) {
        details.setAircraftType("Airbus");
        details.setAircraftModel("A320");
        details.setRegistration("C-FV3X");
        details.setOperator("Air Canada");
        details.setAirline("Air Canada");
        details.setAircraftCategory(null);
    }
}