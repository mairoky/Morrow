# Morrow

**Morrow** is a playful, offline-first Android alarm clock and morning routine app built with Kotlin and Jetpack Compose. It pairs reliable native Android alarm scheduling with 13 interactive wake-up missions, synthesized digital alarm tones, a 7-day Sunrise Buddy streak tracker, morning goals, and OEM reliability diagnostics.

---

## Key Features

- **Alarm-First Home Hub**: View your next wake-up countdown, interactive **Game** and **Sound** quick-tiles, 7-day Sunday–Saturday Sunrise Buddy streak tracker, Test Ring preview, Skip Next, and Holiday Pause controls.
- **Curved Dual-Wheel Alarm Composer**: Full-screen opposing curved hour/minute wheel picker with haptic ticks, AM/PM pill toggle, quick Mission/Sound/Schedule sheets, and an accessible Material 3 keyboard `TimeInput` toggle.
- **13 Offline Wake-Up Missions & 5 Combos**:
  - *Brain*: Quick Math, Memory Grid, Sequence Tap, Word Unscrambler, Pattern Matrix
  - *Body & Camera*: Walk Steps, Shake Device, QR/Barcode Scan (ML Kit + CameraX), Photo Spot Match (on-device perceptual scene fingerprint)
  - *Learning*: Vocabulary Match, Morning Trivia
  - *Mind & Fun*: Guided Breathing, Color Match
- **Synthesized Digital Alarm Tones**: Four offline 16-bit PCM `AudioTrack` tones (`Digital Beep`, `Morning Chime`, `Gentle Fade`, `Energize`) with live composer preview and automatic system ringtone fallback.
- **Routine, Goals & Streaks**: Daily priority prompt, weekly Morning Goals with per-goal streaks, Morning Checklist, XP/level progression, unlockable achievements, and adaptive mission recommendations.
- **Private Beta Reliability Toolkit**: Local uncaught-exception crash logger, OEM battery/autostart playbooks (Samsung, Xiaomi, OnePlus, OPPO, Vivo, Huawei, Pixel), and a shareable reliability report.
- **Responsive & Accessible**: Material 3 Botanical Sage theme (Light, Dark, and High-Contrast modes), `NavigationBar` on compact screens, `NavigationRail` on tablets/foldables (`>= 600dp`), edge-to-edge safe insets, Reduced Motion, and Accessible Alternatives for sensor/camera missions.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin (`2.4.21`) |
| **UI** | Jetpack Compose (BOM `2024.09.00`), Material Design 3, Navigation Compose (`2.8.9`) |
| **Architecture** | Single-Activity MVVM (`ViewModel` + `StateFlow` + `MorrowRepository`) |
| **Persistence** | Room (`2.7.0`, KSP `2.3.5`, local SQLite DB `morrow_local.db`, schema v3) |
| **Alarm & Audio** | `AlarmManager.setAlarmClock`, `ForegroundService` (`mediaPlayback`), `AudioTrack` PCM synthesizer, `PowerManager` WakeLock |
| **Camera & Vision** | CameraX (`1.5.0`), ML Kit Barcode Scanning (`17.3.0`), on-device `PhotoSpotMatcher` |
| **Testing** | JUnit 4 (`4.13.2`), Robolectric (`4.16.1`), Kotlin Coroutines Test (`1.10.2`) |
| **Android SDK** | `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1`, AGP `9.1.1`, Java 11 |

---

## Project Structure

```text
.
├── app/
│   ├── build.gradle.kts                 # App module Gradle configuration & dependencies
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml      # Permissions, activities, foreground service, receivers
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt      # Adaptive 4-tab shell & full-screen overlays
│       │   │   ├── MorrowApplication.kt # App entry point & local crash reporter install
│       │   │   ├── alarm/               # Scheduling, foreground service, ringing UI, PCM audio
│       │   │   ├── data/                # Room database, entities, DAOs, repository
│       │   │   ├── diagnostics/         # LocalCrashReporter & OemReliabilityInspector
│       │   │   ├── missions/            # 13 missions, CameraX/ML Kit, PhotoSpotMatcher, content banks
│       │   │   ├── model/               # Domain models, enums, combos, MissionRecommendationEngine
│       │   │   └── ui/                  # Screens, ViewModel, playful components, M3 theme
│       │   └── res/                     # Strings, drawables, adaptive launcher icon, bundled fonts
│       └── test/java/com/example/       # JUnit + Robolectric unit & reliability test suites
├── docs/
│   ├── product-description.md           # Complete product specification
│   └── developer-guide.md               # In-depth architecture, extension & testing guide
├── gradle/libs.versions.toml            # Centralized Gradle Version Catalog
└── settings.gradle.kts                  # Root project configuration ("Morrow")
```

---

## Getting Started

### Prerequisites

- **JDK 11+** (toolchain configured for Java 11 compatibility)
- **Android SDK 36** (Android Studio Narwhal+ or CLI with `ANDROID_SDK_ROOT` configured)
- No external API keys or backend services are required — Morrow runs **100% offline** out of the box.

### Build & Run

```bash
# Build debug APK
gradle :app:assembleDebug

# Run all unit and Robolectric tests (23 tests across 4 test classes)
gradle :app:testDebugUnitTest

# Build release AAB (requires KEYSTORE_PATH, STORE_PASSWORD, KEY_PASSWORD env vars)
gradle :app:bundleRelease
```

*(If running locally outside the cloud container with the Gradle wrapper, you may substitute `./gradlew` for `gradle`.)*

---

## Permissions & Play Policy Compliance

Morrow adheres to least-privilege permissions and Google Play policies:
- **No broad storage permissions** (`READ_EXTERNAL_STORAGE` / `READ_MEDIA_IMAGES` are not declared).
- **No prohibited `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` permission** — OEM battery guidance links users safely to standard system settings.
- **Optional Camera hardware** (`android:required="false"`) with runtime permission request only when setting up or running `QR_SCAN` or `PHOTO_MATCH`, plus accessible fallback missions.
- Exact alarm (`USE_EXACT_ALARM` / `SCHEDULE_EXACT_ALARM`), full-screen lock-screen intent (`USE_FULL_SCREEN_INTENT`), foreground media playback (`FOREGROUND_SERVICE_MEDIA_PLAYBACK`), and notifications (`POST_NOTIFICATIONS`) are strictly scoped to the core alarm clock experience.

---

## Documentation

- **[Developer Guide](docs/developer-guide.md)** — Deep dive into architecture, alarm engine lifecycle, Room schema & migrations, adding missions, design system tokens, responsiveness rules, testing, and release checklist.
- **[Product Description](docs/product-description.md)** — Complete feature breakdown, user journeys, visual system, and product scope.
