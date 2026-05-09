package com.aviationapp.api;

import com.aviationapp.config.AppConfig;
import com.aviationapp.model.Aircraft;
import com.aviationapp.model.SearchArea;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class OpenSkyClient {

    private final ApiClient apiClient;

    public OpenSkyClient() {
        this.apiClient = new ApiClient();
    }

    public List<Aircraft> fetchAircraft(SearchArea area) throws Exception {
        String url = AppConfig.OPENSKY_STATES_URL
                + "?lamin=" + area.getMinLat()
                + "&lamax=" + area.getMaxLat()
                + "&lomin=" + area.getMinLon()
                + "&lomax=" + area.getMaxLon();

        String json = apiClient.get(url, buildHeaders());

        JSONObject root = new JSONObject(json);
        JSONArray states = root.optJSONArray("states");

        List<Aircraft> aircraftList = new ArrayList<>();

        if (states == null) {
            return aircraftList;
        }

        for (int i = 0; i < states.length(); i++) {
            JSONArray s = states.getJSONArray(i);

            String icao24 = s.isNull(0) ? null : s.getString(0);
            String callsign = s.isNull(1) ? null : s.getString(1).trim();
            String originCountry = s.isNull(2) ? null : s.getString(2);

            Double longitude = s.isNull(5) ? null : s.getDouble(5);
            Double latitude = s.isNull(6) ? null : s.getDouble(6);
            Double altitude = s.isNull(7) ? null : s.getDouble(7);
            boolean onGround = !s.isNull(8) && s.getBoolean(8);
            Double velocity = s.isNull(9) ? null : s.getDouble(9);
            Double trueTrack = s.isNull(10) ? null : s.getDouble(10);

            if (latitude == null || longitude == null) {
                continue;
            }

            Aircraft aircraft = new Aircraft(
                    icao24,
                    callsign,
                    originCountry,
                    latitude,
                    longitude,
                    altitude,
                    onGround,
                    velocity,
                    trueTrack
            );

            aircraft.setSource("OpenSky");
            aircraftList.add(aircraft);
        }

        return aircraftList;
    }

    private Map<String, String> buildHeaders() {
        String bearerToken = AppConfig.OPENSKY_BEARER_TOKEN;

        if (bearerToken == null || bearerToken.isBlank()) {
            return Collections.emptyMap();
        }

        return Map.of("Authorization", "Bearer " + bearerToken.trim());
    }
}
