# Morrow — AI Slop Audit & Production Cleanup Log

This document records every AI-generated shortcut, placeholder feature, cliché copy pattern, generic layout choice, and half-wired interaction identified in Morrow during our code review, along with the production fix implemented for each item.

---

## 1. Fake "AI" & Spec-Dump Features

| # | Finding | Impact on Real Users | Resolution | Status |
|---|---|---|---|---|
| 1.1 | **Hardcoded "Morning Coach Preview"** (`MorningCoachRepository` + card in `MissionsScreen`) used an `AutoAwesome` sparkle icon to present static `when (identity)` bullet templates prefixed with `"Sample Preview:"`. Switching 10/20/30 min only interpolated numbers into the same 3 strings. | Erodes trust immediately—looks like fake AI pretending to personalize plans. | Deleted `MorningCoachRepository.kt`, removed all coach state from `MorrowViewModel`, and removed the placeholder card from `MissionsScreen`. | Fixed |
| 1.2 | **Vaporware "Morrow Plus" Pricing Card** (`ProfileScreen`) advertised `"Planned optional tiers: Morrow Plus (£2.99/mo) & Morrow Annual (£19.99/yr)"` with no billing integration or features behind it. | Looks like a pasted pitch deck rather than a finished Android app. | Removed the pricing card and strings completely so every item on Profile is real and functional. | Fixed |
| 1.3 | **Internal Engineering Jargon Leaked in UI Copy** (`strings.xml`, `ProfileScreen`, `AlarmsScreen`, `OnboardingScreen`): exposed `"Firebase"`, `"Gemini"`, `"local Room storage"`, `"Offline-first exact alarms"`, and repeated `"100% offline / no account needed"` three times. | Confuses everyday users with developer implementation details. | Rewrote privacy, onboarding, and alarm copy in plain, human terms (e.g., *"Stored only on this phone"*). | Fixed |

---

## 2. Cliché LLM Wellness Copy & Thin Mission Content

| # | Finding | Impact on Real Users | Resolution | Status |
|---|---|---|---|---|
| 2.1 | **Repetitive Wellness Buzzword Salad** across every screen, mission, level title, and badge (*"calm"*, *"gentle"*, *"horizon"*, *"bloom"*, *"dawn"*, *"ritual"*, *"anchor"*, *"unhurried"*, *"serene"*, *"rhythm"*, *"glow"*, *"Dawn Keeper / Morning Architect / Horizon Guide"*). | Sounds synthetic and overly poetic for a 6:30 AM alarm clock. | Rewrote all copy across `strings.xml`, `MorrowModels.kt`, `MorrowRepository.kt`, and UI screens in direct, warm, everyday language. | Fixed |
| 2.2 | **Robotic Em-Dash (`—`) & Mid-Dot (`•`) Sentence Cadence** repeated in nearly every subtitle and description. | Gives every card the same generated rhythm. | Replaced repetitive em-dash/mid-dot formulas with natural, concise phrasing. | Fixed |
| 2.3 | **Tiny, Self-Referential Mission Content Banks** (`MissionContentBank.kt`): only 6 scramble words per difficulty (all wellness words like `SERENITY`, `MINDFUL`, `LUMINOUS`), 8 vocab words (`Equanimity`, `Halcyon`, `Solace`), and 7 trivia questions. | Users hit repeat puzzles within 2–3 mornings. | Expanded content banks 4x: **72 scramble words** (24 per difficulty across varied everyday topics), **32 vocabulary words**, and **28 general-knowledge trivia questions**. | Fixed |
| 2.4 | **Low-Contrast Designer-Paint Color Match** (`ColorMatchMissionView`): compared visually close paint names (`Sage` vs `Moss`, `Terracotta` vs `Rose Clay`) with inline hex colors and no labels on Medium/Hard. | Frustrating and ambiguous when half-asleep; poor color contrast. | Moved swatches to `Color.kt` tokens using 6 unmistakably distinct high-contrast hues (**Crimson, Cobalt, Amber, Emerald, Violet, Charcoal**) with clear contrast and crisp visual feedback. | Fixed |

---

## 3. Generic "Rounded Card Stack" UI & Missing Polish

| # | Finding | Impact on Real Users | Resolution | Status |
|---|---|---|---|---|
| 3.1 | **Uniform 1dp-Bordered Rounded Card Stack on Every Screen**: `Home`, `Alarms`, `Missions`, `Progress`, `Profile`, and `Onboarding` all repeated identical `Surface(RoundedCornerShape, BorderStroke(1.dp, outlineVariant))` lists. | Visually monotonous with weak hierarchy between primary and secondary content. | Differentiated layouts per screen: borderless rhythm metric strip & editorial left-accented intention strip + grouped checklist on Home; cleaner typographic alarm rows & tonal Holiday bar on Alarms; horizontal combo carousel on Missions; full-bleed progress banner & divider-separated history on Progress; native preference-group sections on Profile. | Fixed |
| 3.2 | **Ignored Achievement `iconKey`** (`ProgressScreen`): Room stored 8 unique `iconKey` values, but `AchievementTile` rendered the same generic trophy (`EmojiEvents`) on every badge. | Badges looked copy-pasted and indistinguishable at a glance. | Mapped all 8 `iconKey` values (`wb_twilight`, `local_fire_department`, `auto_awesome`, `self_improvement`, `psychology`, `directions_walk`, `alarm_on`, `explore`) to distinct Material icons. Replaced `AutoAwesome` empty-state sparkles with a clean `WbSunny` / `Schedule` icon. | Fixed |
| 3.3 | **Clunky `+` / `-` Stepper Time Pickers** (`AlarmsScreen` & `OnboardingScreen`): required tapping plus/minus buttons (and onboarding only stepped in 15-minute jumps). | Tedious to set an exact wake-up time like 6:37 AM. | Replaced both with Material 3 `TimePicker` (with dial/keyboard input mode toggle) for effortless minute-accurate time selection. | Fixed |
| 3.4 | **Zero Motion Polish**: FAQ items snapped open/closed with raw `if (open)` and static `ChevronRight`; multi-step missions swapped abruptly; weekly chart bars appeared statically. | Felt stiff compared to modern Material 3 Android apps. | Added `AnimatedVisibility` + rotating chevron on Profile FAQs, `AnimatedContent` transitions between mission combo steps, and animated progress/chart bars. | Fixed |
| 3.5 | **Half-Applied Identity Theme & Inline Hex Literals** (`Theme.kt`): Morning Identity accent only applied in Light Mode and was silently ignored in Dark Mode; raw `Color(0xFF...)` literals existed outside `Color.kt`. | Dark-mode users got no visual feedback when switching Morning Identity. | Added dark-mode-calibrated `darkAccentColor` tokens in `Color.kt`, applied identity accents across both Light and Dark themes in `Theme.kt`, and centralized all hex tokens. | Fixed |

---

## 4. Half-Wired UX, Stale State & Accessibility Gaps

| # | Finding | Impact on Real Users | Resolution | Status |
|---|---|---|---|---|
| 4.1 | **Routine Steps Couldn't Be Deleted**: `MorrowViewModel.deleteRoutineItem()` existed but wasn't wired to `HomeScreen`. | Users could add steps to their morning checklist but never remove them. | Wired `onDeleteRoutineItem` from `MainActivity` into `HomeScreen` with a `48dp` delete action on each routine row. | Fixed |
| 4.2 | **Dead `onOpenMissions` Callback**: `HomeScreen` accepted `onOpenMissions` and never invoked it. | Leftover dead plumbing and missed quick-launch shortcut. | Wired a quick "Practice a mission" shortcut on Home directly to `onOpenMissions`. | Fixed |
| 4.3 | **Non-Editable `maxSnoozes`**: `AlarmEntity.maxSnoozes` existed in the database and ring logic, but the Alarm Editor only let users pick `snoozeMinutes`. | Users couldn't customize how many snoozes an alarm allows. | Added a **Max Snoozes** selector (`1`, `2`, `3`, `5`) inside the Alarm Editor sheet (shown whenever snooze duration is enabled). | Fixed |
| 4.4 | **Stale Permission Checks & Frozen Countdowns**: `ProfileScreen` cached permission status in `remember { ... }` with no refresh on resume; `HomeScreen` greeting and `AlarmCard` countdowns didn't tick as time passed. | Returning from Android Settings left green/amber statuses stuck; countdowns froze until navigating away. | Added `LifecycleEventEffect(Lifecycle.Event.ON_RESUME)` in `ProfileScreen` to re-check permissions immediately on return, and a live 30-second clock tick in `MorrowViewModel` + `HomeScreen` / `AlarmsScreen`. | Fixed |
| 4.5 | **Touch Targets Below `48dp` & Timer Label Mismatch**: Weekday circles in `AlarmsScreen` were `40dp`, practice buttons in `MissionsScreen` were `44dp`, and `EmergencyHoldDismissBar` said `"Hold 3s"` while firing at `2.6s`. | Harder to tap accurately when sleepy; inaccurate safety label. | Raised interactive targets to `48dp` minimum (`minimumInteractiveComponentSize` / `48.dp` heights) and aligned `EmergencyHoldDismissBar` to an exact `3000ms` (3s) hold. | Fixed |
| 4.6 | **Hardcoded Composable Strings**: Many user-facing labels bypassed `strings.xml`. | Harder to maintain or localize cleanly. | Centralized core UI copy into `app/src/main/res/values/strings.xml`. | Fixed |
