package com.aviationapp.config;

public final class AppConfig {

    private AppConfig() {
    }

    // =========================
    // V2 - configuration existante
    // =========================
    public static final double DEFAULT_USER_LATITUDE = 46.3430;
    public static final double DEFAULT_USER_LONGITUDE = -72.5430;
    public static final double DEFAULT_USER_HEADING_DEG = 90.0;

    public static final double DEFAULT_RADIUS_KM = 300.0;
    public static final double DEFAULT_VIEW_ANGLE_DEG = 90.0;

    public static final boolean DEFAULT_ONLY_IN_FLIGHT = true;
    public static final int DEFAULT_MAX_RESULTS = 20;

    public static final int HTTP_CONNECT_TIMEOUT_MS = 10000;
    public static final int HTTP_READ_TIMEOUT_MS = 10000;

    public static final String OPENSKY_STATES_URL = "https://opensky-network.org/api/states/all";
    public static final String OPENSKY_BEARER_TOKEN = System.getenv("OPENSKY_BEARER_TOKEN");
    public static final boolean ENABLE_ADSB_LOL_AIRCRAFT_FALLBACK = true;
    public static final boolean ENABLE_DEMO_AIRCRAFT_FALLBACK = true;

    public static final Double DEFAULT_MIN_ALTITUDE_METERS = 1000.0;

    public static final boolean ENABLE_SCAN_MODE = false;
    public static final double SCAN_START_HEADING_DEG = 0.0;
    public static final double SCAN_END_HEADING_DEG = 360.0;
    public static final double SCAN_STEP_DEG = 45.0;

    // =========================
    // V3 - enrichissement
    // =========================
    public static final boolean ENRICH_ONLY_FIRST_AIRCRAFT_FOR_VALIDATION = true;
    public static final boolean ENABLE_AIRCRAFT_ENRICHMENT = true;
    public static final boolean USE_MOCK_ENRICHMENT = false;

    public static final String ADSB_LOL_V2_BASE_URL = "https://api.adsb.lol/v2";
    public static final double ADSB_LOL_MAX_RADIUS_NM = 250.0;

    // =========================
    // OpenAIP - vraie API
    // =========================
    /*public static final String OPENAIP_BASE_URL = "https://api.core.openaip.net/api";

    // clé configuré sur windows

    public static final String OPENAIP_API_KEY = System.getenv("OPENAIP_API_KEY");

    public static final double OPENAIP_NEARBY_RADIUS_KM = 150.0;


    public static final int OPENAIP_LIMIT = 25; */
}
