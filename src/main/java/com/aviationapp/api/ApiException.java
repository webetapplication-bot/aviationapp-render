package com.aviationapp.api;

public class ApiException extends RuntimeException {

    private final int statusCode;
    private final String url;
    private final String responseBody;
    private final Integer retryAfterSeconds;

    public ApiException(int statusCode,
                        String url,
                        String responseBody,
                        Integer retryAfterSeconds) {
        super(buildMessage(statusCode, url, responseBody, retryAfterSeconds));
        this.statusCode = statusCode;
        this.url = url;
        this.responseBody = responseBody;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getUrl() {
        return url;
    }

    public String getResponseBody() {
        return responseBody;
    }

    public Integer getRetryAfterSeconds() {
        return retryAfterSeconds;
    }

    private static String buildMessage(int statusCode,
                                       String url,
                                       String responseBody,
                                       Integer retryAfterSeconds) {
        StringBuilder message = new StringBuilder()
                .append("Erreur HTTP ")
                .append(statusCode)
                .append(" pour ")
                .append(url);

        if (retryAfterSeconds != null) {
            message.append(" (reessayer dans ")
                    .append(retryAfterSeconds)
                    .append(" s)");
        }

        if (responseBody != null && !responseBody.isBlank()) {
            message.append(" : ").append(responseBody);
        }

        return message.toString();
    }
}
