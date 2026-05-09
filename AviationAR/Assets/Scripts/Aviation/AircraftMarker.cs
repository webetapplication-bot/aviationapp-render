using UnityEngine;

namespace AviationApp.Unity
{
    public class AircraftMarker : MonoBehaviour
    {
        public TextMesh label;
        public Renderer bodyRenderer;
        public Renderer[] bodyRenderers;
        public Color nearColor = new Color(0.0f, 0.75f, 1.0f);
        public Color farColor = new Color(1.0f, 0.75f, 0.1f);
        public Color selectedColor = new Color(1.0f, 1.0f, 1.0f);
        public float normalScale = 1.0f;
        public float selectedScale = 1.12f;
        public bool showWorldLabel = false;
        public Vector3 selectedLabelOffset = new Vector3(0.0f, 0.75f, 0.0f);

        public string AircraftId { get; private set; }
        public AircraftData Data { get; private set; }
        public bool IsSelected { get; private set; }

        private Color currentColor;

        public void SetData(AircraftData data)
        {
            Data = data;
            AircraftId = MakeStableId(data);

            if (label != null)
            {
                label.text = data.DisplayDetails;
                label.transform.localPosition = selectedLabelOffset;
            }

            currentColor = Color.Lerp(
                nearColor,
                farColor,
                Mathf.InverseLerp(0.0f, 300.0f, (float)data.distanceKm)
            );

            ApplyVisualState();
        }

        public void SetSelected(bool selected)
        {
            IsSelected = selected;
            ApplyVisualState();
        }

        public void ToggleSelected()
        {
            SetSelected(!IsSelected);
        }

        private void ApplyVisualState()
        {
            transform.localScale = Vector3.one * (IsSelected ? selectedScale : normalScale);

            if (label != null)
            {
                label.gameObject.SetActive(showWorldLabel && IsSelected);
            }

            Color markerColor = IsSelected ? selectedColor : currentColor;

            if (bodyRenderer != null)
            {
                bodyRenderer.material.color = markerColor;
            }

            if (bodyRenderers != null)
            {
                foreach (Renderer renderer in bodyRenderers)
                {
                    if (renderer != null)
                    {
                        renderer.material.color = markerColor;
                    }
                }
            }
        }

        private void LateUpdate()
        {
            Camera mainCamera = Camera.main != null ? Camera.main : FindObjectOfType<Camera>();
            if (mainCamera == null)
            {
                return;
            }

            Vector3 awayFromCamera = transform.position - mainCamera.transform.position;
            if (awayFromCamera.sqrMagnitude > 0.0001f)
            {
                transform.rotation = Quaternion.LookRotation(awayFromCamera, mainCamera.transform.up);
            }
        }

        public static string MakeStableId(AircraftData data)
        {
            if (data == null)
            {
                return "unknown";
            }

            if (!string.IsNullOrWhiteSpace(data.icao24))
            {
                return data.icao24.Trim().ToLowerInvariant();
            }

            if (!string.IsNullOrWhiteSpace(data.callsign))
            {
                return data.callsign.Trim().ToLowerInvariant();
            }

            return data.latitude.ToString("0.0000") + "," + data.longitude.ToString("0.0000");
        }
    }
}
