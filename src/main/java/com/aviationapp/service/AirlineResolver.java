package com.aviationapp.service;

import java.util.HashMap;
import java.util.Map;

public class AirlineResolver {

    private static final Map<String, String> AIRLINES = new HashMap<>();

    static {
        // Canada
        AIRLINES.put("ACA", "Air Canada");
        AIRLINES.put("JZA", "Air Canada Jazz");
        AIRLINES.put("WJA", "WestJet");
        AIRLINES.put("TSC", "Air Transat");
        AIRLINES.put("SWG", "Sunwing");

        // USA
        AIRLINES.put("UAL", "United Airlines");
        AIRLINES.put("DAL", "Delta Air Lines");
        AIRLINES.put("AAL", "American Airlines");
        AIRLINES.put("SWA", "Southwest Airlines");
        AIRLINES.put("JBU", "JetBlue");

        // Cargo
        AIRLINES.put("FDX", "FedEx");
        AIRLINES.put("UPS", "UPS");

        // Europe
        AIRLINES.put("AFR", "Air France");
        AIRLINES.put("DLH", "Lufthansa");
        AIRLINES.put("BAW", "British Airways");
        AIRLINES.put("KLM", "KLM");

        // Afrique / autres
        AIRLINES.put("RAM", "Royal Air Maroc");
    }

    public String resolve(String callsign) {
        if (callsign == null || callsign.isBlank()) {
            return null;
        }

        String normalized = callsign.trim().toUpperCase();
        if (normalized.length() < 3) {
            return null;
        }

        String prefix = normalized.substring(0, 3);
        return AIRLINES.get(prefix);
    }
}