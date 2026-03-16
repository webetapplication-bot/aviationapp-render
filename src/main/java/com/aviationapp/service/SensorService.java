package com.aviationapp.service;

import com.aviationapp.config.AppConfig;
import com.aviationapp.model.UserPosition;

public class SensorService {

    public UserPosition getSimulatedUserPosition() {
        return new UserPosition(
                AppConfig.DEFAULT_USER_LATITUDE,
                AppConfig.DEFAULT_USER_LONGITUDE,
                AppConfig.DEFAULT_USER_HEADING_DEG
        );
    }

    public UserPosition getSimulatedUserPosition(double headingDeg) {
        return new UserPosition(
                AppConfig.DEFAULT_USER_LATITUDE,
                AppConfig.DEFAULT_USER_LONGITUDE,
                headingDeg
        );
    }

    public UserPosition rotateSimulatedUserPosition(double headingDeg, double rotationStepDeg) {
        double newHeading = normalizeAngle(headingDeg + rotationStepDeg);

        return new UserPosition(
                AppConfig.DEFAULT_USER_LATITUDE,
                AppConfig.DEFAULT_USER_LONGITUDE,
                newHeading
        );
    }

    private double normalizeAngle(double angleDeg) {
        return (angleDeg % 360.0 + 360.0) % 360.0;
    }
}