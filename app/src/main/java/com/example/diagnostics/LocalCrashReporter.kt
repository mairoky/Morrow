package com.example.diagnostics

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import com.example.data.DiagnosticEventEntity
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PendingCrashEntry(
    val timestamp: Long,
    val title: String,
    val detail: String
)

/**
 * Local-only crash reporter for internal & private beta testing.
 * Chains into the default UncaughtExceptionHandler and writes atomic crash records
 * to app-private storage so crashes are captured synchronously before process death,
 * then imported into Room diagnostics on next launch.
 */
object LocalCrashReporter {
    private const val CRASH_FILE_NAME = "morrow_pending_crashes.log"
    private const val ENTRY_DELIMITER = "\n---MORROW_CRASH_ENTRY---\n"

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                recordCrashSynchronously(appContext, thread.name, throwable)
            } catch (_: Throwable) {
                // Never mask the original crash
            } finally {
                previous?.uncaughtException(thread, throwable)
            }
        }
        installed = true
    }

    fun recordCrashSynchronously(context: Context, threadName: String, throwable: Throwable) {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val stackLines = sw.toString().lines().take(12).joinToString("\n")
        val title = "${throwable.javaClass.simpleName} on $threadName"
        val detail = buildString {
            append(throwable.message ?: "No message")
            append(" | SDK ")
            append(Build.VERSION.SDK_INT)
            append(" (")
            append(Build.MANUFACTURER)
            append(" ")
            append(Build.MODEL)
            append(")\n")
            append(stackLines)
        }
        val payload = "${System.currentTimeMillis()}|${title.replace("|", "/")}|${detail.replace("|", "/")}$ENTRY_DELIMITER"
        crashFile(context).appendText(payload)
    }

    fun drainPendingCrashes(context: Context): List<PendingCrashEntry> {
        val file = crashFile(context)
        if (!file.exists()) return emptyList()
        val raw = runCatching { file.readText() }.getOrDefault("")
        runCatching { file.delete() }
        if (raw.isBlank()) return emptyList()

        return raw.split(ENTRY_DELIMITER)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { chunk ->
                val firstSep = chunk.indexOf('|')
                val secondSep = if (firstSep >= 0) chunk.indexOf('|', firstSep + 1) else -1
                if (firstSep <= 0 || secondSep <= firstSep) return@mapNotNull null
                val ts = chunk.substring(0, firstSep).toLongOrNull() ?: System.currentTimeMillis()
                val title = chunk.substring(firstSep + 1, secondSep)
                val detail = chunk.substring(secondSep + 1)
                PendingCrashEntry(timestamp = ts, title = title, detail = detail)
            }
    }

    fun formatReliabilityReport(
        health: ReliabilityHealthSnapshot,
        oemGuide: OemReliabilityGuide,
        activeAlarmCount: Int,
        events: List<DiagnosticEventEntity>
    ): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val crashes = events.count { it.eventType == "CRASH" }
        return buildString {
            appendLine("=== Morrow Private Beta Reliability Report ===")
            appendLine("Generated: ${fmt.format(Date())}")
            appendLine("App Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})")
            appendLine("OEM Profile: ${oemGuide.manufacturerLabel} (${oemGuide.riskLevel})")
            appendLine()
            appendLine("--- Permission & Battery Health ---")
            appendLine("Exact Alarms: ${if (health.exactAlarmReady) "OK" else "ACTION NEEDED"}")
            appendLine("Notifications: ${if (health.notificationsReady) "OK" else "ACTION NEEDED"}")
            appendLine("Full-Screen Lock Display: ${if (health.fullScreenReady) "OK" else "ACTION NEEDED"}")
            appendLine("Unrestricted Battery: ${if (health.batteryUnrestricted) "OK" else "OPTIMIZED (RESTRICTED)"}")
            appendLine("Enabled Alarms: $activeAlarmCount")
            appendLine("Logged Crashes: $crashes")
            appendLine()
            appendLine("--- Recent Reliability & Crash Events (${events.size}) ---")
            if (events.isEmpty()) {
                appendLine("No diagnostic events recorded yet.")
            } else {
                events.take(25).forEach { event ->
                    appendLine("[${fmt.format(Date(event.createdAt))}] ${event.eventType}: ${event.title}")
                    appendLine("  ${event.detail.replace("\n", "\n  ")}")
                }
            }
        }
    }

    internal fun crashFile(context: Context): File = File(context.filesDir, CRASH_FILE_NAME)
}
