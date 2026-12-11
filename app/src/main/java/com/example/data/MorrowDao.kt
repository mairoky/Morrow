package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC")
    fun observeAllAlarms(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE enabled = 1 ORDER BY hour ASC, minute ASC")
    suspend fun getEnabledAlarmsOnce(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id")
    suspend fun getAlarmById(id: Int): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarm(alarm: AlarmEntity): Long

    @Update
    suspend fun updateAlarm(alarm: AlarmEntity)

    @Delete
    suspend fun deleteAlarm(alarm: AlarmEntity)

    @Query("UPDATE alarms SET enabled = :enabled WHERE id = :id")
    suspend fun setAlarmEnabled(id: Int, enabled: Boolean)

    @Query("UPDATE alarms SET skipUntilMillis = :skipUntilMillis WHERE id = :id")
    suspend fun setAlarmSkipUntil(id: Int, skipUntilMillis: Long)
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routine_items ORDER BY sortOrder ASC, id ASC")
    fun observeRoutineItems(): Flow<List<RoutineItemEntity>>

    @Query("SELECT COUNT(*) FROM routine_items")
    suspend fun countItems(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: RoutineItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<RoutineItemEntity>)

    @Update
    suspend fun updateItem(item: RoutineItemEntity)

    @Delete
    suspend fun deleteItem(item: RoutineItemEntity)

    @Query("DELETE FROM routine_items")
    suspend fun clearAll()
}

@Dao
interface MissionAttemptDao {
    @Query("SELECT * FROM mission_attempts ORDER BY completedAt DESC LIMIT 50")
    fun observeRecentAttempts(): Flow<List<MissionAttemptEntity>>

    @Query("SELECT * FROM mission_attempts ORDER BY completedAt DESC")
    suspend fun getAllAttemptsOnce(): List<MissionAttemptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: MissionAttemptEntity): Long
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements ORDER BY unlockedAt DESC, targetCount ASC")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAllOnce(): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(achievements: List<AchievementEntity>)

    @Update
    suspend fun updateAll(achievements: List<AchievementEntity>)
}

@Dao
interface MorningGoalDao {
    @Query("SELECT * FROM morning_goals ORDER BY createdAt ASC")
    fun observeGoals(): Flow<List<MorningGoalEntity>>

    @Query("SELECT COUNT(*) FROM morning_goals")
    suspend fun countGoals(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: MorningGoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoals(goals: List<MorningGoalEntity>)

    @Update
    suspend fun updateGoal(goal: MorningGoalEntity)

    @Delete
    suspend fun deleteGoal(goal: MorningGoalEntity)
}

@Dao
interface MissionTargetDao {
    @Query("SELECT * FROM mission_targets ORDER BY targetType ASC")
    fun observeTargets(): Flow<List<MissionTargetEntity>>

    @Query("SELECT * FROM mission_targets WHERE targetType = :type")
    suspend fun getTargetOnce(type: String): MissionTargetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTarget(target: MissionTargetEntity)

    @Query("DELETE FROM mission_targets WHERE targetType = :type")
    suspend fun deleteTarget(type: String)
}

@Dao
interface DiagnosticEventDao {
    @Query("SELECT * FROM diagnostic_events ORDER BY createdAt DESC LIMIT 80")
    fun observeEvents(): Flow<List<DiagnosticEventEntity>>

    @Query("SELECT * FROM diagnostic_events ORDER BY createdAt DESC LIMIT 80")
    suspend fun getRecentEventsOnce(): List<DiagnosticEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: DiagnosticEventEntity): Long

    @Query("DELETE FROM diagnostic_events")
    suspend fun clearAll()
}
