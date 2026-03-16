package com.aviationapp.util;

import com.aviationapp.model.Aircraft;
import com.aviationapp.model.FilterCriteria;
import com.aviationapp.model.UserPosition;

import java.util.List;

public class ConsolePrinter {

    public static void afficherResumeRecherche(UserPosition utilisateur,
                                               FilterCriteria criteria,
                                               int totalResultats) {

        double demiAngle = criteria.getViewAngleDeg() / 2.0;
        double debutSecteur = normalizeAngle(utilisateur.getHeadingDeg() - demiAngle);
        double finSecteur = normalizeAngle(utilisateur.getHeadingDeg() + demiAngle);

        System.out.println("=== PARAMÈTRES DE RECHERCHE ===");
        System.out.println("Latitude utilisateur  : " + utilisateur.getLatitude());
        System.out.println("Longitude utilisateur : " + utilisateur.getLongitude());
        System.out.println("Orientation téléphone : " + String.format("%.2f°", utilisateur.getHeadingDeg()));
        System.out.println("Rayon max             : " + String.format("%.2f km", criteria.getMaxDistanceKm()));
        System.out.println("Angle de vue          : " + String.format("%.2f°", criteria.getViewAngleDeg()));
        System.out.println("Secteur observé       : " + String.format("%.2f° -> %.2f°", debutSecteur, finSecteur));
        System.out.println("Altitude minimale     : " + (
                criteria.getMinAltitudeMeters() != null
                        ? String.format("%.0f m", criteria.getMinAltitudeMeters())
                        : "Aucune"
        ));
        System.out.println("Avions en vol seuls   : " + (criteria.isOnlyInFlight() ? "Oui" : "Non"));
        System.out.println("Résultats retenus     : " + totalResultats);
        System.out.println("================================");
    }

    public static void afficherListeAvions(List<Aircraft> avions) {
        if (avions.isEmpty()) {
            System.out.println("Aucun avion visible dans l'angle choisi.");
            return;
        }

        System.out.println("Avions visibles :");
        System.out.println("--------------------------------------------------");

        for (Aircraft avion : avions) {
            System.out.println("Callsign       : " + avion.getDisplayCallsign());
            System.out.println("ICAO24         : " + (avion.getIcao24() != null ? avion.getIcao24() : "N/A"));
            System.out.println("Pays           : " + (avion.getOriginCountry() != null ? avion.getOriginCountry() : "N/A"));
            System.out.println("Source         : " + (avion.getSource() != null ? avion.getSource() : "N/A"));
            System.out.println("Distance       : " + String.format("%.2f km", avion.getDistanceKm()));
            System.out.println("Direction      : " + String.format("%.2f°", avion.getDirectionDeg()));
            System.out.println("Angle relatif  : " + String.format("%.2f°", avion.getRelativeAngleDeg()));
            System.out.println("Altitude       : " + (avion.getAltitude() != null ? String.format("%.0f m", avion.getAltitude()) : "N/A"));
            System.out.println("Vitesse        : " + (avion.getVelocity() != null ? String.format("%.2f m/s", avion.getVelocity()) : "N/A"));
            System.out.println("En vue         : " + (avion.isInView() ? "Oui" : "Non"));
            System.out.println("--------------------------------------------------");
        }
    }

    private static double normalizeAngle(double angleDeg) {
        return (angleDeg % 360.0 + 360.0) % 360.0;
    }

    public static void afficherEnteteBalayage(double headingDeg) {
        System.out.println();
        System.out.println("==================================================");
        System.out.println("BALAYAGE - Orientation simulée : " + String.format("%.2f°", headingDeg));
        System.out.println("==================================================");
    }
    public static void afficherResumeGlobalBalayage(java.util.Map<Double, Integer> resultatsParOrientation) {
        System.out.println();
        System.out.println("==================================================");
        System.out.println("RÉSUMÉ GLOBAL DU BALAYAGE");
        System.out.println("==================================================");

        for (java.util.Map.Entry<Double, Integer> entry : resultatsParOrientation.entrySet()) {
            System.out.println(
                    String.format("%.2f°", entry.getKey()) +
                            " -> " +
                            entry.getValue() +
                            (entry.getValue() <= 1 ? " avion" : " avions")
            );
        }

        System.out.println("==================================================");
    }
}