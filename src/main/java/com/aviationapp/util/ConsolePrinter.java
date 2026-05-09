package com.aviationapp.util;

import com.aviationapp.model.Aircraft;
import com.aviationapp.model.AircraftDetails;
import com.aviationapp.model.FilterCriteria;
import com.aviationapp.model.UserPosition;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ConsolePrinter {

    // =========================
    // RÉSUMÉ RECHERCHE
    // =========================
    public static void afficherResumeRecherche(UserPosition utilisateur,
                                               FilterCriteria criteria,
                                               int resultCount) {

        System.out.println("=== PARAMÈTRES DE RECHERCHE ===");
        System.out.println("Latitude utilisateur  : " + formatDouble(utilisateur.getLatitude()));
        System.out.println("Longitude utilisateur : " + formatDouble(utilisateur.getLongitude()));
        System.out.println("Rayon max             : " + formatDouble(criteria.getMaxDistanceKm()) + " km");
        System.out.println("Angle de vue          : " + formatDouble(criteria.getViewAngleDeg()) + "°");

        if (criteria.getMinAltitudeMeters() != null) {
            System.out.println("Altitude minimale     : " + formatDouble(criteria.getMinAltitudeMeters()) + " m");
        } else {
            System.out.println("Altitude minimale     : N/A");
        }

        System.out.println("Avions en vol seuls   : " + (criteria.isOnlyInFlight() ? "Oui" : "Non"));
        System.out.println("Résultats retenus     : " + resultCount);
        System.out.println("================================");
    }

    // =========================
    // LISTE SIMPLE
    // =========================
    public static void afficherListeAvions(List<Aircraft> aircraftList) {
        if (aircraftList == null || aircraftList.isEmpty()) {
            System.out.println("Aucun avion visible.");
            return;
        }

        System.out.println("Avions visibles :");

        for (Aircraft aircraft : aircraftList) {
            System.out.println("--------------------------------------------------");
            System.out.println("Callsign         : " + safeText(aircraft.getDisplayCallsign()));
            System.out.println("Distance         : " + formatDouble(aircraft.getDistanceKm()) + " km");
            System.out.println("Direction        : " + formatDouble(aircraft.getDirectionDeg()) + "°");
        }
    }

    // =========================
    // LISTE ENRICHIE
    // =========================
    public static void afficherListeAvionsEnrichis(List<AircraftDetails> list) {
        if (list == null || list.isEmpty()) {
            System.out.println("Aucun avion visible.");
            return;
        }

        System.out.println("Avions visibles enrichis :");

        for (AircraftDetails details : list) {
            Aircraft aircraft = details.getAircraft();

            System.out.println("==================================================");
            System.out.println("Callsign         : " + safeText(aircraft.getDisplayCallsign()));
            System.out.println("Type d’avion     : " + safeText(details.getAircraftType()));
            System.out.println("Modèle           : " + safeText(details.getAircraftModel()));
            System.out.println("Compagnie        : " + chooseAirlineOrOperator(details));
            //System.out.println("Aéroport proche  : " + safeAirport(details));
            System.out.println("Distance avion   : " + formatDouble(aircraft.getDistanceKm()) + " km");
            System.out.println("Direction        : " + formatDouble(aircraft.getDirectionDeg()) + "°");
            System.out.println("Résumé           : " + safeText(details.getUserFriendlyDescription()));
            System.out.println("==================================================");
        }
    }

    // =========================
    // MODE BALAYAGE
    // =========================
    public static void afficherEnteteBalayage(double heading) {
        System.out.println("\n===== ORIENTATION : " + formatDouble(heading) + "° =====");
    }

    public static void afficherResumeGlobalBalayage(Map<Double, Integer> results) {
        System.out.println("\n===== RÉSUMÉ GLOBAL =====");

        for (Map.Entry<Double, Integer> entry : results.entrySet()) {
            System.out.println("Orientation " + formatDouble(entry.getKey()) + "° → "
                    + entry.getValue() + " avion(s)");
        }

        System.out.println("==========================");
    }

    // =========================
    // UTILS
    // =========================
    private static String chooseAirlineOrOperator(AircraftDetails details) {
        String airline = safeTextOrNull(details.getAirline());
        if (airline != null) return airline;

        String operator = safeTextOrNull(details.getOperator());
        if (operator != null) return operator;

        return "N/A";
    }

    private static String safeAirport(AircraftDetails details) {
        String code = safeTextOrNull(details.getNearestAirportCode());
        String name = safeTextOrNull(details.getNearestAirportName());

        if (code != null && name != null) return code + " - " + name;
        if (code != null) return code;
        if (name != null) return name;

        return "N/A";
    }

    private static String safeText(String value) {
        return value == null || value.isBlank() ? "N/A" : value.trim();
    }

    private static String safeTextOrNull(String value) {
        if (value == null || value.isBlank()) return null;
        String trimmed = value.trim();
        return "N/A".equalsIgnoreCase(trimmed) ? null : trimmed;
    }

    private static String formatDouble(Double value) {
        if (value == null) return "N/A";
        return String.format(Locale.US, "%.2f", value).replace(".", ",");
    }
}