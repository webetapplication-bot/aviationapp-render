package com.aviationapp.api;

import com.aviationapp.config.AppConfig;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;

public class ApiClient {

    public String get(String urlString) throws Exception {
        return get(urlString, Collections.emptyMap());
    }

    public String get(String urlString, Map<String, String> headers) throws Exception {
        HttpURLConnection connection = null;

        try {
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(AppConfig.HTTP_CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(AppConfig.HTTP_READ_TIMEOUT_MS);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("User-Agent", "AviationApp/3.0");

            if (headers != null) {
                for (Map.Entry<String, String> entry : headers.entrySet()) {
                    if (entry.getKey() != null && entry.getValue() != null) {
                        connection.setRequestProperty(entry.getKey(), entry.getValue());
                    }
                }
            }

            int responseCode = connection.getResponseCode();

            InputStream stream =
                    (responseCode >= 200 && responseCode < 300)
                            ? connection.getInputStream()
                            : connection.getErrorStream();

            String responseBody = readStream(stream);

            if (responseCode < 200 || responseCode >= 300) {
                throw new ApiException(
                        responseCode,
                        urlString,
                        responseBody,
                        parseRetryAfterSeconds(connection)
                );
            }

            return responseBody;

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String readStream(InputStream stream) throws Exception {
        if (stream == null) {
            return "";
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {

            StringBuilder response = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }

            return response.toString();
        }
    }

    private Integer parseRetryAfterSeconds(HttpURLConnection connection) {
        Integer openskyRetryAfter = parsePositiveInteger(
                connection.getHeaderField("X-Rate-Limit-Retry-After-Seconds")
        );

        if (openskyRetryAfter != null) {
            return openskyRetryAfter;
        }

        return parsePositiveInteger(connection.getHeaderField("Retry-After"));
    }

    private Integer parsePositiveInteger(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            int parsedValue = Integer.parseInt(value.trim());
            return parsedValue >= 0 ? parsedValue : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
