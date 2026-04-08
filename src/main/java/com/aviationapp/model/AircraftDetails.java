package com.aviationapp.model;

public class AircraftDetails {

    private Aircraft aircraft;

    // Données enrichies "appareil"
    private String aircraftType;
    private String aircraftModel;
    private String registration;
    private String operator;
    private String airline;
    private String aircraftCategory;

    // Données enrichies "contexte aéronautique"
    private String nearestAirportName;
    private String nearestAirportCode;
    private Double nearestAirportDistanceKm;

    private String nearbyAirspaceName;
    private String nearbyAirspaceType;

    // Résumé compréhensible pour l'utilisateur
    private String userFriendlyDescription;

    public AircraftDetails() {
    }

    public AircraftDetails(Aircraft aircraft) {
        this.aircraft = aircraft;
    }

    public Aircraft getAircraft() {
        return aircraft;
    }

    public void setAircraft(Aircraft aircraft) {
        this.aircraft = aircraft;
    }

    public String getAircraftType() {
        return aircraftType;
    }

    public void setAircraftType(String aircraftType) {
        this.aircraftType = aircraftType;
    }

    public String getAircraftModel() {
        return aircraftModel;
    }

    public void setAircraftModel(String aircraftModel) {
        this.aircraftModel = aircraftModel;
    }

    public String getRegistration() {
        return registration;
    }

    public void setRegistration(String registration) {
        this.registration = registration;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getAirline() {
        return airline;
    }

    public void setAirline(String airline) {
        this.airline = airline;
    }

    public String getAircraftCategory() {
        return aircraftCategory;
    }

    public void setAircraftCategory(String aircraftCategory) {
        this.aircraftCategory = aircraftCategory;
    }

    public String getNearestAirportName() {
        return nearestAirportName;
    }

    public void setNearestAirportName(String nearestAirportName) {
        this.nearestAirportName = nearestAirportName;
    }

    public String getNearestAirportCode() {
        return nearestAirportCode;
    }

    public void setNearestAirportCode(String nearestAirportCode) {
        this.nearestAirportCode = nearestAirportCode;
    }

    public Double getNearestAirportDistanceKm() {
        return nearestAirportDistanceKm;
    }

    public void setNearestAirportDistanceKm(Double nearestAirportDistanceKm) {
        this.nearestAirportDistanceKm = nearestAirportDistanceKm;
    }

    public String getNearbyAirspaceName() {
        return nearbyAirspaceName;
    }

    public void setNearbyAirspaceName(String nearbyAirspaceName) {
        this.nearbyAirspaceName = nearbyAirspaceName;
    }

    public String getNearbyAirspaceType() {
        return nearbyAirspaceType;
    }

    public void setNearbyAirspaceType(String nearbyAirspaceType) {
        this.nearbyAirspaceType = nearbyAirspaceType;
    }

    public String getUserFriendlyDescription() {
        return userFriendlyDescription;
    }

    public void setUserFriendlyDescription(String userFriendlyDescription) {
        this.userFriendlyDescription = userFriendlyDescription;
    }

    public String valueOrNA(String value) {
        return value == null || value.isBlank() ? "N/A" : value;
    }
}