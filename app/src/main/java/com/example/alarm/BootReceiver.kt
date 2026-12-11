package com.example.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.DiagnosticEventEntity
import com.example.data.MorrowDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Restores all enabled exact alarms across reboots, clock/timezone changes, and
 * exact-alarm permission state changes, while recording a local reliability event
 * for private beta diagnostics.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == ACTION_EXACT_ALARM_PERMISSION_CHANGED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    handleSystemRecovery(context, action)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    internal suspend fun handleSystemRecovery(context: Context, action: String) {
        val db = MorrowDatabase.getInstance(context)
        val holidayPaused = db.userProfileDao().getProfileOnce()?.holidayPauseEnabled == true
        val enabledAlarms = db.alarmDao().getEnabledAlarmsOnce()
        val exactGranted = AlarmScheduler.canScheduleExactAlarms(context)

        schedulerFactory(context).rescheduleAll(
            enabledAlarms = enabledAlarms,
            holidayPaused = holidayPaused
        )

        val (eventType, title, detail) = when (action) {
            Intent.ACTION_BOOT_COMPLETED -> Triple(
                "BOOT_RESCHEDULE",
                "Restored alarms after reboot",
                "Rescheduled ${enabledAlarms.size} enabled alarm(s). Holiday pause: $holidayPaused. Exact alarm allowed: $exactGranted."
            )
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> Triple(
                "TIME_CHANGED",
                "Adjusted alarms after clock change",
                "Action: $action. Recomputed ${enabledAlarms.size} enabled alarm(s)."
            )
            ACTION_EXACT_ALARM_PERMISSION_CHANGED -> if (exactGranted) {
                Triple(
                    "PERMISSION_RESTORED",
                    "Exact alarm permission granted",
                    "Upgraded ${enabledAlarms.size} enabled alarm(s) to exact AlarmClock triggers."
                )
            } else {
                Triple(
                    "PERMISSION_REVOKED",
                    "Exact alarm permission revoked",
                    "Fallback inexact triggers applied to ${enabledAlarms.size} alarm(s) until permission is restored."
                )
            }
            else -> Triple("SYSTEM_EVENT", action, "Processed ${enabledAlarms.size} alarm(s).")
        }

        runCatching {
            db.diagnosticEventDao().insertEvent(
                DiagnosticEventEntity(
                    eventType = eventType,
                    title = title,
                    detail = detail
                )
            )
        }
    }

    companion object {
        const val ACTION_EXACT_ALARM_PERMISSION_CHANGED =
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED

        internal var schedulerFactory: (Context) -> AlarmSchedulerService = { context ->
            AndroidAlarmScheduler(context)
        }
    }
}
