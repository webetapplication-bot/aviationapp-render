package com.aviationapp.model;

public class SearchArea {

    private final double minLat;
    private final double maxLat;
    private final double minLon;
    private final double maxLon;
    private final double centerLat;
    private final double centerLon;
    private final double radiusKm;

    public SearchArea(double minLat,
                      double maxLat,
                      double minLon,
                      double maxLon,
                      double centerLat,
                      double centerLon,
                      double radiusKm) {
        this.minLat = minLat;
        this.maxLat = maxLat;
        this.minLon = minLon;
        this.maxLon = maxLon;
        this.centerLat = centerLat;
        this.centerLon = centerLon;
        this.radiusKm = radiusKm;
    }

    public double getMinLat() {
        return minLat;
    }

    public double getMaxLat() {
        return maxLat;
    }

    public double getMinLon() {
        return minLon;
    }

    public double getMaxLon() {
        return maxLon;
    }

    public double getCenterLat() {
        return centerLat;
    }

    public double getCenterLon() {
        return centerLon;
    }

    public double getRadiusKm() {
        return radiusKm;
    }

    @Override
    public String toString() {
        return "SearchArea{" +
                "minLat=" + minLat +
                ", maxLat=" + maxLat +
                ", minLon=" + minLon +
                ", maxLon=" + maxLon +
                ", centerLat=" + centerLat +
                ", centerLon=" + centerLon +
                ", radiusKm=" + radiusKm +
                '}';
    }
}