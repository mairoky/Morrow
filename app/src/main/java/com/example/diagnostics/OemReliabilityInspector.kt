package com.example.diagnostics

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.example.alarm.AlarmScheduler

data class ReliabilityHealthSnapshot(
    val exactAlarmReady: Boolean,
    val notificationsReady: Boolean,
    val fullScreenReady: Boolean,
    val batteryUnrestricted: Boolean
) {
    val readyCount: Int
        get() = listOf(exactAlarmReady, notificationsReady, fullScreenReady, batteryUnrestricted).count { it }

    val totalChecks: Int = 4

    val allReady: Boolean
        get() = exactAlarmReady && notificationsReady && fullScreenReady && batteryUnrestricted
}

data class OemReliabilityGuide(
    val manufacturerLabel: String,
    val riskLevel: String,
    val summary: String,
    val steps: List<String>
)

/**
 * Inspects Android alarm permissions, battery restrictions, and manufacturer-specific
 * background policies so beta testers on Samsung, Xiaomi, OnePlus, Huawei, and Pixel
 * can configure reliable wake-up alarms without prohibited permissions.
 */
object OemReliabilityInspector {

    fun inspectHealth(context: Context): ReliabilityHealthSnapshot {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryUnrestricted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && powerManager != null) {
            runCatching { powerManager.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(false)
        } else {
            true
        }
        return ReliabilityHealthSnapshot(
            exactAlarmReady = AlarmScheduler.canScheduleExactAlarms(context),
            notificationsReady = NotificationManagerCompat.from(context).areNotificationsEnabled(),
            fullScreenReady = AlarmScheduler.canUseFullScreenIntent(context),
            batteryUnrestricted = batteryUnrestricted
        )
    }

    fun guideForManufacturer(manufacturer: String = Build.MANUFACTURER.orEmpty()): OemReliabilityGuide {
        val normalized = manufacturer.trim().lowercase()
        return when {
            normalized.contains("samsung") -> OemReliabilityGuide(
                manufacturerLabel = "Samsung Galaxy",
                riskLevel = "Moderate restriction",
                summary = "One UI Sleeping Apps can delay alarms if Morrow is left on Optimized battery.",
                steps = listOf(
                    "Open Battery settings for Morrow and pick Unrestricted.",
                    "In Device Care -> Battery -> Background usage limits, add Morrow to Never auto sleeping apps.",
                    "Confirm Alarms & reminders is allowed under App info."
                )
            )
            normalized.contains("xiaomi") || normalized.contains("redmi") || normalized.contains("poco") -> OemReliabilityGuide(
                manufacturerLabel = "Xiaomi / Redmi / POCO",
                riskLevel = "Strict background limits",
                summary = "MIUI and HyperOS restrict lock-screen popups and auto-start after reboot by default.",
                steps = listOf(
                    "Enable Autostart for Morrow in Security -> Permissions -> Background autostart.",
                    "Set Battery saver to No restrictions in Morrow App info.",
                    "Allow Show on Lock screen and Display pop-up windows while running in the background."
                )
            )
            normalized.contains("oneplus") || normalized.contains("oppo") || normalized.contains("realme") -> OemReliabilityGuide(
                manufacturerLabel = "OnePlus / OPPO / Realme",
                riskLevel = "Strict background limits",
                summary = "OxygenOS and ColorOS can pause alarm receivers overnight unless foreground and auto-launch are enabled.",
                steps = listOf(
                    "Open Morrow App info -> Battery usage -> Allow foreground & background activity.",
                    "Enable Allow auto-launch so alarms restore automatically after a reboot.",
                    "Disable Sleep standby optimization if alarms ring late overnight."
                )
            )
            normalized.contains("huawei") || normalized.contains("honor") -> OemReliabilityGuide(
                manufacturerLabel = "Huawei / Honor",
                riskLevel = "Strict background limits",
                summary = "EMUI / MagicOS App Launch may block background wake-ups when automatically managed.",
                steps = listOf(
                    "Go to Settings -> Battery -> App launch -> Morrow.",
                    "Switch Manage automatically OFF and enable Auto-launch, Secondary launch, and Run in background."
                )
            )
            normalized.contains("vivo") || normalized.contains("iqoo") -> OemReliabilityGuide(
                manufacturerLabel = "Vivo / iQOO",
                riskLevel = "Moderate restriction",
                summary = "FuntouchOS requires High background power consumption permission for reliable lock-screen alarms.",
                steps = listOf(
                    "Open App info -> Battery -> Allow high background power consumption.",
                    "Enable Autostart in iManager -> App manager."
                )
            )
            normalized.contains("google") -> OemReliabilityGuide(
                manufacturerLabel = "Google Pixel",
                riskLevel = "Standard Android",
                summary = "Pixel follows stock Android exact-alarm rules. Unrestricted battery ensures smooth full-screen launches.",
                steps = listOf(
                    "Keep Notifications, Exact Alarms, and Full-Screen Lock Display enabled.",
                    "In App info -> App battery usage, select Unrestricted for fastest Doze wake-up."
                )
            )
            else -> OemReliabilityGuide(
                manufacturerLabel = manufacturer.ifBlank { "Android Device" },
                riskLevel = "Standard Android",
                summary = "Allow exact alarms and unrestricted battery so Doze mode never delays your morning alarm.",
                steps = listOf(
                    "Allow Notifications, Exact Alarms, and Full-Screen Display.",
                    "Set Morrow's battery usage to Unrestricted in Android App info."
                )
            )
        }
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val batteryListIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val appDetailsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                batteryListIntent.resolveActivity(context.packageManager) != null
            ) {
                context.startActivity(batteryListIntent)
            } else {
                context.startActivity(appDetailsIntent)
            }
        } catch (_: Exception) {
            runCatching { context.startActivity(appDetailsIntent) }
        }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }

    fun openNotificationSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    fun openFullScreenIntentSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }
}
