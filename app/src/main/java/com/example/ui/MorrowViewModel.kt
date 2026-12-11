package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.AdMonetizationState
import com.example.ads.MorrowAdMobManager
import com.example.ads.RewardedPerkType
import com.example.alarm.AlarmForegroundService
import com.example.alarm.AlarmPayload
import com.example.alarm.AlarmScheduler
import com.example.alarm.AlarmSchedulerService
import com.example.alarm.AndroidAlarmScheduler
import com.example.data.AchievementEntity
import com.example.data.AdaptiveRecommendation
import com.example.data.AlarmEntity
import com.example.data.CalendarStreakDay
import com.example.data.DayConsistency
import com.example.data.DiagnosticEventEntity
import com.example.data.LevelProgress
import com.example.data.MissionAttemptEntity
import com.example.data.MissionTargetEntity
import com.example.data.MorningGoalEntity
import com.example.data.MorrowDatabase
import com.example.data.MorrowRepository
import com.example.data.RoutineItemEntity
import com.example.data.UserProfileEntity
import com.example.diagnostics.LocalCrashReporter
import com.example.model.MissionCategory
import com.example.model.MissionCombo
import com.example.model.MissionDifficulty
import com.example.model.MissionRecommendationEngine
import com.example.model.MissionType
import com.example.model.MorningIdentity
import com.example.model.SmartMissionRecommendation
import com.example.model.WakeAudioMode
import com.example.model.WeekDayMask
import com.example.model.formatRelativeAlarmDay
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ActivePracticeSession(
    val title: String,
    val steps: List<MissionType>,
    val difficulty: MissionDifficulty,
    val xpOverride: Int? = null
)

data class PracticeVictoryResult(
    val missionTitle: String,
    val xpEarned: Int,
    val durationSeconds: Int
)

data class MorrowUiState(
    val isLoading: Boolean = true,
    val nowMillis: Long = System.currentTimeMillis(),
    val profile: UserProfileEntity = UserProfileEntity(),
    val identity: MorningIdentity = MorningIdentity.MINDFUL,
    val alarms: List<AlarmEntity> = emptyList(),
    val nextAlarm: AlarmEntity? = null,
    val nextAlarmDayLabel: String = "",
    val nextAlarmCountdown: String = "",
    val routineItems: List<RoutineItemEntity> = emptyList(),
    val morningGoals: List<MorningGoalEntity> = emptyList(),
    val qrTarget: MissionTargetEntity? = null,
    val photoTarget: MissionTargetEntity? = null,
    val diagnosticEvents: List<DiagnosticEventEntity> = emptyList(),
    val todayDateKey: String = MorrowRepository.todayDateKey(),
    val recentAttempts: List<MissionAttemptEntity> = emptyList(),
    val achievements: List<AchievementEntity> = emptyList(),
    val levelProgress: LevelProgress = MorrowRepository.calculateLevel(0),
    val weeklyConsistency: List<DayConsistency> = emptyList(),
    val weekStreak: List<CalendarStreakDay> = emptyList(),
    val adaptiveRecommendation: AdaptiveRecommendation = MorrowRepository.computeAdaptiveRecommendation(emptyList()),
    val missionRecommendation: SmartMissionRecommendation = MissionRecommendationEngine.recommend(
        identity = MorningIdentity.MINDFUL,
        attempts = emptyList(),
        goals = emptyList(),
        targets = emptyList(),
        todayKey = MorrowRepository.todayDateKey()
    ),
    val activePractice: ActivePracticeSession? = null,
    val practiceVictory: PracticeVictoryResult? = null,
    val adState: AdMonetizationState = AdMonetizationState(),
    val isAdFreeActive: Boolean = false,
    val adFreeRemainingLabel: String? = null,
    val streakShieldCount: Int = 0,
    val shieldSavedToday: Boolean = false,
    val snackbarMessage: String? = null
)

class MorrowViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MorrowRepository(MorrowDatabase.getInstance(application))
    private val alarmScheduler: AlarmSchedulerService = AndroidAlarmScheduler(application)

    private val activePracticeFlow = MutableStateFlow<ActivePracticeSession?>(null)
    private val practiceVictoryFlow = MutableStateFlow<PracticeVictoryResult?>(null)
    private val initializedFlow = MutableStateFlow(false)
    private val snackbarMessageFlow = MutableStateFlow<String?>(null)

    // Live clock ticker so greetings, skip windows, and next-alarm countdowns never go stale
    private val clockMillisFlow: Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(30_000L)
        }
    }

    private val coreDataFlow = combine(
        repository.profileFlow,
        repository.alarmsFlow,
        repository.routineItemsFlow,
        repository.recentAttemptsFlow,
        repository.achievementsFlow
    ) { profile, alarms, routine, attempts, achievements ->
        CoreData(profile, alarms, routine, attempts, achievements)
    }

    private val betaDataFlow = combine(
        repository.morningGoalsFlow,
        repository.missionTargetsFlow,
        repository.diagnosticEventsFlow
    ) { goals, targets, events ->
        BetaData(goals, targets, events)
    }

    private val sessionFlow = combine(
        activePracticeFlow,
        practiceVictoryFlow,
        initializedFlow,
        MorrowAdMobManager.state,
        snackbarMessageFlow
    ) { practice, victory, ready, adState, snackbar ->
        SessionData(practice, victory, ready, adState, snackbar)
    }

    val uiState: StateFlow<MorrowUiState> = combine(
        coreDataFlow,
        betaDataFlow,
        sessionFlow,
        clockMillisFlow
    ) { core, beta, session, now ->
        val identity = MorningIdentity.fromName(core.profile.identityName)
        val holidayPaused = core.profile.holidayPauseEnabled
        val nextScheduled = if (holidayPaused) {
            null
        } else {
            core.alarms
                .filter { it.enabled }
                .mapNotNull { alarm ->
                    alarmScheduler.computeNextTriggerMillis(alarm, now)?.let { trigger -> alarm to trigger }
                }
                .minByOrNull { it.second }
        }
        val countdown = when {
            holidayPaused -> "Holiday Pause"
            nextScheduled != null -> AlarmScheduler.formatCountdown(nextScheduled.second, now)
            else -> ""
        }
        val dayLabel = when {
            holidayPaused -> "Paused"
            nextScheduled != null -> formatRelativeAlarmDay(nextScheduled.second, now)
            else -> ""
        }
        val todayKey = MorrowRepository.todayDateKey()
        val qrTarget = beta.targets.firstOrNull { it.targetType == MissionTargetEntity.TYPE_QR_BARCODE }
        val photoTarget = beta.targets.firstOrNull { it.targetType == MissionTargetEntity.TYPE_PHOTO_SPOT }

        MorrowUiState(
            isLoading = !session.ready,
            nowMillis = now,
            profile = core.profile,
            identity = identity,
            alarms = core.alarms,
            nextAlarm = nextScheduled?.first,
            nextAlarmDayLabel = dayLabel,
            nextAlarmCountdown = countdown,
            routineItems = core.routine,
            morningGoals = beta.goals,
            qrTarget = qrTarget,
            photoTarget = photoTarget,
            diagnosticEvents = beta.events,
            todayDateKey = todayKey,
            recentAttempts = core.attempts,
            achievements = core.achievements,
            levelProgress = MorrowRepository.calculateLevel(core.profile.totalXp),
            weeklyConsistency = MorrowRepository.buildLast7DaysConsistency(core.attempts),
            weekStreak = MorrowRepository.buildCurrentWeekStreak(core.attempts, now),
            adaptiveRecommendation = MorrowRepository.computeAdaptiveRecommendation(core.attempts),
            missionRecommendation = MissionRecommendationEngine.recommend(
                identity = identity,
                attempts = core.attempts,
                goals = beta.goals,
                targets = beta.targets,
                todayKey = todayKey
            ),
            activePractice = session.practice,
            practiceVictory = session.victory,
            adState = session.adState,
            isAdFreeActive = core.profile.adFreeUntilMillis > now,
            adFreeRemainingLabel = MorrowRepository.formatAdFreeRemaining(
                adFreeUntilMillis = core.profile.adFreeUntilMillis,
                nowMillis = now
            ),
            streakShieldCount = core.profile.streakShieldCount,
            shieldSavedToday = core.profile.lastStreakShieldSavedDate == todayKey,
            snackbarMessage = session.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MorrowUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            val pendingCrashes = LocalCrashReporter.drainPendingCrashes(getApplication())
            pendingCrashes.forEach { crash ->
                repository.logDiagnosticEvent(
                    eventType = "CRASH",
                    title = crash.title,
                    detail = crash.detail,
                    createdAt = crash.timestamp
                )
            }
            initializedFlow.value = true
        }
    }

    fun completeOnboarding(
        identity: MorningIdentity,
        hour: Int,
        minute: Int,
        starterMission: MissionType,
        useStarterCombo: Boolean
    ) {
        viewModelScope.launch {
            repository.completeOnboarding(identity, hour, minute)
            val saved = repository.saveAlarm(
                AlarmEntity(
                    hour = hour,
                    minute = minute,
                    label = "Morning Alarm",
                    enabled = true,
                    repeatDaysMask = WeekDayMask.WEEKDAYS,
                    missionTypeName = starterMission.name,
                    comboId = if (useStarterCombo) identity.defaultComboId else null,
                    difficultyName = MissionDifficulty.EASY.name,
                    audioModeName = WakeAudioMode.DIGITAL_BEEP.name,
                    snoozeMinutes = 5,
                    maxSnoozes = 2,
                    vibrate = true
                )
            )
            alarmScheduler.schedule(saved)
            repository.logDiagnosticEvent(
                eventType = "ONBOARDING_COMPLETE",
                title = "Initial alarm scheduled",
                detail = "Scheduled ${saved.label} (${saved.hour}:${saved.minute}) with ${starterMission.title}."
            )
        }
    }

    fun saveAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            val saved = repository.saveAlarm(alarm.copy(skipUntilMillis = 0L))
            val paused = uiState.value.profile.holidayPauseEnabled
            if (saved.enabled && !paused) {
                alarmScheduler.schedule(saved)
            } else {
                alarmScheduler.cancel(saved.id)
            }
        }
    }

    fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setAlarmEnabled(alarm.id, enabled)
            if (enabled) {
                repository.setAlarmSkipUntil(alarm.id, 0L)
            }
            val paused = uiState.value.profile.holidayPauseEnabled
            if (enabled && !paused) {
                alarmScheduler.schedule(alarm.copy(enabled = true, skipUntilMillis = 0L))
            } else {
                alarmScheduler.cancel(alarm.id)
            }
        }
    }

    fun skipNextOccurrence(alarm: AlarmEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val upcoming = alarmScheduler.computeNextTriggerMillis(alarm.copy(skipUntilMillis = 0L), now)
                ?: return@launch
            repository.setAlarmSkipUntil(alarm.id, upcoming)
            val updated = alarm.copy(skipUntilMillis = upcoming)
            if (!uiState.value.profile.holidayPauseEnabled) {
                alarmScheduler.schedule(updated)
            }
        }
    }

    fun undoSkipAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            repository.setAlarmSkipUntil(alarm.id, 0L)
            if (alarm.enabled && !uiState.value.profile.holidayPauseEnabled) {
                alarmScheduler.schedule(alarm.copy(skipUntilMillis = 0L))
            }
        }
    }

    fun toggleHolidayPause(paused: Boolean) {
        viewModelScope.launch {
            repository.setHolidayPause(paused)
            val enabledAlarms = repository.getEnabledAlarmsOnce()
            alarmScheduler.rescheduleAll(enabledAlarms, holidayPaused = paused)
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            alarmScheduler.cancel(alarm.id)
            repository.deleteAlarm(alarm)
        }
    }

    fun applyRecommendedMissionToNextAlarm(mission: MissionType, difficulty: MissionDifficulty) {
        val next = uiState.value.nextAlarm ?: uiState.value.alarms.firstOrNull() ?: return
        saveAlarm(
            next.copy(
                missionTypeName = mission.name,
                comboId = null,
                difficultyName = difficulty.name
            )
        )
    }

    fun updateAlarmMission(alarm: AlarmEntity, mission: MissionType, comboId: String? = null) {
        saveAlarm(
            alarm.copy(
                missionTypeName = mission.name,
                comboId = comboId
            )
        )
    }

    fun updateAlarmAudioMode(alarm: AlarmEntity, audioMode: WakeAudioMode) {
        saveAlarm(alarm.copy(audioModeName = audioMode.name))
    }

    fun triggerTestRing(alarm: AlarmEntity?) {
        val context = getApplication<Application>()
        val target = alarm ?: AlarmEntity(
            id = 999,
            hour = 6,
            minute = 45,
            label = "Test Alarm",
            missionTypeName = uiState.value.identity.recommendedMissions.first().name,
            comboId = null,
            difficultyName = MissionDifficulty.EASY.name,
            audioModeName = WakeAudioMode.DIGITAL_BEEP.name,
            snoozeMinutes = 5,
            maxSnoozes = 1,
            vibrate = true
        )

        val payload = AlarmPayload.fromEntity(target, snoozeCount = 0, isTest = true)
        val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
            action = AlarmForegroundService.ACTION_START
            payload.writeToIntent(this)
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        val ringIntent = AlarmScheduler.buildRingIntent(context, payload)
        context.startActivity(ringIntent)
    }

    fun toggleRoutineItem(item: RoutineItemEntity) {
        viewModelScope.launch { repository.toggleRoutineItem(item) }
    }

    fun addRoutineItem(title: String, durationMinutes: Int) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addRoutineItem(title, durationMinutes, uiState.value.identity)
        }
    }

    fun deleteRoutineItem(item: RoutineItemEntity) {
        viewModelScope.launch { repository.deleteRoutineItem(item) }
    }

    fun toggleMorningGoal(goal: MorningGoalEntity) {
        viewModelScope.launch { repository.toggleMorningGoalToday(goal) }
    }

    fun addMorningGoal(title: String, targetDaysPerWeek: Int) {
        if (title.isBlank()) return
        viewModelScope.launch { repository.addMorningGoal(title, targetDaysPerWeek) }
    }

    fun deleteMorningGoal(goal: MorningGoalEntity) {
        viewModelScope.launch { repository.deleteMorningGoal(goal) }
    }

    fun saveQrTarget(label: String, barcodeValue: String) {
        viewModelScope.launch { repository.saveQrTarget(label, barcodeValue) }
    }

    fun savePhotoTarget(label: String, photoPath: String, fingerprint: String) {
        viewModelScope.launch { repository.savePhotoTarget(label, photoPath, fingerprint) }
    }

    fun clearMissionTarget(targetType: String) {
        viewModelScope.launch { repository.deleteMissionTarget(targetType) }
    }

    fun saveTodayIntention(intention: String) {
        viewModelScope.launch { repository.saveTodayIntention(intention) }
    }

    fun selectIdentity(identity: MorningIdentity, refreshStarterRoutine: Boolean) {
        viewModelScope.launch {
            repository.updateIdentity(identity, refreshStarterRoutine)
        }
    }

    fun setDarkModePreference(mode: Int) {
        viewModelScope.launch { repository.updateDarkModePreference(mode) }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch { repository.updateAccessibilitySettings(reducedMotion = enabled) }
    }

    fun setHighContrast(enabled: Boolean) {
        viewModelScope.launch { repository.updateAccessibilitySettings(highContrast = enabled) }
    }

    fun setAccessibleAlternatives(enabled: Boolean) {
        viewModelScope.launch { repository.updateAccessibilitySettings(accessibleAlternatives = enabled) }
    }

    fun clearDiagnosticEvents() {
        viewModelScope.launch { repository.clearDiagnosticEvents() }
    }

    fun logManualReliabilityCheck(summary: String) {
        viewModelScope.launch {
            repository.logDiagnosticEvent(
                eventType = "RELIABILITY_CHECK",
                title = "Manual reliability check",
                detail = summary
            )
        }
    }

    fun startPracticeMission(mission: MissionType, difficulty: MissionDifficulty) {
        practiceVictoryFlow.value = null
        activePracticeFlow.value = ActivePracticeSession(
            title = mission.title,
            steps = listOf(mission),
            difficulty = difficulty
        )
    }

    fun startPracticeCombo(combo: MissionCombo, difficulty: MissionDifficulty) {
        practiceVictoryFlow.value = null
        activePracticeFlow.value = ActivePracticeSession(
            title = combo.title,
            steps = combo.steps,
            difficulty = difficulty,
            xpOverride = combo.bonusXp / 2
        )
    }

    fun cancelPractice() {
        activePracticeFlow.value = null
        practiceVictoryFlow.value = null
    }

    fun completePractice(durationSeconds: Int) {
        val session = activePracticeFlow.value ?: return
        viewModelScope.launch {
            val category = session.steps.firstOrNull()?.category ?: MissionCategory.MINDFULNESS
            val xp = repository.recordMissionCompletion(
                alarmId = null,
                missionTitle = session.title,
                category = category,
                difficulty = session.difficulty,
                durationSeconds = durationSeconds,
                snoozeCount = 0,
                usedEmergencyDismiss = false,
                isPractice = true,
                xpOverride = session.xpOverride
            )
            activePracticeFlow.value = null
            practiceVictoryFlow.value = PracticeVictoryResult(
                missionTitle = session.title,
                xpEarned = xp,
                durationSeconds = durationSeconds
            )
        }
    }

    fun dismissPracticeVictory() {
        practiceVictoryFlow.value = null
    }

    fun initializeMonetization(activity: Activity) {
        MorrowAdMobManager.gatherConsentAndInitialize(activity)
    }

    fun openPrivacyOptions(
        activity: Activity,
        onShowTransparencyFallback: () -> Unit
    ) {
        MorrowAdMobManager.showPrivacyOptionsForm(activity) { shownForm, errorMessage ->
            if (!shownForm) {
                onShowTransparencyFallback()
            } else if (!errorMessage.isNullOrBlank()) {
                snackbarMessageFlow.value = "Privacy form notice: $errorMessage"
            }
        }
    }

    fun watchRewardedAdForPerk(activity: Activity, perkType: RewardedPerkType) {
        if (perkType == RewardedPerkType.STREAK_SHIELD &&
            uiState.value.streakShieldCount >= MorrowRepository.MAX_STREAK_SHIELDS
        ) {
            snackbarMessageFlow.value = "You already have the maximum ${MorrowRepository.MAX_STREAK_SHIELDS} Streak Shields."
            return
        }

        MorrowAdMobManager.showRewardedAd(
            activity = activity,
            perkType = perkType,
            onEarned = { earnedPerk ->
                viewModelScope.launch {
                    when (earnedPerk) {
                        RewardedPerkType.STREAK_SHIELD -> {
                            repository.grantStreakShield()
                            repository.logDiagnosticEvent(
                                eventType = "REWARDED_PERK",
                                title = "Earned Streak Shield",
                                detail = "Granted +1 Streak Shield after completing an optional rewarded ad."
                            )
                        }
                        RewardedPerkType.AD_FREE_24H -> {
                            repository.grantAdFreePass()
                            repository.logDiagnosticEvent(
                                eventType = "REWARDED_PERK",
                                title = "Activated 24-Hour Ad-Free Pass",
                                detail = "Hid banners across Missions and Routine for 24 hours."
                            )
                        }
                    }
                    snackbarMessageFlow.value = earnedPerk.grantedMessage
                }
            },
            onMessage = { msg ->
                snackbarMessageFlow.value = msg
            }
        )
    }

    fun clearSnackbarMessage() {
        snackbarMessageFlow.value = null
    }

    private data class CoreData(
        val profile: UserProfileEntity,
        val alarms: List<AlarmEntity>,
        val routine: List<RoutineItemEntity>,
        val attempts: List<MissionAttemptEntity>,
        val achievements: List<AchievementEntity>
    )

    private data class BetaData(
        val goals: List<MorningGoalEntity>,
        val targets: List<MissionTargetEntity>,
        val events: List<DiagnosticEventEntity>
    )

    private data class SessionData(
        val practice: ActivePracticeSession?,
        val victory: PracticeVictoryResult?,
        val ready: Boolean,
        val adState: AdMonetizationState,
        val snackbarMessage: String?
    )
}
