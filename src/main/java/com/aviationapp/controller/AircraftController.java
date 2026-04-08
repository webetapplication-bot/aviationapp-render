package com.aviationapp.controller;

import com.aviationapp.api.AdsbLolClient;
import com.aviationapp.api.OpenAipClient;
import com.aviationapp.api.OpenSkyClient;
import com.aviationapp.model.Aircraft;
import com.aviationapp.model.AircraftDetails;
import com.aviationapp.model.FilterCriteria;
import com.aviationapp.model.UserPosition;
import com.aviationapp.service.AircraftEnrichmentService;
import com.aviationapp.service.AircraftQueryService;
import com.aviationapp.service.FilterService;
import com.aviationapp.service.GeoService;

import java.util.List;

public class AircraftController {

    private final AircraftQueryService aircraftQueryService;
    private final AircraftEnrichmentService aircraftEnrichmentService;

    public AircraftController() {
        GeoService geoService = new GeoService();
        FilterService filterService = new FilterService(geoService);
        OpenSkyClient openSkyClient = new OpenSkyClient();

        AdsbLolClient adsbLolClient = new AdsbLolClient();
        OpenAipClient openAipClient = new OpenAipClient();

        this.aircraftQueryService = new AircraftQueryService(
                openSkyClient,
                geoService,
                filterService
        );

        this.aircraftEnrichmentService = new AircraftEnrichmentService(
                adsbLolClient,
                openAipClient
        );
    }

    public List<Aircraft> getVisibleAircraft(UserPosition utilisateur, FilterCriteria criteria) throws Exception {
        return aircraftQueryService.loadVisibleAircraft(utilisateur, criteria);
    }

    public List<AircraftDetails> getVisibleAircraftDetailsFirstOnly(UserPosition utilisateur,
                                                                    FilterCriteria criteria) throws Exception {
        List<Aircraft> visibleAircraft = aircraftQueryService.loadVisibleAircraft(utilisateur, criteria);
        return aircraftEnrichmentService.enrichFirstAircraftOnly(visibleAircraft);
    }

    public List<AircraftDetails> getVisibleAircraftDetails(UserPosition utilisateur,
                                                           FilterCriteria criteria) throws Exception {
        List<Aircraft> visibleAircraft = aircraftQueryService.loadVisibleAircraft(utilisateur, criteria);
        return aircraftEnrichmentService.enrichAllAircraft(visibleAircraft);
    }
}