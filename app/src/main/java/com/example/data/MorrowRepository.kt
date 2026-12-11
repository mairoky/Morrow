package com.example.data

import com.example.model.MissionCategory
import com.example.model.MissionDifficulty
import com.example.model.MorningIdentity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class LevelProgress(
    val level: Int,
    val title: String,
    val currentLevelXp: Int,
    val nextLevelXp: Int,
    val progressFraction: Float
)

data class DayConsistency(
    val dateKey: String,
    val dayLabel: String,
    val completedCount: Int,
    val xpEarned: Int
)

data class CalendarStreakDay(
    val dateKey: String,
    val dayInitial: String,
    val fullDayName: String,
    val isCompleted: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean
)

data class AdaptiveRecommendation(
    val suggestedDifficulty: MissionDifficulty,
    val headline: String,
    val detail: String
)

data class StreakUpdateResult(
    val currentStreak: Int,
    val bestStreak: Int,
    val lastWakeDate: String,
    val remainingShields: Int,
    val shieldConsumed: Boolean
)

class MorrowRepository(private val db: MorrowDatabase) {
    private val profileDao = db.userProfileDao()
    private val alarmDao = db.alarmDao()
    private val routineDao = db.routineDao()
    private val attemptDao = db.missionAttemptDao()
    private val achievementDao = db.achievementDao()
    private val goalDao = db.morningGoalDao()
    private val targetDao = db.missionTargetDao()
    private val diagnosticDao = db.diagnosticEventDao()

    val profileFlow: Flow<UserProfileEntity> = profileDao.observeProfile()
        .map { it ?: UserProfileEntity() }

    val alarmsFlow: Flow<List<AlarmEntity>> = alarmDao.observeAllAlarms()
    val routineItemsFlow: Flow<List<RoutineItemEntity>> = routineDao.observeRoutineItems()
    val recentAttemptsFlow: Flow<List<MissionAttemptEntity>> = attemptDao.observeRecentAttempts()
    val achievementsFlow: Flow<List<AchievementEntity>> = achievementDao.observeAchievements()
    val morningGoalsFlow: Flow<List<MorningGoalEntity>> = goalDao.observeGoals()
    val missionTargetsFlow: Flow<List<MissionTargetEntity>> = targetDao.observeTargets()
    val diagnosticEventsFlow: Flow<List<DiagnosticEventEntity>> = diagnosticDao.observeEvents()

    suspend fun ensureInitialized() {
        val existingProfile = profileDao.getProfileOnce()
        if (existingProfile == null) {
            profileDao.upsertProfile(UserProfileEntity())
        }
        val existingAchievements = achievementDao.getAllOnce()
        if (existingAchievements.isEmpty()) {
            achievementDao.insertAll(defaultAchievements())
        }
        if (routineDao.countItems() == 0) {
            seedStarterRoutine(MorningIdentity.MINDFUL)
        }
        if (goalDao.countGoals() == 0) {
            goalDao.insertGoals(defaultMorningGoals())
        }
    }

    suspend fun completeOnboarding(
        identity: MorningIdentity,
        preferredHour: Int,
        preferredMinute: Int
    ) {
        val current = profileDao.getProfileOnce() ?: UserProfileEntity()
        profileDao.upsertProfile(
            current.copy(
                onboardingCompleted = true,
                identityName = identity.name,
                preferredHour = preferredHour,
                preferredMinute = preferredMinute
            )
        )
        routineDao.clearAll()
        seedStarterRoutine(identity)
    }

    suspend fun updateIdentity(identity: MorningIdentity, refreshStarterRoutine: Boolean = false) {
        val current = profileDao.getProfileOnce() ?: UserProfileEntity()
        profileDao.upsertProfile(current.copy(identityName = identity.name))
        if (refreshStarterRoutine) {
            routineDao.clearAll()
            seedStarterRoutine(identity)
        }
    }

    suspend fun updateDarkModePreference(mode: Int) {
        val current = profileDao.getProfileOnce() ?: UserProfileEntity()
        profileDao.upsertProfile(current.copy(darkModePreference = mode))
    }

    suspend fun setHolidayPause(enabled: Boolean) {
        val current = profileDao.getProfileOnce() ?: UserProfileEntity()
        profileDao.upsertProfile(current.copy(holidayPauseEnabled = enabled))
    }

    suspend fun saveTodayIntention(intention: String) {
        val current = profileDao.getProfileOnce() ?: UserProfileEntity()
        profileDao.upsertProfile(
            current.copy(
                todayIntention = intention.trim(),
                todayIntentionDate = todayDateKey()
            )
        )
    }

    suspend fun saveAlarm(alarm: AlarmEntity): AlarmEntity {
        return if (alarm.id == 0) {
            val newId = alarmDao.insertAlarm(alarm).toInt()
            alarm.copy(id = newId)
        } else {
            alarmDao.updateAlarm(alarm)
            alarm
        }
    }

    suspend fun getAlarmById(id: Int): AlarmEntity? = alarmDao.getAlarmById(id)

    suspend fun getEnabledAlarmsOnce(): List<AlarmEntity> = alarmDao.getEnabledAlarmsOnce()

    suspend fun setAlarmEnabled(id: Int, enabled: Boolean) {
        alarmDao.setAlarmEnabled(id, enabled)
    }

    suspend fun setAlarmSkipUntil(id: Int, skipUntilMillis: Long) {
        alarmDao.setAlarmSkipUntil(id, skipUntilMillis)
    }

    suspend fun deleteAlarm(alarm: AlarmEntity) {
        alarmDao.deleteAlarm(alarm)
    }

    suspend fun toggleRoutineItem(item: RoutineItemEntity) {
        val today = todayDateKey()
        val updated = if (item.completedDate == today) {
            item.copy(completedDate = "")
        } else {
            item.copy(completedDate = today)
        }
        routineDao.updateItem(updated)
    }

    suspend fun addRoutineItem(title: String, durationMinutes: Int, identity: MorningIdentity) {
        val count = routineDao.countItems()
        routineDao.insertItem(
            RoutineItemEntity(
                title = title.trim(),
                durationMinutes = durationMinutes.coerceIn(1, 60),
                identityName = identity.name,
                sortOrder = count
            )
        )
    }

    suspend fun deleteRoutineItem(item: RoutineItemEntity) {
        routineDao.deleteItem(item)
    }

    suspend fun updateAccessibilitySettings(
        reducedMotion: Boolean? = null,
        highContrast: Boolean? = null,
        accessibleAlternatives: Boolean? = null
    ) {
        val current = profileDao.getProfileOnce() ?: UserProfileEntity()
        profileDao.upsertProfile(
            current.copy(
                reducedMotionEnabled = reducedMotion ?: current.reducedMotionEnabled,
                highContrastEnabled = highContrast ?: current.highContrastEnabled,
                accessibleAlternativesEnabled = accessibleAlternatives ?: current.accessibleAlternativesEnabled
            )
        )
    }

    suspend fun toggleMorningGoalToday(
        goal: MorningGoalEntity,
        todayKey: String = todayDateKey()
    ) {
        val updatedDates = com.example.model.MorningGoalCalculator.toggleDate(goal.completedDatesCsv, todayKey)
        val streak = com.example.model.MorningGoalCalculator.computeStreak(updatedDates, todayKey)
        goalDao.updateGoal(
            goal.copy(
                completedDatesCsv = updatedDates.sorted().joinToString(","),
                currentStreak = streak,
                bestStreak = maxOf(goal.bestStreak, streak)
            )
        )
    }

    suspend fun addMorningGoal(title: String, targetDaysPerWeek: Int) {
        val cleaned = title.trim()
        if (cleaned.isEmpty()) return
        goalDao.insertGoal(
            MorningGoalEntity(
                title = cleaned,
                targetDaysPerWeek = targetDaysPerWeek.coerceIn(1, 7)
            )
        )
    }

    suspend fun deleteMorningGoal(goal: MorningGoalEntity) {
        goalDao.deleteGoal(goal)
    }

    suspend fun saveQrTarget(label: String, barcodeValue: String) {
        targetDao.upsertTarget(
            MissionTargetEntity(
                targetType = MissionTargetEntity.TYPE_QR_BARCODE,
                label = label.trim().ifBlank { "Wake-Up Code" },
                barcodeValue = barcodeValue.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun savePhotoTarget(label: String, photoPath: String, fingerprint: String) {
        targetDao.upsertTarget(
            MissionTargetEntity(
                targetType = MissionTargetEntity.TYPE_PHOTO_SPOT,
                label = label.trim().ifBlank { "Morning Spot" },
                photoPath = photoPath,
                photoFingerprint = fingerprint,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteMissionTarget(targetType: String) {
        targetDao.deleteTarget(targetType)
    }

    suspend fun logDiagnosticEvent(
        eventType: String,
        title: String,
        detail: String,
        createdAt: Long = System.currentTimeMillis()
    ) {
        diagnosticDao.insertEvent(
            DiagnosticEventEntity(
                eventType = eventType,
                title = title,
                detail = detail,
                createdAt = createdAt
            )
        )
    }

    suspend fun clearDiagnosticEvents() {
        diagnosticDao.clearAll()
    }

    suspend fun grantStreakShield(): Int {
        val current = profileDao.getProfileOnce() ?: UserProfileEntity()
        val updatedCount = (current.streakShieldCount + 1).coerceAtMost(MAX_STREAK_SHIELDS)
        profileDao.upsertProfile(
            current.copy(
                streakShieldCount = updatedCount,
                rewardedAdsCompleted = current.rewardedAdsCompleted + 1
            )
        )
        return updatedCount
    }

    suspend fun grantAdFreePass(nowMillis: Long = System.currentTimeMillis()): Long {
        val current = profileDao.getProfileOnce() ?: UserProfileEntity()
        val updatedUntil = calculateExtendedAdFreeUntil(
            currentAdFreeUntilMillis = current.adFreeUntilMillis,
            nowMillis = nowMillis
        )
        profileDao.upsertProfile(
            current.copy(
                adFreeUntilMillis = updatedUntil,
                rewardedAdsCompleted = current.rewardedAdsCompleted + 1
            )
        )
        return updatedUntil
    }

    suspend fun recordMissionCompletion(
        alarmId: Int?,
        missionTitle: String,
        category: MissionCategory,
        difficulty: MissionDifficulty,
        durationSeconds: Int,
        snoozeCount: Int,
        usedEmergencyDismiss: Boolean,
        isPractice: Boolean,
        xpOverride: Int? = null
    ): Int {
        val now = System.currentTimeMillis()
        val today = todayDateKey()
        val xpEarned = when {
            usedEmergencyDismiss -> 0
            xpOverride != null -> xpOverride
            isPractice -> (difficulty.baseXp / 2).coerceAtLeast(15)
            else -> difficulty.baseXp + if (snoozeCount == 0) 15 else 0
        }

        attemptDao.insertAttempt(
            MissionAttemptEntity(
                alarmId = alarmId,
                missionTitle = missionTitle,
                categoryName = category.name,
                difficultyName = difficulty.name,
                startedAt = now - (durationSeconds * 1000L),
                completedAt = now,
                durationSeconds = durationSeconds.coerceAtLeast(1),
                snoozeCount = snoozeCount,
                usedEmergencyDismiss = usedEmergencyDismiss,
                isPractice = isPractice,
                xpEarned = xpEarned,
                dateKey = today
            )
        )

        if (!usedEmergencyDismiss) {
            val profile = profileDao.getProfileOnce() ?: UserProfileEntity()
            val newXp = profile.totalXp + xpEarned
            val streakUpdate = if (!isPractice) {
                computeUpdatedStreakWithShield(
                    currentStreak = profile.currentStreak,
                    bestStreak = profile.bestStreak,
                    lastWakeDate = profile.lastWakeDate,
                    todayKey = today,
                    streakShieldCount = profile.streakShieldCount
                )
            } else {
                StreakUpdateResult(
                    currentStreak = profile.currentStreak,
                    bestStreak = profile.bestStreak,
                    lastWakeDate = profile.lastWakeDate,
                    remainingShields = profile.streakShieldCount,
                    shieldConsumed = false
                )
            }

            profileDao.upsertProfile(
                profile.copy(
                    totalXp = newXp,
                    currentStreak = streakUpdate.currentStreak,
                    bestStreak = streakUpdate.bestStreak,
                    lastWakeDate = streakUpdate.lastWakeDate,
                    streakShieldCount = streakUpdate.remainingShields,
                    lastStreakShieldSavedDate = if (streakUpdate.shieldConsumed) {
                        today
                    } else {
                        profile.lastStreakShieldSavedDate
                    }
                )
            )
            if (streakUpdate.shieldConsumed) {
                logDiagnosticEvent(
                    eventType = "STREAK_SHIELD_USED",
                    title = "Streak Shield protected your streak",
                    detail = "1 shield preserved your ${streakUpdate.currentStreak}-day streak (${streakUpdate.remainingShields} remaining)."
                )
            }
            refreshAchievements(streakUpdate.currentStreak)
        }
        return xpEarned
    }

    private suspend fun seedStarterRoutine(identity: MorningIdentity) {
        val items = identity.starterRoutine.mapIndexed { index, (title, mins) ->
            RoutineItemEntity(
                title = title,
                durationMinutes = mins,
                identityName = identity.name,
                sortOrder = index
            )
        }
        routineDao.insertItems(items)
    }

    private suspend fun refreshAchievements(currentStreak: Int) {
        val attempts = attemptDao.getAllAttemptsOnce().filter { !it.usedEmergencyDismiss }
        val existing = achievementDao.getAllOnce()
        if (existing.isEmpty()) return

        val now = System.currentTimeMillis()
        val totalCompletions = attempts.size
        val mindfulnessCount = attempts.count { it.categoryName == MissionCategory.MINDFULNESS.name }
        val brainCount = attempts.count { it.categoryName == MissionCategory.BRAIN_ACTIVATION.name }
        val movementCount = attempts.count { it.categoryName == MissionCategory.GET_OUT_OF_BED.name }
        val noSnoozeCount = attempts.count { !it.isPractice && it.snoozeCount == 0 }
        val categoriesExplored = attempts.map { it.categoryName }.distinct().size

        val updated = existing.map { badge ->
            val progress = when (badge.id) {
                "first_dawn" -> totalCompletions
                "three_day_rhythm" -> currentStreak
                "seven_day_flow" -> currentStreak
                "mindful_anchor" -> mindfulnessCount
                "sharp_mind" -> brainCount
                "out_of_bed" -> movementCount
                "no_snooze" -> noSnoozeCount
                "explorer" -> categoriesExplored
                else -> badge.currentProgress
            }.coerceAtMost(badge.targetCount)

            val unlockedAt = if (badge.unlockedAt != null) {
                badge.unlockedAt
            } else if (progress >= badge.targetCount) {
                now
            } else {
                null
            }
            badge.copy(currentProgress = progress, unlockedAt = unlockedAt)
        }
        achievementDao.updateAll(updated)
    }

    companion object {
        const val MAX_STREAK_SHIELDS = 3
        const val AD_FREE_PASS_DURATION_MILLIS = 24L * 60L * 60L * 1000L
        const val MAX_AD_FREE_PASS_CAP_MILLIS = 72L * 60L * 60L * 1000L

        fun todayDateKey(): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return fmt.format(Date())
        }

        fun calculateExtendedAdFreeUntil(
            currentAdFreeUntilMillis: Long,
            nowMillis: Long = System.currentTimeMillis()
        ): Long {
            val base = maxOf(currentAdFreeUntilMillis, nowMillis)
            val proposed = base + AD_FREE_PASS_DURATION_MILLIS
            return proposed.coerceAtMost(nowMillis + MAX_AD_FREE_PASS_CAP_MILLIS)
        }

        fun formatAdFreeRemaining(
            adFreeUntilMillis: Long,
            nowMillis: Long = System.currentTimeMillis()
        ): String? {
            val remainingMs = adFreeUntilMillis - nowMillis
            if (remainingMs <= 0L) return null
            val totalMinutes = ((remainingMs + 59_999L) / 60_000L).coerceAtLeast(1L)
            val hours = totalMinutes / 60L
            val minutes = totalMinutes % 60L
            return when {
                hours > 0L && minutes > 0L -> "${hours}h ${minutes}m left"
                hours > 0L -> "${hours}h left"
                else -> "${minutes}m left"
            }
        }

        fun computeUpdatedStreakWithShield(
            currentStreak: Int,
            bestStreak: Int,
            lastWakeDate: String,
            todayKey: String,
            streakShieldCount: Int
        ): StreakUpdateResult {
            if (lastWakeDate == todayKey) {
                val safeStreak = currentStreak.coerceAtLeast(1)
                return StreakUpdateResult(
                    currentStreak = safeStreak,
                    bestStreak = maxOf(bestStreak, safeStreak),
                    lastWakeDate = todayKey,
                    remainingShields = streakShieldCount.coerceAtLeast(0),
                    shieldConsumed = false
                )
            }
            val dayGap = daysBetweenDateKeys(lastWakeDate, todayKey)
            return when {
                dayGap == 1 -> {
                    val nextStreak = currentStreak + 1
                    StreakUpdateResult(
                        currentStreak = nextStreak,
                        bestStreak = maxOf(bestStreak, nextStreak),
                        lastWakeDate = todayKey,
                        remainingShields = streakShieldCount.coerceAtLeast(0),
                        shieldConsumed = false
                    )
                }
                dayGap == 2 && currentStreak > 0 && streakShieldCount > 0 -> {
                    val nextStreak = currentStreak + 1
                    StreakUpdateResult(
                        currentStreak = nextStreak,
                        bestStreak = maxOf(bestStreak, nextStreak),
                        lastWakeDate = todayKey,
                        remainingShields = (streakShieldCount - 1).coerceAtLeast(0),
                        shieldConsumed = true
                    )
                }
                else -> {
                    val nextStreak = 1
                    StreakUpdateResult(
                        currentStreak = nextStreak,
                        bestStreak = maxOf(bestStreak, nextStreak),
                        lastWakeDate = todayKey,
                        remainingShields = streakShieldCount.coerceAtLeast(0),
                        shieldConsumed = false
                    )
                }
            }
        }

        fun computeUpdatedStreak(
            currentStreak: Int,
            bestStreak: Int,
            lastWakeDate: String,
            todayKey: String
        ): Triple<Int, Int, String> {
            val result = computeUpdatedStreakWithShield(
                currentStreak = currentStreak,
                bestStreak = bestStreak,
                lastWakeDate = lastWakeDate,
                todayKey = todayKey,
                streakShieldCount = 0
            )
            return Triple(result.currentStreak, result.bestStreak, result.lastWakeDate)
        }

        private fun daysBetweenDateKeys(olderKey: String, newerKey: String): Int {
            if (olderKey.isBlank() || newerKey.isBlank()) return -1
            return try {
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    isLenient = false
                }
                val olderDate = fmt.parse(olderKey) ?: return -1
                val newerDate = fmt.parse(newerKey) ?: return -1
                val diffMs = newerDate.time - olderDate.time
                kotlin.math.round(diffMs.toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).toInt()
            } catch (_: Exception) {
                -1
            }
        }

        fun calculateLevel(totalXp: Int): LevelProgress {
            val xpPerLevel = 200
            val level = (totalXp / xpPerLevel) + 1
            val currentLevelXp = totalXp % xpPerLevel
            val title = when {
                level <= 2 -> "Getting Started"
                level <= 4 -> "Early Riser"
                level <= 7 -> "Steady Starter"
                level <= 10 -> "Daily Regular"
                else -> "Morning Pro"
            }
            return LevelProgress(
                level = level,
                title = title,
                currentLevelXp = currentLevelXp,
                nextLevelXp = xpPerLevel,
                progressFraction = currentLevelXp.toFloat() / xpPerLevel.toFloat()
            )
        }

        fun buildLast7DaysConsistency(attempts: List<MissionAttemptEntity>): List<DayConsistency> {
            val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val labelFmt = SimpleDateFormat("EEE", Locale.US)
            val byDate = attempts.filter { !it.usedEmergencyDismiss }.groupBy { it.dateKey }
            val result = mutableListOf<DayConsistency>()
            for (offset in 6 downTo 0) {
                val cal = Calendar.getInstance()
                cal.add(Calendar.DAY_OF_YEAR, -offset)
                val key = keyFmt.format(cal.time)
                val label = labelFmt.format(cal.time).take(1)
                val dayAttempts = byDate[key].orEmpty()
                result.add(
                    DayConsistency(
                        dateKey = key,
                        dayLabel = label,
                        completedCount = dayAttempts.size,
                        xpEarned = dayAttempts.sumOf { it.xpEarned }
                    )
                )
            }
            return result
        }

        fun buildCurrentWeekStreak(
            attempts: List<MissionAttemptEntity>,
            nowMillis: Long = System.currentTimeMillis()
        ): List<CalendarStreakDay> {
            val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val fullFmt = SimpleDateFormat("EEEE", Locale.getDefault())
            val completedKeys = attempts
                .asSequence()
                .filter { !it.usedEmergencyDismiss }
                .map { it.dateKey }
                .toSet()

            val todayCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val todayKey = keyFmt.format(todayCal.time)
            val sundayOffset = todayCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
            val weekStart = (todayCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -sundayOffset)
            }
            val initials = listOf("S", "M", "T", "W", "T", "F", "S")
            return List(7) { idx ->
                val dayCal = (weekStart.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, idx)
                }
                val key = keyFmt.format(dayCal.time)
                val isToday = key == todayKey
                val isFuture = key > todayKey
                CalendarStreakDay(
                    dateKey = key,
                    dayInitial = initials[idx],
                    fullDayName = fullFmt.format(dayCal.time),
                    isCompleted = key in completedKeys,
                    isToday = isToday,
                    isFuture = isFuture
                )
            }
        }

        fun computeAdaptiveRecommendation(attempts: List<MissionAttemptEntity>): AdaptiveRecommendation {
            val recent = attempts.take(7)
            if (recent.isEmpty()) {
                return AdaptiveRecommendation(
                    suggestedDifficulty = MissionDifficulty.EASY,
                    headline = "Start on Easy",
                    detail = "Finish a few missions and Morrow will suggest a difficulty that fits your wake-up speed."
                )
            }
            val emergencyCount = recent.count { it.usedEmergencyDismiss }
            val avgSeconds = recent.filter { !it.usedEmergencyDismiss }.map { it.durationSeconds }.average()
            val avgSnoozes = recent.map { it.snoozeCount }.average()

            return when {
                emergencyCount >= 2 || avgSeconds > 75 -> AdaptiveRecommendation(
                    suggestedDifficulty = MissionDifficulty.EASY,
                    headline = "Try Easy difficulty",
                    detail = "Recent missions took over a minute or used Emergency Dismiss. Lighter tasks keep mornings moving."
                )
                avgSnoozes >= 1.5 -> AdaptiveRecommendation(
                    suggestedDifficulty = MissionDifficulty.MEDIUM,
                    headline = "Add a movement mission",
                    detail = "You snoozed more than once on recent alarms. Step Counter or Shake to Wake on Standard can help you get up faster."
                )
                recent.size >= 3 && avgSeconds < 30 && emergencyCount == 0 -> AdaptiveRecommendation(
                    suggestedDifficulty = MissionDifficulty.HARD,
                    headline = "Ready for Tough",
                    detail = "You have been finishing missions in under 30 seconds. Bump up to Tough for a bigger challenge and extra XP."
                )
                else -> AdaptiveRecommendation(
                    suggestedDifficulty = MissionDifficulty.MEDIUM,
                    headline = "Standard fits your pace",
                    detail = "Your recent completion times look steady. Stick with Standard for a balanced wake-up."
                )
            }
        }

        fun defaultAchievements(): List<AchievementEntity> = listOf(
            AchievementEntity(
                id = "first_dawn",
                title = "First Wake-Up",
                description = "Finish your first alarm or practice mission.",
                iconKey = "wb_twilight",
                targetCount = 1
            ),
            AchievementEntity(
                id = "three_day_rhythm",
                title = "3-Day Streak",
                description = "Complete an alarm mission 3 mornings in a row.",
                iconKey = "local_fire_department",
                targetCount = 3
            ),
            AchievementEntity(
                id = "seven_day_flow",
                title = "Full Week",
                description = "Keep your wake-up streak going for 7 days straight.",
                iconKey = "auto_awesome",
                targetCount = 7
            ),
            AchievementEntity(
                id = "mindful_anchor",
                title = "Clear Head",
                description = "Finish 3 Paced Breathing or Daily Priority missions.",
                iconKey = "self_improvement",
                targetCount = 3
            ),
            AchievementEntity(
                id = "sharp_mind",
                title = "Quick Thinker",
                description = "Complete 3 Brain missions.",
                iconKey = "psychology",
                targetCount = 3
            ),
            AchievementEntity(
                id = "out_of_bed",
                title = "Feet on the Floor",
                description = "Complete 3 Shake or Step Counter missions.",
                iconKey = "directions_walk",
                targetCount = 3
            ),
            AchievementEntity(
                id = "no_snooze",
                title = "First Ring",
                description = "Dismiss an alarm without hitting snooze.",
                iconKey = "alarm_on",
                targetCount = 1
            ),
            AchievementEntity(
                id = "explorer",
                title = "All-Rounder",
                description = "Complete at least one mission in all 5 categories.",
                iconKey = "explore",
                targetCount = 5
            )
        )

        fun defaultMorningGoals(): List<MorningGoalEntity> = listOf(
            MorningGoalEntity(
                title = "Out of bed within 5 min of alarm",
                targetDaysPerWeek = 5
            ),
            MorningGoalEntity(
                title = "Drink water before checking feeds",
                targetDaysPerWeek = 6
            )
        )
    }
}
