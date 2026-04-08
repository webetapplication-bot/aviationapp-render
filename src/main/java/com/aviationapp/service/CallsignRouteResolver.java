package com.aviationapp.service;

import java.util.HashMap;
import java.util.Map;

public class CallsignRouteResolver {

    private static final Map<String, String> PREFIX_TO_ORIGIN = new HashMap<>();

    static {
        PREFIX_TO_ORIGIN.put("ACA", "Montréal / Toronto");
        PREFIX_TO_ORIGIN.put("JZA", "Montréal / Toronto");
        PREFIX_TO_ORIGIN.put("QK", "Montréal / Toronto");
        PREFIX_TO_ORIGIN.put("POR", "Québec / Montréal");
        PREFIX_TO_ORIGIN.put("RAM", "Casablanca");
        PREFIX_TO_ORIGIN.put("AFR", "Paris");
        PREFIX_TO_ORIGIN.put("DLH", "Francfort");
        PREFIX_TO_ORIGIN.put("BAW", "Londres");
        PREFIX_TO_ORIGIN.put("AAL", "Dallas");
        PREFIX_TO_ORIGIN.put("UAL", "Chicago / Newark");
        PREFIX_TO_ORIGIN.put("DAL", "Atlanta");
        PREFIX_TO_ORIGIN.put("WJA", "Calgary");
        PREFIX_TO_ORIGIN.put("TSC", "Montréal / Québec");
        PREFIX_TO_ORIGIN.put("SWG", "Winnipeg");
    }

    public String resolveRoute(String callsign, String nearestAirportCode) {
        if (callsign == null || callsign.isBlank()) {
            return "Route inconnue";
        }

        String normalized = callsign.trim().toUpperCase();

        if (normalized.length() < 3) {
            return "Route inconnue";
        }

        String prefix = normalized.substring(0, 3);
        String origin = PREFIX_TO_ORIGIN.get(prefix);

        if (origin == null || origin.isBlank()) {
            return "Route inconnue";
        }

        if (nearestAirportCode == null || nearestAirportCode.isBlank() || "N/A".equalsIgnoreCase(nearestAirportCode)) {
            return origin + " → destination inconnue";
        }

        return origin + " → " + nearestAirportCode;
    }
}