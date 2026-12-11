package com.example

import android.app.AlarmManager
import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.AlarmForegroundService
import com.example.alarm.AlarmPayload
import com.example.alarm.AlarmReceiver
import com.example.alarm.AlarmScheduler
import com.example.alarm.AlarmWakeLockManager
import com.example.alarm.AndroidAlarmScheduler
import com.example.alarm.WakeLockPhase
import com.example.data.AlarmEntity
import com.example.missions.MissionContentBank
import com.example.model.MissionDifficulty
import com.example.model.MissionType
import com.example.model.WakeAudioMode
import com.example.model.WeekDayMask
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AlarmSchedulerRobolectricTest {

    private lateinit var app: Application
    private lateinit var alarmManager: AlarmManager

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        AlarmWakeLockManager.release()
        AlarmForegroundService.isRunning = false
        AlarmReceiver.schedulerFactory = { context -> AndroidAlarmScheduler(context) }
    }

    @After
    fun tearDown() {
        AlarmWakeLockManager.release()
        AlarmForegroundService.isRunning = false
        AlarmReceiver.schedulerFactory = { context -> AndroidAlarmScheduler(context) }
    }

    @Test
    fun `schedule primary alarm registers exact AlarmClock with mission extras`() {
        val mondayMorning = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 30, 6, 0, 0) // Monday 6:00 AM
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val scheduler = AndroidAlarmScheduler(app) { mondayMorning }
        val alarm = AlarmEntity(
            id = 42,
            hour = 6,
            minute = 30,
            label = "Sunrise Math",
            enabled = true,
            repeatDaysMask = WeekDayMask.WEEKDAYS,
            missionTypeName = MissionType.MATH_SOLVE.name,
            comboId = "productive_morning",
            difficultyName = MissionDifficulty.MEDIUM.name,
            audioModeName = WakeAudioMode.GENTLE_FADE.name
        )

        val scheduledTime = scheduler.schedule(alarm)
        assertNotNull(scheduledTime)

        val expectedTrigger = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 30, 6, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals(expectedTrigger, scheduledTime)

        val shadowAlarmManager = Shadows.shadowOf(alarmManager)
        val scheduled = requireNotNull(shadowAlarmManager.nextScheduledAlarm)
        assertEquals(expectedTrigger, scheduled.triggerAtMs)

        val intent = Shadows.shadowOf(scheduled.operation).savedIntent
        assertEquals(AlarmScheduler.ACTION_TRIGGER_ALARM, intent.action)
        assertEquals(42, intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1))
        assertEquals(MissionType.MATH_SOLVE.name, intent.getStringExtra(AlarmScheduler.EXTRA_MISSION_TYPE))
        assertEquals("productive_morning", intent.getStringExtra(AlarmScheduler.EXTRA_COMBO_ID))
    }

    @Test
    fun `scheduleSnooze uses isolated PendingIntent channel and preserves primary alarm`() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 30, 6, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val scheduler = AndroidAlarmScheduler(app) { now }
        val alarm = AlarmEntity(
            id = 7,
            hour = 6,
            minute = 30,
            label = "Weekday Focus",
            enabled = true,
            repeatDaysMask = WeekDayMask.WEEKDAYS,
            snoozeMinutes = 5
        )

        // Schedule primary alarm (next matching weekday = Tuesday 6:30 AM)
        val primaryTime = scheduler.schedule(alarm)
        assertNotNull(primaryTime)

        // Schedule snooze (+5 minutes)
        val snoozeTime = scheduler.scheduleSnooze(alarm, nextSnoozeCount = 1)
        assertEquals(now + TimeUnit.MINUTES.toMillis(5), snoozeTime)

        val shadowAlarmManager = Shadows.shadowOf(alarmManager)
        assertEquals(2, shadowAlarmManager.scheduledAlarms.size)

        val snoozeBroadcast = shadowAlarmManager.scheduledAlarms
            .map { Shadows.shadowOf(it.operation).savedIntent }
            .firstOrNull { it.action == AlarmScheduler.ACTION_TRIGGER_SNOOZE }
        assertNotNull(snoozeBroadcast)
        assertEquals(1, snoozeBroadcast!!.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, -1))

        // Cancelling snooze must NOT remove the primary repeating alarm
        scheduler.cancelSnooze(alarm.id)
        assertEquals(1, shadowAlarmManager.scheduledAlarms.size)
        val remainingIntent = Shadows.shadowOf(shadowAlarmManager.scheduledAlarms.first().operation).savedIntent
        assertEquals(AlarmScheduler.ACTION_TRIGGER_ALARM, remainingIntent.action)
    }

    @Test
    fun `skipNextOccurrence advances repeating alarm to the following scheduled day`() {
        val monday600 = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 30, 6, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val monday630 = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 30, 6, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val tuesday630 = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 1, 6, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val scheduler = AndroidAlarmScheduler(app) { monday600 }
        val skippedAlarm = AlarmEntity(
            id = 11,
            hour = 6,
            minute = 30,
            label = "Daily Calm",
            enabled = true,
            repeatDaysMask = WeekDayMask.WEEKDAYS,
            skipUntilMillis = monday630
        )

        val nextTrigger = scheduler.schedule(skippedAlarm)
        assertEquals(tuesday630, nextTrigger)
    }

    @Test
    fun `skipNextOccurrence on one-time alarm cancels pending trigger and returns null`() {
        val monday600 = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 30, 6, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val monday630 = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 30, 6, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val scheduler = AndroidAlarmScheduler(app) { monday600 }
        val oneTime = AlarmEntity(
            id = 15,
            hour = 6,
            minute = 30,
            label = "Early Flight",
            enabled = true,
            repeatDaysMask = 0
        )

        assertNotNull(scheduler.schedule(oneTime))
        assertEquals(1, Shadows.shadowOf(alarmManager).scheduledAlarms.size)

        val skippedResult = scheduler.schedule(oneTime.copy(skipUntilMillis = monday630))
        assertNull(skippedResult)
        assertEquals(0, Shadows.shadowOf(alarmManager).scheduledAlarms.size)
    }

    @Test
    fun `holidayPause cancels all enabled alarms and resume restores them`() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 30, 5, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val scheduler = AndroidAlarmScheduler(app) { now }
        val alarms = listOf(
            AlarmEntity(id = 1, hour = 6, minute = 30, label = "Wake", enabled = true, repeatDaysMask = WeekDayMask.WEEKDAYS),
            AlarmEntity(id = 2, hour = 8, minute = 0, label = "Weekend", enabled = true, repeatDaysMask = WeekDayMask.WEEKENDS)
        )

        scheduler.rescheduleAll(alarms, holidayPaused = false)
        assertEquals(2, Shadows.shadowOf(alarmManager).scheduledAlarms.size)

        scheduler.rescheduleAll(alarms, holidayPaused = true)
        assertEquals(0, Shadows.shadowOf(alarmManager).scheduledAlarms.size)

        scheduler.rescheduleAll(alarms, holidayPaused = false)
        assertEquals(2, Shadows.shadowOf(alarmManager).scheduledAlarms.size)
    }

    @Test
    fun `alarmReceiver acquires TRIGGER_HANDOFF WakeLock and starts AlarmForegroundService`() {
        val receiver = AlarmReceiver()
        val triggerIntent = Intent(app, AlarmReceiver::class.java).apply {
            action = AlarmScheduler.ACTION_TRIGGER_ALARM
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, -1) // avoids async Room lookup in unit test
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, "Weekday Wake")
            putExtra(AlarmScheduler.EXTRA_MISSION_TYPE, MissionType.VOCAB_CHALLENGE.name)
            putExtra(AlarmScheduler.EXTRA_DIFFICULTY, MissionDifficulty.HARD.name)
            putExtra(AlarmScheduler.EXTRA_AUDIO_MODE, WakeAudioMode.MORNING_CHIME.name)
            putExtra(AlarmScheduler.EXTRA_IS_TEST, true)
        }

        receiver.onReceive(app, triggerIntent)

        assertTrue(AlarmWakeLockManager.isHeld())
        assertEquals(WakeLockPhase.TRIGGER_HANDOFF, AlarmWakeLockManager.currentPhase())
        val startedService = Shadows.shadowOf(app).nextStartedService
        assertNotNull(startedService)
        assertEquals(AlarmForegroundService::class.java.name, startedService.component?.className)
        assertEquals(AlarmForegroundService.ACTION_START, startedService.action)
        assertEquals(MissionType.VOCAB_CHALLENGE.name, startedService.getStringExtra(AlarmScheduler.EXTRA_MISSION_TYPE))
        assertEquals(MissionDifficulty.HARD.name, startedService.getStringExtra(AlarmScheduler.EXTRA_DIFFICULTY))
        assertEquals(WakeAudioMode.MORNING_CHIME.name, startedService.getStringExtra(AlarmScheduler.EXTRA_AUDIO_MODE))
    }

    @Test
    fun `alarmReceiver snooze resets dedicated snooze channel and releases WakeLock when service is idle`() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 30, 6, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val fixedScheduler = AndroidAlarmScheduler(app) { now }
        AlarmReceiver.schedulerFactory = { fixedScheduler }

        val alarm = AlarmEntity(
            id = 21,
            hour = 6,
            minute = 30,
            label = "Morning Run",
            enabled = true,
            repeatDaysMask = WeekDayMask.WEEKDAYS,
            snoozeMinutes = 7,
            maxSnoozes = 3
        )
        // Schedule primary repeating alarm first
        assertNotNull(fixedScheduler.schedule(alarm))

        val payload = AlarmPayload.fromEntity(alarm, snoozeCount = 0)
        val snoozeIntent = AlarmScheduler.buildSnoozeActionIntent(app, payload)

        // Service is idle, so WakeLock must be released immediately after resetting AlarmManager
        AlarmForegroundService.isRunning = false
        AlarmReceiver().onReceive(app, snoozeIntent)

        assertFalse(AlarmWakeLockManager.isHeld())
        assertEquals(WakeLockPhase.IDLE, AlarmWakeLockManager.currentPhase())

        val scheduledAlarms = Shadows.shadowOf(alarmManager).scheduledAlarms
        assertEquals(2, scheduledAlarms.size)

        val snoozeScheduled = scheduledAlarms.firstOrNull {
            Shadows.shadowOf(it.operation).savedIntent.action == AlarmScheduler.ACTION_TRIGGER_SNOOZE
        }
        assertNotNull(snoozeScheduled)
        assertEquals(now + TimeUnit.MINUTES.toMillis(7), snoozeScheduled!!.triggerAtMs)
        val savedSnoozeIntent = Shadows.shadowOf(snoozeScheduled.operation).savedIntent
        assertEquals(21, savedSnoozeIntent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1))
        assertEquals(1, savedSnoozeIntent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, -1))
    }

    @Test
    fun `alarmReceiver snooze hands off WakeLock to running service stop and releases during snooze interval`() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 30, 6, 35, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val fixedScheduler = AndroidAlarmScheduler(app) { now }
        AlarmReceiver.schedulerFactory = { fixedScheduler }

        val payload = AlarmPayload(
            alarmId = 31,
            label = "Standup Prep",
            missionTypeName = MissionType.MATH_SOLVE.name,
            comboId = null,
            difficultyName = MissionDifficulty.MEDIUM.name,
            audioModeName = WakeAudioMode.GENTLE_FADE.name,
            vibrate = false,
            snoozeMinutes = 5,
            maxSnoozes = 3,
            snoozeCount = 1,
            isTest = true
        )

        // Start foreground service first (simulating an actively ringing alarm)
        val serviceController = Robolectric.buildService(AlarmForegroundService::class.java).create()
        val startIntent = Intent(app, AlarmForegroundService::class.java).apply {
            action = AlarmForegroundService.ACTION_START
            payload.writeToIntent(this)
        }
        serviceController.get().onStartCommand(startIntent, 0, 1)
        assertTrue(AlarmForegroundService.isRunning)
        assertFalse(AlarmWakeLockManager.isHeld())

        // Trigger snooze broadcast while service is running
        val receiver = AlarmReceiver()
        receiver.onReceive(app, AlarmScheduler.buildSnoozeActionIntent(app, payload))

        // WakeLock should be held in SNOOZE_HANDOFF until AlarmForegroundService handles ACTION_STOP
        assertTrue(AlarmWakeLockManager.isHeld())
        assertEquals(WakeLockPhase.SNOOZE_HANDOFF, AlarmWakeLockManager.currentPhase())

        val stopServiceIntent = Shadows.shadowOf(app).nextStartedService
        assertNotNull(stopServiceIntent)
        assertEquals(AlarmForegroundService.ACTION_STOP, stopServiceIntent.action)

        // Service completes teardown -> WakeLock must be released for the snooze sleep interval
        serviceController.get().onStartCommand(stopServiceIntent, 0, 2)
        assertFalse(AlarmForegroundService.isRunning)
        assertFalse(AlarmWakeLockManager.isHeld())
        assertEquals(WakeLockPhase.IDLE, AlarmWakeLockManager.currentPhase())

        // Fire the scheduled snooze trigger -> re-acquires TRIGGER_HANDOFF and restarts service with snoozeCount = 2
        val snoozeScheduled = Shadows.shadowOf(alarmManager).scheduledAlarms.first {
            Shadows.shadowOf(it.operation).savedIntent.action == AlarmScheduler.ACTION_TRIGGER_SNOOZE
        }
        assertEquals(now + TimeUnit.MINUTES.toMillis(5), snoozeScheduled.triggerAtMs)
        val triggerSnoozeIntent = Shadows.shadowOf(snoozeScheduled.operation).savedIntent
        assertEquals(2, triggerSnoozeIntent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, -1))

        receiver.onReceive(app, triggerSnoozeIntent)
        assertTrue(AlarmWakeLockManager.isHeld())
        assertEquals(WakeLockPhase.TRIGGER_HANDOFF, AlarmWakeLockManager.currentPhase())

        val restartIntent = Shadows.shadowOf(app).nextStartedService
        assertNotNull(restartIntent)
        assertEquals(AlarmForegroundService.ACTION_START, restartIntent.action)
        assertEquals(2, restartIntent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, -1))
    }

    @Test
    fun `alarmReceiver ignores snooze action when max snoozes reached`() {
        val exhaustedPayload = AlarmPayload(
            alarmId = 44,
            label = "Final Ring",
            missionTypeName = MissionType.MATH_SOLVE.name,
            comboId = null,
            difficultyName = MissionDifficulty.EASY.name,
            audioModeName = WakeAudioMode.GENTLE_FADE.name,
            vibrate = false,
            snoozeMinutes = 5,
            maxSnoozes = 2,
            snoozeCount = 2,
            isTest = true
        )

        AlarmReceiver().onReceive(app, AlarmScheduler.buildSnoozeActionIntent(app, exhaustedPayload))

        assertFalse(AlarmWakeLockManager.isHeld())
        assertEquals(0, Shadows.shadowOf(alarmManager).scheduledAlarms.size)
        assertNull(Shadows.shadowOf(app).nextStartedService)
    }

    @Test
    fun `alarmForegroundService notification exposes Snooze action wired to AlarmReceiver`() {
        val payload = AlarmPayload(
            alarmId = 55,
            label = "Gym Morning",
            missionTypeName = MissionType.STEP_WALK.name,
            comboId = null,
            difficultyName = MissionDifficulty.MEDIUM.name,
            audioModeName = WakeAudioMode.ENERGIZE.name,
            vibrate = false,
            snoozeMinutes = 9,
            maxSnoozes = 3,
            snoozeCount = 0,
            isTest = true
        )

        // Simulate WakeLock acquired by AlarmReceiver prior to service promotion
        AlarmWakeLockManager.acquire(app, phase = WakeLockPhase.TRIGGER_HANDOFF)
        assertTrue(AlarmWakeLockManager.isHeld())

        val serviceController = Robolectric.buildService(AlarmForegroundService::class.java).create()
        val startIntent = Intent(app, AlarmForegroundService::class.java).apply {
            action = AlarmForegroundService.ACTION_START
            payload.writeToIntent(this)
        }
        serviceController.get().onStartCommand(startIntent, 0, 1)

        // Service promotion releases TRIGGER_HANDOFF WakeLock
        assertFalse(AlarmWakeLockManager.isHeld())

        val notification = Shadows.shadowOf(serviceController.get()).lastForegroundNotification
        assertNotNull(notification)
        val snoozeAction = notification.actions.firstOrNull { it.title == "Snooze 9m" }
        assertNotNull(snoozeAction)

        val actionIntent = Shadows.shadowOf(snoozeAction!!.actionIntent).savedIntent
        assertEquals(AlarmScheduler.ACTION_SNOOZE_ALARM, actionIntent.action)
        assertEquals(55, actionIntent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1))
    }

    @Test
    fun `alarmReceiver ignores unrecognized broadcast actions safely`() {
        val receiver = AlarmReceiver()
        val foreignIntent = Intent("com.example.UNRELATED_ACTION")

        receiver.onReceive(app, foreignIntent)

        assertFalse(AlarmWakeLockManager.isHeld())
        assertNull(Shadows.shadowOf(app).nextStartedService)
    }

    @Test
    fun `missionContentBank has 4x expanded banks and 6 distinct high-contrast hues`() {
        assertTrue("Expected at least 24 easy scramble words", MissionContentBank.easyWords.size >= 24)
        assertTrue("Expected at least 24 medium scramble words", MissionContentBank.mediumWords.size >= 24)
        assertTrue("Expected at least 24 hard scramble words", MissionContentBank.hardWords.size >= 24)
        assertEquals(MissionContentBank.easyWords.size, MissionContentBank.easyWords.map { it.first }.toSet().size)
        assertEquals(MissionContentBank.mediumWords.size, MissionContentBank.mediumWords.map { it.first }.toSet().size)
        assertEquals(MissionContentBank.hardWords.size, MissionContentBank.hardWords.map { it.first }.toSet().size)
        assertTrue("Expected at least 32 vocabulary prompts", MissionContentBank.vocabBank.size >= 32)
        assertTrue("Expected at least 28 quiz prompts", MissionContentBank.quizBank.size >= 28)
        assertEquals(6, MissionContentBank.hueOptions.size)
        assertEquals(6, MissionContentBank.hueOptions.map { it.color }.toSet().size)
    }
}
