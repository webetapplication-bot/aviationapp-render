using System;
using System.Collections.Generic;

namespace AviationApp.Unity
{
    [Serializable]
    public class AircraftListResponse
    {
        public string generatedAt;
        public int count;
        public AircraftData[] aircraft;

        public List<AircraftData> ToList()
        {
            List<AircraftData> items = new List<AircraftData>();

            if (aircraft == null)
            {
                return items;
            }

            items.AddRange(aircraft);
            return items;
        }
    }

    [Serializable]
    public class AircraftData
    {
        public string icao24;
        public string callsign;
        public string originCountry;
        public string source;

        public double latitude;
        public double longitude;
        public bool hasAltitude;
        public double altitudeMeters;
        public bool onGround;
        public bool hasVelocity;
        public double velocityMetersPerSecond;
        public bool hasTrueTrack;
        public double trueTrackDeg;

        public double distanceKm;
        public double bearingDeg;
        public double relativeAngleDeg;
        public bool inView;

        public string aircraftType;
        public string aircraftModel;
        public string registration;
        public string operatorName;
        public string airline;

        public string DisplayCallsign
        {
            get
            {
                return string.IsNullOrWhiteSpace(callsign) ? "N/A" : callsign.Trim();
            }
        }

        public string DisplaySubtitle
        {
            get
            {
                string model = FirstNonBlank(aircraftModel, aircraftType, originCountry, source);
                return string.IsNullOrWhiteSpace(model) ? "Information avion" : model;
            }
        }

        public string DisplayDistance
        {
            get
            {
                return distanceKm <= 0 ? "" : distanceKm.ToString("0.0") + " km";
            }
        }

        public string DisplayAltitude
        {
            get
            {
                return hasAltitude ? altitudeMeters.ToString("0") + " m" : "Altitude N/A";
            }
        }

        public string DisplaySpeed
        {
            get
            {
                if (!hasVelocity)
                {
                    return "Vitesse N/A";
                }

                double speedKmh = velocityMetersPerSecond * 3.6;
                return speedKmh.ToString("0") + " km/h";
            }
        }

        public string DisplayDetails
        {
            get
            {
                string model = FirstNonBlank(aircraftModel, aircraftType, "Type N/A");
                string country = FirstNonBlank(originCountry, "Pays N/A");
                string company = FirstNonBlank(airline, operatorName, "Compagnie N/A");

                return DisplayCallsign
                       + "\n" + model
                       + "\n" + company
                       + "\n" + country
                       + "\n" + DisplayDistance
                       + "\n" + DisplayAltitude
                       + "\n" + DisplaySpeed;
            }
        }

        private static string FirstNonBlank(params string[] values)
        {
            if (values == null)
            {
                return null;
            }

            foreach (string value in values)
            {
                if (!string.IsNullOrWhiteSpace(value))
                {
                    return value.Trim();
                }
            }

            return null;
        }
    }

    [Serializable]
    public class UserPoseData
    {
        public double latitude;
        public double longitude;
        public bool hasAltitude;
        public double altitudeMeters;
        public double headingDeg;
        public double pitchDeg;
        public double rollDeg;
    }
}
