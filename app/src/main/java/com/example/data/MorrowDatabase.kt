package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        AlarmEntity::class,
        RoutineItemEntity::class,
        MissionAttemptEntity::class,
        AchievementEntity::class,
        MorningGoalEntity::class,
        MissionTargetEntity::class,
        DiagnosticEventEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class MorrowDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun alarmDao(): AlarmDao
    abstract fun routineDao(): RoutineDao
    abstract fun missionAttemptDao(): MissionAttemptDao
    abstract fun achievementDao(): AchievementDao
    abstract fun morningGoalDao(): MorningGoalDao
    abstract fun missionTargetDao(): MissionTargetDao
    abstract fun diagnosticEventDao(): DiagnosticEventDao

    companion object {
        @Volatile
        private var INSTANCE: MorrowDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN holidayPauseEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE alarms ADD COLUMN skipUntilMillis INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN reducedMotionEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN highContrastEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN accessibleAlternativesEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS morning_goals (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        targetDaysPerWeek INTEGER NOT NULL,
                        completedDatesCsv TEXT NOT NULL,
                        currentStreak INTEGER NOT NULL,
                        bestStreak INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS mission_targets (
                        targetType TEXT PRIMARY KEY NOT NULL,
                        label TEXT NOT NULL,
                        barcodeValue TEXT NOT NULL,
                        photoPath TEXT NOT NULL,
                        photoFingerprint TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS diagnostic_events (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        eventType TEXT NOT NULL,
                        title TEXT NOT NULL,
                        detail TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN streakShieldCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN adFreeUntilMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN lastStreakShieldSavedDate TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN rewardedAdsCompleted INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): MorrowDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MorrowDatabase::class.java,
                    "morrow_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
