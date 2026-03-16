package com.aviationapp;

import com.aviationapp.controller.AircraftController;
import com.aviationapp.model.Aircraft;
import com.aviationapp.model.UserPosition;
import com.aviationapp.util.ConsolePrinter;

import java.util.List;

public class AppMain {

    public static void main(String[] args) {
        try {
            UserPosition utilisateur = new UserPosition(
                    46.3430,
                    -72.5430,
                    90.0
            );

            double rayonKm = 300.0;
            double angleVueDeg = 360.0;

            AircraftController controller = new AircraftController();
            List<Aircraft> avionsVisibles = controller.getVisibleAircraft(
                    utilisateur,
                    rayonKm,
                    angleVueDeg
            );

            ConsolePrinter.afficherListeAvions(avionsVisibles);

        } catch (Exception e) {
            System.err.println("Erreur : " + e.getMessage());
            e.printStackTrace();
        }
    }
}