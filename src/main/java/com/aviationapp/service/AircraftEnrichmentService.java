package com.aviationapp.service;

import com.aviationapp.api.AdsbLolClient;
import com.aviationapp.api.OpenAipClient;
import com.aviationapp.model.Aircraft;
import com.aviationapp.model.AircraftDetails;

import java.util.ArrayList;
import java.util.List;

public class AircraftEnrichmentService {

    private final AdsbLolClient adsbLolClient;
    private final OpenAipClient openAipClient;
    private final CallsignRouteResolver routeResolver;
    private final AirlineResolver airlineResolver;

    public AircraftEnrichmentService(AdsbLolClient adsbLolClient,
                                     OpenAipClient openAipClient) {
        this.adsbLolClient = adsbLolClient;
        this.openAipClient = openAipClient;
        this.routeResolver = new CallsignRouteResolver();
        this.airlineResolver = new AirlineResolver();
    }

    public AircraftDetails enrichSingleAircraft(Aircraft aircraft) {
        if (aircraft == null) {
            return null;
        }

        AircraftDetails details = new AircraftDetails(aircraft);

        adsbLolClient.enrichAircraftDetails(aircraft, details);
        if (details.getOperator() == null || details.getOperator().isBlank() || "N/A".equalsIgnoreCase(details.getOperator())) {
            String airline = airlineResolver.resolve(aircraft.getDisplayCallsign());
            if (airline != null) {
                details.setOperator(airline);
                details.setAirline(airline);
            }
        }
        openAipClient.enrichAircraftContext(aircraft, details);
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
        String airportCode = details.valueOrNA(details.getNearestAirportCode());
        String route = routeResolver.resolveRoute(callsign, airportCode);

        return "Vol " + callsign
                + " | type : " + aircraftType
                + " | compagnie : " + operator
                + " | route estimée : " + route + ".";
    }
}