package com.example.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.model.WakeAudioMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AlarmForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var tonePlayer: DigitalAlarmTonePlayer? = null
    private var fadeJob: Job? = null
    private var vibrator: Vibrator? = null
    private var activeAlarmId: Int = -1

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                val dismissedId = activeAlarmId
                activeAlarmId = -1
                isRunning = false
                stopPlayback()
                stopForeground(STOP_FOREGROUND_REMOVE)
                // Teardown complete: release any trigger or snooze handoff WakeLock
                // so the device can sleep cleanly during the snooze interval.
                AlarmWakeLockManager.release()
                if (dismissedId != -1) {
                    notifyAlarmDismissed(dismissedId)
                }
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SOFTEN -> {
                fadeJob?.cancel()
                mediaPlayer?.setVolume(0.18f, 0.18f)
                tonePlayer?.setVolume(0.18f)
                stopVibration()
                return START_STICKY
            }
            else -> {
                val payload = AlarmPayload.fromIntent(intent)
                activeAlarmId = payload.alarmId
                isRunning = true

                val fullScreenIntent = AlarmScheduler.buildRingIntent(this, payload)
                val notification = buildAlarmNotification(payload, fullScreenIntent)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                startPlayback(WakeAudioMode.fromName(payload.audioModeName), payload.vibrate)
                // Foreground service is now running; safe to release the brief trigger handoff WakeLock
                AlarmWakeLockManager.release(WakeLockPhase.TRIGGER_HANDOFF)
                return START_STICKY
            }
        }
    }

    private fun buildAlarmNotification(payload: AlarmPayload, ringIntent: Intent): Notification {
        ensureNotificationChannel()
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            ringIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlarmForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val emergencyStopPending = PendingIntent.getService(
            this,
            NOTIFICATION_ID + 1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Morrow • ${payload.label}")
            .setContentText("Tap to begin your morning mission")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)

        if (payload.canSnooze) {
            val snoozeBroadcast = AlarmScheduler.buildSnoozeActionIntent(this, payload)
            val snoozePending = PendingIntent.getBroadcast(
                this,
                NOTIFICATION_SNOOZE_REQUEST_CODE,
                snoozeBroadcast,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Snooze ${payload.snoozeMinutes}m", snoozePending)
        }

        return builder
            .addAction(0, "Silence", emergencyStopPending)
            .build()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.alarm_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = getString(R.string.alarm_channel_description)
                    setSound(null, null)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    enableVibration(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun startPlayback(mode: WakeAudioMode, vibrate: Boolean) {
        stopPlayback()
        DigitalAlarmTonePlayer.stopPreview()
        val initialVolume = when (mode) {
            WakeAudioMode.GENTLE_FADE -> 0.16f
            WakeAudioMode.MORNING_CHIME -> 0.68f
            WakeAudioMode.DIGITAL_BEEP -> 0.80f
            WakeAudioMode.ENERGIZE -> 0.94f
        }

        val synthPlayer = DigitalAlarmTonePlayer()
        val startedSynth = synthPlayer.startLooping(mode, initialVolume)
        if (startedSynth) {
            tonePlayer = synthPlayer
        } else {
            // Graceful fallback to system default alarm ringtone if AudioTrack is unavailable
            try {
                val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

                if (alarmUri != null) {
                    val player = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        setDataSource(applicationContext, alarmUri)
                        isLooping = true
                        prepare()
                        setVolume(initialVolume, initialVolume)
                        start()
                    }
                    mediaPlayer = player
                }
            } catch (e: Exception) {
                Log.e(TAG, "Unable to play system alarm tone", e)
            }
        }

        if (mode == WakeAudioMode.GENTLE_FADE) {
            fadeJob = serviceScope.launch {
                var vol = initialVolume
                while (isActive && vol < 0.92f) {
                    delay(1000L)
                    vol = (vol + 0.032f).coerceAtMost(0.92f)
                    tonePlayer?.setVolume(vol)
                    mediaPlayer?.setVolume(vol, vol)
                }
            }
        }

        if (vibrate) {
            startVibration()
        }
    }

    private fun startVibration() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        val pattern = longArrayOf(0L, 450L, 750L, 450L, 1200L)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Vibration unavailable", e)
        }
    }

    private fun stopVibration() {
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
    }

    private fun stopPlayback() {
        fadeJob?.cancel()
        fadeJob = null
        tonePlayer?.stop()
        tonePlayer = null
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        stopVibration()
    }

    override fun onDestroy() {
        isRunning = false
        stopPlayback()
        AlarmWakeLockManager.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AlarmForegroundService"
        private const val CHANNEL_ID = "morrow_alarms_channel"
        const val NOTIFICATION_ID = 4102
        private const val NOTIFICATION_SNOOZE_REQUEST_CODE = 4104
        const val ACTION_START = "com.example.alarm.ACTION_START"
        const val ACTION_SOFTEN = "com.example.alarm.ACTION_SOFTEN"
        const val ACTION_STOP = "com.example.alarm.ACTION_STOP"

        @Volatile
        var isRunning: Boolean = false
            internal set

        private val _dismissEvents = MutableSharedFlow<Int>(extraBufferCapacity = 4)
        val dismissEvents: SharedFlow<Int> = _dismissEvents.asSharedFlow()

        fun notifyAlarmDismissed(alarmId: Int) {
            _dismissEvents.tryEmit(alarmId)
        }

        fun soften(context: Context) {
            val intent = Intent(context, AlarmForegroundService::class.java).apply {
                action = ACTION_SOFTEN
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
            }
        }

        fun stop(context: Context): Boolean {
            val intent = Intent(context, AlarmForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            return try {
                context.startService(intent)
                true
            } catch (_: Exception) {
                isRunning = false
                false
            }
        }
    }
}
