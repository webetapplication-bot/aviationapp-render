package com.aviationapp;

import com.aviationapp.config.AppConfig;
import com.aviationapp.controller.AircraftController;
import com.aviationapp.model.Aircraft;
import com.aviationapp.model.AircraftDetails;
import com.aviationapp.model.FilterCriteria;
import com.aviationapp.model.UserPosition;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AviationHttpServer {

    private static final int DEFAULT_PORT = 8080;
    private static final long RESPONSE_CACHE_TTL_MS = 60_000L;

    private final AircraftController controller;
    private final Map<String, CachedJsonResponse> responseCache = new HashMap<>();

    public AviationHttpServer() {
        this.controller = new AircraftController();
    }

    public static void main(String[] args) throws Exception {
        int port = resolvePort(args);
        new AviationHttpServer().start(port);
    }

    public void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.createContext("/", this::handleRoot);
        server.createContext("/health", this::handleHealth);
        server.createContext("/api/aircraft/visible", this::handleVisibleAircraft);
        server.setExecutor(null);
        server.start();

        System.out.println("Aviation HTTP server started on 0.0.0.0:" + port);
        System.out.println("Unity endpoint: /api/aircraft/visible");
    }

    private static int resolvePort(String[] args) {
        if (args.length > 0 && !args[0].isBlank()) {
            return Integer.parseInt(args[0]);
        }

        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.isBlank()) {
            return Integer.parseInt(envPort);
        }

        return DEFAULT_PORT;
    }

    private void handleRoot(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, errorJson("Method not allowed. Use GET."));
            return;
        }

        JSONObject response = new JSONObject();
        response.put("name", "Aviation HTTP Server");
        response.put("status", "ok");
        response.put("health", "/health");
        response.put("visibleAircraft", "/api/aircraft/visible");
        sendJson(exchange, 200, response);
    }

    private void handleHealth(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, errorJson("Method not allowed. Use GET."));
            return;
        }

        JSONObject response = new JSONObject();
        response.put("status", "ok");
        response.put("generatedAt", Instant.now().toString());
        sendJson(exchange, 200, response);
    }

    private void handleVisibleAircraft(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, errorJson("Method not allowed. Use GET."));
            return;
        }

        String cacheKey = exchange.getRequestURI().getRawPath()
                + "?"
                + (exchange.getRequestURI().getRawQuery() == null ? "" : exchange.getRequestURI().getRawQuery());

        CachedJsonResponse cachedResponse = responseCache.get(cacheKey);
        if (cachedResponse != null && cachedResponse.isFresh()) {
            JSONObject cachedBody = cachedResponse.copyBody();
            cachedBody.put("servedFromCache", true);
            cachedBody.put("stale", false);
            sendJson(exchange, 200, cachedBody);
            return;
        }

        try {
            Map<String, String> query = parseQuery(exchange.getRequestURI().getRawQuery());

            UserPosition user = new UserPosition(
                    getDouble(query, "lat", AppConfig.DEFAULT_USER_LATITUDE),
                    getDouble(query, "lon", AppConfig.DEFAULT_USER_LONGITUDE),
                    getDouble(query, "heading", AppConfig.DEFAULT_USER_HEADING_DEG)
            );

            FilterCriteria criteria = new FilterCriteria(
                    getDouble(query, "radiusKm", AppConfig.DEFAULT_RADIUS_KM),
                    getDouble(query, "viewAngleDeg", AppConfig.DEFAULT_VIEW_ANGLE_DEG)
            );

            criteria.setOnlyInFlight(getBoolean(query, "onlyInFlight", AppConfig.DEFAULT_ONLY_IN_FLIGHT));
            criteria.setMaxResults(getInt(query, "maxResults", AppConfig.DEFAULT_MAX_RESULTS));
            criteria.setMinAltitudeMeters(getOptionalDouble(query, "minAltitudeMeters", AppConfig.DEFAULT_MIN_ALTITUDE_METERS));

            boolean includeDetails = getBoolean(query, "details", false);

            JSONObject response = new JSONObject();
            JSONArray aircraftJson = new JSONArray();

            if (includeDetails) {
                List<AircraftDetails> aircraftDetails = controller.getVisibleAircraftDetails(user, criteria);
                for (AircraftDetails details : aircraftDetails) {
                    aircraftJson.put(toJson(details));
                }
            } else {
                List<Aircraft> aircraft = controller.getVisibleAircraft(user, criteria);
                for (Aircraft item : aircraft) {
                    aircraftJson.put(toJson(item));
                }
            }

            response.put("generatedAt", Instant.now().toString());
            response.put("count", aircraftJson.length());
            response.put("aircraft", aircraftJson);
            response.put("servedFromCache", false);
            response.put("stale", false);

            responseCache.put(cacheKey, new CachedJsonResponse(response));
            sendJson(exchange, 200, response);
        } catch (Exception e) {
            if (cachedResponse != null) {
                JSONObject cachedBody = cachedResponse.copyBody();
                cachedBody.put("servedFromCache", true);
                cachedBody.put("stale", true);
                cachedBody.put("warning", "Données en cache utilisées car la récupération temps quasi réel a échoué: " + e.getMessage());
                sendJson(exchange, 200, cachedBody);
                return;
            }

            sendJson(exchange, 500, errorJson(e.getMessage()));
        }
    }

    private JSONObject toJson(AircraftDetails details) {
        JSONObject json = toJson(details.getAircraft());

        putNullable(json, "aircraftType", details.getAircraftType());
        putNullable(json, "aircraftModel", details.getAircraftModel());
        putNullable(json, "registration", details.getRegistration());
        putNullable(json, "operatorName", details.getOperator());
        putNullable(json, "airline", details.getAirline());
        putNullable(json, "aircraftCategory", details.getAircraftCategory());
        putNullable(json, "nearestAirportName", details.getNearestAirportName());
        putNullable(json, "nearestAirportCode", details.getNearestAirportCode());
        putNullable(json, "nearestAirportDistanceKm", details.getNearestAirportDistanceKm());
        putNullable(json, "nearbyAirspaceName", details.getNearbyAirspaceName());
        putNullable(json, "nearbyAirspaceType", details.getNearbyAirspaceType());
        putNullable(json, "userFriendlyDescription", details.getUserFriendlyDescription());

        return json;
    }

    private JSONObject toJson(Aircraft aircraft) {
        JSONObject json = new JSONObject();

        putNullable(json, "icao24", aircraft.getIcao24());
        putNullable(json, "callsign", aircraft.getCallsign());
        putNullable(json, "originCountry", aircraft.getOriginCountry());
        putNullable(json, "source", aircraft.getSource());

        json.put("latitude", aircraft.getLatitude());
        json.put("longitude", aircraft.getLongitude());
        json.put("hasAltitude", aircraft.getAltitude() != null);
        putNullable(json, "altitudeMeters", aircraft.getAltitude());
        json.put("onGround", aircraft.isOnGround());
        json.put("hasVelocity", aircraft.getVelocity() != null);
        putNullable(json, "velocityMetersPerSecond", aircraft.getVelocity());
        json.put("hasTrueTrack", aircraft.getTrueTrack() != null);
        putNullable(json, "trueTrackDeg", aircraft.getTrueTrack());

        json.put("distanceKm", aircraft.getDistanceKm());
        json.put("bearingDeg", aircraft.getDirectionDeg());
        json.put("relativeAngleDeg", aircraft.getRelativeAngleDeg());
        json.put("inView", aircraft.isInView());

        return json;
    }

    private static void putNullable(JSONObject json, String key, Object value) {
        json.put(key, value == null ? JSONObject.NULL : value);
    }

    private static JSONObject errorJson(String message) {
        JSONObject json = new JSONObject();
        json.put("error", message == null || message.isBlank() ? "Unknown error" : message);
        return json;
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> values = new HashMap<>();

        if (rawQuery == null || rawQuery.isBlank()) {
            return values;
        }

        String[] pairs = rawQuery.split("&");
        for (String pair : pairs) {
            if (pair.isBlank()) {
                continue;
            }

            String[] parts = pair.split("=", 2);
            String key = decode(parts[0]);
            String value = parts.length > 1 ? decode(parts[1]) : "";
            values.put(key, value);
        }

        return values;
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static double getDouble(Map<String, String> query, String key, double defaultValue) {
        String value = query.get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return Double.parseDouble(value);
    }

    private static Double getOptionalDouble(Map<String, String> query, String key, Double defaultValue) {
        String value = query.get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return Double.parseDouble(value);
    }

    private static int getInt(Map<String, String> query, String key, int defaultValue) {
        String value = query.get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return Integer.parseInt(value);
    }

    private static boolean getBoolean(Map<String, String> query, String key, boolean defaultValue) {
        String value = query.get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value);
    }

    private static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    private static void sendJson(HttpExchange exchange, int statusCode, JSONObject body) throws IOException {
        addCorsHeaders(exchange);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");

        byte[] bytes = body.toString(2).getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private static final class CachedJsonResponse {

        private final JSONObject body;
        private final long createdAtMs;

        private CachedJsonResponse(JSONObject body) {
            this.body = new JSONObject(body.toString());
            this.createdAtMs = System.currentTimeMillis();
        }

        private boolean isFresh() {
            return System.currentTimeMillis() - createdAtMs <= RESPONSE_CACHE_TTL_MS;
        }

        private JSONObject copyBody() {
            return new JSONObject(body.toString());
        }
    }
}
