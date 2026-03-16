package com.aviationapp.service;

import com.aviationapp.model.Aircraft;
import com.aviationapp.model.UserPosition;

import java.util.ArrayList;
import java.util.List;

public class FilterService {

    public List<Aircraft> filtrerAvionsVisibles(List<Aircraft> avions, UserPosition utilisateur, double angleVueDeg) {
        List<Aircraft> visibles = new ArrayList<>();

        for (Aircraft avion : avions) {
            double ecart = Math.abs(
                    GeoCalculator.angleDifferenceDeg(
                            avion.getDirectionDeg(),
                            utilisateur.getHeadingDeg()
                    )
            );

            if (ecart <= angleVueDeg / 2.0) {
                visibles.add(avion);
            }
        }

        return visibles;
    }

    public List<Aircraft> filtrerAvionsEnVol(List<Aircraft> avions) {
        List<Aircraft> enVol = new ArrayList<>();

        for (Aircraft avion : avions) {
            if (!avion.isOnGround()) {
                enVol.add(avion);
            }
        }

        return enVol;
    }

    public List<Aircraft> filtrerParRayon(List<Aircraft> avions, double rayonKm) {
        List<Aircraft> proches = new ArrayList<>();

        for (Aircraft avion : avions) {
            if (avion.getDistanceKm() <= rayonKm) {
                proches.add(avion);
            }
        }

        return proches;
    }
}