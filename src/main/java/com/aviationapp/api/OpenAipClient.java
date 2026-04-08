package com.aviationapp.api;

import com.aviationapp.model.Aircraft;
import com.aviationapp.model.AircraftDetails;

import java.util.ArrayList;
import java.util.List;

public class OpenAipClient {

    private final List<AirportRef> airports;

    public OpenAipClient() {
        this.airports = buildAirportDatabase();
    }

    public void enrichAircraftContext(Aircraft aircraft, AircraftDetails details) {
        if (aircraft == null || details == null) {
            return;
        }

        enrichNearestAirportFromLocalDatabase(aircraft, details);

        // Infos volontairement désactivées : non pertinentes pour l'utilisateur
        details.setNearbyAirspaceName(null);
        details.setNearbyAirspaceType(null);
    }

    private void enrichNearestAirportFromLocalDatabase(Aircraft aircraft, AircraftDetails details) {
        AirportRef nearest = null;
        double bestDistanceKm = Double.MAX_VALUE;

        for (AirportRef airport : airports) {
            double distanceKm = computeDistanceKm(
                    aircraft.getLatitude(),
                    aircraft.getLongitude(),
                    airport.latitude,
                    airport.longitude
            );

            if (distanceKm < bestDistanceKm) {
                bestDistanceKm = distanceKm;
                nearest = airport;
            }
        }

        if (nearest == null) {
            details.setNearestAirportName("N/A");
            details.setNearestAirportCode("N/A");
            details.setNearestAirportDistanceKm(null);
            return;
        }

        details.setNearestAirportName(nearest.name);
        details.setNearestAirportCode(nearest.code);
        details.setNearestAirportDistanceKm(bestDistanceKm);
    }

    private List<AirportRef> buildAirportDatabase() {
        List<AirportRef> list = new ArrayList<>();

        // Québec / Montréal / Ontario / Est Canada
        list.add(new AirportRef("YUL", "Aéroport international Montréal-Trudeau", 45.4706, -73.7408));
        list.add(new AirportRef("YQB", "Aéroport international Jean-Lesage de Québec", 46.7911, -71.3933));
        list.add(new AirportRef("CYRQ", "Aéroport de Trois-Rivières", 46.3528, -72.6794));
        list.add(new AirportRef("YMX", "Aéroport international de Montréal-Mirabel", 45.6795, -74.0387));
        list.add(new AirportRef("YHU", "Aéroport de Saint-Hubert", 45.5175, -73.4169));
        list.add(new AirportRef("YOW", "Aéroport international d’Ottawa", 45.3225, -75.6692));
        list.add(new AirportRef("YSC", "Aéroport de Sherbrooke", 45.4386, -71.6914));
        list.add(new AirportRef("YBG", "Aéroport de Bagotville", 48.3306, -70.9964));
        list.add(new AirportRef("YFC", "Aéroport international de Fredericton", 45.8689, -66.5372));
        list.add(new AirportRef("YQM", "Aéroport international Roméo-LeBlanc du Grand Moncton", 46.1122, -64.6786));
        list.add(new AirportRef("YHZ", "Aéroport international Stanfield d’Halifax", 44.8808, -63.5086));
        list.add(new AirportRef("YYT", "Aéroport international de St. John’s", 47.6186, -52.7519));

        // USA proches / nord-est
        list.add(new AirportRef("KBTV", "Burlington International Airport", 44.4719, -73.1533));
        list.add(new AirportRef("KALB", "Albany International Airport", 42.7483, -73.8017));
        list.add(new AirportRef("KBOS", "Boston Logan International Airport", 42.3656, -71.0096));
        list.add(new AirportRef("KJFK", "John F. Kennedy International Airport", 40.6413, -73.7781));
        list.add(new AirportRef("KEWR", "Newark Liberty International Airport", 40.6895, -74.1745));
        list.add(new AirportRef("KLGA", "LaGuardia Airport", 40.7769, -73.8740));

        return list;
    }

    private double computeDistanceKm(double lat1, double lon1, double lat2, double lon2) {
        double earthRadiusKm = 6371.0;

        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadiusKm * c;
    }

    private static class AirportRef {
        private final String code;
        private final String name;
        private final double latitude;
        private final double longitude;

        private AirportRef(String code, String name, double latitude, double longitude) {
            this.code = code;
            this.name = name;
            this.latitude = latitude;
            this.longitude = longitude;
        }
    }
}