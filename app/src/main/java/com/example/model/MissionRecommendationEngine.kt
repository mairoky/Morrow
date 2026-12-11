package com.example.model

import com.example.data.MissionAttemptEntity
import com.example.data.MissionTargetEntity
import com.example.data.MorningGoalEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class SmartMissionRecommendation(
    val mission: MissionType,
    val difficulty: MissionDifficulty,
    val headline: String,
    val reason: String,
    val badgeLabel: String
)

data class MorningGoalProgress(
    val completedThisWeek: Int,
    val targetDaysPerWeek: Int,
    val isDoneToday: Boolean,
    val weeklyFraction: Float
)

object MorningGoalCalculator {

    fun parseDates(csv: String): Set<String> =
        csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    fun toggleDate(csv: String, dateKey: String): Set<String> {
        val mutable = parseDates(csv).toMutableSet()
        if (dateKey in mutable) mutable.remove(dateKey) else mutable.add(dateKey)
        return mutable
    }

    fun computeProgress(
        goal: MorningGoalEntity,
        todayKey: String,
        last7DateKeys: Set<String> = buildLast7DateKeys(todayKey)
    ): MorningGoalProgress {
        val dates = parseDates(goal.completedDatesCsv)
        val completedThisWeek = dates.count { it in last7DateKeys }
        val target = goal.targetDaysPerWeek.coerceIn(1, 7)
        return MorningGoalProgress(
            completedThisWeek = completedThisWeek,
            targetDaysPerWeek = target,
            isDoneToday = todayKey in dates,
            weeklyFraction = (completedThisWeek.toFloat() / target.toFloat()).coerceIn(0f, 1f)
        )
    }

    fun computeStreak(dates: Set<String>, todayKey: String): Int {
        if (dates.isEmpty()) return 0
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        runCatching { fmt.parse(todayKey)?.let { cal.time = it } }

        // Allow streak to stay alive if checked in today OR yesterday
        var key = fmt.format(cal.time)
        if (key !in dates) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            key = fmt.format(cal.time)
            if (key !in dates) return 0
        }

        var streak = 0
        while (key in dates) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
            key = fmt.format(cal.time)
        }
        return streak
    }

    fun buildLast7DateKeys(todayKey: String): Set<String> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        runCatching { fmt.parse(todayKey)?.let { cal.time = it } }
        val keys = mutableSetOf<String>()
        repeat(7) {
            keys.add(fmt.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return keys
    }
}

/**
 * Honest on-device recommendation engine driven strictly by local wake-up history,
 * snooze behavior, saved camera targets, and morning goal adherence.
 */
object MissionRecommendationEngine {

    fun recommend(
        identity: MorningIdentity,
        attempts: List<MissionAttemptEntity>,
        goals: List<MorningGoalEntity>,
        targets: List<MissionTargetEntity>,
        todayKey: String
    ): SmartMissionRecommendation {
        val recent = attempts.take(7)
        val hasQrTarget = targets.any {
            it.targetType == MissionTargetEntity.TYPE_QR_BARCODE && it.barcodeValue.isNotBlank()
        }
        val hasPhotoTarget = targets.any {
            it.targetType == MissionTargetEntity.TYPE_PHOTO_SPOT && it.photoFingerprint.isNotBlank()
        }

        val snoozeTotal = recent.sumOf { it.snoozeCount }
        val emergencyCount = recent.count { it.usedEmergencyDismiss }
        val validDurations = recent.filter { !it.usedEmergencyDismiss }.map { it.durationSeconds }
        val avgDuration = if (validDurations.isNotEmpty()) validDurations.average() else 35.0

        val suggestedDifficulty = when {
            emergencyCount >= 2 || avgDuration > 75.0 -> MissionDifficulty.EASY
            recent.size >= 3 && avgDuration < 28.0 && emergencyCount == 0 -> MissionDifficulty.HARD
            recent.size >= 2 -> MissionDifficulty.MEDIUM
            else -> MissionDifficulty.EASY
        }

        // 1. Heavy snoozing -> recommend getting physically out of bed
        if (snoozeTotal >= 2) {
            val outOfBedMission = when {
                hasQrTarget -> MissionType.QR_SCAN
                hasPhotoTarget -> MissionType.PHOTO_MATCH
                else -> MissionType.QR_SCAN
            }
            return SmartMissionRecommendation(
                mission = outOfBedMission,
                difficulty = suggestedDifficulty,
                headline = "Beat snoozing with ${outOfBedMission.title}",
                reason = "You snoozed $snoozeTotal times in your last ${recent.size} alarms. Walking to another room stops repeat snoozes.",
                badgeLabel = "Anti-Snooze Pick"
            )
        }

        // 2. Frequent emergency stops -> recommend a gentle, reliable reset
        if (emergencyCount >= 2) {
            return SmartMissionRecommendation(
                mission = MissionType.GUIDED_BREATHING,
                difficulty = MissionDifficulty.EASY,
                headline = "Keep mornings smooth with Paced Breathing",
                reason = "Recent alarms used Emergency Dismiss. A short Easy mission helps rebuild a steady habit without friction.",
                badgeLabel = "Steady Reset"
            )
        }

        // 3. Saved camera target that hasn't been used recently -> encourage trying it
        val recentTitles = recent.map { it.missionTitle }.toSet()
        if (hasPhotoTarget && MissionType.PHOTO_MATCH.title !in recentTitles) {
            return SmartMissionRecommendation(
                mission = MissionType.PHOTO_MATCH,
                difficulty = suggestedDifficulty,
                headline = "Put your saved Photo Spot to work",
                reason = "You already saved a morning spot photo. Pair it with tomorrow's alarm to get out of bed on the first ring.",
                badgeLabel = "Ready to Use"
            )
        }
        if (hasQrTarget && MissionType.QR_SCAN.title !in recentTitles) {
            return SmartMissionRecommendation(
                mission = MissionType.QR_SCAN,
                difficulty = suggestedDifficulty,
                headline = "Use your saved QR / Barcode tomorrow",
                reason = "Your wake-up code is ready to scan. Scanning it in another room gets you upright right away.",
                badgeLabel = "Ready to Use"
            )
        }

        // 4. Morning goals falling behind -> pair alarm with Daily Priority
        val activeGoalsBehind = goals.any { goal ->
            val progress = MorningGoalCalculator.computeProgress(goal, todayKey)
            !progress.isDoneToday && progress.weeklyFraction < 0.5f
        }
        if (activeGoalsBehind && MissionType.DAILY_INTENTION.title !in recentTitles) {
            return SmartMissionRecommendation(
                mission = MissionType.DAILY_INTENTION,
                difficulty = MissionDifficulty.EASY,
                headline = "Anchor your Morning Goals on wake-up",
                reason = "Setting today's top priority right as your alarm turns off makes it easier to follow through on your weekly goals.",
                badgeLabel = "Goal Alignment"
            )
        }

        // 5. Explore an untried category for variety & All-Rounder badge
        val triedCategories = attempts.filter { !it.usedEmergencyDismiss }.map { it.categoryName }.toSet()
        val untriedCategory = MissionCategory.entries.firstOrNull { it.name !in triedCategories }
        if (untriedCategory != null && attempts.isNotEmpty()) {
            val pick = MissionType.entries.first { it.category == untriedCategory }
            return SmartMissionRecommendation(
                mission = pick,
                difficulty = suggestedDifficulty,
                headline = "Try something fresh: ${pick.title}",
                reason = "You haven't tried a ${untriedCategory.displayName} mission yet. Mixing categories keeps your brain alert.",
                badgeLabel = "Fresh Category"
            )
        }

        // 6. Default personalized pick for the user's selected wake-up style
        val fallback = identity.recommendedMissions.first()
        return SmartMissionRecommendation(
            mission = fallback,
            difficulty = suggestedDifficulty,
            headline = "${fallback.title} on ${suggestedDifficulty.displayName}",
            reason = "Matched to your ${identity.displayName} style and recent wake-up pace.",
            badgeLabel = "For Your Style"
        )
    }
}
