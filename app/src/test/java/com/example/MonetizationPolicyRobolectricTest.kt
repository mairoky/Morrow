package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdMobConfig
import com.example.data.MorrowDatabase
import com.example.data.MorrowRepository
import com.example.data.UserProfileEntity
import com.example.model.MissionCategory
import com.example.model.MissionDifficulty
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class MonetizationPolicyRobolectricTest {

    @Test
    fun `AdMobConfig defaults to official Google Test IDs and enforces banner policy gates`() {
        assertEquals(AdMobConfig.TEST_APP_ID, AdMobConfig.appId)
        assertEquals(AdMobConfig.TEST_BANNER_UNIT_ID, AdMobConfig.bannerUnitId)
        assertEquals(AdMobConfig.TEST_REWARDED_UNIT_ID, AdMobConfig.rewardedUnitId)
        assertTrue(AdMobConfig.isUsingTestIds)

        assertFalse(
            AdMobConfig.isUsingOfficialTestIds(
                appId = "ca-app-pub-1234567890123456~1111111111",
                bannerUnitId = "ca-app-pub-1234567890123456/2222222222",
                rewardedUnitId = "ca-app-pub-1234567890123456/3333333333"
            )
        )

        // Policy gates: consent required AND no active Ad-Free Pass
        assertFalse(AdMobConfig.shouldRenderBanner(canRequestAds = false, isAdFreeActive = false))
        assertFalse(AdMobConfig.shouldRenderBanner(canRequestAds = true, isAdFreeActive = true))
        assertTrue(AdMobConfig.shouldRenderBanner(canRequestAds = true, isAdFreeActive = false))
    }

    @Test
    fun `Streak Shield auto-protects a 1-day missed morning but resets on longer gaps or zero shields`() {
        // Missed 1 day (2026-12-03 -> 2026-12-05) with 2 shields -> streak saved & incremented, 1 shield left
        val saved = MorrowRepository.computeUpdatedStreakWithShield(
            currentStreak = 6,
            bestStreak = 6,
            lastWakeDate = "2026-12-03",
            todayKey = "2026-12-05",
            streakShieldCount = 2
        )
        assertTrue(saved.shieldConsumed)
        assertEquals(7, saved.currentStreak)
        assertEquals(7, saved.bestStreak)
        assertEquals(1, saved.remainingShields)

        // Missed 1 day with 0 shields -> resets to 1
        val noShield = MorrowRepository.computeUpdatedStreakWithShield(
            currentStreak = 6,
            bestStreak = 6,
            lastWakeDate = "2026-12-03",
            todayKey = "2026-12-05",
            streakShieldCount = 0
        )
        assertFalse(noShield.shieldConsumed)
        assertEquals(1, noShield.currentStreak)
        assertEquals(6, noShield.bestStreak)

        // Missed 2 full days (dayGap == 3) even with shields -> resets to 1 without wasting shield
        val longGap = MorrowRepository.computeUpdatedStreakWithShield(
            currentStreak = 6,
            bestStreak = 6,
            lastWakeDate = "2026-12-02",
            todayKey = "2026-12-05",
            streakShieldCount = 2
        )
        assertFalse(longGap.shieldConsumed)
        assertEquals(1, longGap.currentStreak)
        assertEquals(2, longGap.remainingShields)
    }

    @Test
    fun `24-Hour Ad-Free Pass stacks up to 72h cap and formats remaining duration`() {
        val now = 1_700_000_000_000L
        val firstPass = MorrowRepository.calculateExtendedAdFreeUntil(0L, now)
        assertEquals(now + MorrowRepository.AD_FREE_PASS_DURATION_MILLIS, firstPass)
        assertEquals("24h left", MorrowRepository.formatAdFreeRemaining(firstPass, now))

        // Stack 4 times -> capped at 72h from now
        var stacked = firstPass
        repeat(3) {
            stacked = MorrowRepository.calculateExtendedAdFreeUntil(stacked, now)
        }
        assertEquals(now + MorrowRepository.MAX_AD_FREE_PASS_CAP_MILLIS, stacked)
        assertNull(MorrowRepository.formatAdFreeRemaining(now - 1_000L, now))
    }

    @Test
    fun `Room v4 persists Streak Shields, Ad-Free Pass, and consumes shield on real alarm wake`() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MorrowDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = MorrowRepository(db)
            repo.ensureInitialized()

            // Grant shields up to cap of 3
            assertEquals(1, repo.grantStreakShield())
            assertEquals(2, repo.grantStreakShield())
            assertEquals(3, repo.grantStreakShield())
            assertEquals(3, repo.grantStreakShield())

            // Grant 24h Ad-Free Pass
            val now = System.currentTimeMillis()
            val until = repo.grantAdFreePass(now)
            assertTrue(until >= now + MorrowRepository.AD_FREE_PASS_DURATION_MILLIS)

            // Seed profile with lastWakeDate = 2 days ago and streak = 5
            val twoDaysAgo = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -2) }
            val twoDaysAgoKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(twoDaysAgo.time)
            db.userProfileDao().upsertProfile(
                UserProfileEntity(
                    onboardingCompleted = true,
                    currentStreak = 5,
                    bestStreak = 5,
                    lastWakeDate = twoDaysAgoKey,
                    streakShieldCount = 2,
                    adFreeUntilMillis = until
                )
            )

            // Complete real alarm mission -> consumes 1 shield, preserves & increments streak to 6
            repo.recordMissionCompletion(
                alarmId = 1,
                missionTitle = "Memory Grid",
                category = MissionCategory.BRAIN_ACTIVATION,
                difficulty = MissionDifficulty.EASY,
                durationSeconds = 20,
                snoozeCount = 0,
                usedEmergencyDismiss = false,
                isPractice = false
            )

            val updatedProfile = repo.profileFlow.first()
            assertEquals(6, updatedProfile.currentStreak)
            assertEquals(1, updatedProfile.streakShieldCount)
            assertEquals(MorrowRepository.todayDateKey(), updatedProfile.lastStreakShieldSavedDate)

            val events = repo.diagnosticEventsFlow.first()
            assertTrue(events.any { it.eventType == "STREAK_SHIELD_USED" })
        } finally {
            db.close()
        }
    }
}
