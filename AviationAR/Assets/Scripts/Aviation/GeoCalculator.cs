using System;
using UnityEngine;

namespace AviationApp.Unity
{
    public static class GeoCalculator
    {
        private const double EarthRadiusKm = 6371.0;

        public static void EnrichAircraftWithUser(AircraftData aircraft, UserPoseData user, double viewAngleDeg)
        {
            if (aircraft == null || user == null)
            {
                return;
            }

            aircraft.distanceKm = CalculateDistanceKm(
                user.latitude,
                user.longitude,
                aircraft.latitude,
                aircraft.longitude
            );

            aircraft.bearingDeg = CalculateBearingDeg(
                user.latitude,
                user.longitude,
                aircraft.latitude,
                aircraft.longitude
            );

            aircraft.relativeAngleDeg = AngleDifferenceDeg(aircraft.bearingDeg, user.headingDeg);
            aircraft.inView = IsInViewCone(aircraft.bearingDeg, user.headingDeg, viewAngleDeg);
        }

        public static double CalculateDistanceKm(double lat1, double lon1, double lat2, double lon2)
        {
            double dLat = ToRadians(lat2 - lat1);
            double dLon = ToRadians(lon2 - lon1);

            double a = Math.Sin(dLat / 2.0) * Math.Sin(dLat / 2.0)
                       + Math.Cos(ToRadians(lat1)) * Math.Cos(ToRadians(lat2))
                       * Math.Sin(dLon / 2.0) * Math.Sin(dLon / 2.0);

            double c = 2.0 * Math.Atan2(Math.Sqrt(a), Math.Sqrt(1.0 - a));
            return EarthRadiusKm * c;
        }

        public static double CalculateBearingDeg(double lat1, double lon1, double lat2, double lon2)
        {
            double phi1 = ToRadians(lat1);
            double phi2 = ToRadians(lat2);
            double dLon = ToRadians(lon2 - lon1);

            double y = Math.Sin(dLon) * Math.Cos(phi2);
            double x = Math.Cos(phi1) * Math.Sin(phi2)
                       - Math.Sin(phi1) * Math.Cos(phi2) * Math.Cos(dLon);

            return NormalizeAngleDeg(ToDegrees(Math.Atan2(y, x)));
        }

        public static bool IsInViewCone(double bearingDeg, double headingDeg, double viewAngleDeg)
        {
            double delta = Math.Abs(AngleDifferenceDeg(bearingDeg, headingDeg));
            return delta <= viewAngleDeg / 2.0;
        }

        public static double AngleDifferenceDeg(double angle1, double angle2)
        {
            return (angle1 - angle2 + 540.0) % 360.0 - 180.0;
        }

        public static double NormalizeAngleDeg(double angleDeg)
        {
            return (angleDeg % 360.0 + 360.0) % 360.0;
        }

        public static Vector3 ProjectToWorldPosition(
            AircraftData aircraft,
            UserPoseData user,
            float metersRepresentedByOneUnityUnit,
            float minDepthUnits = 3.0f,
            float maxDepthUnits = 18.0f)
        {
            if (aircraft == null || user == null)
            {
                return Vector3.zero;
            }

            float unitsPerMeter = 1.0f / Mathf.Max(1.0f, metersRepresentedByOneUnityUnit);
            float distanceUnits = Mathf.Clamp(
                (float)(aircraft.distanceKm * 1000.0) * unitsPerMeter,
                minDepthUnits,
                maxDepthUnits
            );

            double relativeAngleDeg = AngleDifferenceDeg(aircraft.bearingDeg, user.headingDeg);
            float angleRad = Mathf.Deg2Rad * (float)relativeAngleDeg;

            float x = Mathf.Sin(angleRad) * distanceUnits;
            float z = Mathf.Cos(angleRad) * distanceUnits;
            float y = 0.0f;

            if (aircraft.hasAltitude && user.hasAltitude)
            {
                y = Mathf.Clamp(
                    (float)(aircraft.altitudeMeters - user.altitudeMeters) * unitsPerMeter,
                    -20.0f,
                    40.0f
                );
            }

            return new Vector3(x, y, z);
        }

        private static double ToRadians(double degrees)
        {
            return degrees * Math.PI / 180.0;
        }

        private static double ToDegrees(double radians)
        {
            return radians * 180.0 / Math.PI;
        }
    }
}
