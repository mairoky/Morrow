# Morrow Developer Guide

This guide documents the architecture, subsystems, design rules, extension workflows, testing strategy, and release preparation for **Morrow** (`applicationId = com.aistudio.wakequest.qmvxrk`, `namespace = com.example`).

---

## Table of Contents

1. [Architecture Overview](#1-architecture-overview)
2. [Module & File Map](#2-module--file-map)
3. [Native Alarm Engine & Audio Pipeline](#3-native-alarm-engine--audio-pipeline)
4. [Data Layer & Room Schema (v3)](#4-data-layer--room-schema-v3)
5. [Mission Framework & Extension Guide](#5-mission-framework--extension-guide)
6. [Camera & On-Device Vision Missions](#6-camera--on-device-vision-missions)
7. [UI Architecture, Theme & Responsiveness](#7-ui-architecture-theme--responsiveness)
8. [Diagnostics, Crash Logging & OEM Reliability](#8-diagnostics-crash-logging--oem-reliability)
9. [Testing Strategy (JUnit & Robolectric)](#9-testing-strategy-junit--robolectric)
10. [Build, Signing & Release Checklist](#10-build-signing--release-checklist)

---

## 1. Architecture Overview

Morrow follows an **offline-first Single-Activity MVVM** architecture with unidirectional data flow:

```text
┌────────────────────────────────────────────────────────────────────┐
│                        Jetpack Compose UI                          │
│  MainActivity (4-tab adaptive shell) + AlarmRingActivity (lock UI) │
└───────────────────────────────┬────────────────────────────────────┘
                                │ collects StateFlow<MorrowUiState>
                                ▼
┌────────────────────────────────────────────────────────────────────┐
│                          MorrowViewModel                           │
│  Combines Room Flows, computes streak strip, next wakeup, combos,  │
│  recommendations, and delegates alarm scheduling & mutations       │
└───────────────┬───────────────────────────────────┬────────────────┘
                │                                   │
                ▼                                   ▼
┌──────────────────────────────┐    ┌────────────────────────────────┐
│       MorrowRepository       │    │         AlarmScheduler         │
│  Room DAOs, seeding, streaks,│    │  AlarmManager.setAlarmClock,   │
│  XP/badges, goal calculation │    │  snooze, skip-next, reschedule │
└──────────────┬───────────────┘    └───────────────┬────────────────┘
               │                                    │ fires PendingIntent
               ▼                                    ▼
┌──────────────────────────────┐    ┌────────────────────────────────┐
│   MorrowDatabase (Room v3)   │    │  AlarmReceiver / BootReceiver  │
│      morrow_local.db         │    │  -> AlarmForegroundService     │
└──────────────────────────────┘    │  -> DigitalAlarmTonePlayer     │
                                    │  -> AlarmRingActivity          │
                                    └────────────────────────────────┘
```

### Design Principles
- **Offline-first & zero backend dependency**: Every feature (alarms, 13 missions, audio tones, photo matching, crash reports) works with zero network connectivity.
- **Reactive Room Flows**: UI state is driven by Room `Flow` queries combined in `MorrowViewModel` using `combine(...)` and exposed as `StateFlow<MorrowUiState>` collected via `collectAsStateWithLifecycle()`.
- **Simple manual DI**: `MorrowDatabase.getInstance(context)` and `MorrowRepository` are wired directly in `MorrowViewModel` and broadcast/service entry points—no heavy DI framework overhead.

---

## 2. Module & File Map

All Kotlin code lives under `app/src/main/java/com/example/`:

| Package | File | Responsibility |
| :--- | :--- | :--- |
| Root | `MorrowApplication.kt` | Installs `LocalCrashReporter` uncaught exception handler on process start. |
| Root | `MainActivity.kt` | Edge-to-edge host, onboarding gate, 4-tab adaptive shell (`NavigationBar` / `NavigationRail`), full-screen `CurvedAlarmComposerOverlay`, and practice `MissionRunnerScreen`. |
| `alarm/` | `AlarmScheduler.kt` | Computes next trigger timestamps (one-time, recurring bitmask, `skipUntilMillis`, holiday pause) and schedules exact alarms via `AlarmManager.setAlarmClock`. |
| `alarm/` | `AlarmReceiver.kt` | Handles scheduled alarm broadcasts, acquires short handoff WakeLock, and launches `AlarmForegroundService`. |
| `alarm/` | `BootReceiver.kt` | Re-schedules enabled alarms and logs diagnostic events after `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, and exact-alarm permission changes. |
| `alarm/` | `AlarmForegroundService.kt` | `mediaPlayback` foreground service; posts high-priority full-screen notification, plays `DigitalAlarmTonePlayer` (with system ringtone fallback), runs vibration, supports `ACTION_SOFTEN` volume ducking, and auto-stops cleanly. |
| `alarm/` | `DigitalAlarmTonePlayer.kt` | Pure offline 16-bit mono 44.1 kHz `AudioTrack` PCM synthesizer for `DIGITAL_BEEP`, `MORNING_CHIME`, `GENTLE_FADE`, and `ENERGIZE` (looping alarm playback + 1.6 s preview). |
| `alarm/` | `AlarmWakeLockManager.kt` | Manages `PARTIAL_WAKE_LOCK` lifecycle safely with timeout protection. |
| `alarm/` | `AlarmRingActivity.kt` | Lock-screen full-screen ringing activity (`showWhenLocked`, `turnScreenOn`); displays Sunrise Horizon UI, Snooze button, and embeds `MissionRunnerScreen` until dismissal. |
| `data/` | `MorrowDatabase.kt` | Room database (`morrow_local.db`, version `3`) with explicit `MIGRATION_1_2` and `MIGRATION_2_3`. |
| `data/` | `MorrowEntities.kt` | 8 Room `@Entity` tables (`user_profile`, `alarms`, `routine_items`, `mission_attempts`, `achievements`, `morning_goals`, `mission_targets`, `diagnostic_events`). |
| `data/` | `MorrowDao.kt` | 8 DAO interfaces exposing `Flow` queries and `suspend` write operations. |
| `data/` | `MorrowRepository.kt` | Seeding defaults, CRUD, `CalendarStreakDay` Sunday–Saturday streak builder, XP/level/achievement updates, and diagnostic event ingestion. |
| `diagnostics/` | `LocalCrashReporter.kt` | Captures uncaught exceptions to `SharedPreferences` before delegating to the default handler, drains crashes into Room on next launch, and formats shareable Markdown/text beta reliability reports. |
| `diagnostics/` | `OemReliabilityInspector.kt` | Checks runtime alarm health (exact alarms, notifications, full-screen intent, battery optimization, camera) and returns manufacturer-specific instructions. |
| `missions/` | `MissionRunnerScreen.kt` | Orchestrates single missions and multi-step `MissionCombo` flows, live timer, mission audio softening, emergency dismissal hold-to-confirm, and victory summary. |
| `missions/` | `BrainAndLearningMissions.kt` | Quick Math, Memory Grid, Sequence Tap, Word Unscrambler, Pattern Matrix, Vocabulary Match, and Morning Trivia composables. |
| `missions/` | `BodyMindFunMissions.kt` | Walk Steps (accelerometer/step fallback), Shake Device (accelerometer), Guided Breathing (animated inhale/hold/exhale), and Color Match (Stroop test) composables. |
| `missions/` | `CameraMissions.kt` | Live CameraX preview + ML Kit `BarcodeScanning` (`QR_SCAN`) and real-time `PhotoSpotMatcher` verification (`PHOTO_MATCH`) with accessible alternatives. |
| `missions/` | `CameraTargetSetupSheet.kt` | Bottom sheet to scan and register a home QR/barcode target or capture/pick a reference Photo Spot (using CameraX or zero-permission Android Photo Picker). |
| `missions/` | `PhotoSpotMatcher.kt` | On-device 8×8 luminance + normalized RGB chroma perceptual fingerprinting and similarity scoring (`0f..1f`), plus dark/blank frame detection. |
| `missions/` | `MissionContentBank.kt` | Curated offline content pools (word puzzles, vocabulary pairs, trivia questions, high-contrast color-match swatches). |
| `model/` | `MorrowModels.kt` | Enums (`MissionType`, `MissionCategory`, `MissionDifficulty`, `WakeAudioMode`, `MorningIdentity`), `MissionCombo`, `MorningGoalCalculator`, time/relative-day formatters, and XP/level math. |
| `model/` | `MissionRecommendationEngine.kt` | Deterministic rules engine recommending a mission + difficulty based on recent snooze frequency, emergency dismissals, registered camera targets, morning goals, and identity. |
| `ui/` | `MorrowViewModel.kt` | Main ViewModel owning `MorrowUiState`, audio preview player lifecycle, alarm/routine/goal mutations, and diagnostics actions. |
| `ui/` | `AlarmsScreen.kt` | Alarm-first Home hub: Sunrise Buddy header, 7-day streak strip, Next Wakeup hero card (`GAME` & `SOUND` tiles), Test Ring / Skip Next / Holiday Pause, alarm list cards, and floating `+` FAB. |
| `ui/` | `MissionsScreen.kt` | Filterable catalog of all 13 missions, 5 combos, smart recommendation banner, camera target setup, and instant Practice launch. |
| `ui/` | `RoutineHubScreen.kt` | Unified 2-segment Routine tab (`Today`: priority, Morning Goals, Morning Checklist; `Streaks & Badges`: embeds `ProgressScreen`). |
| `ui/` | `ProgressScreen.kt` | XP level card, wake-up consistency metrics, recent mission history, and achievement badges. |
| `ui/` | `ProfileScreen.kt` | Settings hub: Morning Identity, Appearance (System/Light/Dark), Accessibility (Reduced Motion, High Contrast, Accessible Alternatives), Permission Health, and Beta Diagnostics launcher. |
| `ui/` | `OnboardingScreen.kt` | First-run welcome, Morning Identity selector, preferred wake time, and alarm permission readiness. |
| `ui/` | `BetaDiagnosticsSheet.kt` | Modal sheet displaying live permission health checks, OEM battery guide, recent crash/recovery timeline, and Share Report action. |
| `ui/components/` | `PlayfulAlarmVisuals.kt` | Custom Compose `Canvas` artwork: `MorrowSunriseBuddy`, `StreakFlameBadge`, `WeeklySunriseStreakStrip`, `MissionTileArtwork`, `SoundBellArtwork`, `PlayfulAlarmSwitch`. |
| `ui/components/` | `CurvedDualWheelPicker.kt` | Opposing curved parabolic hour/minute drag wheel picker with `CurvedWheelMath`, snapping, haptic ticks, Morning Gold diamond focus marker, and AM/PM pill. |
| `ui/components/` | `AlarmComposerOverlay.kt` | Full-screen alarm composer with `CurvedDualWheelTimePicker`, keyboard `TimeInput` toggle, `QuickMissionPickerSheet`, `QuickSoundPickerSheet` (with live sound preview), and `AlarmScheduleOptionsSheet`. |
| `ui/theme/` | `Color.kt`, `Type.kt`, `Theme.kt` | Botanical Sage M3 color schemes (Light, Dark, High-Contrast), identity accents, bundled fonts (`Plus Jakarta Sans`, `Outfit`, `Newsreader`), and tabular numeral clock text styles. |

---

## 3. Native Alarm Engine & Audio Pipeline

### Lifecycle Flow
1. **Scheduling (`AlarmScheduler.scheduleAlarm`)**
   - Skips disabled alarms or when `holidayPauseEnabled == true`.
   - Computes next trigger epoch using `computeNextTriggerMillis(alarm, nowMillis)`:
     - Evaluates one-time (`repeatDaysMask == 0`) or 7-bit weekday bitmask (`Mon = 1 shl 0` … `Sun = 1 shl 6`).
     - Respects `alarm.skipUntilMillis` so "Skip Next" jumps past the immediate occurrence without turning off recurring schedules.
   - Calls `AlarmManager.setAlarmClock(AlarmClockInfo(triggerAt, showIntent), pendingIntent)` for Doze immunity and lock-screen clock indicator integration. Falls back gracefully if exact-alarm permission is restricted on API 31+.
2. **Trigger & Handoff (`AlarmReceiver`)**
   - Acquires a short `AlarmWakeLockManager` partial WakeLock.
   - Starts `AlarmForegroundService` via `ContextCompat.startForegroundService(...)` with alarm metadata extras (ID, label, mission, combo, difficulty, audio mode, snooze settings, snooze count).
3. **Foreground Playback & Lock-Screen UI (`AlarmForegroundService`)**
   - Posts an `IMPORTANCE_HIGH` alarm notification (`CATEGORY_ALARM`) with a `fullScreenIntent` targeting `AlarmRingActivity`.
   - Starts `DigitalAlarmTonePlayer.startAlarm(audioMode)` on `AudioAttributes.USAGE_ALARM` (ramping gently when `WakeAudioMode.GENTLE_FADE` is selected). If `AudioTrack` initialization fails on an unusual device, falls back automatically to the default system `RingtoneManager` alarm ringtone.
   - Triggers repeating haptic vibration if `vibrate == true`.
   - Supports `ACTION_SOFTEN` (ducks audio volume when the user begins an active mission) and `ACTION_STOP` (cleans up audio, vibration, WakeLock, and notification).
4. **Ringing & Dismissal (`AlarmRingActivity`)**
   - Configured with `showWhenLocked="true"`, `turnScreenOn="true"`, `launchMode="singleTask"`, and `excludeFromRecents="true"`.
   - Reads the user's `UserProfileEntity` from Room so `MorrowTheme` matches Light/Dark, High-Contrast, and Morning Identity accent preferences even when launched directly from the lock screen.
   - Offers **Snooze** (if `snoozeCount < maxSnoozes`, calling `AlarmScheduler.scheduleSnooze(...)`) and **Start Mission** (sending `ACTION_SOFTEN` and launching `MissionRunnerScreen`).
   - On mission completion (or hold-to-confirm Emergency Dismiss), logs a `MissionAttemptEntity`, updates streak/XP/achievements, re-schedules recurring alarms (or disables one-time alarms), stops `AlarmForegroundService`, and finishes the activity.
5. **Recovery (`BootReceiver`)**
   - Listens to `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, and `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`.
   - Calls `goAsync()`, reads enabled alarms + holiday-pause status from `MorrowDatabase`, re-schedules valid alarms, and records a `DiagnosticEventEntity` (`BOOT_RESCHEDULE` or `PERMISSION_*`).

### Digital Alarm Tones (`DigitalAlarmTonePlayer`)
All 4 modes in `WakeAudioMode` are synthesized in pure Kotlin to 16-bit PCM (`44100 Hz`, mono, `AudioTrack.MODE_STATIC` looping or one-shot preview):
- `DIGITAL_BEEP`: Crisp retro dual-pulse beep (`880 Hz` / `1046.5 Hz`) with subtle harmonics.
- `MORNING_CHIME`: Warm pentatonic bell arpeggio with exponential decay.
- `GENTLE_FADE`: Soft harmonic chord pad with smooth fade-in ramp.
- `ENERGIZE`: Upbeat rhythmic synth pulse sequence for heavy sleepers.

Always call `DigitalAlarmTonePlayer.stopPreview()` in `onCleared()` or composable `DisposableEffect` when previewing audio in UI sheets.

---

## 4. Data Layer & Room Schema (v3)

Database file: `morrow_local.db` (`MorrowDatabase`, `version = 3`).

### Tables
1. `user_profile` (`UserProfileEntity`, singleton `id = 1`): Onboarding flag, `identityName`, preferred wake time, XP, current/best streak, daily priority (`todayIntention` + `todayIntentionDate`), `darkModePreference` (`0=System`, `1=Light`, `2=Dark`), `holidayPauseEnabled`, and accessibility flags (`reducedMotionEnabled`, `highContrastEnabled`, `accessibleAlternativesEnabled`).
2. `alarms` (`AlarmEntity`): Time (`hour`, `minute`), `label`, `enabled`, `repeatDaysMask`, `missionTypeName`, optional `comboId`, `difficultyName`, `audioModeName`, snooze config, `vibrate`, `skipUntilMillis`.
3. `routine_items` (`RoutineItemEntity`): Checklist items tagged by identity with `completedDate` (`YYYY-MM-DD`) and `sortOrder`.
4. `mission_attempts` (`MissionAttemptEntity`): Completed alarm/practice missions with timestamps, `durationSeconds`, `snoozeCount`, `usedEmergencyDismiss`, `isPractice`, `xpEarned`, and `dateKey`.
5. `achievements` (`AchievementEntity`): Unlockable badges with `targetCount`, `currentProgress`, and `unlockedAt`.
6. `morning_goals` (`MorningGoalEntity`): Weekly habits with `targetDaysPerWeek`, comma-separated `completedDatesCsv`, and current/best streaks.
7. `mission_targets` (`MissionTargetEntity`): Keyed by `targetType` (`QR_BARCODE` or `PHOTO_SPOT`) storing label, barcode string, saved local photo path, and `photoFingerprint` CSV.
8. `diagnostic_events` (`DiagnosticEventEntity`): Structured local telemetry (`CRASH`, `BOOT_RESCHEDULE`, `PERMISSION_REVOKED`, `PERMISSION_RESTORED`, `ALARM_TRIGGERED`, `SNOOZE_RESET`).

### Schema Migration Rules
When bumping `MorrowDatabase` beyond version `3`:
1. Increment `version` in `@Database(...)`.
2. Add an explicit `MIGRATION_3_4` `Migration` object in `MorrowDatabase.companion` and register it in `.addMigrations(...)`.
3. Never break existing column defaults—add `NOT NULL DEFAULT ...` on new columns so existing beta testers retain their alarms, goals, and streaks.

---

## 5. Mission Framework & Extension Guide

All 13 missions are enumerated in `MissionType` (`model/MorrowModels.kt`) and grouped into 5 `MissionCategory` buckets (`BRAIN_ACTIVATION`, `BODY_ACTIVATION`, `LEARNING`, `MINDFULNESS`, `FUN_ARCADE`). Multi-step sequences are defined in `MissionCombo.presets`.

### How to Add a New Mission
1. **Register Enum (`model/MorrowModels.kt`)**: Add a new entry to `MissionType` with title, subtitle, category, estimated seconds, base XP, and icon/artwork metadata.
2. **Add Artwork (`ui/components/PlayfulAlarmVisuals.kt`)**: Add a visual branch inside `MissionTileArtwork` so the mission renders cleanly on the Next Wakeup hero card and quick picker.
3. **Implement Composable (`missions/`)**:
   - Create a Composable accepting `difficulty: MissionDifficulty`, `reducedMotion: Boolean`, `accessibleMode: Boolean`, and `onComplete: () -> Unit`.
   - Keep touch targets `>= 48.dp`, include `contentDescription` on interactive icons, and add `Modifier.testTag(...)` on primary actions.
   - Wrap content with scrollable / `widthIn(max = 600.dp)` constraints so it works in landscape and on tablets.
4. **Wire into Runner (`missions/MissionRunnerScreen.kt`)**: Add the new `MissionType` branch inside the mission dispatch `when` block.
5. **Add Content & Tests**: Put static puzzle data in `MissionContentBank.kt` and add deterministic logic tests in `MorrowFeatureRobolectricTest.kt`.

---

## 6. Camera & On-Device Vision Missions

Morrow supports two physical get-out-of-bed camera missions with zero cloud calls:

- **QR / Barcode Scan (`MissionType.QR_SCAN`)**:
  - Uses CameraX `ImageAnalysis` + on-device Google ML Kit `BarcodeScanning.getClient()`.
  - If the user saved a specific `MissionTargetEntity.TYPE_QR_BARCODE`, `PhotoSpotMatcher.matchesBarcode(expected, scanned)` enforces an exact match (trimmed, case-sensitive). If none is registered, any valid scanned barcode/QR unlocks the alarm.
- **Photo Spot Match (`MissionType.PHOTO_MATCH`)**:
  - Users register a reference spot (e.g., bathroom sink or coffee maker) via CameraX capture or the zero-permission Android Photo Picker (`ActivityResultContracts.PickVisualMedia`).
  - `PhotoSpotMatcher.extractFingerprint(bitmap)` downscales the image to an 8×8 grid and produces a compact CSV fingerprint encoding normalized luminance structure and RGB chroma.
  - `PhotoSpotMatcher.compareFingerprints(ref, live)` computes a weighted structural + chroma similarity score (`0f..1f`) robust to morning lighting brightness shifts, evaluated against difficulty thresholds (`EASY = 0.55f`, `MEDIUM = 0.65f`, `HARD = 0.74f`).
  - `PhotoSpotMatcher.isClearScene(fingerprint)` rejects pitch-black or covered-lens frames.
- **Accessibility & Hardware Fallback**:
  - `AndroidManifest.xml` declares `<uses-feature android:name="android.hardware.camera" android:required="false" />`.
  - If `CAMERA` permission is denied, camera hardware is unavailable, or `accessibleAlternativesEnabled` is on, `CameraMissions.kt` provides an immediate non-camera alternative mission so users are never trapped by a ringing alarm.

---

## 7. UI Architecture, Theme & Responsiveness

### Design System (Botanical Sage)
Defined in `ui/theme/Color.kt`, `Type.kt`, and `Theme.kt`:
- **Palette**: Warm Linen surfaces, Botanical Sage primary, Dawn Terracotta accents, Morning Gold highlights—with full **Light**, **Dark**, and **High-Contrast** (`highContrastEnabled`) `ColorScheme` variants plus per-identity accent overrides (`MINDFUL`, `ENERGIZED`, `ACHIEVER`, `CURIOUS`).
- **Typography**: Bundled local `.ttf` fonts in `res/font/` (`Plus Jakarta Sans` UI body, `Outfit` display/clock numerals, `Newsreader` editorial accents) with `fontFeatureSettings = "tnum"` on `ClockHeroNumeralStyle`, `ClockRowNumeralStyle`, and `WheelFocusNumeralStyle` so ticking countdowns and wheel digits never jitter horizontally.
- **Never hardcode hex colors inside screens**—reference `MaterialTheme.colorScheme` or exported semantic tokens in `Color.kt`.

### Adaptive Layout Rules
- **Navigation**: `MainActivity` measures available width via `BoxWithConstraints`; widths `>= 600.dp` render a side `NavigationRail`, while compact widths render a 4-tab bottom `NavigationBar` (`Alarms`, `Missions`, `Routine`, `Settings`).
- **Tablet Content Width**: Every tab screen constrains primary content with `Modifier.widthIn(max = 640.dp)` centered horizontally (`AlarmRingActivity` uses `520.dp`, `MissionRunnerScreen` uses `600.dp`).
- **Compact & Landscape Overflow Protection**:
  - `CurvedAlarmComposerOverlay` uses `BoxWithConstraints` to scale wheel height (`168.dp` on compact/landscape heights vs `260.dp` on regular portrait), switches to compact action pills, and enables `verticalScroll`.
  - Interactive cards (`GAME`/`SOUND` tiles in `AlarmsScreen`) use `heightIn(min = ...)` instead of rigid `height(...)`, and metadata rows use `FlowRow` so large system font scales (`1.3x–2.0x`) never clip text.
- **Edge-to-Edge**: `enableEdgeToEdge()` is active in both `MainActivity` and `AlarmRingActivity`, with `WindowInsets.safeDrawing` applied on scaffolds and overlays.
- **Back Navigation**: Full-screen state overlays (`CurvedAlarmComposerOverlay`, practice `MissionRunnerScreen`) register `BackHandler` to close cleanly.

---

## 8. Diagnostics, Crash Logging & OEM Reliability

- **`LocalCrashReporter`**:
  - Installed in `MorrowApplication.onCreate()`.
  - On an uncaught exception, synchronously commits thread name, timestamp, exception message, and stack trace snippet to `SharedPreferences` (`commit()`), then chains to the previous `UncaughtExceptionHandler`.
  - On next launch, `MorrowViewModel` calls `drainPendingCrashes()` and persists entries into Room's `diagnostic_events` table.
  - `formatReliabilityReport(...)` generates a clean plaintext report including app version, device model/API level, permission status, enabled alarm count, OEM tips, and recent events for Android `ACTION_SEND` sharing.
- **`OemReliabilityInspector`**:
  - Evaluates live permissions/capabilities: exact alarms (`canScheduleExactAlarms`), post notifications, full-screen intent (`canUseFullScreenIntent` on API 34+), battery optimization status, and camera permission.
  - Maps `Build.MANUFACTURER` to tailored guides for Samsung, Xiaomi/Redmi/POCO, OnePlus, OPPO/Realme, Vivo, Huawei/Honor, Google Pixel, and generic AOSP devices.

---

## 9. Testing Strategy (JUnit & Robolectric)

Tests run fast on the local JVM using Robolectric (`testOptions.unitTests.isIncludeAndroidResources = true` in `app/build.gradle.kts`)—no emulator or `adb` required.

### Test Suites (`app/src/test/java/com/example/`)
| Test File | Coverage |
| :--- | :--- |
| `AlarmSchedulerRobolectricTest.kt` | Exact alarm scheduling, recurring weekday bitmasks, Skip Next, Holiday Pause, Snooze scheduling, and cancellation. |
| `MorrowFeatureRobolectricTest.kt` | `BootReceiver` reboot & permission-change recovery, `LocalCrashReporter` persistence & report formatting, `OemReliabilityInspector` OEM lookup, `PhotoSpotMatcher` barcode + visual similarity + dark-frame rejection, `MorningGoalCalculator` streaks, `MissionRecommendationEngine` rules, `CurvedWheelMath`, `formatRelativeAlarmDay`, and `MorrowRepository.buildCurrentWeekStreak`. |
| `ExampleRobolectricTest.kt` | Compose UI & Activity startup smoke tests under Robolectric. |
| `ExampleUnitTest.kt` | Core pure-JVM utility checks. |

### Running Tests

```bash
# Run full unit + Robolectric suite
gradle :app:testDebugUnitTest

# Run a single test class
gradle :app:testDebugUnitTest --tests "com.example.MorrowFeatureRobolectricTest"
```

---

## 10. Build, Signing & Release Checklist

### Important Build Configuration Constraints
- **Do NOT remove or edit `signingConfigs` (`release` and `debugConfig`)** in `app/build.gradle.kts`, and **never modify `debug.keystore` or `debug.keystore.base64`**.
- **Do NOT create a `local.properties` file** in the cloud build container (`ANDROID_SDK_ROOT` is managed by the environment).
- **Do NOT change `namespace` (`com.example`) or `applicationId` (`com.aistudio.wakequest.qmvxrk`)** unless intentionally creating a new Play Console app listing.
- Unused optional dependencies (Coil, Retrofit, Firebase, DataStore, etc.) are intentionally commented out in `app/build.gradle.kts` to keep APK size lean and builds fast.

### Release Environment Variables & AdMob Production Switching
For signed release builds (`gradle :app:bundleRelease`), provide:
- `KEYSTORE_PATH` — path to your upload keystore (`.jks`)
- `STORE_PASSWORD` — keystore password
- `KEY_PASSWORD` — key password (alias `upload`)

By default, Morrow builds with **official Google AdMob Test IDs** so testing never triggers invalid traffic. Before publishing to Google Play, override the three AdMob identifiers via Gradle properties (`-P...`) or environment variables without editing Kotlin code:
- `ADMOB_APP_ID` (defaults to `ca-app-pub-3940256099942544~3347511713`)
- `ADMOB_BANNER_UNIT_ID` (defaults to `ca-app-pub-3940256099942544/6300978111`)
- `ADMOB_REWARDED_UNIT_ID` (defaults to `ca-app-pub-3940256099942544/5224354917`)

### Pre-Play Store Release Verification
- [ ] Run `gradle :app:testDebugUnitTest` — verify 100% pass rate (including `MonetizationPolicyRobolectricTest`).
- [ ] Run `gradle :app:assembleDebug` / `bundleRelease` — verify clean compilation.
- [ ] Configure your AdMob **Privacy & Messaging** (GDPR & US State regulations) messages in the AdMob console so Google UMP displays your production consent forms.
- [ ] Publish your `app-ads.txt` file on your developer website and link it in Google Play Console.
- [ ] Complete Play Console **Data Safety** & **Advertising ID (`AD_ID`)** declarations (declaring Google Mobile Ads usage while noting alarm/routine/camera data stays local on-device).
- [ ] Execute physical-device overnight Doze & reboot soak tests on at least Samsung One UI, Xiaomi HyperOS/MIUI, and Google Pixel devices.
- [ ] Verify lock-screen `AlarmRingActivity` wakeups remain 100% ad-free with screen locked, Do Not Disturb active, and dark/high-contrast modes enabled.
