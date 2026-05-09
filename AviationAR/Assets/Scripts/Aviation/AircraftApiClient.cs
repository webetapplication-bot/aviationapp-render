using System;
using System.Collections;
using System.Collections.Generic;
using System.IO;
using UnityEngine;
using UnityEngine.Networking;

namespace AviationApp.Unity
{
    public class AircraftApiClient : MonoBehaviour
    {
        [Header("Data Source")]
        public bool useMockData = true;
        public bool fallbackToMockDataOnError = true;
        public string serviceUrl = "http://127.0.0.1:8080/api/aircraft/visible";
        public TextAsset mockAircraftJson;
        public string streamingAssetsMockFile = "mock_aircraft.json";

        [Header("Request")]
        public float timeoutSeconds = 10.0f;

        public IEnumerator FetchVisibleAircraft(
            UserPoseData user,
            double radiusKm,
            double viewAngleDeg,
            int maxResults,
            Action<List<AircraftData>> onSuccess,
            Action<string> onError = null)
        {
            if (useMockData)
            {
                yield return LoadMockAircraft(user, viewAngleDeg, onSuccess, onError);
                yield break;
            }

            string url = BuildUrl(user, radiusKm, viewAngleDeg, maxResults);

            using (UnityWebRequest request = UnityWebRequest.Get(url))
            {
                request.timeout = Mathf.CeilToInt(timeoutSeconds);
                yield return request.SendWebRequest();

                if (request.result != UnityWebRequest.Result.Success)
                {
                    if (fallbackToMockDataOnError)
                    {
                        Debug.LogWarning("Live aircraft request failed, using mock data: " + request.error);
                        yield return LoadMockAircraft(user, viewAngleDeg, onSuccess, onError);
                        yield break;
                    }

                    onError?.Invoke(request.error);
                    yield break;
                }

                List<AircraftData> aircraft = ParseAircraftJson(request.downloadHandler.text, user, viewAngleDeg);

                if (aircraft.Count == 0 && fallbackToMockDataOnError)
                {
                    Debug.LogWarning("Live aircraft request returned no aircraft, using mock data.");
                    yield return LoadMockAircraft(user, viewAngleDeg, onSuccess, onError);
                    yield break;
                }

                onSuccess?.Invoke(aircraft);
            }
        }

        private IEnumerator LoadMockAircraft(
            UserPoseData user,
            double viewAngleDeg,
            Action<List<AircraftData>> onSuccess,
            Action<string> onError)
        {
            if (mockAircraftJson != null)
            {
                onSuccess?.Invoke(ParseAircraftJson(mockAircraftJson.text, user, viewAngleDeg));
                yield break;
            }

            string path = Path.Combine(Application.streamingAssetsPath, streamingAssetsMockFile);

            if (path.Contains("://") || path.Contains(":///"))
            {
                using (UnityWebRequest request = UnityWebRequest.Get(path))
                {
                    yield return request.SendWebRequest();

                    if (request.result != UnityWebRequest.Result.Success)
                    {
                        onError?.Invoke(request.error);
                        yield break;
                    }

                    onSuccess?.Invoke(ParseAircraftJson(request.downloadHandler.text, user, viewAngleDeg));
                    yield break;
                }
            }

            if (!File.Exists(path))
            {
                onError?.Invoke("Mock file not found: " + path);
                yield break;
            }

            string json = File.ReadAllText(path);
            onSuccess?.Invoke(ParseAircraftJson(json, user, viewAngleDeg));
        }

        private string BuildUrl(UserPoseData user, double radiusKm, double viewAngleDeg, int maxResults)
        {
            string separator = serviceUrl.Contains("?") ? "&" : "?";

            return serviceUrl
                   + separator
                   + "lat=" + Uri.EscapeDataString(user.latitude.ToString(System.Globalization.CultureInfo.InvariantCulture))
                   + "&lon=" + Uri.EscapeDataString(user.longitude.ToString(System.Globalization.CultureInfo.InvariantCulture))
                   + "&heading=" + Uri.EscapeDataString(user.headingDeg.ToString(System.Globalization.CultureInfo.InvariantCulture))
                   + "&radiusKm=" + Uri.EscapeDataString(radiusKm.ToString(System.Globalization.CultureInfo.InvariantCulture))
                   + "&viewAngleDeg=" + Uri.EscapeDataString(viewAngleDeg.ToString(System.Globalization.CultureInfo.InvariantCulture))
                   + "&maxResults=" + maxResults
                   + "&details=false";
        }

        private List<AircraftData> ParseAircraftJson(string json, UserPoseData user, double viewAngleDeg)
        {
            List<AircraftData> result = new List<AircraftData>();

            if (string.IsNullOrWhiteSpace(json))
            {
                return result;
            }

            AircraftListResponse response = JsonUtility.FromJson<AircraftListResponse>(json);
            if (response == null)
            {
                return result;
            }

            result = response.ToList();

            foreach (AircraftData aircraft in result)
            {
                GeoCalculator.EnrichAircraftWithUser(aircraft, user, viewAngleDeg);
            }

            result.Sort((left, right) => left.distanceKm.CompareTo(right.distanceKm));
            return result;
        }
    }
}
