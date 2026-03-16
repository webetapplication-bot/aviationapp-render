package com.aviationapp.config;

public final class AppConfig {

    private AppConfig() {
    }

    public static final double DEFAULT_USER_LATITUDE = 46.3430;
    public static final double DEFAULT_USER_LONGITUDE = -72.5430;
    public static final double DEFAULT_USER_HEADING_DEG = 90.0;
    //public static final double DEFAULT_SENSOR_ROTATION_STEP_DEG = 15.0;

    public static final double DEFAULT_RADIUS_KM = 300.0;
    public static final double DEFAULT_VIEW_ANGLE_DEG = 90.0;

    public static final boolean DEFAULT_ONLY_IN_FLIGHT = true;
    public static final int DEFAULT_MAX_RESULTS = 20;

    public static final int HTTP_CONNECT_TIMEOUT_MS = 10000;
    public static final int HTTP_READ_TIMEOUT_MS = 10000;

    public static final String OPENSKY_STATES_URL = "https://opensky-network.org/api/states/all";

    public static final Double DEFAULT_MIN_ALTITUDE_METERS = 1000.0;

    public static final boolean ENABLE_SCAN_MODE = true;
    public static final double SCAN_START_HEADING_DEG = 0.0;
    public static final double SCAN_END_HEADING_DEG = 360.0;
    public static final double SCAN_STEP_DEG = 45.0;
}