package com.aviationapp.service;

import com.aviationapp.api.AdsbLolClient;
import com.aviationapp.api.ApiException;
import com.aviationapp.api.OpenSkyClient;
import com.aviationapp.config.AppConfig;
import com.aviationapp.model.Aircraft;
import com.aviationapp.model.FilterCriteria;
import com.aviationapp.model.SearchArea;
import com.aviationapp.model.UserPosition;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AircraftQueryService {

    private static final int HTTP_TOO_MANY_REQUESTS = 429;

    private final OpenSkyClient openSkyClient;
    private final AdsbLolClient adsbLolClient;
    private final GeoService geoService;
    private final FilterService filterService;

    public AircraftQueryService(OpenSkyClient openSkyClient,
                                AdsbLolClient adsbLolClient,
                                GeoService geoService,
                                FilterService filterService) {
        this.openSkyClient = openSkyClient;
        this.adsbLolClient = adsbLolClient;
        this.geoService = geoService;
        this.filterService = filterService;
    }

    public List<Aircraft> loadVisibleAircraft(UserPosition user, FilterCriteria criteria) throws Exception {
        SearchArea area = geoService.buildSearchArea(user, criteria.getMaxDistanceKm());

        List<Aircraft> aircraftList = fetchAircraftWithFallback(area);
        System.out.println("Avions bruts " + sourceLabel(aircraftList) + " : " + aircraftList.size());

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

    private List<Aircraft> fetchAircraftWithFallback(SearchArea area) throws Exception {
        try {
            return openSkyClient.fetchAircraft(area);
        } catch (ApiException e) {
            if (e.getStatusCode() != HTTP_TOO_MANY_REQUESTS) {
                throw e;
            }

            logOpenSkyRateLimit(e);

            List<Aircraft> fallbackAircraft = fetchFromAdsbLolFallback(area);

            if (!fallbackAircraft.isEmpty()) {
                return fallbackAircraft;
            }

            if (AppConfig.ENABLE_DEMO_AIRCRAFT_FALLBACK) {
                List<Aircraft> demoAircraft = createDemoAircraft(area);
                System.out.println("Fallback local active : donnees demo utilisees.");
                return demoAircraft;
            }

            return new ArrayList<>();
        } catch (Exception e) {
            System.out.println("OpenSky indisponible : " + e.getMessage());

            List<Aircraft> fallbackAircraft = fetchFromAdsbLolFallback(area);

            if (!fallbackAircraft.isEmpty()) {
                return fallbackAircraft;
            }

            if (AppConfig.ENABLE_DEMO_AIRCRAFT_FALLBACK) {
                List<Aircraft> demoAircraft = createDemoAircraft(area);
                System.out.println("Fallback local active : donnees demo utilisees.");
                return demoAircraft;
            }

            return new ArrayList<>();
        }
    }

    private List<Aircraft> fetchFromAdsbLolFallback(SearchArea area) {
        if (!AppConfig.ENABLE_ADSB_LOL_AIRCRAFT_FALLBACK || adsbLolClient == null) {
            return new ArrayList<>();
        }

        try {
            List<Aircraft> fallbackAircraft = adsbLolClient.fetchAircraft(area);

            if (fallbackAircraft.isEmpty()) {
                System.out.println("Fallback ADSB.lol : aucun avion recu dans la zone.");
            } else {
                System.out.println("Fallback ADSB.lol : "
                        + fallbackAircraft.size()
                        + " avion(s) recuperes.");
            }

            return fallbackAircraft;
        } catch (Exception fallbackError) {
            System.out.println("Fallback ADSB.lol indisponible : " + fallbackError.getMessage());
            return new ArrayList<>();
        }
    }

    private void logOpenSkyRateLimit(ApiException e) {
        StringBuilder message = new StringBuilder(
                "OpenSky a refuse la requete : quota atteint (HTTP 429)."
        );

        if (e.getRetryAfterSeconds() != null) {
            message.append(" Reessai possible dans ")
                    .append(e.getRetryAfterSeconds())
                    .append(" s.");
        }

        System.out.println(message);
    }

    private List<Aircraft> createDemoAircraft(SearchArea area) {
        List<Aircraft> aircraftList = new ArrayList<>();

        double latStep = Math.max(0.02, (area.getMaxLat() - area.getMinLat()) / 10.0);
        double lonStep = Math.max(0.02, (area.getMaxLon() - area.getMinLon()) / 10.0);

        aircraftList.add(createDemoAircraft(
                "c0ffee",
                "DEMO101",
                area.getCenterLat() + latStep,
                area.getCenterLon() + lonStep * 2.0,
                9300.0,
                230.0,
                95.0
        ));

        aircraftList.add(createDemoAircraft(
                "c0ffef",
                "DEMO202",
                area.getCenterLat() - latStep,
                area.getCenterLon() + lonStep * 3.0,
                6800.0,
                190.0,
                75.0
        ));

        aircraftList.add(createDemoAircraft(
                "c0ffed",
                "DEMO303",
                area.getCenterLat() + latStep * 2.0,
                area.getCenterLon() - lonStep * 2.0,
                7600.0,
                210.0,
                270.0
        ));

        return aircraftList;
    }

    private Aircraft createDemoAircraft(String icao24,
                                        String callsign,
                                        double latitude,
                                        double longitude,
                                        Double altitude,
                                        Double velocity,
                                        Double trueTrack) {
        Aircraft aircraft = new Aircraft(
                icao24,
                callsign,
                "Canada",
                latitude,
                longitude,
                altitude,
                false,
                velocity,
                trueTrack
        );

        aircraft.setSource("Demo locale");
        return aircraft;
    }

    private String sourceLabel(List<Aircraft> aircraftList) {
        if (aircraftList == null || aircraftList.isEmpty()) {
            return "API";
        }

        String source = aircraftList.get(0).getSource();
        return source == null || source.isBlank() ? "API" : source.trim();
    }
}
