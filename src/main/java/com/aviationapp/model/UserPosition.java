package com.aviationapp.model;

public class UserPosition {

    private double latitude;
    private double longitude;
    private double headingDeg;

    public UserPosition(double latitude, double longitude, double headingDeg) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.headingDeg = headingDeg;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public double getHeadingDeg() {
        return headingDeg;
    }

    public void setHeadingDeg(double headingDeg) {
        this.headingDeg = headingDeg;
    }
}