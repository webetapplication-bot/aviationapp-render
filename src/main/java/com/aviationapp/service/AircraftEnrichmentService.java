package com.aviationapp.service;

import com.aviationapp.api.AdsbLolClient;
//import com.aviationapp.api.OpenAipClient;
import com.aviationapp.model.Aircraft;
import com.aviationapp.model.AircraftDetails;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AircraftEnrichmentService {

    private final AdsbLolClient adsbLolClient;
    private final CallsignRouteResolver routeResolver;
    private final AirlineResolver airlineResolver;

    public AircraftEnrichmentService(AdsbLolClient adsbLolClient) {
        this.adsbLolClient = adsbLolClient;
        this.routeResolver = new CallsignRouteResolver();
        this.airlineResolver = new AirlineResolver();
    }

    public AircraftDetails enrichSingleAircraft(Aircraft aircraft) {
        if (aircraft == null) {
            return null;
        }

        AircraftDetails details = new AircraftDetails(aircraft);

        if (isDemoAircraft(aircraft)) {
            enrichWithDemoDetails(details);
        } else {
            adsbLolClient.enrichAircraftDetails(aircraft, details);
        }

        if (details.getOperator() == null
                || details.getOperator().isBlank()
                || "N/A".equalsIgnoreCase(details.getOperator())) {

            String airline = airlineResolver.resolve(aircraft.getDisplayCallsign());
            if (airline != null) {
                details.setOperator(airline);
                details.setAirline(airline);
            }
        }

        details.setNearestAirportName(null);
        details.setNearestAirportCode(null);
        details.setNearestAirportDistanceKm(null);
        details.setNearbyAirspaceName(null);
        details.setNearbyAirspaceType(null);

        details.setUserFriendlyDescription(buildUserFriendlyDescription(details));
        return details;
    }

    public List<AircraftDetails> enrichAllAircraft(List<Aircraft> aircraftList) {
        List<AircraftDetails> result = new ArrayList<>();

        if (aircraftList == null || aircraftList.isEmpty()) {
            return result;
        }

        for (Aircraft aircraft : aircraftList) {
            AircraftDetails details = enrichSingleAircraft(aircraft);
            if (details != null) {
                result.add(details);
            }
        }

        return result;
    }

    public List<AircraftDetails> enrichFirstAircraftOnly(List<Aircraft> aircraftList) {
        List<AircraftDetails> result = new ArrayList<>();

        if (aircraftList == null || aircraftList.isEmpty()) {
            return result;
        }

        Aircraft first = aircraftList.get(0);
        AircraftDetails details = enrichSingleAircraft(first);

        if (details != null) {
            result.add(details);
        }

        return result;
    }

    private String buildUserFriendlyDescription(AircraftDetails details) {
        if (details == null || details.getAircraft() == null) {
            return "Aucune description disponible.";
        }

        Aircraft aircraft = details.getAircraft();

        String callsign = aircraft.getDisplayCallsign();
        String aircraftType = details.valueOrNA(details.getAircraftType());
        String operator = details.valueOrNA(details.getOperator());
        String route = routeResolver.resolveRoute(callsign, null);

        return "Vol " + callsign
                + " | type : " + aircraftType
                + " | compagnie : " + operator
                + " | route estimée : " + route + ".";
    }

    private boolean isDemoAircraft(Aircraft aircraft) {
        String source = aircraft.getSource();
        return source != null && source.toLowerCase(Locale.ROOT).contains("demo");
    }

    private void enrichWithDemoDetails(AircraftDetails details) {
        details.setAircraftType("Airbus");
        details.setAircraftModel("A320");
        details.setRegistration("C-DEMO");
        details.setOperator("AviationApp Demo");
        details.setAirline("AviationApp Demo");
        details.setAircraftCategory("Simulation");
    }
}
