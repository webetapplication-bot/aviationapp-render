package com.aviationapp.model;

public class FilterCriteria {

    private double maxDistanceKm;
    private double viewAngleDeg;
    private boolean onlyInFlight = true;
    private int maxResults = Integer.MAX_VALUE;
    private Double minAltitudeMeters;

    public FilterCriteria(double maxDistanceKm, double viewAngleDeg) {
        this.maxDistanceKm = maxDistanceKm;
        this.viewAngleDeg = viewAngleDeg;
    }

    public double getMaxDistanceKm() {
        return maxDistanceKm;
    }

    public void setMaxDistanceKm(double maxDistanceKm) {
        this.maxDistanceKm = maxDistanceKm;
    }

    public double getViewAngleDeg() {
        return viewAngleDeg;
    }

    public void setViewAngleDeg(double viewAngleDeg) {
        this.viewAngleDeg = viewAngleDeg;
    }

    public boolean isOnlyInFlight() {
        return onlyInFlight;
    }

    public void setOnlyInFlight(boolean onlyInFlight) {
        this.onlyInFlight = onlyInFlight;
    }

    public int getMaxResults() {
        return maxResults;
    }

    public void setMaxResults(int maxResults) {
        this.maxResults = maxResults;
    }
    public Double getMinAltitudeMeters() {
        return minAltitudeMeters;
    }

    public void setMinAltitudeMeters(Double minAltitudeMeters) {
        this.minAltitudeMeters = minAltitudeMeters;
    }
}