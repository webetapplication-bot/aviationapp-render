package com.aviationapp.service;

import com.aviationapp.model.Aircraft;
import com.aviationapp.model.SearchArea;
import com.aviationapp.model.UserPosition;

import java.util.List;

public class GeoService {

    public SearchArea buildSearchArea(UserPosition user, double radiusKm) {
        double latitude = user.getLatitude();
        double longitude = user.getLongitude();

        double deltaLat = radiusKm / 111.0;
        double deltaLon = radiusKm / (111.0 * Math.cos(Math.toRadians(latitude)));

        double minLat = latitude - deltaLat;
        double maxLat = latitude + deltaLat;
        double minLon = longitude - deltaLon;
        double maxLon = longitude + deltaLon;

        return new SearchArea(
                minLat,
                maxLat,
                minLon,
                maxLon,
                latitude,
                longitude,
                radiusKm
        );
    }

    public double calculateDistanceKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;

        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return r * c;
    }

    public double calculateDirectionDeg(double lat1, double lon1, double lat2, double lon2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dLon = Math.toRadians(lon2 - lon1);

        double y = Math.sin(dLon) * Math.cos(phi2);
        double x = Math.cos(phi1) * Math.sin(phi2)
                - Math.sin(phi1) * Math.cos(phi2) * Math.cos(dLon);

        double bearing = Math.toDegrees(Math.atan2(y, x));
        return normalizeAngle(bearing);
    }

    public double angleDifferenceDeg(double angle1, double angle2) {
        return (angle1 - angle2 + 540.0) % 360.0 - 180.0;
    }

    public boolean isInViewCone(double directionDeg, double headingDeg, double viewAngleDeg) {
        double ecart = Math.abs(angleDifferenceDeg(directionDeg, headingDeg));
        return ecart <= viewAngleDeg / 2.0;
    }

    public double normalizeAngle(double angleDeg) {
        return (angleDeg % 360.0 + 360.0) % 360.0;
    }

    public void enrichAircraftWithGeoData(List<Aircraft> aircraftList, UserPosition user) {
        for (Aircraft aircraft : aircraftList) {
            double distance = calculateDistanceKm(
                    user.getLatitude(),
                    user.getLongitude(),
                    aircraft.getLatitude(),
                    aircraft.getLongitude()
            );

            double direction = calculateDirectionDeg(
                    user.getLatitude(),
                    user.getLongitude(),
                    aircraft.getLatitude(),
                    aircraft.getLongitude()
            );

            double relativeAngle = angleDifferenceDeg(direction, user.getHeadingDeg());

            aircraft.setDistanceKm(distance);
            aircraft.setDirectionDeg(direction);
            aircraft.setRelativeAngleDeg(relativeAngle);
        }
    }
}