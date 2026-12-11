package com.example.alarm

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.MainActivity
import com.example.data.AlarmEntity
import com.example.model.WeekDayMask
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Immutable transport payload shared across AlarmManager broadcasts,
 * snooze actions, AlarmForegroundService, and AlarmRingActivity.
 */
data class AlarmPayload(
    val alarmId: Int,
    val label: String,
    val missionTypeName: String,
    val comboId: String?,
    val difficultyName: String,
    val audioModeName: String,
    val snoozeMinutes: Int,
    val maxSnoozes: Int,
    val snoozeCount: Int,
    val vibrate: Boolean,
    val isTest: Boolean = false
) {
    val canSnooze: Boolean
        get() = snoozeMinutes > 0 && snoozeCount < maxSnoozes

    fun writeToIntent(intent: Intent): Intent = intent.apply {
        putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
        putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
        putExtra(AlarmScheduler.EXTRA_MISSION_TYPE, missionTypeName)
        putExtra(AlarmScheduler.EXTRA_COMBO_ID, comboId)
        putExtra(AlarmScheduler.EXTRA_DIFFICULTY, difficultyName)
        putExtra(AlarmScheduler.EXTRA_AUDIO_MODE, audioModeName)
        putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        putExtra(AlarmScheduler.EXTRA_MAX_SNOOZES, maxSnoozes)
        putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, snoozeCount)
        putExtra(AlarmScheduler.EXTRA_VIBRATE, vibrate)
        putExtra(AlarmScheduler.EXTRA_IS_TEST, isTest)
    }

    companion object {
        fun fromEntity(
            alarm: AlarmEntity,
            snoozeCount: Int = 0,
            isTest: Boolean = false
        ): AlarmPayload = AlarmPayload(
            alarmId = alarm.id,
            label = alarm.label.ifBlank { "Morning Ritual" },
            missionTypeName = alarm.missionTypeName,
            comboId = alarm.comboId,
            difficultyName = alarm.difficultyName,
            audioModeName = alarm.audioModeName,
            snoozeMinutes = alarm.snoozeMinutes,
            maxSnoozes = alarm.maxSnoozes,
            snoozeCount = snoozeCount,
            vibrate = alarm.vibrate,
            isTest = isTest
        )

        fun fromIntent(intent: Intent?): AlarmPayload = AlarmPayload(
            alarmId = intent?.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1) ?: -1,
            label = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL).orEmpty()
                .ifBlank { "Morning Ritual" },
            missionTypeName = intent?.getStringExtra(AlarmScheduler.EXTRA_MISSION_TYPE)
                ?: "GUIDED_BREATHING",
            comboId = intent?.getStringExtra(AlarmScheduler.EXTRA_COMBO_ID),
            difficultyName = intent?.getStringExtra(AlarmScheduler.EXTRA_DIFFICULTY) ?: "EASY",
            audioModeName = intent?.getStringExtra(AlarmScheduler.EXTRA_AUDIO_MODE) ?: "GENTLE_FADE",
            snoozeMinutes = intent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 5) ?: 5,
            maxSnoozes = intent?.getIntExtra(AlarmScheduler.EXTRA_MAX_SNOOZES, 2) ?: 2,
            snoozeCount = intent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, 0) ?: 0,
            vibrate = intent?.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true) ?: true,
            isTest = intent?.getBooleanExtra(AlarmScheduler.EXTRA_IS_TEST, false) ?: false
        )
    }
}

/**
 * Contract for managing exact wake-up alarms and isolated snooze triggers.
 */
interface AlarmSchedulerService {
    fun canScheduleExactAlarms(): Boolean
    fun canUseFullScreenIntent(): Boolean
    fun computeNextTriggerMillis(alarm: AlarmEntity, nowMillis: Long = System.currentTimeMillis()): Long?
    fun schedule(alarm: AlarmEntity): Long?
    fun scheduleSnooze(alarm: AlarmEntity, nextSnoozeCount: Int): Long
    fun scheduleSnooze(payload: AlarmPayload, nextSnoozeCount: Int): Long
    fun cancel(alarmId: Int)
    fun cancelSnooze(alarmId: Int)
    fun cancelAll(alarms: List<AlarmEntity>)
    fun rescheduleAll(enabledAlarms: List<AlarmEntity>, holidayPaused: Boolean)
}

/**
 * Native Android AlarmManager implementation with:
 * - Separate PendingIntent namespaces & explicit actions for primary vs. snooze triggers
 * - Android 13+/14+ exact alarm & full-screen intent permission checks with graceful fallback
 * - Skip-next-occurrence timestamp support and Holiday Pause awareness
 * - Injectable clock for deterministic Robolectric/JVM testing
 */
class AndroidAlarmScheduler(
    private val context: Context,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : AlarmSchedulerService {

    private val appContext = context.applicationContext

    override fun canScheduleExactAlarms(): Boolean {
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    override fun canUseFullScreenIntent(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.canUseFullScreenIntent()
        } else {
            true
        }
    }

    override fun computeNextTriggerMillis(alarm: AlarmEntity, nowMillis: Long): Long? {
        val effectiveFloor = maxOf(nowMillis, alarm.skipUntilMillis)
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (alarm.repeatDaysMask == 0) {
            if (candidate.timeInMillis <= nowMillis) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            // If user explicitly skipped this one-time alarm's upcoming slot, no trigger remains
            return if (candidate.timeInMillis <= alarm.skipUntilMillis) null else candidate.timeInMillis
        }

        // Search up to 14 days ahead to safely clear any skipUntilMillis window
        for (dayOffset in 0..14) {
            val check = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val dayBit = WeekDayMask.calendarDayToBit(check.get(Calendar.DAY_OF_WEEK))
            if (WeekDayMask.isDaySelected(alarm.repeatDaysMask, dayBit) &&
                check.timeInMillis > effectiveFloor
            ) {
                return check.timeInMillis
            }
        }
        return null
    }

    override fun schedule(alarm: AlarmEntity): Long? {
        if (!alarm.enabled) {
            cancel(alarm.id)
            return null
        }
        val triggerAt = computeNextTriggerMillis(alarm, clock())
        if (triggerAt == null) {
            cancelPrimaryOnly(alarm.id)
            return null
        }
        val pendingIntent = buildPendingIntent(
            payload = AlarmPayload.fromEntity(alarm, snoozeCount = 0),
            action = AlarmScheduler.ACTION_TRIGGER_ALARM,
            requestCode = primaryRequestCode(alarm.id)
        )
        scheduleWithAlarmManager(alarm.id, triggerAt, pendingIntent)
        return triggerAt
    }

    override fun scheduleSnooze(alarm: AlarmEntity, nextSnoozeCount: Int): Long =
        scheduleSnooze(AlarmPayload.fromEntity(alarm), nextSnoozeCount)

    override fun scheduleSnooze(payload: AlarmPayload, nextSnoozeCount: Int): Long {
        // Explicitly reset any previously scheduled trigger on the dedicated snooze channel
        // while keeping the primary repeating alarm channel untouched.
        cancelSnooze(payload.alarmId)

        val triggerAt = clock() + TimeUnit.MINUTES.toMillis(payload.snoozeMinutes.coerceAtLeast(1).toLong())
        val pendingIntent = buildPendingIntent(
            payload = payload.copy(snoozeCount = nextSnoozeCount),
            action = AlarmScheduler.ACTION_TRIGGER_SNOOZE,
            requestCode = snoozeRequestCode(payload.alarmId)
        )
        scheduleWithAlarmManager(payload.alarmId, triggerAt, pendingIntent)
        return triggerAt
    }

    override fun cancel(alarmId: Int) {
        cancelPrimaryOnly(alarmId)
        cancelSnooze(alarmId)
    }

    override fun cancelSnooze(alarmId: Int) {
        cancelByRequestCode(snoozeRequestCode(alarmId), AlarmScheduler.ACTION_TRIGGER_SNOOZE)
    }

    override fun cancelAll(alarms: List<AlarmEntity>) {
        alarms.forEach { cancel(it.id) }
    }

    override fun rescheduleAll(enabledAlarms: List<AlarmEntity>, holidayPaused: Boolean) {
        if (holidayPaused) {
            cancelAll(enabledAlarms)
        } else {
            enabledAlarms.forEach { schedule(it) }
        }
    }

    private fun cancelPrimaryOnly(alarmId: Int) {
        cancelByRequestCode(primaryRequestCode(alarmId), AlarmScheduler.ACTION_TRIGGER_ALARM)
    }

    private fun cancelByRequestCode(requestCode: Int, action: String) {
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(appContext, AlarmReceiver::class.java).apply {
            this.action = action
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun scheduleWithAlarmManager(
        alarmId: Int,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (canScheduleExactAlarms()) {
                val showIntent = PendingIntent.getActivity(
                    appContext,
                    SHOW_INTENT_OFFSET + alarmId.coerceAtLeast(0),
                    Intent(appContext, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                alarmManager.setAlarmClock(clockInfo, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm permission denied; falling back to setAndAllowWhileIdle.", e)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun buildPendingIntent(
        payload: AlarmPayload,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(appContext, AlarmReceiver::class.java).apply {
            this.action = action
            payload.writeToIntent(this)
        }
        return PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val TAG = "AndroidAlarmScheduler"
        const val SNOOZE_REQUEST_OFFSET = 100_000
        private const val SHOW_INTENT_OFFSET = 200_000

        fun primaryRequestCode(alarmId: Int): Int = alarmId
        fun snoozeRequestCode(alarmId: Int): Int = SNOOZE_REQUEST_OFFSET + alarmId.coerceAtLeast(0)
    }
}

/**
 * Convenience facade and shared Intent contract for Morrow's alarm engine.
 */
object AlarmScheduler {
    const val ACTION_TRIGGER_ALARM = "com.example.alarm.ACTION_TRIGGER_ALARM"
    const val ACTION_TRIGGER_SNOOZE = "com.example.alarm.ACTION_TRIGGER_SNOOZE"
    const val ACTION_SNOOZE_ALARM = "com.example.alarm.ACTION_SNOOZE_ALARM"

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_ALARM_LABEL = "extra_alarm_label"
    const val EXTRA_MISSION_TYPE = "extra_mission_type"
    const val EXTRA_COMBO_ID = "extra_combo_id"
    const val EXTRA_DIFFICULTY = "extra_difficulty"
    const val EXTRA_AUDIO_MODE = "extra_audio_mode"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    const val EXTRA_MAX_SNOOZES = "extra_max_snoozes"
    const val EXTRA_SNOOZE_COUNT = "extra_snooze_count"
    const val EXTRA_VIBRATE = "extra_vibrate"
    const val EXTRA_IS_TEST = "extra_is_test"

    fun canScheduleExactAlarms(context: Context): Boolean =
        AndroidAlarmScheduler(context).canScheduleExactAlarms()

    fun canUseFullScreenIntent(context: Context): Boolean =
        AndroidAlarmScheduler(context).canUseFullScreenIntent()

    fun computeNextTriggerMillis(
        alarm: AlarmEntity,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        val effectiveFloor = maxOf(nowMillis, alarm.skipUntilMillis)
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (alarm.repeatDaysMask == 0) {
            if (candidate.timeInMillis <= nowMillis) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return if (candidate.timeInMillis <= alarm.skipUntilMillis) null else candidate.timeInMillis
        }
        for (dayOffset in 0..14) {
            val check = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val dayBit = WeekDayMask.calendarDayToBit(check.get(Calendar.DAY_OF_WEEK))
            if (WeekDayMask.isDaySelected(alarm.repeatDaysMask, dayBit) &&
                check.timeInMillis > effectiveFloor
            ) {
                return check.timeInMillis
            }
        }
        return null
    }

    fun formatCountdown(triggerMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diff = (triggerMillis - nowMillis).coerceAtLeast(0L)
        val totalMinutes = TimeUnit.MILLISECONDS.toMinutes(diff)
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val mins = totalMinutes % 60
        return when {
            days > 0 -> "In ${days}d ${hours}h"
            hours > 0 && mins > 0 -> "In ${hours}h ${mins}m"
            hours > 0 -> "In ${hours}h"
            mins > 0 -> "In ${mins}m"
            else -> "In less than 1m"
        }
    }

    fun schedule(context: Context, alarm: AlarmEntity): Long? =
        AndroidAlarmScheduler(context).schedule(alarm)

    fun scheduleSnooze(context: Context, alarm: AlarmEntity, nextSnoozeCount: Int): Long =
        AndroidAlarmScheduler(context).scheduleSnooze(alarm, nextSnoozeCount)

    fun scheduleSnooze(context: Context, payload: AlarmPayload, nextSnoozeCount: Int): Long =
        AndroidAlarmScheduler(context).scheduleSnooze(payload, nextSnoozeCount)

    fun cancel(context: Context, alarmId: Int) =
        AndroidAlarmScheduler(context).cancel(alarmId)

    fun cancelSnooze(context: Context, alarmId: Int) =
        AndroidAlarmScheduler(context).cancelSnooze(alarmId)

    fun cancelAll(context: Context, alarms: List<AlarmEntity>) =
        AndroidAlarmScheduler(context).cancelAll(alarms)

    fun rescheduleAll(
        context: Context,
        enabledAlarms: List<AlarmEntity>,
        holidayPaused: Boolean = false
    ) = AndroidAlarmScheduler(context).rescheduleAll(enabledAlarms, holidayPaused)

    fun buildSnoozeActionIntent(context: Context, payload: AlarmPayload): Intent =
        Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_SNOOZE_ALARM
            payload.writeToIntent(this)
        }

    fun buildRingIntent(
        context: Context,
        alarmId: Int,
        label: String,
        missionTypeName: String,
        comboId: String?,
        difficultyName: String,
        audioModeName: String,
        snoozeMinutes: Int,
        maxSnoozes: Int,
        snoozeCount: Int,
        vibrate: Boolean,
        isTest: Boolean = false
    ): Intent {
        val payload = AlarmPayload(
            alarmId = alarmId,
            label = label,
            missionTypeName = missionTypeName,
            comboId = comboId,
            difficultyName = difficultyName,
            audioModeName = audioModeName,
            snoozeMinutes = snoozeMinutes,
            maxSnoozes = maxSnoozes,
            snoozeCount = snoozeCount,
            vibrate = vibrate,
            isTest = isTest
        )
        return buildRingIntent(context, payload)
    }

    fun buildRingIntent(context: Context, payload: AlarmPayload): Intent {
        return Intent(context, AlarmRingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            payload.writeToIntent(this)
        }
    }
}
