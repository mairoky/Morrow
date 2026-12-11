package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val onboardingCompleted: Boolean = false,
    val identityName: String = "MINDFUL",
    val preferredHour: Int = 6,
    val preferredMinute: Int = 45,
    val totalXp: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastWakeDate: String = "",
    val todayIntention: String = "",
    val todayIntentionDate: String = "",
    val darkModePreference: Int = 0, // 0 = Follow system, 1 = Light, 2 = Dark
    val defaultVibrate: Boolean = true,
    val holidayPauseEnabled: Boolean = false,
    val reducedMotionEnabled: Boolean = false,
    val highContrastEnabled: Boolean = false,
    val accessibleAlternativesEnabled: Boolean = false,
    val streakShieldCount: Int = 0,
    val adFreeUntilMillis: Long = 0L,
    val lastStreakShieldSavedDate: String = "",
    val rewardedAdsCompleted: Int = 0
)

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val label: String,
    val enabled: Boolean = true,
    val repeatDaysMask: Int = 0,
    val missionTypeName: String = "GUIDED_BREATHING",
    val comboId: String? = null,
    val difficultyName: String = "EASY",
    val audioModeName: String = "GENTLE_FADE",
    val snoozeMinutes: Int = 5,
    val maxSnoozes: Int = 2,
    val vibrate: Boolean = true,
    val skipUntilMillis: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "routine_items")
data class RoutineItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val durationMinutes: Int = 3,
    val identityName: String = "MINDFUL",
    val completedDate: String = "",
    val sortOrder: Int = 0
)

@Entity(tableName = "mission_attempts")
data class MissionAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val alarmId: Int? = null,
    val missionTitle: String,
    val categoryName: String,
    val difficultyName: String,
    val startedAt: Long,
    val completedAt: Long,
    val durationSeconds: Int,
    val snoozeCount: Int = 0,
    val usedEmergencyDismiss: Boolean = false,
    val isPractice: Boolean = false,
    val xpEarned: Int = 0,
    val dateKey: String
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val iconKey: String,
    val targetCount: Int,
    val currentProgress: Int = 0,
    val unlockedAt: Long? = null
)

@Entity(tableName = "morning_goals")
data class MorningGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val targetDaysPerWeek: Int = 5,
    val completedDatesCsv: String = "",
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "mission_targets")
data class MissionTargetEntity(
    @PrimaryKey val targetType: String, // "QR_BARCODE" or "PHOTO_SPOT"
    val label: String,
    val barcodeValue: String = "",
    val photoPath: String = "",
    val photoFingerprint: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_QR_BARCODE = "QR_BARCODE"
        const val TYPE_PHOTO_SPOT = "PHOTO_SPOT"
    }
}

@Entity(tableName = "diagnostic_events")
data class DiagnosticEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val eventType: String, // CRASH, BOOT_RESCHEDULE, PERMISSION_REVOKED, PERMISSION_RESTORED, ALARM_TRIGGERED, SNOOZE_RESET
    val title: String,
    val detail: String,
    val createdAt: Long = System.currentTimeMillis()
)
