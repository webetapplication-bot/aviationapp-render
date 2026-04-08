package com.aviationapp;

import com.aviationapp.config.AppConfig;
import com.aviationapp.controller.AircraftController;
import com.aviationapp.model.Aircraft;
import com.aviationapp.model.AircraftDetails;
import com.aviationapp.model.FilterCriteria;
import com.aviationapp.model.UserPosition;
import com.aviationapp.service.SensorService;
import com.aviationapp.util.ConsolePrinter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AppMain {

    public static void main(String[] args) {
        try {
            SensorService sensorService = new SensorService();
            AircraftController controller = new AircraftController();

            FilterCriteria criteria = new FilterCriteria(
                    AppConfig.DEFAULT_RADIUS_KM,
                    AppConfig.DEFAULT_VIEW_ANGLE_DEG
            );

            criteria.setOnlyInFlight(AppConfig.DEFAULT_ONLY_IN_FLIGHT);
            criteria.setMaxResults(AppConfig.DEFAULT_MAX_RESULTS);
            criteria.setMinAltitudeMeters(AppConfig.DEFAULT_MIN_ALTITUDE_METERS);

            if (AppConfig.ENABLE_SCAN_MODE) {
                lancerModeBalayage(sensorService, controller, criteria);
            } else {
                UserPosition utilisateur = sensorService.getSimulatedUserPosition();
                executerModeSimple(utilisateur, controller, criteria);
            }

        } catch (Exception e) {
            System.err.println("Erreur : " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void executerModeSimple(UserPosition utilisateur,
                                           AircraftController controller,
                                           FilterCriteria criteria) throws Exception {

        if (!AppConfig.ENABLE_AIRCRAFT_ENRICHMENT) {
            List<Aircraft> avionsVisibles = controller.getVisibleAircraft(utilisateur, criteria);
            ConsolePrinter.afficherResumeRecherche(utilisateur, criteria, avionsVisibles.size());
            ConsolePrinter.afficherListeAvions(avionsVisibles);
            return;
        }

        if (AppConfig.ENRICH_ONLY_FIRST_AIRCRAFT_FOR_VALIDATION) {
            List<AircraftDetails> avionValide = controller.getVisibleAircraftDetailsFirstOnly(utilisateur, criteria);
            ConsolePrinter.afficherResumeRecherche(utilisateur, criteria, avionValide.size());
            ConsolePrinter.afficherListeAvionsEnrichis(avionValide);
        } else {
            List<AircraftDetails> avionsEnrichis = controller.getVisibleAircraftDetails(utilisateur, criteria);
            ConsolePrinter.afficherResumeRecherche(utilisateur, criteria, avionsEnrichis.size());
            ConsolePrinter.afficherListeAvionsEnrichis(avionsEnrichis);
        }
    }

    private static void lancerModeBalayage(SensorService sensorService,
                                           AircraftController controller,
                                           FilterCriteria criteria) throws Exception {

        double start = AppConfig.SCAN_START_HEADING_DEG;
        double end = AppConfig.SCAN_END_HEADING_DEG;
        double step = AppConfig.SCAN_STEP_DEG;

        if (step <= 0) {
            throw new IllegalArgumentException("Le pas de balayage doit être strictement positif.");
        }

        Map<Double, Integer> resultatsParOrientation = new LinkedHashMap<>();

        for (double heading = start; heading < end; heading += step) {
            UserPosition utilisateur = sensorService.getSimulatedUserPosition(heading);

            ConsolePrinter.afficherEnteteBalayage(utilisateur.getHeadingDeg());

            if (!AppConfig.ENABLE_AIRCRAFT_ENRICHMENT) {
                List<Aircraft> avionsVisibles = controller.getVisibleAircraft(utilisateur, criteria);
                ConsolePrinter.afficherResumeRecherche(utilisateur, criteria, avionsVisibles.size());
                ConsolePrinter.afficherListeAvions(avionsVisibles);
                resultatsParOrientation.put(utilisateur.getHeadingDeg(), avionsVisibles.size());
            } else if (AppConfig.ENRICH_ONLY_FIRST_AIRCRAFT_FOR_VALIDATION) {
                List<AircraftDetails> avionValide = controller.getVisibleAircraftDetailsFirstOnly(utilisateur, criteria);
                ConsolePrinter.afficherResumeRecherche(utilisateur, criteria, avionValide.size());
                ConsolePrinter.afficherListeAvionsEnrichis(avionValide);
                resultatsParOrientation.put(utilisateur.getHeadingDeg(), avionValide.size());
            } else {
                List<AircraftDetails> avionsEnrichis = controller.getVisibleAircraftDetails(utilisateur, criteria);
                ConsolePrinter.afficherResumeRecherche(utilisateur, criteria, avionsEnrichis.size());
                ConsolePrinter.afficherListeAvionsEnrichis(avionsEnrichis);
                resultatsParOrientation.put(utilisateur.getHeadingDeg(), avionsEnrichis.size());
            }
        }

        ConsolePrinter.afficherResumeGlobalBalayage(resultatsParOrientation);
    }
}