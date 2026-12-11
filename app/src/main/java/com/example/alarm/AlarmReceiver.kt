package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.data.MorrowDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receives exact alarm triggers, snooze triggers, and snooze action broadcasts:
 * - On `ACTION_TRIGGER_ALARM` / `ACTION_TRIGGER_SNOOZE`: acquires a bounded CPU WakeLock,
 *   promotes `AlarmForegroundService` for audio + full-screen mission launch, and maintains
 *   repeating schedules offline.
 * - On `ACTION_SNOOZE_ALARM`: acquires a bounded snooze-handoff WakeLock, resets `AlarmManager`
 *   on the dedicated snooze channel without disturbing repeating schedules, stops the ringing
 *   service, and ensures the WakeLock is handed off and released before entering the snooze interval.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            null,
            AlarmScheduler.ACTION_TRIGGER_ALARM -> handleTrigger(context, intent, isSnoozeTrigger = false)
            AlarmScheduler.ACTION_TRIGGER_SNOOZE -> handleTrigger(context, intent, isSnoozeTrigger = true)
            AlarmScheduler.ACTION_SNOOZE_ALARM -> handleSnooze(context, intent)
            else -> return
        }
    }

    private fun handleTrigger(context: Context, intent: Intent, isSnoozeTrigger: Boolean) {
        val payload = AlarmPayload.fromIntent(intent)
        val isSnooze = isSnoozeTrigger || payload.snoozeCount > 0

        // Acquire short CPU WakeLock until AlarmForegroundService takes over playback
        AlarmWakeLockManager.acquire(
            context = context,
            timeoutMs = AlarmWakeLockManager.TRIGGER_HANDOFF_TIMEOUT_MS,
            phase = WakeLockPhase.TRIGGER_HANDOFF
        )

        val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
            action = AlarmForegroundService.ACTION_START
            payload.writeToIntent(this)
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        // Verify holiday pause state and advance repeating alarm schedules cleanly in background
        if (payload.alarmId > 0 && !payload.isTest) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = MorrowDatabase.getInstance(context)
                    val profile = db.userProfileDao().getProfileOnce()
                    if (profile?.holidayPauseEnabled == true) {
                        AlarmForegroundService.stop(context)
                        AlarmWakeLockManager.release(WakeLockPhase.TRIGGER_HANDOFF)
                        return@launch
                    }

                    if (!isSnooze) {
                        val dao = db.alarmDao()
                        val alarm = dao.getAlarmById(payload.alarmId)
                        if (alarm != null && alarm.enabled) {
                            if (alarm.repeatDaysMask == 0) {
                                dao.setAlarmEnabled(alarm.id, false)
                                if (alarm.skipUntilMillis != 0L) {
                                    dao.setAlarmSkipUntil(alarm.id, 0L)
                                }
                            } else {
                                val cleaned = if (alarm.skipUntilMillis != 0L) {
                                    dao.setAlarmSkipUntil(alarm.id, 0L)
                                    alarm.copy(skipUntilMillis = 0L)
                                } else {
                                    alarm
                                }
                                schedulerFactory(context).schedule(cleaned)
                            }
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private fun handleSnooze(context: Context, intent: Intent) {
        val payload = AlarmPayload.fromIntent(intent)
        if (!payload.canSnooze) {
            return
        }

        // Hold a brief transitional WakeLock while resetting AlarmManager and handing off
        // teardown to AlarmForegroundService so Doze cannot interrupt the snooze transition.
        AlarmWakeLockManager.acquire(
            context = context,
            timeoutMs = AlarmWakeLockManager.SNOOZE_HANDOFF_TIMEOUT_MS,
            phase = WakeLockPhase.SNOOZE_HANDOFF
        )

        var handedOffToService = false
        try {
            // Reset AlarmManager exclusively on the dedicated snooze channel; AlarmManager now
            // owns waking the device when the snooze interval expires.
            schedulerFactory(context).scheduleSnooze(
                payload = payload,
                nextSnoozeCount = payload.snoozeCount + 1
            )

            // Close any visible full-screen ring UI immediately (e.g. snoozed from notification)
            AlarmForegroundService.notifyAlarmDismissed(payload.alarmId)

            // If the ringing foreground service is active, hand off WakeLock release to ACTION_STOP
            // so the CPU stays awake until audio/vibration and the ongoing notification are torn down.
            if (AlarmForegroundService.isRunning) {
                handedOffToService = AlarmForegroundService.stop(context)
            }
        } finally {
            // If no service teardown is pending (or stop dispatch failed), release immediately
            // so the WakeLock is never held during the snooze sleep interval.
            if (!handedOffToService) {
                AlarmWakeLockManager.release(WakeLockPhase.SNOOZE_HANDOFF)
            }
        }
    }

    companion object {
        internal var schedulerFactory: (Context) -> AlarmSchedulerService = { context ->
            AndroidAlarmScheduler(context)
        }
    }
}
