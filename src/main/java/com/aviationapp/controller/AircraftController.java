package com.aviationapp.controller;

import com.aviationapp.api.OpenSkyClient;
import com.aviationapp.model.Aircraft;
import com.aviationapp.model.UserPosition;
import com.aviationapp.service.FilterService;
import com.aviationapp.service.GeoCalculator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AircraftController {

    private final OpenSkyClient openSkyClient;
    private final FilterService filterService;

    public AircraftController() {
        this.openSkyClient = new OpenSkyClient();
        this.filterService = new FilterService();
    }

    public List<Aircraft> getVisibleAircraft(UserPosition utilisateur, double rayonKm, double angleVueDeg) throws Exception {
        double[] zone = construireZoneRecherche(
                utilisateur.getLatitude(),
                utilisateur.getLongitude(),
                rayonKm
        );

        List<Aircraft> avions = openSkyClient.fetchAircraft(
                zone[0],
                zone[1],
                zone[2],
                zone[3]
        );

        System.out.println("Avions bruts OpenSky : " + avions.size());

        List<Aircraft> avionsCalcules = new ArrayList<>();

        for (Aircraft avion : avions) {
            double distance = GeoCalculator.calculateDistanceKm(
                    utilisateur.getLatitude(),
                    utilisateur.getLongitude(),
                    avion.getLatitude(),
                    avion.getLongitude()
            );

            double direction = GeoCalculator.calculateDirectionDeg(
                    utilisateur.getLatitude(),
                    utilisateur.getLongitude(),
                    avion.getLatitude(),
                    avion.getLongitude()
            );

            avion.setDistanceKm(distance);
            avion.setDirectionDeg(direction);

            avionsCalcules.add(avion);
        }

        System.out.println("Après calcul distance/direction : " + avionsCalcules.size());

        avionsCalcules = filterService.filtrerAvionsEnVol(avionsCalcules);
        System.out.println("Après filtre en vol : " + avionsCalcules.size());

        avionsCalcules = filterService.filtrerParRayon(avionsCalcules, rayonKm);
        System.out.println("Après filtre rayon : " + avionsCalcules.size());

        avionsCalcules = filterService.filtrerAvionsVisibles(avionsCalcules, utilisateur, angleVueDeg);
        System.out.println("Après filtre angle : " + avionsCalcules.size());

        avionsCalcules.sort(Comparator.comparingDouble(Aircraft::getDistanceKm));

        return avionsCalcules;
    }

    private double[] construireZoneRecherche(double latitude, double longitude, double rayonKm) {
        double deltaLat = rayonKm / 111.0;
        double deltaLon = rayonKm / (111.0 * Math.cos(Math.toRadians(latitude)));

        double minLat = latitude - deltaLat;
        double maxLat = latitude + deltaLat;
        double minLon = longitude - deltaLon;
        double maxLon = longitude + deltaLon;

        return new double[]{minLat, maxLat, minLon, maxLon};
    }
}
