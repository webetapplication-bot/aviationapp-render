package com.aviationapp.service;

import com.aviationapp.api.OpenSkyClient;
import com.aviationapp.model.Aircraft;
import com.aviationapp.model.FilterCriteria;
import com.aviationapp.model.SearchArea;
import com.aviationapp.model.UserPosition;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AircraftQueryService {

    private final OpenSkyClient openSkyClient;
    private final GeoService geoService;
    private final FilterService filterService;

    public AircraftQueryService(OpenSkyClient openSkyClient,
                                GeoService geoService,
                                FilterService filterService) {
        this.openSkyClient = openSkyClient;
        this.geoService = geoService;
        this.filterService = filterService;
    }

    public List<Aircraft> loadVisibleAircraft(UserPosition user, FilterCriteria criteria) throws Exception {
        SearchArea area = geoService.buildSearchArea(user, criteria.getMaxDistanceKm());

        List<Aircraft> aircraftList = openSkyClient.fetchAircraft(area);
        System.out.println("Avions bruts OpenSky : " + aircraftList.size());

        geoService.enrichAircraftWithGeoData(aircraftList, user);
        System.out.println("Après calcul distance/direction : " + aircraftList.size());

        List<Aircraft> currentList = new ArrayList<>(aircraftList);

        if (criteria.isOnlyInFlight()) {
            currentList = filterService.filterByFlightStatus(currentList);
            System.out.println("Après filtre en vol : " + currentList.size());
        } else {
            System.out.println("Filtre en vol ignoré");
        }

        currentList = filterService.filterByDistance(currentList, criteria.getMaxDistanceKm());
        System.out.println("Après filtre rayon : " + currentList.size());

        currentList = filterService.filterByAltitude(currentList, criteria.getMinAltitudeMeters());
        System.out.println("Après filtre altitude : " + currentList.size());

        currentList = filterService.filterByDirection(currentList, user, criteria.getViewAngleDeg());
        System.out.println("Après filtre angle : " + currentList.size());

        currentList.sort(Comparator.comparingDouble(Aircraft::getDistanceKm));

        if (criteria.getMaxResults() > 0 && currentList.size() > criteria.getMaxResults()) {
            currentList = new ArrayList<>(currentList.subList(0, criteria.getMaxResults()));
        }

        return currentList;
    }
}