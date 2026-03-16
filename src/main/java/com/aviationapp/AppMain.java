package com.aviationapp;

import com.aviationapp.config.AppConfig;
import com.aviationapp.controller.AircraftController;
import com.aviationapp.model.Aircraft;
import com.aviationapp.model.FilterCriteria;
import com.aviationapp.model.UserPosition;
import com.aviationapp.util.ConsolePrinter;

import java.util.List;

public class AppMain {

    public static void main(String[] args) {
        try {
            UserPosition utilisateur = new UserPosition(
                    AppConfig.DEFAULT_USER_LATITUDE,
                    AppConfig.DEFAULT_USER_LONGITUDE,
                    AppConfig.DEFAULT_USER_HEADING_DEG
            );

            FilterCriteria criteria = new FilterCriteria(
                    AppConfig.DEFAULT_RADIUS_KM,
                    AppConfig.DEFAULT_VIEW_ANGLE_DEG
            );

            criteria.setOnlyInFlight(AppConfig.DEFAULT_ONLY_IN_FLIGHT);
            criteria.setMaxResults(AppConfig.DEFAULT_MAX_RESULTS);
            criteria.setMinAltitudeMeters(AppConfig.DEFAULT_MIN_ALTITUDE_METERS);

            if (criteria.getViewAngleDeg() >= 360.0) {
                System.out.println("Note : angle de vue = 360°, donc toutes les directions autour de l'utilisateur sont acceptées.");
            }

            AircraftController controller = new AircraftController();
            List<Aircraft> avionsVisibles = controller.getVisibleAircraft(utilisateur, criteria);

            ConsolePrinter.afficherResumeRecherche(utilisateur, criteria, avionsVisibles.size());
            ConsolePrinter.afficherListeAvions(avionsVisibles);

        } catch (Exception e) {
            System.err.println("Erreur : " + e.getMessage());
            e.printStackTrace();
        }
    }
}