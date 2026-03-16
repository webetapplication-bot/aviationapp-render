package com.aviationapp.controller;

import com.aviationapp.api.OpenSkyClient;
import com.aviationapp.model.Aircraft;
import com.aviationapp.model.FilterCriteria;
import com.aviationapp.model.UserPosition;
import com.aviationapp.service.AircraftQueryService;
import com.aviationapp.service.FilterService;
import com.aviationapp.service.GeoService;

import java.util.List;

public class AircraftController {

    private final AircraftQueryService aircraftQueryService;

    public AircraftController() {
        GeoService geoService = new GeoService();
        FilterService filterService = new FilterService(geoService);
        OpenSkyClient openSkyClient = new OpenSkyClient();

        this.aircraftQueryService = new AircraftQueryService(
                openSkyClient,
                geoService,
                filterService
        );
    }

    public List<Aircraft> getVisibleAircraft(UserPosition utilisateur, FilterCriteria criteria) throws Exception {
        return aircraftQueryService.loadVisibleAircraft(utilisateur, criteria);
    }
}