package com.farm.hisab

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HealthEvent(
    val timestamp: String,
    val component: String,
    val status: String,
    val detail: String
)

/**
 * Pure-Kotlin bounded ring buffer for operational health events.
 * Redacts Bearer tokens and truncates details so no secrets or bulk data are stored.
 */
internal class HealthEventBuffer(private val maxEntries: Int = 50) {
    private val events = ArrayDeque<HealthEvent>(maxEntries)

    fun record(component: String, status: String, detail: String, timestamp: String) {
        val sanitized = sanitizeDetail(detail)
        if (events.size >= maxEntries) {
            events.removeFirst()
        }
        events.addLast(HealthEvent(timestamp, component, status, sanitized))
    }

    fun snapshot(): List<HealthEvent> = events.toList()

    fun recentFailureCount(): Int = events.count { it.status != "OK" }

    companion object {
        private val BEARER_REGEX = Regex("Bearer\\s+[A-Za-z0-9._-]+", RegexOption.IGNORE_CASE)

        fun sanitizeDetail(detail: String): String {
            return BEARER_REGEX.replace(detail, "Bearer [REDACTED]")
                .replace('\n', ' ')
                .take(120)
        }
    }
}

/**
 * Privacy-preserving, zero-PII local SRE health monitor for offline-first FarmHisab.
 * Tracks DB version, backup job status, and external integration outcomes without
 * collecting user data or sending telemetry off-device.
 */
object AppHealthMonitor {
    private const val HEALTH_PREFS = "farmhisab_health"
    private const val KEY_EVENTS = "recent_events"
    private const val KEY_LAST_DB_STATUS = "last_db_status"
    private const val KEY_LAST_BACKUP_STATUS = "last_backup_status"
    private const val KEY_LAST_DRIVE_STATUS = "last_drive_status"
    private const val MAX_ENTRIES = 50

    private val lock = Any()
    private val buffer = HealthEventBuffer(MAX_ENTRIES)
    private var hydrated = false

    private fun hydrateIfNeeded(context: Context) {
        if (hydrated) return
        hydrated = true
        val raw = context.getSharedPreferences(HEALTH_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_EVENTS, "")
            .orEmpty()
        if (raw.isBlank()) return
        raw.lineSequence().forEach { line ->
            val parts = line.split("|", limit = 4)
            if (parts.size == 4) {
                buffer.record(
                    component = parts[1],
                    status = parts[2],
                    detail = parts[3],
                    timestamp = parts[0]
                )
            }
        }
    }

    fun recordEvent(
        context: Context,
        component: String,
        status: String,
        detail: String,
        synchronous: Boolean = false
    ) {
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        synchronized(lock) {
            hydrateIfNeeded(context)
            buffer.record(component, status, detail, ts)
            val serialized = buffer.snapshot().joinToString("\n") {
                "${it.timestamp}|${it.component}|${it.status}|${it.detail}"
            }
            val editor = context.getSharedPreferences(HEALTH_PREFS, Context.MODE_PRIVATE).edit()
            editor.putString(KEY_EVENTS, serialized)
            when (component) {
                "DATABASE" -> editor.putString(KEY_LAST_DB_STATUS, status)
                "BACKUP" -> editor.putString(KEY_LAST_BACKUP_STATUS, status)
                "DRIVE_SYNC" -> editor.putString(KEY_LAST_DRIVE_STATUS, status)
            }
            if (synchronous) {
                editor.commit()
            } else {
                editor.apply()
            }
        }
    }

    fun installCrashRecorder(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        if (previous is FarmHisabCrashHandler) return
        Thread.setDefaultUncaughtExceptionHandler(FarmHisabCrashHandler(appContext, previous))
    }

    fun getLastStatuses(context: Context): Map<String, String> {
        val prefs = context.getSharedPreferences(HEALTH_PREFS, Context.MODE_PRIVATE)
        return mapOf(
            "db_version" to FarmDatabase.DATABASE_VERSION.toString(),
            "db_status" to (prefs.getString(KEY_LAST_DB_STATUS, "OK") ?: "OK"),
            "backup_status" to (prefs.getString(KEY_LAST_BACKUP_STATUS, "NONE") ?: "NONE"),
            "drive_status" to (prefs.getString(KEY_LAST_DRIVE_STATUS, "NONE") ?: "NONE")
        )
    }

    private class FarmHisabCrashHandler(
        private val appContext: Context,
        private val delegate: Thread.UncaughtExceptionHandler?
    ) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(t: Thread, e: Throwable) {
            try {
                recordEvent(
                    appContext,
                    component = "APP",
                    status = "CRASH",
                    detail = "${e.javaClass.simpleName}: ${e.message ?: "unknown"}",
                    synchronous = true
                )
            } catch (_: Exception) {
                // Never mask the original crash
            }
            delegate?.uncaughtException(t, e)
        }
    }
}
