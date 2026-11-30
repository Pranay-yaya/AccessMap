# AccessMap LPU — Project Report, Architecture, User Manual & Slides

## 1. Project Report Summary
- **Title**: AccessMap LPU — Barrier-Free Smart Campus Navigation System
- **Course**: CSE226 (Android Application Development)
- **Target Campus**: Lovely Professional University (LPU), Phagwara (47 surveyed blocks, hostels, gates, and walkways)
- **Cost & Licensing**: 100% free, open-source, or built-in Android APIs (zero API keys, subscriptions, or billing).
- **Platform**: Kotlin, Jetpack Compose (Material 3), `minSdk 26`, `compileSdk 36`, `targetSdk 36`.

### Problem Statement
Students and visitors with wheelchairs, crutches, or visual impairments face undocumented stairs, steep slopes, construction barriers, and lack of real-time accessible routing across large university campuses.

### Key Implemented Solutions
1. **Step-Free & Shortest Campus Routing**: Dijkstra-based graph router (`AccessibilityRouter`) over 47 surveyed nodes (`CampusData.kt`) and walkway edges (`edges.csv`), penalizing steep/uneven paths and blocking stairs in Step-Free mode.
2. **Interactive Map & Offline Support**: `osmdroid` 6.1.18 with Satellite Hybrid and Vector Street views, live GPS blue dot (`MyLocationNewOverlay`), nearest-node GPS origin snap, colored multi-layer route polylines, and offline campus tile caching (`CacheManager`, zoom `15–18`).
3. **Live Compass, Off-Route Re-Routing & Indoor Demo Mode**: Real-time `SensorManager` compass (`RouteCompassCard`), automatic off-route re-routing (`> 60m`), arrival alert (`<= 25m`), and an indoor **Demo Walk** simulator for classroom presentations.
4. **Crowdsourced Hazard Reporting**: Room DB v2 persistence with local camera photo attachments, `"Still There (+1)"` / `"Resolved"` confirmations, 7-day automatic expiry, and hazard-aware routing detours.
5. **AI Path & Hazard Scanner**: CameraX `1.4.2` + Google AI Edge LiteRT `1.0.1` (`LiteRtPathClassifier`) with a Google Colab training notebook (`colab/train_accessmap_litert.ipynb`) and one-tap `"Confirm & Pin to Map"`.
6. **Full Accessibility & Localization**: Built-in `TextToSpeech` voice guidance, **English / हिन्दी / ਪੰਜਾਬੀ** UI + voice language switching, Dark/Light/High-Contrast themes, Large Text (`1.22x`), TalkBack labels, `48dp` touch targets, haptic feedback, SOS/Share Location (`Intent.ACTION_SEND`), and toggleable walking route animations.

---

## 2. System Architecture Diagram

```mermaid
flowchart TD
    UI["Jetpack Compose UI\n(Welcome, Home, Navigation, Map, Scanner, Report, Settings)"]
    State["AppSettingsState & VoiceGuidanceHelper\n(SharedPreferences, Themes, TTS, EN/HI/PA)"]
    Repo["AccessMapRepository"]
    Router["AccessibilityRouter\n(Step-Free / Shortest Dijkstra)"]
    Data["CampusData + edges.csv\n(47 Surveyed LPU Nodes)"]
    Room["Room AppDatabase v2\n(HazardEntity, Photo Paths, 7-Day Expiry)"]
    Map["OSMDroid 6.1.18\n(Satellite/Street, MyLocation, CacheManager)"]
    Sensors["Android Built-In Sensors\n(LocationManager GPS + SensorManager Compass)"]
    AI["CameraX 1.4.2 + LiteRT 1.0.1\n(accessmap_model.tflite)"]

    UI --> State
    UI --> Repo
    UI --> Map
    UI --> Sensors
    UI --> AI
    Repo --> Router
    Repo --> Room
    Router --> Data
    AI -->|Confirm & Pin| Room
```

---

## 3. User Manual (Quick Start)
1. **Launch & Onboarding**: Open **AccessMap LPU** to view the Welcome screen and onboarding tips popup. Tap **Explore Campus** to enter the Home screen.
2. **Search & Favorites**: Type any block name (e.g., `CSE`, `Library`, `Block 34`, `Main Gate`) in the search bar, or tap the `⭐` icon on any building card to save favorites.
3. **Plan an Accessible Route**:
   - Select **From** (or tap **Use My GPS** to snap to the nearest surveyed building) and **To**.
   - Choose **Step-Free** or **Shortest**, then tap **View Route on Map**.
   - On the Map screen, view the **Live Compass** (`Head NE ...`), tap **Satellite / Street**, tap **Download** for offline tiles, or tap **▶ Play** for **Demo Walk** indoors.
4. **Report Hazards**: Open **Report Hazard**, pick the hazard type, snap GPS, optionally attach a photo, and submit. Confirm active hazards with **Still There (+1)** or **Resolved**.
5. **AI Scanner**: Open **AI Scanner**, point at a ramp, stairs, or obstacle, tap the camera button, and tap **Confirm & Pin to Map** to warn other users.
6. **Accessibility & SOS**:
   - Tap the **Accessibility** icon (top-right) to switch **English / हिन्दी / ਪੰਜਾਬੀ**, toggle **Voice Guidance**, **Large Text**, **High-Contrast**, **Dark Theme**, or **Route Animations**.
   - Tap the **SOS / Share Location** icon anytime to send your live coordinates and nearest landmark via SMS or WhatsApp.

---

## 4. Presentation Slide Outline (8 Slides)
1. **Title Slide**: AccessMap LPU — Barrier-Free Campus Navigation (CSE226).
2. **Problem & Motivation**: Campus accessibility barriers (stairs, construction, lack of step-free routing) & why zero-API-key open-source tools matter.
3. **System Architecture**: Compose + OSMDroid + Room DB + Dijkstra Router + CameraX/LiteRT + Android Sensors.
4. **Campus Survey & Routing Engine**: 47 LPU nodes, `edges.csv`, Step-Free vs. Shortest cost function, and hazard-aware detouring.
5. **Navigation, Compass & Offline Mode**: Live GPS dot, `RouteCompassCard`, off-route re-routing, arrival alerts, and offline tile caching.
6. **AI Scanner & Crowdsourced Hazards**: CameraX + LiteRT (`accessmap_model.tflite`), Colab training pipeline, photo reports, and 7-day expiry.
7. **Inclusive Design & Safety**: Voice guidance (`TextToSpeech`), English/Hindi/Punjabi support, High-Contrast/Large Text, and SOS Share Location.
8. **Live Demo & Future Scope**: Indoor **Demo Walk** showcase, unit test results, and future real-time community sync.
