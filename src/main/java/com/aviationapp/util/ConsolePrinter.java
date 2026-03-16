package com.aviationapp.util;

import com.aviationapp.model.Aircraft;

import java.util.List;

public class ConsolePrinter {

    public static void afficherListeAvions(List<Aircraft> avions) {
        if (avions.isEmpty()) {
            System.out.println("Aucun avion visible dans l'angle choisi.");
            return;
        }

        System.out.println("Avions visibles :");
        System.out.println("--------------------------------------------------");

        for (Aircraft avion : avions) {
            System.out.println("Callsign : " + avion.getCallsign());
            System.out.println("ICAO24   : " + avion.getIcao24());
            System.out.println("Pays     : " + avion.getOriginCountry());
            System.out.println("Distance : " + String.format("%.2f km", avion.getDistanceKm()));
            System.out.println("Direction: " + String.format("%.2f°", avion.getDirectionDeg()));
            System.out.println("Altitude : " + (avion.getAltitude() != null ? String.format("%.0f m", avion.getAltitude()) : "N/A"));
            System.out.println("--------------------------------------------------");
        }
    }
}