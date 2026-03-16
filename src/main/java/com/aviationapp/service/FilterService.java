package com.aviationapp.service;

import com.aviationapp.model.Aircraft;
import com.aviationapp.model.FilterCriteria;
import com.aviationapp.model.UserPosition;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class FilterService {

    private final GeoService geoService;

    public FilterService(GeoService geoService) {
        this.geoService = geoService;
    }

    public List<Aircraft> applyAll(List<Aircraft> aircraftList,
                                   UserPosition user,
                                   FilterCriteria criteria) {
        List<Aircraft> result = new ArrayList<>(aircraftList);

        if (criteria.isOnlyInFlight()) {
            result = filterByFlightStatus(result);
        }

        result = filterByDistance(result, criteria.getMaxDistanceKm());
        result = filterByDirection(result, user, criteria.getViewAngleDeg());

        result.sort(Comparator.comparingDouble(Aircraft::getDistanceKm));

        if (criteria.getMaxResults() > 0 && result.size() > criteria.getMaxResults()) {
            result = new ArrayList<>(result.subList(0, criteria.getMaxResults()));
        }

        return result;
    }

    public List<Aircraft> filterByFlightStatus(List<Aircraft> aircraftList) {
        List<Aircraft> result = new ArrayList<>();

        for (Aircraft aircraft : aircraftList) {
            if (!aircraft.isOnGround()) {
                result.add(aircraft);
            }
        }

        return result;
    }

    public List<Aircraft> filterByDistance(List<Aircraft> aircraftList, double maxDistanceKm) {
        List<Aircraft> result = new ArrayList<>();

        for (Aircraft aircraft : aircraftList) {
            if (aircraft.getDistanceKm() <= maxDistanceKm) {
                result.add(aircraft);
            }
        }

        return result;
    }

    public List<Aircraft> filterByDirection(List<Aircraft> aircraftList,
                                            UserPosition user,
                                            double viewAngleDeg) {
        List<Aircraft> result = new ArrayList<>();

        for (Aircraft aircraft : aircraftList) {
            boolean inView = geoService.isInViewCone(
                    aircraft.getDirectionDeg(),
                    user.getHeadingDeg(),
                    viewAngleDeg
            );

            aircraft.setInView(inView);

            if (inView) {
                result.add(aircraft);
            }
        }

        return result;
    }

    public List<Aircraft> filterByAltitude(List<Aircraft> aircraftList, Double minAltitude) {

        if (minAltitude == null) {
            return aircraftList;
        }

        List<Aircraft> result = new ArrayList<>();

        for (Aircraft aircraft : aircraftList) {

            Double altitude = aircraft.getAltitude();

            if (altitude != null && altitude >= minAltitude) {
                result.add(aircraft);
            }
        }

        return result;
    }
}