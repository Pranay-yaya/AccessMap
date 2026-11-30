# AccessMap LPU

**AccessMap LPU** is an open-source, accessible campus navigation Android app built for **Lovely Professional University (LPU)** (CSE226).  
Every feature runs on **free, open-source, or built-in Android tools** — **no Google Maps API key, subscription, or billing account required**.

---

## Implemented Features

### 1. Map & Navigation
- **Interactive Campus Map (`osmdroid` 6.1.18)**: Displays all **47 surveyed LPU buildings and junctions** with a toggle between **Satellite Hybrid** and **Vector Street** map views.
- **Live GPS ("You Are Here")**: Built-in `MyLocationNewOverlay` blue dot using Android's `LocationManager` + **"Use My GPS"** snap to the nearest surveyed campus node.
- **Step-Free vs. Shortest Routing**: Dijkstra-based routing engine (`AccessibilityRouter`) supporting **Step-Free Only** and **Shortest** modes with distance, estimated walking time, and colored multi-layer route polylines.
- **Live Routing Compass & Direction**: `RouteCompassCard` (via Android `SensorManager`) shows live phone heading and points toward the next stop with cardinal directions (e.g., *Head Northeast (NE 48°)*) on both the route planner and map screen.
- **Turn-by-Turn, Off-Route Re-Routing & Arrival Alert**: Live `LocationListener` detects arrival (`<= 25m`) and off-route drift (`> 60m`) to automatically re-route from the nearest campus node.
- **Indoor Demo Walk Mode**: Simulates GPS movement along the active route on `MapScreen` with live directional announcements and arrival alerts for classroom/indoor demonstrations.
- **Building Search & Favorites**: Instant local search over all 47 nodes and `SharedPreferences`-persisted favorite destinations (`⭐`).
- **Building Detail Cards**: Displays ramp availability, elevator/stair count, accessibility score, survey notes, favorite toggle, and read-aloud summary.
- **Offline Campus Map Tiles**: One-tap download button on the map using `osmdroid`'s `CacheManager` for offline campus tiles (zoom levels `15–18`).

### 2. SOS Safety & Local Account
- **Emergency SOS SMS (`com.accessmap.app.sos`)**: Big red `SosButton` on Home and Map screens with a 5-second cancelable countdown (`SosDialog`) that sends an SMS with your live GPS coordinates, map link, and nearest LPU building to up to 3 saved contacts via `SmsManager` (with an SMS app fallback).
- **Emergency Contacts Screen**: Save your name and up to 3 emergency phone numbers locally on-device (`EmergencyContactStore`).
- **Local Login / Sign Up (`LoginScreen`)**: Offline-first Sign Up, Log In, and Guest access (`LocalAuthStore`) that automatically syncs your name into SOS alerts.

### 3. Accessibility & Localization
- **Voice Guidance & Multi-Language Support**: Built-in Android `TextToSpeech` (`VoiceGuidanceHelper`) + live UI and voice switching between **English**, **हिन्दी (Hindi)**, and **ਪੰਜਾਬੀ (Punjabi)** (`values-hi`, `values-pa`).
- **Display Modes**: Persisted toggles in **Settings & About** for **Dark Theme**, **High-Contrast Mode**, and **Large Text Mode (`1.22x`)**.
- **Screen Reader & Motor Ergonomics**: TalkBack `contentDescription` labels, `48dp` minimum touch targets, and haptic feedback on key actions.
- **Animation Control**: Settings toggle (**Route Animations**) to enable or disable route overlays and map character animations.

### 4. Hazards & Community
- **Room Database Persistence (`AppDatabase` v2)**: Report hazards (construction, locked gate, broken elevator, blocked path, uneven pavement) with GPS/node location.
- **Photo Attachments**: Attach camera photos saved locally under `filesDir/hazards/`.
- **Hazard-Aware Routing**: Automatically avoids active hazard-blocked nodes when computing routes.
- **Community Verification & Expiry**: Live active hazards feed with photo thumbnails, **"Still There (+1)"** confirmations, **"Resolved ✅"** actions, and **7-day automatic expiry**.

### 5. AI Camera Scanner
- **CameraX 1.4.2 + Real LiteRT 1.0.1 Inference**: `LiteRtPathClassifier` runs `org.tensorflow.lite.Interpreter` on captured camera frames when `accessmap_model.tflite` is placed in `app/src/main/assets/` (classifies `clear_path`, `obstacle`, `ramp`, `stairs`).
- **Confirm & Pin to Map**: **"Confirm & Pin to Map"** saves confirmed detections (`AI_CONFIRMED_STAIRS` / `AI_CONFIRMED_OBSTACLE`) to Room so they appear as markers on the map.
- **Google Colab Training Notebook**: Ready-to-run [colab/train_accessmap_litert.ipynb](colab/train_accessmap_litert.ipynb) for training a custom MobileNetV2 `.tflite` model with campus photos.

### 6. Animations, Tests & Documentation
- **"Starting your route..." Cartoon Overlay**: 2-second pure-Compose `Canvas` walking character animation when routing begins (tap anywhere to skip, screen-reader labeled `"Route starting"`).
- **Animated Map Walker**: Cartoon walker marker smoothly gliding along the active route polyline from start to destination.
- **Unit Tests**: JUnit tests in `AccessibilityRouterTest.kt` verifying step-free vs. shortest routing, hazard detouring, and compass bearing math.
- **Project Report & Slides**: Full report, Mermaid architecture diagram, user manual, and slide outline in [docs/PROJECT_REPORT.md](docs/PROJECT_REPORT.md).

---

## Tech Stack & Project Structure

- **Language & UI**: Kotlin, Jetpack Compose (Material 3), Navigation Compose (`minSdk 26`, `compileSdk 36`, `targetSdk 36`)
- **Maps**: `org.osmdroid:osmdroid-android:6.1.18`
- **Database**: `androidx.room` `2.6.1` (KSP)
- **Camera & AI**: `androidx.camera:*:1.4.2`, `com.google.ai.edge.litert:litert:1.0.1`

```text
├── colab/
│   └── train_accessmap_litert.ipynb    # Free Google Colab LiteRT training notebook
├── docs/
│   └── PROJECT_REPORT.md               # Project report, Mermaid diagram, user manual, slides
└── app/src/
    ├── test/java/com/accessmap/app/
    │   └── AccessibilityRouterTest.kt  # Router & compass unit tests
    └── main/
        ├── assets/
        │   └── edges.csv               # LPU campus walkway connections
        ├── res/
        │   ├── values/strings.xml      # English strings
        │   ├── values-hi/strings.xml   # Hindi strings
        │   └── values-pa/strings.xml   # Punjabi strings
        └── java/com/accessmap/app/
            ├── MainActivity.kt         # Theme, TTS, animated NavHost
            ├── database/HazardDatabase.kt
            ├── repository/AccessMapRepository.kt
            ├── routing/
            │   ├── AccessibilityRouter.kt
            │   ├── CampusData.kt
            │   ├── CampusGraph.kt
            │   ├── CampusLocationHelper.kt
            │   └── DistanceUtils.kt
            ├── sos/
            │   ├── EmergencyContactStore.kt
            │   ├── SosSender.kt
            │   └── SosUi.kt
            ├── map/MapScreen.kt
            └── ui/
                ├── AppAccessibilityState.kt
                ├── BuildingInfoScreen.kt
                ├── CompassWidget.kt
                ├── GpsOriginControl.kt
                ├── HomeScreen.kt
                ├── LiteRtPathClassifier.kt
                ├── LoginScreen.kt
                ├── NavigationScreen.kt
                ├── ReportHazardScreen.kt
                ├── RouteWalkingAnimation.kt
                ├── ScannerScreen.kt
                ├── SettingsAboutScreen.kt
                └── WelcomeScreen.kt
```

---

## Building & Running

1. Open the project in **Android Studio** (or build from CLI using **JDK 21**).
2. Connect an Android device or start an emulator (API 26+).
3. Run unit tests and build the debug APK:
   ```powershell
   .\gradlew.bat testDebugUnitTest assembleDebug
   ```
4. Grant **Location**, **Camera**, and **SMS** permissions when prompted to test live GPS routing, compass heading, AI scanning, and SOS alerts.
