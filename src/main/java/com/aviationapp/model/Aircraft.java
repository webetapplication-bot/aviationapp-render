package com.aviationapp.model;

public class Aircraft {

    private String icao24;
    private String callsign;
    private String originCountry;
    private double latitude;
    private double longitude;
    private Double altitude;
    private boolean onGround;
    private Double velocity;
    private Double trueTrack;

    private String source;
    private double distanceKm;
    private double directionDeg;
    private double relativeAngleDeg;
    private boolean inView;

    public Aircraft() {
    }

    public Aircraft(String icao24,
                    String callsign,
                    String originCountry,
                    double latitude,
                    double longitude,
                    Double altitude,
                    boolean onGround,
                    Double velocity,
                    Double trueTrack) {
        this.icao24 = icao24;
        this.callsign = callsign;
        this.originCountry = originCountry;
        this.latitude = latitude;
        this.longitude = longitude;
        this.altitude = altitude;
        this.onGround = onGround;
        this.velocity = velocity;
        this.trueTrack = trueTrack;
        this.source = "OpenSky";
    }

    public String getIcao24() {
        return icao24;
    }

    public void setIcao24(String icao24) {
        this.icao24 = icao24;
    }

    public String getCallsign() {
        return callsign;
    }

    public void setCallsign(String callsign) {
        this.callsign = callsign;
    }

    public String getOriginCountry() {
        return originCountry;
    }

    public void setOriginCountry(String originCountry) {
        this.originCountry = originCountry;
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

    public Double getAltitude() {
        return altitude;
    }

    public void setAltitude(Double altitude) {
        this.altitude = altitude;
    }

    public boolean isOnGround() {
        return onGround;
    }

    public void setOnGround(boolean onGround) {
        this.onGround = onGround;
    }

    public Double getVelocity() {
        return velocity;
    }

    public void setVelocity(Double velocity) {
        this.velocity = velocity;
    }

    public Double getTrueTrack() {
        return trueTrack;
    }

    public void setTrueTrack(Double trueTrack) {
        this.trueTrack = trueTrack;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(double distanceKm) {
        this.distanceKm = distanceKm;
    }

    public double getDirectionDeg() {
        return directionDeg;
    }

    public void setDirectionDeg(double directionDeg) {
        this.directionDeg = directionDeg;
    }

    public double getRelativeAngleDeg() {
        return relativeAngleDeg;
    }

    public void setRelativeAngleDeg(double relativeAngleDeg) {
        this.relativeAngleDeg = relativeAngleDeg;
    }

    public boolean isInView() {
        return inView;
    }

    public void setInView(boolean inView) {
        this.inView = inView;
    }

    public String getDisplayCallsign() {
        if (callsign == null || callsign.isBlank()) {
            return "N/A";
        }
        return callsign.trim();
    }

    @Override
    public String toString() {
        return "Aircraft{" +
                "icao24='" + icao24 + '\'' +
                ", callsign='" + callsign + '\'' +
                ", originCountry='" + originCountry + '\'' +
                ", latitude=" + latitude +
                ", longitude=" + longitude +
                ", altitude=" + altitude +
                ", onGround=" + onGround +
                ", velocity=" + velocity +
                ", trueTrack=" + trueTrack +
                ", source='" + source + '\'' +
                ", distanceKm=" + String.format("%.2f", distanceKm) +
                ", directionDeg=" + String.format("%.2f", directionDeg) +
                ", relativeAngleDeg=" + String.format("%.2f", relativeAngleDeg) +
                ", inView=" + inView +
                '}';
    }
}