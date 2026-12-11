package com.example

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.BootReceiver
import com.example.alarm.DigitalAlarmTonePlayer
import com.example.data.AlarmEntity
import com.example.data.MissionAttemptEntity
import com.example.data.MissionTargetEntity
import com.example.data.MorningGoalEntity
import com.example.data.MorrowDatabase
import com.example.data.MorrowRepository
import com.example.diagnostics.LocalCrashReporter
import com.example.diagnostics.OemReliabilityInspector
import com.example.missions.PhotoSpotMatcher
import com.example.model.MissionCategory
import com.example.model.MissionDifficulty
import com.example.model.MissionRecommendationEngine
import com.example.model.MissionType
import com.example.model.MorningGoalCalculator
import com.example.model.MorningIdentity
import com.example.model.WakeAudioMode
import com.example.model.WeekDayMask
import com.example.model.formatRelativeAlarmDay
import com.example.ui.components.CurvedWheelMath
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MorrowFeatureRobolectricTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `curved wheel math wraps circular indices and converts 12h and 24h accurately`() {
        assertEquals(11, CurvedWheelMath.wrapIndex(-1, 12))
        assertEquals(0, CurvedWheelMath.wrapIndex(12, 12))
        assertEquals(59, CurvedWheelMath.wrapIndex(-1, 60))
        assertEquals(5, CurvedWheelMath.wrapIndex(65, 60))

        // Midnight, noon, morning, evening round-trips
        for (h24 in 0..23) {
            val (h12, isPm) = CurvedWheelMath.from24Hour(h24)
            assertTrue(h12 in 1..12)
            assertEquals(h24, CurvedWheelMath.to24Hour(h12, isPm))
        }
        assertEquals(12 to false, CurvedWheelMath.from24Hour(0))
        assertEquals(12 to true, CurvedWheelMath.from24Hour(12))

        // Focal point has zero curve bend, full opacity, and full scale
        assertEquals(0f, CurvedWheelMath.arcOutwardFactor(0f), 0.001f)
        assertTrue(CurvedWheelMath.arcOutwardFactor(3f) > CurvedWheelMath.arcOutwardFactor(1f))
        assertEquals(1f, CurvedWheelMath.slotAlpha(0f), 0.001f)
        assertTrue(CurvedWheelMath.slotAlpha(2.5f) < CurvedWheelMath.slotAlpha(0f))
        assertEquals(1f, CurvedWheelMath.slotScale(0f), 0.001f)
        assertTrue(CurvedWheelMath.slotScale(2f) < 1f)
    }

    @Test
    fun `digital alarm tone synthesizer produces non-silent audio for every mode`() {
        WakeAudioMode.entries.forEach { mode ->
            val pcm = DigitalAlarmTonePlayer.synthesizeLoopSamples(mode)
            assertTrue("Samples should be non-empty for $mode", pcm.size > 20_000)
            val peakAmplitude = pcm.maxOf { kotlin.math.abs(it.toInt()) }
            assertTrue("Waveform for $mode should have audible amplitude", peakAmplitude > 3_000)
        }
    }

    @Test
    fun `weekly calendar streak strip maps Sunday to Saturday and marks completed days`() {
        // Wednesday Dec 2, 2026
        val wednesday = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 2, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sunKey = keyFmt.format((wednesday.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -3) }.time)
        val monKey = keyFmt.format((wednesday.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -2) }.time)
        val tueKey = keyFmt.format((wednesday.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }.time)

        val attempts = listOf(
            sampleAttempt(dateKey = sunKey, emergency = false),
            sampleAttempt(dateKey = monKey, emergency = false),
            sampleAttempt(dateKey = tueKey, emergency = true) // emergency dismiss should not count
        )

        val week = MorrowRepository.buildCurrentWeekStreak(attempts, wednesday.timeInMillis)
        assertEquals(7, week.size)
        assertEquals(listOf("S", "M", "T", "W", "T", "F", "S"), week.map { it.dayInitial })
        assertTrue(week[0].isCompleted) // Sun
        assertTrue(week[1].isCompleted) // Mon
        assertFalse(week[2].isCompleted) // Tue (emergency dismiss)
        assertTrue(week[3].isToday) // Wed
        assertTrue(week[4].isFuture) // Thu
    }

    @Test
    fun `formatRelativeAlarmDay returns Today, Tomorrow, and weekday labels`() {
        val base = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 2, 21, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val sameDay = (base.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 22) }.timeInMillis
        val nextDay = (base.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
        val inThreeDays = (base.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 3) }.timeInMillis

        assertEquals("Today", formatRelativeAlarmDay(sameDay, base.timeInMillis))
        assertEquals("Tomorrow", formatRelativeAlarmDay(nextDay, base.timeInMillis))
        assertNotEquals("Today", formatRelativeAlarmDay(inThreeDays, base.timeInMillis))
        assertNotEquals("Tomorrow", formatRelativeAlarmDay(inThreeDays, base.timeInMillis))
    }

    @Test
    fun `BootReceiver logs recovery events for boot, timezone change, and permission change`() = runBlocking {
        val db = MorrowDatabase.getInstance(app)
        val repo = MorrowRepository(db)
        repo.ensureInitialized()
        repo.clearDiagnosticEvents()
        repo.saveAlarm(
            AlarmEntity(
                hour = 7,
                minute = 15,
                label = "Recovery Test",
                enabled = true,
                repeatDaysMask = WeekDayMask.WEEKDAYS,
                missionTypeName = MissionType.MEMORY_SEQUENCE.name,
                audioModeName = WakeAudioMode.DIGITAL_BEEP.name
            )
        )

        val receiver = BootReceiver()
        receiver.handleSystemRecovery(app, Intent.ACTION_BOOT_COMPLETED)
        receiver.handleSystemRecovery(app, Intent.ACTION_TIMEZONE_CHANGED)
        receiver.handleSystemRecovery(app, BootReceiver.ACTION_EXACT_ALARM_PERMISSION_CHANGED)

        val events = repo.diagnosticEventsFlow.first()
        val types = events.map { it.eventType }
        assertTrue("Expected BOOT_RESCHEDULE in $types", "BOOT_RESCHEDULE" in types)
        assertTrue("Expected TIME_CHANGED in $types", "TIME_CHANGED" in types)
        assertTrue(
            "Expected PERMISSION_RESTORED or PERMISSION_REVOKED in $types",
            "PERMISSION_RESTORED" in types || "PERMISSION_REVOKED" in types
        )
    }

    @Test
    fun `OEM guide tailors manufacturer steps and health inspector runs safely`() {
        val samsung = OemReliabilityInspector.guideForManufacturer("samsung")
        val xiaomi = OemReliabilityInspector.guideForManufacturer("Xiaomi")
        val onePlus = OemReliabilityInspector.guideForManufacturer("OnePlus")
        val pixel = OemReliabilityInspector.guideForManufacturer("Google")
        val generic = OemReliabilityInspector.guideForManufacturer("UnknownBrand")

        assertTrue(samsung.steps.any { it.contains("Unrestricted", ignoreCase = true) })
        assertTrue(xiaomi.steps.any { it.contains("Autostart", ignoreCase = true) })
        assertTrue(onePlus.steps.any { it.contains("background", ignoreCase = true) })
        assertEquals("Google Pixel", pixel.manufacturerLabel)
        assertTrue(generic.steps.isNotEmpty())

        val health = OemReliabilityInspector.inspectHealth(app)
        assertEquals(4, health.totalChecks)
        assertTrue(health.readyCount in 0..4)
    }

    @Test
    fun `LocalCrashReporter persists, drains, and formats shareable reliability report`() {
        LocalCrashReporter.drainPendingCrashes(app) // clean slate
        LocalCrashReporter.recordCrashSynchronously(
            app,
            "main",
            IllegalStateException("Synthetic beta crash test")
        )
        val drained = LocalCrashReporter.drainPendingCrashes(app)
        assertEquals(1, drained.size)
        assertTrue(drained.first().title.contains("IllegalStateException"))
        assertTrue(drained.first().detail.contains("Synthetic beta crash test"))

        // Second drain should be empty after cleanup
        assertTrue(LocalCrashReporter.drainPendingCrashes(app).isEmpty())

        val health = OemReliabilityInspector.inspectHealth(app)
        val report = LocalCrashReporter.formatReliabilityReport(
            health = health,
            oemGuide = OemReliabilityInspector.guideForManufacturer("Google"),
            activeAlarmCount = 2,
            events = emptyList()
        )
        assertTrue(report.contains("Morrow Private Beta Reliability Report"))
        assertTrue(report.contains("Enabled Alarms: 2"))
        assertTrue(report.contains("Google Pixel"))
    }

    @Test
    fun `PhotoSpotMatcher verifies barcodes and distinguishes matching vs different scenes`() {
        assertTrue(PhotoSpotMatcher.matchesBarcode("MORROW-HALLWAY-1", "MORROW-HALLWAY-1"))
        assertFalse(PhotoSpotMatcher.matchesBarcode("MORROW-HALLWAY-1", "OTHER-CODE"))
        assertTrue(PhotoSpotMatcher.matchesBarcode("", "ANY-SCANNED-CODE"))
        assertFalse(PhotoSpotMatcher.matchesBarcode("", "   "))

        val sceneA = createGradientBitmap(brightShift = 0, horizontal = true)
        val sceneABrighter = createGradientBitmap(brightShift = 28, horizontal = true)
        val sceneDifferent = createGradientBitmap(brightShift = 0, horizontal = false)
        val pitchBlack = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.BLACK)
        }

        val fpA = PhotoSpotMatcher.extractFingerprint(sceneA)
        val fpABrighter = PhotoSpotMatcher.extractFingerprint(sceneABrighter)
        val fpDifferent = PhotoSpotMatcher.extractFingerprint(sceneDifferent)
        val fpBlack = PhotoSpotMatcher.extractFingerprint(pitchBlack)

        val sameScore = PhotoSpotMatcher.compareFingerprints(fpA, fpABrighter)
        val diffScore = PhotoSpotMatcher.compareFingerprints(fpA, fpDifferent)

        assertTrue(
            "Similar brightness-shifted scene ($sameScore) should pass Hard threshold",
            sameScore >= PhotoSpotMatcher.thresholdFor(MissionDifficulty.HARD)
        )
        assertTrue(
            "Distinct scene ($diffScore) should score well below Easy threshold",
            diffScore < PhotoSpotMatcher.thresholdFor(MissionDifficulty.EASY)
        )
        assertTrue(PhotoSpotMatcher.isClearScene(fpA))
        assertFalse(PhotoSpotMatcher.isClearScene(fpBlack))
    }

    @Test
    fun `MorningGoalCalculator and MissionRecommendationEngine drive adaptive retention`() {
        val today = "2026-12-03"
        val toggled = MorningGoalCalculator.toggleDate("2026-12-01,2026-12-02", today)
        assertEquals(3, toggled.size)
        assertEquals(3, MorningGoalCalculator.computeStreak(toggled, today))

        val goal = MorningGoalEntity(
            id = 1,
            title = "Sunlight walk",
            targetDaysPerWeek = 5,
            completedDatesCsv = toggled.joinToString(",")
        )
        val progress = MorningGoalCalculator.computeProgress(goal, today)
        assertTrue(progress.isDoneToday)
        assertEquals(3, progress.completedThisWeek)

        // Heavy snoozer -> QR Scan recommendation
        val snoozyAttempts = List(3) {
            sampleAttempt(dateKey = today, snoozeCount = 2)
        }
        val snoozeRec = MissionRecommendationEngine.recommend(
            identity = MorningIdentity.MINDFUL,
            attempts = snoozyAttempts,
            goals = listOf(goal),
            targets = emptyList(),
            todayKey = today
        )
        assertEquals(MissionType.QR_SCAN, snoozeRec.mission)

        // Frequent emergency stops -> Gentle breathing on Easy
        val emergencyAttempts = List(2) {
            sampleAttempt(dateKey = today, emergency = true)
        }
        val gentleRec = MissionRecommendationEngine.recommend(
            identity = MorningIdentity.ACHIEVER,
            attempts = emergencyAttempts,
            goals = emptyList(),
            targets = emptyList(),
            todayKey = today
        )
        assertEquals(MissionType.GUIDED_BREATHING, gentleRec.mission)
        assertEquals(MissionDifficulty.EASY, gentleRec.difficulty)

        // Saved photo target not used yet -> Photo Spot Match
        val photoTarget = MissionTargetEntity(
            targetType = MissionTargetEntity.TYPE_PHOTO_SPOT,
            label = "Kitchen Coffee Counter",
            photoPath = "/tmp/ref.jpg",
            photoFingerprint = "0.5,0.5"
        )
        val photoRec = MissionRecommendationEngine.recommend(
            identity = MorningIdentity.MINDFUL,
            attempts = emptyList(),
            goals = emptyList(),
            targets = listOf(photoTarget),
            todayKey = today
        )
        assertEquals(MissionType.PHOTO_MATCH, photoRec.mission)
    }

    private fun sampleAttempt(
        dateKey: String,
        snoozeCount: Int = 0,
        emergency: Boolean = false
    ) = MissionAttemptEntity(
        alarmId = 1,
        missionTitle = "Memory Grid",
        categoryName = MissionCategory.BRAIN_ACTIVATION.name,
        difficultyName = MissionDifficulty.MEDIUM.name,
        startedAt = 1000L,
        completedAt = 25000L,
        durationSeconds = 24,
        snoozeCount = snoozeCount,
        usedEmergencyDismiss = emergency,
        isPractice = false,
        xpEarned = if (emergency) 0 else 55,
        dateKey = dateKey
    )

    private fun createGradientBitmap(brightShift: Int, horizontal: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        for (y in 0 until 32) {
            for (x in 0 until 32) {
                val r: Int
                val g: Int
                val b: Int
                if (horizontal) {
                    r = (20 + x * 6 + brightShift).coerceIn(0, 255)
                    g = (40 + y * 6 + brightShift).coerceIn(0, 255)
                    b = (210 - x * 5 + brightShift).coerceIn(0, 255)
                } else {
                    r = (235 - x * 6).coerceIn(0, 255)
                    g = (220 - y * 6).coerceIn(0, 255)
                    b = (25 + x * 5).coerceIn(0, 255)
                }
                bmp.setPixel(x, y, Color.rgb(r, g, b))
            }
        }
        return bmp
    }
}
