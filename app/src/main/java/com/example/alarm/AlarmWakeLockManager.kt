package com.example.alarm

import android.content.Context
import android.os.PowerManager
import android.util.Log

/**
 * Identifies which transition currently owns the bounded CPU handoff WakeLock.
 */
enum class WakeLockPhase {
    IDLE,
    TRIGGER_HANDOFF,
    SNOOZE_HANDOFF
}

/**
 * Manages a short transitional CPU WakeLock for:
 * 1) AlarmReceiver trigger -> AlarmForegroundService startup (`TRIGGER_HANDOFF`)
 * 2) AlarmReceiver snooze -> AlarmManager reset & AlarmForegroundService teardown (`SNOOZE_HANDOFF`)
 *
 * The WakeLock is always released before entering the snooze sleep interval so Doze/AlarmManager
 * handles waking the device at the exact snooze trigger without draining battery.
 */
object AlarmWakeLockManager {
    private const val TAG = "AlarmWakeLockManager"
    private const val WAKELOCK_TAG = "morrow:AlarmTriggerWakeLock"
    const val TRIGGER_HANDOFF_TIMEOUT_MS = 15_000L
    const val SNOOZE_HANDOFF_TIMEOUT_MS = 10_000L
    private const val MAX_HANDOFF_TIMEOUT_MS = 15_000L

    @Volatile
    private var wakeLock: PowerManager.WakeLock? = null

    @Volatile
    private var phase: WakeLockPhase = WakeLockPhase.IDLE

    @Synchronized
    fun acquire(
        context: Context,
        timeoutMs: Long = TRIGGER_HANDOFF_TIMEOUT_MS,
        phase: WakeLockPhase = WakeLockPhase.TRIGGER_HANDOFF
    ) {
        try {
            val existing = wakeLock
            if (existing != null && existing.isHeld) {
                existing.release()
            }
            val powerManager = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
                ?: return
            val lock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKELOCK_TAG).apply {
                setReferenceCounted(false)
                acquire(timeoutMs.coerceIn(1_000L, MAX_HANDOFF_TIMEOUT_MS))
            }
            wakeLock = lock
            this.phase = phase
        } catch (e: Exception) {
            Log.w(TAG, "Unable to acquire alarm handoff wake lock", e)
        }
    }

    @Synchronized
    fun release(expectedPhase: WakeLockPhase? = null) {
        if (expectedPhase != null && phase != expectedPhase) {
            return
        }
        try {
            wakeLock?.let { lock ->
                if (lock.isHeld) lock.release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to release alarm handoff wake lock", e)
        } finally {
            wakeLock = null
            phase = WakeLockPhase.IDLE
        }
    }

    @Synchronized
    fun isHeld(): Boolean = wakeLock?.isHeld == true

    @Synchronized
    fun currentPhase(): WakeLockPhase = if (wakeLock?.isHeld == true) phase else WakeLockPhase.IDLE
}
