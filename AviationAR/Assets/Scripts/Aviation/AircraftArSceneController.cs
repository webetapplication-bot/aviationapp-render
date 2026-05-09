using System.Collections;
using System.Collections.Generic;
using UnityEngine;
#if ENABLE_INPUT_SYSTEM
using UnityEngine.InputSystem;
#endif

namespace AviationApp.Unity
{
    public class AircraftArSceneController : MonoBehaviour
    {
        [Header("Scene References")]
        public MobileSensorProvider sensorProvider;
        public AircraftApiClient apiClient;
        public Transform markerRoot;
        public GameObject markerPrefab;

        [Header("Aircraft Filter")]
        public double radiusKm = 300.0;
        public double viewAngleDeg = 60.0;
        public int maxMarkers = 20;

        [Header("Display")]
        public bool hideMobileArTemplateUiOnStart = true;
        public bool attachMarkersToMainCamera = true;
        public float refreshIntervalSeconds = 30.0f;
        public float metersRepresentedByOneUnityUnit = 5000.0f;
        public float altitudeVisualCompression = 0.25f;
        public float markerVerticalOffset = -0.6f;
        public float minMarkerHorizontalSpacing = 0.75f;
        public float minMarkerVerticalSpacing = 0.45f;
        public int overlapResolutionAttempts = 8;

        [Header("Screen Overlay")]
        public bool showScreenOverlay = true;
        public bool showWorldMarkersWithOverlay = false;
        public int overlayMarkerSize = 34;
        public int selectedOverlayMarkerSize = 54;
        public int overlayMinSpacing = 18;
        public int overlayLayoutAttempts = 12;

        [Header("Distance Styling")]
        public bool overlayDistanceControlsSize = true;
        public float overlayNearScale = 1.12f;
        public float overlayFarScale = 0.78f;
        public Color overlayNearColor = new Color(0.0f, 0.86f, 1.0f);
        public Color overlayMidColor = new Color(0.45f, 0.92f, 0.72f);
        public Color overlayFarColor = new Color(1.0f, 0.72f, 0.12f);
        public Color overlaySelectedColor = Color.white;

        private readonly Dictionary<string, AircraftMarker> markers = new Dictionary<string, AircraftMarker>();
        private readonly List<AircraftData> currentAircraft = new List<AircraftData>();
        private AircraftMarker selectedMarker;
        private string selectedAircraftId;
        private Camera runtimeCamera;
        private Texture2D aircraftPictogramTexture;
        private bool refreshInProgress;
        private float nextRefreshTime;

        private struct OverlayLayoutItem
        {
            public AircraftData aircraft;
            public string aircraftId;
            public bool selected;
            public Rect markerRect;
            public Rect labelRect;
            public Rect detailsRect;
            public Rect clickRect;
        }

        private void Awake()
        {
            if (hideMobileArTemplateUiOnStart)
            {
                HideMobileArTemplateUi();
            }

            if (sensorProvider == null)
            {
                sensorProvider = FindObjectOfType<MobileSensorProvider>();
            }

            if (apiClient == null)
            {
                apiClient = FindObjectOfType<AircraftApiClient>();
            }

            runtimeCamera = ResolveRuntimeCamera();

            if (markerRoot == null)
            {
                GameObject root = new GameObject("Aircraft Markers");
                markerRoot = root.transform;

                if (attachMarkersToMainCamera && runtimeCamera != null)
                {
                    markerRoot.SetParent(runtimeCamera.transform, false);
                }
                else
                {
                    markerRoot.SetParent(transform, false);
                }
            }
        }

        private void Update()
        {
            if (!showScreenOverlay)
            {
                HandleSelectionInput();
            }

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
                radiusKm,
                viewAngleDeg,
                maxMarkers,
                aircraft => loadedAircraft = aircraft,
                message => error = message
            );

            if (!string.IsNullOrWhiteSpace(error))
            {
                Debug.LogWarning("Aircraft refresh failed: " + error);
            }
            else if (loadedAircraft != null)
            {
                ApplyAircraftList(loadedAircraft);
                Debug.Log("Aircraft markers refreshed: " + loadedAircraft.Count);
            }

            nextRefreshTime = Time.time + refreshIntervalSeconds;
            refreshInProgress = false;
        }

        private void ApplyAircraftList(List<AircraftData> aircraft)
        {
            HashSet<string> visibleIds = new HashSet<string>();
            List<Vector3> placedMarkerPositions = new List<Vector3>();
            int count = Mathf.Min(maxMarkers, aircraft.Count);

            currentAircraft.Clear();

            for (int i = 0; i < count; i++)
            {
                AircraftData item = aircraft[i];

                if (!item.inView)
                {
                    continue;
                }

                string id = AircraftMarker.MakeStableId(item);
                visibleIds.Add(id);
                currentAircraft.Add(item);

                if (!markers.TryGetValue(id, out AircraftMarker marker))
                {
                    marker = CreateMarker();
                    markers[id] = marker;
                }

                Vector3 markerPosition = GeoCalculator.ProjectToWorldPosition(
                    item,
                    sensorProvider.CurrentPose,
                    metersRepresentedByOneUnityUnit
                );

                markerPosition.y = markerPosition.y * altitudeVisualCompression + markerVerticalOffset;
                markerPosition = ResolveMarkerOverlap(markerPosition, placedMarkerPositions);
                placedMarkerPositions.Add(markerPosition);

                marker.transform.localPosition = markerPosition;

                marker.SetData(item);
                marker.showWorldLabel = !showScreenOverlay;
                marker.SetSelected(id == selectedAircraftId);
                if (id == selectedAircraftId)
                {
                    selectedMarker = marker;
                }

                marker.gameObject.SetActive(!showScreenOverlay || showWorldMarkersWithOverlay);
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
                    if (markers[id] == selectedMarker)
                    {
                        selectedMarker = null;
                        selectedAircraftId = null;
                    }

                    Destroy(markers[id].gameObject);
                }

                markers.Remove(id);
            }
        }

        private Vector3 ResolveMarkerOverlap(Vector3 candidate, List<Vector3> placedPositions)
        {
            if (!OverlapsExistingMarker(candidate, placedPositions))
            {
                return candidate;
            }

            Vector3 bestPosition = candidate;

            for (int attempt = 1; attempt <= overlapResolutionAttempts; attempt++)
            {
                int step = (attempt + 1) / 2;
                float direction = attempt % 2 == 0 ? -1.0f : 1.0f;

                bestPosition = candidate + new Vector3(
                    0.0f,
                    direction * step * minMarkerVerticalSpacing,
                    0.0f
                );

                if (!OverlapsExistingMarker(bestPosition, placedPositions))
                {
                    return bestPosition;
                }
            }

            return bestPosition;
        }

        private bool OverlapsExistingMarker(Vector3 candidate, List<Vector3> placedPositions)
        {
            foreach (Vector3 placedPosition in placedPositions)
            {
                bool overlapsHorizontally = Mathf.Abs(candidate.x - placedPosition.x) < minMarkerHorizontalSpacing;
                bool overlapsVertically = Mathf.Abs(candidate.y - placedPosition.y) < minMarkerVerticalSpacing;

                if (overlapsHorizontally && overlapsVertically)
                {
                    return true;
                }
            }

            return false;
        }

        private void HandleSelectionInput()
        {
            if (!TryGetPointerDownPosition(out Vector2 screenPosition))
            {
                return;
            }

            Camera mainCamera = ResolveRuntimeCamera();
            if (mainCamera == null)
            {
                return;
            }

            Ray ray = mainCamera.ScreenPointToRay(screenPosition);
            if (!Physics.Raycast(ray, out RaycastHit hit, 1000.0f))
            {
                SelectMarker(null);
                return;
            }

            AircraftMarker marker = hit.collider.GetComponentInParent<AircraftMarker>();
            SelectMarker(marker);
        }

        private bool TryGetPointerDownPosition(out Vector2 screenPosition)
        {
#if ENABLE_INPUT_SYSTEM
            if (Mouse.current != null && Mouse.current.leftButton.wasPressedThisFrame)
            {
                screenPosition = Mouse.current.position.ReadValue();
                return true;
            }

            if (Touchscreen.current != null
                    && Touchscreen.current.primaryTouch.press.wasPressedThisFrame)
            {
                screenPosition = Touchscreen.current.primaryTouch.position.ReadValue();
                return true;
            }
#endif

#if ENABLE_LEGACY_INPUT_MANAGER
            if (Input.GetMouseButtonDown(0))
            {
                screenPosition = Input.mousePosition;
                return true;
            }

            if (Input.touchCount > 0)
            {
                Touch touch = Input.GetTouch(0);
                if (touch.phase == TouchPhase.Began)
                {
                    screenPosition = touch.position;
                    return true;
                }
            }
#endif

            screenPosition = Vector2.zero;
            return false;
        }

        private void SelectMarker(AircraftMarker marker)
        {
            if (marker == null)
            {
                if (selectedMarker != null)
                {
                    selectedMarker.SetSelected(false);
                    selectedMarker = null;
                }

                selectedAircraftId = null;
                return;
            }

            if (selectedMarker == marker)
            {
                selectedMarker.SetSelected(false);
                selectedMarker = null;
                selectedAircraftId = null;
                return;
            }

            if (selectedMarker != null)
            {
                selectedMarker.SetSelected(false);
            }

            selectedMarker = marker;

            if (selectedMarker != null)
            {
                selectedAircraftId = selectedMarker.AircraftId;
                selectedMarker.SetSelected(true);
            }
        }

        private void SelectAircraftById(string aircraftId)
        {
            if (string.IsNullOrWhiteSpace(aircraftId))
            {
                SelectMarker(null);
                return;
            }

            if (selectedAircraftId == aircraftId)
            {
                SelectMarker(null);
                return;
            }

            AircraftMarker marker = null;
            markers.TryGetValue(aircraftId, out marker);

            if (selectedMarker != null && selectedMarker != marker)
            {
                selectedMarker.SetSelected(false);
            }

            selectedAircraftId = aircraftId;
            selectedMarker = marker;

            if (selectedMarker != null)
            {
                selectedMarker.SetSelected(true);
            }
        }

        private void OnGUI()
        {
            if (!showScreenOverlay || currentAircraft.Count == 0)
            {
                return;
            }

            GUI.depth = -100;
            List<OverlayLayoutItem> overlayItems = BuildOverlayLayout();
            bool selectionChanged = false;

            if (Event.current.type == EventType.MouseDown)
            {
                for (int i = 0; i < overlayItems.Count; i++)
                {
                    if (overlayItems[i].clickRect.Contains(Event.current.mousePosition))
                    {
                        SelectAircraftById(overlayItems[i].aircraftId);
                        selectionChanged = true;
                        Event.current.Use();
                        break;
                    }
                }
            }

            if (selectionChanged)
            {
                overlayItems = BuildOverlayLayout();
            }

            foreach (OverlayLayoutItem item in overlayItems)
            {
                DrawOverlayAircraft(item);
            }
        }

        private List<OverlayLayoutItem> BuildOverlayLayout()
        {
            List<OverlayLayoutItem> layoutItems = new List<OverlayLayoutItem>();
            List<Rect> occupiedRects = new List<Rect>();

            foreach (AircraftData item in currentAircraft)
            {
                string id = AircraftMarker.MakeStableId(item);
                bool selected = id == selectedAircraftId;

                Rect markerRect = CalculateOverlayRect(item, selected);
                Rect labelRect = CalculateOverlayLabelRect(markerRect, selected);
                Rect footprint = ExpandRect(UnionRects(markerRect, labelRect), overlayMinSpacing);
                Rect resolvedFootprint = ResolveOverlayFootprint(footprint, occupiedRects);
                Vector2 offset = new Vector2(resolvedFootprint.x - footprint.x, resolvedFootprint.y - footprint.y);

                markerRect = OffsetRect(markerRect, offset);
                labelRect = OffsetRect(labelRect, offset);

                Rect occupiedRect = ExpandRect(UnionRects(markerRect, labelRect), overlayMinSpacing);
                occupiedRects.Add(occupiedRect);

                OverlayLayoutItem layoutItem = new OverlayLayoutItem
                {
                    aircraft = item,
                    aircraftId = id,
                    selected = selected,
                    markerRect = markerRect,
                    labelRect = labelRect,
                    detailsRect = Rect.zero,
                    clickRect = UnionRects(markerRect, labelRect)
                };

                layoutItems.Add(layoutItem);
            }

            for (int i = 0; i < layoutItems.Count; i++)
            {
                if (!layoutItems[i].selected)
                {
                    continue;
                }

                OverlayLayoutItem selectedItem = layoutItems[i];
                selectedItem.detailsRect = CalculateDetailsRect(selectedItem.markerRect, occupiedRects);
                selectedItem.clickRect = UnionRects(selectedItem.clickRect, selectedItem.detailsRect);
                occupiedRects.Add(ExpandRect(selectedItem.detailsRect, overlayMinSpacing));
                layoutItems[i] = selectedItem;
            }

            return layoutItems;
        }

        private Rect CalculateOverlayRect(AircraftData aircraft, bool selected)
        {
            float markerSize = selected ? selectedOverlayMarkerSize : overlayMarkerSize;
            if (overlayDistanceControlsSize)
            {
                markerSize *= Mathf.Lerp(overlayNearScale, overlayFarScale, CalculateDistanceT(aircraft));
            }

            float halfView = Mathf.Max(1.0f, (float)viewAngleDeg * 0.5f);
            float normalizedAngle = Mathf.Clamp((float)aircraft.relativeAngleDeg / halfView, -1.0f, 1.0f);
            float normalizedDistance = Mathf.Clamp01((float)(aircraft.distanceKm / Mathf.Max(1.0f, (float)radiusKm)));

            float x = Screen.width * 0.5f + normalizedAngle * Screen.width * 0.38f;
            float y = Mathf.Lerp(Screen.height * 0.34f, Screen.height * 0.72f, normalizedDistance);

            return new Rect(
                x - markerSize * 0.5f,
                y - markerSize * 0.5f,
                markerSize,
                markerSize
            );
        }

        private Rect CalculateOverlayLabelRect(Rect markerRect, bool selected)
        {
            float labelHeight = selected ? 42.0f : 34.0f;
            float horizontalPadding = selected ? 78.0f : 55.0f;

            return new Rect(
                markerRect.x - horizontalPadding,
                markerRect.y - labelHeight - 4.0f,
                markerRect.width + horizontalPadding * 2.0f,
                labelHeight
            );
        }

        private Rect CalculateDetailsRect(Rect markerRect, List<Rect> occupiedRects)
        {
            float width = 230.0f;
            float height = 170.0f;
            float gap = 14.0f;

            Rect[] candidates =
            {
                new Rect(markerRect.center.x - width * 0.5f, markerRect.yMax + gap, width, height),
                new Rect(markerRect.center.x - width * 0.5f, markerRect.y - height - gap, width, height),
                new Rect(markerRect.xMax + gap, markerRect.center.y - height * 0.5f, width, height),
                new Rect(markerRect.x - width - gap, markerRect.center.y - height * 0.5f, width, height),
                new Rect(Screen.width - width - 10.0f, Screen.height - height - 10.0f, width, height),
                new Rect(10.0f, Screen.height - height - 10.0f, width, height)
            };

            foreach (Rect candidate in candidates)
            {
                Rect clamped = ClampRectToScreen(candidate);
                if (!OverlapsAny(ExpandRect(clamped, overlayMinSpacing), occupiedRects))
                {
                    return clamped;
                }
            }

            return ClampRectToScreen(candidates[0]);
        }

        private Rect ResolveOverlayFootprint(Rect footprint, List<Rect> occupiedRects)
        {
            Rect candidate = ClampRectToScreen(footprint);
            if (!OverlapsAny(candidate, occupiedRects))
            {
                return candidate;
            }

            float horizontalStep = Mathf.Max(18.0f, overlayMinSpacing + 8.0f);
            float verticalStep = Mathf.Max(16.0f, overlayMinSpacing + 6.0f);

            for (int radius = 1; radius <= overlayLayoutAttempts; radius++)
            {
                for (int y = -radius; y <= radius; y++)
                {
                    for (int x = -radius; x <= radius; x++)
                    {
                        if (Mathf.Abs(x) != radius && Mathf.Abs(y) != radius)
                        {
                            continue;
                        }

                        Rect shifted = new Rect(
                            footprint.x + x * horizontalStep,
                            footprint.y + y * verticalStep,
                            footprint.width,
                            footprint.height
                        );

                        shifted = ClampRectToScreen(shifted);

                        if (!OverlapsAny(shifted, occupiedRects))
                        {
                            return shifted;
                        }
                    }
                }
            }

            return candidate;
        }

        private bool OverlapsAny(Rect rect, List<Rect> occupiedRects)
        {
            foreach (Rect occupiedRect in occupiedRects)
            {
                if (rect.Overlaps(occupiedRect))
                {
                    return true;
                }
            }

            return false;
        }

        private Rect ClampRectToScreen(Rect rect)
        {
            float margin = 8.0f;
            float maxX = Mathf.Max(margin, Screen.width - rect.width - margin);
            float maxY = Mathf.Max(margin, Screen.height - rect.height - margin);

            return new Rect(
                Mathf.Clamp(rect.x, margin, maxX),
                Mathf.Clamp(rect.y, margin, maxY),
                rect.width,
                rect.height
            );
        }

        private Rect UnionRects(Rect first, Rect second)
        {
            return Rect.MinMaxRect(
                Mathf.Min(first.xMin, second.xMin),
                Mathf.Min(first.yMin, second.yMin),
                Mathf.Max(first.xMax, second.xMax),
                Mathf.Max(first.yMax, second.yMax)
            );
        }

        private Rect ExpandRect(Rect rect, float amount)
        {
            return new Rect(
                rect.x - amount,
                rect.y - amount,
                rect.width + amount * 2.0f,
                rect.height + amount * 2.0f
            );
        }

        private Rect OffsetRect(Rect rect, Vector2 offset)
        {
            return new Rect(
                rect.x + offset.x,
                rect.y + offset.y,
                rect.width,
                rect.height
            );
        }

        private void DrawOverlayAircraft(OverlayLayoutItem layoutItem)
        {
            AircraftData aircraft = layoutItem.aircraft;
            Rect markerRect = layoutItem.markerRect;
            bool selected = layoutItem.selected;

            Color color = CalculateOverlayColor(aircraft, selected);

            Color previousColor = GUI.color;
            GUI.color = color;

            GUI.DrawTexture(markerRect, GetAircraftPictogramTexture(), ScaleMode.ScaleToFit, true);

            GUI.color = previousColor;

            GUIStyle labelStyle = new GUIStyle(GUI.skin.label);
            labelStyle.alignment = TextAnchor.MiddleCenter;
            labelStyle.normal.textColor = Color.white;
            labelStyle.fontSize = selected ? 18 : 13;
            labelStyle.fontStyle = FontStyle.Bold;

            GUI.Label(layoutItem.labelRect, aircraft.DisplayCallsign + "\n" + aircraft.DisplayDistance, labelStyle);

            if (!selected)
            {
                return;
            }

            GUIStyle detailStyle = new GUIStyle(GUI.skin.box);
            detailStyle.alignment = TextAnchor.MiddleCenter;
            detailStyle.normal.textColor = Color.white;
            detailStyle.fontSize = 14;
            detailStyle.wordWrap = true;

            GUI.Box(layoutItem.detailsRect, aircraft.DisplayDetails, detailStyle);
        }

        private float CalculateDistanceT(AircraftData aircraft)
        {
            if (aircraft == null)
            {
                return 1.0f;
            }

            return Mathf.Clamp01((float)(aircraft.distanceKm / Mathf.Max(1.0f, (float)radiusKm)));
        }

        private Color CalculateOverlayColor(AircraftData aircraft, bool selected)
        {
            if (selected)
            {
                return overlaySelectedColor;
            }

            float t = CalculateDistanceT(aircraft);
            if (t < 0.5f)
            {
                return Color.Lerp(overlayNearColor, overlayMidColor, t * 2.0f);
            }

            return Color.Lerp(overlayMidColor, overlayFarColor, (t - 0.5f) * 2.0f);
        }

        private Texture2D GetAircraftPictogramTexture()
        {
            if (aircraftPictogramTexture != null)
            {
                return aircraftPictogramTexture;
            }

            aircraftPictogramTexture = CreateAircraftPictogramTexture();
            return aircraftPictogramTexture;
        }

        private Texture2D CreateAircraftPictogramTexture()
        {
            const int size = 96;
            Texture2D texture = new Texture2D(size, size, TextureFormat.RGBA32, false);
            texture.filterMode = FilterMode.Bilinear;
            texture.wrapMode = TextureWrapMode.Clamp;

            Color[] pixels = new Color[size * size];
            for (int i = 0; i < pixels.Length; i++)
            {
                pixels[i] = Color.clear;
            }

            texture.SetPixels(pixels);

            Color fill = Color.white;
            DrawFilledPolygon(texture, new[]
            {
                new Vector2(37, 54),
                new Vector2(4, 34),
                new Vector2(7, 26),
                new Vector2(43, 38),
                new Vector2(53, 38),
                new Vector2(89, 26),
                new Vector2(92, 34),
                new Vector2(59, 54)
            }, fill);

            DrawFilledPolygon(texture, new[]
            {
                new Vector2(48, 93),
                new Vector2(58, 74),
                new Vector2(55, 22),
                new Vector2(48, 12),
                new Vector2(41, 22),
                new Vector2(38, 74)
            }, fill);

            DrawFilledPolygon(texture, new[]
            {
                new Vector2(42, 24),
                new Vector2(19, 12),
                new Vector2(22, 5),
                new Vector2(46, 17),
                new Vector2(50, 17),
                new Vector2(74, 5),
                new Vector2(77, 12),
                new Vector2(54, 24)
            }, fill);

            DrawFilledPolygon(texture, new[]
            {
                new Vector2(45, 21),
                new Vector2(48, 6),
                new Vector2(51, 21)
            }, fill);

            DrawFilledCircle(texture, 28, 32, 4, fill);
            DrawFilledCircle(texture, 37, 36, 4, fill);
            DrawFilledCircle(texture, 59, 36, 4, fill);
            DrawFilledCircle(texture, 68, 32, 4, fill);

            texture.Apply();
            return texture;
        }

        private void DrawFilledPolygon(Texture2D texture, Vector2[] points, Color color)
        {
            if (points == null || points.Length < 3)
            {
                return;
            }

            int minX = texture.width;
            int minY = texture.height;
            int maxX = 0;
            int maxY = 0;

            foreach (Vector2 point in points)
            {
                minX = Mathf.Min(minX, Mathf.FloorToInt(point.x));
                minY = Mathf.Min(minY, Mathf.FloorToInt(point.y));
                maxX = Mathf.Max(maxX, Mathf.CeilToInt(point.x));
                maxY = Mathf.Max(maxY, Mathf.CeilToInt(point.y));
            }

            minX = Mathf.Clamp(minX, 0, texture.width - 1);
            maxX = Mathf.Clamp(maxX, 0, texture.width - 1);
            minY = Mathf.Clamp(minY, 0, texture.height - 1);
            maxY = Mathf.Clamp(maxY, 0, texture.height - 1);

            for (int y = minY; y <= maxY; y++)
            {
                for (int x = minX; x <= maxX; x++)
                {
                    if (PointInPolygon(new Vector2(x + 0.5f, y + 0.5f), points))
                    {
                        texture.SetPixel(x, y, color);
                    }
                }
            }
        }

        private bool PointInPolygon(Vector2 point, Vector2[] polygon)
        {
            bool inside = false;
            int previous = polygon.Length - 1;

            for (int current = 0; current < polygon.Length; current++)
            {
                Vector2 currentPoint = polygon[current];
                Vector2 previousPoint = polygon[previous];

                bool crosses = currentPoint.y > point.y != previousPoint.y > point.y;
                if (crosses)
                {
                    float xAtY = (previousPoint.x - currentPoint.x) * (point.y - currentPoint.y)
                                 / (previousPoint.y - currentPoint.y)
                                 + currentPoint.x;

                    if (point.x < xAtY)
                    {
                        inside = !inside;
                    }
                }

                previous = current;
            }

            return inside;
        }

        private void DrawFilledCircle(Texture2D texture, int centerX, int centerY, int radius, Color color)
        {
            int radiusSquared = radius * radius;

            for (int y = centerY - radius; y <= centerY + radius; y++)
            {
                for (int x = centerX - radius; x <= centerX + radius; x++)
                {
                    if (x < 0 || x >= texture.width || y < 0 || y >= texture.height)
                    {
                        continue;
                    }

                    int dx = x - centerX;
                    int dy = y - centerY;
                    if (dx * dx + dy * dy <= radiusSquared)
                    {
                        texture.SetPixel(x, y, color);
                    }
                }
            }
        }

        private AircraftMarker CreateMarker()
        {
            GameObject markerObject = markerPrefab != null
                ? Instantiate(markerPrefab, markerRoot)
                : CreateDefaultMarker();

            markerObject.transform.SetParent(markerRoot, false);

            AircraftMarker marker = markerObject.GetComponent<AircraftMarker>();
            if (marker == null)
            {
                marker = markerObject.AddComponent<AircraftMarker>();
            }

            marker.showWorldLabel = !showScreenOverlay;
            marker.gameObject.SetActive(!showScreenOverlay || showWorldMarkersWithOverlay);
            return marker;
        }

        private Camera ResolveRuntimeCamera()
        {
            if (runtimeCamera != null)
            {
                return runtimeCamera;
            }

            runtimeCamera = Camera.main;
            if (runtimeCamera != null)
            {
                return runtimeCamera;
            }

            runtimeCamera = FindObjectOfType<Camera>();
            if (runtimeCamera != null)
            {
                return runtimeCamera;
            }

            GameObject cameraObject = new GameObject("Aviation Debug Camera");
            cameraObject.tag = "MainCamera";
            cameraObject.transform.position = Vector3.zero;
            cameraObject.transform.rotation = Quaternion.identity;

            runtimeCamera = cameraObject.AddComponent<Camera>();
            runtimeCamera.clearFlags = CameraClearFlags.SolidColor;
            runtimeCamera.backgroundColor = new Color(0.08f, 0.09f, 0.11f);
            runtimeCamera.nearClipPlane = 0.01f;
            runtimeCamera.farClipPlane = 100.0f;

            return runtimeCamera;
        }

        private GameObject CreateDefaultMarker()
        {
            GameObject root = new GameObject("Aircraft Marker");

            GameObject icon = CreateAirplaneIcon();
            icon.transform.SetParent(root.transform, false);

            GameObject labelObject = new GameObject("Label");
            labelObject.transform.SetParent(root.transform, false);
            labelObject.transform.localPosition = new Vector3(0.0f, 0.38f, 0.0f);

            TextMesh text = labelObject.AddComponent<TextMesh>();
            text.anchor = TextAnchor.MiddleCenter;
            text.alignment = TextAlignment.Center;
            text.characterSize = 0.035f;
            text.fontSize = 36;
            text.color = Color.white;
            labelObject.SetActive(false);

            BoxCollider collider = root.AddComponent<BoxCollider>();
            collider.center = new Vector3(0.0f, 0.1f, 0.0f);
            collider.size = new Vector3(0.75f, 0.9f, 0.75f);

            AircraftMarker marker = root.AddComponent<AircraftMarker>();
            marker.label = text;
            marker.bodyRenderers = icon.GetComponentsInChildren<Renderer>();

            return root;
        }

        private GameObject CreateAirplaneIcon()
        {
            GameObject icon = new GameObject("Airplane Icon");

            Shader shader = Shader.Find("Universal Render Pipeline/Lit");
            if (shader == null)
            {
                shader = Shader.Find("Standard");
            }

            Material material = new Material(shader);
            material.color = new Color(0.0f, 0.75f, 1.0f);

            CreateIconPart(icon.transform, "Fuselage", new Vector3(0.06f, 0.34f, 0.04f), new Vector3(0.0f, 0.0f, 0.0f), material);
            CreateIconPart(icon.transform, "Wings", new Vector3(0.44f, 0.06f, 0.04f), new Vector3(0.0f, 0.035f, 0.0f), material);
            CreateIconPart(icon.transform, "Tail", new Vector3(0.20f, 0.05f, 0.04f), new Vector3(0.0f, -0.15f, 0.0f), material);

            return icon;
        }

        private void CreateIconPart(Transform parent, string name, Vector3 scale, Vector3 localPosition, Material material)
        {
            GameObject part = GameObject.CreatePrimitive(PrimitiveType.Cube);
            part.name = name;
            part.transform.SetParent(parent, false);
            part.transform.localScale = scale;
            part.transform.localPosition = localPosition;

            Renderer renderer = part.GetComponent<Renderer>();
            if (renderer != null)
            {
                renderer.material = material;
            }

            Collider collider = part.GetComponent<Collider>();
            if (collider != null)
            {
                Destroy(collider);
            }
        }

        private void HideMobileArTemplateUi()
        {
            string[] templateObjectsToHide =
            {
                "UI",
                "Coaching UI",
                "Prompt Tap to Place",
                "Greeting Prompt",
                "Object Menu",
                "Options Modal",
                "Debug Menu Toggle",
                "Debug Plane Toggle",
                "Remove Objects Button"
            };

            GameObject[] allObjects = Resources.FindObjectsOfTypeAll<GameObject>();

            foreach (GameObject item in allObjects)
            {
                if (!item.scene.IsValid())
                {
                    continue;
                }

                foreach (string objectName in templateObjectsToHide)
                {
                    if (item.name == objectName)
                    {
                        item.SetActive(false);
                        break;
                    }
                }
            }
        }
    }
}
