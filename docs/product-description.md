# Morrow — Complete Product Description

## 1. Product Overview

**Morrow** is a playful, modern Android alarm clock and morning routine app built to help people wake up on time, stop endless snoozing, and start their mornings with momentum. Instead of pairing a harsh alarm with a passive "Dismiss" button, Morrow combines a reliable exact-alarm engine, a calm and friendly interface, expressive wake-up streaks, playable digital alarm sounds, and 13 offline wake-up missions—ranging from Memory Grid and Mental Math to QR/Barcode scanning and Photo Spot matching.

Morrow is designed around three core principles:

1. **Effortless Daily Control**: Everything needed to check tonight's alarm, switch tomorrow's game or digital sound, or create a new alarm lives immediately on the landing screen.
2. **Playful Motivation Without Clutter**: A soft warm neutral canvas, Morrow's signature Botanical Sage palette, crisp tabular typography, and the custom **Sunrise Buddy** mascot make daily streaks feel friendly and rewarding rather than clinical.
3. **Offline-First Reliability & Privacy**: Every alarm, mission, camera target, morning goal, streak, and diagnostic log stays strictly on the user's Android device in local SQLite storage (Room)—requiring no account, no cloud server, no ads, and no internet connection.

---

## 2. Target Audience

- **Heavy snoozers** who need a brain, movement, or room-escape mission (such as scanning a bathroom barcode or matching a kitchen photo spot) to physically get out of bed.
- **Routine builders** who want a lightweight morning checklist, weekly morning goals, and a clear daily priority right next to their alarm clock.
- **Everyday Android users** looking for a clean, modern bedside alarm experience with dependable lock-screen ringing, transparent permission health checks, and manufacturer-specific battery guidance.

---

## 3. Visual Identity & Design System

- **Color Palette**:
  - *Light Mode*: Warm Linen background (`#F7F5F0`), crisp pure-white elevated cards (`#FFFFFF`), soft Oat inset tiles (`#F2EFE8`), Botanical Sage primary actions and toggles (`#4A6B5D`), Dawn Terracotta secondary highlights (`#C87D55`), and Morning Gold streak accents (`#E09F24` / `#B59449`).
  - *Dark Mode*: Deep Charcoal Pine canvas (`#121614`), Pine Charcoal cards (`#1B211E`), Soft Eucalyptus primary accents (`#8FB9A8`), Warm Peach Glow (`#E5A481`), and Soft Amber Gold (`#D9BC74`).
  - *High-Contrast Mode*: Dedicated accessibility override boosting background/foreground contrast to pure black/white and strengthening outlines across all screens and active alarm views.
- **Typography**:
  - **Plus Jakarta Sans** (Bold / SemiBold with tabular numerals `tnum`) for crisp clock readouts (`7:30 AM`, `01 : 25`), section titles, and UI body text.
  - **Fraunces** for warm editorial display headers.
  - **JetBrains Mono** for countdown pills, XP counters, and diagnostic telemetry.
- **Custom Sunrise Buddy Mascot**:
  - Rendered in crisp scalable Compose vector artwork so it adapts cleanly across Light, Dark, and High-Contrast themes.
  - Appears as the playful header mark beside the Morrow wordmark and populates the 7-day Sunday–Saturday streak strip—waking up with a joyful smile on completed days and resting calmly on upcoming days.
- **Adaptive & Edge-to-Edge Layout**:
  - Full edge-to-edge inset handling (`enableEdgeToEdge()` and `WindowInsets.safeDrawing`).
  - Responsive layout switching automatically from a 4-item bottom `NavigationBar` on phones to a side `NavigationRail` on tablets and foldables (`>= 600dp`), with max-width content columns (`640dp`) and `48dp+` interactive touch targets throughout.

---

## 4. Navigation Structure

Morrow uses a streamlined **4-tab architecture** tailored for fast daily alarm management:

| Tab | Purpose |
| :--- | :--- |
| **Alarms** *(Default Hub)* | Brand header & streak flame badge, 7-day Sunrise Buddy streak strip, Next Wakeup hero card with interactive Game & Sound tiles, All Alarms list, Holiday Pause toggle, and centered floating `+` composer trigger. |
| **Missions** | Smart on-device Mission Recommendation banner, QR/Barcode and Photo Spot setup tiles, difficulty & category filters, 5 multi-step Mission Combos, and all 13 playable wake-up missions. |
| **Routine** | Unified 2-segment hub: **Today** (metrics strip, Today's Priority, weekly Morning Goals, Morning Checklist) and **Streaks & Badges** (level/XP progress, 7-day activity chart, adaptive difficulty tip, 8 badges, recent history). |
| **Settings** | Wake-Up Style selector, Light/Dark/System theme, Accessibility toggles, 4-point Alarm Reliability Health check, Beta Diagnostics & OEM Manufacturer Guide, Help & FAQ, and local privacy overview. |

---

## 5. Complete Feature Inventory

### 5.1 Four-Step Onboarding & Permission Readiness
First-time users complete a focused 4-step setup:
1. **Welcome**: Plain-language introduction highlighting local-only privacy.
2. **Wake-Up Style**: Choose one of four morning styles (**Steady & Grounded**, **Up & Moving**, **Curious Mind**, **Sharp Start**) to pre-configure accent tone, recommended starter missions, and an initial morning checklist.
3. **First Alarm**: Pick a preferred wake-up time, choose a starter mission (or multi-step combo), and schedule the first alarm immediately.
4. **Alarm Reliability Check**: Live system inspection of **Alarm Notifications**, **Exact Alarms**, **Full-Screen Lock Display**, and **Unrestricted Battery** with one-tap Android Settings shortcuts and manufacturer-specific tips that refresh automatically on `ON_RESUME`.

### 5.2 Alarm-First Home Hub (`Alarms` Tab)
- **Header & Streak Flame**: Displays the Morrow Sunrise Buddy mark alongside a clickable golden flame streak counter.
- **7-Day Weekly Sunrise Streak Strip (`S M T W T F S`)**: Connected capsule tray mapping Sunday through Saturday of the current week from real completed mission logs. Completed days lift up with an awake smiling Sunrise Buddy; today is highlighted with a Botanical Sage dot underneath.
- **Next Wakeup Hero Card**:
  - Displays relative day (`Today`, `Tomorrow`, or weekday), live auto-refreshing countdown (`Rings in 11h 4m`), and a large tabular time readout (`7:30 AM`).
  - **Interactive `GAME` Tile**: Shows the active wake-up mission with custom mini-artwork (e.g., tilted golden Memory Grid board). Tapping opens the Quick Mission Picker to switch the mission, adjust difficulty, pick a combo, or launch an instant practice run.
  - **Interactive `SOUND` Tile**: Shows the active alarm sound with sculpted bell artwork. Tapping opens the Quick Sound Picker with live synthesized audio preview.
  - **Quick Controls**: Includes one-tap **Test Ring** (fires the real foreground service and full-screen ringing screen), **Skip Next** (skips only the upcoming occurrence without disabling the repeating schedule), and **Holiday Pause** (pauses all enabled alarms for travel or days off and restores them cleanly on resume).
- **All Alarms List**: Pure-white cards displaying large tabular times, custom spring-animated Botanical Sage toggle switches, compact icon metadata (`Once / Weekdays`, active mission, digital sound), and `Undo Skip` when an occurrence is skipped.
- **Centered Floating `+` Action Button**: Opens the full-screen Curved Dual-Wheel Alarm Composer.

### 5.3 Curved Dual-Wheel Alarm Composer
- **Opposing Curved Drag Wheels**: Hours (`01–12`) curve along a left parabolic arc and minutes (`00–59`) curve along a mirrored right arc, converging on the bold center focal readout crowned by a Morning Gold rounded diamond indicator.
- **Tactile Feedback & Accessibility**: Supports vertical drag with smooth spring snapping, progressive scale/opacity falloff, per-tick haptic feedback, tap-to-jump on visible numbers, an `AM` / `PM` pill toggle, and a top-right **Keyboard Input (`TimeInput`)** toggle for TalkBack or direct numeric entry.
- **Iconic Quick-Action Dock**:
  - *Top*: Tall Botanical Sage pill dismiss (`^`) and Delete action (when editing).
  - *Middle Pill*: Compact **Alarm Options** pill (`Weekdays · 5m snooze · Morning Alarm`) opening a drawer for Label, Repeat days (`M T W T F S S` + `Weekdays` / `Every day` / `Once` presets), Snooze duration (`Off`, `5m`, `10m`, `15m`), Max Snoozes (`1x`, `2x`, `3x`, `5x`), and Vibrate.
  - *Bottom 3-Button Dock*: Left circular white **Game** button, center tall Botanical Sage **`+ Add` / `Save`** pill, and right circular white **Sound** button.

### 5.4 On-Device Digital & Chime Alarm Audio Engine
Morrow includes a pure offline 16-bit PCM tone synthesizer (`DigitalAlarmTonePlayer`) powering both live sound previews in the Sound Picker and ringing playback in `AlarmForegroundService` (with automatic fallback to the Android system alarm ringtone if `AudioTrack` is unavailable):
- **Digital Beep**: Crisp triple-pulse bedside digital alarm tone.
- **Sunrise Chime**: Warm pentatonic bell arpeggio (`C5 -> E5 -> G5 -> C6`).
- **Gentle Fade**: Soft harmonic sunrise pad that ramps volume gradually over 25 seconds.
- **Pulse Wake**: Bright upbeat rhythmic synth pulses for heavy sleepers.

### 5.5 Reliable Android Alarm Engine & Lock-Screen Ringing
- **Exact Alarm Scheduling**: Uses `AlarmManager.setAlarmClock(...)` on supported API levels with Android 14+ `USE_EXACT_ALARM` / `canScheduleExactAlarms()` inspection and automatic inexact-alarm fallback so alarms never crash if permissions are revoked.
- **Dedicated Snooze Channel & WakeLock Handoff**: `AlarmReceiver` handles both primary triggers and `ACTION_SNOOZE` broadcasts on a dedicated snooze request-code channel (`alarmId + 50_000`), preserving repeating schedules and handing off `PowerManager.WakeLock` cleanly across trigger and snooze teardown phases (`AlarmWakeLockManager`).
- **System Recovery (`BootReceiver`)**: Automatically restores enabled alarms after `BOOT_COMPLETED`, `LOCKED_BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, and `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`, recording recovery events in the local diagnostic timeline.
- **Full-Screen Ringing & Safety Controls (`AlarmRingActivity`)**:
  - Displays over the lock screen and wakes the display.
  - Softens alarm audio volume when the user starts their wake-up mission.
  - Supports notification actions (**Snooze** when snoozes remain, plus **Silence**).
  - Guarantees a **3-second Hold for Emergency Dismiss** bar on every ringing and mission screen so no user is ever trapped by an alarm.

### 5.6 13 Offline Wake-Up Missions & 5 Multi-Step Combos
Every mission works 100% offline across three difficulty levels (**Easy — 35 XP**, **Standard — 55 XP**, **Tough — 80 XP**), can be practiced anytime from the **Missions** tab, and provides an on-screen accessible fallback when sensors or camera hardware cannot be used:

| Category | Missions |
| :--- | :--- |
| **Brain** | **Mental Math** (arithmetic challenges), **Memory Grid** (illuminated tile sequence recall), **Word Scramble** (unscramble words with hints) |
| **Movement** | **Shake to Wake** (accelerometer shake meter), **Step Counter** (pedometer/accelerometer step walk), **QR & Barcode Scan** (CameraX + bundled offline ML Kit barcode scanner matching a registered code), **Photo Spot Match** (CameraX perceptual visual fingerprint comparison against a saved room reference photo) |
| **Focus** | **Paced Breathing** (guided 4-2-4 breathing cycles), **Daily Priority** (write down one main goal for the day) |
| **Learning** | **Vocabulary** (expanded curated word-definition bank), **Quick Trivia** (expanded science, history, geography & general knowledge bank) |
| **Reflex & Color** | **Color Match** (high-contrast Stroop-style color swatch matching), **Quick Reflex** (reaction-time tap challenge) |

**Multi-Step Combos**:
1. **Focus Launch** (`Mental Math -> Step Counter -> Daily Priority`, +100 XP)
2. **Easy Start** (`Paced Breathing -> Daily Priority`, +80 XP)
3. **Brain Warm-Up** (`Vocabulary -> Quick Trivia`, +90 XP)
4. **Out of Bed Fast** (`Shake to Wake -> Quick Reflex`, +85 XP)
5. **Leave the Bedroom** (`QR & Barcode Scan -> Daily Priority`, +95 XP)

**Camera Target Setup**:
- Register, edit, or clear a **QR / Barcode** target via live CameraX scanning or manual code entry.
- Register, edit, or clear a **Photo Spot** reference via live CameraX capture or the zero-permission Android Photo Picker (`PickVisualMedia`), stored privately inside app-internal storage.

**Smart On-Device Mission Recommendations**:
- Analyzes recent snooze frequency, emergency dismissals, registered camera targets, lagging morning goals, untried mission categories, and selected Wake-Up Style to suggest tomorrow's best mission with one-tap **Try Now** and **Use on Next Alarm** actions.

### 5.7 Unified Morning Routine, Goals & Gamification (`Routine` Tab)
- **Today Segment**:
  - Compact 3-stat strip (Day Streak, Total XP, Checklist completion).
  - **Today's Priority**: Editable daily focus note synced with the Daily Priority wake-up mission.
  - **Morning Goals**: Structured weekly morning habits (e.g., *Out of bed within 5 min of alarm*, *Drink water before checking feeds*) with customizable weekly targets (`3d–7d / week`), daily check-in toggles, per-goal streaks, and weekly progress bars.
  - **Morning Checklist**: Customizable post-wake routine steps with duration estimates (`m`), tap-to-check completion, add/delete controls, and starter templates per Wake-Up Style.
- **Streaks & Badges Segment**:
  - **Level & XP Progression**: Earns XP on alarm and practice completions (with a no-snooze bonus on real alarms), advancing through titled levels (*Getting Started*, *Early Riser*, *Steady Starter*, *Daily Regular*, *Morning Pro*).
  - **7-Day Activity Bar Chart**: Animated daily completion chart (respecting Reduced Motion).
  - **Morning Goals Weekly Summary** & **Adaptive Difficulty Suggestion** based on recent completion speed, snoozes, and emergency stops.
  - **8 Unlockable Achievements**: *First Wake-Up*, *3-Day Streak*, *Full Week*, *Clear Head*, *Quick Thinker*, *Feet on the Floor*, *First Ring*, and *All-Rounder*.
  - **Recent History**: Chronological feed of the last 10 alarm and practice completions with duration and XP earned.

### 5.8 Settings, Accessibility & Beta Reliability Diagnostics (`Settings` Tab)
- **Wake-Up Style & Appearance**: Switch between the 4 morning styles (with optional checklist reset) and choose `System`, `Light`, or `Dark` theme.
- **Accessibility Controls**:
  - **High-Contrast Mode**: Maximum contrast theme across all UI and active alarm screens.
  - **Reduced Motion**: Replaces bouncy springs and slide transitions with calm fades.
  - **Accessible Mission Alternatives**: Starts camera missions directly in accessible tap/code check mode.
- **4-Point Alarm Reliability Health**: Live pass/action-needed inspection for Exact Alarms, Alarm Notifications, Full-Screen Lock Display, and Unrestricted Battery (with direct Android Settings links).
- **Beta Diagnostics & OEM Guide (`BetaDiagnosticsSheet`)**:
  - Automatic manufacturer detection with step-by-step battery/background reliability instructions tailored for **Samsung**, **Xiaomi / Redmi / POCO**, **OnePlus / OPPO / Realme**, **Huawei / Honor**, **Vivo / iQOO**, **Google Pixel**, and generic Android devices.
  - **Local Crash Reporter (`LocalCrashReporter`)**: Chained `Thread.UncaughtExceptionHandler` captures fatal exceptions synchronously to internal storage and ingests them into Room on the next launch.
  - **Event Timeline & Shareable Report**: Displays crash, boot-recovery, timezone-change, permission-change, and manual reliability check events, with one-tap **Log Check**, **Clear**, and native Android **Share Report** (`Intent.ACTION_SEND`).

---

## 6. Technical Architecture & Compliance

- **Platform & Stack**: Native Android in Kotlin + Jetpack Compose + Material 3, MVVM architecture (`ViewModel` + `StateFlow` + `collectAsStateWithLifecycle`), Navigation Compose.
- **Local Persistence**: Room SQLite database (`version = 3` with explicit migrations) storing `user_profile`, `alarms`, `routine_items`, `mission_attempts`, `achievements`, `morning_goals`, `mission_targets`, and `diagnostic_events`.
- **Camera & Vision**: CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`) + bundled offline Google ML Kit Barcode Scanning (`17.3.0`) + custom offline perceptual photo matcher (`PhotoSpotMatcher`).
- **Google Play Policy Compliance**:
  - Zero broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES` omitted); uses Android's zero-permission Photo Picker.
  - Zero prohibited `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` manifest permission; directs users cleanly to system battery settings.
  - Camera hardware is declared optional (`android:required="false"`) and `CAMERA` permission is requested at runtime only when entering camera missions or setup.
- **Automated Verification**: Local JVM & Robolectric test suites covering exact-alarm scheduling, snooze channel & WakeLock handoff, reboot/clock/permission recovery, OEM guides, crash reporting, QR/Photo matching, curved wheel geometry, digital sound synthesis, weekly streak mapping, morning goals, and mission recommendations.

---

## 7. Current Boundaries & Planned Future Phases

To keep the current Private Beta focused, honest, and privacy-first, the following capabilities are intentionally **not** included yet and are slated for Public Launch and Growth phases:

- Cloud accounts, cross-device backup/sync, and multi-device sharing.
- Paid subscription tiers, Google Play Billing integration, and paywalls.
- Third-party crash/analytics SDKs and remote telemetry dashboards.
- External landing page and App Store Optimization (ASO) assets.
