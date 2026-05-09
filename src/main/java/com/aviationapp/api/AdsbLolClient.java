package com.aviationapp.api;

import com.aviationapp.config.AppConfig;
import com.aviationapp.model.Aircraft;
import com.aviationapp.model.AircraftDetails;
import com.aviationapp.model.SearchArea;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdsbLolClient {

    private final ApiClient apiClient;
    private final Map<String, JSONObject> aircraftByIcaoCache;

    public AdsbLolClient() {
        this.apiClient = new ApiClient();
        this.aircraftByIcaoCache = new HashMap<>();
    }

    public List<Aircraft> fetchAircraft(SearchArea area) throws Exception {
        double radiusNm = Math.min(
                AppConfig.ADSB_LOL_MAX_RADIUS_NM,
                area.getRadiusKm() / 1.852
        );

        String url = String.format(
                Locale.US,
                "%s/lat/%.6f/lon/%.6f/dist/%.1f",
                AppConfig.ADSB_LOL_V2_BASE_URL,
                area.getCenterLat(),
                area.getCenterLon(),
                radiusNm
        );

        String json = apiClient.get(url);
        JSONObject root = new JSONObject(json);
        JSONArray aircraftArray = root.optJSONArray("ac");

        if (aircraftArray == null) {
            aircraftArray = root.optJSONArray("aircraft");
        }

        List<Aircraft> aircraftList = new ArrayList<>();

        if (aircraftArray == null) {
            return aircraftList;
        }

        for (int i = 0; i < aircraftArray.length(); i++) {
            JSONObject ac = aircraftArray.optJSONObject(i);
            if (ac == null) {
                continue;
            }

            Double latitude = readDouble(ac, "lat");
            Double longitude = readDouble(ac, "lon");

            if (latitude == null || longitude == null) {
                continue;
            }

            Double altitudeMeters = readAltitudeMeters(ac);
            boolean onGround = isGroundAircraft(ac);
            Double groundSpeedKnots = readDouble(ac, "gs");
            Double velocityMetersPerSecond = groundSpeedKnots == null
                    ? null
                    : groundSpeedKnots * 0.514444;

            Aircraft aircraft = new Aircraft(
                    firstNonBlank(readString(ac, "hex"), readString(ac, "icao24")),
                    firstNonBlank(readString(ac, "flight"), readString(ac, "callsign")),
                    readString(ac, "country"),
                    latitude,
                    longitude,
                    altitudeMeters,
                    onGround,
                    velocityMetersPerSecond,
                    readDouble(ac, "track")
            );

            aircraft.setSource("ADSB.lol");
            cacheAircraftObject(aircraft.getIcao24(), ac);
            aircraftList.add(aircraft);
        }

        return aircraftList;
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

        JSONObject cachedAircraft = aircraftByIcaoCache.get(icao24);
        if (cachedAircraft != null) {
            applyAircraftDetails(cachedAircraft, details);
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

            applyAircraftDetails(ac, details);

        } catch (Exception e) {
            System.err.println("ADS-B lol - impossible d'enrichir "
                    + aircraft.getDisplayCallsign() + " (" + aircraft.getIcao24() + ") : "
                    + e.getMessage());
        }
    }

    private void applyAircraftDetails(JSONObject ac, AircraftDetails details) {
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

    private void cacheAircraftObject(String icao24, JSONObject aircraftObject) {
        String normalizedIcao = normalizeIcao(icao24);

        if (normalizedIcao != null && aircraftObject != null) {
            aircraftByIcaoCache.put(normalizedIcao, aircraftObject);
        }
    }

    private Double readAltitudeMeters(JSONObject object) {
        Object barometricAltitude = object.opt("alt_baro");

        if (barometricAltitude instanceof String
                && "ground".equalsIgnoreCase(((String) barometricAltitude).trim())) {
            return 0.0;
        }

        Double altitudeFeet = readDouble(object, "alt_baro");

        if (altitudeFeet == null) {
            altitudeFeet = readDouble(object, "alt_geom");
        }

        return altitudeFeet == null ? null : altitudeFeet * 0.3048;
    }

    private boolean isGroundAircraft(JSONObject object) {
        Object barometricAltitude = object.opt("alt_baro");

        return barometricAltitude instanceof String
                && "ground".equalsIgnoreCase(((String) barometricAltitude).trim());
    }

    private Double readDouble(JSONObject object, String key) {
        if (object == null || key == null || !object.has(key) || object.isNull(key)) {
            return null;
        }

        Object value = object.opt(key);

        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }

        if (value instanceof String) {
            String text = ((String) value).trim();

            if (text.isEmpty()) {
                return null;
            }

            try {
                return Double.parseDouble(text);
            } catch (NumberFormatException e) {
                return null;
            }
        }

        return null;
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
