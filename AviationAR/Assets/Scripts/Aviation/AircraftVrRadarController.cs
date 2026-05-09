using System.Collections;
using System.Collections.Generic;
using UnityEngine;

namespace AviationApp.Unity
{
    public class AircraftVrRadarController : MonoBehaviour
    {
        [Header("Scene References")]
        public MobileSensorProvider sensorProvider;
        public AircraftApiClient apiClient;
        public Transform radarRoot;
        public GameObject markerPrefab;

        [Header("Radar")]
        public double representedRadiusKm = 300.0;
        public double viewAngleDeg = 360.0;
        public int maxMarkers = 30;
        public float radarWorldRadius = 25.0f;
        public float altitudeScale = 0.001f;
        public float refreshIntervalSeconds = 5.0f;

        private readonly Dictionary<string, AircraftMarker> markers = new Dictionary<string, AircraftMarker>();
        private bool refreshInProgress;
        private float nextRefreshTime;

        private void Awake()
        {
            if (sensorProvider == null)
            {
                sensorProvider = FindObjectOfType<MobileSensorProvider>();
            }

            if (apiClient == null)
            {
                apiClient = FindObjectOfType<AircraftApiClient>();
            }

            if (radarRoot == null)
            {
                radarRoot = transform;
            }
        }

        private void Update()
        {
            if (sensorProvider == null || apiClient == null || !sensorProvider.SensorsReady)
            {
                return;
            }

            if (!refreshInProgress && Time.time >= nextRefreshTime)
            {
                StartCoroutine(RefreshAircraft());
            }
        }

        private IEnumerator RefreshAircraft()
        {
            refreshInProgress = true;
            List<AircraftData> loadedAircraft = null;
            string error = null;

            yield return apiClient.FetchVisibleAircraft(
                sensorProvider.CurrentPose,
                representedRadiusKm,
                viewAngleDeg,
                maxMarkers,
                aircraft => loadedAircraft = aircraft,
                message => error = message
            );

            if (!string.IsNullOrWhiteSpace(error))
            {
                Debug.LogWarning("VR radar refresh failed: " + error);
            }
            else if (loadedAircraft != null)
            {
                ApplyAircraftList(loadedAircraft);
            }

            nextRefreshTime = Time.time + refreshIntervalSeconds;
            refreshInProgress = false;
        }

        private void ApplyAircraftList(List<AircraftData> aircraft)
        {
            HashSet<string> visibleIds = new HashSet<string>();
            int count = Mathf.Min(maxMarkers, aircraft.Count);

            for (int i = 0; i < count; i++)
            {
                AircraftData item = aircraft[i];
                string id = AircraftMarker.MakeStableId(item);
                visibleIds.Add(id);

                if (!markers.TryGetValue(id, out AircraftMarker marker))
                {
                    marker = CreateMarker();
                    markers[id] = marker;
                }

                marker.transform.localPosition = ProjectToRadar(item);
                marker.SetData(item);
                marker.gameObject.SetActive(true);
            }

            List<string> idsToRemove = new List<string>();
            foreach (KeyValuePair<string, AircraftMarker> entry in markers)
            {
                if (!visibleIds.Contains(entry.Key))
                {
                    idsToRemove.Add(entry.Key);
                }
            }

            foreach (string id in idsToRemove)
            {
                if (markers[id] != null)
                {
                    Destroy(markers[id].gameObject);
                }

                markers.Remove(id);
            }
        }

        private Vector3 ProjectToRadar(AircraftData aircraft)
        {
            float normalizedDistance = Mathf.Clamp01((float)(aircraft.distanceKm / representedRadiusKm));
            float radius = normalizedDistance * radarWorldRadius;
            float angleRad = Mathf.Deg2Rad * (float)aircraft.bearingDeg;

            float x = Mathf.Sin(angleRad) * radius;
            float z = Mathf.Cos(angleRad) * radius;
            float y = 0.0f;

            if (aircraft.hasAltitude)
            {
                y = Mathf.Clamp((float)aircraft.altitudeMeters * altitudeScale, -5.0f, 20.0f);
            }

            return new Vector3(x, y, z);
        }

        private AircraftMarker CreateMarker()
        {
            GameObject markerObject = markerPrefab != null
                ? Instantiate(markerPrefab, radarRoot)
                : GameObject.CreatePrimitive(PrimitiveType.Sphere);

            markerObject.name = "Aircraft VR Marker";
            markerObject.transform.SetParent(radarRoot, false);
            markerObject.transform.localScale = Vector3.one * 0.35f;

            AircraftMarker marker = markerObject.GetComponent<AircraftMarker>();
            if (marker == null)
            {
                marker = markerObject.AddComponent<AircraftMarker>();
            }

            Renderer renderer = markerObject.GetComponent<Renderer>();
            if (marker.bodyRenderer == null && renderer != null)
            {
                marker.bodyRenderer = renderer;
            }

            return marker;
        }
    }
}
