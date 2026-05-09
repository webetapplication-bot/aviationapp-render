using System.Collections;
using UnityEngine;

namespace AviationApp.Unity
{
    public class MobileSensorProvider : MonoBehaviour
    {
        [Header("Editor Simulation")]
        public bool useEditorSimulation = true;
        public double simulatedLatitude = 46.3430;
        public double simulatedLongitude = -72.5430;
        public double simulatedAltitudeMeters = 30.0;
        public double simulatedHeadingDeg = 90.0;

        [Header("Runtime")]
        public float headingSmoothing = 0.2f;

        public UserPoseData CurrentPose { get; private set; } = new UserPoseData();
        public bool SensorsReady { get; private set; }

        private IEnumerator Start()
        {
            if (Application.isEditor && useEditorSimulation)
            {
                ApplySimulationPose();
                SensorsReady = true;
                yield break;
            }

#if ENABLE_LEGACY_INPUT_MANAGER
            Input.compass.enabled = true;

            if (!Input.location.isEnabledByUser)
            {
                Debug.LogWarning("Location service is disabled by the user.");
                yield break;
            }

            Input.location.Start(10.0f, 5.0f);

            int maxWaitSeconds = 20;
            while (Input.location.status == LocationServiceStatus.Initializing && maxWaitSeconds > 0)
            {
                yield return new WaitForSeconds(1.0f);
                maxWaitSeconds--;
            }

            if (Input.location.status != LocationServiceStatus.Running)
            {
                Debug.LogWarning("Location service did not start: " + Input.location.status);
                yield break;
            }

            SensorsReady = true;
#else
            Debug.LogWarning("Legacy mobile sensors are unavailable. Using simulated pose.");
            ApplySimulationPose();
            SensorsReady = true;
            yield break;
#endif
        }

        private void Update()
        {
            if (Application.isEditor && useEditorSimulation)
            {
                ApplySimulationPose();
                return;
            }

#if ENABLE_LEGACY_INPUT_MANAGER
            if (!SensorsReady || Input.location.status != LocationServiceStatus.Running)
            {
                return;
            }

            LocationInfo location = Input.location.lastData;
            CurrentPose.latitude = location.latitude;
            CurrentPose.longitude = location.longitude;
            CurrentPose.hasAltitude = true;
            CurrentPose.altitudeMeters = location.altitude;

            double heading = Input.compass.trueHeading > 0.0f
                ? Input.compass.trueHeading
                : Input.compass.magneticHeading;

            CurrentPose.headingDeg = Mathf.LerpAngle(
                (float)CurrentPose.headingDeg,
                (float)heading,
                Mathf.Clamp01(headingSmoothing)
            );

            Vector3 attitude = Input.acceleration;
            CurrentPose.pitchDeg = attitude.y;
            CurrentPose.rollDeg = attitude.x;
#else
            ApplySimulationPose();
#endif
        }

        private void ApplySimulationPose()
        {
            CurrentPose.latitude = simulatedLatitude;
            CurrentPose.longitude = simulatedLongitude;
            CurrentPose.hasAltitude = true;
            CurrentPose.altitudeMeters = simulatedAltitudeMeters;
            CurrentPose.headingDeg = simulatedHeadingDeg;
            CurrentPose.pitchDeg = 0.0;
            CurrentPose.rollDeg = 0.0;
        }
    }
}
